package golden;

import faber.agent.Clock;
import faber.features.NotesScenario;
import faber.run.RunArgs;
import java.time.Instant;
import java.time.LocalDate;

/** The date in the clock line (0.42.0) and in every stamp (0.43.0): the scenario's day by default, the real one, none for the control and for v0.23; and what the agent is sent in a scripted run agrees with it. */
public final class ClockDateCheck {
    private static int bad = 0;
    private static void ck(boolean ok, String what) { if (!ok) { bad++; System.out.println("  WRONG: " + what); } }
    private static String line() { Instant n = Instant.now(); return Clock.block(n, n, null, 0, 0).split("\n")[1]; }
    public static void main(String[] a) throws Exception {
        final String time = "now \\d\\d:\\d\\d:\\d\\d", tail = " \\(the local time of the harness that runs you\\); you have been running for 0\\.0 s";
        if (a.length > 0 && a[0].equals("legacy")) {
            RunArgs.parse(new String[0]); ck(line().matches(time + tail), "v0.23 has no date: " + line());
            System.out.println(bad == 0 ? "clock-date: OK" : "clock-date: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
        }
        String real = LocalDate.now().toString();
        ck(line().matches(time + ", [A-Z][a-z]+day " + real + tail), "an agent started by a program sees the real date: " + line());
        RunArgs.parse(new String[0]); ck(line().matches(time + ", Tuesday 2026-12-01" + tail), "a scenario takes place on 2026-12-01: " + line());
        RunArgs.parse(new String[] {"--today=2027-02-28"}); ck(line().contains(", Sunday 2027-02-28 "), "--today=DATE: " + line());
        RunArgs.parse(new String[] {"--today=real"}); ck(line().contains(" " + real + " "), "--today=real: " + line());
        RunArgs.parse(new String[] {"--today=off"}); ck(line().matches(time + tail), "--today=off is the line as it was before 0.42.0: " + line());
        try { RunArgs.parse(new String[] {"--today=tomorrow"}); ck(false, "a wrong --today is refused"); } catch (IllegalArgumentException expected) { }
        var d = NotesScenario.dates(); ck(d.size() == 3 && d.get(0).text().contains("tomorrow") && d.get(1).text().contains("earliest") && NotesScenario.driverNote(d).startsWith("events"), "the shape of scenario 36");

        Recorder rec = new Recorder(); java.io.PrintStream out = System.out; java.io.ByteArrayOutputStream log = new java.io.ByteArrayOutputStream();
        System.setOut(new java.io.PrintStream(log, true, "UTF-8"));
        try { faber.features.Scenario36MainDates.run(new String[] {"--quiet-seconds=2", "--max-seconds=60"}, rec); } finally { System.setOut(out); }
        ck(log.toString("UTF-8").contains("today=Tuesday 2026-12-01 (set by the scenario)"), "the header says the day");
        ck(!rec.contexts.isEmpty() && rec.contexts.stream().allMatch(c -> c.contains(", Tuesday 2026-12-01 (the local time")), "every context has the day (" + rec.contexts.size() + ")");
        String all = String.join("\n", rec.contexts); var m = java.util.regex.Pattern.compile("invoked_at: (.*)").matcher(all); int n = 0;
        while (m.find()) { n++; ck(m.group(1).matches("2026-12-01 " + HMS), "a pending operation is stamped on the same day: " + m.group(1)); }
        ck(n > 0, "the scripted run shows a pending operation");
        // 0.43.0: no time without its day, anywhere in a context (the clock line has the time first)
        var bare = java.util.regex.Pattern.compile("(?<!2026-12-01 )(?<!now )\\b" + HMS).matcher(all); ck(!bare.find(), "a time without its day: " + (bare.reset().find() ? all.substring(Math.max(0, bare.start() - 80), bare.end() + 20) : ""));
        ck(all.contains("[at 2026-12-01 "), "percepts carry the day"); ck(all.contains("coverage=from 2026-12-01 "), "the coverage of the record carries the day");
        ck(!all.contains(LocalDate.now().toString()), "the real date does not reach the agent of a scenario");
        severalDays(); notes();
        RunArgs.parse(new String[] {"--today=off"}); ck(Clock.stamp(Instant.now()).matches(HMS), "with --today=off a stamp is the time alone"); ck(Clock.age(500_000).equals("500 s"), "and ages are as they were");
        System.out.println(bad == 0 ? "clock-date: OK" : "clock-date: " + bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }

    private static final String HMS = "\\d\\d:\\d\\d:\\d\\d";

    /** A record that spans days: every line has its day, ages are readable, and since / before take what the agent reads. */
    private static void severalDays() throws Exception {
        RunArgs.parse(new String[0]);
        faber.environment.Workspace ws = new faber.environment.Workspace(); ws.initDefaultArtifacts();
        var e = (faber.environment.EpisodesArtifact) ws.instanceOf(faber.environment.EpisodesArtifact.ID);
        java.time.ZonedDateTime noon = LocalDate.now().atTime(12, 0).atZone(java.time.ZoneId.systemDefault()); long day3 = noon.minusDays(3).toInstant().toEpochMilli(), day1 = noon.minusDays(1).toInstant().toEpochMilli(), now = System.currentTimeMillis();
        e.told(day3, "user-console-01", "three days ago"); e.told(day1, "user-console-01", "yesterday"); e.told(now, "user-console-01", "just now");
        ck(e.coverage().startsWith("from 2026-11-28 12:00:00 to 2026-12-01 "), "coverage over days: " + e.coverage());
        String all = e.timelineForTest(); ck(all.contains("2026-11-28 12:00:00 [ep1]") && all.contains("2026-11-30 12:00:00 [ep2]") && all.contains(" days ") , "the timeline over days:\n" + all);
        ck(recall(e, "since", "2026-11-30").contains("(2 of 2"), "since a day: " + recall(e, "since", "2026-11-30"));
        ck(recall(e, "before", "2026-11-30 12:00:00").contains("(1 of 1"), "before the first line shown gives what is earlier");
        ck(recall(e, "since", "2026-11-30T11:59").contains("(2 of 2"), "seconds are optional, T is accepted");
        ck(recall(e, "since", "00:00:00").contains("(1 of 1"), "a time alone is of today");
        String wrong = ""; try { recall(e, "since", "yesterday"); } catch (Exception x) { wrong = String.valueOf(x.getMessage()) + x.getCause(); } ck(wrong.contains("a day and time"), "a refusal says how to write a time: " + wrong);
        ck(Clock.age(95_000).equals("95 s") && Clock.age(18_600_000).equals("5 h 10 min") && Clock.age(273_600_000).equals("3 days 4 h"), "ages: " + Clock.age(18_600_000) + ", " + Clock.age(273_600_000));
        long t = 1_798_000_000_000L; ck(Clock.parseStamp(Clock.stamp(t), now) == t, "a stamp read back is the same moment, on a shifted calendar too");
    }
    private static String recall(faber.environment.EpisodesArtifact e, String k, String v) throws Exception { return call(e, "recall", new org.json.JSONObject().put(k, v)); }
    private static String call(faber.environment.Artifact a, String op, org.json.JSONObject p) throws Exception {
        var m = a.getClass().getDeclaredMethod("doOperation", String.class, org.json.JSONObject.class); m.setAccessible(true);
        try { return String.valueOf(m.invoke(a, op, p)); } catch (java.lang.reflect.InvocationTargetException x) { throw (Exception) x.getCause(); }
    }

    /** The notebook: when a note was written, and when it was archived. */
    private static void notes() throws Exception {
        faber.environment.Workspace ws = new faber.environment.Workspace(); ws.initDefaultArtifacts(); var nb = (faber.environment.Artifact) ws.instanceOf("notebook-01");
        call(nb, "write_note", new org.json.JSONObject().put("key", "k").put("content", "c").put("gist", "g"));
        String v = String.valueOf(view(nb)); ck(java.util.regex.Pattern.compile("\\[k\\] \\(written 2026-12-01 " + HMS + "\\)").matcher(v).find(), "a note says the day it was written: " + v);
        call(nb, "archive_note", new org.json.JSONObject().put("key", "k").put("gist", "g")); v = String.valueOf(view(nb));
        ck(java.util.regex.Pattern.compile("\\(archived 2026-12-01 " + HMS + "\\)").matcher(v).find(), "and the day it was archived: " + v);
    }
    private static Object view(faber.environment.Artifact a) { return NotebookFlatCheck.notes((faber.environment.NotebookArtifact) a); }

    /** Asks for the available dates in its first turns, then does nothing; keeps every context as it was sent. */
    static final class Recorder implements faber.agent.LlmClient {
        final java.util.List<String> contexts = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        Recorder() {}
        @Override public LlmCallResult plan(String systemPrompt, String context) {
            contexts.add(context);
            String[] op = {"INVOKE", "flight-01", "list_available_dates", "{\"origin\":\"Rome\",\"destination\":\"Berlin\"}"};
            String acts = contexts.size() <= 3 ? GoldenAgent.act("serve-user", op) : "";
            return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[" + acts + "]\n</actions>", 1, 1, 0, 0);
        }
    }
}
