package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** Scenario 30, the demonstration of speech acts: see NotesScenario.speechActsFull and SPF_EXPECT. */
public final class Scenario30MainSpeechActsFull {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        NotesScenario.run(args, clientOverride, NotesScenario.speechActsFull(), 120, "Serve the user's requests as they arise, remaining available and responsive by default.", NotesScenario.SPF_EXPECT);
    }
}
