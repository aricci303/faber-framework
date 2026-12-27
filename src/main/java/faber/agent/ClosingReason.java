package faber.agent;

/**
 * The REASON of a closing (0.23.0, opt-in: -Dfaber.closereason=on). A goal closes as "achieved" or "dropped" and nothing more; with the switch on, the model may add a "reason" to the closing entry of <intention_changes>, in its own words (why a goal is dropped:
 * the person withdrew it, it can no longer be achieved, something replaced it). The harness only RECORDS and SHOWS it, and decides nothing: the turn after the closing, ONGOING INTENTIONS says what was closed and why ("Closed in your last turn: ..."), and the line of
 * closed goals keeps the reason beside the status ("id (dropped: reason): gist"). Off (the default), the field is ignored and nothing is shown.
 */
public final class ClosingReason {
    private ClosingReason() {}
    public static boolean on() { return Milestone.legacy() ? "on".equals(System.getProperty("faber.closereason")) : !"off".equals(System.getProperty("faber.closereason")); }
    public static final int CAP = 200;
    /** A reason as it is shown: one line, capped. */
    public static String clean(String r) { return clean(r, CAP); }
    static String clean(String r, int cap) {
        if (r == null) return null;
        String s = r.replaceAll("\\s+", " ").trim(); if (s.isEmpty()) return null;
        return s.length() > cap ? s.substring(0, cap - 1).trim() + "\u2026" : s;
    }
}
