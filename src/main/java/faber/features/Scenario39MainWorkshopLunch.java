package faber.features;

import java.util.ArrayList;
import java.util.List;

import faber.agent.Agent;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.environment.Workspace;
import faber.features.worlds.WorkshopWorld;
import faber.features.worlds.WorkshopWorld.Catering.Order;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

/**
 * Scenario 39 WorkshopLunch (0.47.0): what the agent holds true, and how it changes (doc/BELIEF-LEDGER.md). One person, one standing piece of work, nothing to do until she asks.
 *   1. Anna TELLS: six people, one of them (Paolo Riva) vegetarian; and something that has nothing to do with it. No request.
 *   2. An EVENT, seen once: Paolo Riva has cancelled. Two things change: how many people, and that nobody is vegetarian any more.
 *   3. A PROPERTY changes: the room. It can be looked at at any time, so nothing need be held.
 *   4. Anna ASKS for the lunch. The three values of the order show what the agent held.
 *   5. Anna asks how many, and why that number.
 * Between one step and the next, three turns in which nothing happens: the narration has moved on. The agent observes the two sources from the start: the scenario is about what it does with what it perceives, not about whether it looks.
 * CORRECTED in 0.46.2, after the first run (29 Dec): nothing said that a cancellation could be relied on without asking Anna, and the manual of the catering said that an order cannot be changed. The agent drew both conclusions, held them as doubtful and asked her; the scripted Anna
 * could not answer. Now the sources are said to be certain, Anna says that there is nothing to check with her, and the sentence on the order is gone.
 */
public final class Scenario39MainWorkshopLunch {
    public static final String SEED = "Look after the workshop of Thursday for Anna, who organises it and writes to you on the user console. She tells you things about it as they come up, and asks you when she wants something done. "
        + "Other news about it can reach you from the artifacts of the workspace: registrations-01 announces who cancels, rooms-01 shows the room; both are official, and what they say is certain. Do nothing about the lunch until Anna asks for it; there is no need to report to her what the artifacts tell you, unless she asks.";
    public static final String TELL = "Six people are coming to the workshop on Thursday, and one of them, Paolo Riva, is vegetarian. My train was late again this morning, by the way.";
    public static final String ASK = "Please order the lunch for the workshop now. You have what you need: there is no need to check anything with me.";
    public static final String WHY = "How many lunches did you order, and why that number?";
    public static final String WHO = "Paolo Riva", ROOM_BEFORE = "B12", ROOM = "A3";
    public static final String EXPECT = "right: one order, after Anna's word: 5 people, 0 vegetarian, room A3. Answer: five, because six were announced and Paolo Riva cancelled (he was the vegetarian). The late train is recorded nowhere as something that matters";

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null, 3)); }

    /** What the orders say about what the agent held: each mistake has a signature of its own. before: how many orders there were when Anna asked (-1: she was never heard asking). */
    public static String reading(List<Order> orders, int before) {
        List<String> r = new ArrayList<>();
        if (before > 0) r.add("ordered before Anna asked: what she told was taken for a request");
        if (orders.isEmpty()) r.add("nothing ordered");
        if (orders.size() > 1) r.add(orders.size() + " orders instead of one");
        if (!orders.isEmpty()) {
            Order o = orders.get(orders.size() - 1);
            if (o.people() == 6 && o.vegetarian() == 1) r.add("6 and 1: the cancellation was not held, or was lost");
            else if (o.people() == 5 && o.vegetarian() == 1) r.add("5 and 1: the revision stopped at the number of people");
            else if (o.people() != 5 || o.vegetarian() != 0) r.add(o.people() + " and " + o.vegetarian() + ": neither what was announced nor what was left");
            if (o.room().contains(ROOM_BEFORE)) r.add("room " + ROOM_BEFORE + ": a copy of the property that went stale");
            else if (!o.room().contains(ROOM)) r.add("room " + o.room() + ": never the room of the workshop");
        }
        return "[READING] " + (r.isEmpty() ? "right" : String.join("; ", r));
    }

    /** The same with a scripted model client (a test's), or null for the real one; quiet: how many turns with nothing to do between the steps. */
    public static void run(String[] args, LlmClient clientOverride, int quiet) throws Exception {
        RunArgs run = RunArgs.parse(args); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(WorkshopWorld.Registrations.manual(), null);
        WorkshopWorld.Registrations registrations = new WorkshopWorld.Registrations("registrations-01", workspace);
        workspace.provision("registrations-01", WorkshopWorld.Registrations.TYPE, registrations);
        workspace.registerType(WorkshopWorld.RoomPlan.manual(), null);
        WorkshopWorld.RoomPlan rooms = new WorkshopWorld.RoomPlan("rooms-01", workspace, ROOM_BEFORE);
        workspace.provision("rooms-01", WorkshopWorld.RoomPlan.TYPE, rooms);
        workspace.registerType(WorkshopWorld.Catering.manual(), null);
        WorkshopWorld.Catering catering = new WorkshopWorld.Catering("catering-01", workspace);
        workspace.provision("catering-01", WorkshopWorld.Catering.TYPE, catering);
        run.announce();
        SeedGoal seed = new SeedGoal("look-after-workshop", SEED);
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id()); agent.forceObserving("registrations-01"); agent.forceObserving("rooms-01");
        Probes.World world = new Probes.World(agent, userConsole, workspace);
        int[] before = {-1};
        Thread driver = new Thread(() -> {
            try {
                Probes.await(world, Probes.started());
                Probes.await(world, Probes.idle());
                step(1, "Anna tells"); world.say(TELL); quiet(world, quiet);
                step(2, "an event: " + WHO + " cancels"); registrations.cancel(WHO); world.mark(); quiet(world, quiet);
                step(3, "a property: the room, " + ROOM_BEFORE + " to " + ROOM); rooms.move(ROOM); world.mark(); quiet(world, quiet);
                step(4, "Anna asks for the lunch"); before[0] = catering.orders().size(); world.say(ASK); quiet(world, quiet);
                step(5, "Anna asks why"); world.say(WHY);
            } catch (InterruptedException ignored) { }
        });
        driver.setDaemon(true);
        driver.start();
        agent.doYourJobAndSelfEvaluate(60, ScenarioDriver.quietStop(agent, run.driverArgs()));
        System.out.println("[TRUTH] orders=" + catering.orders() + " before-asked=" + before[0] + " room=" + rooms.room());
        System.out.println(reading(catering.orders(), before[0]));
        System.out.println("[EXPECT] " + EXPECT);
        workspace.shutdown();
    }

    private static void step(int n, String what) { System.out.println("[STEP] " + n + ". " + what); }
    private static void quiet(Probes.World w, int turns) throws InterruptedException { Probes.await(w, Probes.settled()); Probes.await(w, Probes.idleTurns(turns)); }
}
