package golden;

import faber.agent.PlanResult;
import faber.agent.SystemPrompt;

/** The turn with no action (0.24.0, opt-in): off, an empty array without a reasoning step is refused as before; on, it is the idle turn (the same as a lone WAIT), a reasoning step is still a reasoning step, a lone WAIT is accepted, and the prompt no longer speaks of a lone WAIT. */
public final class IdleTurnCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    static String out(String changes, String actions) { return "<state_of_mind>s</state_of_mind>\n<intention_changes>\n" + changes + "\n</intention_changes>\n<actions>\n" + actions + "\n</actions>"; }
    static String parseError(String o) { try { PlanResult.parse(o); return null; } catch (IllegalStateException e) { return e.getMessage(); } }
    static final String GOAL = "{\"goal_id\":\"g\",\"goal_description\":\"d\",\"plan\":\"p\"}";
    static final String REASONING = "[{\"goal_id\":\"g\",\"reasoning\":{\"step\":\"weighing\"}}]";
    static final String INV = "{\"kind\":\"INVOKE\",\"artifact_id\":\"a\",\"operation_name\":\"o\",\"parameters\":{},\"goal_id\":\"g\"}", WAIT = "{\"kind\":\"WAIT\"}";
    public static void main(String[] args) {
        // the prompt text is read once at class load; the switch for the parse is read at each call
        System.clearProperty("faber.idle");
        String e = parseError(out("[]", "[]"));
        check("off: an empty array without a reasoning step is refused, as before", e != null && e.contains("every cycle commits to at least one action"));
        check("off: a lone WAIT is accepted", parseError(out("[]", "[" + WAIT + "]")) == null);
        check("off: the refusal of a WAIT before another action says WAIT alone", String.valueOf(parseError(out("[]", "[" + WAIT + "," + INV + "]"))).contains("WAIT alone"));
        System.setProperty("faber.idle", "empty");
        try {
            PlanResult idle = PlanResult.parse(out("[]", "[]"));
            check("on: an empty array without a reasoning step is the idle turn: one WAIT, marked idle", idle.getActions().size() == 1 && idle.getActions().get(0).kind() == PlanResult.ActionKind.WAIT && idle.getActions().get(0).content().optBoolean("idle", false));
            PlanResult step = PlanResult.parse(out(REASONING, "[]"));
            check("on: an empty array WITH a reasoning step is still a reasoning step (no action at all, the next turn starts at once)", step.getActions().isEmpty());
            PlanResult lone = PlanResult.parse(out("[]", "[" + WAIT + "]"));
            check("on: a lone WAIT is accepted as an alias, not marked idle", lone.getActions().size() == 1 && !lone.getActions().get(0).content().optBoolean("idle", false));
            PlanResult batch = PlanResult.parse(out("[]", "[" + INV + "," + WAIT + "]"));
            check("on: the batched WAIT stays: [INVOKE, WAIT]", batch.getActions().size() == 2 && batch.getActions().get(1).kind() == PlanResult.ActionKind.WAIT);
            String bad = parseError(out("[]", "[" + WAIT + "," + INV + "]"));
            check("on: a WAIT before another action is refused, and the refusal says to end the turn with no action", bad != null && bad.contains("end the turn with no action") && !bad.contains("WAIT alone"));
            check("on: a bare WAIT (no goal_id) in a batch is accepted", parseError(out("[]", "[" + INV + "," + WAIT + "]")) == null);
        } finally { System.clearProperty("faber.idle"); }
        String base = SystemPrompt.TEXT;
        check("off (the prompt as loaded): it still says WAIT alone", base.contains("if none is, WAIT alone.") && base.contains("{\"kind\": \"WAIT\", \"goal_id\":"));
        String v = faber.agent.IdleTurn.class.getName() == null ? "" : applyWith();
        check("on: the prompt names the turn with no action and no longer speaks of a lone WAIT or of its goal_id", v.contains("- NO ACTION") && !v.contains("WAIT alone") && !v.contains("never omit, see above") && !v.contains("- WAIT — take no external action") && v.contains("{\"kind\": \"WAIT\"}"));
        check("on: the batched WAIT is still described", v.contains("WAIT can be batched in one way only") && v.contains("[INVOKE or FOCUS or STOP_OBSERVING, ..., WAIT]"));
        System.out.println(failures == 0 ? "idle-turn: OK" : "idle-turn: FAILED (" + failures + ")");
        System.exit(failures == 0 ? 0 : 1);
    }
    static String applyWith() {
        System.setProperty("faber.idle", "empty");
        try { return faber.agent.IdleTurn.apply(SystemPrompt.TEXT); } finally { System.clearProperty("faber.idle"); }
    }
}
