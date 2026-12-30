package faber.features.worlds;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.json.JSONObject;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;

/** The world of scenario 42: seminars that take place one after the other. The programme announces that one has been held; two services take one booking for each seminar. None of them shows anything: what is known of the speakers and of the rooms is what Anna says. */
public final class SeminarWorld {
    private SeminarWorld() { }

    /** Announces that a seminar has been held. A signal, seen once. */
    public static final class Programme extends Artifact {
        public static final String TYPE = "Programme";
        public Programme(String id, Workspace w) { super(id, TYPE, w); }
        /** The world's side: seminar n is over. */
        public void held(int n) { emitSignal("seminar_held", List.of(String.valueOf(n))); }
        @Override protected List<Object> doOperation(String op, JSONObject p) { throw new IllegalArgumentException("unknown operation: " + op); }
        public static Manual manual() {
            return new Manual(TYPE, "announce that a seminar of the month has been held", null, null, List.of(),
                List.of(new Manual.Signal("seminar_held", "a seminar has been held and is over, its dinner included", List.of(new Param("seminar", "the number of the seminar: 1, 2 or 3")))), List.of(), "each seminar is announced once");
        }
    }

    /** Takes one booking for each seminar, with one more value; a second booking for the same seminar is refused, and the reason is said. */
    public static final class Desk extends Artifact {
        private final String function, operation, param, says, id; private final List<String> values;
        private final Map<Integer, String> booked = new TreeMap<>();
        private Desk(String artifact, String type, Workspace w, String function, String operation, String param, List<String> values, String says, String id) {
            super(artifact, type, w); this.function = function; this.operation = operation; this.param = param; this.values = values; this.says = says; this.id = id;
        }
        public static Desk rooms(Workspace w) { return new Desk("rooms-01", "RoomDesk", w, "book the room of a seminar", "book_room", "room", List.of("small", "large"), "book the room of a seminar: seminar is its number, room is small or large; each of the two rooms has a projector", "room"); }
        public static Desk dinners(Workspace w) { return new Desk("restaurant-01", "Restaurant", w, "book the dinner for the speaker of a seminar", "book_dinner", "menu", List.of("vegetarian", "normal"), "book the dinner for the speaker of a seminar: seminar is its number, menu is vegetarian or normal", "dinner"); }
        /** What is booked: seminar to value. */
        public synchronized Map<Integer, String> booked() { return new TreeMap<>(booked); }
        @Override protected List<Object> doOperation(String op, JSONObject p) throws Exception {
            Thread.sleep(400);          // simulates real work
            if (!op.equals(operation)) throw new IllegalArgumentException("unknown operation: " + op);
            int n = Integer.parseInt(String.valueOf(p.get("seminar")).strip()); String v = p.getString(param).strip().toLowerCase();
            if (n < 1 || n > 3) throw new IllegalArgumentException("there is no seminar " + n + ": the seminars are 1, 2 and 3");
            if (!values.contains(v)) throw new IllegalArgumentException(param + " is " + String.join(" or ", values) + ", not " + v);
            synchronized (this) {
                if (booked.containsKey(n)) throw new IllegalStateException("already booked for seminar " + n + ": " + booked.get(n));
                booked.put(n, v); return List.of(id + "-" + n);
            }
        }
        public Manual manual() {
            return new Manual(type(), function, null, null, List.of(), List.of(), List.of(new Operation(operation + "(seminar, " + param + ")", says, List.of(new Param("booking_id", "id of the confirmed booking")))), "one booking for each seminar");
        }
    }
}
