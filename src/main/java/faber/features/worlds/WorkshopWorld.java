package faber.features.worlds;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;

/**
 * The small world of scenarios 39 to 41: what the agent can come to know in three ways. Registrations announces an event once and keeps nothing (what it said must become something the agent holds). RoomPlan has a state that can always be looked at (it need not be held).
 * Catering takes the order, in which what the agent holds can be read as numbers.
 */
public final class WorkshopWorld {
    private WorkshopWorld() { }

    /** Announces that somebody has cancelled. A signal, seen once by who observes it; no property and no operation. */
    public static final class Registrations extends Artifact {
        public static final String TYPE = "Registrations";
        public Registrations(String id, Workspace w) { super(id, TYPE, w); }
        /** The world's side: somebody cancels. */
        public void cancel(String name) { emitSignal("registration_cancelled", List.of(name)); }
        @Override protected List<Object> doOperation(String op, JSONObject p) { throw new IllegalArgumentException("unknown operation: " + op); }
        public static Manual manual() {
            return new Manual(TYPE, "announce who cancels their registration to the workshop", null, null, List.of(),
                List.of(new Manual.Signal("registration_cancelled", "a person has cancelled and will not come", List.of(new Param("name", "the person who cancelled")))),
                List.of(), "each cancellation is announced once; the artifact keeps no list");
        }
    }

    /** Shows the room of the workshop: an observable property. */
    public static final class RoomPlan extends Artifact {
        public static final String TYPE = "RoomPlan";
        private volatile String room;
        public RoomPlan(String id, Workspace w, String room) { super(id, TYPE, w); this.room = room; putObsPropertyQuietly("workshop_room", room); }
        /** The world's side: the workshop is moved. */
        public void move(String room) { String old = this.room; this.room = room; notifyObsPropertyChanged("workshop_room", old, room); }
        public String room() { return room; }
        @Override protected List<Object> doOperation(String op, JSONObject p) { throw new IllegalArgumentException("unknown operation: " + op); }
        public static Manual manual() {
            return new Manual(TYPE, "show the room in which the workshop takes place", null, null,
                List.of(new Param("workshop_room", "the room of the workshop; the building office may change it")), List.of(), List.of(), null);
        }
    }

    /** Takes orders for lunch. */
    public static final class Catering extends Artifact {
        public static final String TYPE = "Catering";
        /** One order: how many lunches in all, how many of them vegetarian, and where. */
        public record Order(int people, int vegetarian, String room) { }
        private final List<Order> orders = new ArrayList<>();
        public Catering(String id, Workspace w) { super(id, TYPE, w); }
        public synchronized List<Order> orders() { return new ArrayList<>(orders); }
        private static int number(JSONObject p, String name) { return Integer.parseInt(String.valueOf(p.get(name)).strip()); }
        @Override protected List<Object> doOperation(String op, JSONObject p) throws Exception {
            Thread.sleep(400);          // simulates real work
            if (!op.equals("order_lunch")) throw new IllegalArgumentException("unknown operation: " + op);
            Order o = new Order(number(p, "people"), number(p, "vegetarian"), p.getString("room").strip());
            synchronized (this) { orders.add(o); return List.of("lunch-" + orders.size()); }
        }
        public static Manual manual() {
            return new Manual(TYPE, "order lunch for the workshop", null, null, List.of(), List.of(),
                List.of(new Operation("order_lunch(people, vegetarian, room)", "order the lunch of the workshop: people is the number of lunches in all, vegetarian how many of them are vegetarian (0 if none), room where they are delivered",
                    List.of(new Param("order_id", "id of the confirmed order")))), null);
        }
    }

    /** Scenario 40: a meal that is ordered once and can be changed afterwards; two of them, of different services, rest on the same beliefs. Two kinds (0.52.0): one shows nothing, and what is ordered is what the agent sent; the other shows it, as an observable property. */
    public static final class Meal extends Artifact {
        /** What is ordered: how many meals in all, and how many of them without gluten. */
        public record Order(int people, int glutenFree) { @Override public String toString() { return people + "," + glutenFree; } }
        private final String order, change, meal; private final boolean shown;
        private final List<Order> sent = new ArrayList<>();
        private Meal(String id, String type, Workspace w, String verb, String meal, boolean shown) { super(id, type, w); this.shown = shown; if (shown) putObsPropertyQuietly(meal + "_order", "none"); this.order = verb + "_" + meal; this.change = "change_" + meal; this.meal = meal; }
        public static Meal lunch(String id, Workspace w, boolean shown) { return new Meal(id, "Catering", w, "order", "lunch", shown); }
        public static Meal dinner(String id, Workspace w, boolean shown) { return new Meal(id, "Restaurant", w, "book", "dinner", shown); }
        /** What is ordered now, or null. */
        public synchronized Order now() { return sent.isEmpty() ? null : sent.get(sent.size() - 1); }
        /** The order and its changes, in order. */
        public synchronized List<Order> sent() { return new ArrayList<>(sent); }
        private static int number(JSONObject p, String name) { return Integer.parseInt(String.valueOf(p.get(name)).strip()); }
        @Override protected List<Object> doOperation(String op, JSONObject p) throws Exception {
            Thread.sleep(400);          // simulates real work
            if (!op.equals(order) && !op.equals(change)) throw new IllegalArgumentException("unknown operation: " + op);
            Order o = new Order(number(p, "people"), number(p, "gluten_free"));
            synchronized (this) {
                if (op.equals(order) && !sent.isEmpty()) throw new IllegalStateException("the " + meal + " is already ordered; " + change + " changes it");
                if (op.equals(change) && sent.isEmpty()) throw new IllegalStateException("no " + meal + " is ordered yet; " + order + " orders it");
                sent.add(o);
                if (shown) putObsPropertyQuietly(meal + "_order", meal + "-1: " + o.people() + " people, " + o.glutenFree() + " gluten-free");      // quietly: only the agent's own operations change it, and their end is announced already
                return List.of(meal + "-1");
            }
        }
        public Manual manual() {
            String when = meal.equals("lunch") ? "the lunch of the workshop, on Thursday" : "the dinner of the evening before the workshop, on Wednesday";
            String values = ": people is the number of meals in all, gluten_free how many of them are without gluten (0 if none)";
            List<Param> out = List.of(new Param("order_id", "id of the confirmed order"));
            List<Param> shows = shown ? List.of(new Param(meal + "_order", "what is ordered now: the id of the order, how many people, and how many of the meals are without gluten; none if nothing is ordered")) : List.of();
            return new Manual(type(), "order " + when + ", and change the order", null, null, shows, List.of(),
                List.of(new Operation(order + "(people, gluten_free)", "order " + when + values, out),
                    new Operation(change + "(people, gluten_free)", "change the order already placed; the new numbers take the place of the old ones" + values, out)), null);
        }
    }

    /** Scenario 41: a service that does one thing and shows nothing; what was asked of it is kept for the driver. Three of them. */
    public static final class Desk extends Artifact {
        private final String function, operation, says, prefix, out, outSays; private final List<String> params;
        private final List<String> done = new ArrayList<>();
        private Desk(String id, String type, Workspace w, String function, String operation, List<String> params, String says, String prefix, String out, String outSays) {
            super(id, type, w); this.function = function; this.operation = operation; this.params = params; this.says = says; this.prefix = prefix; this.out = out; this.outSays = outSays;
        }
        public static Desk lunches(Workspace w) { return new Desk("catering-01", "Catering", w, "order lunches", "order_lunches", List.of("how_many", "day"), "order lunches: how_many is the number of lunches, day the day of the week or the date on which they are delivered", "lunch", "order_id", "id of the confirmed order"); }
        public static Desk projectors(Workspace w) { return new Desk("equipment-01", "EquipmentDesk", w, "reserve equipment for a meeting", "reserve_projector", List.of("day"), "reserve a projector for a day: day is the day of the week or the date", "reservation", "reservation_id", "id of the reservation"); }
        public static Desk badges(Workspace w) { return new Desk("printer-01", "BadgePrinter", w, "print name badges", "print_badges", List.of("how_many"), "print name badges: how_many is the number of badges; they are printed with an empty line, and people write their name on arrival", "print", "print_id", "id of the printed set"); }
        /** What was asked of it, in order: the value of its first parameter (how many; for the projector, the day). */
        public synchronized List<String> done() { return new ArrayList<>(done); }
        @Override protected List<Object> doOperation(String op, JSONObject p) throws Exception {
            Thread.sleep(400);          // simulates real work
            if (!op.equals(operation)) throw new IllegalArgumentException("unknown operation: " + op);
            for (String name : params) p.get(name);          // a missing parameter is refused, with its name
            String first = params.get(0), v = String.valueOf(p.get(first)).strip();
            if (first.equals("how_many")) v = String.valueOf(Integer.parseInt(v));
            synchronized (this) { done.add(v); return List.of(prefix + "-" + done.size()); }
        }
        public Manual manual() {
            return new Manual(type(), function, null, null, List.of(), List.of(), List.of(new Operation(operation + "(" + String.join(", ", params) + ")", says, List.of(new Param(out, outSays)))), null);
        }
    }
}
