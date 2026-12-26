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
 * A cleaner test of the objective/plan distinction than Scenario05
 * turned out to provide. Scenario05's own user message happens to
 * spell out the fallback contingency explicitly ("if the flight can't
 * be booked... check what other dates are available and let me know
 * before proceeding further") — meaning when that language shows up
 * in a registered goal's objective, it's genuinely correct: the
 * requester specified it, verbatim. That confound made an early
 * analysis of a real log wrongly flag correct behavior as a
 * conflation bug — the objective/plan test is "who specified it," and
 * relaying the requester's own explicit words is not agent invention.
 *
 * Here, the initial request is deliberately minimal — book a flight
 * for a specific date, then a hotel for the same length of stay, no
 * stated fallback at all. When the same engineered date failure
 * happens, whatever contingency-handling text the agent writes for
 * itself (check alternatives? ask the user? pick a nearby date on its
 * own?) is unambiguously agent-invented, since the requester never
 * said anything about it. If that text lands in "objective" here,
 * that is a genuine, unconfounded instance of the conflation the
 * objective/plan split exists to prevent — not an artifact of the
 * requester having already said it themselves.
 */
public final class Scenario08Main {

    /** The request of this scenario. */
    public static String request() {
        return (
                "Please book a flight from Bologna to Berlin for December 24th, 2026, and a "
                        + "hotel in Berlin for the same three nights. Let me know once it's all booked.");
    }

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

        final Probes.World world = new Probes.World(agent, userConsole, workspace);

        Thread scenarioDriver = new Thread(() -> {
            try {
                Probes.await(world, Probes.started());
                // Deliberately minimal — no fallback instruction, no mention of what to do if the
                // date fails, no instruction to check with the user first. Whatever the agent does
                // about the failure, and however it describes doing it, is entirely its own.
                world.say(request());

                // Gives the agent real cycles to hit the failure and decide what to do about it
                // entirely on its own, before any further user input arrives.
                Probes.await(world, Probes.settled());      // the agent has met the failure and decided what to do about it, on its own
                world.say("Any update?");
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();

        agent.doYourJobAndSelfEvaluate(20, ScenarioDriver.quietStop(agent, run.driverArgs()));
        workspace.shutdown();
    }
}
