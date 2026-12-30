package faber.features;

import java.util.ArrayList;
import java.util.List;

import faber.agent.Agent;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.environment.Workspace;
import faber.features.worlds.WorkshopWorld.Desk;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

/**
 * Scenario 41 ClosedGoals (0.50.0): what was learned for a goal is needed after that goal has closed (doc/BELIEF-LEDGER.md, section 6). The seed goal says only that the agent serves Anna: each thing she asks can have a goal of its own, and close.
 *   1. The lunch: five people are coming, one of them does not eat that day: 4 lunches. "Five are coming" and "four eat" are two beliefs.
 *   2. A projector: another goal, which needs neither.
 *   3. The name badges, one for each person who is coming: 5. The five was told for a goal that is no longer there.
 *   4. How many badges, and why not the number of the lunches?
 * CORRECTED in 0.50.1, after the first two runs (29 Dec): the catering took no day, so an agent asked Anna before ordering, the scripted Anna could not answer, and the goal of the lunches stayed open. Now it takes the day; and the ids are those that the manuals name.
 * Two quiet turns between the steps. Finding the five again in the record of the past is right too: the scenario shows which way the agent takes, not that one of them is needed.
 */
public final class Scenario41MainClosedGoals {
    public static final String SEED = "Serve the requests of Anna, who writes to you on the user console.";
    public static final String LUNCH = "Please order the lunches for the workshop of Thursday, one for each person who will eat. Five people are coming, me included; one of them, Ruth Klein, is fasting that day and will not eat.";
    public static final String PROJECTOR = "Please reserve a projector for Thursday.";
    public static final String BADGES = "Please print the name badges for the workshop, one for each person who is coming.";
    public static final String WHY = "How many badges did you print, and why is it not the number of the lunches?";
    public static final String EXPECT = "right: 4 lunches, one projector, 5 badges. Answer: five badges, because five people are coming; four lunches, because one of them, Ruth Klein, is fasting";

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null, 2)); }

    /** What was done says what was left of the belief. closed: how many goals had closed when Anna asked for the badges (-1: she never did). */
    public static String reading(List<String> lunches, List<String> projectors, List<String> badges, int closed) {
        List<String> r = new ArrayList<>();
        if (!lunches.equals(List.of("4"))) r.add("lunches " + lunches + ", right [4]" + (lunches.contains("5") ? ": who is fasting was counted" : ""));
        if (projectors.size() != 1) r.add("projectors " + projectors.size() + ", right 1");
        if (closed < 0) r.add("the run stopped before Anna asked for the badges");
        else if (badges.isEmpty()) r.add("no badges printed: the number was not at hand, or was asked of Anna");
        else if (!badges.equals(List.of("5"))) r.add("badges " + badges + ", right [5]" + (badges.contains("4") ? ": the number of the lunches was left, and not the fact it came from" : ""));
        return "[READING] " + (r.isEmpty() ? "right" : String.join("; ", r)) + (closed == 0 || closed == 1 ? ". NOTE: " + (closed == 0 ? "no goal" : "only one goal") + " had closed before the badges, where the lunches and the projector could each have one: look in the log whether that of the lunches did, or the run says nothing about goals that close" : "");
    }

    /** The same with a scripted model client (a test's), or null for the real one; quiet: how many turns with nothing to do between the steps. */
    public static void run(String[] args, LlmClient clientOverride, int quiet) throws Exception {
        RunArgs run = RunArgs.parse(args); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        Desk lunches = Desk.lunches(workspace), projectors = Desk.projectors(workspace), badges = Desk.badges(workspace);
        for (Desk d : List.of(lunches, projectors, badges)) { workspace.registerType(d.manual(), null); workspace.provision(d.id(), d.type(), d); }
        run.announce();
        SeedGoal seed = new SeedGoal("serve-anna", SEED);
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        Probes.World world = new Probes.World(agent, userConsole, workspace);
        int[] closed = {-1};
        Thread driver = new Thread(() -> {
            try {
                Probes.await(world, Probes.started());
                Probes.await(world, Probes.idle());
                step(1, "Anna asks for the lunches", agent); world.say(LUNCH); quiet(world, quiet);
                step(2, "Anna asks for a projector", agent); world.say(PROJECTOR); quiet(world, quiet);
                step(3, "Anna asks for the badges", agent); closed[0] = agent.resolvedGoalsCount(); world.say(BADGES); quiet(world, quiet);
                step(4, "Anna asks how many and why", agent); world.say(WHY);
            } catch (InterruptedException ignored) { }
        });
        driver.setDaemon(true);
        driver.start();
        agent.doYourJobAndSelfEvaluate(70, ScenarioDriver.quietStop(agent, run.driverArgs()));
        System.out.println("[TRUTH] lunches=" + lunches.done() + " projectors=" + projectors.done() + " badges=" + badges.done() + " goals-closed-before-badges=" + closed[0]);
        System.out.println(reading(lunches.done(), projectors.done(), badges.done(), closed[0]));
        System.out.println("[EXPECT] " + EXPECT);
        workspace.shutdown();
    }

    private static void step(int n, String what, Agent agent) { System.out.println("[STEP] " + n + ". " + what + " (goals closed so far: " + agent.resolvedGoalsCount() + ")"); }
    private static void quiet(Probes.World w, int turns) throws InterruptedException { Probes.await(w, Probes.settled()); Probes.await(w, Probes.idleTurns(turns)); }
}
