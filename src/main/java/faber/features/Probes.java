package faber.features;

import faber.agent.Agent;
import faber.environment.AlarmArtifact;
import faber.environment.Workspace;
import faber.run.ScenarioDriver;
import java.util.function.Predicate;

/**
 * PROBES of the scenario driver (standing principle, 18 Dec 2026: a scenario does not rely on the wall clock to decide WHEN the user speaks or an artifact changes, except a scenario that is about time).
 * A probe is a condition on what has HAPPENED, read from the agent and its world; the driver waits until it holds (with a wall-clock deadline only as a safety net, see ScenarioDriver.waitFor).
 * A probe may be held for a moment (holdMillis): a debounce, so that the condition is stable and not a glimpse between two cycles; it is not pacing.
 * The logical clock, for the rare case with no event to wait for, is counted in the agent's CYCLES: cycles(n).
 */
public final class Probes {
    private Probes() { }

    /** What a probe can look at, and the marks the driver sets when the user speaks (so that a probe says "since my last message"). */
    public static final class World {
        public final Agent agent;
        public final faber.environment.UserConsoleArtifact console;
        public final Workspace workspace;
        public volatile int sentAtLast;          // messages the agent had sent when the user last spoke
        public volatile long cycleAtLast;        // the agent's cycle number when the user last spoke
        public volatile long completedAtLast; public volatile boolean workingAtLast;   // cycles completed, and whether a cycle was under way, when the user spoke
        public volatile int firedAtLast;         // alarms that had fired when the user last spoke
        public World(Agent agent, faber.environment.UserConsoleArtifact console, Workspace workspace) { this.agent = agent; this.console = console; this.workspace = workspace; }
        public int sent() { return console.sentMessages().size(); }
        public long cycle() { var r = agent.getLastCycleResult(); return r == null ? 0 : r.cycleNumber(); }
        public int fired() { try { return workspace != null && workspace.instanceOf("alarm-01") instanceof AlarmArtifact al ? al.firedAlarmsCount() : 0; } catch (Exception e) { return 0; } }
        public boolean alarmPending() { return ScenarioDriver.pendingAlarm(workspace); }
        /** the user speaks (and the marks are set, so that probes say "since my last message") */
        public void say(String text) { console.simulateIncomingMessage(text); mark(); }
        /** marks the moment the user speaks */
        public void mark() { completedAtLast = agent.cyclesCompleted(); workingAtLast = agent.isWorking(); sentAtLast = sent(); cycleAtLast = cycle(); firedAtLast = fired(); }
    }

    public record Probe(String name, Predicate<World> test, long holdMillis) {
        public Probe and(Probe o) { return new Probe(name + " and " + o.name, w -> test.test(w) && o.test.test(w), Math.max(holdMillis, o.holdMillis)); }
    }

    static final long DEBOUNCE = 1500;

    /** Waits until the probe holds (continuously for its holdMillis); the wall-clock deadline is only a safety net, and the log says if it ended the wait. */
    public static void await(World w, Probe p) throws InterruptedException {
        long[] since = {0};
        ScenarioDriver.waitFor(p.name(), 240000, () -> {
            if (!p.test().test(w)) { since[0] = 0; return false; }
            if (since[0] == 0) since[0] = System.currentTimeMillis();
            return System.currentTimeMillis() - since[0] >= p.holdMillis();
        }, 30000);
    }
    /** the agent is doing nothing and nothing is pending (whether or not it has said anything): for a world whose events the agent need not answer */
    public static Probe idle() { return new Probe("the agent is idle", w -> !w.agent.isWorking() && w.agent.pendingOperationCount() == 0, DEBOUNCE); }
    /** the agent has begun its first cycle: replaces the pause at the start (100 ms to 2 s: the real model takes longer than that over its first call, so the first message always arrived while the agent was in its first cycle). */
    public static Probe started() { return new Probe("the agent has started", w -> w.agent.isWorking() || w.agent.cyclesCompleted() >= 1, 0); }
    /** the agent has completed n cycles (the logical clock at the start of a scenario: the user speaks after the agent's first n cycles, whatever they were) */
    public static Probe afterCycles(int n) { return new Probe("the agent has completed " + n + " cycles", w -> w.agent.cyclesCompleted() >= n, 0); }
    /** the agent has answered the user's last message and has settled: see NotesScenario.settled */
    public static Probe settled() { return new Probe("the agent has answered and settled", w -> !w.agent.isWorking() && (
            NotesScenario.settled(w.sent(), w.sentAtLast, w.agent.pendingOperationCount(), NotesScenario.lastCycleActed(w.agent))
            || NotesScenario.settledSilent(w.agent.cyclesCompleted() - w.completedAtLast, w.workingAtLast, w.agent.pendingOperationCount(), NotesScenario.lastCycleActed(w.agent))), DEBOUNCE); }
    /** the agent has sent a message since the user's last (a question, an acknowledgement) */
    public static Probe agentSpoke() { return new Probe("the agent has spoken", w -> w.sent() > w.sentAtLast, 0); }
    /** an alarm the agent set is waiting to fire */
    public static Probe alarmSet() { return new Probe("an alarm is set", World::alarmPending, 0); }
    /** an alarm has fired since the user's last message */
    public static Probe alarmFired() { return new Probe("an alarm has fired", w -> w.fired() > w.firedAtLast, 0); }
    /** nothing pending in the agent's world or in its own timers: it has answered and no alarm is still to fire */
    public static Probe quiet() { return settled().and(new Probe("no alarm pending", w -> !w.alarmPending(), 0)); }
    /** nothing happens for a while: n turns in a row in which the agent did nothing and nothing was pending (the turns that the safety wake-up starts), counted from when the probe is first asked */
    public static Probe idleTurns(int n) {
        long[] from = {-1};
        return new Probe(n + " turns in a row with nothing to do", w -> {
            if (from[0] < 0 || NotesScenario.lastCycleActed(w.agent) || w.agent.pendingOperationCount() > 0) from[0] = w.cycle();
            return w.cycle() >= from[0] + n;
        }, 0);
    }
    /** the logical clock: n more agent cycles since the user's last message (the fallback when no event can be named) */
    public static Probe cycles(int n) { return new Probe(n + " agent cycles have passed", w -> w.cycle() >= w.cycleAtLast + n, 0); }
}
