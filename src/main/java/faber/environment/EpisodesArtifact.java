package faber.environment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import faber.agent.Clock;
import org.json.JSONObject;

/**
 * EPISODES (on by default since 0.41.0, -Dfaber.episodes=off for m3; doc/EPISODIC-MEMORY.md): the record of the past, kept by the HARNESS and read by the agent.
 *
 * What it is: an append-only list of FACTS about what happened (what the agent was told, what it sent, what it invoked and what came back, which goals it opened and closed and why, which triggers it
 * registered and which were satisfied, which signals reached it). The harness writes each fact as it happens, from what it sees, with no model in between: the agent cannot write here and no summary of the
 * model's ever enters. What the agent reads are DIGESTS made on demand from the facts by a fixed template, so a digest can be wrong only if the harness is.
 *
 * Episodes: a stretch of activity tied to a goal is one episode (its goal opened, what was invoked for it, what came back, its closing); a message from a person, or a signal that no goal claims, is an episode
 * of its own. An episode has an id (ep1, ep2, ...) in the order of its first fact.
 *
 * What the agent does with it (ordinary operations, ending in the usual percept): recall() is the TIMELINE, one digest per episode, oldest first, each with its day and time and its age; read_episode(id) the facts of one
 * episode in order; query_episodes(...) a filtered list of facts. The property `coverage` is always in view (quiet: no percept): the time it covers, the number of episodes, what it keeps and what it does not.
 *
 * What it does not keep: the content that artifacts hold (ask the artifact), the model's own reasoning, plan revisions. The result of an operation is kept as a bounded excerpt (EXCERPT characters) with the
 * operation's correlation id; the arguments of an operation likewise.
 *
 * WHOLE WORDS (0.45.0; ISS-40; the DEFAULT since 0.46.0, with "front"; -Dfaber.record=excerpt gives the record as it was). The bound was meant for what artifacts return, and it also cut what a person had asked and what the agent had said or written itself, which nothing else keeps. With whole words the record
 * keeps these whole (WHOLE characters at most): messages, the arguments of the agent's own operations, what its goals say and how they closed. What came back from an operation and signals stay excerpts. A long list shows long texts cut, and each cut says
 * how much there is and where to read it whole. And a goal's story begins with the message that was in view in the turn in which the goal was opened (it arrived just before, so "while the goal was open" left out the request itself).
 *
 * WHAT A RESULT LEAVES OUT (0.46.0; ISS-42). In CL2 an agent read "the 30 newest shown" and concluded that an older attempt had never been made, and another asked for its messages under the wrong goal, got 0 facts and concluded that it had sent none. A result now
 * says what the limit left out, by kind and episode, and, when a goal and something else are asked for, how many facts that match the rest belong to other goals. Facts only; the prompt and the manual are unchanged. Not with -Dfaber.record=excerpt.
 */
public final class EpisodesArtifact extends Artifact {

    public static final String type = "Episodes";
    public static final String ID = "episodes-01";
    public static final int EXCERPT = 300, DIGEST_PART = 70, DEFAULT_LAST = 12, MAX_DIGEST_FACTS = 8, WHOLE = 4000, FEW = 3;

    /** Words are kept whole: the default where the record is announced in the body of the prompt (0.46.0); -Dfaber.record=excerpt for the record as it was. */
    public static boolean whole() { String v = System.getProperty("faber.record"); return v == null ? front() : on() && "whole".equals(v); }

    /** The strategy in force. Since 0.41.0 the DEFAULT is "front" (decision of 20 Dec 2026, FR1 to FR3): with the property absent the agent is the milestone m3 plus the Episodes artifact announced in the body of the prompt.
     *  -Dfaber.episodes=off gives m3 (d49cd38fb237) byte for byte, the control; =on appends the extension at the end of the prompt. The earlier prompts (-Dfaber.prompt=v0.23, -Dfaber.attention=off, -Dfaber.triggers=single) have no anchors for it: with them the default is off. */
    public static String mode() {
        String v = System.getProperty("faber.episodes");
        if (v != null) return v;
        boolean earlier = "v0.23".equals(System.getProperty("faber.prompt")) || "off".equals(System.getProperty("faber.attention")) || "single".equals(System.getProperty("faber.triggers")) || "off".equals(System.getProperty("faber.triggers"));
        return earlier ? "off" : "front";
    }
    public static boolean on() { String v = mode(); return "on".equals(v) || "front".equals(v); }
    /** The extension announced in the body of the prompt (the standing equipment, a subsection on memory, a subsection of rules) instead of appended at its end: the default. */
    public static boolean front() { return "front".equals(mode()); }

    private static String cap(String s, int n) { if (s == null) return ""; s = s.replace('\n', ' ').strip(); return s.length() <= n ? s : s.substring(0, n - 1) + "…"; }

    /** One fact. */
    private static final class Fact {
        int n; long ms; String kind, goal, corr, artifact, op, text, status; String ep;
        boolean ok = true; int length; java.util.Set<String> opened;          // how long the text was before any cut; the goals opened in the turn in which this message was in view
    }

    private final List<Fact> facts = new ArrayList<>();
    private final Map<String, String> episodeOfGoal = new LinkedHashMap<>();   // goal id -> episode id
    private final Map<String, String> episodeOfCorr = new LinkedHashMap<>();    // correlation id -> episode id
    private final Map<String, Fact> invokedByCorr = new LinkedHashMap<>();
    private int episodeCount = 0;
    private final List<Fact> inView = new ArrayList<>();          // the messages and signals that arrived with the present turn

    /** The harness begins to show a new turn. */
    public synchronized void turnBegins() { inView.clear(); }
    /** Words of a person or of the agent itself. */
    private static void words(Fact f, String text) { f.length = text == null ? 0 : text.strip().length(); f.text = cap(text, whole() ? WHOLE : EXCERPT); }
    /** What an artifact returned or signalled: always an excerpt. */
    private static void excerpt(Fact f, String text) { f.length = text == null ? 0 : text.strip().length(); f.text = cap(text, EXCERPT); }

    public EpisodesArtifact(String id, Workspace workspace) {
        super(id, type, workspace);
        putObsPropertyQuietly("coverage", coverage());
    }

    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    // The HARNESS writes (not operations: the agent cannot call these)
    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    private String newEpisode() { return "ep" + (++episodeCount); }

    private Fact add(long ms, String kind, String goal, String episode) {
        Fact f = new Fact(); f.n = facts.size() + 1; f.ms = ms; f.kind = kind; f.goal = goal; f.ep = episode; facts.add(f); return f;
    }

    /** A message from a person, as it arrived. An episode of its own. */
    public synchronized void told(long ms, String from, String text) {
        for (Fact f : facts) if (f.ms == ms && f.kind.equals("told") && cap(text, whole() ? WHOLE : EXCERPT).equals(f.text)) { if (!inView.contains(f)) inView.add(f); return; }          // the same percept, seen twice
        Fact f = add(ms, "told", null, newEpisode()); f.artifact = from; words(f, text); inView.add(f); refresh();
    }

    /** A signal that reached the agent, other than a message from a person. An episode of its own. */
    public synchronized void percept(long ms, String artifact, String line) {
        for (Fact f : facts) if (f.ms == ms && f.kind.equals("percept") && cap(line, EXCERPT).equals(f.text)) { if (!inView.contains(f)) inView.add(f); return; }
        Fact f = add(ms, "percept", null, newEpisode()); f.artifact = artifact; excerpt(f, line); inView.add(f); refresh();
    }

    private String episodeFor(String goal) {
        if (goal == null || goal.isBlank()) return newEpisode();
        return episodeOfGoal.computeIfAbsent(goal, g -> newEpisode());
    }

    /** An operation the agent (or its reflex, goal null) invoked: the arguments are kept as an excerpt. */
    public synchronized void invoked(long ms, String corr, String artifact, String op, JSONObject args, String goal) {
        if (ID.equals(artifact)) return;          // a consult is not an episode of the world
        Fact f = add(ms, "invoked", goal, episodeFor(goal)); f.corr = corr; f.artifact = artifact; f.op = op; words(f, args == null ? "" : args.toString());
        episodeOfCorr.put(corr, f.ep); invokedByCorr.put(corr, f); refresh();
    }

    /** How an operation ended, tied to its invocation by the correlation id; ignored if it is not one of the recorded ones, or if it was already recorded. */
    public synchronized void result(long ms, String corr, boolean ok, String text) {
        String ep = episodeOfCorr.get(corr); Fact inv = invokedByCorr.get(corr);
        if (ep == null || inv == null) return;
        for (Fact f : facts) if ("result".equals(f.kind) && corr.equals(f.corr)) return;
        Fact f = add(ms, "result", inv.goal, ep); f.corr = corr; f.artifact = inv.artifact; f.op = inv.op; f.ok = ok; excerpt(f, text); refresh();
    }

    public synchronized void goalOpened(long ms, String goal, String description) {
        if (episodeOfGoal.containsKey(goal)) { Fact first = null; for (Fact f : facts) if (goal.equals(f.goal) && f.kind.equals("goal")) { first = f; break; } if (first != null) return; }
        Fact f = add(ms, "goal", goal, episodeFor(goal)); f.status = "opened"; words(f, description);
        for (Fact m : inView) { if (m.opened == null) m.opened = new java.util.HashSet<>(); m.opened.add(goal); }
        refresh();
    }

    public synchronized void goalClosed(long ms, String goal, String status, String reason) {
        Fact f = add(ms, "goal", goal, episodeFor(goal)); f.status = status; words(f, reason); refresh();
    }

    /** A trigger registered ("registered") or satisfied ("satisfied"), with its condition. */
    public synchronized void trigger(long ms, String goal, String triggerId, String what, String condition) {
        Fact f = add(ms, "trigger", goal, episodeFor(goal)); f.status = what; f.op = triggerId; words(f, condition); refresh();
    }

    private void refresh() { putObsPropertyQuietly("coverage", coverage()); }

    /** The property in view: what the record covers and what it does not, so that the absence of an entry is evidence only inside the coverage. */
    public synchronized String coverage() {
        if (facts.isEmpty()) return "nothing recorded yet; from now on this record keeps what you were told, what you sent, what you invoked and what came back, the goals you opened and closed and the triggers you set; it does not keep the content that artifacts hold (ask the artifact); recall() gives the timeline";
        return "from " + Clock.stamp(facts.get(0).ms) + " to " + Clock.stamp(facts.get(facts.size() - 1).ms) + ": " + episodeCount + " episodes, " + facts.size() + " facts (told, sent, invoked and result, goals opened and closed, triggers, signals); "
             + "not kept: the content that artifacts hold (ask the artifact), your own reasoning; recall() gives the timeline";
    }

    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    // Rendering: the templates (facts only)
    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    private static String quote(String s) { return "\"" + s + "\""; }

    /** One fact as a short clause of a digest. */
    private String clause(Fact f, boolean withTime) {
        String t = withTime ? Clock.stamp(f.ms) + " " : "";
        switch (f.kind) {
            case "told": return t + "the user told you " + quote(cap(f.text, DIGEST_PART));
            case "percept": return t + "signal " + f.artifact + ": " + cap(f.text, DIGEST_PART);
            case "goal": return "opened".equals(f.status) ? t + "goal opened: " + quote(cap(f.text, DIGEST_PART)) : t + "goal closed " + f.status + (f.text == null || f.text.isBlank() ? "" : " (" + cap(f.text, DIGEST_PART) + ")");
            case "trigger": return t + "trigger " + f.op + " " + f.status + (f.status.equals("registered") ? ": " + quote(cap(f.text, DIGEST_PART)) : "");
            case "invoked": {
                if ("send_msg_to_user".equals(f.op)) { String m = textOf(f.text); return t + "you told the user " + quote(cap(m, DIGEST_PART)); }
                return t + "you invoked " + f.artifact + "." + f.op + "(" + cap(f.text, DIGEST_PART) + ") as " + f.corr;
            }
            case "result": {
                if ("send_msg_to_user".equals(f.op)) return f.ok ? null : t + "sending it failed: " + cap(f.text, DIGEST_PART);
                return t + f.corr + (f.ok ? " completed: " : " FAILED: ") + cap(f.text, DIGEST_PART);
            }
            default: return t + f.kind;
        }
    }

    /** The "text" argument of a message operation, from the excerpt of its arguments (JSON, possibly cut). */
    private static String textOf(String args) {
        try { return new JSONObject(args).optString("text", args); } catch (Exception e) {
            int i = args.indexOf("\"text\":\""); return i < 0 ? args : args.substring(i + 8);
        }
    }

    /** The window in which a goal was open: from its first fact to its last (its closing), or to now while it is open. */
    private long[] windowOf(String goal) {
        long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE; boolean closed = false;
        for (Fact f : facts) if (goal.equals(f.goal)) { lo = Math.min(lo, f.ms); hi = Math.max(hi, f.ms); if (f.kind.equals("goal") && f.status != null && !f.status.equals("opened")) closed = true; }
        if (lo == Long.MAX_VALUE) return null;
        return new long[]{lo, closed ? hi : Long.MAX_VALUE};
    }

    /** A message or a signal has no goal of its own: it belongs to a goal's story when it arrived while that goal was open. */
    private boolean arrivedDuring(Fact f, String goal) {
        if (!(f.kind.equals("told") || f.kind.equals("percept"))) return false;
        if (whole() && f.opened != null && f.opened.contains(goal)) return true;          // the message that the goal was opened for, or with
        long[] w = windowOf(goal); return w != null && f.ms >= w[0] && f.ms <= w[1];
    }

    private List<Fact> factsOf(String episode) { List<Fact> l = new ArrayList<>(); for (Fact f : facts) if (episode.equals(f.ep)) l.add(f); return l; }

    private String digest(String episode, long now) {
        List<Fact> fs = factsOf(episode); if (fs.isEmpty()) return null;
        StringBuilder sb = new StringBuilder(Clock.stamp(fs.get(0).ms)).append(" [").append(episode);
        String goal = fs.get(0).goal; if (goal != null) sb.append(" goal ").append(goal);
        sb.append("] ");
        List<String> parts = new ArrayList<>();
        for (Fact f : fs) { String c = clause(f, f != fs.get(0) && (f.kind.equals("told") || f.kind.equals("goal") && !"opened".equals(f.status))); if (c != null) parts.add(c); }
        int shown = Math.min(parts.size(), MAX_DIGEST_FACTS);
        if (parts.size() > MAX_DIGEST_FACTS) {          // the first ones and the last two: the way in and the way out
            List<String> cut = new ArrayList<>(parts.subList(0, MAX_DIGEST_FACTS - 2)); cut.add("… " + (parts.size() - MAX_DIGEST_FACTS) + " more facts, read_episode(" + episode + ") …"); cut.addAll(parts.subList(parts.size() - 2, parts.size())); parts = cut;
        }
        sb.append(String.join("; ", parts));
        sb.append(" (last fact ").append(Clock.age(now - fs.get(fs.size() - 1).ms)).append(" ago)");
        return sb.toString();
    }

    private List<String> episodeIdsInOrder() { List<String> ids = new ArrayList<>(); for (Fact f : facts) if (!ids.contains(f.ep)) ids.add(f.ep); return ids; }

    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    // The agent's operations
    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    @Override
    protected synchronized List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        long now = System.currentTimeMillis();
        switch (operationName) {
            case "recall": {
                int last = params.has("last") ? Math.max(1, params.getInt("last")) : DEFAULT_LAST;
                long since = params.has("since") ? Clock.parseStamp(params.getString("since"), now) : Long.MIN_VALUE, before = params.has("before") ? Clock.parseStamp(params.getString("before"), now) : Long.MAX_VALUE;
                List<String> lines = new ArrayList<>(); int older = 0;
                for (String ep : episodeIdsInOrder()) {
                    List<Fact> fs = factsOf(ep); long start = fs.get(0).ms;
                    if (start < since || start >= before) continue;
                    String d = digest(ep, now); if (d != null) lines.add(d);
                }
                if (lines.size() > last) { older = lines.size() - last; lines = new ArrayList<>(lines.subList(older, lines.size())); }
                StringBuilder sb = new StringBuilder("Timeline, oldest first (" + lines.size() + " of " + (lines.size() + older) + " episodes). Coverage: " + coverage() + "\n");
                if (older > 0) sb.append(older).append(" earlier episodes are not shown: use before=<time of the first line shown>\n");
                if (lines.isEmpty()) sb.append("(no episode in this range)\n");
                for (String l : lines) sb.append(l).append('\n');
                return List.of(sb.toString().stripTrailing());
            }
            case "read_episode": {
                String id = params.getString("id").strip();
                List<Fact> fs = factsOf(id);
                if (fs.isEmpty()) throw new IllegalArgumentException("no such episode: " + id + " (recall() lists them)");
                StringBuilder sb = new StringBuilder("Episode " + id + ", " + fs.size() + " facts, in order:\n");
                for (Fact f : fs) sb.append(factLine(f, now, true)).append('\n');
                String goalOfEp = fs.get(0).goal;
                if (goalOfEp != null) {
                    boolean head = false;
                    for (Fact f : facts) if (!id.equals(f.ep) && arrivedDuring(f, goalOfEp)) { if (!head) { sb.append(whole() ? "Messages and signals in view when goal " + goalOfEp + " was opened, and those that arrived while it was open (they belong to other episodes):\n" : "Messages and signals that arrived while goal " + goalOfEp + " was open (they belong to other episodes):\n"); head = true; } sb.append(factLine(f, now, true)).append('\n'); }
                }
                return List.of(sb.toString().stripTrailing());
            }
            case "query_episodes": {
                String kind = params.optString("kind", "").strip(), goal = params.optString("goal", "").strip(), art = params.optString("artifact", "").strip(), text = params.optString("text", "").strip().toLowerCase(Locale.ROOT);
                int limit = Math.min(30, Math.max(1, params.optInt("limit", 10)));
                List<Fact> out = new ArrayList<>(); int total = 0; java.util.Map<String, Integer> hidden = new java.util.HashMap<>(), cut = new java.util.TreeMap<>(), elsewhere = new java.util.TreeMap<>(); java.util.Set<String> cutIn = new java.util.TreeSet<>(java.util.Comparator.comparingInt((String s) -> Integer.parseInt(s.substring(2))));
                for (int i = facts.size() - 1; i >= 0; i--) {
                    Fact f = facts.get(i);
                    boolean ofGoal = goal.isEmpty() || goal.equals(f.goal) || arrivedDuring(f, goal);          // the goal's own facts, and the messages and signals that arrived while it was open
                    if (!ofGoal && !whole()) continue;
                    if (!art.isEmpty() && !art.equals(f.artifact)) continue;
                    boolean kindOk = kind.isEmpty() || f.kind.equals(kind) || (kind.equals("said") && f.kind.equals("invoked") && "send_msg_to_user".equals(f.op));
                    boolean textOk = text.isEmpty() || ((f.text == null ? "" : f.text) + " " + (f.op == null ? "" : f.op)).toLowerCase(Locale.ROOT).contains(text);
                    if (!ofGoal) { if (kindOk && textOk) elsewhere.merge(f.goal == null ? "no goal" : f.goal, 1, Integer::sum); continue; }          // it matches all but the goal: counted, to be said
                    if (!kindOk || !textOk) { hidden.merge(f.kind, 1, Integer::sum); continue; }              // in scope (goal, artifact) but left out by kind or text: counted, to be said
                    total++; if (out.size() < limit) out.add(f); else { cut.merge(f.kind, 1, Integer::sum); cutIn.add(f.ep); }
                }
                StringBuilder sb = new StringBuilder(total + " matching facts, newest first" + (total > out.size() ? " (the " + out.size() + " newest shown)" : "") + ". Coverage: " + coverage() + "\n");
                if (whole() && !cut.isEmpty()) sb.append("Not shown, because this result is limited to ").append(limit).append(": ").append(total - out.size()).append(" older matching facts, by kind: ").append(counts(cut)).append(". They are in the record: a query for one kind, or read_episode (").append(cutIn.size() <= 4 ? String.join(", ", cutIn) : cutIn.size() + " episodes, see recall()").append("), gives them.\n");
                if (whole() && !elsewhere.isEmpty() && !(kind.isEmpty() && text.isEmpty() && art.isEmpty())) sb.append("Goal asked for: ").append(goal).append(". Facts that match the rest of the query but belong elsewhere, by goal: ").append(elsewhere.size() <= 6 ? counts(elsewhere) : elsewhere.values().stream().mapToInt(Integer::intValue).sum() + " under " + elsewhere.size() + " goals").append(". They are in the record; this result does not show them.\n");
                if (!hidden.isEmpty() && (!kind.isEmpty() || !text.isEmpty())) {
                    StringBuilder h = new StringBuilder();
                    for (java.util.Map.Entry<String, Integer> e : new java.util.TreeMap<>(hidden).entrySet()) h.append(h.length() > 0 ? ", " : "").append(e.getKey()).append(' ').append(e.getValue());
                    sb.append("Filter applied:").append(kind.isEmpty() ? "" : " kind=" + kind).append(text.isEmpty() ? "" : " text=\"" + text + "\"").append(". Facts of the same scope that this filter left out, by kind: ").append(h).append(". They are in the record; this result does not show them.\n");
                }
                for (Fact f : out) sb.append(factLine(f, now, out.size() <= FEW)).append('\n');
                return List.of(sb.toString().stripTrailing());
            }
            default: throw new IllegalArgumentException("unknown operation: " + operationName);
        }
    }

    /** The text of a fact in a result. Excerpts of 300 characters everywhere without the switch. With it, whole if asked for (one episode, or a result of a few facts); otherwise cut, and the cut says what is missing and where it is. */
    private String shown(Fact f, boolean all) {
        if (!whole()) return f.text;
        boolean kept = !f.kind.equals("result") && !f.kind.equals("percept") && f.length <= WHOLE;          // the record has the whole text
        if (kept && (all || f.text.length() <= EXCERPT)) return f.text;
        if (kept) return cap(f.text, EXCERPT) + " [cut here: " + f.length + " characters in all, read_episode(" + f.ep + ") gives them]";
        return f.length <= f.text.length() ? f.text : (all ? f.text : cap(f.text, EXCERPT)) + " [" + f.length + " characters in all; the record keeps only the first " + (f.length > WHOLE && !f.kind.equals("result") && !f.kind.equals("percept") ? WHOLE : EXCERPT) + "]";
    }

    private static String counts(java.util.Map<String, Integer> m) { StringBuilder h = new StringBuilder(); for (java.util.Map.Entry<String, Integer> e : m.entrySet()) h.append(h.length() > 0 ? ", " : "").append(e.getKey()).append(' ').append(e.getValue()); return h.toString(); }

    private String factLine(Fact f, long now, boolean all) {
        StringBuilder sb = new StringBuilder(Clock.stamp(f.ms)).append(" [").append(f.ep).append("] ").append(f.kind);
        if (f.goal != null) sb.append(" goal=").append(f.goal);
        if (f.corr != null) sb.append(" op=").append(f.corr);
        if (f.artifact != null) sb.append(" artifact=").append(f.artifact);
        if (f.op != null && !f.kind.equals("trigger")) sb.append(" operation=").append(f.op);
        if (f.kind.equals("trigger")) sb.append(" trigger=").append(f.op);
        if (f.status != null) sb.append(" ").append(f.status);
        if (f.kind.equals("result")) sb.append(f.ok ? " completed" : " failed");
        if (f.text != null && !f.text.isBlank()) sb.append(": ").append(shown(f, all));
        sb.append(" (").append(Clock.age(now - f.ms)).append(" ago)");
        return sb.toString();
    }

    /** For the log and the tests (not an agent operation): the number of facts. */
    public synchronized int factCount() { return facts.size(); }

    /** For the tests: the timeline as an agent's recall() would give it. */
    public synchronized String timelineForTest() { try { return String.valueOf(doOperation("recall", new JSONObject()).get(0)); } catch (Exception e) { throw new IllegalStateException(e); } }

    public static Manual manual() {
        List<Manual.Operation> ops = new ArrayList<>();
        ops.add(new Manual.Operation("recall(last, since, before)",
                "the timeline of what happened, oldest first: one digest line per episode, with its day and time and how long ago its last fact was. Defaults to the most recent " + DEFAULT_LAST + " episodes; last=N changes that, since and before bound the range (a day and time, YYYY-MM-DD HH:MM:SS; a time alone is of today). If earlier episodes are not shown, the result says how to ask for them. All arguments are optional",
                List.of(new Manual.Param("timeline", "the digests, and the coverage of the record"))));
        ops.add(new Manual.Operation("read_episode(id)",
                "the facts of one episode, in order, each with its time, the operation id, the artifact and the " + (whole() ? "arguments, whole, or the excerpt of what came back; for the episode of a goal it adds the messages and signals that were in view when the goal was opened, and those that arrived while it was open" : "excerpt of the arguments or of what came back; for the episode of a goal it adds the messages and signals that arrived while the goal was open") + "; fails if the id is unknown",
                List.of(new Manual.Param("facts", "the facts of the episode"))));
        ops.add(new Manual.Operation("query_episodes(kind, goal, artifact, text, limit)",
                "facts, newest first, that match: kind is told, said, invoked, result, goal, trigger or percept; goal is a goal id (it returns the facts of that goal AND " + (whole() ? "the messages and signals in view when it was opened, and those that arrived while it was open)" : "the messages and signals that arrived while it was open)") + " and artifact an artifact id; text matches a word in what was kept. All arguments are optional; limit is at most 30" + (whole() ? ". A result of more than " + FEW + " facts shows long texts cut; each cut says so, and which episode to read for the whole text" : ""),
                List.of(new Manual.Param("facts", "the matching facts"))));
        return new Manual(type,
                "the record of what happened to you, kept by the harness and not by you: what you were told, what you sent, what you invoked and what came back, the goals you opened and closed (with their reasons) and the triggers you set. You can read it, never write it",
                null, null,
                List.of(new Manual.Param("coverage", "the time the record covers, how many episodes it holds, and what it does not keep")),
                List.of(), ops,
                (whole() ? "the record keeps whole what was said to you and what you said and wrote yourself, and an excerpt of what operations returned; not what artifacts hold: for" : "the record keeps excerpts, not what artifacts hold: for") + " what an artifact holds, ask that artifact. A fact that is not in the record, inside its coverage, did not happen to you through your own channels");
    }
}
