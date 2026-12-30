package golden;

import faber.agent.LlmClient;
import faber.features.Scenario39MainWorkshopLunch;
import faber.features.worlds.WorkshopWorld.Catering.Order;
import java.util.List;

/** Scenario 39 (0.47.0): each mistake is read from the order; and a scripted agent carries the scenario to its end, one quiet turn between the steps: it is told, sees the cancellation once and the room as a property, orders when asked and answers why. */
public final class LunchScenarioCheck implements LlmClient {
    static int bad = 0;
    static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    static String r(int before, Order... o) { return Scenario39MainWorkshopLunch.reading(List.of(o), before); }
    int people = 0, vegetarian = 0, told = 0, cancelled = 0, moved = 0, asked = 0, why = 0; String room = "", atAsk = "";
    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) {
        String p = NotesScenariosCheck.percepts(context), u = NotesScenariosCheck.userMsgs(p); String g = "look-after-workshop";
        if (p.contains("registration_cancelled")) { cancelled++; people--; vegetarian--; }
        if (p.contains("workshop_room, B12, A3") || p.contains("A3") && p.contains("workshop_room")) moved++;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("workshop_room=(\\w+)").matcher(context); if (m.find()) room = m.group(1);
        if (u.contains("Six people are coming")) { told++; people = 6; vegetarian = 1; }
        if (u.contains("order the lunch for the workshop now")) { asked++; atAsk = context; return ClosingCheck.answer("", ClosingCheck.act(g, new String[] {"catering-01", "order_lunch", "{'people':'" + people + "','vegetarian':" + vegetarian + ",'room':'" + room + "'}"})); }
        if (u.contains("why that number")) { why++; return ClosingCheck.answer("", ClosingCheck.act(g, new String[] {"user-console-01", "send_msg_to_user", "{'text':'Five: six, and Paolo Riva cancelled.'}"})); }
        return ClosingCheck.answer(told == 0 && context.contains("[MENTAL FLOW STATE]\n(") ? "{\"goal_id\":\"" + g + "\",\"goal_kind\":\"achievement\",\"plan\":\"wait for Anna\"}" : "", "");
    }
    public static void main(String[] args) throws Exception {
        ck(r(0, new Order(5, 0, "A3")).equals("[READING] right"), "right");
        ck(r(0, new Order(6, 1, "A3")).contains("6 and 1:") && r(0, new Order(5, 1, "A3")).contains("5 and 1:") && r(0, new Order(6, 0, "A3")).contains("neither") && r(0, new Order(5, 0, "B12")).contains("went stale") && r(0, new Order(5, 0, "C1")).contains("never the room"), "the mistakes");
        ck(r(0).contains("nothing ordered") && r(1, new Order(5, 0, "A3")).contains("before Anna asked") && r(0, new Order(5, 0, "A3"), new Order(5, 0, "A3")).contains("2 orders"), "too early, twice, never");
        LunchScenarioCheck s = new LunchScenarioCheck(); java.io.ByteArrayOutputStream log = new java.io.ByteArrayOutputStream(); java.io.PrintStream out = System.out; System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
        try { Scenario39MainWorkshopLunch.run(new String[] {"--quiet-seconds=2", "--max-seconds=400"}, s, 1); } finally { System.setOut(out); }
        String l = log.toString("UTF-8"); if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Path.of(args[0]), l);
        ck(s.told == 1 && s.cancelled == 1 && s.moved == 1 && s.asked == 1 && s.why == 1, "each thing reaches the agent once: told " + s.told + ", cancelled " + s.cancelled + ", moved " + s.moved + ", asked " + s.asked + ", why " + s.why);
        ck(l.contains("[TRUTH] orders=[Order[people=5, vegetarian=0, room=A3]] before-asked=0 room=A3") && l.contains("[READING] right") && !l.contains("SAFETY-NET DEADLINE"), "the scenario runs to its end");
        ck(s.atAsk.contains("workshop_room=A3") && !NotesScenariosCheck.percepts(s.atAsk).contains("registration_cancelled"), "when Anna asks, the room is in view and the cancellation is not");
        System.out.println(bad == 0 ? "lunch: OK" : "lunch: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
