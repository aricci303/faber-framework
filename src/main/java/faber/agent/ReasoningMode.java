package faber.agent;

/**
 * Whether a reasoning may span turns (BOUNDED-RATIONALITY-MODEL.md §1.3): -Dfaber.reasoning=on (default off). With it OFF nothing changes: a cycle must commit to at least one action, and the fields "reasoning" and
 * "reactivity" of an intention entry are ignored. With it ON a cycle may have NO action iff it advances a reasoning (a "reasoning" object on the goal it advances); after bound() consecutive such cycles on one goal
 * a further one is refused as malformed, which is the guarantee the mental flow cannot give itself. The bound is 8 (-Dfaber.reasoning.bound=N only for a test that cannot afford eight).
 */
public final class ReasoningMode {
    private ReasoningMode() {}
    public static boolean enabled() { return "on".equalsIgnoreCase(System.getProperty("faber.reasoning", "off").trim()); }
    public static int bound() { return Math.max(1, Integer.getInteger("faber.reasoning.bound", 8)); }
}
