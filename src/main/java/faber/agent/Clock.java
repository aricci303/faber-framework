package faber.agent;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The agent's local clock: what the HARNESS knows about time and the agent, and the agent could not otherwise see. Each cycle's context gets
 *
 *   a [CLOCK] block: the local time now, how long the agent has been running, and the previous cycle (when it began, how long its model call took, how many output tokens it produced);
 *   the time at which each percept reached the agent, and how long ago that was, on the percept's own line:  "... [at 2026-12-01 14:02:00, 31.7 s ago]".
 *
 * The times are the harness's own: the moment a percept was created and queued for the agent (Percept.timestamp), not any time an artifact reports (those are the artifact's claims). They are rendered as an
 * absolute time (to be recorded, and to be compared with a clock time the user states) and as an age (models do poorly with epoch arithmetic). This class only renders; AgentArchitecture supplies the instants.
 */
public final class Clock {
    private Clock() {}

    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE yyyy-MM-dd", Locale.ENGLISH).withZone(ZoneId.systemDefault());

    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    /*
     * The DATE (0.42.0, ISS-35; since 0.43.0 in every stamp the agent sees, through stamp(Instant)): the [CLOCK] line says the day as well as the time, a fact that every agent needs and cannot know otherwise. A real agent sees the real date. A scenario asks for trips on fixed dates, so it runs on a
     * fixed "today" (RunArgs, --today): whole days are added to the real instants before they are shown, the time of day stays the real one, and midnight still changes the day. The v0.23 control has no date, as its recordings.
     */
    private static volatile boolean dateShown = true;
    private static volatile long shiftDays = 0;

    /** The real date is shown (the default). */
    public static void useRealDate() { dateShown = true; shiftDays = 0; }
    /** The day the agent believes it is, from now on. */
    public static void useDate(java.time.LocalDate today) { dateShown = true; shiftDays = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), today); }
    /** Only the time of day is shown, as before 0.42.0 (the control). */
    public static void hideDate() { dateShown = false; shiftDays = 0; }
    public static boolean showsDate() { return dateShown && !Milestone.legacy(); }

    /** An instant on the agent's calendar: the same time of day, on the day the agent is told. */
    static Instant shown(Instant t) { return shiftDays == 0 || !showsDate() ? t : t.atZone(ZoneId.systemDefault()).plusDays(shiftDays).toInstant(); }

    /** What the header of a log says about it. */
    public static String describeToday() { return !showsDate() ? "not shown" : DAY.format(shown(Instant.now())) + (shiftDays == 0 ? " (real)" : " (set by the scenario)"); }

    /** "3.2 s", "47 s", "2 min 5 s", "5 h 10 min", "3 days 4 h": precise where it matters (short), round where it does not. */
    public static String duration(Duration d) {
        double s = Math.max(0, d.toMillis()) / 1000.0;
        if (s < 10) return String.format(Locale.ROOT, "%.1f s", s);
        if (s < 120) return Math.round(s) + " s";
        long total = Math.round(s);
        if (showsDate() && total >= 2 * 86400) return (total / 86400) + " days " + (total % 86400 / 3600) + " h";
        if (showsDate() && total >= 2 * 3600) return (total / 3600) + " h " + (total % 3600 / 60) + " min";
        return (total / 60) + " min " + (total % 60) + " s";
    }

    public static String time(Instant t) { return HMS.format(t); }

    /** THE stamp of a moment, wherever the agent sees one (a percept, a note, a reflex, a fact of the record of the past, a pending operation): day and time, "2026-12-01 14:02:00", on the agent's calendar; the time alone when no date is shown. */
    public static String stamp(Instant t) { return showsDate() ? FULL.format(shown(t)) : time(t); }
    public static String stamp(long epochMillis) { return stamp(Instant.ofEpochMilli(epochMillis)); }

    /** The moment that the agent means by a stamp it wrote: "2026-12-01 14:02:00" (seconds optional), a day alone (its beginning), or a time alone (of today). */
    public static long parseStamp(String text, long nowMillis) {
        String s = text.strip().replace('T', ' ');
        java.time.LocalDate today = shown(Instant.ofEpochMilli(nowMillis)).atZone(ZoneId.systemDefault()).toLocalDate();
        try {
            int sp = s.indexOf(' '); boolean day = s.indexOf('-') > 0;
            java.time.LocalDate d = day ? java.time.LocalDate.parse(sp < 0 ? s : s.substring(0, sp)) : today;
            java.time.LocalTime t = day && sp < 0 ? java.time.LocalTime.MIDNIGHT : java.time.LocalTime.parse(day ? s.substring(sp + 1).strip() : s);
            return d.atTime(t).minusDays(showsDate() ? shiftDays : 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        } catch (java.time.format.DateTimeParseException e) { throw new IllegalArgumentException("not a time: \"" + text + "\". Write a day and time (2026-12-01 14:02:00), a day alone (2026-12-01: from its beginning) or a time alone (14:02:00: of today)"); }
    }

    /** How long ago, in whole seconds while that is short: "95 s", then "12 min 5 s", "5 h 10 min", "3 days 4 h". */
    public static String age(long millis) { long s = Math.max(0, millis) / 1000; return s < 120 || !showsDate() ? s + " s" : duration(Duration.ofSeconds(s)); }

    /** The suffix of a percept's line: [at 2026-12-01 14:02:00, 31.7 s ago]. */
    public static String stamp(Instant perceptTime, Instant now) { return " [at " + stamp(perceptTime) + ", " + duration(Duration.between(perceptTime, now)) + " ago]"; }

    /**
     * The [CLOCK] block of a cycle.
     * @param previousStart when the previous cycle began (null on the first cycle); @param previousCallMillis how long its model call took (all attempts); @param previousOutputTokens its output tokens
     */
    public static String block(Instant now, Instant agentStart, Instant previousStart, long previousCallMillis, long previousOutputTokens) {
        StringBuilder sb = new StringBuilder("[CLOCK]\n");
        sb.append("now ").append(time(now)).append(showsDate() ? ", " + DAY.format(shown(now)) : "").append(" (the local time of the harness that runs you); you have been running for ").append(duration(Duration.between(agentStart, now))).append('\n');
        if (previousStart == null) sb.append("this is your first turn\n");
        else sb.append("your previous turn began ").append(duration(Duration.between(previousStart, now))).append(" ago; its model call took ").append(duration(Duration.ofMillis(Math.max(0, previousCallMillis))))
                .append(" and produced ").append(String.format(Locale.ROOT, "%,d", Math.max(0, previousOutputTokens))).append(" output tokens\n");
        return sb.toString();
    }
}
