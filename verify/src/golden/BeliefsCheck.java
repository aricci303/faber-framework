package golden;

import faber.agent.Beliefs;
import faber.agent.LlmClient;
import faber.agent.PlanResult;
import faber.agent.SystemPrompt;
import faber.features.Scenario39MainWorkshopLunch;
import java.util.List;

/** Beliefs in one list (0.51.0, -Dfaber.beliefs=list): what is read of the block (leniently, and it can be missing), what the prompt says, and what a scripted agent sees in scenario 39: the whole list in every turn, apart from the goals; one revised under the same id, in its place; one removed; none that leaves when a goal closes. */
public final class BeliefsCheck implements LlmClient {
    static int bad = 0;
    static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    static LlmCallResult answer(String ic, String bc, String acts) { return new LlmCallResult("<mental_flow_state>s</mental_flow_state>\n<intention_changes>\n[" + ic + "]\n</intention_changes>\n" + (bc == null ? "" : "<belief_changes>\n" + bc + "\n</belief_changes>\n") + "<actions>\n[" + acts + "]\n</actions>", 1, 1, 0, 0); }
    static List<Beliefs.Change> read(String block) { return PlanResult.parse(answer("", block, "").output()).getBeliefChanges(); }
    static String refused(String beliefs) { try { read(beliefs); return ""; } catch (IllegalStateException e) { return e.getMessage(); } }
    static final String G = "look-after-workshop";
    static String b(String id, String text, String because) { return "{\"belief_id\":\"" + id + "\",\"belief\":\"" + text + "\",\"because\":\"" + because + "\"}"; }
    int step = 0; String afterTell = "", afterCancel = "", afterQuiet = "", afterClose = "", later = "";
    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) {
        String p = NotesScenariosCheck.percepts(context), u = NotesScenariosCheck.userMsgs(p);
        if (step == 0) { step = 1; return answer("{\"goal_id\":\"" + G + "\",\"goal_kind\":\"achievement\",\"plan\":\"wait for Anna\"}", null, ""); }
        if (u.contains("Six people are coming")) { step = 2; return answer("", "[" + b("guests", "Six people are coming.", "Anna said so") + "," + b("diet", "Paolo Riva is vegetarian.", "Anna said so") + "," + b("train", "The train was late.", "Anna said so") + "]", ""); }
        if (step == 2) { step = 3; afterTell = context; return answer("", "[{\"belief_id\":\"train\",\"remove\":true}]", ""); }
        if (p.contains("registration_cancelled")) { step = 4; return answer("", "[" + b("guests", "Five people are coming.", "Anna said six; Paolo Riva cancelled") + "," + b("diet", "Nobody is vegetarian.", "only Paolo Riva was") + "]", ""); }
        if (step == 4) { step = 5; afterCancel = context; }
        if (u.contains("order the lunch for the workshop now")) { step = 6; afterQuiet = context;
            return answer("{\"goal_id\":\"lunch\",\"goal_description\":\"Order the lunch.\",\"parent_goal_id\":\"" + G + "\",\"goal_kind\":\"achievement\",\"plan\":\"order\"}", b("place", "They eat in the room of the workshop.", "I assume it"),
                ClosingCheck.act("lunch", new String[] {"catering-01", "order_lunch", "{'people':5,'vegetarian':0,'room':'A3'}"})); }
        if (step == 6 && p.contains("operation_completed")) { step = 7; return answer("{\"goal_id\":\"lunch\",\"status\":\"achieved\",\"outcome\":\"ordered\"}", "", ""); }
        if (step == 7) { step = 8; afterClose = context; return answer("", "[]", ""); }
        if (step == 8) { step = 9; later = context; }
        if (u.contains("why that number")) return answer("", null, ClosingCheck.act(G, new String[] {"user-console-01", "send_msg_to_user", "{'text':'Five: six, and Paolo Riva cancelled.'}"}));
        return answer("", null, "");
    }
    static String part(String c, String from, String to) { int i = c.indexOf(from), j = c.indexOf(to, i); return i < 0 ? "" : c.substring(i, j < 0 ? c.length() : j); }
    static String goals(String c) { return part(c, "[ONGOING INTENTIONS]", "[BELIEFS]"); }
    static String list(String c) { return part(c, "[BELIEFS]", "[MENTAL FLOW STATE]"); }
    public static void main(String[] args) throws Exception {
        boolean on = Beliefs.on(); String t = SystemPrompt.TEXT;
        ck(t.contains("### Beliefs: what you hold true") == on && t.contains("#### Beliefs: recording them, revising them, letting them go") == on && t.contains("</intention_changes>\n\n<belief_changes>") == on && t.contains("Three ideas, in this order") == on && t.contains("standing beliefs") == !on, "the prompt: " + on);
        ck(faber.agent.Milestone.name().endsWith("+belief-list") == on, "the header: " + faber.agent.Milestone.name());
        if (!on) { ck(read("whatever").isEmpty() && read("[{\"x\":1}]").isEmpty() && read(null).isEmpty(), "without the switch the block is ignored"); }
        else {
            String c = t.substring(t.indexOf("### Beliefs: what you hold true"), t.indexOf("### Plans, and what they wait for")).toLowerCase();
            ck(!t.contains("boxes") && !t.contains("matters_for") && !t.contains("belief of a goal"), "nothing is left of the beliefs kept inside goals");
            for (String w : new String[] {"lunch", "workshop", "vegetarian", "guest", "room", "seminar", "dinner", "projector"}) ck(!c.contains(w), "the concept names no domain of the tests: " + w);
            ck(t.indexOf("### Beliefs: what you hold true") < t.indexOf("### Working with artifacts") && t.indexOf("#### Beliefs: recording") > t.indexOf("#### Revising a goal and its plan"), "the concept among the concepts, the rules among the rules");
            ck(read("[{\"belief_id\":\" two words \",\"belief\":\"x\\n y\"},{\"belief_id\":\"z\",\"remove\":true}]").equals(List.of(new Beliefs.Change("two words", "x y", null, false), new Beliefs.Change("z", null, null, true))), "read leniently");
            ck(read("{\"belief_id\":\"a\",\"belief\":\"x\"}").size() == 1 && read("[{\"belief_id\":\"a\",\"belief\":\"x\"},{\"belief_id\":\"a\",\"belief\":\"y\"}]").get(0).text().equals("y") && read("null").isEmpty() && read("[]").isEmpty() && read("").isEmpty() && read(null).isEmpty(), "a single object; the same id twice; nothing, or no block");
            ck(refused("[{\"belief_id\":\"a\"}]").contains("plain sentence") && refused("[{\"belief\":\"x\"}]").contains("belief_id") && refused("[\"x\"]").contains("must be an object") && refused("[{").contains("not a valid JSON array"), "what says nothing is sent back with the reason");
            BeliefsCheck s = new BeliefsCheck(); java.io.ByteArrayOutputStream log = new java.io.ByteArrayOutputStream(); java.io.PrintStream out = System.out; System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
            try { Scenario39MainWorkshopLunch.run(new String[] {"--quiet-seconds=2", "--max-seconds=400"}, s, 1); } finally { System.setOut(out); }
            String l = log.toString("UTF-8"); if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Path.of(args[0]), l);
            ck(list(s.afterTell).startsWith("[BELIEFS]\nguests: Six people are coming.\n    because: Anna said so\ndiet: Paolo Riva is vegetarian.\n    because: Anna said so\ntrain: The train was late.\n    because: Anna said so\n\n"), "the list, after the intentions:\n" + list(s.afterTell));
            ck(goals(s.afterTell).contains(" - plan: wait for Anna") && !goals(s.afterTell).contains("Six people"), "no belief under a goal:\n" + goals(s.afterTell));
            ck(list(s.afterCancel).startsWith("[BELIEFS]\nguests: Five people are coming.\n    because: Anna said six; Paolo Riva cancelled\ndiet: Nobody is vegetarian.\n    because: only Paolo Riva was\n\n"), "revised in place; what was removed or replaced is not shown:\n" + list(s.afterCancel));
            ck(list(s.afterQuiet).equals(list(s.afterCancel)), "the whole list in every turn");
            ck(goals(s.afterClose).contains("Closed in your last turn: lunch (achieved: ordered)") && !goals(s.afterClose).contains("place") && list(s.afterClose).contains("place: They eat in the room of the workshop.\n    because: I assume it"), "a goal closes, and no belief leaves with it:\n" + s.afterClose);
            ck(list(s.later).equals(list(s.afterClose)), "nor later:\n" + list(s.later));
            ck(l.contains("*** BELIEF CHANGES ***\n- guests: Five people are coming. [because: Anna said six; Paolo Riva cancelled]\n") && l.contains("*** BELIEF CHANGES ***\n- train: removed\n*** ACTION COMMITTED ***") && l.contains("\n[BELIEFS]\nguests:") && l.contains("[READING] right") && !l.contains("[RETRY]"), "the log shows the list and its changes, and the scenario ends right");
        }
        System.out.println(bad == 0 ? "beliefs: OK" : "beliefs: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
