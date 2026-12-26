package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** Scenario 32 NoQuestionsControl: see NotesScenario.noQuestions and NQ_EXPECT. */
public final class Scenario32MainNoQuestionsControl {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        NotesScenario.run(args, clientOverride, NotesScenario.noQuestions(false), 160, "Serve the user's requests as they arise, remaining available and responsive by default.", NotesScenario.NQ_EXPECT);
    }
}
