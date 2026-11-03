package scenarios;

/** The world's own record of what happened in it, in the log of the run: [WORLD] t=<epoch ms> <event> key=value … The scorers read these lines (the world's ground truth), not what the agent says. */
public final class WorldLog {
    private WorldLog() {}
    public static void event(String text) { System.out.println("[WORLD] t=" + System.currentTimeMillis() + " " + text); }
}
