package faber.agent;

import java.util.List;

/**
 * The "Already resolved this session" line of the ledger: the harness's own persistent record of every goal closed out (achieved or dropped).
 *
 * IDS (-Dfaber.resolved=ids, the control): the id and the final status of each goal, joined by ", " (exactly the line the research design has).
 * GIST (the DEFAULT since 0.21.0): each closed goal also carries a ONE-LINE GIST OF ITS DESCRIPTION, as the model wrote it, which is where it recorded who asked and for whom. The model decides what to write and when to close a goal; the harness
 * only RETAINS it. A cap per goal and a total budget (the most recent goals first; the others keep their id and status) bound the cost.
 *   -Dfaber.resolved.gist.chars=N   the cap per goal (default 260)      -Dfaber.resolved.budget=N   the total of the gists (default 1500)
 */
public final class ResolvedLine {
    private ResolvedLine() {}
    /** The gist is the DEFAULT (0.21.0); -Dfaber.resolved=ids gives the line of the research design back: the control, the one the references are checked with. */
    public static boolean gistOn() { return !"ids".equals(System.getProperty("faber.resolved")); }
    public static int perGoal() { return Integer.getInteger("faber.resolved.gist.chars", 260); }
    public static int budget() { return Integer.getInteger("faber.resolved.budget", 1500); }

    /** "id (status)" or, with a reason of the closing, "id (status: reason)". */
    private static String head(String[] e) { return e[0] + " (" + e[1] + (e.length > 3 && e[3] != null ? ": " + (Closing.outcome() ? Closing.shown(e[3]) : e[3]) : "") + ")"; }

    /** @param entries {goalId, final status, description (may be null), and optionally the reason of the closing (may be null)} in registration order */
    public static String render(List<String[]> entries, boolean gist, int perGoal, int budget) {
        if (!gist) {
            StringBuilder sb = new StringBuilder();
            for (String[] e : entries) { if (sb.length() > 0) sb.append(", "); sb.append(head(e)); }
            return sb.toString();
        }
        int n = entries.size(); String[] gists = new String[n]; int left = budget;
        for (int k = n - 1; k >= 0; k--) {          // the most recent first
            String d = entries.get(k)[2]; if (d == null) continue;
            String g = d.replaceAll("\\s+", " ").trim(); if (g.isEmpty()) continue;
            int allowed = Math.min(perGoal, left);          // the most recent goals take what is left, truncated if need be; the older ones may get nothing
            if (allowed < Math.min(40, perGoal)) continue;          // too little left to be a gist: the id and the status only
            if (g.length() > allowed) g = g.substring(0, allowed - 1).trim() + "\u2026";
            gists[k] = g; left -= g.length();
        }
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < n; k++) {
            if (k > 0) sb.append("; ");
            sb.append(head(entries.get(k)));
            if (gists[k] != null) sb.append(Closing.outcome() ? ", asked: " : ": ").append(gists[k]);
        }
        return sb.toString();
    }
}
