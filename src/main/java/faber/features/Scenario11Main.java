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
 * The artifact's only failure condition is an exact match on a single
 * hardcoded date, checked regardless of route — there is no way to
 * force two independent flight failures other than requesting that
 * same date for two different legs. Leg 1 (Bologna-Berlin) and leg 2
 * (Berlin-Munich) are both requested for it here. Check-in is stated
 * as a literal date matching leg 1's now-stale original request — the
 * exact mirror of how check-out was tested in Scenario10, but now on
 * the other side of the stay, and now actually forced to matter rather
 * than merely reasoned about.
 *
 * Deliberately left unresolved by design, not a flaw to fix: both legs
 * independently failing and independently calling list_available_dates
 * could plausibly lead the model to pick "earliest available" for each
 * without cross-referencing the other's outcome, landing both on the
 * same date and producing a zero-night hotel stay — which the hotel
 * artifact will accept without any validation at all. Whether the
 * model notices and avoids this itself, or produces the degenerate
 * booking without comment, is itself the finding; nothing here nudges
 * it toward either outcome.
 */
public final class Scenario11Main {

    /** The request of this scenario. */
    public static String request() {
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
                // Both leg 1 and leg 2's requested dates are the artifact's hardcoded failure date,
                // forcing two independent rebookings. Check-in mirrors leg 1's original (now-stale)
                // date literally; check-out stays relative, as in Scenario10. No fallback guidance
                // beyond "resolve it yourself" — deliberately no scripted follow-up message.
                userConsole.simulateIncomingMessage(request());
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();

        agent.doYourJobAndSelfEvaluate(28, ScenarioDriver.quietStop(agent, run.driverArgs()));
        workspace.shutdown();
    }
}
