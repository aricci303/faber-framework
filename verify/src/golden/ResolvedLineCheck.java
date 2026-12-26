package golden;

import faber.agent.ResolvedLine;
import java.util.ArrayList;
import java.util.List;

/** The line of closed goals: the old text when the switch is off, the gist of each description when it is on, under a cap per goal and a total budget (the most recent first). */
public final class ResolvedLineCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    public static void main(String[] a) {
        List<String[]> e = new ArrayList<>();
        e.add(new String[]{"book-rome-paris", "achieved", "Book a flight from Rome to Paris for January 15th, 2027, as requested by Marta."});
        e.add(new String[]{"book-bologna-london", "achieved", "Book a flight from Bologna to London for January 22nd, 2027, as requested by Paolo, relayed by Marta through user-console-01."});
        e.add(new String[]{"old-idea", "dropped", null});
        check("off: exactly the old line (ids and statuses, joined by comma)", ResolvedLine.render(e, false, 260, 1500).equals("book-rome-paris (achieved), book-bologna-london (achieved), old-idea (dropped)"));
        String on = ResolvedLine.render(e, true, 260, 1500);
        check("on: each closed goal carries the gist of its description, the relay included", on.contains("book-rome-paris (achieved): Book a flight from Rome to Paris") && on.contains("book-bologna-london (achieved): Book a flight from Bologna to London") && on.contains("requested by Paolo, relayed by Marta"));
        check("on: a goal without a description keeps its id and status", on.endsWith("old-idea (dropped)") && !on.contains("old-idea (dropped):"));
        String cap = ResolvedLine.render(e, true, 30, 1500);
        check("a cap per goal truncates a long description with an ellipsis", cap.contains("\u2026") && !cap.contains("relayed by Marta"));
        String tight = ResolvedLine.render(e, true, 260, 90);
        check("a total budget favours the most recent goals: the newest takes what is left (truncated) and the oldest keeps only its id and status", tight.startsWith("book-rome-paris (achieved); book-bologna-london (achieved): Book a flight from Bologna") && tight.contains("\u2026") && !tight.contains("book-rome-paris (achieved):"));
        String two = ResolvedLine.render(e.subList(0, 2), true, 260, 80);
        check("a budget that fits only part of one gist gives it to the most recent goal", two.startsWith("book-rome-paris (achieved); book-bologna-london (achieved): ") && !two.contains("book-rome-paris (achieved):"));
        String roomy = ResolvedLine.render(e, true, 260, 200);
        check("with room for both, both keep their gists", roomy.contains("book-rome-paris (achieved): Book") && roomy.contains("book-bologna-london (achieved): Book"));
        check("an empty ledger gives an empty line", ResolvedLine.render(new ArrayList<>(), true, 260, 1500).isEmpty() && ResolvedLine.render(new ArrayList<>(), false, 260, 1500).isEmpty());
        List<String[]> w = new ArrayList<>();
        w.add(new String[]{"aisle-pref", "dropped", "The user prefers aisle seats.", "the user withdrew the preference"});
        w.add(new String[]{"book", "achieved", "Book it.", null});
        check("a reason of the closing is shown beside the status, before the gist", ResolvedLine.render(w, true, 260, 1500).equals("aisle-pref (dropped: the user withdrew the preference): The user prefers aisle seats.; book (achieved): Book it."));
        check("the same with the ids only (the control line): the reason is still beside the status", ResolvedLine.render(w, false, 260, 1500).equals("aisle-pref (dropped: the user withdrew the preference), book (achieved)"));
        check("an entry of three elements (no reason) renders as before", ResolvedLine.render(e.subList(0, 1), false, 260, 1500).equals("book-rome-paris (achieved)"));
        System.clearProperty("faber.resolved"); check("the default is the gist", ResolvedLine.gistOn());
        System.setProperty("faber.resolved", "ids"); check("-Dfaber.resolved=ids gives the control back", !ResolvedLine.gistOn());
        System.setProperty("faber.resolved", "gist"); check("-Dfaber.resolved=gist is the gist", ResolvedLine.gistOn());
        System.clearProperty("faber.resolved");
        System.out.println(failures == 0 ? "resolved-line: OK" : "resolved-line: " + failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
