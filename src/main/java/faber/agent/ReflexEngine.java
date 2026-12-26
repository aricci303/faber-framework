package faber.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONObject;

/**
 * The reflex engine (REFLEX-MODEL.md §4, §11): below the cycle, deterministic, with NO model call. It is told of every percept the moment it arrives (on the artifact's own thread) and, for a signal that matches a reflex the agent
 * declared, binds the named values of the signal into the operation's parameters, invokes the operation as the agent would, and QUEUES A REPORT for the next cycle (no silent action: the mind is always told). It never writes the
 * agent's ledgers (they have one writer, the cycle): the cycle hands it a snapshot of the active reflexes (sync) and takes its reports (drainReports). ORDER MATTERS (found on a real model): the mind wakes the moment a percept is
 * published, and could then assemble its context before the engine had queued its report, so that it saw the alert without the notice of the reflex that had already dealt with it, and acknowledged it again. So the work is done
 * in two steps around the publication: beforePublish() matches, binds, RESERVES the invocation and queues the report; the percept is published; and the returned actions START the operations. Bounds: a cooldown between firings of one reflex, a one-shot is spent by
 * its firing, a recurring one has a maximum number of firings; a reflex that cannot bind or whose operation cannot be started is DISABLED and reported.
 */
public final class ReflexEngine {
    /** At most this many reflexes are active at once, a reflex fires at most MAX_FIRES times in a goal's lifetime, and not twice within COOLDOWN_MS. */
    public static final int MAX_ACTIVE = 8, MAX_FIRES = 20;
    public static final long COOLDOWN_MS = 1000;


    /**
     * Acts as the agent would, in two steps: reserve() records the invocation (its own correlation id, in the mechanical log) and returns the id, throwing IllegalStateException if it cannot (an unknown artifact);
     * start() then starts it on the artifact, after the percept that caused it has been published.
     */
    public interface Invoker {
        String reserve(String artifactId, String operationName);
        void start(String correlationId, String artifactId, String operationName, JSONObject args);
    }

    /** The declared value names of a signal (from its artifact's manual), in order, or null if unknown. */
    public interface SignalFields { List<String> namesOf(String artifactId, String signalName); }

    /** A reflex as the cycle declares it (immutable). */
    public static final class RuleDef {
        public final String id, goalId, triggerId; public final Intention.PendingTrigger trigger;
        public RuleDef(String id, String goalId, Intention.PendingTrigger trigger) { this.id = id; this.goalId = goalId; this.trigger = trigger; this.triggerId = trigger.id; }
    }

    /** What the cycle is told about a firing (or a failure to fire). */
    public static final class Report {
        public final String ruleId, goalId, triggerId, perceptLine, artifactId, operation, params, correlationId, message; public final long atMillis; public final boolean fired, recurring;
        Report(String ruleId, String goalId, String triggerId, String perceptLine, String artifactId, String operation, String params, String correlationId, String message, long atMillis, boolean fired, boolean recurring) {
            this.ruleId = ruleId; this.goalId = goalId; this.triggerId = triggerId; this.perceptLine = perceptLine; this.artifactId = artifactId; this.operation = operation; this.params = params; this.correlationId = correlationId;
            this.message = message; this.atMillis = atMillis; this.fired = fired; this.recurring = recurring;
        }
    }

    private static final class State { final RuleDef def; int fires = 0; long lastFiredAt = 0; boolean disabled = false; State(RuleDef d) { def = d; } }

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z_][A-Za-z0-9_]*)\\}");
    private final Invoker invoker; private final SignalFields fields;
    private volatile Map<String, State> states = new LinkedHashMap<>();
    private final ConcurrentLinkedQueue<Report> reports = new ConcurrentLinkedQueue<>();

    public ReflexEngine(Invoker invoker, SignalFields fields) { this.invoker = invoker; this.fields = fields; }

    /** The cycle's snapshot of the active reflexes: those whose trigger object is the same keep their counters; new ones start; ones no longer declared are gone. At most MAX_ACTIVE are kept. */
    public synchronized void sync(List<RuleDef> defs) {
        Map<String, State> next = new LinkedHashMap<>();
        for (RuleDef d : defs) {
            if (next.size() >= MAX_ACTIVE) break;
            State old = states.get(d.id);
            next.put(d.id, old != null && old.def.trigger == d.trigger ? old : new State(d));
        }
        states = next;
    }

    /**
     * Called for EVERY percept BEFORE it is published, on whatever thread produces it (only signals can fire a reflex): matches, binds, reserves the invocations and queues their reports; returns the actions that START the
     * operations, to be run once the percept has been published.
     */
    public List<Runnable> beforePublish(Percept p) {
        List<Runnable> after = new ArrayList<>();
        if (p == null || p.type != Percept.Type.ARTIFACT_SIGNAL) return after;
        for (State s : states.values()) {
            Intention.PendingTrigger t = s.def.trigger;
            if (t == null || t.reflex == null) continue;
            if (t.matches(p.artifactId, p.signalName, null, p.toContextLine())) { Runnable r = prepare(s, p); if (r != null) after.add(r); }
        }
        return after;
    }

    private Runnable prepare(State s, Percept p) {
        synchronized (s) {
            Intention.PendingTrigger t = s.def.trigger; PlanResult.ReflexSpec spec = t.reflex; long now = System.currentTimeMillis();
            if (s.disabled || (!t.recurring && s.fires >= 1)) return null;                                     // spent or disabled
            if (s.fires >= MAX_FIRES) { disable(s, p, now, "it has fired " + s.fires + " times, the most a reflex does in a goal's lifetime"); return null; }
            if (s.lastFiredAt != 0 && now - s.lastFiredAt < COOLDOWN_MS) { System.out.println("[REFLEX] t=" + now + " " + s.def.id + " suppressed: inside its cooldown of " + COOLDOWN_MS + " ms"); return null; }
            JSONObject args = new JSONObject();
            try { for (Map.Entry<String, String> e : spec.parameters.entrySet()) args.put(e.getKey(), bind(e.getValue(), fields.namesOf(p.artifactId, p.signalName), p.values)); }
            catch (IllegalStateException ex) { disable(s, p, now, "it could not bind its parameters: " + ex.getMessage()); return null; }
            final String corr;
            try { corr = invoker.reserve(spec.artifactId, spec.operationName); }
            catch (RuntimeException ex) { disable(s, p, now, "its operation could not be started: " + ex.getMessage()); return null; }
            s.fires++; s.lastFiredAt = now;
            reports.add(new Report(s.def.id, s.def.goalId, s.def.triggerId, p.toContextLine(), spec.artifactId, spec.operationName, args.toString(), corr, null, now, true, t.recurring));     // queued BEFORE the percept is published: the mind that wakes on it finds the notice
            System.out.println("[REFLEX] t=" + now + " " + s.def.id + " fired on " + p.toContextLine() + ": invoked " + spec.artifactId + "." + spec.operationName + args + " as " + corr);
            return () -> {
                try { invoker.start(corr, spec.artifactId, spec.operationName, args); }
                catch (RuntimeException ex) { synchronized (s) { disable(s, p, System.currentTimeMillis(), "its operation could not be started: " + ex.getMessage()); } }
            };
        }
    }

    private void disable(State s, Percept p, long now, String why) {
        s.disabled = true;
        reports.add(new Report(s.def.id, s.def.goalId, s.def.triggerId, p.toContextLine(), s.def.trigger.reflex.artifactId, s.def.trigger.reflex.operationName, "", null, why, now, false, s.def.trigger.recurring));
        System.out.println("[REFLEX] t=" + now + " " + s.def.id + " DISABLED: " + why);
    }

    /** A {name} is replaced by that value of the signal, as text; a name the signal does not carry is an error that says what it carries. Nothing is computed. */
    public static String bind(String template, List<String> names, List<Object> values) {
        Matcher m = PLACEHOLDER.matcher(template); StringBuilder sb = new StringBuilder(); int last = 0;
        while (m.find()) {
            int i = names == null ? -1 : names.indexOf(m.group(1));
            if (i < 0 || values == null || i >= values.size()) throw new IllegalStateException("the signal carries no value named '" + m.group(1) + "' (it carries " + names + ")");
            sb.append(template, last, m.start()).append(values.get(i)); last = m.end();
        }
        return sb.append(template.substring(last)).toString();
    }

    public static List<String> placeholdersIn(String template) { List<String> out = new ArrayList<>(); Matcher m = PLACEHOLDER.matcher(template); while (m.find()) out.add(m.group(1)); return out; }

    public List<Report> drainReports() { List<Report> out = new ArrayList<>(); Report r; while ((r = reports.poll()) != null) out.add(r); return out; }

    public int firesOf(String goalId, String triggerId) { for (State s : states.values()) if (s.def.goalId.equals(goalId) && s.def.triggerId.equals(triggerId)) return s.fires; return 0; }
}
