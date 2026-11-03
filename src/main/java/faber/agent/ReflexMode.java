package faber.agent;

/**
 * Reflexes (REFLEX-MODEL.md): a reaction the agent pre-commits on a trigger it has declared, which the HARNESS performs the moment the percept arrives, with no model call. -Dfaber.reflex=on (default off): with it OFF the "reflex" field
 * of a pending_trigger is not even read, and nothing changes. Bounds (starting values, to be calibrated): a cooldown between two firings of one reflex, a cap on the reflexes active at once, a cap on the firings of a recurring one.
 * A goal has ONE pending trigger (the ledger keys them by goal), so a goal carries at most one reflex in this version.
 */
public final class ReflexMode {
    private ReflexMode() {}
    public static boolean enabled() { return "on".equalsIgnoreCase(System.getProperty("faber.reflex", "off").trim()); }
    /**
     * How long a mind that has just woken (or is starting a cycle) waits for the REST OF A BURST before it takes its percepts: one event often reaches the agent as several percepts a few microseconds apart (the alert panel updates its
     * observable property and THEN emits its signal), the mind woke on the first, acted on it, and the reflex that fired on the second (a signal) was announced a cycle later: a duplicate (found on a real model). Only with reflexes on.
     */
    public static long settleMillis() { return Math.max(0, Long.getLong("faber.reflex.settleMs", 50L)); }
    public static long cooldownMillis() { return Long.getLong("faber.reflex.cooldownMs", 1000L); }
    public static int maxActive() { return Math.max(1, Integer.getInteger("faber.reflex.maxActive", 8)); }
    public static int maxFires() { return Math.max(1, Integer.getInteger("faber.reflex.maxFires", 20)); }
}
