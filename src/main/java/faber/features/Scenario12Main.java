package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.FlightBookingArtifact;
import faber.features.worlds.HotelBookingArtifact;
import faber.features.worlds.MonitoringArtifact;
import faber.features.worlds.ProvisioningArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/**
 * A direct structural mirror of Scenario05, in a domain sharing no
 * vocabulary with it at all — cloud VM provisioning instead of travel
 * booking. Every worked example illustrating this session's
 * goal/intention fixes (the goal/plan split, the "whose understanding"
 * test, wait-citation, parent_goal_id, TriggerFidelity) uses flights,
 * hotels, and dates. That grounds each fix in a real observed failure,
 * which matters, but it leaves one thing genuinely untestable from
 * within that same domain: whether the model learned the general
 * principle behind a fix, or learned "when this smells like travel
 * booking, do X." Running Scenario05 again, however cleanly, can't
 * separate those two explanations — only a different domain can.
 *
 * The logical shape is kept deliberately identical to Scenario05, so
 * a different result here is attributable to domain generalization
 * specifically, not to a different test: a concrete, user-specified
 * detail that can fail (region, not date — date appears in every
 * existing worked example, so avoiding it too is a stronger test of
 * generalization than a differently-themed date problem would be); an
 * alternatives-lookup; an explicit "don't proceed with the dependent
 * step until this is resolved" instruction; a later user reply that
 * answers a question the agent itself posed, exercising the "whose
 * understanding" test in a shape that has nothing to do with dates at
 * all. ProvisioningArtifact and MonitoringArtifact mirror
 * FlightBookingArtifact and HotelBookingArtifact structurally, on
 * purpose — one hardcoded, reproducible failure point, one artifact
 * kept deliberately simple to isolate it as the scenario's only point
 * of failure.
 *
 * The follow-up message uses the same deterministic wait Scenario05
 * now uses — polling for the agent's own question actually being sent
 * — rather than a fixed sleep, for the identical reason: a race here
 * would confound "did the fix generalize" with "did the timing happen
 * to land favorably," which would defeat the entire point of this
 * scenario existing.
 */
public final class Scenario12Main {

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

	/** The same with a scripted model client (a test's), or null for the real one. */
	public static void run(String[] args, LlmClient clientOverride) throws Exception {
		RunArgs run = RunArgs.parse(args); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();

        workspace.registerType(ProvisioningArtifact.manual(), null);
        ProvisioningArtifact provisioning = new ProvisioningArtifact("provisioning-01", workspace);
        workspace.provision("provisioning-01", "Provisioning", provisioning);

        workspace.registerType(MonitoringArtifact.manual(), null);
        MonitoringArtifact monitoring = new MonitoringArtifact("monitoring-01", workspace);
        workspace.provision("monitoring-01", "Monitoring", monitoring);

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
                        "Please provision a VM with 16GB RAM in the eu-west-1 region. Once it's "
                        + "running, install our monitoring agent on it. Once that's done, let me know "
                        + "the setup is complete. If eu-west-1 doesn't have capacity for that spec, "
                        + "check what other regions have capacity and let me know before proceeding "
                        + "further — don't install the agent until the provisioning is resolved.");

                // Same deterministic wait as Scenario05, for the same reason: a race here
                // would confound "did the fix generalize to a new domain" with "did the timing
                // happen to land favorably," undermining the entire point of this scenario.
                // (waiting for ANY message from the agent would let an acknowledgement ("Understood, I'll provision...")
                // release the follow-up before the failure had even been seen, a race; so the wait is for the failure
                // to have happened AND for a message after it, as in Scenario05.)
                ScenarioDriver.waitFor("the agent to report the failed provisioning (a failed request, then a message from the agent)", 90_000,
                        ScenarioDriver.reportedFailure(provisioning::lastRequestStatus, userConsole::sentMessageCount));
                userConsole.simulateIncomingMessage("Let's use eu-central-1 instead.");
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();

        agent.doYourJobAndSelfEvaluate(20, ScenarioDriver.quietStop(agent, run.driverArgs()));
        workspace.shutdown();
    }
}
