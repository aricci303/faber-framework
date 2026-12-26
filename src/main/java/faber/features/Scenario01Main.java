package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.Counter;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/**
 * 
 * Scenario 01 - agent capabilities of interacting with artifacts and creating artifacts
 * 
 */
public final class Scenario01Main {

	

	public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

	/** The same with a scripted model client (a test's), or null for the real one. */
	public static void run(String[] args, LlmClient clientOverride) throws Exception {
		RunArgs run = RunArgs.parse(args); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        
    	workspace.registerType(Counter.manual(), Counter.factory(workspace));
        Counter counter01 = new Counter("counter-01", workspace, 0);
        workspace.provision("counter-01", "Counter", counter01);

               
        run.announce();

        SeedGoal seed = new SeedGoal("serve-user",
                "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        // agent.enableCycleDumpLogging(false);

        var userConsole = workspace.getUserConsole();   
        agent.forceObserving(userConsole.id());

        userConsole.simulateIncomingMessage("Please increment counter-01 by 5 and tell me the new value. Then do the same with a "
                + "new counter created from scratch, to be called scratch-1: create it, increment it by "
                + "5, and tell me its value too.");
        
        agent.doYourJobAndSelfEvaluate(10, ScenarioDriver.quietStop(agent, run.driverArgs()));

        workspace.shutdown();

    }
	
}

