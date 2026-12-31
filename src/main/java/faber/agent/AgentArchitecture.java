package faber.agent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONObject;
import faber.agent.LlmClient.LlmCallResult;
import faber.environment.Artifact;
import faber.environment.Workspace;
import faber.environment.WorkspaceArtifact;
import faber.environment.UserConsoleArtifact;
import faber.environment.AlarmArtifact;
import faber.environment.NotebookArtifact;
import faber.environment.Manual;

public class AgentArchitecture {

	final static private long PERCEPT_TIMEOUT = 30_000;

	// which types are the agent's standing equipment (their function is taught by the prompt and not repeated in the context) depends on the prompt: SystemPrompt.STANDARD_TYPES.

	private final SeedGoal seedGoal;

	private Agent agent;

	private EventQueue eventQueue;
	private Workspace workspace;

	private MechanicalLog mechanicalLog;
	private final java.util.Map<String, MechanicalLog.PendingOp> thisCycleResolvedOps = new java.util.HashMap<>();
	/** The events that the agent's filters kept from it since the last context: by artifact, then by kind. */
	private final java.util.Map<String, java.util.Map<String, Integer>> suppressedEvents = new java.util.TreeMap<>();
	private String currentSuppressedBlock = "";
	/** What was kept from the agent (by its filters, or by the defaults), as the lines that the percepts would have been: for the LOG only, never for the model, so that the tools (and the researcher) see what really happened while the agent sees what it chose. */
	private final java.util.List<String> hiddenForLog = new java.util.ArrayList<>();
	private String currentHiddenLog = "";

	/** What the harness KNOWS of where a note comes from: the signals that arrived in the turn in which the agent wrote it (a fact, not an inference of the agent's). Only for the flat notebook's write_note, and only in a COPY of the
	 *  parameters, so that the agent never sees a harness key in its own record. */
	private JSONObject stamped(Artifact target, String operation, JSONObject args) {
		if (!(faber.environment.NotebookArtifact.flat() && target instanceof faber.environment.NotebookArtifact && operation.equals("write_note"))) return args;
		List<String> parts = new java.util.ArrayList<>();
		for (Percept p : currentPercepts) if (p.signalName != null && p.artifactId != null && parts.size() < 2) {
			String ex = p.values == null || p.values.isEmpty() ? "" : String.valueOf(p.values.get(0)).replaceAll("\\s+", " ").trim();
			if (ex.length() > 80) ex = ex.substring(0, 80) + "…";
			parts.add("a " + p.signalName + " signal from " + p.artifactId + " arrived (" + Clock.stamp(p.timestamp) + ")" + (ex.isEmpty() ? "" : ": \"" + ex + "\""));
		}
		if (parts.isEmpty()) return args;
		JSONObject copy = new JSONObject(args.toString()); copy.put("_source", String.join("; ", parts)); return copy;
	}

	/** A held start or completion that a PENDING TRIGGER of the agent is waiting for: the agent has declared its interest in it, so it wakes the agent even inside a batched WAIT ("I will check when it comes" cannot be defeated by the batch).
	 *  The operation is still pending in the mechanical log at this point, which is how the trigger's artifact and operation are resolved. */
	private boolean awaitedByATrigger(Percept p) {
		if (p.correlationId == null) return false;
		MechanicalLog.PendingOp op = mechanicalLog.peek(p.correlationId);
		if (op == null) return false;
		String outcome = p.type == Percept.Type.OPERATION_COMPLETED ? "operation_completed" : p.type == Percept.Type.OPERATION_FAILED ? "operation_failed" : "operation_started";
		for (Intention.PendingTrigger t : List.copyOf(intentionLedger.pendingTriggers()))
			if (t.signalArtifactId != null && t.signalName != null && t.matches(op.artifactId, outcome, op.operationName, p.toContextLine())) return true;
		return false;
	}

	/** The record of the past (-Dfaber.episodes=on), or null: the harness writes to it, the agent only reads. */
	private faber.environment.EpisodesArtifact episodes() { Artifact a = workspace == null ? null : workspace.instanceOf(faber.environment.EpisodesArtifact.ID); return a instanceof faber.environment.EpisodesArtifact e ? e : null; }

	/** What the agent receives is a fact of its past: a message from a person, a signal, how an operation of its own ended. Called where the percepts are rendered into the context. */
	private void recordPerceptInEpisodes(Percept p) {
		faber.environment.EpisodesArtifact ep = episodes(); if (ep == null) return;
		long ms = p.timestamp.toEpochMilli();
		if (p.type == Percept.Type.ARTIFACT_SIGNAL && !faber.environment.EpisodesArtifact.ID.equals(p.artifactId)) {
			if ("message_from_user".equals(p.signalName)) ep.told(ms, p.artifactId, p.values == null || p.values.isEmpty() ? "" : String.valueOf(p.values.get(0)));
			else ep.percept(ms, p.artifactId, p.toContextLine());
		} else if (p.type == Percept.Type.OPERATION_COMPLETED) ep.result(ms, p.correlationId, true, String.valueOf(p.values));
		else if (p.type == Percept.Type.OPERATION_FAILED) ep.result(ms, p.correlationId, false, p.reason);
	}

	/** A percept as the context shows it. A focus says which filter is in force, so that the agent need not repeat its FOCUS to find out. */
	private String perceptLine(Percept p) {
		String s = p.toContextLine();
		if (p.type == Percept.Type.FOCUS_CHANGED && Boolean.TRUE.equals(p.observing) && p.artifactId != null) { EventFilter f = agent.filterOf(p.artifactId); if (f != null) s += " — with your filter " + f; }
		return s;
	}

	void hiddenEvent(Percept p) { synchronized (hiddenForLog) { hiddenForLog.add("- " + p.toContextLine()); } }

	/** The log-only block of the last cycle (empty if nothing was kept from the agent). */
	public String hiddenBlockForLog() { return currentHiddenLog; }

	private String takeHiddenLog() {
		synchronized (hiddenForLog) {
			if (hiddenForLog.isEmpty()) return "";
			String s = String.join("\n", hiddenForLog) + "\n";
			hiddenForLog.clear();
			return s;
		}
	}

	/** An event that a filter did not let through: counted (it appears in the next context as a count), and, if it resolves an operation, the operation is resolved all the same. */
	void suppressed(Percept p) {
		hiddenEvent(p);
		synchronized (suppressedEvents) { suppressedEvents.computeIfAbsent(p.sourceArtifactId, k -> new java.util.TreeMap<>()).merge(p.kind(), 1, Integer::sum); }
	}

	/** Whether the agent observes the artifact (a FOCUS, or an observation the application forced). */
	boolean isObservingArtifact(String artifactId) { return workspace.instanceOf(artifactId) != null && workspace.isObserving(agent, artifactId); }

	/** The block for the next context, and the count starts again. Empty if nothing was suppressed (then the context is what it always was). */
	private String takeSuppressedBlock() {
		synchronized (suppressedEvents) {
			if (suppressedEvents.isEmpty()) return "";
			StringBuilder sb = new StringBuilder("[SUPPRESSED EVENTS]\nYour filters kept these events from reaching you since the last cycle: ");
			boolean first = true;
			for (var a : suppressedEvents.entrySet()) {
				if (!first) sb.append("; "); first = false;
				sb.append(a.getKey()).append(": ");
				boolean f2 = true; for (var k : a.getValue().entrySet()) { if (!f2) sb.append(", "); f2 = false; sb.append(k.getKey()).append(' ').append(k.getValue()); }
			}
			sb.append(". What they announced is not lost: the current state of every artifact you observe is in this context.\n");
			suppressedEvents.clear();
			return sb.toString();
		}
	}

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
	/** The operations of the last act when it ended in a WAIT (a batch of INVOKEs closed by WAIT): their starts and successful completions do not wake the agent; they are delivered with the next event, or at the timeout. A failure wakes it at once. */
	private java.util.Set<String> currentActOps = java.util.Set.of();
	/** the attention rule (0.27.0, default since 0.28.0): the operations and the focus changes of a turn that acted and took no WAIT; the next turn waits for what they bring */
	private java.util.Set<String> turnOps = java.util.Set.of(), turnFocus = java.util.Set.of();
	/** The artifacts that the last act focused or stopped observing, when it ended in a WAIT: the confirmation of the agent's own FOCUS or STOP_OBSERVING (focus_changed, focus_unchanged) is held like the completion of its own operation: delivered with the next event, never waking by itself. */
	private java.util.Set<String> currentActFocus = java.util.Set.of();
	/** With -Dfaber.closereason=on: the reason of each closing, by goal, and what the last turn closed ({goal, status, reason}), shown in ONGOING INTENTIONS in the turn after. */
	private final java.util.Map<String, String> closingReasons = new java.util.HashMap<>();
	private java.util.List<String[]> closedLastTurn = new java.util.ArrayList<>();
	/** What the agent holds true now (the list of beliefs); empty and never shown with -Dfaber.beliefs=off. */
	private final Beliefs beliefs = new Beliefs();
	public java.util.List<Beliefs.Belief> beliefsHeld() { return beliefs.held(); }
	

    
	/* LLM related */
	private String currentContext;

	private java.time.Instant agentStartedAt = null, cycleStartedAt = null, previousCycleStartedAt = null;
	private long previousCallMillis = 0, previousOutputTokens = 0;
	private String currentClockBlock = "";

	private final java.util.Map<String, Integer> reasoningStreak = new java.util.HashMap<>();

	// (the ledgers have one writer, this cycle) and reports every firing here, to be told to the mind in the next context: no silent action.
	// The goals whose reflex fired in the last cycle: the trigger-fidelity check treats their triggers as addressed.
	// are kept so that the trigger-fidelity check at its end knows a reflex acted on them.
	private final java.util.Set<String> firedReflexGoals = new java.util.HashSet<>();
	private ReflexEngine reflexEngine;
	private String currentReflexBlock = "";
	private final java.util.List<String> slipRepairsThisCycle = new java.util.ArrayList<>();
	private final java.util.List<String> pendingNotices = new java.util.ArrayList<>();
	private String currentNoticeBlock = "";
	private java.util.List<String> currentPerceptStamps = java.util.List.of();
	private LlmCallResult currentLLMCallResult;

	private AtomicInteger correlationCounter;

	private long nextCycleToRun;	
	
	private LlmClient llm;
	/** How this agent talks to its model. */
	private final ModelSettings settings;

	public static record ActResult(
			String act,
			boolean committedToWait,
			long waitMillis) {}

	public static record CycleResult(
			long cycleNumber, 
			List<Percept> senseResult,
			PlanResult planResult, 
			ActResult actResult,
			LlmCallResult llmCallResult) {
	}

	
	/** An architecture with a model client (a scripted one in tests) and the settings of its calls. */
	public AgentArchitecture(Agent agent, EventQueue eventQueue, LlmClient llmClient, ModelSettings settings, SeedGoal seedGoal) {
		this.eventQueue = eventQueue;
		this.agent = agent;
		this.llm = llmClient;
		this.settings = settings;
		this.seedGoal = seedGoal;
	}

	public ModelSettings settings() { return settings; }

	/** The client in use: what a run asks for the model's id. */
	public LlmClient llmClient() { return llm; }

	/** The bound of consecutive cycles without an action (steps of reasoning) that a goal accepts. */
	private static final int MAX_REASONING_STEPS = 8;
	/** How long the harness waits for the rest of the burst that a percept began (a property update, then a signal), so that a reflex and its notice arrive in one context. */
	private static final long REFLEX_SETTLE_MS = 50;

	void init(Workspace workspace) {
		this.workspace = workspace;
		mechanicalLog = new MechanicalLog();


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

		correlationCounter = new AtomicInteger(0);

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
		working = true;          // 0.37.2: from here the agent thinks and acts (read-only, for a scenario driver); waiting for a percept is not working
		try { plan(); act(); settle(); }
		finally { working = false; cyclesCompleted++; }
		nextCycleToRun++;
	}
	private volatile boolean working; private volatile long cyclesCompleted;
	/** True while the agent plans, acts and settles a cycle (not while it waits for a percept). Read-only; for a scenario driver. */
	public boolean isWorking() { return working; }
	/** Cycles completed (sense, plan, act, settle). Read-only; for a scenario driver. */
	public long cyclesCompleted() { return cyclesCompleted; }

	private void sense() throws InterruptedException {		
		if (currentActResult != null && currentActResult.committedToWait()) {
			currentPercepts = eventQueue.awaitWake(currentActResult.waitMillis() > 0 ? currentActResult.waitMillis() : PERCEPT_TIMEOUT, p -> (p.correlationId != null && currentActOps.contains(p.correlationId) && (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_STARTED) && !awaitedByATrigger(p)) || (p.type == Percept.Type.FOCUS_CHANGED && p.artifactId != null && currentActFocus.contains(p.artifactId)));
		} else if (Attention.on() && !turnOps.isEmpty()) {          // 0.27.0: the agent that acted waits for what it did: its own completion or failure wakes it, as does anything else new (what is queued already counts); the start of its own operation and the confirmation of its own FOCUS do not, and the safety timeout stays
			currentPercepts = Attention.await(eventQueue, PERCEPT_TIMEOUT, turnOps, turnFocus, this::awaitedByATrigger);
		} else {
			currentPercepts = eventQueue.drainAll();
		}
		if (!currentPercepts.isEmpty()) {          // the rest of the burst this percept began (a property update, then a signal), and the notice of the reflex that dealt with it
			Thread.sleep(REFLEX_SETTLE_MS);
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
		final int maxAttempts = settings.formatAttempts;
		String attemptContext = currentContext;
		LlmClient.LlmCallResult lastCallResult = null;
		currentPlanResult = null;
		long sumInputNonCached = 0, sumCacheCreation = 0, sumCacheRead = 0, sumOutput = 0;
		final long planStartedNanos = System.nanoTime();

		try {
			for (int attempt = 1; attempt <= maxAttempts; attempt++) {
				
				lastCallResult = llm.plan(SystemPrompt.TEXT, attemptContext);
				
				sumInputNonCached += lastCallResult.numInputTokens();
				sumCacheCreation += lastCallResult.cacheCreationInputTokens();
				sumCacheRead += lastCallResult.cacheReadInputTokens();
				sumOutput += lastCallResult.numOutputTokens();
	
				try {
					currentPlanResult = PlanResult.parse(lastCallResult.output());
					slipRepairsThisCycle.clear();
					java.util.Set<String> introduced = new java.util.HashSet<>(); for (PlanResult.IntentionEntry e : currentPlanResult.getIntentionChanges()) introduced.add(e.goalId);
					currentPlanResult = currentPlanResult.withSlipsRepaired(id -> intentionLedger.isActiveSafe(id) || introduced.contains(id), slipRepairsThisCycle);
					validateReasoning(currentPlanResult);
					validateReflexes(currentPlanResult);              // a reflex is checked when it is DECLARED, not when it fires: the operation, the parameters and the {names} it binds must exist, or the response is malformed, with what exists          // a cycle with no action: on an open goal, and within the bound; otherwise it is malformed, with the reason, like any other
					validateTriggerList(currentPlanResult);          // with the list of triggers: at most Triggers.MAX_PER_GOAL a goal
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
									+ "a shorter " + MentalFlowTerms.phrase() + ", and shorter plan texts. Do not enumerate every item; say only what changed or newly matters."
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

		for (String r : slipRepairsThisCycle) {          // the repairs of the output that was accepted: disclosed in the log, and to the agent once, in its next context
			String[] x = r.split("\\|", 2); String ao = x[0]; int dot = ao.lastIndexOf('.');
			String text = Notices.slipRepair(ao.substring(0, dot), ao.substring(dot + 1), x[1]); System.out.println("[REPAIR] " + text);
			pendingNotices.add(text);
		}
		slipRepairsThisCycle.clear();
		currentLLMCallResult = new LlmClient.LlmCallResult(
				lastCallResult.output(), sumInputNonCached, sumOutput, sumCacheCreation, sumCacheRead);
		previousCycleStartedAt = cycleStartedAt; previousCallMillis = (System.nanoTime() - planStartedNanos) / 1_000_000; previousOutputTokens = sumOutput;     // for the next cycle's [CLOCK] block
		stateOfMind.update(currentPlanResult.getStateOfMind());
		String wroteTag = currentPlanResult.getNarrationTag();       // the parser reads both names; this says when the model used the one the prompt in force does not ask for
		if (wroteTag != null && !wroteTag.equals(MentalFlowTerms.tag())) System.out.println("[TERMS] the model wrote <" + wroteTag + "> where the prompt in force asks for <" + MentalFlowTerms.tag() + ">");
		
	}
		
	private void act() {
		boolean committedToWait = false;
		long waitMillis = 0;          // a timed WAIT (0.25.0, opt-in): the seconds it asks, otherwise the safety timeout
		java.util.Set<String> actOps = new java.util.HashSet<>(), actFocus = new java.util.HashSet<>();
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
				boolean impliedIdle = content.optBoolean("idle", false);          // the turn with no action (0.24.0, opt-in), written as an empty array: not a WAIT of the model's
				int waitSeconds = TimedWait.on() && !impliedIdle ? TimedWait.seconds(content) : -1;
				if (waitSeconds > 0) waitMillis = waitSeconds * 1000L;
				else if (TimedWait.on() && !impliedIdle && currentPlanResult.getActions().size() > 1) System.out.println("[WAIT] the model closed a batch with a WAIT that has no seconds where the prompt in force asks for them (accepted: the safety timeout of 30 s applies)");
				if (IdleTurn.on() && !impliedIdle && waitSeconds < 0 && currentPlanResult.getActions().size() == 1) System.out.println("[IDLE] the model wrote a lone WAIT where the prompt in force asks for an empty actions array (accepted as the same)");
				actDescriptions.add(impliedIdle ? IdleTurn.LOG_IDLE : waitSeconds > 0 ? "wait " + waitSeconds + "s" : "wait");
				break;

			case INVOKE: {
				String artifactId = content.getString("artifact_id");
				String operation = content.getString("operation_name");
				// an INVOKE without "parameters" is an operation without parameters (the model may leave out an empty object: it did, once in 60 sessions, and the strict read killed the session's main thread)
				JSONObject args = content.optJSONObject("parameters"); if (args == null) args = new JSONObject();
				if ((actTodo.goalId() == null || actTodo.goalId().isBlank()) && args.has("goal_id")) {       // executed as written; the agent is told in its next context
					String slip = Notices.slipNotice(artifactId, operation); pendingNotices.add(slip); System.out.println("[NOTICE] " + slip);
				}
				Artifact target = workspace.instanceOf(artifactId);
				if (target == null) {
					// Refused outright — no operation_started, per the system prompt's rule that a
					// request refused before ever starting fails without one.
					eventQueue.publish(Percept.operationFailed(newCorrelationId(), "no such artifact: " + artifactId));
					break;
				}
				String correlationId = newCorrelationId();
				mechanicalLog.recordInvocation(correlationId, artifactId, operation);
				{ var ep = episodes(); if (ep != null) ep.invoked(System.currentTimeMillis(), correlationId, artifactId, operation, args, actTodo.goalId()); }
				target.invoke(agent, operation, stamped(target, operation, args), correlationId); // publishes operation_started itself, synchronously
				actOps.add(correlationId);
				actDescriptions.add("invoke " + artifactId + "." + operation + "(" + args + ")");
				break;
			}

			case FOCUS: {
				String artifactId = content.getString("artifact_id"); actFocus.add(artifactId);
				EventFilter focusFilter = content.has("filter") && !content.isNull("filter") ? EventFilter.parse(String.valueOf(content.get("filter"))) : null;
				if (workspace.instanceOf(artifactId) != null && workspace.isObserving(agent, artifactId)) {      // Focus once: nothing is registered a second time, and the agent is told
					if (focusFilter != null) {          // a filter on an artifact already observed replaces its filter
						agent.setFilter(artifactId, focusFilter);
						eventQueue.publish(Percept.focusFilterReplaced(artifactId));
						actDescriptions.add("focus " + artifactId + " (already observing: the filter was replaced) " + focusFilter);
					} else {
						eventQueue.publish(Percept.focusAlready(artifactId));
						actDescriptions.add("focus " + artifactId + " (already observing: nothing changed)");
					}
					break;
				}
				try {
					if (focusFilter != null) agent.setFilter(artifactId, focusFilter);          // set BEFORE observing starts, so that the first events already pass through it
					workspace.startObserving(agent, artifactId);
					actDescriptions.add("focus " + artifactId + (focusFilter != null ? " (with a filter) " + focusFilter : ""));
				} catch (IllegalArgumentException e) {
					if (focusFilter != null) agent.setFilter(artifactId, null);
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
				String artifactId = content.getString("artifact_id"); actFocus.add(artifactId);
				if (faber.environment.NotebookArtifact.flat() && "notebook-01".equals(artifactId)) { actDescriptions.add("stop_observing notebook-01 refused - reason: your notebook is part of your mind: it is always in view"); break; }
				try {
					workspace.stopObserving(agent, artifactId);
					agent.setFilter(artifactId, null);          // stopping removes the filter
					actDescriptions.add("stop_observing " + artifactId);
				} catch (IllegalArgumentException e) {
					actDescriptions.add("stop_observing" + artifactId + " refused");
				}
				break;
			}
			}
		}
		boolean reasoningStep = currentPlanResult.getActions().isEmpty();
		turnOps = Attention.on() && !committedToWait && !reasoningStep ? actOps : java.util.Set.of();
		turnFocus = Attention.on() && !committedToWait && !reasoningStep ? actFocus : java.util.Set.of();
		currentActOps = committedToWait ? actOps : java.util.Set.of();
		currentActFocus = committedToWait ? actFocus : java.util.Set.of();
		currentActResult = new ActResult(String.join("\n", actDescriptions), committedToWait, waitMillis);	
	}
	
	
	/**
	 * After the actions: the pending triggers that this cycle's percepts satisfied are resolved, the model's intention changes are applied to the ledgers, and the reflexes are synchronised.
	 * The triggers are checked BEFORE the changes are applied: a trigger must be seen as it stood before this cycle's own update, which usually replaces or closes it.
	 */
	private void settle() {
		checkTriggerFidelity();
		applyIntentionChanges();
		for (PlanResult.IntentionEntry e : currentPlanResult.getIntentionChanges())
			if (e.reasoning != null) intentionLedger.recordReasoning(e.goalId, e.reasoning, reasoningStreak.getOrDefault(e.goalId, 0));
		syncReflexRules();
	}

	/** Every entry of the model's <intention_changes> is adopted or revised in both ledgers, once per cycle, whether or not an action of this cycle cites it. */
	private void applyIntentionChanges() {
		if (ClosingReason.on()) closedLastTurn = new java.util.ArrayList<>();
		for (PlanResult.IntentionEntry g : currentPlanResult.getIntentionChanges()) {
			if (g.goalId == null) continue;
			var epi = episodes(); boolean newGoal = epi != null && !goalLedger.isRegistered(g.goalId);
			goalLedger.registerOrUpdate(g.goalId, g.goalDescription, g.parentGoalId, g.goalKind);
			intentionLedger.registerOrUpdate(g.goalId, g.plan);
			if (newGoal) epi.goalOpened(System.currentTimeMillis(), g.goalId, goalLedger.descriptionOf(g.goalId));
			for (PlanResult.TriggerSpec ts : g.allTriggers()) { intentionLedger.registerTrigger(g.goalId, ts); if (epi != null && !ts.withdraw) epi.trigger(System.currentTimeMillis(), g.goalId, ts.id == null ? "main" : ts.id, "registered", ts.condition); }
			if (epi != null && g.status != null && g.status != GoalStatus.ONGOING && intentionLedger.isActive(g.goalId)) epi.goalClosed(System.currentTimeMillis(), g.goalId, g.status.toJsonValue(), g.reason);          // the plain pending_trigger is the id "main"; with the list, each entry by its id
			if (ClosingReason.on() && g.status != null && intentionLedger.isActive(g.goalId)) {          // a closing: recorded with its reason, once
				closedLastTurn.add(new String[]{g.goalId, g.status.toJsonValue(), g.reason, null});
				if (g.reason != null) closingReasons.put(g.goalId, g.reason);
			}
			intentionLedger.resolveGoal(g.goalId, g.status);
			intentionLedger.setReactivity(g.goalId, g.reactivity);
		}
		beliefs.apply(currentPlanResult.getBeliefChanges());
		if (Closing.above()) for (String[] c : closedLastTurn) {          // 0.44.0: a fact, not a judgement: the goal above is still active and its plan was not touched in the turn of the closing
			String up = goalLedger.parentOf(c[0]);
			if (up != null && intentionLedger.isActive(up) && currentPlanResult.getIntentionChanges().stream().noneMatch(e -> up.equals(e.goalId) && e.plan != null)) c[3] = up;
		}
	}

	/**
	 * Audit-only, not a hard gate. For each pending trigger,
	 * checks whether this cycle's percepts satisfy its condition (crude keyword
	 * overlap) and, if so,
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
		for (Intention.PendingTrigger trigger : List.copyOf(intentionLedger.pendingTriggers())) {
			boolean satisfied = conditionSatisfied(trigger, currentPercepts);
			if (!satisfied)
				continue;
			if (firedReflexGoals.contains(trigger.goalId + "/" + trigger.id)) {      // a reflex acted on it: the trigger is addressed, though not by the mind
				System.out.println("[TriggerFidelity] resolved: " + trigger.goalId + triggerTag(trigger) + " (via: a reflex acted on it)" + (trigger.recurring ? " (recurring — stays active)" : ""));
				continue;
			}

			boolean addressedByAction = currentPlanResult.getActions().stream()
					.anyMatch(a -> trigger.goalId.equals(a.goalId()));
			boolean addressedByResolution = resolvedInIntentionChangesThisCycle(trigger.goalId, currentPlanResult.getIntentionChanges());
			boolean addressedByRouting = !addressedByAction && !addressedByResolution && trigger.recurring && Triggers.on()
					&& routedToAnotherGoal(trigger.goalId, currentPlanResult);
			boolean addressedByRevision = !addressedByAction && !addressedByResolution && !addressedByRouting && Triggers.on()
					&& handledByPlanRevision(trigger.goalId, trigger.recurring, currentPlanResult);
			boolean addressed = addressedByAction || addressedByResolution || addressedByRouting || addressedByRevision;
			if (addressed) {
				{ var ep = episodes(); if (ep != null) ep.trigger(System.currentTimeMillis(), trigger.goalId, trigger.id, "satisfied", trigger.condition); }
				intentionLedger.resolveTrigger(trigger.goalId, trigger.id);
				String via = addressedByAction ? "action cited it directly"
						: addressedByResolution ? "goal marked achieved/dropped this cycle, action did not cite it"
						: addressedByRouting ? "routed: an action cited another goal whose plan was revised this cycle"
						: "handled by revising the plan, no action needed";
				System.out.println("[TriggerFidelity] resolved: " + trigger.goalId + triggerTag(trigger) + " (via: " + via + ")"
						+ (trigger.recurring ? " (recurring — stays active)" : ""));
				if (addressedByRevision && !trigger.recurring)          // advisory, like the audit itself: a satisfied one-shot trigger was settled by a plan revision alone; say what it had planned, so that a reader of the log can see what was not done (SCW 0.30.4 r8)
					System.out.println("[TriggerFidelity][NOTE] one-shot trigger" + triggerTag(trigger) + " of '" + trigger.goalId + "' was satisfied and settled by a plan revision, no action; its planned action was: " + trigger.plannedAction);
			} else if (!trigger.recurring && Triggers.on() && "message_from_user".equals(trigger.signalName) && actedForAnotherGoal(trigger.goalId, currentPlanResult)) {
				// advisory: the goal waits for a message from the user; a message arrived, and the cycle's action served ANOTHER goal (the user spoke about something else). The trigger stays registered: the goal still waits.
				System.out.println("[TriggerFidelity][NOTE] a message from the user arrived while goal '" + trigger.goalId + "'" + triggerTag(trigger) + " waits; the cycle acted for another goal (" + goalsActedFor(trigger.goalId, currentPlanResult) + "); the trigger stays registered (planned: " + trigger.plannedAction + ")");
			} else {
				System.out.println("[TriggerFidelity][WARNING] condition satisfied for goal '" + trigger.goalId + "'" + triggerTag(trigger)
						+ " this cycle, but action does not address it (planned: " + trigger.plannedAction + ")");
			}
		}
	}
	
	
	/** " [id]" in the log when the list of triggers is in use (the plain trigger of the single slot has no tag, as before). */
	private static String triggerTag(Intention.PendingTrigger t) { return Triggers.on() ? " [" + t.id + (t.group != null ? ", group " + t.group : "") + "]" : ""; }

	/** Pending operations (read-only; for a scenario driver). */
	public int pendingOperationCount() { return mechanicalLog == null ? 0 : mechanicalLog.pendingCount(); }

	public CycleResult getLastCycleResult() {
		return new CycleResult(nextCycleToRun, currentPercepts, currentPlanResult, currentActResult, currentLLMCallResult);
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
			for (Intention.PendingTrigger tr : i.triggers) if (tr.reflex != null) {
				var rf = tr.reflex;
				sb.append("\n - reflex").append(Triggers.on() ? " [" + tr.id + "]" : "").append(" (the harness does it when the signal arrives, and you are told): when ").append(tr.signalName).append(" arrives from ").append(tr.signalArtifactId).append(", invoke ")
				  .append(rf.artifactId).append('.').append(rf.operationName).append(rf.parameters).append(tr.recurring ? " (recurring)" : " (one-shot)").append("; reason: ").append(rf.reason).append("; fired ").append(reflexEngine().firesOf(i.goalId, tr.id)).append(" times");
			}
			if (i.reactivity != Reactivity.NORMAL) sb.append("\n - reactivity: ").append(i.reactivity.toJsonValue()).append(i.reactivityTo != null ? " (to: " + i.reactivityTo + ")" : "");
			if (i.reasoningSteps > 0) {
				sb.append("\n - reasoning: step ").append(i.reasoningSteps).append(" of at most ").append(MAX_REASONING_STEPS).append(" without an action — ").append(i.lastReasoningStep);
				if (i.decideBy != null) sb.append("; decide by: ").append(i.decideBy);
				if (i.stepsPlanned != null) sb.append("; about ").append(i.stepsPlanned).append(" steps planned");
				if (i.reasoningSteps >= MAX_REASONING_STEPS) sb.append("\n - NOTICE: this is the last step of reasoning without an action that this goal accepts: decide, drop the goal, or act");
			}

			for (Intention.PendingTrigger tr : i.triggers) {
				if (Triggers.on()) {          // the list: each trigger is one line of the plan's conditional steps, with its id and its group
					sb.append("\n - waiting for [").append(tr.id).append(tr.group != null ? ", group " + tr.group + ": the others of the group retire when one is addressed" : "").append("]: ").append(tr.condition)
					  .append("; then: ").append(tr.plannedAction).append(tr.recurring ? " (recurring — stays active after firing)" : "");
					continue;
				}
				sb.append("\n - condition: ").append(tr.condition)
				  .append("\n - planned_action: ").append(tr.plannedAction);
				if (tr.recurring) {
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
		java.util.List<String[]> resolvedEntries = new java.util.ArrayList<>();
		for (Intention i : intentionLedger.resolvedIntentions()) resolvedEntries.add(new String[]{i.goalId, i.status.toJsonValue(), goalLedger.descriptionOf(i.goalId), ClosingReason.on() ? closingReasons.get(i.goalId) : null});
		String resolved = ResolvedLine.render(resolvedEntries, ResolvedLine.gistOn(), ResolvedLine.perGoal(), ResolvedLine.budget());
		if (ClosingReason.on() && !closedLastTurn.isEmpty()) {          // the closing as a fact of the mind, in the turn after it happens
			StringBuilder cl = new StringBuilder();
			for (String[] c : closedLastTurn) { if (cl.length() > 0) cl.append("; "); cl.append(c[0]).append(" (").append(c[1]).append(c[2] != null ? ": " + (Closing.outcome() ? Closing.shown(c[2]) : c[2]) : "").append(")"); if (c[3] != null) cl.append(", in service of ").append(c[3]).append(", whose plan was not revised in that turn"); }
			active += "\n\nClosed in your last turn: " + cl;
		}
		if (!resolved.isEmpty()) {
			active += "\n\nAlready resolved this session (not active, never re-register these): " + resolved;
		}
		return active;
	}

	/** The goals, the beliefs and the mental flow state, for the log. Only the thread of the agent calls it, at the end of a cycle: until 0.52.0 it was part of the last cycle's result, which a scenario reads from its own thread, and a change of the list in that moment could end the scenario. */
	String mindForLog() {
		StringBuffer sb = new StringBuffer("");
		sb.append("[ONGOING INTENTIONS]\n").append(ongoingIntentionsBlock()).append("\n").append(beliefs.block());
		sb.append("[" + MentalFlowTerms.label() + "]\n").append(stateOfMind.current()).append("\n");
		return sb.toString();
	}

	public long getNextCycleToRun() {
		return nextCycleToRun;
	}

	private String assembleContext(List<Percept> percepts) {
		thisCycleResolvedOps.clear();
		currentSuppressedBlock = takeSuppressedBlock();
		currentHiddenLog = takeHiddenLog();
		java.time.Instant now = java.time.Instant.now(); java.util.List<String> stamps = new java.util.ArrayList<>();
		if (agentStartedAt == null) agentStartedAt = now;
		cycleStartedAt = now;
		currentClockBlock = Clock.block(now, agentStartedAt, previousCycleStartedAt, previousCallMillis, previousOutputTokens);
		for (Percept p : percepts) stamps.add(Clock.stamp(p.timestamp, now));
		currentPerceptStamps = stamps;
		collectReflexNotices();
		collectNotices();
		StringBuilder sb = new StringBuilder();
		sb.append("[MECHANICAL LOG]\n").append(mechanicalLog.toContextBlock()).append("\n\n");
		sb.append("[WORKSPACE]\n").append(this.getWorkspaceContextBlock()).append("\n");
		sb.append("[ONGOING INTENTIONS]\n").append(ongoingIntentionsBlock()).append("\n\n").append(Beliefs.on() ? beliefs.block() + "\n" : "");
		sb.append("[" + MentalFlowTerms.label() + "]\n").append(stateOfMind.current()).append("\n\n");
		sb.append(currentClockBlock).append('\n');
		if (!currentReflexBlock.isEmpty()) sb.append(currentReflexBlock).append('\n');
		if (!currentNoticeBlock.isEmpty()) sb.append(currentNoticeBlock).append('\n');
		{ var ep = episodes(); if (ep != null) ep.turnBegins(); }
		sb.append("[NEW PERCEPTS]\n");
		if (percepts.isEmpty()) {
			sb.append("(none)\n");
		} else {
			int pi = 0;
			for (Percept p : percepts) {
				sb.append("- ").append(perceptLine(p)).append(stamps.get(pi)).append('\n'); pi++;
				recordPerceptInEpisodes(p);
				if (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED) {
					MechanicalLog.PendingOp resolved = mechanicalLog.resolve(p.correlationId);
					if (resolved != null) {
						thisCycleResolvedOps.put(p.correlationId, resolved);
					}
				}
			}
		}
		if (!currentSuppressedBlock.isEmpty()) sb.append(currentSuppressedBlock);
		return sb.toString();
	}

	public String dumpLightContext() {
		StringBuilder sb = new StringBuilder();
		sb.append("[MECHANICAL LOG]\n").append(mechanicalLog.toContextBlock()).append("\n");
		sb.append("[WORKSPACE]\n").append(this.dumpLightWorkspaceContextBlock());
		sb.append(currentClockBlock);
		if (!currentReflexBlock.isEmpty()) sb.append(currentReflexBlock);
		if (!currentNoticeBlock.isEmpty()) sb.append(currentNoticeBlock);
		sb.append("[NEW PERCEPTS]\n");
		if (currentPercepts.isEmpty()) {
			sb.append("(none)\n");
		} else {
			int pi = 0;
			for (Percept p : currentPercepts) {
				sb.append("- ").append(perceptLine(p)).append(pi < currentPerceptStamps.size() ? currentPerceptStamps.get(pi) : "").append('\n'); pi++;
				recordPerceptInEpisodes(p);
				if (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED) {
					mechanicalLog.resolve(p.correlationId);
				}
			}
		}
		if (!currentSuppressedBlock.isEmpty()) sb.append(currentSuppressedBlock);
		return sb.toString();
	}
	
	/** The changes of the list of beliefs in the last cycle, as a section of the log; nothing when there are none. */
	public String dumpLastCycleBeliefChanges() { return currentPlanResult == null ? "" : Beliefs.logged(currentPlanResult.getBeliefChanges()); }

	public String dumpLastCycleIntentionChanges() {
		StringBuilder sb = new StringBuilder();
		if (currentPlanResult.getIntentionChanges().size() > 0) {
			for (var g: currentPlanResult.getIntentionChanges()) {
				sb.append("- goal id: " + g.goalId);
				if (g.status != null) {
					sb.append("\n - status: " + g.status.toJsonValue());
					if (Closing.outcome() && g.reason != null) sb.append("\n - " + (g.status == GoalStatus.ACHIEVED ? "outcome" : "reason") + ": " + g.reason);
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
				for (PlanResult.TriggerSpec gt : g.allTriggers()) if (!gt.withdraw && gt.reflex != null) {
					var rf = gt.reflex;
					sb.append("\n - reflex" + (Triggers.on() ? " [" + gt.id + "]" : "") + ": invoke " + rf.artifactId + "." + rf.operationName + rf.parameters + " when " + gt.signalName + " arrives from " + gt.signalArtifactId + (gt.recurring ? " (recurring)" : " (one-shot)") + "; reason: " + rf.reason);
				}
				if (g.reactivity != null) {
					sb.append("\n - reactivity: " + g.reactivity.level.toJsonValue() + (g.reactivity.to != null ? " (to: " + g.reactivity.to + ")" : ""));
				}
				if (g.reasoning != null) {
					sb.append("\n - reasoning: " + g.reasoning.step + (g.reasoning.decideBy != null ? " | decide_by: " + g.reasoning.decideBy : "") + (g.reasoning.stepsPlanned != null ? " | steps_planned: " + g.reasoning.stepsPlanned : ""));
				}
				for (PlanResult.TriggerSpec gt : g.allTriggers()) {
					if (gt.withdraw) { sb.append("\n - trigger [" + gt.id + "]: withdrawn"); continue; }
					sb.append("\n - trigger" + (Triggers.on() ? " [" + gt.id + "]" : "") + ": condition=" + gt.condition
							+ ", signal=" + gt.signalArtifactId + "/" + gt.signalName
							+ ", signal_name_alternatives=" + gt.signalNameAlternatives
							+ ", operation_name=" + gt.operationName
							+ ", value_contains=" + gt.signalValueContains
							+ ", recurring=" + gt.recurring + (Triggers.on() && gt.group != null ? ", group=" + gt.group : ""));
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
		if (!plan.getActions().isEmpty()) return;
		PlanResult.IntentionEntry e = reasoningEntry(plan);
		if (e == null) throw new IllegalStateException("a cycle with no action must advance a reasoning");
		boolean introducedNow = !intentionLedger.isRegistered(e.goalId)       // introduced by this cycle: ANY entry of it for this goal carries the description (the introduction and the step may be one entry or two)
				&& plan.getIntentionChanges().stream().anyMatch(x -> e.goalId.equals(x.goalId) && x.goalDescription != null);
		if (!intentionLedger.isActive(e.goalId) && !introducedNow)
			throw new IllegalStateException("a step of reasoning is a step on an open goal, and \"" + e.goalId + "\" is not one (it is not registered, or it is already closed): reason on a goal you have adopted, or act");
		if (e.status == GoalStatus.ACHIEVED || e.status == GoalStatus.DROPPED)
			throw new IllegalStateException("an entry that closes a goal cannot also be a step of reasoning on it: either close the goal or reason on it");
		int streak = reasoningStreak.getOrDefault(e.goalId, 0);
		if (streak >= MAX_REASONING_STEPS)
			throw new IllegalStateException("you have already taken " + streak + " consecutive steps of reasoning on \"" + e.goalId + "\" without an action, which is as many as a goal accepts: decide, drop the goal, or act. A step of reasoning on this goal is not accepted again until you do");
	}

	/** Counts this cycle's step of reasoning (no action) toward the bound, and says it in the log, where the scorers read it. */
	private void noteReasoningStep(java.util.List<String> actDescriptions) {
		PlanResult.IntentionEntry e = reasoningEntry(currentPlanResult);
		if (e == null) return;                                   // the mode is off: the parser did not let an empty array through
		reasoningStreak.keySet().removeIf(k -> !k.equals(e.goalId));
		int n = reasoningStreak.merge(e.goalId, 1, Integer::sum);
		actDescriptions.add("reasoning on " + e.goalId + " (step " + n + ")");
		System.out.println("[REASONING] cycle " + nextCycleToRun + ": goal " + e.goalId + ", step " + n + " of at most " + MAX_REASONING_STEPS + " without an action: " + e.reasoning.step);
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
	java.util.List<Runnable> reflexesFor(Percept p) { return reflexEngine().beforePublish(p); }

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
			{ var ep = episodes(); if (ep != null) ep.invoked(System.currentTimeMillis(), correlationId, artifactId, operationName, args, null); }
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
	/** With the list of triggers (-Dfaber.triggers=list): a goal carries at most Triggers.MAX_PER_GOAL triggers; more is refused, as malformed, with the ids it already has. Off: nothing is checked. */
	private void validateTriggerList(PlanResult plan) {
		if (!Triggers.on()) return;
		for (PlanResult.IntentionEntry e : plan.getIntentionChanges()) {
			if (e.goalId == null || e.status != null) continue;
			java.util.Set<String> ids = new java.util.LinkedHashSet<>();
			for (Intention.PendingTrigger t : intentionLedger.pendingTriggers()) if (t.goalId.equals(e.goalId)) ids.add(t.id);
			for (PlanResult.TriggerSpec t : e.allTriggers()) { if (t.withdraw) ids.remove(t.id); else ids.add(t.id); }
			if (ids.size() > Triggers.MAX_PER_GOAL) throw new IllegalStateException("goal \"" + e.goalId + "\" would carry " + ids.size() + " triggers " + ids + ", and a goal carries at most " + Triggers.MAX_PER_GOAL + ": withdraw one with {\"trigger_id\": \"<id>\", \"withdraw\": true}");
		}
	}

	private void validateReflexes(PlanResult plan) {
		java.util.Set<String> declaredNow = new java.util.HashSet<>(); int declaredReflexes = 0;
		for (PlanResult.IntentionEntry e : plan.getIntentionChanges()) {
			for (PlanResult.TriggerSpec t : e.allTriggers()) {
			if (t.withdraw || t.reflex == null) continue;
			PlanResult.ReflexSpec rf = t.reflex; String where = "the reflex of goal \"" + e.goalId + "\"" + (Triggers.on() ? " (trigger \"" + t.id + "\")" : "") + ": "; declaredNow.add(e.goalId + "/" + t.id); declaredReflexes++;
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
		}
		if (declaredReflexes == 0) return;
		long others = intentionLedger.pendingTriggers().stream().filter(x -> x.reflex != null && !declaredNow.contains(x.goalId + "/" + x.id)).count();
		if (others + declaredReflexes > ReflexEngine.MAX_ACTIVE) throw new IllegalStateException("at most " + ReflexEngine.MAX_ACTIVE + " reflexes can be active at once, and this would make " + (others + declaredReflexes) + ": revoke one first");
	}

	/** After the ledger is updated: the engine gets this cycle's snapshot of the active reflexes (one per goal: a goal has one pending trigger). */
	private void syncReflexRules() {
		java.util.List<ReflexEngine.RuleDef> defs = new java.util.ArrayList<>();
		for (Intention.PendingTrigger t : intentionLedger.pendingTriggers()) if (t.reflex != null) defs.add(new ReflexEngine.RuleDef("reflex:" + t.goalId + (Triggers.MAIN.equals(t.id) ? "" : ":" + t.id), t.goalId, t));
		reflexEngine().sync(defs);
	}

	/**
	 * No silent action: what the engine did since the last cycle is told to the mind, in the context, with the reflex that did it and the operation it started (its result arrives as any operation's does); a spent one-shot
	 * leaves no trigger behind, a disabled one is removed. Each firing is also written in the log as a TUPLE with its provenance: the percept (W), the goal (G), the operation (A) and the reason the agent gave when it declared it (J).
	 */
	/** The notices of the last cycle, once: a [NOTICES] block in this context, then gone. */
	private void collectNotices() {
		currentNoticeBlock = "";
		if (pendingNotices.isEmpty()) return;
		StringBuilder sb = new StringBuilder("[NOTICES]\n");
		for (String n : pendingNotices) sb.append("- ").append(n).append('\n');
		pendingNotices.clear();
		currentNoticeBlock = sb.toString();
	}

	private void collectReflexNotices() {
		currentReflexBlock = "";
		firedReflexGoals.clear();
		java.util.List<ReflexEngine.Report> reports = reflexEngine().drainReports();
		java.util.List<String> replaced = intentionLedger.consumeReplacedReflexes();
		if (reports.isEmpty() && replaced.isEmpty()) return;
		StringBuilder sb = new StringBuilder("[REFLEXES]\n");
		for (ReflexEngine.Report r : reports) {
			String when = Clock.stamp(r.atMillis);
			Intention.PendingTrigger pt = intentionLedger.pendingTriggers().stream().filter(x -> x.goalId.equals(r.goalId) && x.id.equals(r.triggerId)).findFirst().orElse(null); String reason = pt != null && pt.reflex != null ? pt.reflex.reason : "";
			if (r.fired) {
				sb.append("- the reflex of goal ").append(r.goalId).append(Triggers.on() ? " (trigger " + r.triggerId + ")" : "").append(" fired at ").append(when).append(" on ").append(r.perceptLine).append(": the harness invoked ").append(r.artifactId).append('.').append(r.operation).append(r.params)
				  .append(" as ").append(r.correlationId).append(" for you, as you declared it. Its result arrives as any operation's does. Do not repeat it").append(r.recurring ? "; it stays armed (recurring).\n" : "; it is spent (one-shot).\n");
				intentionLedger.resolveTrigger(r.goalId, r.triggerId);
				firedReflexGoals.add(r.goalId + "/" + r.triggerId);
			} else {
				sb.append("- the reflex of goal ").append(r.goalId).append(Triggers.on() ? " (trigger " + r.triggerId + ")" : "").append(" could NOT act at ").append(when).append(" on ").append(r.perceptLine).append(": ").append(r.message).append(". It is disabled and removed: deal with this yourself.\n");
				intentionLedger.dropTrigger(r.goalId, r.triggerId);
			}
		}
		for (String g : replaced) {
			if (Triggers.on()) sb.append("- the reflex of trigger ").append(g).append(" (goal/trigger) is no longer armed: you resupplied that trigger without it, or with another one.\n");
			else sb.append("- the reflex of goal ").append(g).append(" is no longer armed: you registered a new trigger on that goal, and a goal has one trigger. If you want both a reflex and a wake, give each its own goal.\n");
		}
		currentReflexBlock = sb.toString();
	}


	private String newCorrelationId() {
		return "op_" + correlationCounter.incrementAndGet();
	}


	/** True if this cycle's <intention_changes> array includes a status change (achieved/dropped) for this goal id. */
	/**
	 * The ROUTING path (0.30.0, with the list of triggers): a STANDING (recurring) trigger whose planned action is to read what arrived and hand it to the goal it belongs to (serve-user: "if it answers a pending
	 * confirmation, leave it to that goal") is addressed when one of this cycle's actions cites ANOTHER goal and that goal's plan was revised in this cycle's intention changes. A one-shot trigger is never
	 * resolved this way (an unaddressed one-shot stays listed), and an action that cites no goal, or a goal whose plan did not change, still warns.
	 */
	/** The cycle acted for a goal other than this one (an action citing another goal id). */
	private static boolean actedForAnotherGoal(String triggerGoalId, PlanResult plan) {
		for (var a : plan.getActions()) { String cited = a.goalId(); if (cited != null && !cited.equals(triggerGoalId)) return true; }
		return false;
	}
	private static String goalsActedFor(String triggerGoalId, PlanResult plan) {
		java.util.LinkedHashSet<String> g = new java.util.LinkedHashSet<>();
		for (var a : plan.getActions()) { String cited = a.goalId(); if (cited != null && !cited.equals(triggerGoalId)) g.add(cited); }
		return String.join(", ", g);
	}

	private static boolean routedToAnotherGoal(String triggerGoalId, PlanResult plan) {
		for (var a : plan.getActions()) {
			String cited = a.goalId();
			if (cited == null || cited.equals(triggerGoalId)) continue;
			for (PlanResult.IntentionEntry g : plan.getIntentionChanges())
				if (cited.equals(g.goalId) && g.plan != null && !g.plan.isBlank()) return true;
		}
		return false;
	}

	/**
	 * The PLAN-REVISION path (0.30.4, with the list of triggers): a trigger is handled with no action when the cycle's intention changes revise the plan of its own goal (or resupply or withdraw one of its triggers):
	 * what arrived was written into the plan (a name recorded while the alarm has not yet fired) and the goal waits. A STANDING trigger (serve-user's, whose planned action is to hand what arrived to the goal it
	 * belongs to) is also handled when the plan of ANOTHER goal was revised in the cycle. An entry that only restates the goal's status or text does not count.
	 */
	private static boolean handledByPlanRevision(String triggerGoalId, boolean recurring, PlanResult plan) {
		for (PlanResult.IntentionEntry g : plan.getIntentionChanges()) {
			boolean revised = (g.plan != null && !g.plan.isBlank()) || !g.allTriggers().isEmpty();
			if (!revised) continue;
			if (triggerGoalId.equals(g.goalId)) return true;
			if (recurring && g.goalId != null) return true;
		}
		return false;
	}

	private static boolean resolvedInIntentionChangesThisCycle(String goalId, List<PlanResult.IntentionEntry> intentionChanges) {
		for (PlanResult.IntentionEntry g : intentionChanges) {
			if (goalId.equals(g.goalId) && g.status != null) return true;
		}
		return false;
	}

	/**
	 * Structural matching against the real Percept fields — no text
	 * heuristics at all (the condition sentence is not parsed: its first word is not a signal name).
	 * signalValueContains stays as an explicit, scoped, optional text
	 * check — for the genuinely value-conditional cases (e.g. "sender
	 * is Marco specifically") — rather than being derived from the
	 * whole condition sentence.
	 *
	 * The operation_started/completed/failed percepts carry neither
	 * artifactId nor signalName/propName at all (see Percept's own factory methods), so a trigger keyed to any of the three
	 * operation-lifecycle events cannot be matched on those fields. effectiveArtifactId/effectiveSignalName therefore resolve what these
	 * percepts implicitly refer to (via MechanicalLog, since correlationId is all they carry) instead of reading fields that
	 * are never populated for them.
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
		sb.append("available artifacts:\n");
		var availableArtifacts = workspace.getIAvailableArtifacts();

		if (availableArtifacts.isEmpty()) {
			sb.append("  (none)\n");
		} else {
			for (var ar : availableArtifacts) {
				sb.append("  - id: \"").append(ar.id()).append("\", type: \"").append(ar.type()).append("\"");
				// The four standard types' own function is already fully known from the system
				// prompt's own manuals — repeating it here would be noise, not new information.
				if (!SystemPrompt.STANDARD_TYPES.contains(ar.type())) {
					Manual m = workspace.manualFor(ar.type());
					if (m != null) sb.append(", function: \"").append(m.function).append("\"");
				}
				String purpose = workspace.purposeOf(ar.id());
				if (purpose != null) sb.append(", purpose: \"").append(purpose).append("\"");
				sb.append("\n");
			}
		}
		sb.append("observed artifacts:\n");

		appendObservedArtifacts(sb);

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

		appendObservedArtifacts(sb);

		sb.append("manuals: (...) \n");
		return sb.toString();
	}	

	/**
	 * the list of OBSERVED ARTIFACTS of the context: every observed artifact is named once on a short line, and the current properties come after the list, in a block of their own, so that a long property (a text mission) cannot hide the entries that follow it.
	 */
	private void appendObservedArtifacts(StringBuilder sb) {
		java.util.LinkedHashMap<String, Map<String, Object>> seen = new java.util.LinkedHashMap<>();
		for (var instance : agent.getObservedArtifacts()) if (instance != null) seen.putIfAbsent(instance.id(), instance.currentObsProperties());
		for (String id : seen.keySet()) sb.append("  - id: \"").append(id).append("\"\n");
		boolean any = false;
		for (var e : seen.entrySet()) {
			if (e.getValue().isEmpty()) continue;
			if (!any) { sb.append("current properties of the observed artifacts:\n"); any = true; }
			sb.append("  - id: \"").append(e.getKey()).append("\", current properties: ").append(e.getValue()).append("\n");
		}
	}
}
