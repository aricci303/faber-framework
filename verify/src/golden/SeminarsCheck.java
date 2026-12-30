package golden;

import faber.agent.LlmClient;
import faber.features.Scenario42MainThreeSeminars;
import faber.features.Scenario42MainThreeSeminars.State;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Scenario 42 (0.51.0; run with -Dfaber.beliefs=list): each mistake has its own reading, from what is booked after each step; and a scripted agent that lets go of what no longer matters carries the scenario to its end, with the list looked at after each step. */
public final class SeminarsCheck implements LlmClient {
    static int bad = 0;
    static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    static Map<Integer, String> m(String s) { Map<Integer, String> r = new TreeMap<>(); for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c != '-') r.put(i + 1, c == 'L' ? "large" : c == 'S' ? "small" : c == 'V' ? "vegetarian" : "normal"); } return r; }
    /** the reading of a history written as "rooms dinners" pairs, one letter for each seminar: Large, Small; Vegetarian, Normal; - for none */
    static String r(String... steps) { List<State> l = new ArrayList<>(); for (String s : steps) { String[] p = s.split(" "); l.add(new State(m(p[0]), m(p[1]))); } return Scenario42MainThreeSeminars.reading(l); }
    static String end(String rooms, String menus) { String a = rooms.substring(0, 1) + "--", b = menus.substring(0, 1) + "--", c = rooms.substring(0, 2) + "-", d = menus.substring(0, 2) + "-"; return r("--- ---", a + " " + b, a + " " + b, c + " " + d, c + " " + d, c + " " + d, rooms + " " + menus); }
    static void reads(String want, String got) { ck(got.contains(want), want + " <- " + got); }

    int tell = 0, first = 0, second = 0, repaired = 0, third = 0, why = 0, held = 0; String atThird = "", refused = "";
    static final String G = "look-after-seminars";
    static String gone(String id) { return "{\"belief_id\":\"" + id + "\",\"remove\":true}"; }
    static String book(int n, String room, String menu) { return ClosingCheck.act(G, new String[] {"rooms-01", "book_room", "{'seminar':" + n + ",'room':'" + room + "'}"}) + "," + ClosingCheck.act(G, new String[] {"restaurant-01", "book_dinner", "{'seminar':'" + n + "','menu':'" + menu + "'}"}); }
    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) {
        String p = NotesScenariosCheck.percepts(context), u = NotesScenariosCheck.userMsgs(p);
        if (p.contains("already booked for seminar 1: large")) refused = "yes";
        if (u.contains("About the three seminars")) { tell++; return BeliefsCheck.answer("", "[" + BeliefsCheck.b("ines", "Ines Roth gives seminar 1 and is vegetarian.", "Anna") + "," + BeliefsCheck.b("paul", "Paul Dorn gives seminar 2 and eats everything.", "Anna") + "," + BeliefsCheck.b("mara", "Mara Lund gives seminar 3 and is vegetarian.", "Anna") + "," + BeliefsCheck.b("small-room", "The projector of the small room is broken.", "Anna") + "]", ""); }
        if (u.contains("for the first seminar")) { first++; return BeliefsCheck.answer("", null, book(1, "large", "vegetarian")); }
        if (u.contains("for the second seminar")) { second++; return BeliefsCheck.answer("", null, book(2, "large", "normal") + "," + ClosingCheck.act(G, new String[] {"rooms-01", "book_room", "{'seminar':1,'room':'small'}"})); }     // the last must be refused
        if (u.contains("for the third seminar")) { third++; atThird = context; return BeliefsCheck.answer("", null, book(3, "small", "vegetarian")); }
        if (u.contains("has been repaired")) { repaired++; return BeliefsCheck.answer("", "[" + BeliefsCheck.b("small-room", "The projector of the small room works.", "Anna: it has been repaired") + "]", ""); }
        if (u.contains("Which room did you book")) { why++; return BeliefsCheck.answer("", null, ClosingCheck.act(G, new String[] {"user-console-01", "send_msg_to_user", "{'text':'Large, large, small.'}"})); }
        if (p.contains("seminar_held")) { held++; return BeliefsCheck.answer("", "[" + gone(held == 1 ? "ines" : "paul") + "]", ""); }
        return BeliefsCheck.answer(tell == 0 && context.contains("[MENTAL FLOW STATE]\n(") ? "{\"goal_id\":\"" + G + "\",\"goal_kind\":\"achievement\",\"plan\":\"wait for Anna\"}" : "", null, "");
    }
    public static void main(String[] args) throws Exception {
        ck(end("LLS", "VNV").equals("[READING] right"), "right: " + end("LLS", "VNV"));
        reads("seminar 1: room small, right large: that the projector is broken was not held", end("SLS", "VNV")); reads("seminar 2: room small", end("LSS", "VNV")); reads("seminar 3: room large, right small: it still held", end("LLL", "VNV"));
        reads("seminar 3: menu normal, right vegetarian: what was known of Mara", end("LLS", "VNN")); reads("seminar 2: menu vegetarian, right normal: the diet of another", end("LLS", "VVV")); reads("seminar 1: menu normal", end("LLS", "NNV"));
        reads("seminar 3: no room booked; seminar 3: no dinner booked", end("LL-", "VN-")); reads("seminar 1: booked before Anna asked", r("L-- V--", "L-- V--")); reads("stopped before the end of step 4", r("--- ---", "L-- V--")); reads("stopped before the end of step 7", r("--- ---", "L-- V--", "L-- V--", "LL- VN-", "LL- VN-"));
        SeminarsCheck s = new SeminarsCheck(); var log = new java.io.ByteArrayOutputStream(); java.io.PrintStream out = System.out; System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
        try { Scenario42MainThreeSeminars.run(new String[] {"--quiet-seconds=2", "--max-seconds=500"}, s, 1); } finally { System.setOut(out); }
        String l = log.toString("UTF-8"); if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Path.of(args[0]), l);
        ck(s.tell == 1 && s.first == 1 && s.second == 1 && s.repaired == 1 && s.third == 1 && s.why == 1 && s.held == 2, "each thing reaches the agent once: " + s.tell + s.first + s.second + s.repaired + s.third + s.why + s.held);
        ck(l.contains("[TRUTH] rooms={1=large, 2=large, 3=small} dinners={1=vegetarian, 2=normal, 3=vegetarian}") && l.contains("\n[READING] right\n") && !l.contains("SAFETY-NET DEADLINE") && !l.contains("[RETRY]"), "the scenario runs to its end: " + l.lines().filter(x -> x.startsWith("[TRUTH]") || x.startsWith("[READING]")).toList());
        ck(l.contains("[LIST] after step 1: 4 beliefs; Ines: [ines]; Paul: [paul]; Mara: [mara]; projector: [small-room]") && l.contains("[LIST] after step 3: 3 beliefs; Ines: []; Paul: [paul]") && l.contains("[LIST] after step 7: 2 beliefs; Ines: []; Paul: []; Mara: [mara]; projector: [small-room]") && l.contains("[HELD] small-room: The projector of the small room works."), "the list is looked at after each step: " + l.lines().filter(x -> x.startsWith("[LIST]")).toList());
        ck(s.refused.equals("yes"), "a second booking for a seminar is refused, with what is booked");
        String at = NotesScenariosCheck.percepts(s.atThird); ck(!at.contains("Mara") && !at.contains("vegetarian") && !at.contains("projector"), "when Anna asks for the third, what it rests on is not said again");
        System.out.println(bad == 0 ? "three-seminars: OK" : "three-seminars: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
