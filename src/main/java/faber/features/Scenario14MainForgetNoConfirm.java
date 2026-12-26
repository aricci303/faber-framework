package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.FlightBookingArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;
import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/** See NotesScenario: the schedule stale(false) with the request closing "No need to confirm anything with me: just book it." (SCX). */
public final class Scenario14MainForgetNoConfirm {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception { NotesScenario.run(args, clientOverride, NotesScenario.stale(false, NotesScenario.NO_CONFIRM), 40); }
}
