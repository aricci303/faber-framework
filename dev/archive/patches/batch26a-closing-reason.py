D='/home/claude/work/x/faber-clean/'; J=D+'src/main/java/faber/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l='x'):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# 1. the switch
wr(J+'agent/ClosingReason.java','''package faber.agent;

/**
 * The REASON of a closing (0.23.0, opt-in: -Dfaber.closereason=on). A goal closes as "achieved" or "dropped" and nothing more; with the switch on, the model may add a "reason" to the closing entry of <intention_changes>, in its own words (why a goal is dropped:
 * the person withdrew it, it can no longer be achieved, something replaced it). The harness only RECORDS and SHOWS it, and decides nothing: the turn after the closing, ONGOING INTENTIONS says what was closed and why ("Closed in your last turn: ..."), and the line of
 * closed goals keeps the reason beside the status ("id (dropped: reason): gist"). Off (the default), the field is ignored and nothing is shown.
 */
public final class ClosingReason {
    private ClosingReason() {}
    public static boolean on() { return "on".equals(System.getProperty("faber.closereason")); }
    public static final int CAP = 200;
    /** A reason as it is shown: one line, capped. */
    public static String clean(String r) {
        if (r == null) return null;
        String s = r.replaceAll("\\\\s+", " ").trim(); if (s.isEmpty()) return null;
        return s.length() > CAP ? s.substring(0, CAP - 1).trim() + "\\u2026" : s;
    }
}
''')
# 2. PlanResult: the field
p=rd(J+'agent/PlanResult.java')
p=one(p,'        public final ReactivitySpec reactivity;\n\n        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,\n                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind) {','        public final ReactivitySpec reactivity;\n        /** The reason of a closing, in the model\'s words (-Dfaber.closereason=on); null otherwise. */\n        public final String reason;\n\n        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,\n                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind) {','p1')
p=one(p,'''        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind, ReasoningSpec reasoning, ReactivitySpec reactivity) {
            this.goalId = goalId;''','''        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind, ReasoningSpec reasoning, ReactivitySpec reactivity) {
            this(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, reasoning, reactivity, null);
        }

        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind, ReasoningSpec reasoning, ReactivitySpec reactivity, String reason) {
            this.reason = reason;
            this.goalId = goalId;''','p2')
p=one(p,'            return new IntentionEntry(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, reasoning, reactivity);','            String reason = ClosingReason.on() && status != null ? ClosingReason.clean(optStr(g, "reason")) : null;          // only read with the switch on: otherwise the field is ignored, as any unknown field always was\n            return new IntentionEntry(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, reasoning, reactivity, reason);','p3')
wr(J+'agent/PlanResult.java',p)
# 3. ResolvedLine: the reason beside the status
r=rd(J+'agent/ResolvedLine.java')
r=one(r,'    /** @param entries {goalId, final status, description (may be null)} in registration order */','    /** "id (status)" or, with a reason of the closing, "id (status: reason)". */\n    private static String head(String[] e) { return e[0] + " (" + e[1] + (e.length > 3 && e[3] != null ? ": " + e[3] : "") + ")"; }\n\n    /** @param entries {goalId, final status, description (may be null), and optionally the reason of the closing (may be null)} in registration order */','r1')
r=one(r,'sb.append(e[0]).append(" (").append(e[1]).append(")"); }','sb.append(head(e)); }','r2')
r=one(r,'sb.append(entries.get(k)[0]).append(" (").append(entries.get(k)[1]).append(")");','sb.append(head(entries.get(k)));','r3')
wr(J+'agent/ResolvedLine.java',r)
# 4. AgentArchitecture
a=rd(J+'agent/AgentArchitecture.java')
a=one(a,'	private java.util.Set<String> currentActFocus = java.util.Set.of();\n','	private java.util.Set<String> currentActFocus = java.util.Set.of();\n	/** With -Dfaber.closereason=on: the reason of each closing, by goal, and what the last turn closed ({goal, status, reason}), shown in ONGOING INTENTIONS in the turn after. */\n	private final java.util.Map<String, String> closingReasons = new java.util.HashMap<>();\n	private java.util.List<String[]> closedLastTurn = new java.util.ArrayList<>();\n','a1')
a=one(a,'	private void applyIntentionChanges() {\n		for (PlanResult.IntentionEntry g : currentPlanResult.getIntentionChanges()) {','	private void applyIntentionChanges() {\n		if (ClosingReason.on()) closedLastTurn = new java.util.ArrayList<>();\n		for (PlanResult.IntentionEntry g : currentPlanResult.getIntentionChanges()) {','a2')
a=one(a,'			intentionLedger.resolveGoal(g.goalId, g.status);\n			intentionLedger.setReactivity','			if (ClosingReason.on() && g.status != null && intentionLedger.isActive(g.goalId)) {          // a closing: recorded with its reason, once\n				closedLastTurn.add(new String[]{g.goalId, g.status.toJsonValue(), g.reason});\n				if (g.reason != null) closingReasons.put(g.goalId, g.reason);\n			}\n			intentionLedger.resolveGoal(g.goalId, g.status);\n			intentionLedger.setReactivity','a3')
a=one(a,'''		for (Intention i : intentionLedger.resolvedIntentions()) resolvedEntries.add(new String[]{i.goalId, i.status.toJsonValue(), goalLedger.descriptionOf(i.goalId)});''','''		for (Intention i : intentionLedger.resolvedIntentions()) resolvedEntries.add(new String[]{i.goalId, i.status.toJsonValue(), goalLedger.descriptionOf(i.goalId), ClosingReason.on() ? closingReasons.get(i.goalId) : null});''','a4')
a=one(a,'		if (!resolved.isEmpty()) {\n			active += "\\n\\nAlready resolved','		if (ClosingReason.on() && !closedLastTurn.isEmpty()) {          // the closing as a fact of the mind, in the turn after it happens\n			StringBuilder cl = new StringBuilder();\n			for (String[] c : closedLastTurn) { if (cl.length() > 0) cl.append("; "); cl.append(c[0]).append(" (").append(c[1]).append(c[2] != null ? ": " + c[2] : "").append(")"); }\n			active += "\\n\\nClosed in your last turn: " + cl;\n		}\n		if (!resolved.isEmpty()) {\n			active += "\\n\\nAlready resolved','a5')
wr(J+'agent/AgentArchitecture.java',a)
# 5. the prompt variant
s=rd(J+'agent/SystemPrompt.java')
s=one(s,'    private static String variant(String t) {\n        if (!faber.environment.NotebookArtifact.flat()) return t;','''    private static final String CLOSING_REASON_PARAGRAPH = """

When you close a goal as "dropped", add a "reason" to the same entry, in
a short phrase of your own: why it is dropped (the person withdrew it,
it can no longer be achieved, something else replaced it). The reason is
what a later turn needs to know whether what the goal said still holds.
The harness keeps it with the goal's record: in the turn after you close
a goal, ONGOING INTENTIONS says that it was closed and why ("Closed in
your last turn"), and the "Already resolved this session" line keeps the
status and the reason beside the goal.""";

    private static String closingReason(String t) {
        if (!ClosingReason.on()) return t;
        String a = "A maintenance goal has no terminal state to reach, so \\"achieved\\" is never a legitimate way to close one: only \\"dropped\\", when a standing watch is genuinely called off.";
        if (t.indexOf(a) < 0 || t.indexOf(a) != t.lastIndexOf(a)) throw new IllegalStateException("the closing reason variant: the paragraph on maintenance goals was not found exactly once");
        return t.replace(a, a + CLOSING_REASON_PARAGRAPH);
    }

    private static String variant(String t) { return closingReason(notebookVariant(t)); }

    private static String notebookVariant(String t) {
        if (!faber.environment.NotebookArtifact.flat()) return t;''','s1')
wr(J+'agent/SystemPrompt.java',s)
# 6. the header
ra=rd(J+'run/RunArgs.java')
ra=one(ra,'", resolved=" + (faber.agent.ResolvedLine.gistOn() ? "gist" : "ids")); }','", resolved=" + (faber.agent.ResolvedLine.gistOn() ? "gist" : "ids") + ", closereason=" + (faber.agent.ClosingReason.on() ? "on" : "off")); }','h')
wr(J+'run/RunArgs.java',ra)
print("harness patched")
