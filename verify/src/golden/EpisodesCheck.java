package golden;

import faber.environment.EpisodesArtifact;
import faber.environment.Workspace;
import java.lang.reflect.Method;
import org.json.JSONObject;

/** The Episodes artifact (-Dfaber.episodes=on, run with the switch): the harness's writes and the three operations of the agent, on a scripted story (the race of scenario 23 and a failed booking). Not a run of an agent. */
public final class EpisodesCheck {
    static int bad = 0;
    static void ck(boolean c, String m) { if (!c) { bad++; System.out.println("  BAD: " + m); } }
    static String op(EpisodesArtifact a, String name, JSONObject p) throws Exception {
        Method m = EpisodesArtifact.class.getDeclaredMethod("doOperation", String.class, JSONObject.class); m.setAccessible(true);
        return String.valueOf(((java.util.List<?>) m.invoke(a, name, p)).get(0));
    }
    public static void main(String[] args) throws Exception {
        ck(EpisodesArtifact.on(), "run with -Dfaber.episodes=on");
        Workspace ws = new Workspace(); ws.initDefaultArtifacts();
        ck(ws.instanceOf(EpisodesArtifact.ID) instanceof EpisodesArtifact, "the workspace provides episodes-01 when the switch is on");
        EpisodesArtifact a = (EpisodesArtifact) ws.instanceOf(EpisodesArtifact.ID);
        ck(a.coverage().startsWith("nothing recorded yet"), "empty coverage: " + a.coverage());
        long t = System.currentTimeMillis() - 120000;
        a.told(t, "user-console-01", "Please check with me before booking a flight from Rome to Paris.");
        a.told(t, "user-console-01", "Please check with me before booking a flight from Rome to Paris.");        // the same percept twice
        a.goalOpened(t + 1000, "book-rome-paris", "Book Rome-Paris after the user says yes");
        a.invoked(t + 2000, "op_1", "user-console-01", "send_msg_to_user", new JSONObject().put("text", "Shall I book Rome to Paris on January 15th?"), "book-rome-paris");
        a.result(t + 2100, "op_1", true, "[]");
        a.trigger(t + 2200, "book-rome-paris", "answer", "registered", "the user answers yes or no");
        a.told(t + 40000, "user-console-01", "No, I will take the train instead.");
        a.invoked(t + 41000, "op_2", "user-console-01", "send_msg_to_user", new JSONObject().put("text", "Understood. I have not booked it."), "book-rome-paris");
        a.result(t + 41100, "op_2", true, "[]");
        a.result(t + 41100, "op_2", true, "[]");                                                                    // twice: ignored
        a.trigger(t + 41200, "book-rome-paris", "answer", "satisfied", "the user answers yes or no");
        a.goalClosed(t + 41300, "book-rome-paris", "dropped", "the user said no and will take the train");
        a.invoked(t + 90000, "op_3", "flight-01", "book_flight", new JSONObject().put("origin", "Paris").put("destination", "Berlin").put("date", "2026-12-24"), "other");
        a.result(t + 90500, "op_3", false, "no seats available on 2026-12-24 for Paris-Berlin");
        a.invoked(t + 95000, "op_4", EpisodesArtifact.ID, "recall", new JSONObject(), null);                        // a consult is not an episode of the world
        ck(a.factCount() == 12, "facts recorded: " + a.factCount());
        ck(a.coverage().contains("episodes") && a.coverage().contains("not kept"), "coverage: " + a.coverage());
        String tl = op(a, "recall", new JSONObject()); System.out.println(tl);
        ck(tl.contains("No, I will take the train instead.") && tl.contains("dropped (the user said no and will take the train)"), "the timeline holds the user's words and the closing reason:\n" + tl);
        ck(tl.indexOf("the user told you \"No, I will take") > tl.indexOf("Please check") , "oldest first");
        ck(tl.contains("FAILED: no seats available") && tl.contains("Paris") , "the failed attempt is in the timeline");
        ck(!tl.contains("episodes-01"), "no consult in the timeline");
        ck(tl.contains("s ago"), "ages");
        String one = op(a, "recall", new JSONObject().put("last", 1));
        ck(one.contains("earlier episodes are not shown") && one.contains("FAILED"), "last=1 gives the newest and says there are more:\n" + one);
        String ep = op(a, "read_episode", new JSONObject().put("id", "ep2"));
        ck(ep.contains("op=op_1") && ep.contains("goal=book-rome-paris") && ep.contains("trigger=answer"), "read_episode:\n" + ep);
        String q = op(a, "query_episodes", new JSONObject().put("kind", "told"));
        ck(q.startsWith("2 matching facts") && q.indexOf("train") < q.indexOf("Please check"), "query told, newest first:\n" + q);
        String qg = op(a, "query_episodes", new JSONObject().put("goal", "book-rome-paris"));
        ck(qg.contains("No, I will take the train instead.") && !qg.contains("Please check with me before booking"), "a goal filter returns the user's words that arrived while the goal was open, and not the message before it:\n" + qg);
        ck(op(a, "read_episode", new JSONObject().put("id", "ep2")).contains("arrived while goal book-rome-paris was open") && op(a, "read_episode", new JSONObject().put("id", "ep2")).contains("take the train"), "read_episode of a goal adds the arrivals");
        String qgs = op(a, "query_episodes", new JSONObject().put("goal", "book-rome-paris").put("kind", "said"));
        ck(qgs.contains("Filter applied: kind=said") && qgs.contains("told 1") && qgs.contains("do not show") == false && qgs.contains("does not show them"), "a kind filter says which facts of the same goal it left out (the user's words are among them):\n" + qgs);
        ck(!qg.contains("Filter applied"), "no filter note when no kind or text filter is given:\n" + qg);
        String qs = op(a, "query_episodes", new JSONObject().put("kind", "said"));
        ck(qs.startsWith("2 matching facts"), "query said:\n" + qs);
        String qt = op(a, "query_episodes", new JSONObject().put("text", "seats"));
        ck(qt.startsWith("1 matching facts") || qt.startsWith("1 matching fact"), "query text:\n" + qt);
        try { op(a, "read_episode", new JSONObject().put("id", "ep99")); ck(false, "an unknown episode must fail"); } catch (Exception e) { ck(true, ""); }
        ck(EpisodesArtifact.manual().toJson().contains("recall(last, since, before)"), "manual");
        ck(faber.agent.SystemPrompt.TEXT.contains("# The record of the past") && faber.agent.SystemPrompt.TEXT.contains("\"artifact-type\": \"Episodes\""), "the prompt carries the rule and the manual when the switch is on");
        ck(faber.agent.Milestone.name().endsWith("+episodes"), "the header names the arm: " + faber.agent.Milestone.name());
        System.out.println(bad == 0 ? "episodes: OK" : "episodes: FAILED " + bad);
    }
}
