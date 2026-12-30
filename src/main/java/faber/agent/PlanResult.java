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
 * with nothing behind it.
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
    /** A reflex: the operation the harness performs when the trigger's signal arrives (parameters may take {name} from the signal's declared values), and the reason the agent gives for its being safe to do without thinking again. */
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
        /** Null unless the trigger carries one. */
        public final ReflexSpec reflex;
        /** The list of triggers (-Dfaber.triggers=list): the id within the goal ("main" for the singular pending_trigger), the exclusive group (or null), and whether this entry only withdraws the trigger. */
        public final String id, group; public final boolean withdraw;

        TriggerSpec withMeta(String id, String group, boolean withdraw) { return new TriggerSpec(condition, plannedAction, signalArtifactId, signalName, signalNameAlternatives, signalValueContains, operationName, recurring, reflex, id, group, withdraw); }

        TriggerSpec(String condition, String plannedAction, String signalArtifactId,
                    String signalName, java.util.List<String> signalNameAlternatives,
                    String signalValueContains, String operationName, boolean recurring) {
            this(condition, plannedAction, signalArtifactId, signalName, signalNameAlternatives, signalValueContains, operationName, recurring, null);
        }

        TriggerSpec(String condition, String plannedAction, String signalArtifactId,
                    String signalName, java.util.List<String> signalNameAlternatives,
                    String signalValueContains, String operationName, boolean recurring, ReflexSpec reflex) {
            this(condition, plannedAction, signalArtifactId, signalName, signalNameAlternatives, signalValueContains, operationName, recurring, reflex, Triggers.MAIN, null, false);
        }

        TriggerSpec(String condition, String plannedAction, String signalArtifactId,
                    String signalName, java.util.List<String> signalNameAlternatives,
                    String signalValueContains, String operationName, boolean recurring, ReflexSpec reflex, String id, String group, boolean withdraw) {
            this.id = id; this.group = group; this.withdraw = withdraw;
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
            ReflexSpec reflex = t.has("reflex") && !t.isNull("reflex") ? ReflexSpec.parse(t.get("reflex")) : null;     // not even read with the mode off
            return new TriggerSpec(condition, plannedAction, signalArtifactId, signalName,
                    signalNameAlternatives, signalValueContains, operationName, recurring, reflex);
        }
    }

    /** One entry of "pending_triggers" (-Dfaber.triggers=list): "trigger_id" is required; {"trigger_id": "x", "withdraw": true} retires that trigger; otherwise the fields are those of pending_trigger, plus an optional "group". */
    static TriggerSpec parseListEntry(Object obj) {
        if (!(obj instanceof JSONObject)) throw new IllegalStateException("each entry of \"pending_triggers\" must be an object, but it is " + typeName(obj) + ": " + obj);
        JSONObject t = (JSONObject) obj;
        String id = Triggers.clean(reqStr(t, "trigger_id"), "trigger_id");
        if (t.optBoolean("withdraw", false)) return new TriggerSpec(null, null, null, null, new java.util.ArrayList<>(), null, null, false, null, id, null, true);
        TriggerSpec spec = TriggerSpec.parse(t);
        if (spec.condition == null || spec.plannedAction == null) throw new IllegalStateException("the trigger \"" + id + "\" needs a \"condition\" and a \"planned_action\" (or {\"trigger_id\": \"" + id + "\", \"withdraw\": true} to retire it)");
        return spec.withMeta(id, Triggers.cleanGroup(optStr(t, "group")), false);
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
    /** A step of reasoning on a goal: what this step did; optionally when or on what the agent will stop and decide (advisory: read by the scorers, not tracked), and how many steps it expects. */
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
        /** The entries of "pending_triggers" (-Dfaber.triggers=list); empty otherwise. */
        public final java.util.List<TriggerSpec> triggers;
        public final String parentGoalId;
        public final GoalKind goalKind;
        /** Both null unless the entry carries them. */
        public final ReasoningSpec reasoning;
        public final ReactivitySpec reactivity;
        /** The reason of a closing, in the model's words (-Dfaber.closereason=on); null otherwise. */
        public final String reason;

        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind) {
            this(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, null, null);
        }

        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind, ReasoningSpec reasoning, ReactivitySpec reactivity) {
            this(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, reasoning, reactivity, null);
        }

        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind, ReasoningSpec reasoning, ReactivitySpec reactivity, String reason) {
            this(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, reasoning, reactivity, reason, java.util.List.of());
        }


        IntentionEntry(String goalId, String goalDescription, String plan, GoalStatus status,
                       TriggerSpec trigger, String parentGoalId, GoalKind goalKind, ReasoningSpec reasoning, ReactivitySpec reactivity, String reason, java.util.List<TriggerSpec> triggers) {
            this.triggers = triggers;
            this.reason = reason;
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

        /** The plain pending_trigger (the id "main") and the entries of pending_triggers, in the order written. */
        public java.util.List<TriggerSpec> allTriggers() {
            java.util.List<TriggerSpec> out = new java.util.ArrayList<>(); if (trigger != null) out.add(trigger); out.addAll(triggers); return out;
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
            java.util.List<TriggerSpec> list = new java.util.ArrayList<>();
            if (Triggers.on() && g.has("pending_triggers") && !g.isNull("pending_triggers")) {          // only read with the switch on: otherwise the field is ignored, as any unknown field always was
                Object arr = g.get("pending_triggers");
                if (!(arr instanceof JSONArray)) throw new IllegalStateException("the field \"pending_triggers\" must be an array of objects, but it is " + typeName(arr) + ": " + arr);
                java.util.Set<String> seen = new java.util.HashSet<>(); if (trigger != null) seen.add(Triggers.MAIN);
                for (int i = 0; i < ((JSONArray) arr).length(); i++) {
                    TriggerSpec ts = parseListEntry(((JSONArray) arr).get(i));
                    if (!seen.add(ts.id)) throw new IllegalStateException("the trigger id \"" + ts.id + "\" appears twice in the entry of goal \"" + goalId + "\" (a plain pending_trigger is the id \"main\")");
                    list.add(ts);
                }
            }
            // Only read when a reasoning may span turns: with the mode off the two fields are ignored, as any unknown field always was, so that nothing a model writes can make a response fail that failed not before.
            ReasoningSpec reasoning = null; ReactivitySpec reactivity = null;
                if (g.has("reasoning") && !g.isNull("reasoning")) reasoning = ReasoningSpec.parse(g.get("reasoning"));
                if (g.has("reactivity") && !g.isNull("reactivity")) reactivity = ReactivitySpec.parse(g.get("reactivity"));
            String reason = ClosingReason.on() && status != null ? ClosingReason.clean(optStr(g, "reason")) : null;          // only read with the switch on: otherwise the field is ignored, as any unknown field always was
            if (Closing.outcome() && status == GoalStatus.ACHIEVED) { String o = ClosingReason.clean(optStr(g, "outcome"), Closing.CAP); if (o != null) reason = o; }          // 0.44.0: what came of an achieved goal takes the place that the reason has for a dropped one
            return new IntentionEntry(goalId, goalDescription, plan, status, trigger, parentGoalId, goalKind, reasoning, reactivity, reason, list);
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
    private final String narrationTag;        // the tag the model used for the narration (state_of_mind or mental_flow_state): the harness logs it when it is not the one the prompt in force asks for
    private final java.util.List<IntentionEntry> intentionChanges;
    private final java.util.List<ActionInfo> actions;
    private final java.util.List<Beliefs.Change> beliefChanges;          // -Dfaber.beliefs=list; empty otherwise

    private PlanResult(String stateOfMind, String narrationTag, java.util.List<IntentionEntry> intentionChanges,
                        java.util.List<ActionInfo> actions, java.util.List<Beliefs.Change> beliefChanges) {
        this.beliefChanges = beliefChanges;
        this.stateOfMind = stateOfMind;
        this.narrationTag = narrationTag;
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
            "^\\s*<(state_of_mind|mental_flow_state)>(.*?)</\\1>", Pattern.DOTALL | Pattern.MULTILINE);          // either name of the narration is read, whichever prompt is in force
    private static final Pattern INTENTION_CHANGES = Pattern.compile(
            "^\\s*<intention_changes>(.*?)</intention_changes>", Pattern.DOTALL | Pattern.MULTILINE);
    private static final Pattern ACTIONS = Pattern.compile(
            "^\\s*<actions>(.*?)</actions>", Pattern.DOTALL | Pattern.MULTILINE);

    /**
     * Reads a model reply. Whatever is wrong with it is an IllegalStateException with a message the model can act on: that is what the architecture retries, with feedback. A failure of any other kind
     * (a cast, a JSON accessor, an enum) would end the whole run as "Model cannot be accessed", so each one is turned into one.
     */
    public static PlanResult parse(String rawModelOutput) {
        try {
            var som = parseStateOfMindBlock(rawModelOutput);
            var intentionChanges = parseIntentionChangesBlock(rawModelOutput);
            var actions = parseActionsBlock(rawModelOutput, intentionChanges);
            Matcher tagM = SOM.matcher(rawModelOutput); String usedTag = tagM.find() ? tagM.group(1) : null;
            return new PlanResult(som, usedTag, intentionChanges, actions, Beliefs.parse(rawModelOutput));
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
            throw new IllegalStateException("Model output missing the " + "mental-flow-state" + " section — refusing to act without it.");
        }
        return somMatcher.group(2).trim();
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
            // A cycle with no action is allowed in exactly one case: a reasoning may span turns and this cycle advances one, said on the goal it advances.
                if (intentionChanges.stream().anyMatch(e -> e.reasoning != null)) return new java.util.ArrayList<>();
                if (IdleTurn.on()) {          // 0.24.0 (opt-in): no action and no reasoning step: the turn with no action, i.e. nothing to do now (the same as a lone WAIT, which says it with an action that is not one)
                    java.util.List<ActionInfo> idle = new java.util.ArrayList<>(); idle.add(new ActionInfo(ActionKind.WAIT, null, new JSONObject().put("kind", "WAIT").put("idle", true))); return idle;
                }
                throw new IllegalStateException("Model output's actions array is empty — every cycle commits to at least one action, or advances a step of reasoning: put a \"reasoning\" object (with a \"step\") on the entry of the goal you are deliberating on, in the intention changes.");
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
            if (kind == ActionKind.FOCUS && parsed.has("filter") && !parsed.isNull("filter")) {          // a filter that cannot be read is refused with the reason, through the ordinary retry
                try { EventFilter.parse(String.valueOf(parsed.get("filter"))); }
                catch (RuntimeException ex) { throw new IllegalStateException("The filter of a FOCUS must be {\"include\": [...], \"exclude\": [...]}, each a list of patterns with the keys kind, name, cause and value: " + ex.getMessage() + " — in " + parsed); }
            }
            if (kind == ActionKind.WAIT && TimedWait.on()) TimedWait.seconds(parsed);          // 0.25.0 (opt-in): the seconds of a timed WAIT, refused with the reason when they are not a whole number from 1 to 300
            String actionGoalId = optStr(parsed, "goal_id");
            actions.add(new ActionInfo(kind, actionGoalId, parsed));
        }

        // Invariant 1: WAIT is a decision to do nothing more this cycle. Alone, it is the idle turn; as the LAST action of a batch of INVOKEs, FOCUSes and STOP_OBSERVINGs it says that nothing is to be done until something new arrives (the successful
        // completions of those operations do not wake the agent: they are delivered with the next event). Anything else contradicts itself.
        boolean anyWait = actions.stream().anyMatch(a -> a.kind() == ActionKind.WAIT);
        if (anyWait && actions.size() > 1) {
            boolean last = actions.get(actions.size() - 1).kind() == ActionKind.WAIT;
            boolean onlyInvokesBefore = actions.subList(0, actions.size() - 1).stream().noneMatch(a -> a.kind() == ActionKind.WAIT);          // before the closing WAIT: INVOKEs, FOCUSes and STOP_OBSERVINGs (the confirmation of a FOCUS is held like the completion of an INVOKE)
            if (!last || !onlyInvokesBefore) throw new IllegalStateException("WAIT can be batched only as the LAST action of a batch: [INVOKE or FOCUS or STOP_OBSERVING, ..., WAIT] says that, after these actions, you have nothing to do until something new arrives. "
                    + "It cannot come before another action: if another action is ready, take it and drop the WAIT; if none is, " + (IdleTurn.on() ? "end the turn with no action (an empty actions array)." : "WAIT alone."));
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

    /** The tag the model wrote the narration under: state_of_mind or mental_flow_state. */
    public String getNarrationTag() { return narrationTag; }

    public String getStateOfMind() {
    	return stateOfMind;
    }

    /** What the turn changes in the list of beliefs; empty when nothing does. */
    public java.util.List<Beliefs.Change> getBeliefChanges() { return beliefChanges; }

    public java.util.List<IntentionEntry> getIntentionChanges(){
    	return intentionChanges;
    }
    
    /**
     * The slip repair: an INVOKE with no goal_id of its own whose "parameters" carry a goal_id that IS a known goal gets that goal as its own, and the parameters lose it. A copy is returned (this class is immutable); this
     * object when nothing was repaired. Each repair is appended to {@code repairs} as "artifact.operation|goal" for the caller to disclose. Nothing is repaired when the value is not text, or names no known goal, or when the action has a goal_id of its own.
     */
    public PlanResult withSlipsRepaired(java.util.function.Predicate<String> knownGoal, java.util.List<String> repairs) {
        java.util.List<ActionInfo> out = new java.util.ArrayList<>(); boolean any = false;
        for (ActionInfo a : actions) {
            JSONObject params = a.kind() == ActionKind.INVOKE ? a.content().optJSONObject("parameters") : null;
            if (params != null && (a.goalId() == null || a.goalId().isBlank()) && params.has("goal_id") && params.get("goal_id") instanceof String s && !s.isBlank() && knownGoal.test(s.trim())) {
                JSONObject copy = new JSONObject(a.content().toString()); copy.getJSONObject("parameters").remove("goal_id"); copy.put("goal_id", s.trim());
                out.add(new ActionInfo(a.kind(), s.trim(), copy)); any = true;
                repairs.add(String.valueOf(a.content().opt("artifact_id")) + "." + a.content().opt("operation_name") + "|" + s.trim());
            } else out.add(a);
        }
        return any ? new PlanResult(stateOfMind, narrationTag, intentionChanges, out, beliefChanges) : this;
    }

    public java.util.List<ActionInfo> getActions() {
    	return this.actions;
    }
    
}
