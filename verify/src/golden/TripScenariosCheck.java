package golden;

import faber.features.Scenario10Main;
import faber.features.Scenario11Main;
import faber.features.worlds.FlightBookingArtifact;
import faber.features.worlds.HotelBookingArtifact;
import org.json.JSONObject;

/** Scenarios 10 and 11 (0.43.1): the request has one right answer, and it is the one printed as [EXPECT]: carried out literally in the world of the scenario it gives exactly those bookings. */
public final class TripScenariosCheck {
    private static int bad = 0;
    private static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    private static Object call(faber.environment.Artifact a, String op, JSONObject p) throws Exception {
        var m = a.getClass().getDeclaredMethod("doOperation", String.class, JSONObject.class); m.setAccessible(true);
        try { return m.invoke(a, op, p); } catch (java.lang.reflect.InvocationTargetException x) { throw (Exception) x.getCause(); }
    }
    /** What the request says: the date asked for, or the first available one after it. Returns the date booked. */
    private static String book(FlightBookingArtifact f, String from, String to, String date) throws Exception {
        for (java.time.LocalDate d = java.time.LocalDate.parse(date); ; d = d.plusDays(1)) {
            try { call(f, "book_flight", new JSONObject().put("origin", from).put("destination", to).put("date", d.toString()).put("seat_preference", "aisle")); return d.toString(); }
            catch (IllegalStateException noSeats) { ck(!f.bookable(d.toString()), "a refusal on a date that the list offers: " + d); }
        }
    }
    private static void trip(String n, String request, String expect, FlightBookingArtifact f, String[] dates) throws Exception {
        for (String d : dates) ck(request.contains("December " + Integer.parseInt(d.substring(8)) + "th, 2026"), n + " asks for " + d);
        ck(!request.contains("earliest") && request.contains("the first available date after it") && request.contains("without checking back with me first"), n + ": the rebooking has a reference (SP-A13)");
        HotelBookingArtifact h = new HotelBookingArtifact("hotel-01", null);
        String a = book(f, "Bologna", "Berlin", dates[0]), b = book(f, "Berlin", "Munich", dates[1]); book(f, "Munich", "Bologna", dates[2]);
        ck(a.compareTo(b) < 0 && b.compareTo(dates[2]) < 0, n + ": the trip is coherent once the flights have moved: " + a + ", " + b + ", " + dates[2]);
        call(h, "book_hotel", new JSONObject().put("destination", "Berlin").put("check_in", a).put("check_out", b));
        for (String x : f.truthSummary().replaceAll("^bookings=\\[|\\] failed=.*$", "").split("; ")) ck(expect.contains(x), n + ": [EXPECT] has " + x);
        ck(expect.contains("hotel-1=Berlin " + a + " to " + b) && h.truthSummary().equals("hotels={hotel-1=Berlin " + a + " to " + b + "}") && expect.contains("seats " + f.seatsSummary()), n + ": the hotel and the seats: " + h.truthSummary() + " " + f.seatsSummary());
    }
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("legacy")) {
            ck(Scenario10Main.request().contains("earliest one") && Scenario11Main.request().contains("earliest one"), "v0.23 keeps the requests of the research recordings");
        } else {
            FlightBookingArtifact one = new FlightBookingArtifact("flight-01", null), two = new FlightBookingArtifact("flight-01", null, "2026-12-24", "2026-12-27");
            ck(one.availableRanges().equals(java.util.List.of("2026-01-01..2026-12-23", "2026-12-25..2027-12-31")), "the ranges with one date without seats are as before: " + one.availableRanges());
            ck(two.availableRanges().equals(java.util.List.of("2026-01-01..2026-12-23", "2026-12-25..2026-12-26", "2026-12-28..2027-12-31")), "with two: " + two.availableRanges());
            trip("scenario 10", Scenario10Main.request(), Scenario10Main.EXPECT, one, new String[] {"2026-12-20", "2026-12-24", "2026-12-27"});
            trip("scenario 11", Scenario11Main.request(), Scenario11Main.EXPECT, two, new String[] {"2026-12-24", "2026-12-27", "2026-12-30"});
            ck(Scenario11Main.request().contains("the hotel dates follow it"), "scenario 11 says that the hotel follows the flights (SP-A10)");
        }
        System.out.println(bad == 0 ? "trip-scenarios: OK" : "trip-scenarios: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
