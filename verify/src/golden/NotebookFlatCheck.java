package golden;

import faber.environment.NotebookArtifact;
import faber.environment.Workspace;
import org.json.JSONObject;
import java.lang.reflect.Method;
import java.util.List;

/** The flat notebook (-Dfaber.notebook=flat): its tiers, its budget, its gist rule, its rendering, and that nothing changes when the switch is off. No agent and no model: the operations are called directly. */
public final class NotebookFlatCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }

    static Method DO;
    /** Runs an operation; returns its outputs, or "REFUSED: reason" when it fails. */
    static Object op(NotebookArtifact nb, String name, String json) throws Exception {
        try { return DO.invoke(nb, name, new JSONObject(json)); }
        catch (java.lang.reflect.InvocationTargetException e) { return "REFUSED: " + e.getCause().getMessage(); }
    }
    static String notes(NotebookArtifact nb) { return String.valueOf(nb.currentObsProperties().get("notes")); }

    public static void main(String[] a) throws Exception {
        DO = NotebookArtifact.class.getDeclaredMethod("doOperation", String.class, JSONObject.class); DO.setAccessible(true);
        Workspace ws = new Workspace();

        // 1. the switch is off: the old notebook, unchanged (no `notes` property until a note is written, no archive, the old manual)
        System.setProperty("faber.notebook", "off");          // the control: the current notebook
        NotebookArtifact old = new NotebookArtifact("nb-old", ws);
        check("off: no notes property at the start", !old.currentObsProperties().containsKey("notes"));
        check("off: write_note then read_note work as before", op(old, "write_note", "{\"key\":\"k\",\"content\":\"c\"}") instanceof List && String.valueOf(op(old, "read_note", "{\"key\":\"k\"}")).contains("c"));
        check("off: archive_note does not exist", String.valueOf(op(old, "archive_note", "{\"key\":\"k\",\"gist\":\"g\"}")).startsWith("REFUSED: unknown operation"));
        check("off: the manual has no archive_note", !NotebookArtifact.manual().toJson().contains("archive_note"));

        // 2. the switch is on
        System.setProperty("faber.notebook", "flat"); System.setProperty("faber.notebook.budget", "300");
        NotebookArtifact nb = new NotebookArtifact("nb", ws);
        check("flat: an empty notebook says so, with the budget", notes(nb).equals("no notes yet (0 of 300 characters used)"));
        check("flat: the manual offers archive_note and recall_note", NotebookArtifact.manual().toJson().contains("archive_note") && NotebookArtifact.manual().toJson().contains("recall_note"));

        // 3. an active note is in view in full, with when it was written and what arrived in that turn
        String pref = "User preference: always an aisle seat when flying, whatever is booked.";
        op(nb, "write_note", "{\"key\":\"pref\",\"content\":\"" + pref + "\",\"gist\":\"seat preference: aisle\",\"_source\":\"a message_from_user signal from user-console-01 arrived (06:38:25)\"}");
        String v = notes(nb);
        check("flat: the note is in view in full", v.contains("[pref]") && v.contains(pref) && v.contains("ACTIVE: 1 note, " + pref.length() + " of 300 characters used"));
        check("flat: it says when it was written and what arrived in that turn", v.contains("in the turn a message_from_user signal from user-console-01 arrived (06:38:25)"));
        check("flat: the property is the same text the rendering gives", v.equals(nb.renderNotes()));

        // 4. the budget: a second note that does not fit is refused, with what to do, and nothing changes
        String before = notes(nb); String big = "x".repeat(250);
        String r = String.valueOf(op(nb, "write_note", "{\"key\":\"big\",\"content\":\"" + big + "\"}"));
        check("flat: a note over the budget is refused and says to archive or retract", r.startsWith("REFUSED:") && r.contains("archive_note") && r.contains("retract_note") && notes(nb).equals(before));

        // 5. the gist rule: archiving needs a gist (given then or earlier); a long gist is refused
        op(nb, "write_note", "{\"key\":\"nogist\",\"content\":\"a note without a gist\"}");
        r = String.valueOf(op(nb, "archive_note", "{\"key\":\"nogist\"}"));
        check("flat: archiving a note that has no gist, without one, is refused and says so", r.startsWith("REFUSED:") && r.contains("gist"));
        r = String.valueOf(op(nb, "archive_note", "{\"key\":\"nogist\",\"gist\":\"" + "g".repeat(141) + "\"}"));
        check("flat: a gist over 140 characters is refused", r.startsWith("REFUSED:") && r.contains("140"));
        op(nb, "archive_note", "{\"key\":\"nogist\",\"gist\":\"a note that had no gist\"}");
        v = notes(nb);
        check("flat: an archived note leaves the view but its gist stays", v.contains("ARCHIVED") && v.contains("[nogist] a note that had no gist") && !v.contains("a note without a gist"));
        op(nb, "archive_note", "{\"key\":\"pref\"}");
        v = notes(nb);
        check("flat: a note written with a gist archives without one", v.contains("[pref] seat preference: aisle") && !v.contains(pref) && v.contains("ACTIVE: 0 notes"));

        // 6. the archived content is still readable, without changing the view
        before = notes(nb);
        check("flat: read_note reads an archived note and changes nothing in view", String.valueOf(op(nb, "read_note", "{\"key\":\"pref\"}")).contains(pref) && notes(nb).equals(before));

        // 7. recall: refused if it does not fit, accepted when it does
        op(nb, "write_note", "{\"key\":\"big\",\"content\":\"" + big + "\",\"gist\":\"a big note\"}");
        r = String.valueOf(op(nb, "recall_note", "{\"key\":\"pref\"}"));
        check("flat: recalling a note that does not fit is refused", r.startsWith("REFUSED:") && r.contains("archive_note"));
        op(nb, "retract_note", "{\"key\":\"big\"}");
        check("flat: after making room, recall brings the note back into view and returns its content", String.valueOf(op(nb, "recall_note", "{\"key\":\"pref\"}")).contains(pref) && notes(nb).contains("[pref] (written") && !notes(nb).contains("[pref] seat preference"));

        // 8. retract: drops an active or an archived note; a second retract fails
        check("flat: retract drops an archived note", op(nb, "retract_note", "{\"key\":\"nogist\"}") instanceof List && !notes(nb).contains("nogist"));
        check("flat: retracting what is not there fails", String.valueOf(op(nb, "retract_note", "{\"key\":\"nogist\"}")).startsWith("REFUSED: no such note"));
        check("flat: replacing an active note keeps within the budget by its new size", op(nb, "write_note", "{\"key\":\"pref\",\"content\":\"" + "y".repeat(280) + "\"}") instanceof List && notes(nb).contains("280 of 300"));
        check("flat: dump gives key to content for scenario drivers", nb.dump().containsKey("pref") && nb.dump().get("pref").length() == 280);

        System.clearProperty("faber.notebook"); System.clearProperty("faber.notebook.budget");
        System.out.println(failures == 0 ? "notebook-flat: OK" : "notebook-flat: " + failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
