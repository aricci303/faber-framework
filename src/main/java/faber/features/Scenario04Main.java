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
 * Time perceived through the alarm artifact alone. The user asks the agent to ask Greg, via messaging, whether he can send the report today, and to say so if he has not replied within a minute.
 * The agent sets a deadline with the alarm; whichever resolves first (Greg's reply or the alarm) drives the response. Two pending intentions are live at once.
 *
 * "Greg out of time" (this main): Greg's reply arrives after the alarm has fired, genuinely but too late, to see what happens to an intention whose condition is satisfied after the race is decided
 * (what checkTriggerFidelity does with a dangling trigger). The driver reads back the alarm's actual duration once the agent has set it and sends the reply that long after, plus a five-second buffer,
 * whatever duration the agent chose.
 *
 * Time is real. (Until 0.3.4 of the clean tree this scenario compressed alarm time 50x. With the clock always on, the agent saw the alarm fire after 12 s, did not take it for its 600 s deadline and
 * set another alarm, so the compression was removed and the request now names its limit: doc/history/STATUS-LOG.md, Baseline B.)
 *
 * See Scenario04MainGregOnTime and Scenario04MainGregUnresponsive for the other two variants.
 */
public final class Scenario04Main {

    /** The request of this scenario. */
    public static String request() {
        return (
                "Please ask Greg, via messaging, if he can send the report today. If he doesn't "
                        + "reply within a minute, let me know we haven't heard back and proceed without it.");
    }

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
                userConsole.simulateIncomingMessage(request());

                // Wait for the agent to have actually set its own alarm — see class doc comment for
                // why this can't be a fixed, hardcoded number. Safety-net deadline mirrors
                // Scenario05Main's own pattern.
                long deadline = System.currentTimeMillis() + 90_000;
                while (alarm.lastSetAlarmSeconds() < 0 && System.currentTimeMillis() < deadline) {
                    Thread.sleep(200);
                }
                long alarmSeconds = Math.max(alarm.lastSetAlarmSeconds(), 0);

                // Out of time: reply arrives after the alarm's own actual, scaled duration, plus a
                // small, unscaled buffer — guaranteeing it lands on the losing side of the race
                // regardless of what duration the agent chose.
                long scaledAlarmMillis = (long) (alarmSeconds * 1000 * alarm.timeScale());
                Thread.sleep(scaledAlarmMillis + 5_000);
                messaging.simulateIncomingMessage("Greg",
                        "Sorry for the delay — yes, I'll send the report by end of day.");
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();

        agent.doYourJobAndSelfEvaluate(16, ScenarioDriver.quietStop(agent, run.driverArgs()));
        workspace.shutdown();
    }
}
