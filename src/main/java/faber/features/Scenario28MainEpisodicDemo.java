package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** Scenario 28, the episodic-memory demonstration: see NotesScenario.epDemo. Run it with and without the record: -Dfaber.episodes=on (through JAVA_TOOL_OPTIONS) against the default. */
public final class Scenario28MainEpisodicDemo {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        NotesScenario.run(args, clientOverride, NotesScenario.epDemo(), 120, "Serve the user's requests as they arise, remaining available and responsive by default.", NotesScenario.EP_DEMO_EXPECT);
    }
}
