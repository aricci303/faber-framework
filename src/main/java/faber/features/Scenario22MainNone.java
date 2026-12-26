package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** See NotesScenario: the race, never answered (the timeout decides). */
public final class Scenario22MainNone {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception { NotesScenario.run(args, clientOverride, NotesScenario.race(null), 40); }
}
