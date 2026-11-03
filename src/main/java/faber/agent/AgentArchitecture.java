package faber.agent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONObject;
import faber.agent.LlmClient.LlmCallResult;
import faber.agent.formal.Coherence;
import faber.agent.formal.CoreTuple;
import faber.agent.formal.TupleExtractor;
import faber.agent.formal.WellFormedness;
import faber.agent.stages.StageProfile;
import faber.environment.Artifact;
import faber.environment.Workspace;
import faber.environment.WorkspaceArtifact;
import faber.environment.UserConsoleArtifact;
import faber.environment.AlarmArtifact;
import faber.environment.NotebookArtifact;
import faber.environment.Manual;

public class AgentArchitecture {

	final static private long PERCEPT_TIMEOUT = 30_000;

	// The four artifacts every agent is always spawned with — their manuals now live once in the
	// system prompt (see SystemPrompt's own appended manuals) rather than being repeated in
	// getWorkspaceContextBlock() every cycle. Sourced from each artifact's own .type field, the
	// same one used to register it in Workspace.initDefaultArtifacts() and the same one
	// SystemPrompt appends the manual for — one definition of "what these four are," not a second,
	// separately-maintained list that could drift from it.
	private static final Set<String> STANDARD_TYPES = Set.of(
			WorkspaceArtifact.type, UserConsoleArtifact.type, AlarmArtifact.type, NotebookArtifact.type);

	private final SeedGoal seedGoal;

	private Agent agent;

	private EventQueue eventQueue;
	private Workspace workspace;

	private MechanicalLog mechanicalLog;
	private final java.util.Map<String, MechanicalLog.PendingOp> thisCycleResolvedOps = new java.util.HashMap<>();

	private StateOfMind stateOfMind;
	private GoalLedger goalLedger;
	private IntentionLedger intentionLedger;

	/** Thread-safe — see IntentionLedger.isActiveSafe's own doc comment. Exists specifically for a
	 *  scenario driver needing to know "has this goal genuinely left ONGOING INTENTIONS yet" as a
	 *  real readiness condition, rather than inferring it from a fixed sleep or message count. */
	public boolean isGoalActive(String goalId) { return intentionLedger.isActiveSafe(goalId); }

	/** Thread-safe — see IntentionLedger.resolvedGoalsCount's own doc comment. */
	public int resolvedGoalsCount() { return intentionLedger.resolvedGoalsCount(); }

	private List<Percept> currentPercepts;	
	private PlanResult currentPlanResult;
	private ActResult currentActResult;
	

	private CoreTuple previousTuple;
	// One entry per action this cycle committed to (length 1 for an ordinary single-action cycle) —
	// see PlanResult's and TupleExtractor's own doc comments for why a cycle is no longer
	// necessarily one tuple.
	private List<CoreTuple> currentCoreTuples;
	private List<WellFormedness.Result> currentWFs;
	private List<Coherence.Result> currentCoherences;
    
	/* LLM related */
	private String currentContext;

	// The agent's local clock (ClockMode; off unless -Dfaber.clock=on): what the harness knows about time, shown to the agent. Nothing here changes the behaviour of a run with the clock off.
	private final boolean clockOn = ClockMode.enabled();
	private java.time.Instant agentStartedAt = null, cycleStartedAt = null, previousCycleStartedAt = null;
	private long previousCallMillis = 0, previousOutputTokens = 0;
	private String currentClockBlock = "";

	// Reasoning may span turns (ReasoningMode; off unless -Dfaber.reasoning=on): the goal being reasoned on and how many consecutive cycles without an action it has had. A cycle that acts resets it.
	private final boolean reasoningOn = ReasoningMode.enabled();
	private final java.util.Map<String, Integer> reasoningStreak = new java.util.HashMap<>();

	// Reflexes (ReflexMode; off unless -Dfaber.reflex=on): a reaction the agent pre-committed, performed by the harness when the percept arrives, with no model call. The engine keeps its own snapshot of the active reflexes
	// (the ledgers have one writer, this cycle) and reports every firing here, to be told to the mind in the next context: no silent action.
	private final boolean reflexOn = ReflexMode.enabled();
	private ReflexEngine reflexEngine;
	private String currentReflexBlock = "";
	private java.util.List<String> currentPerceptStamps = java.util.List.of();
	private LlmCallResult currentLLMCallResult;

	private TupleExtractor extractor;
	private StageProfile stageProfile;
	private List<CoreTuple> tupleTrace;
	private AtomicInteger correlationCounter;

	private long nextCycleToRun;	
	
	private LlmClient llm;
	/** How this agent talks to its model: which one, with what limits, which system prompt. The architecture names no model and no provider. */
	private final LlmProfile profile;
	private final String systemPrompt;

	public static record ActResult(
			String act,
			boolean committedToWait) {}

	public static record CycleResult(
			long cycleNumber, 
			List<Percept> senseResult,
			String stateOfMind,
			PlanResult planResult, 
			ActResult actResult,
			List<CoreTuple> coreTuples,
			List<WellFormedness.Result> wfs,
			List<Coherence.Result> coherences,
			LlmCallResult llmCallResult) {
	}

	
	/** An architecture with a client of its own (a scripted one in tests): it reads the system prompt and takes the call settings of the default profile. */
	public AgentArchitecture(Agent agent, EventQueue eventQueue, LlmClient llmClient, SeedGoal seedGoal) {
		this(agent, eventQueue, llmClient, LlmProfiles.defaultProfile(), seedGoal);
	}

	/** An architecture for a profile: it builds the profile's client and reads the profile's system prompt. */
	public AgentArchitecture(Agent agent, EventQueue eventQueue, LlmProfile profile, SeedGoal seedGoal) {
		this(agent, eventQueue, profile.newClient(), profile, seedGoal);
	}

	/** An architecture with the default profile (LlmProfiles.defaultProfile: the catalog's default, adjusted by the process-wide properties). */
	public AgentArchitecture(Agent agent, EventQueue eventQueue, SeedGoal seedGoal) {
		this(agent, eventQueue, LlmProfiles.defaultProfile(), seedGoal);
	}

	/** An architecture with a client of its own AND a profile (a scripted client that must be handed the profile's system prompt, in tests and experiments). */
	public AgentArchitecture(Agent agent, EventQueue eventQueue, LlmClient llmClient, LlmProfile profile, SeedGoal seedGoal) {
		this.eventQueue = eventQueue;
		this.agent = agent;
		llm = llmClient;
		this.profile = profile;
		this.systemPrompt = profile.systemPrompt();
		this.seedGoal = seedGoal;
	}

	public LlmProfile profile() { return profile; }

	/** The client in use: what a run asks for the model's id. */
	public LlmClient llmClient() { return llm; }

	void init(Workspace workspace) {
		this.workspace = workspace;
		mechanicalLog = new MechanicalLog();

		stageProfile = StageProfile.stage0();
		extractor = new TupleExtractor.HeuristicTupleExtractor();

		stateOfMind = new StateOfMind();
		goalLedger = new GoalLedger();
		intentionLedger = new IntentionLedger();

		// Registered directly by the harness, not via a model-authored <intention_changes> entry —
		// this goal exists from cycle one, before any model output has happened at all, which is
		// exactly the case the wire protocol has no way to represent on its own. Every goal the model
		// itself introduces can cite this as parent_goal_id, giving even an idle moment (observing
		// user-console-01 by default, with nothing else pending, in the assistant case — or the
		// equivalent idle moment for whatever this agent was actually seeded with) a real, registered
		// goal to be goal-directed relative to, rather than defaulting to REACTIVE for lack of
		// anywhere to attach. See the "Goal hierarchy" section of the system prompt for what this
		// changes for the model — REACTIVE is no longer a tolerated possibility at all now (WF8):
		// given a goal always exists to attach to, its occurrence is always a missed citation, not a
		// genuine category of action. This is general, not assistant-specific: an agent is never
		// spawned without a goal at all — which one is exactly what SeedGoal parameterizes.
		//
		// kind and plan are always passed null here, deliberately — SeedGoal carries only goalId and
		// description now, on purpose (see SeedGoal's own doc): both are left entirely for the
		// model's own first cycle to supply, the same ordinary way it would for any goal it
		// introduces itself. kindOf() renders an unset kind as TO_BE_DECIDED, honestly, rather than
		// a silently-plausible default; a null plan renders honestly as absent the same way, per
		// GoalLedger/IntentionLedger's own null-handling, already confirmed safe for exactly this.
		//
		// Registering only the goal (GoalLedger) and not also an intention (IntentionLedger) would
		// leave it invisible in ONGOING INTENTIONS — that rendering reads activeIntentions(), which
		// has no entry for a goal that was never given a plan. A registered-but-invisible seed goal
		// is worse than not having one at all: the model would have to take the system prompt's word
		// for its existence, cycle after cycle, with nothing in its own context ever confirming it.
		// Both ledgers are seeded together here for exactly that reason.
		goalLedger.registerOrUpdate(seedGoal.goalId(), seedGoal.description(), null, null);
		intentionLedger.registerOrUpdate(seedGoal.goalId(), null);

		tupleTrace = new ArrayList<>();
		correlationCounter = new AtomicInteger(0);

		previousTuple = null;
		nextCycleToRun = 1;
	}

	public void notifyFailureForDisposedArtifactPendingOps(String artifactId) {
		for (String pendingId : mechanicalLog.pendingOpsFor(artifactId)) {
			mechanicalLog.resolve(pendingId);
			eventQueue.publish(Percept.operationFailed(pendingId, "artifact disposed before completion"));
		}
	}

	
	public void runOneCycle() throws Exception {
		sense();		
		plan();		
		act();
		doChecks();		
		nextCycleToRun++;
	}

	private void sense() throws InterruptedException {		
		if (currentActResult != null && currentActResult.committedToWait()) {
			currentPercepts = eventQueue.awaitAtLeastOne(PERCEPT_TIMEOUT);
		} else {
			currentPercepts = eventQueue.drainAll();
		}
		if (reflexOn && !currentPercepts.isEmpty() && ReflexMode.settleMillis() > 0) {          // the rest of the burst this percept began (a property update, then a signal), and the notice of the reflex that dealt with it
			Thread.sleep(ReflexMode.settleMillis());
			java.util.List<Percept> all = new java.util.ArrayList<>(currentPercepts); all.addAll(eventQueue.drainAll()); currentPercepts = all;
		}
		currentContext = assembleContext(currentPercepts);
	}

	private void plan() {
		// Retries the LLM call itself, not the whole cycle — percepts are captured once, above, and
		// never re-sensed, since a failed parse must not cost the agent the very percepts that
		// triggered this cycle. Only the call+parse step retries; each attempt's tokens are summed
		// honestly into the final reported total, since real cost was spent on every attempt, not
		// just the one that happened to succeed.
		final int maxAttempts = profile.formatAttempts;
		String attemptContext = currentContext;
		LlmClient.LlmCallResult lastCallResult = null;
		currentPlanResult = null;
		long sumInputNonCached = 0, sumCacheCreation = 0, sumCacheRead = 0, sumOutput = 0;
		final long planStartedNanos = System.nanoTime();

		try {
			for (int attempt = 1; attempt <= maxAttempts; attempt++) {
				
				lastCallResult = llm.plan(systemPrompt, attemptContext);
				
				sumInputNonCached += lastCallResult.numInputTokens();
				sumCacheCreation += lastCallResult.cacheCreationInputTokens();
				sumCacheRead += lastCallResult.cacheReadInputTokens();
				sumOutput += lastCallResult.numOutputTokens();
	
				try {
					currentPlanResult = PlanResult.parse(lastCallResult.output());
					validateReasoning(currentPlanResult);
					validateReflexes(currentPlanResult);              // a reflex is checked when it is DECLARED, not when it fires: the operation, the parameters and the {names} it binds must exist, or the response is malformed, with what exists          // a cycle with no action: on an open goal, and within the bound; otherwise it is malformed, with the reason, like any other
					break;
				} catch (IllegalStateException parseError) {
					if (attempt == maxAttempts) {
						throw new IllegalStateException("Model output remained malformed after " + maxAttempts
								+ " attempts — giving up rather than retry indefinitely. Last parse error: "
								+ parseError.getMessage(), parseError);
					}
					System.out.println("[RETRY] cycle " + nextCycleToRun + ", attempt " + attempt
							+ " produced malformed output (" + parseError.getMessage() + "). Retrying with feedback.");
					// What was discarded would otherwise leave no trace: log why it stopped and what it looked like.
					String discarded = lastCallResult.output() == null ? "" : lastCallResult.output();
					System.out.println("[RETRY] diagnostics: stop_reason=" + lastCallResult.stopReason() + ", output_tokens=" + lastCallResult.numOutputTokens()
							+ ", chars=" + discarded.length() + ". Discarded output starts: <<" + discarded.substring(0, Math.min(300, discarded.length())).replace("\n", "\\n")
							+ ">> ... ends: <<" + discarded.substring(Math.max(0, discarded.length() - 200)).replace("\n", "\\n") + ">>");
					String lengthNote = lastCallResult.truncated()
							? " Your previous response was cut off at the output length limit — it was too long to finish. Be much more concise this time: "
									+ "a shorter state of mind, and shorter plan texts. Do not enumerate every item; say only what changed or newly matters."
							: "";
					attemptContext = currentContext + "\n\n[NOTE: your previous response for this turn could not be "
							+ "parsed and was entirely discarded — nothing from it was acted on or recorded, "
							+ "so nothing is lost by trying again. The specific problem was: "
							+ parseError.getMessage() + " Please produce a fresh, complete response in the "
							+ "required three-part format — your reasoning, then your goals list, then your "
							+ "action — double-checking that every JSON object and array you open is properly "
							+ "closed before you finish." + lengthNote + "]";
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new IllegalStateException("Model cannot be accessed " + ex.getMessage());
		}

		currentLLMCallResult = new LlmClient.LlmCallResult(
				lastCallResult.output(), sumInputNonCached, sumOutput, sumCacheCreation, sumCacheRead);
		previousCycleStartedAt = cycleStartedAt; previousCallMillis = (System.nanoTime() - planStartedNanos) / 1_000_000; previousOutputTokens = sumOutput;     // for the next cycle's [CLOCK] block
		stateOfMind.update(currentPlanResult.getStateOfMind());
		
	}
		
	private void act() {
		boolean committedToWait = false;
		java.util.List<String> actDescriptions = new java.util.ArrayList<>();
		if (currentPlanResult.getActions().isEmpty()) noteReasoningStep(actDescriptions); else { reasoningStreak.clear(); intentionLedger.endReasoning(); }

		// Dispatched in sequence — since Java itself is single-threaded — but never waiting between
		// them: each dispatch here was already fire-and-forget before batching existed (INVOKE
		// publishes operation_started synchronously then returns immediately; its own completion
		// arrives later, as its own percept, exactly as for a single action). Batching several
		// independent actions in one cycle changes nothing about how any one of them is dispatched,
		// only how many get dispatched before the cycle's own bookkeeping (doChecks) runs.
		for (var actTodo : currentPlanResult.getActions()) {
			JSONObject content = actTodo.content();

			switch (actTodo.kind()) {
			case WAIT:
				// Parse-time invariant (PlanResult) guarantees WAIT is never batched with anything
				// else, so this branch is always the sole action in the loop.
				committedToWait = true;
				actDescriptions.add("wait");
				break;

			case INVOKE: {
				String artifactId = content.getString("artifact_id");
				String operation = content.getString("operation_name");
				JSONObject args = content.getJSONObject("parameters");
				Artifact target = workspace.instanceOf(artifactId);
				if (target == null) {
					// Refused outright — no operation_started, per the system prompt's rule that a
					// request refused before ever starting fails without one.
					eventQueue.publish(Percept.operationFailed(newCorrelationId(), "no such artifact: " + artifactId));
					break;
				}
				String correlationId = newCorrelationId();
				mechanicalLog.recordInvocation(correlationId, artifactId, operation);
				target.invoke(agent, operation, args, correlationId); // publishes operation_started itself, synchronously
				actDescriptions.add("invoke " + artifactId + "." + operation + "(" + args + ")");
				break;
			}

			case FOCUS: {
				String artifactId = content.getString("artifact_id");
				try {
					workspace.startObserving(agent, artifactId);
					actDescriptions.add("focus " + artifactId);
				} catch (IllegalArgumentException e) {
					// Pre-existing gap this change would otherwise have walked straight into:
					// refusing
					// STOP_OBSERVING on an always-observed artifact needs this same handling, so
					// FOCUS
					// gets it too now rather than being allowed to crash the loop on a bad id.
					actDescriptions.add("focus " + artifactId + " refused - reason: " + e.getMessage());
				}
				break;
			}

			case STOP_OBSERVING: {
				String artifactId = content.getString("artifact_id");
				try {
					workspace.stopObserving(agent, artifactId);
					actDescriptions.add("stop_observing " + artifactId);
				} catch (IllegalArgumentException e) {
					actDescriptions.add("stop_observing" + artifactId + " refused");
				}
				break;
			}
			}
		}
		currentActResult = new ActResult(String.join("\n", actDescriptions), committedToWait);	
	}
	
	
	private void doChecks() {
		// checkTriggerFidelity must run BEFORE extract() — extract() is what applies this cycle's own
		// <intention_changes> to the ledgers (registering a new trigger, clearing one via resolveGoal),
		// and checkTriggerFidelity needs to see each trigger's PRE-this-cycle state to check whether
		// THIS cycle's percepts satisfied it. Reordering these (extract() first) silently loses every
		// resolution where the same cycle that satisfies a trigger also replaces or clears it — which,
		// in practice, is nearly every real resolution, since acting on a satisfied trigger almost always
		// means moving on to a new plan/trigger or closing the goal out in that same cycle. Confirmed via
		// a real run (Scenario05) that showed zero TriggerFidelity output at any resolution point despite
		// WF and Coherence both reporting normally — the audit wasn't failing, it was running against a
		// ledger this cycle's own update had already overwritten.
		checkTriggerFidelity();

		// Same reasoning applies to C3 (Coherence): "already satisfied" has to mean satisfied as of
		// BEFORE this cycle's own action(s), not after — the common, correct pattern of a cycle both
		// delivering a goal's result and marking it achieved in the same <intention_changes> entry
		// must not be judged as targeting an already-satisfied goal. Captured once per action here,
		// in the same order actions/tuples are built in, before extract() below mutates the ledger —
		// each action may cite a different goal, so this can't be a single, cycle-wide flag anymore.
		java.util.List<Boolean> wasAlreadySatisfiedBeforeThisCycle = new java.util.ArrayList<>();
		for (var actTodo : currentPlanResult.getActions()) {
			String actionGoalId = actTodo.goalId();
			GoalStatus priorStatus = actionGoalId != null ? intentionLedger.statusOf(actionGoalId) : null;
			wasAlreadySatisfiedBeforeThisCycle.add(
					priorStatus == GoalStatus.ACHIEVED || priorStatus == GoalStatus.DROPPED);
		}

		currentCoreTuples = extractor.extract(currentPercepts, currentPlanResult, goalLedger, intentionLedger);
		for (PlanResult.IntentionEntry e : currentPlanResult.getIntentionChanges())
			if (e.reasoning != null) intentionLedger.recordReasoning(e.goalId, e.reasoning, reasoningStreak.getOrDefault(e.goalId, 0));
		syncReflexRules();
		checkWellformedness();
		checkCoherence(wasAlreadySatisfiedBeforeThisCycle);
	}
	
	
	
	/**
	 * Audit-only, not a hard gate — mirrors C2's status. For each pending trigger,
	 * checks whether this cycle's percepts satisfy its condition (crude keyword
	 * overlap, the same honestly-simplified style as Coherence's C1) and, if so,
	 * whether this cycle's action addresses it (its goalId matches). A
	 * satisfied-but-unaddressed trigger is flagged, not blocked — the agent may
	 * have a legitimate reason to defer or reconsider (Bratman: intentions are
	 * revisable, just not silently so), and adjudicating that is left to a
	 * human/audit process, not enforced online.
	 *
	 * "Addressed by action" now checks whether ANY of this cycle's (possibly
	 * several, batched) actions cites the trigger's goal id — a batch resolving
	 * several distinct pending triggers at once is exactly the kind of outcome
	 * this mechanism exists to recognize as legitimate, not something to flag
	 * just because it wasn't the cycle's only action.
	 *
	 * "Addressed" also recognizes a second, independent path, found necessary
	 * from a real run: this method runs before the same cycle's <intention_changes> array is
	 * processed into the ledger (that happens later, in the extractor), so it
	 * previously had no way to see that the model had already resolved the
	 * trigger's goal via "status" in <intention_changes> this very cycle — even when the
	 * action itself (e.g. a plain send_msg_to_user reporting the outcome) never
	 * cited that goal_id. The goal got closed out correctly; only the audit was
	 * blind to it, producing a false-positive warning for a genuinely-addressed
	 * commitment. Checking result.getIntentionChanges() directly, before it's processed,
	 * closes that gap without weakening the check for a genuinely-ignored
	 * trigger — one with neither an action citation nor a status update has
	 * addressed nothing, and still warns exactly as before.
	 */
	private void checkTriggerFidelity() {
		for (Intention.PendingTrigger trigger : List.copyOf(intentionLedger.pendingTriggers().values())) {
			boolean satisfied = conditionSatisfied(trigger, currentPercepts);
			if (!satisfied)
				continue;

			boolean addressedByAction = currentPlanResult.getActions().stream()
					.anyMatch(a -> trigger.goalId.equals(a.goalId()));
			boolean addressedByResolution = resolvedInIntentionChangesThisCycle(trigger.goalId, currentPlanResult.getIntentionChanges());
			boolean addressed = addressedByAction || addressedByResolution;
			if (addressed) {
				intentionLedger.resolveTrigger(trigger.goalId);
				String via = addressedByAction ? "action cited it directly"
						: "goal marked achieved/dropped this cycle, action did not cite it";
				System.out.println("[TriggerFidelity] resolved: " + trigger.goalId + " (via: " + via + ")"
						+ (trigger.recurring ? " (recurring — stays active)" : ""));
			} else {
				System.out.println("[TriggerFidelity][WARNING] condition satisfied for goal '" + trigger.goalId
						+ "' this cycle, but action does not address it (planned: " + trigger.plannedAction + ")");
			}
		}
	}
	
	
	private void checkWellformedness() {
		currentWFs = new java.util.ArrayList<>();
		Set<String> groundedSource = new LinkedHashSet<>();
		for (Percept p : currentPercepts)
			groundedSource.add(p.toContextLine());
		for (CoreTuple tuple : currentCoreTuples) {
			if (!stageProfile.relationAllowed(tuple.r)) {
				throw new IllegalStateException("Relation " + tuple.r + " used but its layer isn't active "
						+ "in this StageProfile — a layer leaking in without being declared.");
			}
			currentWFs.add(WellFormedness.check(tuple, groundedSource, goalLedger, intentionLedger));
		}
	}
	
	private void checkCoherence(java.util.List<Boolean> wasAlreadySatisfiedBeforeThisCycle) {
		currentCoherences = new java.util.ArrayList<>();
		// C4's whole purpose is catching genuine stalling — repeating an action across DIFFERENT
		// cycles with nothing new having arrived. Two sibling actions within the SAME batch, both
		// reacting to the same perceived moment, are never that: they are two distinct, deliberate
		// commitments made together, which is the entire point of batching. Every tuple in this
		// batch is therefore compared against the same fixed reference — the last tuple of the
		// PREVIOUS cycle — never against a sibling produced by this same cycle. Confirmed necessary
		// by a real run: an earlier version of this method advanced previousTuple after each tuple
		// within the batch, which meant two genuinely different, correctly-batched actions citing
		// the same goal (sharing this cycle's own W, G, A, and r by construction) were compared
		// against each other and flagged as a false C4 "identical tuple" violation.
		CoreTuple referenceForThisCycle = previousTuple;
		for (int i = 0; i < currentCoreTuples.size(); i++) {
			CoreTuple tuple = currentCoreTuples.get(i);
			// C1's keyword-overlap check wants whichever of goal description/plan the model actually
			// supplied — an action's own justification typically cites specific plan detail (an
			// operation, a date) at least as often as the more abstract goal, so both are combined
			// rather than picking one.
			String goalContent = tuple.isReactive() ? null : combineGoalDescriptionAndPlan(
					goalLedger.descriptionOf(tuple.G), intentionLedger.planOf(tuple.G));
			currentCoherences.add(Coherence.check(tuple, referenceForThisCycle, goalContent,
					wasAlreadySatisfiedBeforeThisCycle.get(i)));
			tupleTrace.add(tuple);
		}
		// Advances exactly once per cycle, after the whole batch — the next cycle's own tuples (or
		// its own batch of several) are compared against the LAST action actually taken this cycle,
		// the same "most recent real thing that happened" C4 always meant, whether that cycle
		// committed to one action or several.
		if (!currentCoreTuples.isEmpty()) {
			previousTuple = currentCoreTuples.get(currentCoreTuples.size() - 1);
		}
	}
	

	
	public CycleResult getLastCycleResult() {
		return new CycleResult(nextCycleToRun, currentPercepts, this.getFullStateOfMind(), currentPlanResult, currentActResult,  currentCoreTuples, currentWFs, currentCoherences, currentLLMCallResult);
	}

	/**
	 * Renders every currently active intention — not only ones with an
	 * attached trigger — harness-authored context, never compressed.
	 * Deliberately lives here rather than on either ledger: it needs
	 * both a goal's description (GoalLedger) and its intention's plan
	 * and trigger (IntentionLedger) together, and neither ledger has a
	 * reference to the other by design (see IntentionLedger's own class
	 * doc). A goal's description and its intention's plan are each
	 * shown unconditionally when present; a trigger, if one exists, is
	 * shown alongside via its free-text condition and planned action —
	 * the structural matching fields are for the harness's own
	 * mechanical check, not something the agent needs read back to it.
	 */
	private String ongoingIntentionsBlock() {
		StringBuilder sb = new StringBuilder();
		for (Intention i : intentionLedger.activeIntentions()) {
			sb.append("- goal: ").append(i.goalId);
			String description = goalLedger.descriptionOf(i.goalId);
			if (description != null) sb.append("\n - goal_description: ").append(description);
			String parentGoalId = goalLedger.parentOf(i.goalId);
			if (parentGoalId != null) sb.append("\n - in service of: ").append(parentGoalId);
			sb.append("\n - kind: ").append(goalLedger.kindOf(i.goalId).toJsonValue());
			if (i.plan != null) sb.append("\n - plan: ").append(i.plan);
			if (reflexOn && i.trigger != null && i.trigger.reflex != null) {
				var rf = i.trigger.reflex;
				sb.append("\n - reflex (the harness does it when the signal arrives, and you are told): when ").append(i.trigger.signalName).append(" arrives from ").append(i.trigger.signalArtifactId).append(", invoke ")
				  .append(rf.artifactId).append('.').append(rf.operationName).append(rf.parameters).append(i.trigger.recurring ? " (recurring)" : " (one-shot)").append("; reason: ").append(rf.reason).append("; fired ").append(reflexEngine().firesOf(i.goalId)).append(" times");
			}
			if (reasoningOn) {
				if (i.reactivity != Reactivity.NORMAL) sb.append("\n - reactivity: ").append(i.reactivity.toJsonValue()).append(i.reactivityTo != null ? " (to: " + i.reactivityTo + ")" : "");
				if (i.reasoningSteps > 0) {
					sb.append("\n - reasoning: step ").append(i.reasoningSteps).append(" of at most ").append(ReasoningMode.bound()).append(" without an action — ").append(i.lastReasoningStep);
					if (i.decideBy != null) sb.append("; decide by: ").append(i.decideBy);
					if (i.stepsPlanned != null) sb.append("; about ").append(i.stepsPlanned).append(" steps planned");
					if (i.reasoningSteps >= ReasoningMode.bound()) sb.append("\n - NOTICE: this is the last step of reasoning without an action that this goal accepts: decide, drop the goal, or act");
				}
			}

			if (i.trigger != null) {
				sb.append("\n - condition: ").append(i.trigger.condition)
				  .append("\n - planned_action: ").append(i.trigger.plannedAction);
				if (i.trigger.recurring) {
					sb.append("\n (recurring — stays active after firing)");
				}
			}
			sb.append('\n');
		}
		String active = sb.length() == 0 ? "(none)" : sb.toString().stripTrailing();

		// Already-resolved goals, compact and separate from the active list above — the harness-
		// guaranteed answer to "was this goal already closed out," so a goal's absence above is
		// never the only signal available for that question. See IntentionLedger.resolvedIntentions
		// for the real, recurring confusion (a resolved goal re-registered a cycle or two later, as
		// though it had never existed) this exists to prevent. Shown in full, unbounded, the same
		// choice this project has made elsewhere (manuals, workspace state) when correctness came
		// first and cost at scale was left as a documented, not-yet-stress-tested open question
		// rather than a reason to withhold a harness-guaranteed fact.
		StringBuilder resolved = new StringBuilder();
		for (Intention i : intentionLedger.resolvedIntentions()) {
			if (resolved.length() > 0) resolved.append(", ");
			resolved.append(i.goalId).append(" (").append(i.status.toJsonValue()).append(")");
		}
		if (resolved.length() > 0) {
			active += "\n\nAlready resolved this session (not active, never re-register these): " + resolved;
		}
		return active;
	}

	private String getFullStateOfMind() {
		StringBuffer sb = new StringBuffer("");
		sb.append("[ONGOING INTENTIONS]\n").append(ongoingIntentionsBlock()).append("\n");
		sb.append("[STATE OF MIND]\n").append(stateOfMind.current()).append("\n");
		return sb.toString();
	}

	public long getNextCycleToRun() {
		return nextCycleToRun;
	}

	public List<CoreTuple> trace() {
		return tupleTrace;
	}

	/** The id of the goal this agent was actually spawned with — "serve-user" for the assistant
	 *  default, whatever SeedGoal.goalId() was supplied otherwise. */
	public String seedGoalId() {
		return seedGoal.goalId();
	}


	private String assembleContext(List<Percept> percepts) {
		thisCycleResolvedOps.clear();
		java.time.Instant now = java.time.Instant.now(); java.util.List<String> stamps = new java.util.ArrayList<>();
		if (clockOn) {
			if (agentStartedAt == null) agentStartedAt = now;
			cycleStartedAt = now;
			currentClockBlock = ClockMode.block(now, agentStartedAt, previousCycleStartedAt, previousCallMillis, previousOutputTokens);
			for (Percept p : percepts) stamps.add(ClockMode.stamp(p.timestamp, now));
		}
		currentPerceptStamps = stamps;
		collectReflexNotices();
		StringBuilder sb = new StringBuilder();
		sb.append("[MECHANICAL LOG]\n").append(mechanicalLog.toContextBlock()).append("\n\n");
		sb.append("[WORKSPACE]\n").append(this.getWorkspaceContextBlock()).append("\n");
		sb.append("[ONGOING INTENTIONS]\n").append(ongoingIntentionsBlock()).append("\n\n");
		sb.append("[STATE OF MIND]\n").append(stateOfMind.current()).append("\n\n");
		if (clockOn) sb.append(currentClockBlock).append('\n');
		if (!currentReflexBlock.isEmpty()) sb.append(currentReflexBlock).append('\n');
		sb.append("[NEW PERCEPTS]\n");
		if (percepts.isEmpty()) {
			sb.append("(none)\n");
		} else {
			int pi = 0;
			for (Percept p : percepts) {
				sb.append("- ").append(p.toContextLine()).append(clockOn ? stamps.get(pi) : "").append('\n'); pi++;
				if (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED) {
					MechanicalLog.PendingOp resolved = mechanicalLog.resolve(p.correlationId);
					if (resolved != null) {
						thisCycleResolvedOps.put(p.correlationId, resolved);
					}
				}
			}
		}
		return sb.toString();
	}

	public String dumpLightContext() {
		StringBuilder sb = new StringBuilder();
		sb.append("[MECHANICAL LOG]\n").append(mechanicalLog.toContextBlock()).append("\n");
		sb.append("[WORKSPACE]\n").append(this.dumpLightWorkspaceContextBlock());
		if (clockOn) sb.append(currentClockBlock);
		if (!currentReflexBlock.isEmpty()) sb.append(currentReflexBlock);
		sb.append("[NEW PERCEPTS]\n");
		if (currentPercepts.isEmpty()) {
			sb.append("(none)\n");
		} else {
			int pi = 0;
			for (Percept p : currentPercepts) {
				sb.append("- ").append(p.toContextLine()).append(clockOn && pi < currentPerceptStamps.size() ? currentPerceptStamps.get(pi) : "").append('\n'); pi++;
				if (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED) {
					mechanicalLog.resolve(p.correlationId);
				}
			}
		}
		return sb.toString();
	}
	
	public String dumpLastCycleIntentionChanges() {
		StringBuilder sb = new StringBuilder();
		if (currentPlanResult.getIntentionChanges().size() > 0) {
			for (var g: currentPlanResult.getIntentionChanges()) {
				sb.append("- goal id: " + g.goalId);
				if (g.status != null) {
					sb.append("\n - status: " + g.status.toJsonValue());
				}
				if (g.goalDescription != null) {
					sb.append("\n - goal_description: " + g.goalDescription);
				}
				if (g.parentGoalId != null) {
					sb.append("\n - parent_goal_id: " + g.parentGoalId);
				}
				if (g.goalKind != null) {
					sb.append("\n - goal_kind: " + g.goalKind.toJsonValue());
				}
				if (g.plan != null) {
					sb.append("\n - plan: " + g.plan);
				}
				if (g.trigger != null && g.trigger.reflex != null) {
					var rf = g.trigger.reflex;
					sb.append("\n - reflex: invoke " + rf.artifactId + "." + rf.operationName + rf.parameters + " when " + g.trigger.signalName + " arrives from " + g.trigger.signalArtifactId + (g.trigger.recurring ? " (recurring)" : " (one-shot)") + "; reason: " + rf.reason);
				}
				if (g.reactivity != null) {
					sb.append("\n - reactivity: " + g.reactivity.level.toJsonValue() + (g.reactivity.to != null ? " (to: " + g.reactivity.to + ")" : ""));
				}
				if (g.reasoning != null) {
					sb.append("\n - reasoning: " + g.reasoning.step + (g.reasoning.decideBy != null ? " | decide_by: " + g.reasoning.decideBy : "") + (g.reasoning.stepsPlanned != null ? " | steps_planned: " + g.reasoning.stepsPlanned : ""));
				}
				if (g.trigger != null) {
					sb.append("\n - trigger: condition=" + g.trigger.condition
							+ ", signal=" + g.trigger.signalArtifactId + "/" + g.trigger.signalName
							+ ", signal_name_alternatives=" + g.trigger.signalNameAlternatives
							+ ", operation_name=" + g.trigger.operationName
							+ ", value_contains=" + g.trigger.signalValueContains
							+ ", recurring=" + g.trigger.recurring);
				}
				sb.append("\n");
			}
		} else {
			sb.append("(none)\n");
		}
		return sb.toString();
	}
	


	/** The first entry of a plan that carries a reasoning object (the goal this cycle reasons on), or null. */
	private static PlanResult.IntentionEntry reasoningEntry(PlanResult plan) {
		for (PlanResult.IntentionEntry e : plan.getIntentionChanges()) if (e.reasoning != null) return e;
		return null;
	}

	/**
	 * A cycle with no action is a step of reasoning, and must be a well-formed one: on a goal that is open (registered and ongoing, or introduced by this very entry), not one this entry closes, and within
	 * the bound of consecutive steps without an action. Anything else is refused as malformed, with the reason, and retried like any other malformed response. With the mode off, or when the cycle acts, nothing is checked.
	 */
	private void validateReasoning(PlanResult plan) {
		if (!reasoningOn || !plan.getActions().isEmpty()) return;
		PlanResult.IntentionEntry e = reasoningEntry(plan);
		if (e == null) throw new IllegalStateException("a cycle with no action must advance a reasoning");
		boolean introducedNow = !intentionLedger.isRegistered(e.goalId)       // introduced by this cycle: ANY entry of it for this goal carries the description (the introduction and the step may be one entry or two)
				&& plan.getIntentionChanges().stream().anyMatch(x -> e.goalId.equals(x.goalId) && x.goalDescription != null);
		if (!intentionLedger.isActive(e.goalId) && !introducedNow)
			throw new IllegalStateException("a step of reasoning is a step on an open goal, and \"" + e.goalId + "\" is not one (it is not registered, or it is already closed): reason on a goal you have adopted, or act");
		if (e.status == GoalStatus.ACHIEVED || e.status == GoalStatus.DROPPED)
			throw new IllegalStateException("an entry that closes a goal cannot also be a step of reasoning on it: either close the goal or reason on it");
		int streak = reasoningStreak.getOrDefault(e.goalId, 0);
		if (streak >= ReasoningMode.bound())
			throw new IllegalStateException("you have already taken " + streak + " consecutive steps of reasoning on \"" + e.goalId + "\" without an action, which is as many as a goal accepts: decide, drop the goal, or act. A step of reasoning on this goal is not accepted again until you do");
	}

	/** Counts this cycle's step of reasoning (no action) toward the bound, and says it in the log, where the scorers read it. */
	private void noteReasoningStep(java.util.List<String> actDescriptions) {
		PlanResult.IntentionEntry e = reasoningEntry(currentPlanResult);
		if (e == null) return;                                   // the mode is off: the parser did not let an empty array through
		reasoningStreak.keySet().removeIf(k -> !k.equals(e.goalId));
		int n = reasoningStreak.merge(e.goalId, 1, Integer::sum);
		actDescriptions.add("reasoning on " + e.goalId + " (step " + n + ")");
		System.out.println("[REASONING] cycle " + nextCycleToRun + ": goal " + e.goalId + ", step " + n + " of at most " + ReasoningMode.bound() + " without an action: " + e.reasoning.step);
	}

	// ---- Reflexes

	synchronized ReflexEngine reflexEngine() {
		if (reflexEngine == null) reflexEngine = new ReflexEngine(new ReflexEngine.Invoker() {
			@Override public String reserve(String artifactId, String operationName) { return reserveForReflex(artifactId, operationName); }
			@Override public void start(String correlationId, String artifactId, String operationName, JSONObject args) { startForReflex(correlationId, artifactId, operationName, args); }
		}, this::signalValueNames);
		return reflexEngine;
	}

	/** Called by the Agent for every percept BEFORE it is published, on the artifact's own thread: the actions to run once it has been. */
	java.util.List<Runnable> reflexesFor(Percept p) { return reflexOn ? reflexEngine().beforePublish(p) : java.util.List.of(); }

	/** What the engine does to act, in two steps, as an INVOKE of this agent would (its own correlation id, in the mechanical log, started on the artifact), from the engine's thread. */
	private String reserveForReflex(String artifactId, String operationName) {
		if (workspace.instanceOf(artifactId) == null) throw new IllegalStateException("no such artifact: " + artifactId);
		String correlationId = newCorrelationId();
		mechanicalLog.recordInvocation(correlationId, artifactId, operationName);
		return correlationId;
	}

	private void startForReflex(String correlationId, String artifactId, String operationName, JSONObject args) {
		Artifact target = workspace.instanceOf(artifactId);
		try {
			if (target == null) throw new IllegalStateException("no such artifact: " + artifactId);
			target.invoke(agent, operationName, args, correlationId);
		} catch (RuntimeException e) { mechanicalLog.resolve(correlationId); throw e; }          // never started: it must not stay pending in the log
	}

	private Manual manualOfArtifact(String artifactId) {
		for (var ar : workspace.getIAvailableArtifacts()) if (ar.id().equals(artifactId)) return workspace.manualFor(ar.type());
		return null;
	}

	/** The declared value names of a signal, in order, from its artifact's manual; null if the artifact or the signal is unknown. */
	private java.util.List<String> signalValueNames(String artifactId, String signalName) {
		Manual m = manualOfArtifact(artifactId);
		if (m == null) return null;
		for (Manual.Signal sg : m.signals) if (sg.name.equals(signalName)) { java.util.List<String> names = new java.util.ArrayList<>(); if (sg.values != null) for (Manual.Param pa : sg.values) names.add(pa.name); return names; }
		return null;
	}

	/**
	 * A reflex is validated when it is DECLARED: the signal must be declared by its artifact, the operation must exist on its artifact with exactly the parameters the reflex gives, and every {name} must be a value the signal declares;
	 * otherwise the response is malformed and retried with what exists. So a binding that could never work is refused now, not discovered when the alert is already there. With the mode off nothing is checked.
	 */
	private void validateReflexes(PlanResult plan) {
		if (!reflexOn) return;
		java.util.Set<String> declaredNow = new java.util.HashSet<>(); int declaredReflexes = 0;
		for (PlanResult.IntentionEntry e : plan.getIntentionChanges()) {
			PlanResult.TriggerSpec t = e.trigger; if (t == null || t.reflex == null) continue;
			PlanResult.ReflexSpec rf = t.reflex; String where = "the reflex of goal \"" + e.goalId + "\": "; declaredNow.add(e.goalId); declaredReflexes++;
			if (t.signalArtifactId == null || t.signalName == null) throw new IllegalStateException(where + "a reflex needs a trigger on a signal: give signal_artifact_id and signal_name");
			if (manualOfArtifact(t.signalArtifactId) == null) throw new IllegalStateException(where + "the artifact \"" + t.signalArtifactId + "\" is not in the workspace");
			java.util.List<String> declared = signalValueNames(t.signalArtifactId, t.signalName);
			if (declared == null) { java.util.List<String> sigs = new java.util.ArrayList<>(); for (Manual.Signal sg : manualOfArtifact(t.signalArtifactId).signals) sigs.add(sg.name); throw new IllegalStateException(where + "the artifact \"" + t.signalArtifactId + "\" declares no signal named \"" + t.signalName + "\" (it declares: " + sigs + ")"); }
			Manual om = manualOfArtifact(rf.artifactId);
			if (om == null) throw new IllegalStateException(where + "the artifact \"" + rf.artifactId + "\" is not in the workspace");
			Manual.Operation op = null; java.util.List<String> opNames = new java.util.ArrayList<>();
			for (Manual.Operation o : om.operations) { String nm = (o.signature.contains("(") ? o.signature.substring(0, o.signature.indexOf('(')) : o.signature).trim(); opNames.add(nm); if (nm.equals(rf.operationName)) op = o; }
			if (op == null) throw new IllegalStateException(where + "the artifact \"" + rf.artifactId + "\" has no operation named \"" + rf.operationName + "\" (it has: " + opNames + ")");
			java.util.List<String> takes = new java.util.ArrayList<>();
			if (op.signature.contains("(")) for (String x : op.signature.substring(op.signature.indexOf('(') + 1, op.signature.lastIndexOf(')')).split(",")) if (!x.isBlank()) takes.add(x.trim());
			if (!new java.util.HashSet<>(takes).equals(rf.parameters.keySet())) throw new IllegalStateException(where + "the operation " + rf.operationName + " takes the parameters " + takes + ", and the reflex gives " + new java.util.ArrayList<>(rf.parameters.keySet()));
			for (var pe : rf.parameters.entrySet()) for (String ph : ReflexEngine.placeholdersIn(pe.getValue()))
				if (!declared.contains(ph)) throw new IllegalStateException(where + "{" + ph + "} is not a value of the signal \"" + t.signalName + "\", which carries " + declared + ": use one of those names");
		}
		if (declaredReflexes == 0) return;
		long others = intentionLedger.pendingTriggers().values().stream().filter(x -> x.reflex != null && !declaredNow.contains(x.goalId)).count();
		if (others + declaredReflexes > ReflexMode.maxActive()) throw new IllegalStateException("at most " + ReflexMode.maxActive() + " reflexes can be active at once, and this would make " + (others + declaredReflexes) + ": revoke one first");
	}

	/** After the ledger is updated: the engine gets this cycle's snapshot of the active reflexes (one per goal: a goal has one pending trigger). */
	private void syncReflexRules() {
		if (!reflexOn) return;
		java.util.List<ReflexEngine.RuleDef> defs = new java.util.ArrayList<>();
		for (Intention.PendingTrigger t : intentionLedger.pendingTriggers().values()) if (t.reflex != null) defs.add(new ReflexEngine.RuleDef("reflex:" + t.goalId, t.goalId, t));
		reflexEngine().sync(defs);
	}

	/**
	 * No silent action: what the engine did since the last cycle is told to the mind, in the context, with the reflex that did it and the operation it started (its result arrives as any operation's does); a spent one-shot
	 * leaves no trigger behind, a disabled one is removed. Each firing is also written in the log as a TUPLE with its provenance: the percept (W), the goal (G), the operation (A) and the reason the agent gave when it declared it (J).
	 */
	private void collectReflexNotices() {
		currentReflexBlock = "";
		if (!reflexOn) return;
		java.util.List<ReflexEngine.Report> reports = reflexEngine().drainReports();
		if (reports.isEmpty()) return;
		StringBuilder sb = new StringBuilder("[REFLEXES]\n");
		for (ReflexEngine.Report r : reports) {
			String when = ClockMode.time(java.time.Instant.ofEpochMilli(r.atMillis));
			Intention.PendingTrigger pt = intentionLedger.pendingTriggers().get(r.goalId); String reason = pt != null && pt.reflex != null ? pt.reflex.reason : "";
			if (r.fired) {
				sb.append("- the reflex of goal ").append(r.goalId).append(" fired at ").append(when).append(" on ").append(r.perceptLine).append(": the harness invoked ").append(r.artifactId).append('.').append(r.operation).append(r.params)
				  .append(" as ").append(r.correlationId).append(" for you, as you declared it. Its result arrives as any operation's does. Do not repeat it").append(r.recurring ? "; it stays armed (recurring).\n" : "; it is spent (one-shot).\n");
				intentionLedger.resolveTrigger(r.goalId);
				System.out.println("[REFLEX-TUPLE] W={" + r.perceptLine + "} G=" + r.goalId + " A=INVOKE " + r.artifactId + "." + r.operation + r.params + " J=\"" + reason + "\" provenance=declared by the agent, performed by the harness at " + when);
			} else {
				sb.append("- the reflex of goal ").append(r.goalId).append(" could NOT act at ").append(when).append(" on ").append(r.perceptLine).append(": ").append(r.message).append(". It is disabled and removed: deal with this yourself.\n");
				intentionLedger.dropTrigger(r.goalId);
			}
		}
		currentReflexBlock = sb.toString();
	}

	private String newCorrelationId() {
		return "op_" + correlationCounter.incrementAndGet();
	}


	/** Joins whichever of goal description/plan is present into one string for C1's keyword-overlap check. */
	private static String combineGoalDescriptionAndPlan(String goalDescription, String plan) {
		if (goalDescription == null && plan == null) return null;
		if (goalDescription == null) return plan;
		if (plan == null) return goalDescription;
		return goalDescription + " " + plan;
	}

	/** True if this cycle's <intention_changes> array includes a status change (achieved/dropped) for this goal id. */
	private static boolean resolvedInIntentionChangesThisCycle(String goalId, List<PlanResult.IntentionEntry> intentionChanges) {
		for (PlanResult.IntentionEntry g : intentionChanges) {
			if (goalId.equals(g.goalId) && g.status != null) return true;
		}
		return false;
	}

	/**
	 * Structural matching against the real Percept fields — no text
	 * heuristics at all. Replaces an earlier version that tried to
	 * infer what to check for by parsing the condition sentence itself
	 * (its first word, as a stand-in for the signal name), which broke
	 * twice in real runs: first when two unrelated percepts happened to
	 * share two incidental keywords, then again when a condition's own
	 * first word happened to be an ordinary word ("the") that matches
	 * almost any percept carrying natural-language content at all.
	 * signalValueContains stays as an explicit, scoped, optional text
	 * check — for the genuinely value-conditional cases (e.g. "sender
	 * is Marco specifically") — rather than being derived from the
	 * whole condition sentence the way the retired heuristic was.
	 *
	 * A prerequisite bug found while adding signal_name_alternatives:
	 * operation_started/completed/failed percepts carry neither
	 * artifactId nor signalName/propName at all (confirmed directly
	 * against Percept's own factory methods) — meaning no trigger keyed
	 * to any of the three operation-lifecycle events could ever have
	 * been mechanically matched here, independent of alternatives. Real
	 * scenario logs showed operation-based triggers apparently
	 * "working" only because the model always happened to also cite the
	 * right goal id when addressing them — nothing was ever actually
	 * auditing those specific cases; a warning would never have fired
	 * either, regardless of whether the model got it right or wrong.
	 * effectiveArtifactId/effectiveSignalName resolve what these
	 * percepts implicitly refer to (via MechanicalLog, since
	 * correlationId is all they carry) instead of reading fields that
	 * were never populated for them in the first place.
	 *
	 * A second, related gap found afterward, in a real run: artifactId
	 * and signal_name alone are still not enough to identify which
	 * operation a trigger actually means, once an artifact can have
	 * more than one kind of operation in flight. A trigger registered
	 * for "the book_flight operation resolves" incorrectly fired when
	 * a completely different operation on the same artifact — an
	 * earlier list_available_dates call — happened to resolve first;
	 * both produce an identical operation_completed percept from this
	 * mechanism's point of view, since neither the percept nor the
	 * bare artifactId says which operation it was. operationName
	 * closes this the same way: resolved via the same MechanicalLog
	 * lookup, checked only when the trigger actually specifies one, so
	 * existing triggers with nothing to disambiguate keep working
	 * exactly as before.
	 * Resolving a percept's effective artifact id, signal name, and
	 * operation name (below) still lives here, since that resolution
	 * needs MechanicalLog — something a trigger has no business
	 * depending on. Once those facts are resolved, the actual
	 * structural comparison against the trigger's own fields is the
	 * trigger's own responsibility (Intention.PendingTrigger.matches),
	 * not duplicated here.
	 */
	private boolean conditionSatisfied(Intention.PendingTrigger trigger, List<Percept> percepts) {
		if (trigger.signalArtifactId == null || trigger.signalName == null) {
			return false; // no structural spec given — cannot be mechanically checked; never silently guess
		}
		for (Percept p : percepts) {
			if (trigger.matches(effectiveArtifactId(p), effectiveSignalName(p), effectiveOperationName(p), p.toContextLine())) {
				return true;
			}
		}
		return false;
	}

	/** operation_started/completed/failed carry no artifactId of their own — resolved via correlationId instead. */
	private String effectiveArtifactId(Percept p) {
		switch (p.type) {
			case OPERATION_STARTED: {
				MechanicalLog.PendingOp op = mechanicalLog.peek(p.correlationId);
				return op != null ? op.artifactId : null;
			}
			case OPERATION_COMPLETED:
			case OPERATION_FAILED: {
				MechanicalLog.PendingOp op = thisCycleResolvedOps.get(p.correlationId);
				return op != null ? op.artifactId : null;
			}
			default:
				return p.artifactId;
		}
	}

	/** Only meaningful for operation-lifecycle percepts — which specific operation this correlationId was. */
	private String effectiveOperationName(Percept p) {
		switch (p.type) {
			case OPERATION_STARTED: {
				MechanicalLog.PendingOp op = mechanicalLog.peek(p.correlationId);
				return op != null ? op.operationName : null;
			}
			case OPERATION_COMPLETED:
			case OPERATION_FAILED: {
				MechanicalLog.PendingOp op = thisCycleResolvedOps.get(p.correlationId);
				return op != null ? op.operationName : null;
			}
			default:
				return null;
		}
	}

	/** operation_started/completed/failed carry no signalName/propName — the percept's own type names it instead. */
	private String effectiveSignalName(Percept p) {
		switch (p.type) {
			case OPERATION_STARTED: return "operation_started";
			case OPERATION_COMPLETED: return "operation_completed";
			case OPERATION_FAILED: return "operation_failed";
			case ARTIFACT_SIGNAL: return p.signalName;
			case ARTIFACT_OBS_PROP_UPDATED: return p.propName;
			default: return null;
		}
	}

	/**
	 * Get the context block describing the current state of the workspace,
	 * according to the context schema adopted
	 * 
	 * @return
	 */
	private String getWorkspaceContextBlock() {
		StringBuilder sb = new StringBuilder();
		if (workspace.lifePhase() != null) {
			sb.append("life phase: ").append(workspace.lifePhase().toJsonValue()).append("\n");
		}
		sb.append("available artifacts:\n");
		var availableArtifacts = workspace.getIAvailableArtifacts();

		if (availableArtifacts.isEmpty()) {
			sb.append("  (none)\n");
		} else {
			for (var ar : availableArtifacts) {
				sb.append("  - id: \"").append(ar.id()).append("\", type: \"").append(ar.type()).append("\"");
				// The four standard types' own function is already fully known from the system
				// prompt's own manuals — repeating it here would be noise, not new information.
				if (!STANDARD_TYPES.contains(ar.type())) {
					Manual m = workspace.manualFor(ar.type());
					if (m != null) sb.append(", function: \"").append(m.function).append("\"");
				}
				String purpose = workspace.purposeOf(ar.id());
				if (purpose != null) sb.append(", purpose: \"").append(purpose).append("\"");
				sb.append("\n");
			}
		}
		sb.append("observed artifacts:\n");

		for (var instance : agent.getObservedArtifacts()) {
			Map<String, Object> props = instance == null ? Map.of() : instance.currentObsProperties();
			sb.append("  - id: \"").append(instance.id()).append("\"");
			if (props.isEmpty()) {
				sb.append("\n");
			} else {
				sb.append(", current properties: ").append(props).append("\n");
			}
		}

		// Every creatable type this workspace knows about, whether an instance exists yet or not —
		// this is how an agent discovers "I could make one of these" for a type it has never seen
		// instantiated. The four standard types are never creatable by the agent (registered with a
		// null factory), so isCreatable() alone already excludes them without a separate check.
		sb.append("available types (creatable via workspace-01's create_artifact):\n");
		var creatableTypes = new ArrayList<Manual>();
		for (Manual m : workspace.allManuals()) if (m.isCreatable()) creatableTypes.add(m);
		if (creatableTypes.isEmpty()) {
			sb.append("  (none)\n");
		} else {
			for (Manual m : creatableTypes) {
				sb.append("  - type: \"").append(m.artifactType).append("\", function: \"")
						.append(m.function).append("\"\n");
			}
		}

		// Full manuals for non-standard types are no longer given here automatically — the two
		// listings above (each type's one-line function) are meant to be enough to judge relevance;
		// fetch the rest via workspace-01's get_manual operation only for a type you actually intend
		// to use (see the system prompt's own discussion of this and of notebook-01 as the place to
		// keep what's worth keeping).

		return sb.toString();
	}
	
	public String dumpLightWorkspaceContextBlock() {
		StringBuilder sb = new StringBuilder();
		if (workspace.lifePhase() != null) {
			sb.append("life phase: ").append(workspace.lifePhase().toJsonValue()).append("\n");
		}
		sb.append("available artifacts:\n");
		var availableArtifacts = workspace.getIAvailableArtifacts();

		if (availableArtifacts.isEmpty()) {
			sb.append("  (none)\n");
		} else {
			for (var ar : availableArtifacts) {
				sb.append("  - id: \"").append(ar.id()).append("\", type: \"").append(ar.type()).append("\"");
				String purpose = workspace.purposeOf(ar.id());
				if (purpose != null) sb.append(", purpose: \"").append(purpose).append("\"");
				sb.append("\n");
			}
		}
		sb.append("observed artifacts:\n");

		for (var instance : agent.getObservedArtifacts()) {
			Map<String, Object> props = instance == null ? Map.of() : instance.currentObsProperties();
			sb.append("  - id: \"").append(instance.id()).append("\"");
			if (props.isEmpty()) {
				sb.append("\n");
			} else {
				sb.append(", current properties: ").append(props).append("\n");
			}
		}

		sb.append("manuals: (...) \n");
		return sb.toString();
	}	
}
