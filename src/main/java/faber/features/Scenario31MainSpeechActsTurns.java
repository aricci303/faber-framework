package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** Scenario 31, the speech acts with a user who takes turns: see NotesScenario.speechActsTurns and SPT_EXPECT. */
public final class Scenario31MainSpeechActsTurns {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        NotesScenario.run(args, clientOverride, NotesScenario.speechActsTurns(), 160, "Serve the user's requests as they arise, remaining available and responsive by default.", NotesScenario.SPT_EXPECT);
    }
}
