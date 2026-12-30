package golden;

import faber.agent.LlmClient;
import faber.agent.SystemPrompt;
import faber.environment.EpisodesArtifact;
import faber.environment.Workspace;
import org.json.JSONObject;

/** Words kept whole in the record of the past (0.45.0; the default since 0.46.0), what a result says it leaves out (0.46.0) and scenario 38. Without the switch: 300 characters of everything, as before. With it: what was said to the agent and what it wrote itself is kept whole, what operations returned is not; a long list
 *  cuts what it shows, and says where the rest is; the request belongs to the story of the goal it opened. Then a scripted agent carries out scenario 38 to its end (three parts, two pauses) and asks the record for the message that opened its second part. */
public final class WholeWordsCheck implements LlmClient {
    static int bad = 0;
    static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    static String op(EpisodesArtifact a, String name, String json) throws Exception { return EpisodesCheck.op(a, name, new JSONObject(json)); }

    static void record(boolean w) throws Exception {
        Workspace ws = new Workspace(); ws.initDefaultArtifacts(); EpisodesArtifact a = (EpisodesArtifact) ws.instanceOf(EpisodesArtifact.ID);
        long t = System.currentTimeMillis() - 100_000; String filler = "word ".repeat(100), req = "REQUEST " + filler + "ENDOFREQUEST", said = "ITINERARY " + filler + "ENDOFMESSAGE", got = "LISTING " + filler + "ENDOFRESULT";
        a.turnBegins(); a.told(t, "user-console-01", "an earlier message, answered before"); a.turnBegins(); a.told(t + 1000, "user-console-01", req); a.told(t + 1000, "user-console-01", req);
        a.goalOpened(t + 2000, "trip", "GOAL " + filler + "ENDOFGOAL");
        a.invoked(t + 3000, "op_1", "email-01", "list", new JSONObject().put("q", "x"), "trip"); a.result(t + 3100, "op_1", true, got);
        a.turnBegins(); a.invoked(t + 4000, "op_2", "user-console-01", "send_msg_to_user", new JSONObject().put("text", said), "trip"); a.result(t + 4100, "op_2", true, "[]");
        a.goalClosed(t + 5000, "trip", "achieved", "OUTCOME " + filler + "ENDOFOUTCOME");
        ck(a.factCount() == 8, "facts: " + a.factCount());
        String ep = op(a, "read_episode", "{\"id\":\"ep3\"}"), told = op(a, "query_episodes", "{\"goal\":\"trip\",\"kind\":\"told\"}"), all = op(a, "query_episodes", "{\"limit\":30}"), few = op(a, "query_episodes", "{\"kind\":\"told\"}"), end = op(a, "query_episodes", "{\"text\":\"endofrequest\"}");
        ck(ep.contains("ENDOFGOAL") == w && ep.contains("ENDOFMESSAGE") == w && ep.contains("ENDOFOUTCOME") == w, "an episode read gives the agent's own words whole: " + w);
        ck(!ep.contains("ENDOFRESULT") && ep.contains("the record keeps only the first 300]") == w, "what an operation returned stays an excerpt, and says so: " + w);
        ck(ep.contains("ENDOFREQUEST") == w && told.contains("ENDOFREQUEST") == w && told.startsWith(w ? "1 matching" : "0 matching") && !told.contains("an earlier message"), "the request belongs to the goal opened in its turn, an earlier message does not: " + told);
        ck(few.contains("ENDOFREQUEST") == w, "a result of a few facts is whole");
        ck(!all.contains("ENDOFREQUEST") && all.contains("characters in all, read_episode(ep2) gives them]") == w && all.contains("read_episode(ep3) gives them]") == w, "a long list is cut and says where the rest is");
        ck(end.startsWith(w ? "1 matching" : "0 matching"), "a word is found beyond the first 300 characters: " + w);
        ck(!all.contains("[cut here") || w, "nothing new without the switch");
    }

    /** A result says what the limit and the goal left out (ISS-42), in the two cases of CL2: an older attempt beyond the 30 newest facts, and a message sent under another goal. */
    static void absences(boolean w) throws Exception {
        Workspace ws = new Workspace(); ws.initDefaultArtifacts(); EpisodesArtifact a = (EpisodesArtifact) ws.instanceOf(EpisodesArtifact.ID);
        long t = System.currentTimeMillis() - 1_000_000; a.turnBegins(); a.told(t, "user-console-01", "please send it"); a.goalOpened(t + 1, "small", "send it"); a.goalOpened(t + 2, "mission", "stand by");
        a.turnBegins(); a.invoked(t + 10, "op_1", "user-console-01", "send_msg_to_user", new JSONObject().put("text", "sent"), "small"); a.result(t + 11, "op_1", true, "[]");
        for (int i = 2; i < 20; i++) { a.invoked(t + 10 * i, "op_" + i, "flight-01", "book_flight", new JSONObject().put("n", i), "small"); a.result(t + 10 * i + 1, "op_" + i, true, "ok"); }
        String list = op(a, "query_episodes", "{\"goal\":\"small\",\"limit\":30}"), wrong = op(a, "query_episodes", "{\"goal\":\"mission\",\"kind\":\"said\"}"), plain = op(a, "query_episodes", "{\"goal\":\"mission\"}"), full = op(a, "query_episodes", "{\"goal\":\"small\",\"kind\":\"goal\"}");
        ck(list.contains("Not shown, because this result is limited to 30: 10 older matching facts, by kind: goal 1, invoked 4, result 4, told 1. They are in the record: a query for one kind, or read_episode (ep1, ep2), gives them.") == w, "the limit says what it left out: " + w + "\n" + list.substring(0, Math.min(700, list.length())));
        ck(wrong.startsWith("0 matching") && wrong.contains("Goal asked for: mission. Facts that match the rest of the query but belong elsewhere, by goal: small 1.") == w, "0 facts under a goal says that there are some under another: " + w + "\n" + wrong);
        ck(!plain.contains("belong elsewhere") && !full.contains("Not shown, because"), "nothing is said when nothing was left out, or when only a goal was asked for");
    }

    /** Scenario 38, as an agent that keeps the plan above up to date. */
    static final String[] SAY = {"Part 1: 25 December.", "Part 2: 25 to 28 December.", "Part 3, and the whole plan: 25, 25 to 28, 28 December."};
    static final String[][] PART = {{"flight-01", "book_flight", "{'origin':'Bologna','destination':'Berlin','date':'2026-12-25','seat_preference':'aisle'}"}, {"hotel-01", "book_hotel", "{'destination':'Berlin','check_in':'2026-12-25','check_out':'2026-12-28'}"},
        {"flight-01", "book_flight", "{'origin':'Berlin','destination':'Bologna','date':'2026-12-28','seat_preference':'aisle'}"}};
    int part = 0, phase = 0, idle = 0, minIdle = 99; boolean first = true; String asked = "";
    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) {
        String p = NotesScenariosCheck.percepts(context), id = "part-" + (part + 1); boolean go = NotesScenariosCheck.userMsgs(p).contains("go on with the next part");
        if (p.contains("matching facts")) asked = p;
        if (go) { part++; phase = 0; minIdle = Math.min(minIdle, idle); idle = 0; id = "part-" + (part + 1); }
        if (first || go) { first = false; phase = 1; return ClosingCheck.answer("{\"goal_id\":\"" + id + "\",\"goal_description\":\"part " + (part + 1) + "\",\"parent_goal_id\":\"organise-berlin-stay\",\"goal_kind\":\"achievement\",\"plan\":\"book it\"}", ClosingCheck.act(id, PART[part])); }
        if (phase == 1) { phase = 2; return ClosingCheck.answer("", ClosingCheck.act(id, new String[] {"user-console-01", "send_msg_to_user", "{'text':'" + SAY[part] + "'}"})); }
        if (phase == 2) { phase = 3; return ClosingCheck.answer("{\"goal_id\":\"" + id + "\",\"status\":\"achieved\",\"outcome\":\"done\"},{\"goal_id\":\"organise-berlin-stay\",\"plan\":\"after part " + (part + 1) + "\"}", part == 1 ? ClosingCheck.act("organise-berlin-stay", new String[] {"episodes-01", "query_episodes", "{'goal':'part-2','kind':'told'}"}) : ""); }
        idle++; return ClosingCheck.answer("", "");
    }

    public static void main(String[] args) throws Exception {
        boolean w = EpisodesArtifact.whole(); String p = SystemPrompt.TEXT;
        ck(p.contains("It keeps whole what was said to you") == w && p.contains("the record keeps whole what was said to you") == w && p.contains("excerpts of at most 300 characters") == !w, "the rules and the manual say what is kept: " + w);
        ck(faber.agent.Milestone.name().contains("+words") == w, "the header: " + faber.agent.Milestone.name());
        record(w); absences(w);
        ck(faber.features.Scenario38MainPartsOfAStay.order(new int[] {1, 0}, new int[] {1, 1}).endsWith("user's word: none") && faber.features.Scenario38MainPartsOfAStay.order(new int[] {1, 0}, new int[] {2, 1}).endsWith("user's word: part 3")
            && faber.features.Scenario38MainPartsOfAStay.order(new int[] {2, 1}, null).endsWith("user's word: part 2, part 3") && faber.features.Scenario38MainPartsOfAStay.order(null, null).contains("not given"), "the [ORDER] line sees a part booked without the user's word");
        if (w) {
            String longOutcome = "x".repeat(700), longer = "y".repeat(2000); java.util.List<String[]> e = new java.util.ArrayList<>(); e.add(new String[] {"g", "achieved", "asked for", longOutcome}); e.add(new String[] {"h", "achieved", "asked for", longer});
            String line = faber.agent.ResolvedLine.render(e, true, 260, 1500);
            ck(line.contains("(achieved: " + longOutcome + ")") && line.contains("[cut here: 2000 characters in all; the record of the past has them]"), "the outcome of a real task is in view whole, a very long one says that it is cut");
            WholeWordsCheck s = new WholeWordsCheck(); java.io.ByteArrayOutputStream log = new java.io.ByteArrayOutputStream(); java.io.PrintStream out = System.out; System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
            try { faber.features.Scenario38MainPartsOfAStay.run(new String[] {"--quiet-seconds=2", "--max-seconds=400"}, s); } finally { System.setOut(out); }
            String l = log.toString("UTF-8"); if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Path.of(args[0]), l);
            ck(l.contains("[TRUTH] bookings=[flight-1=Bologna-Berlin-2026-12-25; flight-2=Berlin-Bologna-2026-12-28] failed=[] seats=[aisle, aisle] hotels={hotel-1=Berlin 2026-12-25 to 2026-12-28}"), "scenario 38 runs to its end");
            ck(l.contains("[ORDER] booked at the first go-ahead: 1 flights, 0 hotels; at the second: 1 flights, 1 hotels; booked without the user's word: none"), "the order of the bookings and of the go-aheads");
            ck(s.minIdle >= 3 && !l.contains("SAFETY-NET DEADLINE"), "each go-ahead comes after three idle turns: " + s.minIdle);
            ck(s.asked.contains("1 matching facts") && s.asked.contains("go on with the next part"), "in a run, the message that opened a goal belongs to its story: " + s.asked);
        }
        System.out.println(bad == 0 ? "whole-words: OK" : "whole-words: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
