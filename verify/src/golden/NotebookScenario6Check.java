package golden;

import faber.agent.LlmClient;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Scenario 6 under the flat notebook (-Dfaber.notebook=flat), end to end, with a scripted agent that has NO memory of its own: its state of mind is one letter and its plan is empty. It writes the preference as a note, and at the
 *  booking it applies the preference only if it can READ it in WORKSPACE, where the flat notebook shows its notes in every turn, with no operation. Then it archives the note (the gist stays, the content leaves the view) and recalls it. */
public final class NotebookScenario6Check implements LlmClient {
    static final String GOAL = "serve-user";
    boolean wrote, alarmSet, booked, archived, recalled;
    String seat = "none"; boolean stampExcerpt, noteInViewAtBooking, gistOnlyWhenArchived, contentBackWhenRecalled, notebookObserved, originStamped;
    int calls = 0, originLeaks = 0;
    static final String CONTENT = "The user always prefers aisle seats when flying, no matter what is booked.";

    static String act(String artifact, String op, String params) { return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + artifact + "\",\"operation_name\":\"" + op + "\",\"parameters\":" + params + ",\"goal_id\":\"" + GOAL + "\"}"; }
    static String notesOf(String context) {
        Matcher m = Pattern.compile("id: \"notebook-01\", current properties: \\{notes=(.*?)\\}\\n", Pattern.DOTALL).matcher(context); return m.find() ? m.group(1) : null;
    }

    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) throws IOException, InterruptedException {
        calls++; Thread.sleep(200);
        if (context.contains("_source")) originLeaks++;          // the harness's stamp must never reach the agent, in any percept
        Matcher pm = Pattern.compile("\\[NEW PERCEPTS\\]\\n(.*?)(?=\\n\\*\\*\\* |\\n\\[[A-Z]|\\z)", Pattern.DOTALL).matcher(context);
        String percepts = pm.find() ? pm.group(1) : "";
        String notes = notesOf(context); if (notes != null) notebookObserved = true;
        String action = "{\"kind\":\"WAIT\",\"goal_id\":\"" + GOAL + "\"}";
        if (percepts.contains("aisle seats") && !wrote) {
            wrote = true; action = act("notebook-01", "write_note", "{\"key\":\"seat-preference\",\"content\":\"" + CONTENT + "\",\"gist\":\"seat preference: aisle\"}");
        } else if (percepts.contains("reminder alarm") && !alarmSet) {
            alarmSet = true; action = act("alarm-01", "set_alarm", "{\"seconds\":5}");
        } else if (percepts.contains("Rome to Paris") && !booked) {
            booked = true; noteInViewAtBooking = notes != null && notes.contains("aisle seats"); originStamped = notes != null && notes.contains("in the turn a message_from_user signal from user-console-01 arrived"); stampExcerpt = notes != null && notes.contains("I always prefer aisle seats");
            seat = noteInViewAtBooking ? "aisle" : "none";
            action = act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\",\"seat_preference\":\"" + seat + "\"}");
        } else if (booked && !archived && percepts.contains("operation_completed")) {
            archived = true; action = act("notebook-01", "archive_note", "{\"key\":\"seat-preference\"}");
        } else if (archived && !recalled && notes != null && notes.contains("ARCHIVED")) {
            gistOnlyWhenArchived = notes.contains("[seat-preference] seat preference: aisle") && !notes.contains(CONTENT);
            recalled = true; action = act("notebook-01", "recall_note", "{\"key\":\"seat-preference\"}");
        } else if (recalled && notes != null && notes.contains(CONTENT) && notes.contains("ACTIVE: 1 note")) {
            contentBackWhenRecalled = true;
        }
        return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[" + action + "]\n</actions>", 1, 1, 0, 0);
    }

    public static void main(String[] a) throws Exception {
        NotebookScenario6Check c = new NotebookScenario6Check();
        faber.features.Scenario06Main.run(new String[0], c);
        List<String> bad = new ArrayList<>();
        if (!c.wrote) bad.add("the preference was never written as a note");
        if (!c.notebookObserved) bad.add("the notebook was never in view in WORKSPACE");
        if (!c.noteInViewAtBooking) bad.add("the preference was NOT in view at the booking");
        if (!c.seat.equals("aisle")) bad.add("seat_preference was " + c.seat);
        if (!c.originStamped) bad.add("the note was not stamped with what arrived in the turn it was written");
        if (!c.stampExcerpt) bad.add("the stamp did not carry an excerpt of the message that arrived");
        if (!c.gistOnlyWhenArchived) bad.add("an archived note did not show its gist alone");
        if (!c.contentBackWhenRecalled) bad.add("a recalled note was not back in view");
        if (c.originLeaks > 0) bad.add("the harness key _source reached the agent in " + c.originLeaks + " contexts");
        System.out.println(bad.isEmpty() ? "notebook-scenario6: OK (the preference was applied from WORKSPACE alone; archive and recall worked in a real agent loop; " + c.calls + " cycles)" : "notebook-scenario6: FAILED: " + bad);
        System.exit(bad.isEmpty() ? 0 : 1);
    }
}
