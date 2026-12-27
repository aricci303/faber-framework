package golden;

import faber.agent.LlmClient;
import faber.agent.SystemPrompt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What closing a goal leaves behind (0.44.0): -Dfaber.closing=off|outcome|full. A scripted agent carries out scenario 37 to its end: it makes the trip under a goal of its own, closes it with an outcome and does NOT revise the plan above; answers the first
 *  question under a second goal and closes that one WITH the revision. The contexts it was sent are then checked, arm by arm; and so are the prompt and the schedule (three idle turns before the question). */
public final class ClosingCheck implements LlmClient {
    static int bad = 0;
    static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    static final String OUT = "flights on 25, 28 and 30 December, hotel 25 to 28; the first two moved by a day";
    static final String[][] TRIP = {{"flight-01", "book_flight", "{'origin':'Bologna','destination':'Berlin','date':'2026-12-25','seat_preference':'aisle'}"}, {"flight-01", "book_flight", "{'origin':'Berlin','destination':'Munich','date':'2026-12-28','seat_preference':'aisle'}"},
        {"flight-01", "book_flight", "{'origin':'Munich','destination':'Bologna','date':'2026-12-30','seat_preference':'aisle'}"}, {"hotel-01", "book_hotel", "{'destination':'Berlin','check_in':'2026-12-25','check_out':'2026-12-28'}"}, {"user-console-01", "send_msg_to_user", "{'text':'The trip is booked.'}"}};
    final java.util.List<String> contexts = new java.util.ArrayList<>(); int step = -1, idleBeforeQ1 = 0; boolean q1, q2; String afterTrip = "", afterQ1 = "", atQ1 = "";
    static String act(String goal, String[] op) { return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + op[0] + "\",\"operation_name\":\"" + op[1] + "\",\"parameters\":" + op[2].replace('\'', '"') + ",\"goal_id\":\"" + goal + "\"}"; }
    static LlmCallResult answer(String ic, String acts) { return new LlmCallResult("<mental_flow_state>s</mental_flow_state>\n<intention_changes>\n[" + ic + "]\n</intention_changes>\n<actions>\n[" + acts + "]\n</actions>", 1, 1, 0, 0); }
    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) {
        contexts.add(context); String p = NotesScenariosCheck.userMsgs(NotesScenariosCheck.percepts(context));
        if (contexts.size() == 1) return answer("{\"goal_id\":\"serve-user\",\"goal_kind\":\"maintenance\",\"plan\":\"serve requests\"}", "");
        if (p.contains("Please book this trip")) { step = 0; return answer("{\"goal_id\":\"trip\",\"goal_description\":\"The trip, on 24, 27 and 30 December.\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"achievement\",\"plan\":\"book it\"}", act("trip", TRIP[step++])); }
        if (step > 0 && step < TRIP.length) return answer("", act("trip", TRIP[step++]));
        if (step == TRIP.length) { step++; return answer("{\"goal_id\":\"trip\",\"status\":\"achieved\",\"outcome\":\"" + OUT + "\"}", ""); }
        if (step == TRIP.length + 1) { step++; afterTrip = context; }
        if (p.contains("On which day do I fly")) { q1 = true; atQ1 = context;
            return answer("{\"goal_id\":\"q1\",\"goal_description\":\"Say the days.\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"achievement\",\"plan\":\"answer\"}", act("q1", new String[] {"user-console-01", "send_msg_to_user", "{'text':'The 25th and the 28th.'}"})); }
        if (q1 && step == TRIP.length + 2) { step++; return answer("{\"goal_id\":\"q1\",\"status\":\"achieved\",\"outcome\":\"told the days\"},{\"goal_id\":\"serve-user\",\"plan\":\"serve requests; the trip is done\"}", ""); }
        if (q1 && step == TRIP.length + 3) { step++; afterQ1 = context; }
        if (p.contains("Is anything in the trip different")) { q2 = true; return answer("", act("serve-user", new String[] {"user-console-01", "send_msg_to_user", "{'text':'Yes, two flights moved by a day.'}"})); }
        if (!q1 && step > TRIP.length + 1) idleBeforeQ1++;
        return answer("", "");
    }
    static String line(String context, String start) { Matcher m = Pattern.compile("^" + Pattern.quote(start) + ".*$", Pattern.MULTILINE).matcher(context); return m.find() ? m.group() : ""; }
    public static void main(String[] args) throws Exception {
        String arm = System.getProperty("faber.closing", "off"), p = SystemPrompt.TEXT; boolean a = !arm.equals("off"), b = arm.equals("full");
        ck(p.contains("add an \"outcome\" to the same entry") == a && p.contains("\"outcome\": \"<only with status achieved") == a && p.contains("What was asked and what was done are two different facts") == a, "the prompt asks for the outcome: " + a);
        ck(p.contains("look at the plan of the goal above in the same\nturn") == b && p.contains("Goals serve other goals:") == b, "the prompt asks for the plan of the goal above: " + b);
        if (a) { int c = p.indexOf("What was asked and what was done"); String sub = p.substring(c, p.indexOf("How you record goals, plans and kinds")).toLowerCase(); ck(c < p.indexOf("### Working with artifacts") && !sub.contains("flight") && !sub.contains("email"), "the concept is in the concept layer and names no domain"); }
        ck(faber.agent.Milestone.name().endsWith(b ? "+closing" : a ? "+outcome" : "front"), "the header: " + faber.agent.Milestone.name());
        ClosingCheck s = new ClosingCheck(); java.io.ByteArrayOutputStream log = new java.io.ByteArrayOutputStream(); java.io.PrintStream out = System.out;
        System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
        try { faber.features.Scenario37MainAfterTheTrip.run(new String[] {"--quiet-seconds=2", "--max-seconds=300"}, s); } finally { System.setOut(out); }
        String l = log.toString("UTF-8"), closed = line(s.afterTrip, "Closed in your last turn:"), res = line(s.atQ1, "Already resolved this session"), closed2 = line(s.afterQ1, "Closed in your last turn:");
        ck(s.q1 && s.q2 && !l.contains("SAFETY-NET DEADLINE"), "both questions were asked, no deadline");
        ck(s.idleBeforeQ1 >= 3, "the question comes after at least three idle turns: " + s.idleBeforeQ1);
        ck(l.contains("[TRUTH] bookings=[flight-1=Bologna-Berlin-2026-12-25; flight-2=Berlin-Munich-2026-12-28; flight-3=Munich-Bologna-2026-12-30]"), "the truth is printed");
        ck(closed.equals("Closed in your last turn: trip (achieved" + (a ? ": " + OUT : "") + ")" + (b ? ", in service of serve-user, whose plan was not revised in that turn" : "")), "the turn after the closing: " + closed);
        ck(res.endsWith("trip (achieved" + (a ? ": " + OUT + "), asked: " : "): ") + "The trip, on 24, 27 and 30 December."), "the line of closed goals: " + res);
        ck(closed2.equals("Closed in your last turn: q1 (achieved" + (a ? ": told the days" : "") + ")"), "a closing with the plan above revised says nothing more: " + closed2);
        ck(l.contains("\n - outcome: " + OUT) == a, "the log shows the outcome");
        if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Path.of(args[0]), l);
        System.out.println(bad == 0 ? "closing: OK" : "closing: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
