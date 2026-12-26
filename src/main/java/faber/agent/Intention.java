package faber.agent;

import java.util.List;

/**
 * The agent's current commitment toward one goal — the HOW: a plan,
 * a status, and whatever is currently being watched for on its
 * behalf, if anything. Bratman-aligned: a goal (GoalLedger) is a
 * state of affairs, owned by whoever assigned it; an intention pairs
 * that goal with the agent's own plan for pursuing it, and is
 * entirely the agent's own — including any interpretive assumptions
 * it had to make about an underspecified goal. Immutable: a revision
 * to any field produces a new Intention via the with* methods below,
 * the same "supply to revise" discipline every revisable field in
 * this architecture already follows.
 *
 * Deliberately holds real behavior, not just data — the rules for how
 * an intention's own execution proceeds (does this percept satisfy my
 * pending trigger; does addressing a fired trigger clear it or leave
 * it armed; what does it mean for this intention to conclude) belong
 * to the intention itself, not to whichever ledger or harness method
 * happens to be operating on it at the time.
 */
public final class Intention {

    /**
     * A trigger's structural matching fields, checked directly against
     * a percept's own resolved facts — never a heuristic guess at the
     * free-text condition's wording. See AgentArchitecture's percept
     * resolution (effectiveArtifactId/effectiveSignalName/
     * effectiveOperationName) for why operation-lifecycle percepts in
     * particular need resolving before they can be checked here at
     * all — they carry none of these fields directly.
     */
    public static final class PendingTrigger {
        public final String goalId;
        public final String condition;
        public final String plannedAction;
        public final String signalArtifactId;
        public final String signalName;
        public final List<String> signalNameAlternatives;
        public final String signalValueContains;
        public final String operationName;
        public final boolean recurring;
        /** The id within the goal ("main" unless the list of triggers is in use) and the exclusive group (null: none). */
        public final String id, group;

        /** The reflex declared on this trigger, or null: the harness performs it when the signal arrives. */
        public final PlanResult.ReflexSpec reflex;

        PendingTrigger(String goalId, String condition, String plannedAction,
                       String signalArtifactId, String signalName, List<String> signalNameAlternatives,
                       String signalValueContains, String operationName, boolean recurring) {
            this(goalId, condition, plannedAction, signalArtifactId, signalName, signalNameAlternatives, signalValueContains, operationName, recurring, null, Triggers.MAIN, null);
        }

        PendingTrigger(String goalId, String condition, String plannedAction,
                       String signalArtifactId, String signalName, List<String> signalNameAlternatives,
                       String signalValueContains, String operationName, boolean recurring, PlanResult.ReflexSpec reflex, String id, String group) {
            this.id = id; this.group = group;
            this.reflex = reflex;
            this.goalId = goalId;
            this.condition = condition;
            this.plannedAction = plannedAction;
            this.signalArtifactId = signalArtifactId;
            this.signalName = signalName;
            this.signalNameAlternatives = signalNameAlternatives;
            this.signalValueContains = signalValueContains;
            this.operationName = operationName;
            this.recurring = recurring;
        }

        /** True if the given name matches this trigger's primary signal_name or any of its alternatives. */
        public boolean matchesSignalName(String name) {
            if (name == null) return false;
            if (name.equals(signalName)) return true;
            return signalNameAlternatives != null && signalNameAlternatives.contains(name);
        }

        /**
         * The full structural match, given a percept's already-resolved facts: artifact id, effective
         * signal name (or one of its alternatives), operation name if this trigger cares which one, and
         * the percept's own context line if this trigger filters on a specific value within it. Resolving
         * those facts from a raw Percept is the caller's job (it needs MechanicalLog, which a trigger has
         * no business depending on); matching them, once resolved, is this trigger's own.
         */
        public boolean matches(String effectiveArtifactId, String effectiveSignalName,
                                String effectiveOperationName, String contextLine) {
            if (signalArtifactId == null || !signalArtifactId.equals(effectiveArtifactId)) return false;
            if (!matchesSignalName(effectiveSignalName)) return false;
            if (operationName != null && !operationName.equals(effectiveOperationName)) return false;
            if (signalValueContains != null) {
                if (contextLine == null) return false;
                if (!contextLine.toLowerCase().contains(signalValueContains.toLowerCase())) return false;
            }
            return true;
        }
    }

    public final String goalId;
    public final String plan;
    public final GoalStatus status;
    public final java.util.List<PendingTrigger> triggers;          // one, as always, unless the list of triggers is in use (-Dfaber.triggers=list)
    /** The reactivity the task asks for (NORMAL when the agent wrote nothing) and, optionally, what it must stay reactive to. */
    public final Reactivity reactivity;
    public final String reactivityTo;
    /** The reasoning in progress on this goal, if any: the consecutive steps without an action so far, and what the last one said. */
    public final int reasoningSteps;
    public final String lastReasoningStep, decideBy;
    public final Integer stepsPlanned;
    Intention(String goalId, String plan, GoalStatus status, PendingTrigger trigger) {
        this(goalId, plan, status, trigger == null ? java.util.List.<PendingTrigger>of() : java.util.List.of(trigger), Reactivity.NORMAL, null, 0, null, null, null);
    }

    private Intention(String goalId, String plan, GoalStatus status, java.util.List<PendingTrigger> trigger, Reactivity reactivity, String reactivityTo,
                      int reasoningSteps, String lastReasoningStep, String decideBy, Integer stepsPlanned) {
        this.goalId = goalId;
        this.plan = plan;
        this.status = status;
        this.triggers = trigger;
        this.reactivity = reactivity;
        this.reactivityTo = reactivityTo;
        this.reasoningSteps = reasoningSteps;
        this.lastReasoningStep = lastReasoningStep;
        this.decideBy = decideBy;
        this.stepsPlanned = stepsPlanned;
    }

    /** The reactivity given: a level of NORMAL clears the cue (and what it was to), which is how the agent says it no longer applies. */
    Intention withReactivity(Reactivity level, String to) {
        if (level == Reactivity.NORMAL) return new Intention(goalId, plan, status, triggers, Reactivity.NORMAL, null, reasoningSteps, lastReasoningStep, decideBy, stepsPlanned);
        return new Intention(goalId, plan, status, triggers, level, to, reasoningSteps, lastReasoningStep, decideBy, stepsPlanned);
    }

    Intention withReasoning(int consecutiveSteps, String step, String decideBy, Integer stepsPlanned) {
        return new Intention(goalId, plan, status, triggers, reactivity, reactivityTo, consecutiveSteps, step, decideBy, stepsPlanned);
    }

    /** A freshly-adopted intention: ONGOING, no trigger yet. */
    static Intention adopt(String goalId, String plan) {
        return new Intention(goalId, plan, GoalStatus.ONGOING, null);
    }

    Intention withPlan(String newPlan) {
        return new Intention(goalId, newPlan, status, triggers, reactivity, reactivityTo, reasoningSteps, lastReasoningStep, decideBy, stepsPlanned);
    }

    /** With the list of triggers: the trigger of this id is added or replaced (the others stay). Without it a goal has one trigger, and this one replaces it (null: none). */
    Intention withTrigger(PendingTrigger newTrigger) {
        java.util.List<PendingTrigger> next = new java.util.ArrayList<>();
        if (Triggers.on() && newTrigger != null) { boolean put = false; for (PendingTrigger t : triggers) { if (t.id.equals(newTrigger.id)) { next.add(newTrigger); put = true; } else next.add(t); } if (!put) next.add(newTrigger); }
        else if (newTrigger != null) next.add(newTrigger);
        return new Intention(goalId, plan, status, java.util.List.copyOf(next), reactivity, reactivityTo, reasoningSteps, lastReasoningStep, decideBy, stepsPlanned);
    }

    /** The trigger of this id retired (a withdrawal, or a reflex that could not act). */
    Intention withoutTrigger(String id) {
        java.util.List<PendingTrigger> next = new java.util.ArrayList<>(); for (PendingTrigger t : triggers) if (!t.id.equals(id)) next.add(t);
        return new Intention(goalId, plan, status, java.util.List.copyOf(next), reactivity, reactivityTo, reasoningSteps, lastReasoningStep, decideBy, stepsPlanned);
    }

    public PendingTrigger triggerById(String id) { for (PendingTrigger t : triggers) if (t.id.equals(id)) return t; return null; }

    public boolean isActive() {
        return status == GoalStatus.ONGOING;
    }

    /**
     * This intention once its currently-fired trigger has been addressed: cleared if the trigger was
     * one-shot, left exactly as is (still armed) if it was recurring. The recurring-vs-clear rule lives
     * here, on the intention itself, rather than in whichever ledger method happens to call this.
     */
    Intention withTriggerAddressed(String id) {
        PendingTrigger t = triggerById(id);
        if (t == null) return this;
        java.util.List<PendingTrigger> next = new java.util.ArrayList<>();
        for (PendingTrigger o : triggers) {
            if (o == t) { if (t.recurring) next.add(o); }                                          // a one-shot retires, a recurring one stays armed
            else if (t.group != null && t.group.equals(o.group)) { }                               // the others of its group retire with it: the race is decided
            else next.add(o);
        }
        return new Intention(goalId, plan, status, java.util.List.copyOf(next), reactivity, reactivityTo, reasoningSteps, lastReasoningStep, decideBy, stepsPlanned);
    }

    /**
     * This intention once its goal has been explicitly closed out: status set to the given value, and
     * any trigger cleared regardless of recurring — once the goal itself is done, nothing should keep
     * watching on its behalf, recurring or not.
     */
    Intention resolved(GoalStatus newStatus) {
        return new Intention(goalId, plan, newStatus, java.util.List.of(), Reactivity.NORMAL, null, 0, null, null, null);     // a goal that is closed out is no longer reasoned on, and asks for no reactivity
    }
}
