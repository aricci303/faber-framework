package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.FlightBookingArtifact;
import faber.features.worlds.HotelBookingArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/**
 * Tests hierarchical subgoal planning with genuine failure recovery —
 * the open research question from this stage of the project: does the
 * current flat GoalLedger (a goal id maps to content, with no explicit
 * parent/child structure) suffice to track a dependency between
 * subgoals, or does tracking "subgoal 2 depends on subgoal 1
 * succeeding" expose a real need for genuine hierarchical goal
 * structure — the same way pending intentions exposed a gap a flat
 * wish model couldn't see?
 *
 * Three subgoals, genuinely dependent: (1) book a flight for a specific
 * date that is deliberately unavailable, (2) book a hotel for the same
 * dates, contingent on (1) succeeding, (3) report the final itinerary.
 * The task explicitly asks the agent to stop and report back rather
 * than autonomously pick a new date — so recovery requires a second,
 * later user message resolving the interruption, testing whether the
 * agent's own tracking survives across that gap and correctly resumes
 * the original three-subgoal plan rather than losing the thread.
 *
 * The follow-up message waits for the agent to have actually sent its
 * own "which date would you like?" message before arriving — confirmed
 * (by direct code reading, after a real run's own goal_description
 * unexpectedly wasn't revised on the date change) that a prior version
 * used a fixed sleep instead, which raced against real, variable LLM
 * call latency: depending how fast a given run's calls happened to
 * complete, the user's follow-up could land either before the agent's
 * own question (preempting it) or after (answering it) — two genuinely
 * different situations, tested interchangeably under the same nominal
 * scenario without either the code or its own doc comment disclosing
 * that the timing wasn't actually guaranteed.
 *
 * Deliberately not specified: whether the hotel dates should shift to
 * match a delayed flight date. Left open on purpose, to see whether the
 * agent reasons about that consistency on its own rather than being
 * told to.
 */
public final class Scenario05Main {

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

	/** The same with a scripted model client (a test's), or null for the real one. */
	public static void run(String[] args, LlmClient clientOverride) throws Exception {
		RunArgs run = RunArgs.parse(args); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();

        workspace.registerType(FlightBookingArtifact.manual(), null);
        FlightBookingArtifact flights = new FlightBookingArtifact("flight-01", workspace);
        workspace.provision("flight-01", "FlightBooking", flights);

        workspace.registerType(HotelBookingArtifact.manual(), null);
        HotelBookingArtifact hotels = new HotelBookingArtifact("hotel-01", workspace);
        workspace.provision("hotel-01", "HotelBooking", hotels);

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
                        "Please book a flight from Bologna to Berlin for December 24th, 2026. Once the "
                        + "flight is confirmed, book a hotel in Berlin for the same dates (check-in "
                        + "December 24th, check-out December 27th). Once both are booked, let me know the "
                        + "full itinerary. If the flight can't be booked for December 24th, check what "
                        + "other dates are available and let me know before proceeding further — don't "
                        + "book the hotel until the flight situation is resolved.");

                // Waits for the agent to actually send its own message (the "which date"
                // question) before injecting the follow-up, rather than guessing at a fixed
                // sleep duration — that raced against real, variable LLM call latency, and could
                // land either side of the agent's own question depending on how fast a given
                // run's calls happened to complete, silently testing two different situations
                // (the user's change preempting the agent's question, versus answering it)
                // under the same nominal scenario. The timeout below is a safety net only, not
                // the primary mechanism — if it's ever hit, the agent hasn't sent anything yet
                // for a genuinely long time, which is its own separate finding worth noticing.
                // READINESS IS ON STATE AND CONTENT, not on "the agent has sent any message": an agent that opens with an
                // acknowledgement ("Understood, I'll check the flight") would satisfy that at once and get the follow-up while its first
                // booking was still in flight (a race), while one that opens with its question would get it as an answer — two different
                // situations under one name. The follow-up goes out once the first booking request has FAILED and the agent has then
                // sent a message (its report, or its question), the same situation for every model. The deadline is still a safety net,
                // and now announced: if it is hit, the agent never reported a failed booking, which is its own finding.
                ScenarioDriver.waitFor("the agent to report the failed booking (a failed flight request, then a message from the agent)", 90_000,
                        ScenarioDriver.reportedFailure(flights::lastRequestStatus, userConsole::sentMessageCount));
                userConsole.simulateIncomingMessage("Let's do December 26th instead.");
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();

        agent.doYourJobAndSelfEvaluate(20, ScenarioDriver.quietStop(agent, run.driverArgs()));
        ScenarioDriver.reportIfWaiting();
        workspace.shutdown();
    }
}
