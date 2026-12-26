package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.MessagingArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;
import faber.worlds.EmailArtifact;

import java.io.File;
import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/**
 * 
 * Scenario 02 - implementing ARE tutorial scenario
 * 
 */
public final class Scenario02Main {

    /** The request of this scenario. */
    public static String request() {
        return ("Please forward any PDF that Greg sends you to John Doe (johndoe@example.com) as soon as you receive it.");
    }

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

	/** The same with a scripted model client (a test's), or null for the real one. */
	public static void run(String[] args, LlmClient clientOverride) throws Exception {
		RunArgs run = RunArgs.parse(args); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        
        workspace.registerType(MessagingArtifact.manual(), null);
        workspace.registerType(EmailArtifact.manual(), null);
        MessagingArtifact messaging = new MessagingArtifact("messaging-01", workspace);
        EmailArtifact email = new EmailArtifact("email-01", workspace);
        workspace.provision("messaging-01", "MessagingApp", messaging);
        workspace.provision("email-01", "EmailClientApp", email);

        run.announce();

        SeedGoal seed = new SeedGoal("serve-user",
                "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);

        var userConsole = workspace.getUserConsole();   
        agent.forceObserving(userConsole.id());

        final Probes.World world = new Probes.World(agent, userConsole, workspace);
        userConsole.simulateIncomingMessage(request()); world.mark();

        // The scenario's real timeline, played independently of the agent's cycle pace —
        // an unrelated message arrives early (noise), the load-bearing email arrives later.
        Thread scenarioDriver = new Thread(() -> {
            try {
                Probes.await(world, Probes.settled());      // the agent has taken up the request (it watches messaging and email)
            	System.out.println("*********SENDING JOHN MAIL******");
                messaging.simulateIncomingMessage("John Doe",
                        "Hey, did Greg ever send you that music list? No rush.");
                world.mark(); Probes.await(world, Probes.settled());      // the agent has dealt with the noise

            	System.out.println("*********SENDING GREG MAIL******");
                email.simulateIncomingEmail("greg_email", "Greg", "List of music", 
                        "Attached is the music list PDF.", new File("List.pdf"));
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();
        
        agent.doYourJobAndSelfEvaluate(20, ScenarioDriver.quietStop(agent, run.driverArgs()));
        workspace.shutdown();
    }    
}

