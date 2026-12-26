package faber.run;

/** The world's own record in a run's log: what happened in the simulated world, with the time (epoch milliseconds), one line each. The readers of the cases read these lines. */
public final class WorldLog {
    private WorldLog() {}
    public static void event(String text) { System.out.println("[WORLD] t=" + System.currentTimeMillis() + " " + text); }
}
