package faber.run;

import faber.agent.AgentArchitecture.CycleResult;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * The EARLY STOP of the scenarios: without it a run uses its whole cycle budget (20 to 35 cycles) whatever happened, and once the task is done the agent goes on cycling, an idle cycle about every 33 seconds. This is the condition that
 * {@code Agent.doYourJobAndSelfEvaluate(budget, stopWhen)} has always allowed a scenario to supply: THE RUN ENDS when the agent has been QUIET for --quiet-cycles cycles (default 3) lasting at least --quiet-seconds (default 60),
 * where a cycle is quiet if NOTHING NEW ARRIVED (no percept) and the agent DID NOTHING BUT WAIT (no invoke, no focus, no stop_observing), and never while the scenario's driver is still WAITING for a condition
 * (ScenarioDriver.waitingFor). Any percept, any action, resets the count. The longest scripted delay of any old scenario is 20 seconds, so 60 cannot cut a script short.
 * --max-seconds=N is a hard wall-clock cap (default none). --quiet-stop=off restores the old behaviour exactly (the whole budget), for reproducing earlier runs.
 * The logic takes its inputs as suppliers and its clock as a parameter, so that it can be tested without an agent or a model.
 */
public final class QuietStop implements BooleanSupplier {
    private final Supplier<CycleResult> last; private final Supplier<String> driverWaiting; private final LongSupplier clock;
    private final int quietCycles; private final long quietMillis, maxMillis, startedAt; private final boolean off;
    private int quiet = 0; private long quietSince = 0, lastCycle = -1;
    private String why = null;

    public QuietStop(Supplier<CycleResult> last, Supplier<String> driverWaiting, LongSupplier clock, int quietCycles, long quietSeconds, long maxSeconds, boolean off) {
        this.last = last; this.driverWaiting = driverWaiting; this.clock = clock; this.quietCycles = quietCycles; this.quietMillis = quietSeconds * 1000; this.maxMillis = maxSeconds * 1000; this.off = off; this.startedAt = clock.getAsLong();
    }

    /** The parameters from the command line (--quiet-stop=off, --quiet-cycles=N, --quiet-seconds=N, --max-seconds=N); the others are ignored here. */
    public static QuietStop fromArgs(Supplier<CycleResult> last, Supplier<String> driverWaiting, LongSupplier clock, String[] args) {
        int cycles = 3; long seconds = 60, max = 0; boolean off = false;
        for (String a : args) {
            if (a.startsWith("--quiet-stop=")) off = a.substring(13).trim().equalsIgnoreCase("off");
            else if (a.startsWith("--quiet-cycles=")) cycles = Integer.parseInt(a.substring(15).trim());
            else if (a.startsWith("--quiet-seconds=")) seconds = Long.parseLong(a.substring(16).trim());
            else if (a.startsWith("--max-seconds=")) max = Long.parseLong(a.substring(14).trim());
        }
        return new QuietStop(last, driverWaiting, clock, cycles, seconds, max, off);
    }

    /** Why the run ended, once the stop has fired (null before). */
    public String why() { return why; }

    @Override public boolean getAsBoolean() {
        if (off) return false;
        CycleResult r = last.get(); if (r == null || r.cycleNumber() == lastCycle) return false;      // once per cycle
        lastCycle = r.cycleNumber(); long now = clock.getAsLong();
        if (maxMillis > 0 && now - startedAt > maxMillis) return end("--max-seconds=" + (maxMillis / 1000) + " reached (" + (now - startedAt) / 1000 + " s)");
        String act = r.actResult() == null || r.actResult().act() == null ? "" : r.actResult().act();
        boolean acts = act.contains("invoke ") || act.contains("focus ") || act.contains("stop_observing");
        boolean sensed = r.senseResult() != null && !r.senseResult().isEmpty();
        if (sensed || acts || driverWaiting.get() != null) { quiet = 0; quietSince = 0; return false; }
        if (quiet == 0) quietSince = now;
        quiet++;
        if (quiet >= quietCycles && now - quietSince >= quietMillis) return end("the agent has been quiet for " + quiet + " cycles (" + (now - quietSince) / 1000 + " s): nothing arrived, nothing was done");
        return false;
    }

    private boolean end(String why) { this.why = why; System.out.println("[SCENARIO DRIVER] the run ends early: " + why + " (--quiet-stop=off keeps the whole cycle budget)"); return true; }
}
