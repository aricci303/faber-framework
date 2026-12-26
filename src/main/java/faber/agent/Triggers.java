package faber.agent;

/**
 * THE LIST OF PENDING TRIGGERS (0.29.0 opt-in; the DEFAULT from 0.30.0, the milestone m3; -Dfaber.triggers=single is the control). A plan can have several conditional steps pending at once; a goal may carry several triggers, each with an id the agent
 * chooses ("trigger_id") and, optionally, a group: when one trigger of a group is addressed the others of the group retire with it (a race: "the user confirms, or declines, or the time runs out").
 * The singular "pending_trigger" stays accepted and is the trigger with id "main". With -Dfaber.triggers=single a goal has one trigger as before, and "pending_triggers" is ignored like any unknown field.
 * Design: dev/design/WAIT-and-pending-triggers.md, section 13.
 */
public final class Triggers {
    private Triggers() {}
    public static final String MAIN = "main";
    public static final int MAX_PER_GOAL = 8;
    /** The list is the default of the milestone m3 (0.30.0). Off with -Dfaber.triggers=single (the control: the single slot, the prompt of m2), with the legacy prompt, and with -Dfaber.attention=off (the prompt of m1 has no list). */
    public static boolean on() {
        if (Milestone.legacy()) return false;
        String tr = System.getProperty("faber.triggers");
        if ("single".equals(tr) || "off".equals(tr)) return false;
        return !"off".equals(System.getProperty("faber.attention"));
    }

    /** An id or a group name as the model writes it: short, plain, one word. */
    public static String clean(String s, String field) {
        if (s == null) return null;
        String t = s.trim();
        if (!t.matches("[A-Za-z0-9_-]{1,32}")) throw new IllegalStateException("the field \"" + field + "\" must be one short word of letters, digits, '-' or '_' (at most 32), and it is: " + s);
        return t;
    }

    /** A group as the model writes it: null, an empty or blank string all mean "no group" (0.30.4: a model wrote "group": "" and was refused); anything else must be a short word. */
    public static String cleanGroup(String s) {
        if (s == null || s.isBlank()) return null;
        return clean(s, "group");
    }
}
