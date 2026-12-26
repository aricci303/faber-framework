package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** Scenario 35 SeatWishStated: see NotesScenario.seatWish and SW_EXPECT. */
public final class Scenario35MainSeatWishStated {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        NotesScenario.run(args, clientOverride, NotesScenario.seatWish(true), 160, "Serve the user's requests as they arise, remaining available and responsive by default.", NotesScenario.SW_EXPECT);
    }
}
