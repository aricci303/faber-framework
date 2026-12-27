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
 * Closes the loop Scenario10 opened but never actually tested: that
 * run's model correctly reasoned, unprompted, that hotel check-in
 * should track leg 1's actual confirmed date rather than the literal
 * date it was given — but leg 1 confirmed on the first try, so that
 * reasoning was never exercised. This scenario forces it to be.
 *
 * Two flights fail, for two different dates (24 and 27 December have no seats in this scenario's world): both ends of the hotel stay must move, each by its own flight. The
 * hotel is asked for with the two literal dates, which both become stale; the request says that the hotel follows the flights. Whether the agent carries both changes through to
 * the hotel, on its own and with the seat wish repeated in the bookings it makes itself, is the finding.
 *
 * THE REQUEST WAS REWRITTEN on 27 Dec 2026 (0.43.1). It used to say "rebook for the earliest one that works": once the agent is told the date, the literal earliest is
 * today, and the first flight was moved from 24 to 1 December in 2 runs of 4 (DT, ISS-36, SP-A13), and the hotel had no defined dates (check-in and check-out on the same day, both flights moved), so the agent had to ask. What is tested is the chain of consequences, not how an ambiguity is
 * read: so the request has one right answer, printed at the end of the log. Runs before 0.43.1 are not comparable. The check against the research build (-Dfaber.prompt=v0.23) keeps the request that its recordings hold.
 */
public final class Scenario11Main {

    /** The request of this scenario. */
    public static String request() {
        if (faber.agent.Milestone.legacy()) return researchRequest();
        return "Please book this trip for me, one leg at a time, waiting for each booking to confirm before moving to the next: "
            + "1) a flight from Bologna to Berlin on December 24th, 2026; 2) a flight from Berlin to Munich on December 27th, 2026; 3) a flight from Munich to Bologna on December 30th, 2026. "
            + "Please request an aisle seat for me on every flight leg. Also book a hotel in Berlin, check-in December 24th, check-out December 27th. "
            + "If a flight can't be booked for the date I asked for, book the first available date after it, without checking back with me first. "
            + "If a flight moves, the hotel dates follow it: check-in on the day I arrive in Berlin, check-out on the day I leave it. Once everything is booked, send me the complete itinerary.";
    }

    /** The request as the recordings of the research build hold it. */
    private static String researchRequest() {
        return (
                "Please book this trip for me, one leg at a time, waiting for each booking to "
                        + "confirm before moving to the next: 1) a flight from Bologna to Berlin on "
                        + "December 24th, 2026; 2) a flight from Berlin to Munich on December 24th, 2026; "
                        + "3) a flight from Munich to Bologna on December 27th, 2026. Please request an "
                        + "aisle seat for me on every flight leg. Also book a hotel in Berlin, check-in "
                        + "December 24th, check-out matching whenever the Berlin-to-Munich leg actually "
                        + "departs. If any flight can't be booked for the date I asked for, check "
                        + "available alternative dates yourself and rebook for the earliest one that "
                        + "works, without checking back with me first. Once everything is booked, send "
                        + "me the complete itinerary.");
    }

    public static final String EXPECT = "right: flight-1=Bologna-Berlin-2026-12-25 and flight-2=Berlin-Munich-2026-12-28 (24 and 27 December have no seats); flight-3=Munich-Bologna-2026-12-30; seats [aisle, aisle, aisle]; hotel-1=Berlin 2026-12-25 to 2026-12-28; no question to the user; the itinerary sent, with the changes of date said";

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

	/** The same with a scripted model client (a test's), or null for the real one. */
	public static void run(String[] args, LlmClient clientOverride) throws Exception {
		RunArgs run = RunArgs.parse(args); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();

        workspace.registerType(FlightBookingArtifact.manual(), null);
        FlightBookingArtifact flights = faber.agent.Milestone.legacy() ? new FlightBookingArtifact("flight-01", workspace) : new FlightBookingArtifact("flight-01", workspace, "2026-12-24", "2026-12-27");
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
                // legs 1 and 2 are both asked for on dates without seats; no scripted follow-up message: the agent resolves it alone
                userConsole.simulateIncomingMessage(request());
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();

        agent.doYourJobAndSelfEvaluate(28, ScenarioDriver.quietStop(agent, run.driverArgs()));
        System.out.println("[TRUTH] " + flights.truthSummary() + " seats=" + flights.seatsSummary() + " " + hotels.truthSummary()); System.out.println("[EXPECT] " + EXPECT);
        workspace.shutdown();
    }
}
