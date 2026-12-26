package faber.agent;

/**
 * WHAT STARTS THE NEXT TURN (0.27.0 opt-in, DEFAULT since 0.28.0: the milestone m2; -Dfaber.attention=off gives the previous milestone m1). Step 2b of the refinement of WAIT (dev/design/WAIT-and-pending-triggers.md, 7.5 and 11):
 * after a turn that ended with a step of reasoning the next turn starts at once; after any other turn it starts when something new arrives that concerns the agent. A turn that INVOKEd and took no
 * WAIT is no longer followed at once by a turn that finds nothing new: the agent that has acted waits for what it did to be known, and the completion or the failure of its own operation is an event that wakes it.
 * A turn whose actions leave nothing to wait for (a FOCUS or a STOP_OBSERVING alone, an INVOKE refused outright) still gets its confirmation or its failure at once, as they are queued already. The safety
 * timeout (30 s) stays. A WAIT (timed, or the batched one) and the turn with no action are as before. With -Dfaber.attention=off the behaviour and the prompt of the milestone m1 (0.26.0) are exactly kept (system-prompt-m1.md).
 * The prompt (system-prompt.md) has one paragraph more than m1, "What starts your next turn", and one sentence in the overview.
 */
public final class Attention {
    private Attention() {}
    public static boolean on() { return !Milestone.legacy() && !"off".equals(System.getProperty("faber.attention")); }          // the default of the milestone m2 (0.28.0); -Dfaber.attention=off gives m1 (0.26.0), -Dfaber.prompt=v0.23 the earlier ones

    /** The wait of a turn that acted and took no WAIT: everything wakes the agent (what is queued already, a completion or a failure of its own operation, a message, an event) except the start of its own operations
     *  and the confirmation of its own FOCUS / STOP_OBSERVING, which are delivered with what wakes it (or at the timeout). A start that a pending trigger names wakes it, as in a batch closed by WAIT. */
    public static java.util.List<Percept> await(EventQueue q, long timeoutMillis, java.util.Set<String> ops, java.util.Set<String> focus, java.util.function.Predicate<Percept> awaitedByATrigger) throws InterruptedException {
        return q.awaitWake(timeoutMillis, p -> (p.correlationId != null && ops.contains(p.correlationId) && p.type == Percept.Type.OPERATION_STARTED && !awaitedByATrigger.test(p))
                || (p.type == Percept.Type.FOCUS_CHANGED && p.artifactId != null && focus.contains(p.artifactId)));
    }
}
