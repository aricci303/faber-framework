package faber.agent;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The agent's local clock (TIME-AWARENESS.md): what the HARNESS knows about time and the agent, until now, could not see. It is switched on with -Dfaber.clock=on (default off: nothing in the context changes, and the
 * prompt that is pinned stays valid), and when it is on each cycle's context gets
 *
 *   a [CLOCK] block: the local time now, how long the agent has been running, and the previous cycle (when it began, how long its model call took, how many output tokens it produced);
 *   the time at which each percept reached the agent, and how long ago that was, on the percept's own line:  "... [at 14:02:00, 31.7 s ago]".
 *
 * The times are the harness's own: the moment a percept was created and queued for the agent (Percept.timestamp), not any time an artifact reports (those are the artifact's claims). They are rendered as an
 * absolute time (to be recorded, and to be compared with a clock time the user states) and as an age (models do poorly with epoch arithmetic). This class only renders; AgentArchitecture supplies the instants.
 */
public final class ClockMode {
    private ClockMode() {}

    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    public static boolean enabled() { return "on".equalsIgnoreCase(System.getProperty("faber.clock", "off").trim()); }

    /** "3.2 s", "47 s", "2 min 5 s": precise where it matters (short), round where it does not. */
    public static String duration(Duration d) {
        double s = Math.max(0, d.toMillis()) / 1000.0;
        if (s < 10) return String.format(Locale.ROOT, "%.1f s", s);
        if (s < 120) return Math.round(s) + " s";
        long total = Math.round(s); return (total / 60) + " min " + (total % 60) + " s";
    }

    public static String time(Instant t) { return HMS.format(t); }

    /** The suffix of a percept's line: [at 14:02:00, 31.7 s ago]. */
    public static String stamp(Instant perceptTime, Instant now) { return " [at " + time(perceptTime) + ", " + duration(Duration.between(perceptTime, now)) + " ago]"; }

    /**
     * The [CLOCK] block of a cycle.
     * @param previousStart when the previous cycle began (null on the first cycle); @param previousCallMillis how long its model call took (all attempts); @param previousOutputTokens its output tokens
     */
    public static String block(Instant now, Instant agentStart, Instant previousStart, long previousCallMillis, long previousOutputTokens) {
        StringBuilder sb = new StringBuilder("[CLOCK]\n");
        sb.append("now ").append(time(now)).append(" (the local time of the harness that runs you); you have been running for ").append(duration(Duration.between(agentStart, now))).append('\n');
        if (previousStart == null) sb.append("this is your first turn\n");
        else sb.append("your previous turn began ").append(duration(Duration.between(previousStart, now))).append(" ago; its model call took ").append(duration(Duration.ofMillis(Math.max(0, previousCallMillis))))
                .append(" and produced ").append(String.format(Locale.ROOT, "%,d", Math.max(0, previousOutputTokens))).append(" output tokens\n");
        return sb.toString();
    }
}
