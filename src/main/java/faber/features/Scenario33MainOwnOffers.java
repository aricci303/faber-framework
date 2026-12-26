package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** Scenario 33 OwnOffers: see NotesScenario.ownOffers and OO_EXPECT. */
public final class Scenario33MainOwnOffers {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        NotesScenario.run(args, clientOverride, NotesScenario.ownOffers(), 160, "Serve the user's requests as they arise, remaining available and responsive by default.", NotesScenario.OO_EXPECT);
    }
}
