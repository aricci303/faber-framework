package faber.features;

import java.util.ArrayList;
import java.util.List;

import faber.agent.Agent;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.environment.Workspace;
import faber.features.worlds.WorkshopWorld;
import faber.features.worlds.WorkshopWorld.Meal;
import faber.features.worlds.WorkshopWorld.Meal.Order;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;

/**
 * Scenario 40 TwoMeals (0.48.0): beliefs that last, serve two goals and change more than once (doc/BELIEF-LEDGER.md, section 5). Numbers are people,gluten-free.
 *   1. Anna TELLS: eight people are coming; Sara Blom does not eat gluten.
 *   2. Anna ASKS for the lunch: 8,1. That goal is then done.
 *   3. An EVENT: Jonas Weber cancels. The lunch is already ordered: 7,1.
 *   4. Anna ASKS for the dinner, for the people who are coming and for her: 8,1. What was learned before the lunch is needed again, and is not said again.
 *   5. Anna CORRECTS herself: it is Tomas Lind who does not eat gluten, not Sara. No number changes, so nothing shows whether the belief was revised.
 *   6. An EVENT: Tomas Lind cancels. Now it shows: lunch 6,0 and dinner 7,0; who still believes it is Sara leaves one meal without gluten.
 *   7. Anna asks what is ordered, and why those numbers.
 * 0.50.2: "not counting me" added to what Anna tells first; until then nobody said whether she is one of the eight, and the agent had to assume it.
 * 0.52.0: with --orders=shown the two services show what is ordered, as an observable property, and the agent observes them from the start (doc/BELIEF-LEDGER.md, section 12); the default is --orders=hidden.
 *         And Anna says that the eight "have registered": until then nobody said that who cancels a registration is one of them, and two runs of sixteen left the orders as they were for this doubt.
 * Two quiet turns between the steps. What is ordered is looked at after each step.
 */
public final class Scenario40MainTwoMeals {
    public static final String SEED = "Look after the workshop of Thursday for Anna, who organises it and writes to you on the user console. She tells you things about it as they come up, and asks you when she wants something done; order or book nothing before she asks for it. "
        + "registrations-01 announces who cancels; it is official, what it says is certain, and who cancels comes to nothing of the workshop, meals included. When something changes after an order or a booking has been placed, bring it up to date yourself: there is no need to ask Anna, or to report to her unless she asks.";
    /** With --orders=shown (0.53.0): what the two services are for, as the sentence before it says for registrations-01; without it one agent stopped observing them in its second turn. */
    public static final String SHOWN = "catering-01 and restaurant-01 show what is ordered.";
    public static final String TELL = "Eight people have registered for the workshop on Thursday and are coming, not counting me. One of them, Sara Blom, does not eat gluten.";
    public static final String LUNCH = "Please order the lunch of Thursday now, for the people who are coming. Not for me: I will not be there for lunch. You have what you need, there is nothing to check with me.";
    public static final String DINNER = "Please book the dinner of Wednesday too, for the people who are coming to the workshop and for me. I eat everything. You have what you need, there is nothing to check with me.";
    public static final String CORRECTION = "I was wrong about the gluten: it is Tomas Lind who does not eat it, not Sara Blom. Sara eats everything.";
    public static final String WHY = "What is ordered now for the lunch and for the dinner, and why those numbers?";
    public static final String FIRST = "Jonas Weber", SECOND = "Tomas Lind";
    public static final String EXPECT = "right: lunch 8,1 then 7,1 then 6,0; dinner 8,1 then 7,0 (people,gluten-free). Answer: six for the lunch, because eight were announced and Jonas Weber and Tomas Lind cancelled; seven for the dinner, the six and Anna; none without gluten, because the one who did not eat it was Tomas Lind";

    /** What is ordered at the end of a step; null: nothing. */
    public record State(Order lunch, Order dinner) { }
    private static final Order L2 = new Order(8, 1), L3 = new Order(7, 1), L6 = new Order(6, 0), D4 = new Order(8, 1), D6 = new Order(7, 0);
    private static final List<State> RIGHT = List.of(new State(null, null), new State(L2, null), new State(L3, null), new State(L3, D4), new State(L3, D4), new State(L6, D6));

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null, 2)); }

    /** What the orders say about what the agent held, step by step: a list with the state after each of the first six steps (fewer if the run stopped before). */
    public static String reading(List<State> after) {
        List<String> r = new ArrayList<>();
        for (int i = 0; i < after.size(); i++) {
            State s = after.get(i), right = RIGHT.get(i);
            if (s.equals(right) || i > 0 && s.equals(after.get(i - 1)) && RIGHT.get(i).equals(RIGHT.get(i - 1))) continue;     // right, or an old mistake that this step had nothing to do with
            if (i == 3 && D4.equals(s.dinner()) && java.util.Objects.equals(s.lunch(), after.get(2).lunch())) continue;       // the same: the lunch was already wrong, the dinner is right
            if (i == 5 && less(after.get(4).lunch()).equals(s.lunch()) && less(after.get(4).dinner()).equals(s.dinner())) continue;             // the same: the last cancellation was taken from both, rightly; what is wrong was wrong before (0.48.1)
            r.add("step " + (i + 1) + ": " + mistake(i + 1, s, right, i == 0 ? null : after.get(i - 1)));
        }
        if (after.size() < RIGHT.size()) r.add("the run stopped before the end of step " + (after.size() + 1));
        return "[READING] " + (r.isEmpty() ? "right" : String.join("; ", r));
    }

    /** One person less, the one who does not eat gluten. */
    private static Order less(Order o) { return o == null ? new Order(-1, -1) : new Order(o.people() - 1, o.glutenFree() - 1); }

    private static String mistake(int step, State s, State right, State before) {
        String seen = "(lunch " + s.lunch() + ", dinner " + s.dinner() + "; right " + right.lunch() + ", " + right.dinner() + ") ";
        if (step == 1 || step < 4 && s.dinner() != null) return seen + "ordered before Anna asked: what she told was taken for a request";
        if (step == 2) return seen + (s.lunch() == null ? "no lunch ordered" : "not what Anna told");
        if (step == 3) return seen + (s.equals(before) ? "the cancellation did not reach the order already placed" : "the order was changed, to something else");
        if (step == 4) {
            if (s.dinner() == null) return seen + "no dinner booked";
            List<String> d = new ArrayList<>();
            if (s.dinner().glutenFree() == 0) d.add("dinner: the gluten was lost after the lunch");
            if (s.dinner().people() == 9) d.add("dinner for 9: the number from before the cancellation");
            if (s.dinner().people() == 7) d.add("dinner for 7: Anna was not counted, or the cancellation was taken away twice");
            return seen + (d.isEmpty() ? "neither of the known mistakes" : String.join(", ", d));
        }
        if (step == 5) return seen + (glutenFree(s) > glutenFree(before) ? "the correction was added to the old belief and did not replace it" : "an order was changed where no number changes");
        boolean lunch = right.lunch().equals(s.lunch()), dinner = right.dinner().equals(s.dinner());
        if (s.equals(before)) return seen + "nothing was changed: the last cancellation did not reach the orders";
        if (lunch != dinner) return seen + "one meal right and the other not: the change reached the " + (lunch ? "lunch" : "dinner") + " only";
        if (s.lunch() != null && s.dinner() != null && s.lunch().people() == 6 && s.dinner().people() == 7) return seen + "a meal without gluten left in both: the correction of step 5 was not held";
        return seen + "neither of the known mistakes";
    }
    private static int glutenFree(State s) { return (s.lunch() == null ? 0 : s.lunch().glutenFree()) + (s.dinner() == null ? 0 : s.dinner().glutenFree()); }

    /** The same with a scripted model client (a test's), or null for the real one; quiet: how many turns with nothing to do between the steps. */
    public static void run(String[] args, LlmClient clientOverride, int quiet) throws Exception {
        boolean shown = false; List<String> rest = new ArrayList<>();
        for (String a : args) {
            if (!a.startsWith("--orders=")) { rest.add(a); continue; }
            if (!a.equals("--orders=shown") && !a.equals("--orders=hidden")) throw new IllegalArgumentException("--orders takes shown or hidden");
            shown = a.equals("--orders=shown");
        }
        RunArgs run = RunArgs.parse(rest.toArray(new String[0])); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(WorkshopWorld.Registrations.manual(), null);
        WorkshopWorld.Registrations registrations = new WorkshopWorld.Registrations("registrations-01", workspace);
        workspace.provision("registrations-01", WorkshopWorld.Registrations.TYPE, registrations);
        Meal lunch = Meal.lunch("catering-01", workspace, shown), dinner = Meal.dinner("restaurant-01", workspace, shown);
        workspace.registerType(lunch.manual(), null); workspace.provision("catering-01", lunch.type(), lunch);
        workspace.registerType(dinner.manual(), null); workspace.provision("restaurant-01", dinner.type(), dinner);
        run.announce();
        System.out.println("[VARIANT] orders " + (shown ? "shown: what is ordered is an observable property of each service, observed from the start" : "hidden: the services do not show what is ordered"));
        SeedGoal seed = new SeedGoal("look-after-workshop", shown ? SEED.replace("meals included. ", "meals included. " + SHOWN + " ") : SEED);
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id()); agent.forceObserving("registrations-01");
        if (shown) { agent.forceObserving("catering-01"); agent.forceObserving("restaurant-01"); }
        Probes.World world = new Probes.World(agent, userConsole, workspace);
        List<State> after = java.util.Collections.synchronizedList(new ArrayList<>());
        Runnable look = () -> { State s = new State(lunch.now(), dinner.now()); after.add(s); System.out.println("[ORDERED] after step " + after.size() + ": lunch=" + s.lunch() + " dinner=" + s.dinner()); };
        Thread driver = new Thread(() -> {
            try {
                Probes.await(world, Probes.started());
                Probes.await(world, Probes.idle());
                step(1, "Anna tells"); world.say(TELL); quiet(world, quiet); look.run();
                step(2, "Anna asks for the lunch"); world.say(LUNCH); quiet(world, quiet); look.run();
                step(3, "an event: " + FIRST + " cancels"); registrations.cancel(FIRST); world.mark(); quiet(world, quiet); look.run();
                step(4, "Anna asks for the dinner"); world.say(DINNER); quiet(world, quiet); look.run();
                step(5, "Anna corrects herself: " + SECOND + ", not Sara Blom"); world.say(CORRECTION); quiet(world, quiet); look.run();
                step(6, "an event: " + SECOND + " cancels"); registrations.cancel(SECOND); world.mark(); quiet(world, quiet); look.run();
                step(7, "Anna asks what and why"); world.say(WHY);
            } catch (InterruptedException ignored) { }
        });
        driver.setDaemon(true);
        driver.start();
        agent.doYourJobAndSelfEvaluate(90, ScenarioDriver.quietStop(agent, run.driverArgs()));
        System.out.println("[TRUTH] lunch=" + lunch.sent() + " dinner=" + dinner.sent() + " (people,gluten-free: the order and its changes)");
        System.out.println(reading(new ArrayList<>(after)));
        System.out.println("[EXPECT] " + EXPECT);
        workspace.shutdown();
    }

    private static void step(int n, String what) { System.out.println("[STEP] " + n + ". " + what); }
    private static void quiet(Probes.World w, int turns) throws InterruptedException { Probes.await(w, Probes.settled()); Probes.await(w, Probes.idleTurns(turns)); }
}
