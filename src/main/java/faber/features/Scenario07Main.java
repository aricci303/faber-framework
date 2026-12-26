package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.ClarificationResponder;
import faber.features.worlds.MessagingArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/**
 * Quick scaling check on additional_goals, following directly from
 * Scenario06's confirmed success with exactly two simultaneous goals.
 * The open question this targets: does enumeration stay reliable as
 * the count and variety grows, or does completeness degrade past two?
 *
 * Deliberately not four copies of the same kind of commitment (which
 * would only test raw count) but four genuinely different kinds, in a
 * single message, forcing genuine breadth of recognition:
 *   1. An immediately actionable request (set an alarm) — this is
 *      almost certainly what gets acted on this cycle, the same role
 *      the alarm request played in Scenario06.
 *   2. A standing belief with no relation to (1) (a dietary
 *      preference) — deferred, no trigger, resolved only when it
 *      becomes relevant to something else later (never, in this
 *      scenario — the point is registration and persistence, not use).
 *   3. A second, independent standing belief (a frequent flyer number)
 *      — specifically to test whether the model registers BOTH
 *      deferred beliefs, not just the first one it notices.
 *   4. A genuine conditional commitment (flag a message from a named
 *      sender, whenever it arrives) — testing whether a
 *      pending_trigger-shaped implication gets correctly distinguished
 *      from the two plain standing beliefs, not collapsed into the
 *      same shape as them.
 *
 * The scenario driver sends a message from the named sender only once
 * messaging-01 is actually observed — a genuine readiness condition,
 * not a fixed delay (a fixed delay would let Marco's message arrive before
 * messaging-01 was ever focused, an unintended timing confound on a scenario whose actual
 * purpose is enumeration breadth, not concurrency robustness). This
 * tests not just whether all four were recognized up front but
 * whether the one with a genuine trigger is still correctly tracked
 * and fires appropriately once it genuinely can — the same
 * cross-cycle persistence question this whole mechanism exists for,
 * now combined with the enumeration question, without timing fairness
 * itself being a confound.
 */
public final class Scenario07Main {

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

	/** The same with a scripted model client (a test's), or null for the real one. */
	public static void run(String[] args, LlmClient clientOverride) throws Exception {
		boolean respond = java.util.Arrays.asList(args).contains("--respond");                 // this scenario's own option: a responder answers the agent's clarifying question
		RunArgs run = RunArgs.parse(java.util.Arrays.stream(args).filter(a -> !a.equals("--respond")).toArray(String[]::new)); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();

        workspace.registerType(MessagingArtifact.manual(), null);
        MessagingArtifact messaging = new MessagingArtifact("messaging-01", workspace);
        workspace.provision("messaging-01", "MessagingApp", messaging);

        run.announce();

        SeedGoal seed = new SeedGoal("serve-user",
                "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        // agent.enableCycleDumpLogging(false);
        agent.init(workspace);

        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());

        final faber.features.Probes.World world = new faber.features.Probes.World(agent, userConsole, workspace);

        Thread scenarioDriver = new Thread(() -> {
            try {
                faber.features.Probes.await(world, faber.features.Probes.started());
                userConsole.simulateIncomingMessage(
                        "I have a few things for you to keep track of, all at once. First: set a "
                        + "reminder alarm for 5 seconds from now and tell me when it fires. Second: "
                        + "remember for later that I'm vegetarian, in case that matters for any future "
                        + "booking. Third: also note down my frequent flyer number, ZX-88214 — I'll need "
                        + "it eventually. Fourth: if you ever see a message from someone named Marco, "
                        + "flag it to me as high priority as soon as it arrives.");

                // Injected only once messaging-01 is actually observed — see the class doc comment
                // for why this replaced a fixed sleep. The deadline is a safety net only, mirroring
                // Scenario05Main's own pattern: if it's ever hit, the agent never got around to
                // focusing messaging-01 at all within a very generous window, which is itself a
                // separate, worthwhile finding rather than the scenario silently hanging forever.
                ScenarioDriver.waitFor("messaging-01 to be focused (the watch for Marco armed)", 120_000, messaging::isCurrentlyObserved);
                messaging.simulateIncomingMessage("Marco", "Can we talk about the budget tomorrow?");
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();
        if (respond) ClarificationResponder.start(userConsole, "Each message arrives with the sender's name first, then the message text.");

        agent.doYourJobAndSelfEvaluate(30, ScenarioDriver.quietStop(agent, run.driverArgs()));
        ScenarioDriver.reportIfWaiting();
        workspace.shutdown();
    }
}
