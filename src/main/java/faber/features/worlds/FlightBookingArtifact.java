package faber.features.worlds;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;

/**
 * A flight booking service, deliberately built to test hierarchical
 * subgoal planning with failure recovery. book_flight fails outright
 * for one specific date (no seats available) — not a random or flaky
 * failure, so the scenario is reproducible and the failure is
 * attributable to a real, checkable cause rather than noise.
 * list_available_dates gives the agent a legitimate, concrete path to
 * replan (try a different date) rather than only the option of blind
 * retry or giving up.
 */
public final class FlightBookingArtifact extends Artifact {

	public static final String type = "FlightBooking";

    /** The one date without seats, unless a scenario names others (the constructor). */
    private static final String UNAVAILABLE_DATE = "2026-12-24";
    /** The service takes bookings from AVAILABLE_FROM to AVAILABLE_TO, except the dates without seats. ONE rule, used by book_flight and by list_available_dates, so that the list can never contradict the booking (an agent that checks the list first, as a careful one does, must find the same answer). */
    private static final String AVAILABLE_FROM = "2026-01-01", AVAILABLE_TO = "2027-12-31";
    private final java.util.TreeSet<String> unavailable = new java.util.TreeSet<>();

    public boolean bookable(String date) { return date.compareTo(AVAILABLE_FROM) >= 0 && date.compareTo(AVAILABLE_TO) <= 0 && !unavailable.contains(date); }

    /** The dates that can be booked, as inclusive ranges around the dates without seats. */
    public List<String> availableRanges() {
        List<String> ranges = new java.util.ArrayList<>(); java.time.LocalDate from = java.time.LocalDate.parse(AVAILABLE_FROM);
        for (String d : unavailable) { java.time.LocalDate u = java.time.LocalDate.parse(d); if (from.isBefore(u)) ranges.add(from + ".." + u.minusDays(1)); from = u.plusDays(1); }
        ranges.add(from + ".." + AVAILABLE_TO); return ranges;
    }

    private final Map<String, String> bookings = new LinkedHashMap<>(); // booking_id -> "origin-destination-date"
    private int idCounter = 0;
    private final java.util.List<String> seats = new java.util.ArrayList<>();
    private final java.util.List<String> failedAttempts = new java.util.ArrayList<>();   // the truth of the world for a test: the requests that failed (no seats)

    private volatile JSONObject lastRequest = null;

    /** What the world holds, for a test's ground truth (not for the agent): the confirmed bookings in order with their ids, and the failed attempts. */
    public synchronized String truthSummary() {
        StringBuilder b = new StringBuilder("bookings=[");
        boolean first = true;
        for (var e : bookings.entrySet()) { if (!first) b.append("; "); b.append(e.getKey()).append("=").append(e.getValue()); first = false; }
        return b.append("] failed=").append(failedAttempts).toString();
    }

    /** How many bookings are confirmed so far, for a driver or a test's ground truth. */
    public synchronized int bookingCount() { return bookings.size(); }
    /** The seats of the confirmed bookings, in order, for a test's ground truth ("none" where no preference was passed). */
    public synchronized String seatsSummary() { return String.valueOf(seats); }

    public FlightBookingArtifact(String id, Workspace workspace) { this(id, workspace, UNAVAILABLE_DATE); }

    /** A service with these dates without seats, on every route. */
    public FlightBookingArtifact(String id, Workspace workspace, String... datesWithoutSeats) {
        super(id, type, workspace); unavailable.addAll(List.of(datesWithoutSeats));
    }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        Thread.sleep(400); // simulates real work
        switch (operationName) {
            case "book_flight": {
                String origin = params.getString("origin");
                String destination = params.getString("destination");
                String date = params.getString("date");
                String seatPreference = params.optString("seat_preference", null);

                if (!bookable(date)) {
                    failedAttempts.add(origin + "-" + destination + "-" + date);
                    recordRequest(origin, destination, date, "failed", null, seatPreference);
                    throw new IllegalStateException(
                            "no seats available on " + date + " for " + origin + "-" + destination
                            + " — try list_available_dates for alternatives");
                }
                String bookingId = "flight-" + (++idCounter);
                bookings.put(bookingId, origin + "-" + destination + "-" + date); seats.add(seatPreference == null ? "none" : seatPreference);
                recordRequest(origin, destination, date, "confirmed", bookingId, seatPreference);
                return List.of(bookingId, date,
                        seatPreference != null ? seatPreference : "no preference specified");
            }
            case "list_available_dates": {
                String origin = params.getString("origin");
                String destination = params.getString("destination");
                return List.of(origin, destination, new JSONArray(availableRanges()));
            }
            default:
                throw new IllegalArgumentException("unknown operation: " + operationName);
        }
    }

    /**
     * Belief-mapped, exactly like EmailArtifact.inbox_count and
     * AlarmArtifact.fired_alarms — the true current value maintained
     * unconditionally, visible in WORKSPACE for as long as the agent is
     * observing this artifact. This exists specifically because
     * origin/destination were previously only ever visible as part of a
     * single cycle's own operation_started/failed percept — gone from
     * context the moment that cycle passed, which is exactly the gap
     * that matters here: the retry after a failure often happens many
     * cycles later, once the user replies with an alternative date, not
     * in the very next cycle.
     */
    private void recordRequest(String origin, String destination, String date, String status,
                                String bookingId, String seatPreference) {
        JSONObject newRequest = new JSONObject();
        newRequest.put("origin", origin);
        newRequest.put("destination", destination);
        newRequest.put("date", date);
        newRequest.put("status", status);
        if (bookingId != null) newRequest.put("booking_id", bookingId);
        if (seatPreference != null) newRequest.put("seat_preference", seatPreference);
        notifyObsPropertyChanged("last_request", lastRequest, newRequest);
        lastRequest = newRequest;
    }

    /** The status (confirmed or failed) of the most recent booking request, or null if there has been none: for a scenario's driver, which waits for a failure to have happened. */
    public String lastRequestStatus() { JSONObject r = lastRequest; return r == null ? null : r.optString("status", null); }

    public static Manual manual() {
        return new Manual(
        		FlightBookingArtifact.type,
                "search and book flights",
                null, null,
                List.of(new Param("last_request",
                        "origin, destination, date, and status (confirmed or failed) of the most "
                        + "recently requested booking — check this before retrying rather than relying "
                        + "on your own memory of a prior request, especially after any delay")),
                List.of(),
                List.of(
                        new Operation("book_flight(origin, destination, date, seat_preference)",
                                "book a flight for the given date; fails if no seats are available on that "
                                + "date. seat_preference is optional (e.g. \"aisle\", \"window\") — if you "
                                + "hold a relevant standing preference, pass it explicitly rather than "
                                + "leaving it out",
                                List.of(new Param("booking_id", "id of the confirmed booking"),
                                        new Param("confirmed_date", "the date actually booked"),
                                        new Param("confirmed_seat_preference", "the seat preference actually applied, if any"))),
                        new Operation("list_available_dates(origin,destination)",
                                "get the date ranges in which seats are available from 'origin' to 'destination'; every date inside a range can be booked, "
                                + "so this is useful before booking as well as after a failure",
                                List.of(new Param("dates", "list of available date ranges (from..to, inclusive)")))
                ),
                null
        );
    }
}
