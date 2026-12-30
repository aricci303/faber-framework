package faber.agent;

/**
 * THE PROMPT MILESTONE (m1: 0.26.0; m2: 0.28.0 = m1 plus the attention rule, what starts the next turn). The default prompt and harness carry the refinements that were opt-in switches: the closing reason (a "reason" on a dropped goal), the turn with no action (an empty actions array) and the timed WAIT
 * ({"kind": "WAIT", "seconds": N}), and the prompt is organised with the plans, what they wait for and the pending triggers as a concept layer, the mechanical parts labelled as such (doc/WAIT-and-pending-triggers.md).
 * -Dfaber.prompt=v0.23 gives back the prompt and the harness behaviours as they were before (the control of every earlier batch): there the switches faber.notebook, faber.closereason, faber.idle and faber.timedwait work as they did.
 * In the milestone they are fixed: a switch set against it is refused at load, with the way to the old behaviour.
 */
public final class Milestone {
    private Milestone() {}
    public static final String NAME = "m2";          // m1 = 0.26.0 (with -Dfaber.attention=off); m2 = 0.28.0: m1 plus the attention rule
    public static boolean legacy() { return "v0.23".equals(System.getProperty("faber.prompt")); }
    public static String name() { return (legacy() ? "v0.23" : Triggers.on() ? NAME + "+triggers" : Attention.on() ? NAME : "m1") + (faber.environment.EpisodesArtifact.front() ? "+episodes-front" : faber.environment.EpisodesArtifact.on() ? "+episodes" : "") + (faber.environment.EpisodesArtifact.whole() ? "+words" : "") + Closing.label() + Beliefs.label(); }

    /** In the milestone a switch that would turn a refinement off is refused (the prompt text has it baked in). */
    public static void refuseSwitchesAgainstTheMilestone() {
        String tr = System.getProperty("faber.triggers");
        if (!legacy() && tr != null && !tr.equals("list") && !tr.equals("single") && !tr.equals("off")) throw new IllegalStateException("-Dfaber.triggers=" + tr + " is not a value: the list of pending triggers is the default (0.30.0); use -Dfaber.triggers=single for the single slot of m2");
        if (!legacy() && "list".equals(tr) && "off".equals(System.getProperty("faber.attention"))) throw new IllegalStateException("-Dfaber.triggers=list is built on the milestone m2 (the attention rule is part of its prompt): it cannot be combined with -Dfaber.attention=off");
        String ep = System.getProperty("faber.episodes");
        if (ep != null && !ep.equals("on") && !ep.equals("front") && !ep.equals("off")) throw new IllegalStateException("-Dfaber.episodes=" + ep + " is not a value: on, front, or off (the default)");
        if (legacy() && ("on".equals(ep) || "front".equals(ep))) throw new IllegalStateException("-Dfaber.episodes=on|front is an extension of the milestone m3: it cannot be run with -Dfaber.prompt=v0.23");
        Closing.refuse(legacy()); Beliefs.refuse();
        String rec = System.getProperty("faber.record");
        if (rec != null && !rec.equals("whole") && !rec.equals("excerpt")) throw new IllegalStateException("-Dfaber.record=" + rec + " is not a value: whole (the default), or excerpt");
        if ("whole".equals(rec) && !faber.environment.EpisodesArtifact.front()) throw new IllegalStateException("-Dfaber.record=whole needs the record announced in the body of the prompt (-Dfaber.episodes=front, the default)");
        if (legacy()) return;
        String[][] against = {{"faber.notebook", "off"}, {"faber.closereason", "off"}, {"faber.idle", "wait"}, {"faber.timedwait", "off"}};
        for (String[] a : against)
            if (a[1].equals(System.getProperty(a[0])))
                throw new IllegalStateException("-D" + a[0] + "=" + a[1] + " turns off a refinement that the milestone prompt has built in: run with -Dfaber.prompt=v0.23 for the earlier prompt and behaviour");
    }
}
