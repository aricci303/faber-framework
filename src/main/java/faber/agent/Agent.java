package faber.agent;

import java.util.ArrayList;
import java.util.List;

import faber.agent.formal.PredictiveSufficiencyProtocol;
import faber.agent.formal.Relation;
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
	public Agent(String agentId, SeedGoal seedGoal) {
		this();
		this.agentId = agentId;
		agentArch = new AgentArchitecture(this, eventQueue, seedGoal);
	}

	/** An agent that talks to its model as a profile says: which model, which limits, which system prompt. Different agents of one run may have different profiles. */
	public Agent(String agentId, LlmProfile profile, SeedGoal seedGoal) {
		this();
		this.agentId = agentId;
		agentArch = new AgentArchitecture(this, eventQueue, profile, seedGoal);
	}

	/** A client of its own (a scripted one) with a profile: the system prompt and the limits are the profile's. */
	public Agent(String agentId, LlmClient client, LlmProfile profile, SeedGoal seedGoal) {
		this();
		this.agentId = agentId;
		agentArch = new AgentArchitecture(this, eventQueue, client, profile, seedGoal);
	}

	/** The profile this agent's architecture runs with, and the model its client talks to (for a run's records). */
	public LlmProfile llmProfile() { return agentArch.profile(); }
	public String llmModelId() { return agentArch.llmClient().modelId(); }

	public Agent(String agentId, LlmClient client, SeedGoal seedGoal) {
		this();
		this.agentId = agentId;
		agentArch = new AgentArchitecture(this, eventQueue, client, seedGoal);
	}
	
	
	public String getAgentId() {
		return agentId;
	}
	
	public void init(Workspace workspace) {
		this.workspace = workspace;
		agentArch.init(workspace);
		workspace.join(this);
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

	/** The full last-cycle result, including one tuple/WF/Coherence entry per action the cycle
	 *  batched — see AgentArchitecture.CycleResult's own fields. */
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
	            System.out.print("*** STATE OF MIND ***\n" + cycleResult.stateOfMind());    		//
	            System.out.print("*** INTENTION CHANGES ***\n" + agentArch.dumpLastCycleIntentionChanges());
	            System.out.println("*** ACTION COMMITTED ***\n" + cycleResult.actResult().act());
	            System.out.println("*** LLM CALL ***");
	            System.out.println("- input tokens (non-cached): " + cycleResult.llmCallResult().numInputTokens());
	            System.out.println("- input tokens (cache creation): " + cycleResult.llmCallResult().cacheCreationInputTokens());
	            System.out.println("- input tokens (cache read): " + cycleResult.llmCallResult().cacheReadInputTokens());
	            System.out.println("- input tokens (total): " + cycleResult.llmCallResult().totalInputTokens());
	            System.out.println("- output tokens: " + cycleResult.llmCallResult().numOutputTokens());
	            System.out.println("- Total tokens across " + (i+1) + " cycles — input: " + totalInputTokens
	                    + ", output: " + totalOutputTokens
	                    + " (input total includes cache creation + cache read, comparable to the Claude console's own reporting)");
	            System.out.println("*** VALIDATION ***");
	            int actionCount = cycleResult.coreTuples().size();
	            for (int a = 0; a < actionCount; a++) {
	                String prefix = actionCount > 1 ? "[action " + (a + 1) + "/" + actionCount + "] " : "";
	                System.out.println(prefix + "[tuple] " + cycleResult.coreTuples().get(a));
	                System.out.println(prefix + "[WF] pass=" + cycleResult.wfs().get(a).pass + " " + cycleResult.wfs().get(a).violations);
	                System.out.println(prefix + "[Coherence] pass=" + cycleResult.coherences().get(a).pass + " " + cycleResult.coherences().get(a).notes);
	            }
         	}
			cyclesRun++;
			if (stopWhen.getAsBoolean()) break;
		}
		
        PredictiveSufficiencyProtocol.Score score = PredictiveSufficiencyProtocol.run(
                agentArch.trace(), Agent::trivialPredictor);
        System.out.println("Predictive sufficiency: " + score.correct + "/" + score.total
                + " = " + score.accuracy());
        System.out.println("Total tokens across " + cyclesRun + " cycles — input: " + totalInputTokens
                + ", output: " + totalOutputTokens
                + " (input total includes cache creation + cache read, comparable to the Claude console's own reporting)");
		return cyclesRun;
	}
	
    private static PlanResult.ActionKind trivialPredictor(
            java.util.Set<String> W, String G, Relation r, java.util.Set<String> WPrime) {
        boolean anyResolved = W.stream().anyMatch(s -> s.startsWith("operation_completed") || s.startsWith("operation_failed"));
        return anyResolved ? PlanResult.ActionKind.INVOKE : PlanResult.ActionKind.WAIT;
    }
	
	public void notifyNewPercept(Percept p) {
		// Reflexes (no-op unless -Dfaber.reflex=on): the engine reserves its invocations and queues its reports BEFORE the percept is published, so that the mind that wakes on the percept finds the notice of what was already done;
		// it then starts the operations. All on the artifact's own thread.
		java.util.List<Runnable> afterPublish = agentArch != null ? agentArch.reflexesFor(p) : java.util.List.of();
		eventQueue.publish(p);
		for (Runnable r : afterPublish) r.run();
	}

	public void notifyFailureForDisposedArtifactPendingOps(String artifactId) {
		agentArch.notifyFailureForDisposedArtifactPendingOps(artifactId);
	}

}
