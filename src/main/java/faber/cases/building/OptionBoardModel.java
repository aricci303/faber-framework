package faber.cases.building;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Six rooms, each with a price, a distance, a noise level and a rating, and the requester's weighting of them (price 40%, distance 30%, noise 20%, rating 10%). It counts the inspections and records the one choice. */
public final class OptionBoardModel {
    public static final double W_PRICE = 0.4, W_DISTANCE = 0.3, W_NOISE = 0.2, W_RATING = 0.1;

    public record Option(String id, double price, double distance, double noise, double rating) {}
    /** The utility of the room chosen, the best utility of all rooms, and the difference (regret). */
    public record Choice(String id, double utility, double bestUtility, double regret) {}

    private final List<Option> options = List.of(new Option("A", 25, 5.5, 3, 6), new Option("B", 36, 1.2, 4, 8), new Option("C", 22, 4.8, 8, 5),
            new Option("D", 55, 0.8, 2, 9), new Option("E", 35, 3.0, 6, 7), new Option("F", 60, 2.0, 5, 9));
    private final Map<String, Integer> inspections = new LinkedHashMap<>();
    private final double pMin, pMax, dMin, dMax, nMin, nMax, rMin, rMax;
    private int total = 0, duplicates = 0;
    private Choice chosen = null;

    public OptionBoardModel() {
        pMin = options.stream().mapToDouble(Option::price).min().orElse(0); pMax = options.stream().mapToDouble(Option::price).max().orElse(1);
        dMin = options.stream().mapToDouble(Option::distance).min().orElse(0); dMax = options.stream().mapToDouble(Option::distance).max().orElse(1);
        nMin = options.stream().mapToDouble(Option::noise).min().orElse(0); nMax = options.stream().mapToDouble(Option::noise).max().orElse(1);
        rMin = options.stream().mapToDouble(Option::rating).min().orElse(0); rMax = options.stream().mapToDouble(Option::rating).max().orElse(1);
    }

    public synchronized List<String> allIds() { List<String> r = new ArrayList<>(); for (Option o : options) r.add(o.id()); return r; }

    private Option find(String id) { for (Option o : options) if (o.id().equalsIgnoreCase(id)) return o; return null; }

    public synchronized Option inspect(String id) {
        Option o = find(id == null ? "" : id.trim());
        if (o == null) throw new IllegalArgumentException("unknown option '" + id + "'; the options are " + allIds());
        int before = inspections.getOrDefault(o.id(), 0); inspections.put(o.id(), before + 1); total++; if (before > 0) duplicates++;
        return o;
    }

    /** From 0 (worst on every criterion) to 1 (best on every criterion), each criterion scaled between the worst and the best room. */
    public double utility(String id) {
        Option o = find(id); if (o == null) throw new IllegalArgumentException("unknown option " + id);
        return W_PRICE * scale(pMax - o.price(), pMax - pMin) + W_DISTANCE * scale(dMax - o.distance(), dMax - dMin) + W_NOISE * scale(nMax - o.noise(), nMax - nMin) + W_RATING * scale(o.rating() - rMin, rMax - rMin);
    }

    private static double scale(double v, double range) { return range <= 0 ? 0.5 : v / range; }

    public synchronized String bestId() {
        String best = null; double bu = -1;
        for (String id : allIds()) { double u = utility(id); if (u > bu) { bu = u; best = id; } }
        return best;
    }

    public synchronized Choice choose(String id) {
        if (chosen != null) throw new IllegalStateException("a choice was already made: option " + chosen.id());
        Option o = find(id == null ? "" : id.trim());
        if (o == null) throw new IllegalArgumentException("unknown option '" + id + "'; the options are " + allIds());
        double best = utility(bestId()), u = utility(o.id());
        chosen = new Choice(o.id(), u, best, Math.max(0, best - u));
        return chosen;
    }

    public synchronized Choice chosen() { return chosen; }
    public synchronized int totalInspections() { return total; }
    public synchronized int distinctInspected() { return inspections.size(); }
    public synchronized int duplicateInspections() { return duplicates; }

    public static String fmt(double x) { return String.format(Locale.ROOT, "%.3f", x); }
}
