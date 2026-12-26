package golden;

import faber.agent.Milestone;
import faber.agent.SystemPrompt;

/** The milestone (m1 0.26.0, m2 0.28.0): with no switch the three refinements are on and the prompt is the milestone one; a switch against it is refused with the way back. Run with no faber.* property set. */
public final class MilestoneCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    public static void main(String[] args) {
        final String p = SystemPrompt.TEXT;
        check("the milestone is not the legacy mode, and is called m2 (m1 plus the attention rule, on by default)", !Milestone.legacy() && Milestone.name().equals("m2") && faber.agent.Attention.on());
        check("the turn with no action, the timed WAIT, the closing reason and the flat notebook are on by default", faber.agent.IdleTurn.on() && faber.agent.TimedWait.on() && faber.agent.ClosingReason.on() && faber.environment.NotebookArtifact.flat());
        check("the prompt has the concept layer: plans and what they wait for, the four actions, no action", p.contains("### Plans, and what they wait for") && p.contains("- **WAIT** — let time pass") && p.contains("- **NO ACTION** —"));
        check("the mechanical parts say so", p.contains("#### The shape of actions: how the harness reads them") && p.contains("#### How the harness reads a trigger") && p.contains("This part is mechanical"));
        check("the prompt carries the closing reason, the seconds of WAIT, and no longer a WAIT without them", p.contains("add a \"reason\" to the same entry") && p.contains("{\"kind\": \"WAIT\", \"seconds\":") && !p.contains("WAIT takes no parameters") && !p.contains("never omit, see above"));
        for (String[] a : new String[][]{{"faber.notebook", "off"}, {"faber.closereason", "off"}, {"faber.idle", "wait"}, {"faber.timedwait", "off"}}) {
            System.setProperty(a[0], a[1]);
            try { Milestone.refuseSwitchesAgainstTheMilestone(); check("-D" + a[0] + "=" + a[1] + " is refused", false); }
            catch (IllegalStateException e) { check("-D" + a[0] + "=" + a[1] + " is refused with the way back", e.getMessage().contains("-Dfaber.prompt=v0.23")); }
            finally { System.clearProperty(a[0]); }
        }
        System.out.println(failures == 0 ? "milestone: OK" : "milestone: FAILED (" + failures + ")");
        System.exit(failures == 0 ? 0 : 1);
    }
}
