# 0.26.0: the milestone is the default. -Dfaber.prompt=v0.23 gives the prompt and the behaviours of 0.23/0.25 back (every switch as before: its own default, off); in the milestone the three refinements are fixed on.
def sub(path, old, new):
    t = open(path, encoding='utf-8').read(); assert t.count(old) == 1, (path, old[:60], t.count(old)); open(path, 'w', encoding='utf-8').write(t.replace(old, new))
open('src/main/java/faber/agent/Milestone.java', 'w', encoding='utf-8').write('''package faber.agent;

/**
 * THE PROMPT MILESTONE (0.26.0). The default prompt and harness carry the refinements that were opt-in switches: the closing reason (a "reason" on a dropped goal), the turn with no action (an empty actions array) and the timed WAIT
 * ({"kind": "WAIT", "seconds": N}), and the prompt is organised with the plans, what they wait for and the pending triggers as a concept layer, the mechanical parts labelled as such (dev/design/WAIT-and-pending-triggers.md).
 * -Dfaber.prompt=v0.23 gives back the prompt and the harness behaviours as they were before (the control of every earlier batch): there the switches faber.notebook, faber.closereason, faber.idle and faber.timedwait work as they did.
 * In the milestone they are fixed: a switch set against it is refused at load, with the way to the old behaviour.
 */
public final class Milestone {
    private Milestone() {}
    public static final String NAME = "m1";
    public static boolean legacy() { return "v0.23".equals(System.getProperty("faber.prompt")); }
    public static String name() { return legacy() ? "v0.23" : NAME; }

    /** In the milestone a switch that would turn a refinement off is refused (the prompt text has it baked in). */
    public static void refuseSwitchesAgainstTheMilestone() {
        if (legacy()) return;
        String[][] against = {{"faber.notebook", "off"}, {"faber.closereason", "off"}, {"faber.idle", "wait"}, {"faber.timedwait", "off"}};
        for (String[] a : against)
            if (a[1].equals(System.getProperty(a[0])))
                throw new IllegalStateException("-D" + a[0] + "=" + a[1] + " turns off a refinement that the milestone prompt has built in: run with -Dfaber.prompt=v0.23 for the earlier prompt and behaviour");
    }
}
''')
sub('src/main/java/faber/agent/IdleTurn.java', 'public static boolean on() { return "empty".equals(System.getProperty("faber.idle")); }', 'public static boolean on() { return Milestone.legacy() ? "empty".equals(System.getProperty("faber.idle")) : !"wait".equals(System.getProperty("faber.idle")); }')
sub('src/main/java/faber/agent/TimedWait.java', 'public static boolean on() { return "on".equals(System.getProperty("faber.timedwait")); }', 'public static boolean on() { return Milestone.legacy() ? "on".equals(System.getProperty("faber.timedwait")) : !"off".equals(System.getProperty("faber.timedwait")); }')
sub('src/main/java/faber/agent/ClosingReason.java', 'public static boolean on() { return "on".equals(System.getProperty("faber.closereason")); }', 'public static boolean on() { return Milestone.legacy() ? "on".equals(System.getProperty("faber.closereason")) : !"off".equals(System.getProperty("faber.closereason")); }')
S = 'src/main/java/faber/agent/SystemPrompt.java'
sub(S, 'public static final String TEXT = variant(load("/faber/agent/system-prompt.md"));', 'public static final String TEXT = text();\n\n    /** The milestone prompt as it is (its refinements are built in); with -Dfaber.prompt=v0.23 the previous prompt, with the load-time variants of its switches. */\n    private static String text() {\n        Milestone.refuseSwitchesAgainstTheMilestone();\n        return Milestone.legacy() ? variant(load("/faber/agent/system-prompt-v0.23.md")) : load("/faber/agent/system-prompt.md");\n    }')
sub('src/main/java/faber/run/RunArgs.java', '", timedwait=" + (faber.agent.TimedWait.on() ? "on" : "off"));', '", timedwait=" + (faber.agent.TimedWait.on() ? "on" : "off") + ", prompt=" + faber.agent.Milestone.name());')
print("batch29b applied")
