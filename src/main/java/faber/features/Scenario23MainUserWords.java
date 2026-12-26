package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** See NotesScenario: scenario 23, the reason in the user's answer. */
public final class Scenario23MainUserWords {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception { NotesScenario.run(args, clientOverride, NotesScenario.epUserWords(), 40); }
}
