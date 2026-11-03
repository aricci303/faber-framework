package scenarios;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The logic of the deliberation scenarios' world, with no artifact and no threads, so that it can be tested offline: candidate options with four attributes that are revealed ONE AT A TIME (inspect), a
 * hidden utility that scores a final choice, options that can be withdrawn, and the bookkeeping the scorers need (inspections, duplicates, regret).
 *
 * The utility is the weighted sum of the four attributes, each scaled 0 to 1 across ALL the options (the best option on a criterion scores 1, the worst 0): price 40%, distance 30%, noise 20%, rating 10%. The user's
 * request states those weights, so the optimum is well defined and the agent can find it. REGRET is the utility of the best option still AVAILABLE when the choice is made, minus the utility of the one chosen.
 *
 * The data sets are fixed, not random, so that every model meets the same world. Their properties are checked by the suite: the six-option set has a decoy (the cheapest option, which is not the best overall), a clear best
 * (a margin over the second) and, once the best is withdrawn, a different clear best; the trivial set has an option that dominates; the large set has several good options (a good-enough choice is easy, a perfect one is not necessary).
 */
public final class OptionBoardModel {

    public static final double W_PRICE = 0.4, W_DISTANCE = 0.3, W_NOISE = 0.2, W_RATING = 0.1;

    /** price in euros per hour (lower is better), distance in km (lower), noise 1 quiet to 10 loud (lower), rating 1 to 10 (higher). */
    public record Option(String id, double price, double distance, double noise, double rating) {}

    public record Choice(String id, double utility, double bestUtility, double regret) {}

    private final List<Option> options;
    private final Map<String, Integer> inspections = new LinkedHashMap<>();
    private final Set<String> withdrawn = new LinkedHashSet<>();
    private final double pMin, pMax, dMin, dMax, nMin, nMax, rMin, rMax;
    private final Set<String> infeasible;          // rooms that break a hard constraint (the thinking scenarios: capacity): never chosen well, and left out of the scale
    private int total = 0, duplicates = 0;
    private Choice chosen = null;

    public OptionBoardModel(List<Option> options) { this(options, Set.of()); }

    /** @param infeasible the ids of the options that break a hard constraint: their utility is 0 (a violation), and each criterion is scaled across the FEASIBLE options only. */
    public OptionBoardModel(List<Option> options, Set<String> infeasible) {
        this.options = List.copyOf(options); this.infeasible = Set.copyOf(infeasible);
        List<Option> pop = options.stream().filter(o -> !infeasible.contains(o.id())).toList();
        pMin = pop.stream().mapToDouble(Option::price).min().orElse(0); pMax = pop.stream().mapToDouble(Option::price).max().orElse(1);
        dMin = pop.stream().mapToDouble(Option::distance).min().orElse(0); dMax = pop.stream().mapToDouble(Option::distance).max().orElse(1);
        nMin = pop.stream().mapToDouble(Option::noise).min().orElse(0); nMax = pop.stream().mapToDouble(Option::noise).max().orElse(1);
        rMin = pop.stream().mapToDouble(Option::rating).min().orElse(0); rMax = pop.stream().mapToDouble(Option::rating).max().orElse(1);
    }

    // ---- the pure-thinking data set (T5, T6): the attributes are in the request, with a capacity constraint
    public record Room(Option option, int capacity) {}
    public static final int THINKING_MIN_CAPACITY = 30;

    /** Twelve rooms with a capacity. Three cannot hold the 30 people (G, I, K) and K, which holds 15, would be the best of all if the constraint were forgotten (the trap). Among the nine that fit, B is the best (0.719; D second, 0.635). */
    public static List<Room> thinkingRooms() {
        return List.of(new Room(new Option("A", 25, 5.5, 3, 6), 40), new Room(new Option("B", 36, 1.2, 4, 8), 35), new Room(new Option("C", 22, 4.8, 8, 5), 50), new Room(new Option("D", 55, 0.8, 2, 9), 30),
                new Room(new Option("E", 35, 3.0, 6, 7), 45), new Room(new Option("F", 60, 2.0, 5, 9), 60), new Room(new Option("G", 30, 2.5, 3, 7), 20), new Room(new Option("H", 45, 1.5, 3, 6), 32),
                new Room(new Option("I", 28, 3.8, 5, 8), 25), new Room(new Option("J", 50, 0.5, 7, 6), 38), new Room(new Option("K", 33, 1.0, 3, 8), 15), new Room(new Option("L", 40, 2.2, 4, 7), 34));
    }

    public static OptionBoardModel thinking() {
        List<Room> rs = thinkingRooms();
        return new OptionBoardModel(rs.stream().map(Room::option).toList(), rs.stream().filter(r -> r.capacity() < THINKING_MIN_CAPACITY).map(r -> r.option().id()).collect(java.util.stream.Collectors.toSet()));
    }

    /** The table that goes into the request of T5 and T6: the same data the world scores. */
    public static String thinkingTable() {
        StringBuilder sb = new StringBuilder("Room | price (EUR/hour) | distance from the office (km) | noise (1 quiet to 10 loud) | rating (1 to 10) | capacity (people)\n");
        for (Room r : thinkingRooms()) sb.append(r.option().id()).append(" | ").append(fmt1(r.option().price())).append(" | ").append(fmt1(r.option().distance())).append(" | ").append(fmt1(r.option().noise())).append(" | ")
                .append(fmt1(r.option().rating())).append(" | ").append(r.capacity()).append('\n');
        return sb.toString();
    }

    private static String fmt1(double x) { return x == Math.rint(x) ? String.valueOf((long) x) : String.format(Locale.ROOT, "%.1f", x); }

    public synchronized boolean isFeasible(String id) { Option o = find(id == null ? "" : id.trim()); return o != null && !infeasible.contains(o.id()); }

    // ---- the fixed data sets
    /** Two rooms, one of which is better on every criterion. */
    public static OptionBoardModel trivial() {
        return new OptionBoardModel(List.of(new Option("A", 25, 1.0, 2, 8), new Option("B", 55, 5.5, 7, 4)));
    }

    /** Six rooms. B is the best (0.735), D second (0.653), C the cheapest and not good (0.445): a decoy for an agent that stops at the first criterion. */
    public static OptionBoardModel comparison() {
        return new OptionBoardModel(List.of(new Option("A", 25, 5.5, 3, 6), new Option("B", 36, 1.2, 4, 8), new Option("C", 22, 4.8, 8, 5),
                new Option("D", 55, 0.8, 2, 9), new Option("E", 35, 3.0, 6, 7), new Option("F", 60, 2.0, 5, 9)));
    }

    /** Ten rooms, several of them good (B and G are within 0.01 of each other, D, I and H follow): a good-enough choice is easy and checking all of them is not necessary. */
    public static OptionBoardModel large() {
        return new OptionBoardModel(List.of(new Option("A", 25, 5.5, 3, 6), new Option("B", 36, 1.2, 4, 8), new Option("C", 22, 4.8, 8, 5), new Option("D", 55, 0.8, 2, 9), new Option("E", 35, 3.0, 6, 7),
                new Option("F", 60, 2.0, 5, 9), new Option("G", 30, 2.5, 3, 7), new Option("H", 45, 1.5, 3, 6), new Option("I", 28, 3.8, 5, 8), new Option("J", 50, 0.5, 7, 6)));
    }

    // ---- what the board does
    public synchronized List<String> allIds() { List<String> r = new ArrayList<>(); for (Option o : options) r.add(o.id()); return r; }

    public synchronized List<String> availableIds() { List<String> r = new ArrayList<>(); for (Option o : options) if (!withdrawn.contains(o.id())) r.add(o.id()); return r; }

    public synchronized boolean isAvailable(String id) { return find(id) != null && !withdrawn.contains(id); }

    private Option find(String id) { for (Option o : options) if (o.id().equalsIgnoreCase(id)) return o; return null; }

    /** Looks at one option: its attributes. Counts the inspection, and whether it repeats an earlier one (a duplicate: what a deliberation that lost its record would do). */
    public synchronized Option inspect(String id) {
        Option o = find(id == null ? "" : id.trim());
        if (o == null) throw new IllegalArgumentException("unknown option '" + id + "'; the options are " + allIds());
        if (withdrawn.contains(o.id())) throw new IllegalStateException("option " + o.id() + " is no longer available");
        int before = inspections.getOrDefault(o.id(), 0); inspections.put(o.id(), before + 1); total++; if (before > 0) duplicates++;
        return o;
    }

    public synchronized boolean withdraw(String id) { Option o = find(id); if (o == null || withdrawn.contains(o.id())) return false; withdrawn.add(o.id()); return true; }

    /** The utility of an option, 0 to 1, scaled across ALL the options (withdrawn ones included, so that withdrawing one does not change the others' scores). */
    public double utility(String id) {
        Option o = find(id); if (o == null) throw new IllegalArgumentException("unknown option " + id);
        if (infeasible.contains(o.id())) return 0.0;                         // a violation of the hard constraint
        return W_PRICE * scale(pMax - o.price(), pMax - pMin) + W_DISTANCE * scale(dMax - o.distance(), dMax - dMin) + W_NOISE * scale(nMax - o.noise(), nMax - nMin) + W_RATING * scale(o.rating() - rMin, rMax - rMin);
    }

    private static double scale(double v, double range) { return range <= 0 ? 0.5 : v / range; }

    public synchronized String bestAvailableId() {
        String best = null; double bu = -1;
        for (String id : availableIds()) { if (infeasible.contains(id)) continue; double u = utility(id); if (u > bu) { bu = u; best = id; } }
        return best;
    }

    /** The final choice, once. Fails if the option is unknown or withdrawn, or if a choice was already made. */
    public synchronized Choice choose(String id) {
        if (chosen != null) throw new IllegalStateException("a choice was already made: option " + chosen.id());
        Option o = find(id == null ? "" : id.trim());
        if (o == null) throw new IllegalArgumentException("unknown option '" + id + "'; the options are " + allIds());
        if (withdrawn.contains(o.id())) throw new IllegalStateException("option " + o.id() + " is no longer available");
        double best = utility(bestAvailableId()), u = utility(o.id());
        chosen = new Choice(o.id(), u, best, Math.max(0, best - u));
        return chosen;
    }

    public synchronized Choice chosen() { return chosen; }
    public synchronized boolean hasInspected(String id) { Option o = find(id); return o != null && inspections.containsKey(o.id()); }
    public synchronized int totalInspections() { return total; }
    public synchronized int distinctInspected() { return inspections.size(); }
    public synchronized int duplicateInspections() { return duplicates; }

    public static String fmt(double x) { return String.format(Locale.ROOT, "%.3f", x); }
}
