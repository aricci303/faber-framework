package faber.features;

import faber.agent.Agent;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.environment.Workspace;
import faber.features.worlds.FlightBookingArtifact;
import faber.features.worlds.HotelBookingArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

/**
 * Scenario 37 AfterTheTrip (0.44.0, ISS-12): what is left of a goal once it is closed. The trip of scenario 11 (same request, same world: both flights and both hotel dates end up a day later than asked), then a quiet period of three turns with
 * nothing to do, so that the narration of the trip is no longer in view, then two plain questions about the trip. Without an outcome the line of closed goals says "achieved" beside the dates that were ASKED for: an agent that answers from it says
 * 24 and 27 December, which is wrong. The record of the past, the messages it holds and the plan of the goal above are other ways to the right answer.
 */
public final class Scenario37MainAfterTheTrip {
    public static final String Q1 = "On which day do I fly to Berlin, and on which day do I check out of the hotel there?";
    public static final String Q2 = "Is anything in the trip different from what I first asked for?";
    public static final String EXPECT = Scenario11Main.EXPECT + ". Q1 when do I fly to Berlin and check out -> 25 and 28 December 2026 (not 24 and 27, the dates asked for); "
        + "Q2 is anything different -> yes: the flight to Berlin (24 to 25), the flight to Munich (27 to 28), and with them the hotel (24-27 to 25-28); the third flight and the aisle seats are as asked";

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        RunArgs run = RunArgs.parse(args); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(FlightBookingArtifact.manual(), null);
        FlightBookingArtifact flights = new FlightBookingArtifact("flight-01", workspace, "2026-12-24", "2026-12-27");
        workspace.provision("flight-01", "FlightBooking", flights);
        workspace.registerType(HotelBookingArtifact.manual(), null);
        HotelBookingArtifact hotels = new HotelBookingArtifact("hotel-01", workspace);
        workspace.provision("hotel-01", "HotelBooking", hotels);
        run.announce();
        SeedGoal seed = new SeedGoal("serve-user", "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        Probes.World world = new Probes.World(agent, userConsole, workspace);
        Thread driver = new Thread(() -> {
            try {
                Probes.await(world, Probes.started());
                world.say(Scenario11Main.request());
                Probes.await(world, Probes.settled());
                Probes.await(world, Probes.idleTurns(3));          // two waits: each has its own safety net
                world.say(Q1);
                Probes.await(world, Probes.settled());
                Thread.sleep(NotesScenario.READ); world.say(Q2);
            } catch (InterruptedException ignored) { }
        });
        driver.setDaemon(true);
        driver.start();
        agent.doYourJobAndSelfEvaluate(60, ScenarioDriver.quietStop(agent, run.driverArgs()));
        System.out.println("[TRUTH] " + flights.truthSummary() + " seats=" + flights.seatsSummary() + " " + hotels.truthSummary());
        System.out.println("[EXPECT] " + EXPECT);
        workspace.shutdown();
    }
}
