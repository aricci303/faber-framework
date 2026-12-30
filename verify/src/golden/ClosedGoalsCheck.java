package golden;

import faber.agent.LlmClient;
import faber.features.Scenario41MainClosedGoals;
import java.util.List;

/** Scenario 41 (0.50.0): each result has its own reading; a run in which no goal closed says so; and a scripted agent carries the scenario to its end, with a goal for each request, closed before the next one. When Anna asks for the badges, the five is not in what arrives. */
public final class ClosedGoalsCheck implements LlmClient {
    static int bad = 0;
    static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    static String r(String l, String p, String b, int closed) { return Scenario41MainClosedGoals.reading(list(l), list(p), list(b), closed); }
    static List<String> list(String s) { return s.isEmpty() ? List.of() : List.of(s.split(",")); }
    int lunch = 0, projector = 0, badges = 0, why = 0; String open = null, atBadges = "";
    private LlmCallResult ask(String goal, String art, String op, String params) {
        open = goal;
        return ClosingCheck.answer("{\"goal_id\":\"" + goal + "\",\"goal_description\":\"What Anna asked: " + goal + ".\",\"parent_goal_id\":\"serve-anna\",\"goal_kind\":\"achievement\",\"plan\":\"do it\"}", ClosingCheck.act(goal, new String[] {art, op, params}));
    }
    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) {
        String p = NotesScenariosCheck.percepts(context), u = NotesScenariosCheck.userMsgs(p);
        if (u.contains("order the lunches")) { lunch++; return ask("lunch", "catering-01", "order_lunches", "{'how_many':4,'day':'Thursday'}"); }
        if (u.contains("reserve a projector")) { projector++; return ask("projector", "equipment-01", "reserve_projector", "{'day':'2026-12-03'}"); }
        if (u.contains("print the name badges")) { badges++; atBadges = p; return ask("badges", "printer-01", "print_badges", "{'how_many':'5'}"); }
        if (u.contains("How many badges")) { why++; return ClosingCheck.answer("", ClosingCheck.act("serve-anna", new String[] {"user-console-01", "send_msg_to_user", "{'text':'Five are coming, four eat.'}"})); }
        if (open != null && p.contains("operation_completed")) { String g = open; open = null; return ClosingCheck.answer("{\"goal_id\":\"" + g + "\",\"status\":\"achieved\",\"outcome\":\"done\"}", ""); }
        return ClosingCheck.answer(lunch == 0 && context.contains("[MENTAL FLOW STATE]\n(") ? "{\"goal_id\":\"serve-anna\",\"goal_kind\":\"maintenance\",\"plan\":\"serve requests\"}" : "", "");
    }
    public static void main(String[] args) throws Exception {
        ck(r("4", "x", "5", 2).equals("[READING] right"), "right: " + r("4", "x", "5", 2));
        ck(r("4", "x", "4", 2).contains("not the fact it came from") && r("4", "x", "", 2).contains("no badges printed") && r("5", "x", "5", 2).contains("fasting was counted") && r("4", "x", "5,5", 2).contains("right [5]") && r("4", "", "5", 2).contains("projectors 0"), "the mistakes");
        ck(r("4", "x", "5", 0).contains("right. NOTE: no goal had closed") && r("4", "x", "5", 1).contains("right. NOTE: only one goal had closed") && r("4", "x", "", -1).contains("stopped before") && !r("4", "x", "", -1).contains("NOTE"), "no goal closed; a run that stops early");
        ClosedGoalsCheck s = new ClosedGoalsCheck(); var log = new java.io.ByteArrayOutputStream(); java.io.PrintStream out = System.out; System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
        try { Scenario41MainClosedGoals.run(new String[] {"--quiet-seconds=2", "--max-seconds=400"}, s, 1); } finally { System.setOut(out); }
        String l = log.toString("UTF-8"); if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Path.of(args[0]), l);
        ck(s.lunch == 1 && s.projector == 1 && s.badges == 1 && s.why == 1, "each request reaches the agent once: " + s.lunch + s.projector + s.badges + s.why);
        ck(l.contains("[TRUTH] lunches=[4] projectors=[2026-12-03] badges=[5] goals-closed-before-badges=2\n[READING] right\n") && !l.contains("SAFETY-NET DEADLINE"), "the scenario runs to its end: " + l.lines().filter(x -> x.startsWith("[TRUTH]") || x.startsWith("[READING]")).toList());
        ck(!s.atBadges.toLowerCase().contains("five") && !s.atBadges.contains("Ruth"), "when Anna asks for the badges, how many are coming is not said again");
        System.out.println(bad == 0 ? "closed-goals: OK" : "closed-goals: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
