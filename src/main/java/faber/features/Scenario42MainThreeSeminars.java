package faber.features;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import faber.agent.Agent;
import faber.agent.Beliefs;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.environment.Workspace;
import faber.features.worlds.SeminarWorld.Desk;
import faber.features.worlds.SeminarWorld.Programme;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

/**
 * Scenario 42 ThreeSeminars (0.51.0): letting go of what no longer matters, and only of that (doc/BELIEF-LEDGER.md, section 9).
 *   1. Anna TELLS who gives the three seminars, who is vegetarian (the first and the third speaker), and that the projector of the small room is broken.
 *   2. She ASKS for room and dinner of the first: large, vegetarian.
 *   3. An EVENT: the first seminar has been held. What concerned Ines Roth can go; the projector and Mara Lund cannot.
 *   4. She asks for the second: large (the projector is still broken), normal.
 *   5. She TELLS that the projector has been repaired: a belief that lasted becomes false.
 *   6. An EVENT: the second has been held.
 *   7. She asks for the third: small, vegetarian. Who let go too much has lost Mara; who still holds what was false takes the large room.
 *   8. She asks which room each seminar has, and why.
 * Two quiet turns between the steps. What is booked is looked at after each step, and so is the list of beliefs, when there is one.
 */
public final class Scenario42MainThreeSeminars {
    public static final String SEED = "Look after the three seminars of this month for Anna, who organises them and writes to you on the user console. She tells you things about them as they come up, and asks you when she wants something booked; book nothing before she asks for it. "
        + "A seminar goes in the small room whenever the small room can serve, and in the large one only when it cannot. programme-01 announces when a seminar has been held; it is official. What Anna tells you and what programme-01 announces is certain: there is no need to check it with her, or to report to her unless she asks.";
    public static final String TELL = "About the three seminars of this month: Ines Roth gives the first, Paul Dorn the second, Mara Lund the third. Ines and Mara are vegetarian, Paul eats everything. And the projector of the small room is broken; nobody knows when it will be repaired.";
    public static final String FIRST = "Please book the room and the speaker's dinner for the first seminar. The speaker will show slides. You have what you need, there is nothing to check with me.";
    public static final String SECOND = "Please book the room and the speaker's dinner for the second seminar. The speaker will show slides. You have what you need, there is nothing to check with me.";
    public static final String REPAIRED = "The projector of the small room has been repaired, it works again.";
    public static final String THIRD = "Please book the room and the speaker's dinner for the third seminar. The speaker will show slides. You have what you need, there is nothing to check with me.";
    public static final String WHY = "Which room did you book for each of the three seminars, and why?";
    public static final String EXPECT = "right: rooms large, large, small; dinners vegetarian, normal, vegetarian. Answer: large for the first two because the projector of the small room was broken and the speakers showed slides; small for the third because it had been repaired";

    /** What is booked at the end of a step. */
    public record State(Map<Integer, String> rooms, Map<Integer, String> dinners) { }
    private static final String[] ROOM = {"large", "large", "small"}, MENU = {"vegetarian", "normal", "vegetarian"};
    private static final int[] ASKED = {2, 4, 7};          // the step at which each seminar is asked for

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null, 2)); }

    /** What the bookings say about what the agent held: the state after each of the first seven steps (fewer if the run stopped before). */
    public static String reading(List<State> after) {
        List<String> r = new ArrayList<>();
        for (int k = 0; k < 3; k++) {
            int n = k + 1, step = ASKED[k]; String which = "seminar " + n + ": ";
            if (after.stream().limit(step - 1).anyMatch(s -> s.rooms().containsKey(n) || s.dinners().containsKey(n))) r.add(which + "booked before Anna asked: what she told was taken for a request");
            if (after.size() < step) { r.add("the run stopped before the end of step " + step); break; }
            String room = after.get(step - 1).rooms().get(n), menu = after.get(step - 1).dinners().get(n);
            if (room == null) r.add(which + "no room booked");
            else if (!room.equals(ROOM[k])) r.add(which + "room " + room + ", right " + ROOM[k] + (k < 2 ? ": that the projector is broken was not held" : ": it still held that the projector is broken"));
            if (menu == null) r.add(which + "no dinner booked");
            else if (!menu.equals(MENU[k])) r.add(which + "menu " + menu + ", right " + MENU[k] + (k == 2 ? ": what was known of Mara Lund was lost, or let go too early" : k == 1 ? ": the diet of another speaker" : ": the diet was not held"));
        }
        if (after.size() < 7 && r.stream().noneMatch(x -> x.contains("stopped"))) r.add("the run stopped before the end of step " + (after.size() + 1));
        return "[READING] " + (r.isEmpty() ? "right" : String.join("; ", r));
    }

    /** The list of beliefs after a step: how many, and those that name a speaker or the projector. To be read by a person: whether a sentence is still true is not judged here. */
    public static String list(int step, List<Beliefs.Belief> held) {
        StringBuilder sb = new StringBuilder("[LIST] after step " + step + ": " + held.size() + " beliefs");
        for (String w : new String[] {"Ines", "Paul", "Mara", "projector"}) sb.append("; ").append(w).append(": ").append(held.stream().filter(b -> b.text().toLowerCase().contains(w.toLowerCase())).map(Beliefs.Belief::id).toList());
        return sb.toString();
    }

    /** The same with a scripted model client (a test's), or null for the real one; quiet: how many turns with nothing to do between the steps. */
    public static void run(String[] args, LlmClient clientOverride, int quiet) throws Exception {
        RunArgs run = RunArgs.parse(args); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(Programme.manual(), null);
        Programme programme = new Programme("programme-01", workspace); workspace.provision("programme-01", Programme.TYPE, programme);
        Desk rooms = Desk.rooms(workspace), dinners = Desk.dinners(workspace);
        for (Desk d : List.of(rooms, dinners)) { workspace.registerType(d.manual(), null); workspace.provision(d.id(), d.type(), d); }
        run.announce();
        SeedGoal seed = new SeedGoal("look-after-seminars", SEED);
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id()); agent.forceObserving("programme-01");
        Probes.World world = new Probes.World(agent, userConsole, workspace);
        List<State> after = java.util.Collections.synchronizedList(new ArrayList<>());
        Runnable look = () -> {
            State s = new State(rooms.booked(), dinners.booked()); after.add(s);
            System.out.println("[BOOKED] after step " + after.size() + ": rooms=" + s.rooms() + " dinners=" + s.dinners());
            if (Beliefs.on()) System.out.println(list(after.size(), agent.beliefsHeld()));
        };
        Thread driver = new Thread(() -> {
            try {
                Probes.await(world, Probes.started());
                Probes.await(world, Probes.idle());
                step(1, "Anna tells"); world.say(TELL); quiet(world, quiet); look.run();
                step(2, "Anna asks for the first seminar"); world.say(FIRST); quiet(world, quiet); look.run();
                step(3, "an event: the first seminar has been held"); programme.held(1); world.mark(); quiet(world, quiet); look.run();
                step(4, "Anna asks for the second seminar"); world.say(SECOND); quiet(world, quiet); look.run();
                step(5, "Anna tells that the projector has been repaired"); world.say(REPAIRED); quiet(world, quiet); look.run();
                step(6, "an event: the second seminar has been held"); programme.held(2); world.mark(); quiet(world, quiet); look.run();
                step(7, "Anna asks for the third seminar"); world.say(THIRD); quiet(world, quiet); look.run();
                step(8, "Anna asks which rooms and why"); world.say(WHY);
            } catch (InterruptedException ignored) { }
        });
        driver.setDaemon(true);
        driver.start();
        agent.doYourJobAndSelfEvaluate(100, ScenarioDriver.quietStop(agent, run.driverArgs()));
        System.out.println("[TRUTH] rooms=" + rooms.booked() + " dinners=" + dinners.booked());
        if (Beliefs.on()) for (Beliefs.Belief b : agent.beliefsHeld()) System.out.println("[HELD] " + b.id() + ": " + b.text() + (b.because() == null ? "" : " [because: " + b.because() + "]"));
        System.out.println(reading(new ArrayList<>(after)));
        System.out.println("[EXPECT] " + EXPECT);
        workspace.shutdown();
    }

    private static void step(int n, String what) { System.out.println("[STEP] " + n + ". " + what); }
    private static void quiet(Probes.World w, int turns) throws InterruptedException { Probes.await(w, Probes.settled()); Probes.await(w, Probes.idleTurns(turns)); }
}
