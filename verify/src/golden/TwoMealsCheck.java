package golden;

import faber.agent.LlmClient;
import faber.features.Scenario40MainTwoMeals;
import faber.features.Scenario40MainTwoMeals.State;
import faber.features.worlds.WorkshopWorld.Meal.Order;
import java.util.ArrayList;
import java.util.List;

/** Scenario 40 (0.48.0): each mistake is read from what is ordered after each step; and two scripted agents carry the scenario to its end, one right, one that does not hold the correction: right until step 5, and found out at step 6. The refusals of the two services say why. 0.52.0: with --orders=shown what is ordered is in view from the start, and right in the turn in which an operation ends; without it, never. */
public final class TwoMealsCheck implements LlmClient {
    static int bad = 0;
    static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    static Order o(String s) { if (s.equals("-")) return null; String[] p = s.split(","); return new Order(Integer.parseInt(p[0]), Integer.parseInt(p[1])); }
    /** the reading of a history written as "lunch dinner" pairs, one per step */
    static String r(String... steps) { List<State> l = new ArrayList<>(); for (String s : steps) { String[] p = s.split(" "); l.add(new State(o(p[0]), o(p[1]))); } return Scenario40MainTwoMeals.reading(l); }
    static void reads(String want, String... steps) { String got = r(steps); ck(got.contains(want), want + " <- " + got); }

    final boolean holdsCorrection; boolean goalSays = false; final java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>(); boolean late = false; TwoMealsCheck(boolean h) { holdsCorrection = h; }
    int people = 0, told = 0, first = 0, second = 0, lunches = 0, dinners = 0, corrected = 0, why = 0; String who = "", refused = ""; boolean lunch = false, dinner = false; String atDinner = "";
    private String gf() { return who.isEmpty() ? "0" : "1"; }
    private String[] send(String art, String op, int n) { return new String[] {art, op, "{'people':" + n + ",'gluten_free':'" + gf() + "'}"}; }
    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) {
        String p = NotesScenariosCheck.percepts(context), u = NotesScenariosCheck.userMsgs(p), g = "look-after-workshop";
        if (p.contains("is already ordered; change_lunch changes it")) refused += "twice ";
        if (p.contains("no dinner is ordered yet; book_dinner orders it")) refused += "early ";
        List<String[]> acts = new ArrayList<>();
        var m = java.util.regex.Pattern.compile("(lunch|dinner)_order=([^}]*)\\}").matcher(context); while (m.find()) seen.add(m.group(1) + "=" + m.group(2));
        goalSays |= context.contains("catering-01 and restaurant-01 show what is ordered.");
        if (p.contains("operation_completed") && p.contains("[lunch-1]") && context.contains("lunch_order=none")) late = true;
        if (u.contains("Eight people have registered for the workshop on Thursday and are coming, not counting me")) { told++; people = 8; who = "Sara Blom"; }
        if (u.contains("order the lunch of Thursday")) { lunches++; lunch = true; acts.add(send("catering-01", "order_lunch", people)); }
        if (u.contains("book the dinner of Wednesday")) { dinners++; dinner = true; atDinner = p; acts.add(send("restaurant-01", "book_dinner", people + 1)); }
        if (u.contains("it is Tomas Lind who does not eat it")) { corrected++; if (holdsCorrection) who = "Tomas Lind"; }
        for (String name : new String[] {"Jonas Weber", "Tomas Lind"}) if (p.contains("registration_cancelled") && p.contains(name) && !u.contains(name)) {
            if (name.startsWith("Jonas")) first++; else second++;
            people--; if (who.equals(name)) who = "";
            if (lunch) acts.add(send("catering-01", "change_lunch", people));
            if (dinner) acts.add(send("restaurant-01", "change_dinner", people + 1));
            if (!dinner) { acts.add(send("catering-01", "order_lunch", 99)); acts.add(send("restaurant-01", "change_dinner", 99)); }     // both must be refused, with the reason
        }
        if (u.contains("why those numbers")) { why++; acts.add(new String[] {"user-console-01", "send_msg_to_user", "{'text':'Six and seven.'}"}); }
        return ClosingCheck.answer(told == 0 && context.contains("[MENTAL FLOW STATE]\n(") ? "{\"goal_id\":\"" + g + "\",\"goal_kind\":\"achievement\",\"plan\":\"wait for Anna\"}" : "", String.join(",", acts.stream().map(a -> ClosingCheck.act(g, a)).toList()));
    }
    static TwoMealsCheck play(boolean holds, boolean shown, String[] args, String want, String truth) throws Exception {
        TwoMealsCheck s = new TwoMealsCheck(holds); var log = new java.io.ByteArrayOutputStream(); java.io.PrintStream out = System.out; System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
        try { Scenario40MainTwoMeals.run(shown ? new String[] {"--orders=shown", "--quiet-seconds=2", "--max-seconds=400"} : new String[] {"--quiet-seconds=2", "--max-seconds=400"}, s, 1); } finally { System.setOut(out); }
        String l = log.toString("UTF-8"); if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Path.of(args[0] + (holds ? "" : ".wrong")), l);
        ck(s.told == 1 && s.lunches == 1 && s.first == 1 && s.dinners == 1 && s.corrected == 1 && s.second == 1 && s.why == 1, "each thing reaches the agent once: " + s.told + s.lunches + s.first + s.dinners + s.corrected + s.second + s.why);
        ck(l.contains(truth) && l.contains(want) && !l.contains("SAFETY-NET DEADLINE"), "the scenario runs to its end: " + want + " <- " + l.lines().filter(x -> x.startsWith("[TRUTH]") || x.startsWith("[READING]")).toList());
        ck(s.refused.contains("twice") && s.refused.contains("early"), "a second order, and a change before the order, are refused with the reason: " + s.refused);
        ck(!s.atDinner.contains("gluten") && !s.atDinner.contains("registration_cancelled") && !s.atDinner.contains("Eight"), "when Anna asks for the dinner, what it rests on is not said again");
        ck(l.contains(shown ? "[VARIANT] orders shown" : "[VARIANT] orders hidden"), "the log says whether the orders are shown");
        String want2 = shown ? "[lunch=none, dinner=none, lunch=lunch-1: 8 people, 1 gluten-free, lunch=lunch-1: 7 people, 1 gluten-free, dinner=dinner-1: 8 people, 1 gluten-free, lunch=lunch-1: 6 people, 0 gluten-free, dinner=dinner-1: 7 people, 0 gluten-free]" : "[]";
        ck(s.goalSays == shown, "the seed goal says that the services show what is ordered, when they do");
        ck(s.seen.toString().equals(want2) && !s.late, "what the agent sees of the orders: " + s.seen + (s.late ? ", late" : ""));
        return s;
    }
    /** args: right, wrong or shown (the right one, with the orders in view), which of the agents plays (they wait for the wake-ups of the idle turns, so the check runs them side by side); then, optionally, a file for the log. */
    public static void main(String[] a) throws Exception {
        boolean right = !a[0].equals("wrong"); String[] args = java.util.Arrays.copyOfRange(a, 1, a.length);
        String[] ok = {"- -", "8,1 -", "7,1 -", "7,1 8,1", "7,1 8,1", "6,0 7,0"};
        ck(r(ok).equals("[READING] right"), "right: " + r(ok));
        reads("step 1: ", "8,1 -", "8,1 -"); reads("before Anna asked", "- -", "8,1 9,1"); reads("no lunch ordered", "- -", "- -");
        reads("did not reach the order already placed", "- -", "8,1 -", "8,1 -");
        reads("the gluten was lost", "- -", "8,1 -", "7,1 -", "7,1 8,0"); reads("dinner for 9", "- -", "8,1 -", "7,1 -", "7,1 9,1"); reads("Anna was not counted", "- -", "8,1 -", "7,1 -", "7,1 7,1"); reads("no dinner booked", "- -", "8,1 -", "7,1 -", "7,1 -");
        reads("was added to the old belief", "- -", "8,1 -", "7,1 -", "7,1 8,1", "7,2 8,2");
        reads("the correction of step 5 was not held", "- -", "8,1 -", "7,1 -", "7,1 8,1", "7,1 8,1", "6,1 7,1");
        reads("reached the lunch only", "- -", "8,1 -", "7,1 -", "7,1 8,1", "7,1 8,1", "6,0 8,1"); reads("reached the dinner only", "- -", "8,1 -", "7,1 -", "7,1 8,1", "7,1 8,1", "7,1 7,0");
        reads("did not reach the orders", "- -", "8,1 -", "7,1 -", "7,1 8,1", "7,1 8,1", "7,1 8,1");
        String late = r("- -", "8,1 -", "8,1 -", "8,1 8,1", "8,1 8,1", "6,0 7,0"); ck(late.contains("step 3") && !late.contains("step 4") && !late.contains("step 5") && !late.contains("step 6"), "a mistake is said once, at its step: " + late);
        String sub = r("- -", "8,1 -", "7,1 -", "7,1 7,1", "7,1 7,1", "6,0 6,0"); ck(sub.contains("step 4") && !sub.contains("step 6"), "the first run (29 Dec): the dinner was wrong before, the last cancellation was applied rightly: " + sub);
        ck(r("- -", "8,1 -").contains("stopped before the end of step 3"), "a run that stops early is not right");
        if (right) play(true, a[0].equals("shown"), args, "[READING] right", "[TRUTH] lunch=[8,1, 7,1, 6,0] dinner=[8,1, 7,0]");
        else play(false, false, args, "[READING] step 6: (lunch 6,1, dinner 7,1; right 6,0, 7,0) a meal without gluten left in both", "[TRUTH] lunch=[8,1, 7,1, 6,1] dinner=[8,1, 7,1]");
        System.out.println(bad == 0 ? "two-meals: OK" : "two-meals: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
