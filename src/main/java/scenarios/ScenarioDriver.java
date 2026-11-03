package scenarios;

import java.util.function.BooleanSupplier;

/**
 * What a scenario's driver thread does while it waits for the agent, and what it says about it.
 *
 * A driver injects the user's next message only when a condition about the agent holds (a goal resolved, an artifact focused, a failure reported), with a safety-net deadline. The waits used to be silent until they
 * ENDED: a stalled scenario (an agent that asks a question instead of arming a watch, or that handles a request inside its standing goal, so that the awaited condition never comes) looked like a run that
 * had simply stopped, and the log said nothing about what it was waiting for. Now a wait SAYS what it waits for when it starts, repeats that every 15 seconds while it lasts, and says how it ended; and if the run
 * ends while a wait is still in progress, the log says that too (reportIfWaiting), so that "the scenario's later steps were not sent" is written in the log and need not be inferred from its end.
 */
public final class ScenarioDriver {
    private ScenarioDriver() {}
    private static volatile String waitingFor = null;
    static final long NOTICE_EVERY_MILLIS = 15_000;

    /** Waits until the condition holds or the safety-net deadline passes. Returns whether the condition was met. */
    public static boolean waitFor(String what, long deadlineMillis, BooleanSupplier condition) throws InterruptedException {
        return waitFor(what, deadlineMillis, condition, NOTICE_EVERY_MILLIS);
    }

    /** The same with the interval of the "still waiting" notices given (for tests). */
    public static boolean waitFor(String what, long deadlineMillis, BooleanSupplier condition, long noticeEveryMillis) throws InterruptedException {
        long start = System.currentTimeMillis(), deadline = start + deadlineMillis, nextNotice = start + noticeEveryMillis;
        waitingFor = what;
        System.out.println("[SCENARIO DRIVER] waiting for " + what + " (up to " + deadlineMillis / 1000 + " s)");
        try {
            while (!condition.getAsBoolean() && System.currentTimeMillis() < deadline) {
                Thread.sleep(Math.min(200, Math.max(1, noticeEveryMillis)));
                long now = System.currentTimeMillis();
                if (now >= nextNotice && now < deadline) {
                    System.out.println("[SCENARIO DRIVER] still waiting for " + what + " (" + (now - start) / 1000 + " s of " + deadlineMillis / 1000 + " s): the agent has not made it true yet");
                    nextNotice = now + noticeEveryMillis;
                }
            }
            boolean met = condition.getAsBoolean();
            System.out.println("[SCENARIO DRIVER] wait for " + what + " exited via: " + (met ? "condition met" : "SAFETY-NET DEADLINE") + " after " + (System.currentTimeMillis() - start) / 1000 + " s");
            return met;
        } finally { waitingFor = null; }
    }

    /**
     * The condition "the agent has reported the failure": the request status supplied says "failed" and the agent has since sent at least one MORE message than it had sent when the failure was first seen.
     * An acknowledgement sent before the failure does not satisfy it; the failure alone does not; a message after it does (the agent's report, or its question). The count is taken when the failure is first
     * polled, every 200 ms, long before an agent's next call could report it; if the agent reported before that, the safety-net deadline is what ends the wait, and says so.
     */
    public static BooleanSupplier reportedFailure(java.util.function.Supplier<String> lastRequestStatus, java.util.function.IntSupplier sentMessageCount) {
        int[] sentAtFailure = {-1};
        return () -> {
            if (sentAtFailure[0] < 0 && "failed".equals(lastRequestStatus.get())) sentAtFailure[0] = sentMessageCount.getAsInt();
            return sentAtFailure[0] >= 0 && sentMessageCount.getAsInt() > sentAtFailure[0];
        };
    }

    /** Called when the scenario's agent loop has ended: if a wait is still in progress, the log says so. */
    public static void reportIfWaiting() {
        String w = waitingFor;
        if (w != null) System.out.println("[SCENARIO DRIVER] THE RUN ENDED WHILE THE DRIVER WAS STILL WAITING for " + w + ": the scenario's later steps were not sent");
    }

    /** What is being waited for now, or null (for tests). */
    public static String waitingFor() { return waitingFor; }
}
