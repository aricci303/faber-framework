package faber.agent;

/**
 * WHAT CLOSING A GOAL LEAVES BEHIND (0.44.0; ISS-12; the DEFAULT since 0.46.0, decision of 28 Dec 2026 after CL2). The agent denied work it had done under a goal it had closed: the line of closed goals said what had been ASKED and "achieved", not what was done, and the plan of the goal above still listed
 * a step already carried out. Two remedies, separate so that a battery can tell what each one does:
 *   -Dfaber.closing=outcome   (a) an entry that closes a goal as achieved says what came of it ("outcome"); the harness keeps it beside the status, where the reason of a dropped goal already is, and marks the description as what was asked;
 *   -Dfaber.closing=full      (a) and (b): closing a goal includes revising the plan of the goal it serves. The harness only states a fact: in the turn after, if that plan was not revised, "Closed in your last turn" says so.
 * -Dfaber.closing=off       neither. With no switch the value is full where the record of the past is announced in the body of the prompt (the default strategy) and off with the controls (m3, the earlier prompts), which stay as they were.
 */
public final class Closing {
    private Closing() {}
    private static String value() { String v = System.getProperty("faber.closing"); return v != null ? v : faber.environment.EpisodesArtifact.front() && Triggers.on() ? "full" : "off"; }
    /** (a) the outcome of an achieved goal is asked for, kept and shown. */
    public static boolean outcome() { return value().equals("outcome") || value().equals("full"); }
    /** (b) the plan of the goal above moves with the closing. */
    public static boolean above() { return value().equals("full"); }
    /** For the header of the log. */
    public static String label() { return above() ? "+closing" : outcome() ? "+outcome" : ""; }
    /** How much of an outcome is kept, and how much of it is in view in every turn. (0.44.0 cut it at 300 characters, less than the outcome of a real task: the agent read its own cut text as missing evidence, CL.) */
    public static final int CAP = 4000, SHOWN = 800;
    /** The outcome or reason as the lines in view show it. */
    static String shown(String r) {
        if (r == null || r.length() <= SHOWN) return r;
        return r.substring(0, SHOWN).trim() + "\u2026 [cut here: " + r.length() + " characters in all" + (faber.environment.EpisodesArtifact.whole() ? "; the record of the past has them" : "") + "]";
    }

    static void refuse(boolean legacy) {
        String v = value();
        if (!v.equals("off") && !v.equals("outcome") && !v.equals("full")) throw new IllegalStateException("-Dfaber.closing=" + v + " is not a value: full (the default), outcome, or off");
        if (outcome() && (legacy || !Triggers.on())) throw new IllegalStateException("-Dfaber.closing=" + v + " is an extension of the milestone m3: it cannot be run with an earlier prompt");
    }

    private static String once(String t, String a, String b) {
        int i = t.indexOf(a);
        if (i < 0 || t.indexOf(a, i + 1) >= 0) throw new IllegalStateException("no unique anchor for -Dfaber.closing: " + a.strip().substring(0, Math.min(60, a.strip().length())));
        return t.substring(0, i) + b + t.substring(i + a.length());
    }

    /** The prompt with the remedies that are on: the concept in Goals, intentions and plans, the rules in Intention changes. */
    static String apply(String t) {
        if (!outcome()) return t;
        String concept = "How you record goals, plans and kinds, and the discipline for revising them, are in Intention changes, under Rules and details.\n";
        t = once(t, concept, CONCEPT_OUTCOME + (above() ? CONCEPT_ABOVE : "") + concept);
        t = once(t, "   \"status\": \"<only if this entry achieves or drops the goal>\",\n", "   \"status\": \"<only if this entry achieves or drops the goal>\",\n   \"outcome\": \"<only with status achieved: what came of it>\",\n");
        String rule = "status and the reason beside the goal.\n";
        return once(t, rule, rule + RULE_OUTCOME + (above() ? RULE_ABOVE : ""));
    }

    private static final String CONCEPT_OUTCOME = """
What was asked and what was done are two different facts, and they differ whenever something had to change on the way. A goal that closes leaves your active work, but what came of it may matter later: closing a goal includes saying what came of it.

""";
    private static final String CONCEPT_ABOVE = """
Goals serve other goals: a large goal is pursued through the smaller ones you break it into, a standing goal through the requests it gives rise to. The plan of the goal above is where their results count. So when a goal closes, the goal it serves has moved too, and closing it includes bringing the plan of the goal above up to date.

""";
    private static final String RULE_OUTCOME = """

When you close a goal as "achieved", add an "outcome" to the same entry, in
a few short phrases of your own: first what differs from what was asked, if
anything does, and why; then what was actually done, with the values that
identify it (an id, a date, a quantity). It is for you, in a later turn, not
for the person: no account of the steps or of the messages you sent. State
only what has been confirmed to you. The harness keeps it in the same two places as a reason, beside the status;
what follows it there, after "asked:", is the beginning of the goal's
description, which says what was requested and not what happened.
""";
    private static final String RULE_ABOVE = """

When you close a goal that serves another (its "in service of" line),
whether achieved or dropped, look at the plan of the goal above in the same
turn, and if the closing changes it, send its revised "plan" in the same
<intention_changes>: the steps that are now done are marked as done or
taken out, what the result changes in the steps that remain is written in,
and what comes next, if anything, is clear. This includes a step of that
plan that you happened to carry out while working for the goal you are
closing. It stays a plan and does not become a log: only what the goal
above still needs, and no list of the goals you have closed, which is in
view elsewhere. If you closed a goal and did not revise the plan of the
goal above, "Closed in your last turn" says so, as a fact: check whether
that plan still describes what is left to do.
""";
}
