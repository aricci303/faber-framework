"""Observable-event filters, stage A (0.9.0): the three scripts that made the change, in order (stageA: the source and cause of an event, the filter at the agent's door, the suppressed count; stageA2: the context blocks,
the EventFilter class and the tic-tac-toe presets; stageA3: the rule that an agent that has filtered out the success of its operations blocks like after a WAIT, and the corrected presets). They are the record; the tree already has the result."""

# ---- stageA
import re
J='/home/claude/work/clean/src/main/java/faber/'
store={}
def get(p):
    if p not in store: store[p]=open(J+p,encoding='utf-8').read()
    return store[p]
def lit(p,old,new):
    t=get(p); assert t.count(old)==1,(p,old[:70],t.count(old)); store[p]=t.replace(old,new)
def rx(p,pat,new,count=1):
    t=get(p); t2,n=re.subn(pat,lambda m:new,t,count=count,flags=re.S); assert n==count,(p,pat[:70],n); store[p]=t2
# ---- Percept: where an event comes from, what caused it, what it is called
lit('agent/Percept.java','    public static Percept obsPropUpdated(String artifactId, String propName, Object oldValue, Object newValue) {','''    /** Where the event comes from and who caused it, stamped ONCE by the artifact that creates it, before it is delivered (an operation's feedback carries no artifact id of its own). causeAgentId is the agent whose
     *  operation produced the event, or null if nothing an agent did (a person's interface, a timer). eventName is the property, the signal or the operation. They are what a filter matches on; they are never shown. */
    public volatile String sourceArtifactId, causeAgentId, eventName;
    public Percept from(String sourceArtifactId, String causeAgentId, String eventName) { this.sourceArtifactId = sourceArtifactId; this.causeAgentId = causeAgentId; this.eventName = eventName; return this; }

    /** The kind of an event of an artifact, as a filter names it; null for what is not an event of an artifact (a change of focus). */
    public String kind() {
        switch (type) {
            case OPERATION_STARTED: return "operation_started";
            case OPERATION_COMPLETED: return "operation_completed";
            case OPERATION_FAILED: return "operation_failed";
            case ARTIFACT_OBS_PROP_UPDATED: return "property_changed";
            case ARTIFACT_OBS_PROP_REMOVED: return "property_removed";
            case ARTIFACT_SIGNAL: return "signal";
            default: return null;
        }
    }

    public static Percept obsPropUpdated(String artifactId, String propName, Object oldValue, Object newValue) {''')
# ---- Artifact: stamp the source and the cause where the events are made
lit('environment/Artifact.java','    private ArrayList<Agent> observerAgents;','    private ArrayList<Agent> observerAgents;\n    /** The agent whose operation is running on this thread, so that the events it produces carry their cause; null on any other thread (a person\'s interface, a timer). */\n    private static final ThreadLocal<String> CAUSE = new ThreadLocal<>();')
rx('environment/Artifact.java',r'        requestor\.notifyNewPercept\(Percept\.operationStarted\(correlationId, signature\)\);\s*\n        workspace\.scheduleOpExecution\(\(\) -> \{.*?\n        \}\);\n    \}','''        final String cause = requestor.id();
        requestor.notifyNewPercept(Percept.operationStarted(correlationId, signature).from(id, cause, operationName));
        workspace.scheduleOpExecution(() -> {
            CAUSE.set(cause);
            try {
                List<Object> outputs;
                synchronized (this) {
                    outputs = doOperation(operationName, params);
                }
                requestor.notifyNewPercept(Percept.operationCompleted(correlationId, outputs).from(id, cause, operationName));
            } catch (Exception e) {
            \trequestor.notifyNewPercept(Percept.operationFailed(correlationId, e.getMessage()).from(id, cause, operationName));
            } finally { CAUSE.remove(); }
        });
    }''')
rx('environment/Artifact.java',r'notifyNewPerceptToObserverAgents\(Percept\.obsPropUpdated\(id, propName, oldValue, newValue\)\)','notifyNewPerceptToObserverAgents(Percept.obsPropUpdated(id, propName, oldValue, newValue).from(id, CAUSE.get(), propName))',count=2)
lit('environment/Artifact.java','notifyNewPerceptToObserverAgents(Percept.obsPropRemoved(id, propName, lastValue))','notifyNewPerceptToObserverAgents(Percept.obsPropRemoved(id, propName, lastValue).from(id, CAUSE.get(), propName))')
lit('environment/Artifact.java','notifyNewPerceptToObserverAgents(Percept.signal(id, signalName, values))','notifyNewPerceptToObserverAgents(Percept.signal(id, signalName, values).from(id, CAUSE.get(), signalName))')
# ---- Agent: the filters, and the one door
lit('agent/Agent.java','\tpublic void notifyNewPercept(Percept p) {','''\t/** The agent's identifier (what an event's cause is compared with). */
\tpublic String id() { return agentId; }

\t/** The filters of this agent, by artifact: what it wants to perceive from each (and not). The artifact it has no filter for is perceived as usual (an artifact's events to its observers; the feedback of an operation to its invoker). */
\tprivate final java.util.concurrent.ConcurrentHashMap<String, EventFilter> filters = new java.util.concurrent.ConcurrentHashMap<>();

\t/** Sets (or, with null, removes) the filter of an artifact. A filter REPLACES the defaults for that artifact: an event reaches the agent if and only if the filter lets it through. */
\tpublic void setFilter(String artifactId, EventFilter filter) { if (filter == null) filters.remove(artifactId); else filters.put(artifactId, filter); }
\tpublic EventFilter filterOf(String artifactId) { return filters.get(artifactId); }

\tpublic void notifyNewPercept(Percept p) {
\t\t// A filter decides whether the event reaches the agent at all. An event that does not pass neither wakes a cycle nor appears in the percepts; what it announced is not lost (the context shows the current state of every observed
\t\t// artifact), and the completion or the failure of an operation still resolves it in the mechanical log. The agent is told how many events its filters kept from it.
\t\tEventFilter filter = p.sourceArtifactId == null ? null : filters.get(p.sourceArtifactId);
\t\tif (filter != null && agentArch != null && !filter.passes(p, agentId)) { agentArch.suppressed(p); return; }''')
# ---- the architecture: the count of what was suppressed, and its block in the context
lit('agent/AgentArchitecture.java','\tprivate final java.util.Map<String, MechanicalLog.PendingOp> thisCycleResolvedOps = new java.util.HashMap<>();','''\tprivate final java.util.Map<String, MechanicalLog.PendingOp> thisCycleResolvedOps = new java.util.HashMap<>();
\t/** The events that the agent's filters kept from it since the last context: by artifact, then by kind. */
\tprivate final java.util.Map<String, java.util.Map<String, Integer>> suppressedEvents = new java.util.TreeMap<>();
\tprivate String currentSuppressedBlock = "";

\t/** An event that a filter did not let through: counted (it appears in the next context as a count), and, if it resolves an operation, the operation is resolved all the same. */
\tvoid suppressed(Percept p) {
\t\tif (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED) mechanicalLog.resolve(p.correlationId);
\t\tsynchronized (suppressedEvents) { suppressedEvents.computeIfAbsent(p.sourceArtifactId, k -> new java.util.TreeMap<>()).merge(p.kind(), 1, Integer::sum); }
\t}

\t/** The block for the next context, and the count starts again. Empty if nothing was suppressed (then the context is what it always was). */
\tprivate String takeSuppressedBlock() {
\t\tsynchronized (suppressedEvents) {
\t\t\tif (suppressedEvents.isEmpty()) return "";
\t\t\tStringBuilder sb = new StringBuilder("[SUPPRESSED EVENTS]\\nYour filters kept these events from reaching you since the last cycle: ");
\t\t\tboolean first = true;
\t\t\tfor (var a : suppressedEvents.entrySet()) {
\t\t\t\tif (!first) sb.append("; "); first = false;
\t\t\t\tsb.append(a.getKey()).append(": ");
\t\t\t\tboolean f2 = true; for (var k : a.getValue().entrySet()) { if (!f2) sb.append(", "); f2 = false; sb.append(k.getKey()).append(' ').append(k.getValue()); }
\t\t\t}
\t\t\tsb.append(". What they announced is not lost: the current state of every artifact you observe is in this context.\\n");
\t\t\tsuppressedEvents.clear();
\t\t\treturn sb.toString();
\t\t}
\t}''')
lit('agent/AgentArchitecture.java','\t\tthisCycleResolvedOps.clear();\n','\t\tthisCycleResolvedOps.clear();\n\t\tcurrentSuppressedBlock = takeSuppressedBlock();\n')
rx('agent/AgentArchitecture.java',r'(\t\t\t\t\t\tthisCycleResolvedOps\.put\(p\.correlationId, resolved\);\n\t\t\t\t\t\}\n\t\t\t\t\}\n\t\t\t\}\n\t\t\}\n)(\t\treturn sb\.toString\(\);\n\t\}\n\n\tpublic String dumpLightContext\(\))',r'''\1\t\tif (!currentSuppressedBlock.isEmpty()) sb.append(currentSuppressedBlock);
\2''') if False else None
print("edits staged:",len(store),"files (agent, architecture builders next)")
for p,t in store.items(): open(J+p,'w',encoding='utf-8').write(t)


# ---- stageA2
import re
J='/home/claude/work/clean/src/main/java/faber/'
def rd(p): return open(J+p,encoding='utf-8').read()
def wr(p,t): open(J+p,'w',encoding='utf-8').write(t)
# the two context builders append the block after the percepts
t=rd('agent/AgentArchitecture.java')
a="\t\t\t\t\t\tthisCycleResolvedOps.put(p.correlationId, resolved);\n\t\t\t\t\t}\n\t\t\t\t}\n\t\t\t}\n\t\t}\n\t\treturn sb.toString();\n\t}\n\n\tpublic String dumpLightContext()"
assert t.count(a)==1,t.count(a)
t=t.replace(a,"\t\t\t\t\t\tthisCycleResolvedOps.put(p.correlationId, resolved);\n\t\t\t\t\t}\n\t\t\t\t}\n\t\t\t}\n\t\t}\n\t\tif (!currentSuppressedBlock.isEmpty()) sb.append(currentSuppressedBlock);\n\t\treturn sb.toString();\n\t}\n\n\tpublic String dumpLightContext()")
b="\t\t\t\t\tmechanicalLog.resolve(p.correlationId);\n\t\t\t\t}\n\t\t\t}\n\t\t}\n\t\treturn sb.toString();\n\t}\n\t\n\tpublic String dumpLastCycleIntentionChanges()"
assert t.count(b)==1,t.count(b)
t=t.replace(b,"\t\t\t\t\tmechanicalLog.resolve(p.correlationId);\n\t\t\t\t}\n\t\t\t}\n\t\t}\n\t\tif (!currentSuppressedBlock.isEmpty()) sb.append(currentSuppressedBlock);\n\t\treturn sb.toString();\n\t}\n\t\n\tpublic String dumpLastCycleIntentionChanges()")
wr('agent/AgentArchitecture.java',t)
# the filter
wr('agent/EventFilter.java','''package faber.agent;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * What an agent wants to perceive from an artifact (and what not): a filter over the observable events of that artifact, which are of one kind of thing: the feedback of the agent's own operations (operation_started,
 * operation_completed, operation_failed), the changes of the observable properties (property_changed, property_removed) and the signals. It is a small declarative language, not code:
 *
 *   {"include": [PATTERN, ...], "exclude": [PATTERN, ...]}        either list may be absent
 *   PATTERN = {"kind": K, "name": N, "cause": C, "value": V}       every key is optional; a pattern matches an event if all the keys it has match
 *     kind   operation_started | operation_completed | operation_failed | property_changed | property_removed | signal
 *     name   the property, the signal or the operation
 *     cause  self (an operation of this agent produced the event) | other (an operation of another agent) | none (nothing an agent did: a person's interface, a timer)
 *     value  the new value of a property (as text)
 *
 * An event passes if the include list is empty or matches it, and the exclude list does not. A filter REPLACES the defaults for the artifact it is set for (an artifact's events to those who observe it; the feedback of an operation
 * to the agent that invoked it, whether it observes the artifact or not). An event that does not pass neither wakes the agent's cycle nor appears among its percepts; what it announced is not lost (the context shows the current
 * state of the artifacts that the agent observes), and the agent is told how many events its filters kept from it.
 */
public final class EventFilter {
    private static final List<String> KINDS = List.of("operation_started", "operation_completed", "operation_failed", "property_changed", "property_removed", "signal");
    private static final List<String> CAUSES = List.of("self", "other", "none");

    public static final class Pattern {
        final String kind, name, cause, value;
        Pattern(String kind, String name, String cause, String value) { this.kind = kind; this.name = name; this.cause = cause; this.value = value; }

        static Pattern parse(JSONObject o) {
            for (String k : o.keySet()) if (!List.of("kind", "name", "cause", "value").contains(k)) throw new IllegalArgumentException("a pattern has the keys kind, name, cause and value; not '" + k + "'");
            String kind = o.has("kind") ? o.getString("kind") : null, cause = o.has("cause") ? o.getString("cause") : null;
            if (kind != null && !KINDS.contains(kind)) throw new IllegalArgumentException("kind is one of " + KINDS + ", not '" + kind + "'");
            if (cause != null && !CAUSES.contains(cause)) throw new IllegalArgumentException("cause is one of " + CAUSES + ", not '" + cause + "'");
            return new Pattern(kind, o.has("name") ? o.getString("name") : null, cause, o.has("value") ? String.valueOf(o.get("value")) : null);
        }

        boolean matches(Percept p, String agentId) {
            if (kind != null && !kind.equals(p.kind())) return false;
            if (name != null && !name.equals(p.eventName)) return false;
            if (cause != null) {
                String c = p.causeAgentId;
                if (cause.equals("self") && !agentId.equals(c)) return false;
                if (cause.equals("other") && (c == null || agentId.equals(c))) return false;
                if (cause.equals("none") && c != null) return false;
            }
            if (value != null && !value.equals(String.valueOf(p.newValue))) return false;
            return true;
        }
    }

    private final List<Pattern> include = new ArrayList<>(), exclude = new ArrayList<>();
    private final String source;

    private EventFilter(String source) { this.source = source; }

    public static EventFilter parse(String json) {
        JSONObject o = new JSONObject(json);
        for (String k : o.keySet()) if (!k.equals("include") && !k.equals("exclude")) throw new IllegalArgumentException("a filter has the keys include and exclude; not '" + k + "'");
        EventFilter f = new EventFilter(json);
        if (o.has("include")) { JSONArray a = o.getJSONArray("include"); for (int i = 0; i < a.length(); i++) f.include.add(Pattern.parse(a.getJSONObject(i))); }
        if (o.has("exclude")) { JSONArray a = o.getJSONArray("exclude"); for (int i = 0; i < a.length(); i++) f.exclude.add(Pattern.parse(a.getJSONObject(i))); }
        return f;
    }

    public boolean passes(Percept p, String agentId) {
        if (!include.isEmpty()) {
            boolean any = false;
            for (Pattern x : include) if (x.matches(p, agentId)) { any = true; break; }
            if (!any) return false;
        }
        for (Pattern x : exclude) if (x.matches(p, agentId)) return false;
        return true;
    }

    @Override public String toString() { return source; }
}
''')
# the example: the presets, set by the application (Stage A: the model does not write filters yet)
t=rd('example/tictactoe/TicTacToe.java')
def one(old,new,l):
    global t; assert t.count(old)==1,(l,t.count(old)); t=t.replace(old,new)
one('import faber.agent.Agent;\n','import faber.agent.Agent;\nimport faber.agent.EventFilter;\n','import')
one(' [--legal-moves=on|off] [--strategy=on|off] [--move-timeout=SECONDS] [--model=ID]',' [--legal-moves=on|off] [--strategy=on|off] [--filter=off|echo|turn] [--move-timeout=SECONDS] [--model=ID]','doc usage')
one('[--legal-moves=on|off] [--strategy=on|off] [--move-timeout=SECONDS] " + RunArgs.USAGE;','[--legal-moves=on|off] [--strategy=on|off] [--filter=off|echo|turn] [--move-timeout=SECONDS] " + RunArgs.USAGE;','USAGE')
one(' * free cells (--legal-moves) and whether the mission adds a short strategy (--strategy).',' * free cells (--legal-moves) and whether the mission adds a short strategy (--strategy). A third is about what the agent perceives (--filter, set by the application, not by the model): off (every event reaches it, as always), echo\n * (it does not perceive the feedback of its own operations on the board and the console, nor the echo of its own move) or turn (it perceives only the turn becoming its own, the status changing, and failures).','doc variables')
one('    public static final String USAGE =','''    /** The filters of the experiment (see EventFilter). echo: not the feedback of its own operations, not the board and the turn as changed by its own move; the end of a game (status) always reaches it. turn: only the turn becoming O, the status, and failures. */
    static final String FILTER_ECHO = "{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"operation_completed\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"board\\",\\"cause\\":\\"self\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"turn\\",\\"cause\\":\\"self\\"}]}";
    static final String FILTER_TURN = "{\\"include\\":[{\\"kind\\":\\"property_changed\\",\\"name\\":\\"turn\\",\\"value\\":\\"O\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\"},{\\"kind\\":\\"operation_failed\\"}]}";
    static final String FILTER_CONSOLE = "{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"operation_completed\\"}]}";
    public static final String USAGE =''','presets')
one('long seed = 1, thinkMs = 2500, moveTimeoutMs = 120_000; boolean legal = false, strategy = false;','long seed = 1, thinkMs = 2500, moveTimeoutMs = 120_000; boolean legal = false, strategy = false; String filterName = "off";','var')
one('            else if (a.startsWith("--strategy=")) strategy = onOff(a.substring("--strategy=".length()).trim(), "--strategy");','            else if (a.startsWith("--strategy=")) strategy = onOff(a.substring("--strategy=".length()).trim(), "--strategy");\n            else if (a.startsWith("--filter=")) filterName = a.substring("--filter=".length()).trim();','arg')
one('        if (games < 1) throw','        if (!filterName.equals("off") && !filterName.equals("echo") && !filterName.equals("turn")) throw new IllegalArgumentException("--filter takes off, echo or turn");\n        if (games < 1) throw','validate')
one('+ " strategy=" + (strategy ? "on" : "off")\n','+ " strategy=" + (strategy ? "on" : "off") + " filter=" + filterName\n','header')
one('        agent.forceObserving(board.id());\n','        agent.forceObserving(board.id());\n        if (!filterName.equals("off")) {          // what the agent wants to perceive, set by the application (the model does not write filters yet)\n            agent.setFilter(BoardArtifact.ID, EventFilter.parse(filterName.equals("echo") ? FILTER_ECHO : FILTER_TURN));\n            agent.setFilter(userConsole.id(), EventFilter.parse(FILTER_CONSOLE));\n        }\n','set')
wr('example/tictactoe/TicTacToe.java',t)
print("filter, builders and presets written")


# ---- stageA3
J='/home/claude/work/clean/src/main/java/faber/'
def rd(p): return open(J+p,encoding='utf-8').read()
def wr(p,t): open(J+p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
t=rd('agent/AgentArchitecture.java')
t=one(t,'\t\t\tString act,\n\t\t\tboolean committedToWait) {}','\t\t\tString act,\n\t\t\tboolean committedToWait,\n\t\t\t/** Every action of the act is an INVOKE whose success the agent\'s filter keeps from it: it has declared that it does not want to react to the success, so it has nothing to react to until an event that passes its filter (a failure does) arrives. */\n\t\t\tboolean feedbackSilenced) {}','record')
t=one(t,'\t\tboolean committedToWait = false;\n','\t\tboolean committedToWait = false;\n\t\tboolean anyInvokes = false, silentInvokes = true;\n','vars')
t=one(t,'\t\t\t\t\teventQueue.publish(Percept.operationFailed(newCorrelationId(), "no such artifact: " + artifactId));\n\t\t\t\t\tbreak;','\t\t\t\t\teventQueue.publish(Percept.operationFailed(newCorrelationId(), "no such artifact: " + artifactId));\n\t\t\t\t\tsilentInvokes = false;\n\t\t\t\t\tbreak;','refused')
t=one(t,'\t\t\t\ttarget.invoke(agent, operation, args, correlationId); // publishes operation_started itself, synchronously\n','\t\t\t\ttarget.invoke(agent, operation, args, correlationId); // publishes operation_started itself, synchronously\n\t\t\t\tanyInvokes = true;\n\t\t\t\tEventFilter ef = agent.filterOf(artifactId);\n\t\t\t\tif (ef == null || ef.passes(Percept.operationCompleted(correlationId, java.util.List.of()).from(artifactId, agent.id(), operation), agent.id())) silentInvokes = false;\n','invoke')
t=one(t,'\t\tcurrentActResult = new ActResult(String.join("\\n", actDescriptions), committedToWait);\t','\t\tboolean feedbackSilenced = anyInvokes && silentInvokes && currentPlanResult.getActions().stream().allMatch(a -> a.kind().name().equals("INVOKE"));\n\t\tcurrentActResult = new ActResult(String.join("\\n", actDescriptions), committedToWait, feedbackSilenced);\t','result')
t=one(t,'if (currentActResult != null && currentActResult.committedToWait()) {','if (currentActResult != null && (currentActResult.committedToWait() || currentActResult.feedbackSilenced())) {','sense')
wr('agent/AgentArchitecture.java',t)
e=rd('example/tictactoe/TicTacToe.java')
e=one(e,'{\\"kind\\":\\"property_changed\\",\\"name\\":\\"turn\\",\\"cause\\":\\"self\\"}]}";','{\\"kind\\":\\"property_changed\\",\\"name\\":\\"turn\\",\\"cause\\":\\"self\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"in_progress\\"}]}";','echo')
e=one(e,'{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\"},{\\"kind\\":\\"operation_failed\\"}]}";','{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"X_wins\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"O_wins\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"draw\\"},{\\"kind\\":\\"operation_failed\\"}]}";','turn')
e=one(e,'echo: not the feedback of its own operations, not the board and the turn as changed by its own move; the end of a game (status) always reaches it. turn: only the turn becoming O, the status, and failures.','echo: not the feedback of its own operations, not the board and the turn as changed by its own move, and not a status that stays in_progress (the board announces it at every move); the end of a game always reaches it. turn: only the turn becoming O, the end of a game (the status X_wins, O_wins or draw), and failures.','doc')
wr('example/tictactoe/TicTacToe.java',e)
print("the silenced-feedback rule and the corrected presets are in")
