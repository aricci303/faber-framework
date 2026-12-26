package faber.example;

import faber.agent.Agent;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.environment.Workspace;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

/**
 * The simplest agent that does something: a faber agent working with one simple artifact (a counter). The user asks it to increment the counter and to say the new value.
 *
 *   Main [--model=ID] [--tee=FILE]
 */
public final class Main {
    private Main() {}

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        RunArgs run = RunArgs.parse(args); run.startLog();

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(SimpleCounter.manual(), SimpleCounter.factory(workspace));
        SimpleCounter counter01 = new SimpleCounter("counter-01", workspace, 0);
        workspace.provision("counter-01", "SimpleCounter", counter01);

        run.announce();
        SeedGoal seed = new SeedGoal("serve-user", "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);

        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        userConsole.simulateIncomingMessage("Please increment counter-01 by 5 and tell me the new value.");

        agent.doYourJobAndSelfEvaluate(20, faber.run.ScenarioDriver.quietStop(agent, run.driverArgs()));          // 0.27.1: the example ends by the quiet stop like the scenarios (it used the whole budget: 20 cycles, idle ones of 30 s each, after the task was done); --quiet-stop=off keeps the whole budget
        workspace.shutdown();
    }
}
