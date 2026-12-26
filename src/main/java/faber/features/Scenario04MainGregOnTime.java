package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.MessagingArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.AlarmArtifact;
import faber.environment.Workspace;

/**
 * "Greg on time." The second of three variants; see Scenario04Main for the shared setting (real time, a request that names its limit: within a minute). Here Greg's reply is timed to land before the
 * alarm fires: half the alarm's actual duration after the agent has set it, whatever duration it chose. It tests the opposite resolution from Scenario04Main: the reply arrives while the trigger is still
 * genuinely pending, a live intention resolving normally.
 */
public final class Scenario04MainGregOnTime {

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

	/** The same with a scripted model client (a test's), or null for the real one. */
	public static void run(String[] args, LlmClient clientOverride) throws Exception {
		RunArgs run = RunArgs.parse(args); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();

        workspace.registerType(MessagingArtifact.manual(), null);
        MessagingArtifact messaging = new MessagingArtifact("messaging-01", workspace);
        workspace.provision("messaging-01", "MessagingApp", messaging);

        AlarmArtifact alarm = (AlarmArtifact) workspace.instanceOf("alarm-01");

        run.announce();

        SeedGoal seed = new SeedGoal("serve-user",
                "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);

        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());

        final faber.features.Probes.World world = new faber.features.Probes.World(agent, userConsole, workspace);

        Thread scenarioDriver = new Thread(() -> {
            try {
                faber.features.Probes.await(world, faber.features.Probes.started());
                userConsole.simulateIncomingMessage(
                        "Please ask Greg, via messaging, if he can send the report today. If he doesn't "
                        + "reply within a minute, let me know we haven't heard back and proceed without it.");

                long deadline = System.currentTimeMillis() + 90_000;
                while (alarm.lastSetAlarmSeconds() < 0 && System.currentTimeMillis() < deadline) {
                    Thread.sleep(200);
                }
                long alarmSeconds = Math.max(alarm.lastSetAlarmSeconds(), 0);

                // On time: reply arrives at half the alarm's own actual, scaled duration —
                // guaranteed before it fires, whatever that duration turns out to be.
                long scaledAlarmMillis = (long) (alarmSeconds * 1000 * alarm.timeScale());
                Thread.sleep(scaledAlarmMillis / 2);
                messaging.simulateIncomingMessage("Greg",
                        "Sorry for the delay — yes, I'll send the report by end of day.");
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();

        agent.doYourJobAndSelfEvaluate(16);
        workspace.shutdown();
    }
}
