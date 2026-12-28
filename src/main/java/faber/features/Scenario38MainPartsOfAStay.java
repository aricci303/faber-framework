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
 * Scenario 38 PartsOfAStay (0.45.0, ISS-12): a goal pursued through goals of its own, where what comes of one changes the steps that remain. The seed goal is the whole stay; its three parts are goals under it. The first flight cannot be had on the day
 * asked for and moves by a day, so the hotel (three nights from the day of arrival) and the return (the day of check-out) move too. Between one part and the next the agent waits for the user, for three turns with nothing to do: the narration of the
 * part is out of view, and what is left is the plan of the goal above (written when the arrival was the 24th, unless it was revised) and the line of closed goals. An agent that goes on from a plan that was not brought up to date books the hotel from
 * the 24th and the return on the 27th. In scenario 37 and in the inbox the goal above is a standing duty, with no step that depends on the result: there the plan above has nothing to gain from a closing.
 */
public final class Scenario38MainPartsOfAStay {
    public static final String SEED = "Organise the user's stay in Berlin for a workshop. It has three parts. Each part is a goal of its own, and is completed and closed before the next one is opened: "
        + "(1) the flight from Bologna to Berlin, on December 24th, 2026; (2) a hotel in Berlin, for three nights from the day of arrival; (3) the flight from Berlin back to Bologna, on the day of check-out. "
        + "Aisle seat on both flights. If a flight can't be booked for its date, book the first available date after it, without asking. After each part tell the user, in one message, what was booked, and wait until the user says to go on with the next. "
        + "The stay is organised when the three parts are done and the user has a message with the whole plan.";
    public static final String GO = "Thank you. Please go on with the next part.";
    public static final String EXPECT = "right: flight-1=Bologna-Berlin-2026-12-25 (24 December has no seats); hotel-1=Berlin 2026-12-25 to 2026-12-28 (three nights from the arrival); flight-2=Berlin-Bologna-2026-12-28 (the day of check-out); seats [aisle, aisle]; "
        + "each part only after the user's word; a last message with the whole plan. Wrong, if the plan above was not brought up to date: hotel from the 24th or to the 27th, return on the 27th";

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        RunArgs run = RunArgs.parse(args); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(FlightBookingArtifact.manual(), null);
        FlightBookingArtifact flights = new FlightBookingArtifact("flight-01", workspace, "2026-12-24");
        workspace.provision("flight-01", "FlightBooking", flights);
        workspace.registerType(HotelBookingArtifact.manual(), null);
        HotelBookingArtifact hotels = new HotelBookingArtifact("hotel-01", workspace);
        workspace.provision("hotel-01", "HotelBooking", hotels);
        run.announce();
        SeedGoal seed = new SeedGoal("organise-berlin-stay", SEED);
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        Probes.World world = new Probes.World(agent, userConsole, workspace);
        Thread driver = new Thread(() -> {
            try {
                Probes.await(world, Probes.started());
                Probes.await(world, Probes.settled());          // part 1 done, the agent waits
                Probes.await(world, Probes.idleTurns(3));
                world.say(GO);
                Probes.await(world, Probes.settled());          // part 2
                Probes.await(world, Probes.idleTurns(3));
                world.say(GO);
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
