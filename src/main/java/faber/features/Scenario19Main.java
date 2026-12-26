package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** See NotesScenario: the schedule operations() (SC-O: what the agent did, who asked, and the detail it was given). */
public final class Scenario19Main {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception { NotesScenario.run(args, clientOverride, NotesScenario.operations(), 90); }
}
