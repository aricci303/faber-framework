package faber.agent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The parsed result of one Plan (micro-loop) run: three top-level
 * blocks — <state_of_mind> (free narrative), <intention_changes> (a
 * structured, homogeneous array — every intention newly adopted or
 * revised this cycle, whether or not it's the one driving any of this
 * cycle's actions), and <actions> — a JSON array, one entry per action
 * this cycle commits to (length 1 for an ordinary single-action turn;
 * greater than 1 only when the model has deliberately batched several
 * genuinely independent actions — see SystemPrompt's own guidance on
 * when that's safe to do). Each entry has the same shape a single
 * action always did: kind, parameters, and a bare goal_id string
 * referencing one of the agent's own goals — the model can still
 * leave it absent at the parsing level, but "no intention, no action"
 * now holds without exception: an absent goal_id is always a missed
 * citation the moment it happens, not a legitimate reactive action
 * with nothing behind it; see WellFormedness's WF8.
 *
 * Two invariants are enforced here, at parse time, the same way
 * malformed JSON already is — feeding back into the existing
 * retry-with-feedback loop rather than either silently tolerating or
 * crashing on either: WAIT can never appear alongside another action
 * in the same batch (it is a decision to do nothing this cycle, which
 * cannot coexist with also doing something), and FOCUS/STOP_OBSERVING
 * may not target the same artifact twice within one batch (the second
 * would only ever contradict or duplicate the first, never add
 * anything a single action couldn't already say).
 *
 * Aligned with Bratman's practical-reasoning vocabulary, and BDI more
 * generally: a goal is the state of affairs being pursued — the WHAT,
 * owned by whoever assigned it (a user, another agent, or the agent
 * itself decomposing a complex goal into subgoals) and only genuinely
 * revised when they change what they're asking for. An intention pairs
 * a goal with the plan devised to achieve it — the HOW, entirely the
 * agent's own, including any interpretive assumptions it had to make
 * about an underspecified goal. <intention_changes> is exactly that:
 * every entry is an intention (a goal_id plus a plan, and optionally a
 * revised goal_description when the goal itself has genuinely changed)
 * — never a plan-detail leaking into what's supposed to be a pure
 * record of what was asked for, and never the reverse.
 *
 * <intention_changes> is required every cycle, even as an empty array,
 * the same reasoning as <state_of_mind> and <actions> already being
 * mandatory — a model with nothing new to adopt or revise says so
 * explicitly, rather than the harness having to guess whether omission
 * means "nothing new" or "forgot."
 */
public final class PlanResult {

    public enum ActionKind { INVOKE, WAIT, FOCUS, STOP_OBSERVING }

    /**
     * A trigger's structural matching fields, parsed alongside its free
     * text. signalArtifactId and signalName are checked against the
     * real Percept object's own fields — no text heuristics. See
     * GoalLedger's own doc for the history of why this replaced an
     * earlier, less reliable approach.
     */
    /** A reflex (ReflexMode): the operation the harness performs when the trigger's signal arrives (parameters may take {name} from the signal's declared values), and the reason the agent gives for its being safe to do without thinking again. */
    public static final class ReflexSpec {
        public final String artifactId, operationName, reason; public final java.util.Map<String, String> parameters;
        ReflexSpec(String artifactId, String operationName, java.util.Map<String, String> parameters, String reason) { this.artifactId = artifactId; this.operationName = operationName; this.parameters = parameters; this.reason = reason; }

        static ReflexSpec parse(Object obj) {
            if (!(obj instanceof JSONObject)) throw new IllegalStateException("the field \"reflex\" of a pending_trigger must be an object with an \"operation\" and a \"reason\", but it is " + typeName(obj) + ": " + obj);
            JSONObject r = (JSONObject) obj; Object opObj = r.opt("operation");
            if (!(opObj instanceof JSONObject)) throw new IllegalStateException("a reflex needs an \"operation\" object: {\"artifact_id\": ..., \"operation_name\": ..., \"parameters\": {...}}");
            JSONObject op = (JSONObject) opObj; java.util.Map<String, String> params = new java.util.LinkedHashMap<>();
            JSONObject pj = op.optJSONObject("parameters"); if (pj != null) for (String k : pj.keySet()) params.put(k, String.valueOf(pj.get(k)));
            String reason = optStr(r, "reason");
            if (reason == null || reason.isBlank()) throw new IllegalStateException("a reflex needs a \"reason\": why this operation is safe to do without thinking again");
            return new ReflexSpec(reqStr(op, "artifact_id"), reqStr(op, "operation_name"), params, reason.trim());
        }
    }

    public static final class TriggerSpec {
        public final String condition;
        public final String plannedAction;
        public final String signalArtifactId;
        public final String signalName;
        public final java.util.List<String> signalNameAlternatives;
        public final String signalValueContains;
        public final String operationName;
        public final boolean recurring;
        /** Null unless ReflexMode is on and the trigger carries one. */
        public final ReflexSpec reflex;

        TriggerSpec(String condition, String plannedAction, String signalArtifactId,
                    String signalName, java.util.List<String> signalNameAlternatives,
                    String signalValueContains, String operationName, boolean recurring) {
            this(condition, plannedAction, signalArtifactId, signalName, signalNameAlternatives, signalValueContains, operationName, recurring, null);
        }

        TriggerSpec(String condition, String plannedAction, String signalArtifactId,
                    String signalName, java.util.List<String> signalNameAlternatives,
                    String signalValueContains, String operationName, boolean recurring, ReflexSpec reflex) {
            this.reflex = reflex;
            this.condition = condition;
            this.plannedAction = plannedAction;
            this.signalArtifactId = signalArtifactId;
            this.signalName = signalName;
            this.signalNameAlternatives = signalNameAlternatives;
            this.signalValueContains = signalValueContains;
            this.operationName = operationName;
            this.recurring = recurring;
        }

        static TriggerSpec parse(JSONObject t) {
            if (t == null) return null;
            String condition = optStr(t, "condition");
            String plannedAction = optStr(t, "planned_action");
            String signalArtifactId = optStr(t, "signal_artifact_id");
            String signalName = optStr(t, "signal_name");
            java.util.List<String> signalNameAlternatives = new java.util.ArrayList<>();
            if (t.has("signal_name_alternatives") && !t.isNull("signal_name_alternatives")) {
                JSONArray alts = t.getJSONArray("signal_name_alternatives");
                for (int i = 0; i < alts.length(); i++) {
                    signalNameAlternatives.add(alts.getString(i));
                }
            }
            String signalValueContains = optStr(t, "signal_value_contains");
            String operationName = optStr(t, "operation_name");
            boolean recurring = t.optBoolean("recurring", false);
            ReflexSpec reflex = ReflexMode.enabled() && t.has("reflex") && !t.isNull("reflex") ? ReflexSpec.parse(t.get("reflex")) : null;     // not even read with the mode off
            return new TriggerSpec(condition, plannedAction, signalArtifactId, signalName,
                    signalNameAlternatives, signalValueContains, operationName, recurring, reflex);
        }
    }

    /**
     * One entry of the <intention_changes> array — homogeneous,
     * whether or not this particular intention is the one driving this
     * cycle's action. goalId identifies which goal this intention is
     * for; goalDescription is only ever supplied when the goal itself
     * is being introduced or has genuinely changed (the assigner's own
     * words, not the agent's approach to it); plan is the agent's own,
     * entirely its own to revise. parentGoalId, when supplied, names
     * the goal this one exists in service of — only meaningful the
     * cycle a goal is first introduced, and never revised afterward.
     * goalKind, likewise only meaningful at first introduction and
     * never revised afterward, declares whether this goal is
     * ACHIEVEMENT (has a terminal state) or MAINTENANCE (a standing
     * condition with none) — see GoalKind's own doc.
     */
    /** A step of reasoning on a goal (ReasoningMode): what this step did; optionally when or on what the agent will stop and decide (advisory: read by the scorers, not tracked), and how many steps it expects. */
    public static final class ReasoningSpec {
        public final String step, decideBy;
        public final Integer stepsPlanned;
        ReasoningSpec(String step, String decideBy, Integer stepsPlanned) { this.step = step; this.decideBy = decideBy; this.stepsPlanned = stepsPlanned; }

        static ReasoningSpec parse(Object obj) {
            if (!(obj instanceof JSONObject)) throw new IllegalStateException("the field \"reasoning\" must be an object with a \"step\", but it is " + typeName(obj) + ": " + obj);
            JSONObject d = (JSONObject) obj; Integer planned = null;
            if (d.has("steps_planned") && !d.isNull("steps_planned")) {
                Object n = d.get("steps_planned");
                if (!(n instanceof Number)) throw new IllegalStateException("the field \"steps_planned\" of a reasoning must be a number, but it is " + typeName(n) + ": " + n);
                planned = ((Number) n).intValue();
            }
            return new ReasoningSpec(reqStr(d, "step"), optStr(d, "decide_by"), planned);
        }
    }

    /** The reactivity a task asks for (Reactivity): a level, and optionally what the agent must stay reactive to. A bare text ("high") is accepted as the level. */
    public static final class ReactivitySpec {
        public final Reactivity level;
        public final String to;
        ReactivitySpec(Reactivity level, String to) { this.level = level; this.to = to; }

        static ReactivitySpec parse(Object obj) {
            if (obj instanceof String) return new ReactivitySpec(Reactivity.fromJsonValue((String) obj), null);
            if (!(obj instanceof JSONObject)) throw new IllegalStateException("the field \"reactivity\" must be an object with a \"level\", but it is " + typeName(obj) + ": " + obj);
            JSONObject r = (JSONObject) obj;
            return new ReactivitySpec(Reactivity.fromJsonValue(optStr(r, "level")), optStr(r, "to"));
        }
    }

    public static final class IntentionEntry {
        public final String goalId;
        public final String goalDescription;
        public final String plan;
        public final GoalStatus status;
        public final TriggerSpec trigger;
        public final String parentGoalId;
        public final GoalKind goalKind;
        /** Both null unless ReasoningMode is on and the entry carries them. */
        public final ReasoningSpec reasoning;
        public final ReactivitySpec reactivity;

        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind) {
            this(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, null, null);
        }

        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind, ReasoningSpec reasoning, ReactivitySpec reactivity) {
            this.goalId = goalId;
            this.goalDescription = goalDescription;
            this.plan = plan;
            this.status = status;
            this.trigger = trigger;
            this.parentGoalId = parentGoalId;
            this.goalKind = goalKind;
            this.reasoning = reasoning;
            this.reactivity = reactivity;
        }

        static IntentionEntry parse(JSONObject g) {
            String goalId = reqStr(g, "goal_id");
            String goalDescription = optStr(g, "goal_description");
            String plan = optStr(g, "plan");
            GoalStatus status = GoalStatus.fromJsonValue(optStr(g, "status"));
            String parentGoalId = optStr(g, "parent_goal_id");              // "parent_goal_id": null is how a goal with no parent is naturally written
            GoalKind goalKind = GoalKind.fromJsonValue(optStr(g, "goal_kind"));
            TriggerSpec trigger = null;
            if (g.has("pending_trigger") && !g.isNull("pending_trigger")) {
            	Object obj = g.get("pending_trigger");
            	if (obj instanceof JSONObject) {
            		trigger = TriggerSpec.parse(((JSONObject) obj));
            	} else {
            		throw new IllegalStateException("the field \"pending_trigger\" must be an object, but it is " + typeName(obj) + ": " + obj);
            	}
            }
            // Only read when a reasoning may span turns: with the mode off the two fields are ignored, as any unknown field always was, so that nothing a model writes can make a response fail that failed not before.
            ReasoningSpec reasoning = null; ReactivitySpec reactivity = null;
            if (ReasoningMode.enabled()) {
                if (g.has("reasoning") && !g.isNull("reasoning")) reasoning = ReasoningSpec.parse(g.get("reasoning"));
                if (g.has("reactivity") && !g.isNull("reactivity")) reactivity = ReactivitySpec.parse(g.get("reactivity"));
            }
            return new IntentionEntry(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, reasoning, reactivity);
        }
    }
    
    public static final record ActionInfo(ActionKind kind, String goalId, JSONObject content) {}

    // ---- a tolerant reader: what a less careful model may write, that is not wrong, is accepted; what is wrong is said precisely, as an IllegalStateException, which is what the architecture's retry-with-feedback acts on.

    /** What kind of JSON value this is, for a message the model can act on (no angle brackets: a message is fed back into the context, and a literal tag in it was once taken for a real one). */
    private static String typeName(Object v) {
        return v == null || v == JSONObject.NULL ? "null" : v instanceof String ? "text" : v instanceof Number ? "a number" : v instanceof Boolean ? "true or false" : v instanceof JSONObject ? "an object" : v instanceof JSONArray ? "a list" : v.getClass().getSimpleName();
    }

    /** A text field that may be left out or written as an explicit null (both mean "not given"). Anything else that is not text is a format error, said precisely. */
    static String optStr(JSONObject o, String key) {
        if (!o.has(key) || o.isNull(key)) return null;
        Object v = o.get(key);
        if (v instanceof String) return (String) v;
        throw new IllegalStateException("the field \"" + key + "\" must be text, but it is " + typeName(v) + ": " + String.valueOf(v));
    }

    /** A text field that must be there. */
    static String reqStr(JSONObject o, String key) {
        String s = optStr(o, key);
        if (s == null) throw new IllegalStateException("the field \"" + key + "\" is required and it is missing or null: " + o);
        return s;
    }

    private final String stateOfMind;
    private final java.util.List<IntentionEntry> intentionChanges;
    private final java.util.List<ActionInfo> actions;

    private PlanResult(String stateOfMind, java.util.List<IntentionEntry> intentionChanges,
                        java.util.List<ActionInfo> actions) {
        this.stateOfMind = stateOfMind;
        this.intentionChanges = intentionChanges;
        this.actions = actions;
    }

    // Anchored to the start of a line (optionally after leading whitespace), not just any
    // occurrence anywhere in the text. Found necessary in a real run: an earlier exception
    // message literally spelled out the tag name (since fixed to avoid that), the model
    // reasonably echoed that phrasing back while acknowledging a retry-feedback note, and a
    // naive first-match regex latched onto that incidental mid-prose mention as if it were the
    // real opening tag — capturing everything through to the model's actual, well-formed block
    // as one garbled blob. A genuine structural tag, per the format this class asks for, always
    // starts its own line; an incidental mention within a sentence virtually never does. This is
    // deliberately defense in depth — the root cause (literal tag syntax in text fed back into
    // context) is also fixed at its source, but this holds regardless of what caused a stray
    // mention.
    private static final Pattern SOM = Pattern.compile(
            "^\\s*<state_of_mind>(.*?)</state_of_mind>", Pattern.DOTALL | Pattern.MULTILINE);
    private static final Pattern INTENTION_CHANGES = Pattern.compile(
            "^\\s*<intention_changes>(.*?)</intention_changes>", Pattern.DOTALL | Pattern.MULTILINE);
    private static final Pattern ACTIONS = Pattern.compile(
            "^\\s*<actions>(.*?)</actions>", Pattern.DOTALL | Pattern.MULTILINE);

    /**
     * Reads a model reply. Whatever is wrong with it is an IllegalStateException with a message the model can act on: that is what the architecture retries, with feedback. A failure of any other kind
     * (a cast, a JSON accessor, an enum) used to end the whole run — "Model cannot be accessed" — and a less careful model, which writes an explicit null or a lower-case kind, met them at the first cycle.
     */
    public static PlanResult parse(String rawModelOutput) {
        try {
            var som = parseStateOfMindBlock(rawModelOutput);
            var intentionChanges = parseIntentionChangesBlock(rawModelOutput);
            var actions = parseActionsBlock(rawModelOutput, intentionChanges);
            return new PlanResult(som, intentionChanges, actions);
        } catch (IllegalStateException e) {
            throw e;
        } catch (RuntimeException e) {
            String why = String.valueOf(e.getMessage()).replace('<', ' ').replace('>', ' ');
            throw new IllegalStateException("the reply has a field of the wrong kind or shape (" + e.getClass().getSimpleName() + ": " + (why.length() > 300 ? why.substring(0, 300) + "…" : why) + ")", e);
        }
    }

    private static String parseStateOfMindBlock(String rawModelOutput){
        Matcher somMatcher = SOM.matcher(rawModelOutput);
        if (!somMatcher.find()) {
            throw new IllegalStateException("Model output missing the state-of-mind section — refusing to act without it.");
        }
        return somMatcher.group(1).trim();
    }
    
    private static java.util.List<ActionInfo> parseActionsBlock(String rawModelOutput, java.util.List<IntentionEntry> intentionChanges){
        Matcher actionsMatcher = ACTIONS.matcher(rawModelOutput);
        if (!actionsMatcher.find()) {
            throw new IllegalStateException("Model output missing the actions section.");
        }
        String actionsText = actionsMatcher.group(1).trim();
        JSONArray actionsArr;
        try {
            actionsArr = new JSONArray(actionsText);
        } catch (Exception ex) {
            throw new IllegalStateException("Model output's actions section is malformed (not a valid JSON array): " + actionsText);
        }
        if (actionsArr.length() == 0) {
            // A cycle with no action is allowed in exactly one case: a reasoning may span turns (ReasoningMode) and this cycle advances one, said on the goal it advances.
            if (ReasoningMode.enabled()) {
                if (intentionChanges.stream().anyMatch(e -> e.reasoning != null)) return new java.util.ArrayList<>();
                throw new IllegalStateException("Model output's actions array is empty — every cycle commits to at least one action, or advances a step of reasoning: put a \"reasoning\" object (with a \"step\") on the entry of the goal you are deliberating on, in the intention changes.");
            }
            throw new IllegalStateException("Model output's actions array is empty — every cycle commits to at least one action.");
        }

        java.util.List<ActionInfo> actions = new java.util.ArrayList<>();
        for (int i = 0; i < actionsArr.length(); i++) {
            JSONObject parsed;
            try {
                parsed = actionsArr.getJSONObject(i);
            } catch (Exception ex) {
                throw new IllegalStateException("Actions array entry " + i + " is not a JSON object: " + actionsArr);
            }
            if (!parsed.has("kind") || parsed.isNull("kind")) {
                throw new IllegalStateException("Action JSON missing required \"kind\" field: " + parsed);
            }
            String kindText = String.valueOf(parsed.get("kind")).trim();
            ActionKind kind;
            try { kind = ActionKind.valueOf(kindText.toUpperCase(java.util.Locale.ROOT)); }
            catch (IllegalArgumentException ex) {
                throw new IllegalStateException("Unknown action kind \"" + kindText + "\" — the kinds are " + java.util.Arrays.toString(ActionKind.values()) + ", written exactly so: " + parsed);
            }
            String actionGoalId = optStr(parsed, "goal_id");
            actions.add(new ActionInfo(kind, actionGoalId, parsed));
        }

        // Invariant 1: WAIT is a decision to do nothing this cycle — it cannot coexist with also
        // doing something else, so a batch containing it must contain nothing else.
        boolean anyWait = actions.stream().anyMatch(a -> a.kind() == ActionKind.WAIT);
        if (anyWait && actions.size() > 1) {
            throw new IllegalStateException("WAIT cannot be batched alongside other actions in the same "
                    + "actions array — it is a decision to do nothing this cycle, which cannot coexist with "
                    + "also committing to something else. Either commit to WAIT alone, or drop it and commit "
                    + "only to the other action(s).");
        }

        // Invariant 2: FOCUS/STOP_OBSERVING targeting the same artifact twice within one batch can
        // only ever contradict or duplicate each other, never add anything a single action couldn't.
        java.util.Set<String> focusOrStopTargets = new java.util.HashSet<>();
        for (ActionInfo a : actions) {
            if (a.kind() == ActionKind.FOCUS || a.kind() == ActionKind.STOP_OBSERVING) {
                String targetId = optStr(a.content(), "artifact_id");
                if (targetId != null && !focusOrStopTargets.add(targetId)) {
                    throw new IllegalStateException("FOCUS/STOP_OBSERVING both target artifact '" + targetId
                            + "' within the same actions array — decide once, per artifact, per batch.");
                }
            }
        }

        return actions;
    }

    private static java.util.List<IntentionEntry> parseIntentionChangesBlock(String rawModelOutput){
        Matcher intentionChangesMatcher = INTENTION_CHANGES.matcher(rawModelOutput);
        if (!intentionChangesMatcher.find()) {
            throw new IllegalStateException("Model output missing the intention_changes section — required every cycle, even as an empty list.");
        }
        java.util.List<IntentionEntry> intentionChanges = new java.util.ArrayList<>();
        String intentionChangesText = intentionChangesMatcher.group(1).trim();
        JSONArray intentionChangesArr;
        try {
            intentionChangesArr = new JSONArray(intentionChangesText);
        } catch (Exception ex) {
            throw new IllegalStateException("Model output's intention_changes section is malformed (not a valid JSON array): " + intentionChangesText);
        }
        for (int i = 0; i < intentionChangesArr.length(); i++) {
            JSONObject entry = intentionChangesArr.optJSONObject(i);
            if (entry == null) throw new IllegalStateException("The intention_changes entry " + i + " is not a JSON object (it is " + typeName(intentionChangesArr.get(i)) + "): " + intentionChangesArr);
            intentionChanges.add(IntentionEntry.parse(entry));
        }
        return intentionChanges;
    }

    public String getStateOfMind() {
    	return stateOfMind;
    }

    public java.util.List<IntentionEntry> getIntentionChanges(){
    	return intentionChanges;
    }
    
    public java.util.List<ActionInfo> getActions() {
    	return this.actions;
    }
    
}
