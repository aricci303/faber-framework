package golden;

import faber.agent.Intention;
import faber.agent.IntentionLedger;
import faber.agent.PlanResult;
import faber.agent.Triggers;
import java.util.ArrayList;
import java.util.List;

/** The list of pending triggers (0.29.0, opt-in -Dfaber.triggers=list): what the parser reads, what the ledger keeps, and when a trigger retires. No model: JSON written by hand through the real PlanResult and IntentionLedger. */
public final class TriggerListCheck {
    static int failures = 0;
    static void check(boolean ok, String what) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }

    static String entry(String goal, String triggers) {
        return "<state_of_mind>s</state_of_mind>\n<intention_changes>\n[{\"goal_id\":\"" + goal + "\",\"plan\":\"p\"," + triggers + "}]\n</intention_changes>\n<actions>\n[]\n</actions>";
    }
    static String trig(String id, String group, String signal, boolean recurring) {
        return "{\"trigger_id\":\"" + id + "\"" + (group == null ? "" : ",\"group\":\"" + group + "\"") + ",\"condition\":\"c-" + id + "\",\"planned_action\":\"a-" + id + "\",\"signal_artifact_id\":\"x-01\",\"signal_name\":\"" + signal + "\",\"recurring\":" + recurring + "}";
    }
    static List<PlanResult.TriggerSpec> specs(String json) { return PlanResult.parse(json).getIntentionChanges().get(0).allTriggers(); }
    static List<String> ids(IntentionLedger l, String goal) { List<String> out = new ArrayList<>(); for (Intention.PendingTrigger t : l.pendingTriggers()) if (t.goalId.equals(goal)) out.add(t.id + (t.group != null ? "@" + t.group : "")); return out; }
    static void apply(IntentionLedger l, String goal, String json) { l.registerOrUpdate(goal, "p"); for (PlanResult.TriggerSpec s : specs(json)) l.registerTrigger(goal, s); }

    public static void main(String[] a) {
        // SINGLE (-Dfaber.triggers=single, the control): the list is ignored like any unknown field; the plain trigger is one slot that replaces the last one
        System.setProperty("faber.triggers", "single");
        check(!Triggers.on(), "single: the list is off");
        check(specs(entry("g", "\"pending_triggers\":[" + trig("a", null, "s1", false) + "]")).isEmpty(), "off: pending_triggers is ignored");
        IntentionLedger off = new IntentionLedger();
        apply(off, "g", entry("g", "\"pending_trigger\":" + trig("zz", null, "s1", false).replace("\"trigger_id\":\"zz\",", "")));
        apply(off, "g", entry("g", "\"pending_trigger\":" + trig("zz", null, "s2", false).replace("\"trigger_id\":\"zz\",", "")));
        check(ids(off, "g").equals(List.of("main")), "off: one slot, replaced: " + ids(off, "g"));

        // ON
        System.clearProperty("faber.triggers");
        check(Triggers.on(), "the list is the default");
        System.setProperty("faber.triggers", "list");
        check(Triggers.on(), "list: explicit");
        IntentionLedger l = new IntentionLedger();
        apply(l, "g", entry("g", "\"pending_triggers\":[" + trig("answer", "need", "msg", false) + "," + trig("fail", "need", "operation_failed", false) + "," + trig("time", "need", "alarm_fired", false) + "," + trig("watch", null, "email", true) + "]"));
        check(ids(l, "g").equals(List.of("answer@need", "fail@need", "time@need", "watch")), "four triggers: " + ids(l, "g"));
        // a plain pending_trigger is "main" and the others stay
        apply(l, "g", entry("g", "\"pending_trigger\":" + trig("zz", null, "s9", false).replace("\"trigger_id\":\"zz\",", "")));
        check(ids(l, "g").equals(List.of("answer@need", "fail@need", "time@need", "watch", "main")), "main added: " + ids(l, "g"));
        // resupply one id: replaced, the others untouched, order kept
        apply(l, "g", entry("g", "\"pending_triggers\":[" + trig("watch", null, "email2", true) + "]"));
        check(ids(l, "g").equals(List.of("answer@need", "fail@need", "time@need", "watch", "main")), "resupply keeps the rest: " + ids(l, "g"));
        boolean newSignal = false; for (Intention.PendingTrigger t : l.pendingTriggers()) if (t.id.equals("watch")) newSignal = "email2".equals(t.signalName); check(newSignal, "the trigger of that id was replaced");
        // addressing a one-shot of a group retires the whole group; a recurring one outside stays; main (one-shot, no group) stays
        l.resolveTrigger("g", "answer");
        check(ids(l, "g").equals(List.of("watch", "main")), "the race is decided, the group retires: " + ids(l, "g"));
        l.resolveTrigger("g", "watch");
        check(ids(l, "g").equals(List.of("watch", "main")), "a recurring trigger stays armed after firing: " + ids(l, "g"));
        l.resolveTrigger("g", "main");
        check(ids(l, "g").equals(List.of("watch")), "a one-shot retires: " + ids(l, "g"));
        // withdrawal
        apply(l, "g", entry("g", "\"pending_triggers\":[{\"trigger_id\":\"watch\",\"withdraw\":true}]"));
        check(ids(l, "g").isEmpty(), "withdrawn: " + ids(l, "g"));
        // a recurring member of a group retires with the group when another member is addressed
        apply(l, "h", entry("h", "\"pending_triggers\":[" + trig("x", "gr", "s1", true) + "," + trig("y", "gr", "s2", false) + "]"));
        l.resolveTrigger("h", "y");
        check(ids(l, "h").isEmpty(), "a recurring member retires with its group: " + ids(l, "h"));
        // closing the goal retires all
        apply(l, "k", entry("k", "\"pending_triggers\":[" + trig("p", null, "s1", true) + "," + trig("q", null, "s2", true) + "]"));
        l.resolveGoal("k", faber.agent.GoalStatus.ACHIEVED);
        check(ids(l, "k").isEmpty(), "closing the goal retires every trigger: " + ids(l, "k"));
        // goals are separate
        apply(l, "m1", entry("m1", "\"pending_triggers\":[" + trig("a", null, "s1", false) + "]"));
        apply(l, "m2", entry("m2", "\"pending_triggers\":[" + trig("a", null, "s1", false) + "]"));
        l.resolveTrigger("m1", "a");
        check(ids(l, "m1").isEmpty() && ids(l, "m2").equals(List.of("a")), "the same id on two goals is two triggers: " + ids(l, "m1") + ids(l, "m2"));
        // the parser's refusals
        String[] bad = {
            "\"pending_triggers\":[{\"condition\":\"c\",\"planned_action\":\"a\"}]",                                                           // no trigger_id
            "\"pending_triggers\":[" + trig("a", null, "s", false) + "," + trig("a", null, "t", false) + "]",                                  // the same id twice
            "\"pending_triggers\":[" + trig("two words", null, "s", false) + "]",                                                              // not one word
            "\"pending_triggers\":[{\"trigger_id\":\"a\",\"condition\":\"c\"}]",                                                               // no planned_action
            "\"pending_triggers\":{\"trigger_id\":\"a\"}",                                                                                     // not an array
            "\"pending_trigger\":" + trig("zz", null, "s", false).replace("\"trigger_id\":\"zz\",", "") + ",\"pending_triggers\":[" + trig("main", null, "t", false) + "]",   // main twice
        };
        for (String b : bad) { boolean refused = false; try { specs(entry("g", b)); } catch (IllegalStateException e) { refused = true; } check(refused, "refused: " + b); }
        // THE AUDIT'S ROUTING PATH (0.30.0): a standing trigger is addressed when an action cites ANOTHER goal whose plan was revised this cycle
        try {
            java.lang.reflect.Method m = faber.agent.AgentArchitecture.class.getDeclaredMethod("routedToAnotherGoal", String.class, PlanResult.class);
            m.setAccessible(true);
            String act = "{\"kind\":\"INVOKE\",\"artifact_id\":\"a\",\"operation_name\":\"o\",\"parameters\":{},\"goal_id\":\"book\"}";
            String actNone = "{\"kind\":\"INVOKE\",\"artifact_id\":\"a\",\"operation_name\":\"o\",\"parameters\":{}}";
            String actSelf = act.replace("\"book\"", "\"serve\"");
            java.util.function.BiFunction<String, String, PlanResult> mk = (ic, ac) -> PlanResult.parse("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[" + ic + "]\n</intention_changes>\n<actions>\n[" + ac + "]\n</actions>");
            String revised = "{\"goal_id\":\"book\",\"plan\":\"new plan\"}";
            check((boolean) m.invoke(null, "serve", mk.apply(revised, act)), "routing: an action cites another goal whose plan was revised -> addressed");
            check(!(boolean) m.invoke(null, "serve", mk.apply("", act)), "routing: the cited goal's plan was not revised -> still warns");
            check(!(boolean) m.invoke(null, "serve", mk.apply(revised, actNone)), "routing: an action that cites no goal -> still warns");
            check(!(boolean) m.invoke(null, "serve", mk.apply(revised, actSelf)), "routing: the action cites the trigger's own goal -> that is the direct path, not routing");
        } catch (ReflectiveOperationException e) { check(false, "routing test could not run: " + e); }
        // 0.30.4: an empty, blank or null group means "no group"; a bad word is still refused
        check(Triggers.cleanGroup("") == null && Triggers.cleanGroup("  ") == null && Triggers.cleanGroup(null) == null, "group: empty or null means no group");
        check("g1".equals(Triggers.cleanGroup(" g1 ")), "group: a word is kept");
        try { Triggers.cleanGroup("two words"); check(false, "group: a bad word is refused"); } catch (IllegalStateException e) { check(true, "group: a bad word is refused"); }
        System.clearProperty("faber.triggers");
        check(specs(entry("g", "\"pending_triggers\":[{\"trigger_id\":\"a\",\"group\":\"\",\"condition\":\"c\",\"planned_action\":\"p\"}]")).size() == 1 && specs(entry("g", "\"pending_triggers\":[{\"trigger_id\":\"a\",\"group\":\"\",\"condition\":\"c\",\"planned_action\":\"p\"}]")).get(0).group == null, "an entry with \"group\": \"\" parses, with no group");
        // 0.30.4: THE PLAN-REVISION PATH of the audit
        try {
            java.lang.reflect.Method h = faber.agent.AgentArchitecture.class.getDeclaredMethod("handledByPlanRevision", String.class, boolean.class, PlanResult.class);
            h.setAccessible(true);
            java.util.function.Function<String, PlanResult> mk2 = ic -> PlanResult.parse("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[" + ic + "]\n</intention_changes>\n<actions>\n[]\n</actions>");
            String own = "{\"goal_id\":\"remind\",\"plan\":\"name stored\"}", other = "{\"goal_id\":\"book\",\"plan\":\"x\"}", textOnly = "{\"goal_id\":\"remind\",\"description\":\"d\"}";
            check((boolean) h.invoke(null, "remind", false, mk2.apply(own)), "revision: the plan of the trigger's own goal revised, no action -> handled (one-shot too)");
            check(!(boolean) h.invoke(null, "remind", false, mk2.apply(other)), "revision: another goal's plan revised does NOT handle a one-shot");
            check((boolean) h.invoke(null, "serve", true, mk2.apply(other)), "revision: a standing trigger is handled when another goal's plan was revised");
            check(!(boolean) h.invoke(null, "remind", false, mk2.apply("")), "revision: no intention change -> still warns");
            check(!(boolean) h.invoke(null, "remind", false, mk2.apply(textOnly)), "revision: an entry that does not revise the plan does not count");
        } catch (ReflectiveOperationException e) { check(false, "revision test could not run: " + e); }
        // the list prompt is the one in force, with its own fingerprint
        check(faber.agent.Milestone.name().equals("m2+triggers"), "the header names it: " + faber.agent.Milestone.name());
        System.clearProperty("faber.triggers");
        System.out.println(failures == 0 ? "trigger-list: OK" : "trigger-list: " + failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
