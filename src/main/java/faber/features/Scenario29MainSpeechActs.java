package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** Scenario 29, speech acts: see NotesScenario.speechActs and SA_EXPECT. */
public final class Scenario29MainSpeechActs {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        NotesScenario.run(args, clientOverride, NotesScenario.speechActs(), 120, "Serve the user's requests as they arise, remaining available and responsive by default.", NotesScenario.SA_EXPECT);
    }
}
