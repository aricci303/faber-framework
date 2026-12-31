package faber.agent;

import java.util.ArrayList;
import java.util.List;

import faber.environment.Artifact;
import faber.environment.Workspace;

public class Agent {

	private String agentId;
	private AgentArchitecture agentArch;
	private EventQueue eventQueue;
	private String apiKey, llmModel;
	private Workspace workspace;
	private ArrayList<Artifact> observedArtifacts;
	private boolean logCycle;

	protected Agent() {
		eventQueue = new EventQueue();
		observedArtifacts = new ArrayList<>();		
		logCycle = true;
	}
	
	/** Every agent requires an explicit SeedGoal — there is no default, assistant-shaped one.
	 *  See SeedGoal's own doc for why: if a goal's classification is ever genuinely ambiguous,
	 *  that is the description's own fault to fix, not something a default should paper over. */
	/** An agent whose model client is built from the settings. */
	public Agent(String agentId, ModelSettings settings, SeedGoal seedGoal) {
		this(agentId, settings.newClient(), settings, seedGoal);
	}

	/** An agent with a model client of its own (a scripted one, in tests). */
	public Agent(String agentId, LlmClient client, ModelSettings settings, SeedGoal seedGoal) {
		this();
		this.agentId = agentId;
		agentArch = new AgentArchitecture(this, eventQueue, client, settings, seedGoal);
	}

	public String getAgentId() {
		return agentId;
	}
	
	/** The workspace this agent was initialised with (the early stop of the old scenarios asks it whether an alarm the agent set has yet to fire). */
	public Workspace getWorkspace() { return workspace; }

	public void init(Workspace workspace) {
		this.workspace = workspace;
		agentArch.init(workspace);
		workspace.join(this);
		// The flat notebook is the agent's own mind, not the environment: always in view (WORKSPACE shows its `notes` property in every turn). Observing it publishes nothing, and the notebook changes its property quietly.
		if (faber.environment.NotebookArtifact.flat() && workspace.instanceOf("notebook-01") != null) workspace.startObserving(this, "notebook-01");
		// The record of the past (switch on): its coverage is in view in every turn, quietly, like the notebook's notes.
		if (faber.environment.EpisodesArtifact.on() && workspace.instanceOf(faber.environment.EpisodesArtifact.ID) != null) workspace.startObserving(this, faber.environment.EpisodesArtifact.ID);
	}
	
	public void forceObserving(String artifactId) {
		workspace.startObserving(this, artifactId);
	}

	/** Thread-safe — see AgentArchitecture.isGoalActive's own doc comment. */
	public boolean isGoalActive(String goalId) {
		return agentArch.isGoalActive(goalId);
	}

	/** Thread-safe — see AgentArchitecture.resolvedGoalsCount's own doc comment. */
	public int resolvedGoalsCount() {
		return agentArch.resolvedGoalsCount();
	}

	/** What the agent holds true now (the list of beliefs), for a scenario that looks at it between two turns; empty with -Dfaber.beliefs=off. */
	public java.util.List<Beliefs.Belief> beliefsHeld() { return agentArch.beliefsHeld(); }

	/** The full last-cycle result, including one entry per action the cycle
	 *  batched — see AgentArchitecture.CycleResult's own fields. */
	/** Pending operations (read-only; for a scenario driver that waits for the agent to settle). */
	public int pendingOperationCount() { return agentArch.pendingOperationCount(); }
	public boolean isWorking() { return agentArch.isWorking(); }
	public long cyclesCompleted() { return agentArch.cyclesCompleted(); }

	public AgentArchitecture.CycleResult getLastCycleResult() {
		return agentArch.getLastCycleResult();
	}
	
    public void addObservedArtifact(Artifact artifact) {
    	observedArtifacts.add(artifact);
    	notifyNewPercept(Percept.focusChanged(artifact.id(), true));
    }
    
    public List<Artifact> getObservedArtifacts(){
    	return observedArtifacts;
    }

    public void removeObservedArtifact(Artifact artifact) {
    	var it = observedArtifacts.iterator();
    	while (it.hasNext()) {
    		var ar = it.next();
    		if (ar.id().equals(artifact.id())) {
    			it.remove();
    	    	notifyNewPercept(Percept.focusChanged(ar.id(), false));
    			break;
    		}
    	}
    }
	
    public void enableCycleDumpLogging(boolean enable) {
    	logCycle = enable;
    }
	
	public void doYourJobAndSelfEvaluate(int cyclesBudget) throws Exception {
		doYourJobAndSelfEvaluate(cyclesBudget, () -> false);
	}

	/**
	 * Runs up to cyclesBudget cycles, stopping early — after the cycle in progress completes — as soon as
	 * stopWhen returns true. It is evaluated once after every cycle. Lets a scenario driver end a run on a
	 * condition it can observe, instead of guessing a cycle count in advance. Returns the cycles actually run.
	 */
	public int doYourJobAndSelfEvaluate(int cyclesBudget, java.util.function.BooleanSupplier stopWhen) throws Exception {
		long totalInputTokens = 0, totalOutputTokens = 0;
		int cyclesRun = 0;
		for (int i = 0; i < cyclesBudget; i++) {
         	if (logCycle) {
         		System.out.println("=== cycle " + agentArch.getNextCycleToRun() + " ===");            
         	}
         	agentArch.runOneCycle();
            var cycleResult = agentArch.getLastCycleResult();
            totalInputTokens += cycleResult.llmCallResult().totalInputTokens();
            totalOutputTokens += cycleResult.llmCallResult().numOutputTokens();
         	if (logCycle) {
	            System.out.print("*** ENVIRONMENT   ***\n" + agentArch.dumpLightContext());
	            System.out.print("*** " + MentalFlowTerms.mindLabel() + " ***\n" + agentArch.mindForLog());    		//
	            System.out.print("*** INTENTION CHANGES ***\n" + agentArch.dumpLastCycleIntentionChanges() + agentArch.dumpLastCycleBeliefChanges());
	            System.out.println("*** ACTION COMMITTED ***\n" + cycleResult.actResult().act());
	            System.out.println("*** LLM CALL ***");
	            System.out.println("- input tokens (non-cached): " + cycleResult.llmCallResult().numInputTokens());
	            System.out.println("- input tokens (cache creation): " + cycleResult.llmCallResult().cacheCreationInputTokens());
	            System.out.println("- input tokens (cache read): " + cycleResult.llmCallResult().cacheReadInputTokens());
	            System.out.println("- input tokens (total): " + cycleResult.llmCallResult().totalInputTokens());
	            System.out.println("- output tokens: " + cycleResult.llmCallResult().numOutputTokens());
	            String hid = agentArch.hiddenBlockForLog();
	            if (!hid.isEmpty()) System.out.print("*** NOT SHOWN TO THE AGENT (kept out by its filters or by the defaults; for the tools only) ***\n" + hid);
	            System.out.println("- Total tokens across " + (i+1) + " cycles — input: " + totalInputTokens
	                    + ", output: " + totalOutputTokens
	                    + " (input total includes cache creation + cache read, comparable to the Claude console's own reporting)");
	            System.out.println("*** END OF CYCLE ***");
         	}
			cyclesRun++;
			if (stopWhen.getAsBoolean()) break;
		}
		
        System.out.println("Total tokens across " + cyclesRun + " cycles — input: " + totalInputTokens
                + ", output: " + totalOutputTokens
                + " (input total includes cache creation + cache read, comparable to the Claude console's own reporting)");
		return cyclesRun;
	}
	
	/** The agent's identifier (what an event's cause is compared with). */
	public String id() { return agentId; }

	/** TEST ONLY (the check scripts): restores the delivery of operation_started to every invoker, as the research build does, so that the references recorded on the research build still prove that the contexts are identical. */
	private static final boolean DELIVER_OPERATION_STARTED = Boolean.getBoolean("faber.test.deliverOperationStarted");

	/** The filters of this agent, by artifact: what it wants to perceive from each (and not). The artifact it has no filter for is perceived as usual (an artifact's events to its observers; the feedback of an operation to its invoker). */
	private final java.util.concurrent.ConcurrentHashMap<String, EventFilter> filters = new java.util.concurrent.ConcurrentHashMap<>();

	/** Sets (or, with null, removes) the filter of an artifact. A filter REPLACES the defaults for that artifact: an event reaches the agent if and only if the filter lets it through. */
	public void setFilter(String artifactId, EventFilter filter) { if (filter == null) filters.remove(artifactId); else filters.put(artifactId, filter); }
	public EventFilter filterOf(String artifactId) { return filters.get(artifactId); }

	public void notifyNewPercept(Percept p) {
		// A filter decides whether the event reaches the agent at all. An event that does not pass neither wakes a cycle nor appears in the percepts; what it announced is not lost (the context shows the current state of every observed
		// artifact), and the completion or the failure of an operation still resolves it in the mechanical log. The agent is told how many events its filters kept from it.
		// The results of the agent's own operations (operation_completed, operation_failed) ALWAYS reach it, whatever it observes and whatever its filters say; only the agent that executed the operation receives them.
		boolean result = p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED;
		EventFilter filter = (result || p.sourceArtifactId == null) ? null : filters.get(p.sourceArtifactId);
		if (filter != null && agentArch != null && !filter.passes(p, agentId)) { agentArch.suppressed(p); return; }
		// The default relevance of the feedback of an operation: how it ended (operation_completed, operation_failed) always reaches the agent that invoked it; that it started does not, because MECHANICAL LOG already shows it,
		// unless the agent observes the artifact (FOCUS), where it is one of the artifact's events, subject to the agent's filter. It is not counted among the suppressed events: no filter of the agent kept it out.
		if (filter == null && p.type == Percept.Type.OPERATION_STARTED && p.sourceArtifactId != null && !DELIVER_OPERATION_STARTED && agentArch != null && !agentArch.isObservingArtifact(p.sourceArtifactId)) { agentArch.hiddenEvent(p); return; }
		// Reflexes: the engine reserves its invocations and queues its reports BEFORE the percept is published, so that the mind that wakes on the percept finds the notice of what was already done;
		// it then starts the operations. All on the artifact's own thread.
		java.util.List<Runnable> afterPublish = agentArch != null ? agentArch.reflexesFor(p) : java.util.List.of();
		eventQueue.publish(p);
		for (Runnable r : afterPublish) r.run();
	}

	public void notifyFailureForDisposedArtifactPendingOps(String artifactId) {
		agentArch.notifyFailureForDisposedArtifactPendingOps(artifactId);
	}

}
