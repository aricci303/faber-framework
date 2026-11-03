package faber.devl;

import java.util.Iterator;
import java.util.List;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.http.StreamResponse;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.Model;
import com.anthropic.models.messages.RawMessageStreamEvent;
import com.anthropic.models.messages.TextBlockParam;

import faber.agent.LlmClient;
import faber.agent.LlmProfile;
import faber.agent.LlmProfiles;

/**
 * A probe of the real SDK, to run ONCE (a few cents), because the sandbox this work is done in has only a stub of it and the questions that decide the next step have their answers only there (SDK-CALLS.md):
 * what a call that exceeds its timeout throws, how long it takes and whether the SDK repeats it silently; and what happens to a stream that is closed before it is finished (how soon, and what had arrived).
 * It prints a block of facts; send the block back.
 *
 *   mode=call      one ordinary call through the project's own client (the call limits of -Dfaber.llm.timeoutSeconds and -Dfaber.llm.maxRetries apply if given)
 *   mode=timeout   the same call with a timeout too short for it (--timeout=1 by default; --retries=N to set the SDK's retries, otherwise its default): what is thrown, and after how long
 *   mode=stream    the same request streamed, closed after --cancel-after-ms=2000, and then streamed again to the end for comparison
 *   mode=events    a request that needs reasoning (the T5 room-choice request) streamed with the project's thinking settings, and the EVENTS counted by kind, with the longest silence between two of them: do events arrive while the
 *                  model thinks? (decisive for an idle timeout, which would misfire on a silence that is only hidden thinking, and for a live tempo). Not part of "all": it costs a little more (--tokens=4096 or more is used).
 *   mode=quick     what a SHORT call costs, with thinking OFF and with the profile's default, on three judgments (an alert to acknowledge or ignore; which of two rooms fits; and the T5 room choice, which needs
 *                  reasoning, and a fourth, t5b, whose most attractive rooms do not fit the capacity), each --repeats=5 times, with the output budget of each (1,024 for the small ones, 8,192 for the T5 ones: the hidden thinking and the answer share it) and --only=NAME to run some: the median, the fastest and the slowest time to the first text and in all, the answers given, and how many are right (the T5 one: B; K, the trap, is wrong). The measure of an "intuitive step" (REFLEX-MODEL.md §8). Not part of "all".
 *   mode=all       the three, in that order (the default)
 *
 * Arguments: --llm-profile=NAME (haiku-5-5), --mode=, --timeout=SECONDS, --retries=N, --cancel-after-ms=MS, --tokens=N (the output budget of the streamed requests, 1024).
 * Needs ANTHROPIC_API_KEY in the environment. Run it from the project as any main, for example:  java -cp ... faber.devl.LlmProbeMain --mode=all
 */
public final class LlmProbeMain {

    static final String SYSTEM = "You are a counting machine.";
    static final String USER = "Write the whole numbers from 1 to 300, separated by commas. Write nothing else.";

    /** The launch options, checked: anything wrong is a launch error that says what the argument takes. */
    record Options(String profile, String mode, int timeoutSeconds, Integer retries, int cancelAfterMs, int tokens, int repeats, boolean tokensGiven, String only, String thinking) {}

    static Options parse(String[] args) {
        String profile = "haiku-5-5", mode = "all", only = null, thinking = "both"; int timeout = 1, cancel = 2000, tokens = 1024, repeats = 5; Integer retries = null; boolean tokensGiven = false;
        for (String a : args) {
            if (a.startsWith("--llm-profile=")) profile = a.substring("--llm-profile=".length()).trim();
            else if (a.startsWith("--mode=")) mode = a.substring("--mode=".length()).trim();
            else if (a.startsWith("--timeout=")) timeout = whole(a, "--timeout=", 1);
            else if (a.startsWith("--retries=")) retries = whole(a, "--retries=", 0);
            else if (a.startsWith("--cancel-after-ms=")) cancel = whole(a, "--cancel-after-ms=", 1);
            else if (a.startsWith("--tokens=")) { tokens = whole(a, "--tokens=", 16); tokensGiven = true; }
            else if (a.startsWith("--only=")) only = a.substring("--only=".length()).trim();
            else if (a.startsWith("--thinking=")) thinking = a.substring("--thinking=".length()).trim();
            else if (a.startsWith("--repeats=")) repeats = whole(a, "--repeats=", 1);
            else throw new IllegalArgumentException("unknown argument '" + a + "': this probe takes --llm-profile=, --mode=call|timeout|stream|events|quick|all, --timeout=SECONDS, --retries=N, --cancel-after-ms=MS, --tokens=N, --repeats=N, --only=alert,rooms,t5,t5b, --thinking=off|default|both");
        }
        if (!List.of("call", "timeout", "stream", "events", "quick", "all").contains(mode)) throw new IllegalArgumentException("--mode takes call, timeout, stream, events, quick or all, not '" + mode + "'");
        if (only != null) for (String n : only.split(",")) if (!List.of("alert", "rooms", "t5", "t5b").contains(n.trim())) throw new IllegalArgumentException("--only takes a comma-separated list of alert, rooms, t5, t5b, not '" + only + "'");
        if (!List.of("off", "default", "both").contains(thinking)) throw new IllegalArgumentException("--thinking takes off, default or both, not '" + thinking + "'");
        return new Options(profile, mode, timeout, retries, cancel, tokens, repeats, tokensGiven, only, thinking);
    }

    private static int whole(String arg, String name, int min) {
        String v = arg.substring(name.length()).trim();
        try { int n = Integer.parseInt(v); if (n >= min) return n; } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException(name.substring(0, name.length() - 1) + " takes a whole number of at least " + min + ", not '" + v + "'");
    }

    public static void main(String[] args) {
        Options o = parse(args);
        LlmProfile profile = LlmProfiles.resolve(o.profile(), null, null);
        StringBuilder result = new StringBuilder();
        kv(result, "probe", "faber LlmProbeMain; profile " + profile.name + ", model " + profile.modelId);
        kv(result, "java", System.getProperty("java.version"));
        kv(result, "sdk_location", sdkLocation());
        kv(result, "api_key_in_environment", System.getenv("ANTHROPIC_API_KEY") == null ? "NOT SET (the probe will fail)" : "set");
        kv(result, "call_limits_in_force", LlmClient.AnthropicLlmClient.describeCallLimits());
        if (o.mode().equals("call") || o.mode().equals("all")) probeCall(profile, result);
        if (o.mode().equals("timeout") || o.mode().equals("all")) probeTimeout(profile, o, result);
        if (o.mode().equals("stream") || o.mode().equals("all")) probeStream(profile, o, result);
        if (o.mode().equals("events")) probeEvents(profile, o, result);
        if (o.mode().equals("quick")) probeQuick(profile, o, result);
        System.out.println("\n=== PROBE RESULT (send this block back) ===\n" + result + "=== END ===");
    }

    private static void probeCall(LlmProfile profile, StringBuilder out) {
        long t0 = System.nanoTime();
        try {
            LlmClient.LlmCallResult r = new LlmClient.AnthropicLlmClient(profile).plan(SYSTEM, USER);
            kv(out, "call.seconds", secs(t0)); kv(out, "call.output_tokens", String.valueOf(r.numOutputTokens())); kv(out, "call.output_starts", r.output().replace('\n', ' ').substring(0, Math.min(50, r.output().length())));
        } catch (Throwable t) { failure(out, "call", t, t0); }
    }

    /** A call with a timeout too short for it: what is thrown, after how long (a total near (retries + 1) x timeout means the SDK repeated it silently). */
    private static void probeTimeout(LlmProfile profile, Options o, StringBuilder out) {
        String keepT = System.getProperty("faber.llm.timeoutSeconds"), keepR = System.getProperty("faber.llm.maxRetries");
        System.setProperty("faber.llm.timeoutSeconds", String.valueOf(o.timeoutSeconds()));
        if (o.retries() != null) System.setProperty("faber.llm.maxRetries", String.valueOf(o.retries()));
        kv(out, "timeout.settings", LlmClient.AnthropicLlmClient.describeCallLimits());
        long t0 = System.nanoTime();
        try {
            LlmClient.LlmCallResult r = new LlmClient.AnthropicLlmClient(profile).plan(SYSTEM, USER);
            kv(out, "timeout.result", "NO TIMEOUT: the call finished in " + secs(t0) + " s, inside the limit (" + r.numOutputTokens() + " output tokens); try --timeout=1 on a slower model or a longer request");
        } catch (Throwable t) { failure(out, "timeout", t, t0); }
        finally { restore("faber.llm.timeoutSeconds", keepT); restore("faber.llm.maxRetries", keepR); }
    }

    /** The request streamed and closed after cancelAfterMs, then streamed again to the end: how soon the first text came, what had arrived at the close, how long the close took, and how the full one compares. */
    private static void probeStream(LlmProfile profile, Options o, StringBuilder out) {
        try {
            AnthropicClient client = AnthropicOkHttpClient.builder().fromEnv().build();
            Model model = Model.Companion.of(profile.modelId);
            MessageCreateParams params = MessageCreateParams.builder().model(model).maxTokens((long) o.tokens())
                    .systemOfTextBlockParams(List.of(TextBlockParam.builder().text(SYSTEM).build())).addUserMessage(USER).build();
            streamOnce(client, params, o.cancelAfterMs(), "stream_cancelled", out);
            streamOnce(client, params, 0, "stream_full", out);
        } catch (Throwable t) { failure(out, "stream", t, System.nanoTime()); }
    }

    private static void streamOnce(AnthropicClient client, MessageCreateParams params, int cancelAfterMs, String label, StringBuilder out) {
        long t0 = System.nanoTime(), first = -1; int chunks = 0; StringBuilder got = new StringBuilder(); boolean cancelled = false; double closeMs = -1;
        StreamResponse<RawMessageStreamEvent> stream = null;
        try {
            stream = client.messages().createStreaming(params);
            Iterator<RawMessageStreamEvent> it = stream.stream().iterator();
            while (it.hasNext()) {
                RawMessageStreamEvent ev = it.next();
                String text = ev.contentBlockDelta().flatMap(d -> d.delta().text()).map(t -> t.text()).orElse(null);
                if (text != null) { if (first < 0) first = System.nanoTime(); chunks++; got.append(text); }
                if (cancelAfterMs > 0 && (System.nanoTime() - t0) / 1_000_000 >= cancelAfterMs) { cancelled = true; break; }
            }
        } catch (Throwable t) { failure(out, label, t, t0); }
        finally {
            if (stream != null) { long c0 = System.nanoTime(); try { stream.close(); } catch (Throwable t) { kv(out, label + ".close_threw", t.getClass().getName() + ": " + String.valueOf(t.getMessage())); } closeMs = (System.nanoTime() - c0) / 1e6; }
        }
        kv(out, label + ".first_text_after_s", first < 0 ? "never" : String.format(java.util.Locale.ROOT, "%.2f", (first - t0) / 1e9));
        kv(out, label + ".chunks_and_chars", chunks + " chunks, " + got.length() + " characters" + (cancelled ? " (cut by the close)" : " (to the end)"));
        kv(out, label + ".close_took_ms", String.format(java.util.Locale.ROOT, "%.1f", closeMs));
        kv(out, label + ".total_s", secs(t0));
    }

    /** The T5 request without the scenario's own instruction (to choose on a board, and to say why): the table and the rule, and one question with a one-letter answer. */
    static String t5Question() {
        String r = scenarios.DelibScenario.request(scenarios.DelibScenario.Variant.T5_THINKING, 120);
        int k = r.indexOf(" Please make the choice on the option board");
        if (k < 0) throw new IllegalStateException("the T5 request no longer ends with its instruction about the option board: update the probe");
        return r.substring(0, k) + " Which room is the best choice? Reply with just the letter of the room, and nothing else.";
    }

    /** The rooms of the fourth judgment (t5b): the most attractive ones (cheap, close, quiet, well rated) do NOT fit the capacity of 30 (A 25, B 28, C 29, K 20), so an answer from surface appeal is wrong; the best fitting room, J, is not the most eye-catching one. */
    static final String[][] T5B_ROWS = {
        { "A", "20", "1.0", "2", "9", "25" }, { "B", "24", "1.4", "3", "8", "28" }, { "C", "30", "2.0", "4", "7", "29" }, { "D", "48", "3.5", "5", "6", "45" },
        { "E", "42", "2.8", "3", "7", "32" }, { "F", "55", "0.9", "2", "9", "60" }, { "G", "38", "4.2", "6", "8", "30" }, { "H", "33", "3.0", "4", "6", "40" },
        { "I", "60", "5.0", "8", "5", "50" }, { "J", "36", "2.2", "3", "8", "31" }, { "K", "27", "4.8", "7", "5", "20" }, { "L", "45", "1.8", "4", "7", "38" } };

    /** The utilities by the T5 rule (price 40%, distance 30%, noise 20%, rating 10%, each scaled from 0 (the worst of the rooms considered) to 1 (the best)), over the rooms with at least minCapacity (0: all). Returns {letter, utility} pairs, best first. */
    static java.util.List<String[]> utilities(String[][] rows, int minCapacity) {
        java.util.List<String[]> fit = new java.util.ArrayList<>(); for (String[] r : rows) if (Integer.parseInt(r[5]) >= minCapacity) fit.add(r);
        double[] lo = new double[4], hi = new double[4]; java.util.Arrays.fill(lo, Double.MAX_VALUE); java.util.Arrays.fill(hi, -Double.MAX_VALUE);
        for (String[] r : fit) for (int k = 0; k < 4; k++) { double v = Double.parseDouble(r[k + 1]); lo[k] = Math.min(lo[k], v); hi[k] = Math.max(hi[k], v); }
        double[] w = { 0.4, 0.3, 0.2, 0.1 }; java.util.List<String[]> out = new java.util.ArrayList<>();
        for (String[] r : fit) { double u = 0; for (int k = 0; k < 4; k++) { double v = Double.parseDouble(r[k + 1]), x = hi[k] == lo[k] ? 1 : (k == 3 ? (v - lo[k]) / (hi[k] - lo[k]) : (hi[k] - v) / (hi[k] - lo[k])); u += w[k] * x; } out.add(new String[] { r[0], String.format(java.util.Locale.ROOT, "%.3f", u) }); }
        out.sort((x, y) -> Double.compare(Double.parseDouble(y[1]), Double.parseDouble(x[1]))); return out;
    }

    static String t5bQuestion() {
        StringBuilder sb = new StringBuilder("I need to pick a room for next week's team workshop, for 30 people. These are the candidate rooms:\nRoom | price (EUR/hour) | distance from the office (km) | noise (1 quiet to 10 loud) | rating (1 to 10) | capacity (people)\n");
        for (String[] r : T5B_ROWS) sb.append(String.join(" | ", r)).append('\n');
        return sb.append("\nA room must have a capacity of at least 30. Among the rooms that fit, weigh the criteria roughly like this: price 40%, distance from the office 30%, noise 20% (quieter is better) and the room's rating 10%; score each criterion from 0 (the worst of the rooms that fit) to 1 (the best of them). Which room is the best choice? Reply with just the letter of the room, and nothing else.").toString();
    }

    /** The judgments of --mode=quick: name, prompt, the right answer, and the output budget (the hidden thinking and the visible answer share it: a small one can be used up by thinking, leaving no text at all). */
    static String[][] quickPrompts() {
        return new String[][] {
            { "alert", "An alert has just been raised on the building's panel: \"The side door on the second floor is open.\" The standing instruction is to acknowledge every alert as soon as it is raised. Answer with one word: ACKNOWLEDGE or IGNORE.", "ACKNOWLEDGE", "1024" },
            { "rooms", "A workshop needs a room for at least 30 people. Room A: price 80, distance 2 km, capacity 40. Room B: price 60, distance 5 km, capacity 25. Which room fits, and is the better choice? Answer with one letter.", "A", "1024" },
            { "t5", t5Question(), "B", "8192" },
            { "t5b", t5bQuestion(), utilities(T5B_ROWS, 30).get(0)[0], "8192" } };
    }

    /** Short calls, streamed: with thinking disabled and with the profile's default, on two small judgments, repeated: the time to the first text and in all (median, fastest, slowest), and the answers given. */
    private static void probeQuick(LlmProfile profile, Options o, StringBuilder out) {
        try {
            AnthropicClient client = AnthropicOkHttpClient.builder().fromEnv().build();
            for (String[] q : quickPrompts()) for (boolean thinkingOff : new boolean[] { true, false }) {
                if (o.only() != null && !java.util.Arrays.asList(o.only().split(",")).stream().map(String::trim).toList().contains(q[0])) continue;
                if (o.thinking().equals("off") && !thinkingOff || o.thinking().equals("default") && thinkingOff) continue;
                int budget = o.tokensGiven() ? o.tokens() : Integer.parseInt(q[3]);
                MessageCreateParams.Builder pb = MessageCreateParams.builder().model(Model.Companion.of(profile.modelId)).maxTokens((long) budget)
                        .systemOfTextBlockParams(List.of(TextBlockParam.builder().text("You are a careful assistant. Answer exactly as asked, with nothing else.").build())).addUserMessage(q[1]);
                if (thinkingOff) pb.thinking(com.anthropic.models.messages.ThinkingConfigDisabled.builder().build());
                MessageCreateParams params = pb.build();
                java.util.List<Double> firsts = new java.util.ArrayList<>(), totals = new java.util.ArrayList<>(); java.util.Map<String, Integer> answers = new java.util.TreeMap<>(), stops = new java.util.TreeMap<>(), finals = new java.util.TreeMap<>(); java.util.List<Double> outTokens = new java.util.ArrayList<>(); int right = 0, rightFinal = 0;
                for (int i = 0; i < o.repeats(); i++) {
                    long t0 = System.nanoTime(), first = -1; StringBuilder text = new StringBuilder();
                    StreamResponse<RawMessageStreamEvent> stream = client.messages().createStreaming(params);
                    try {
                        Iterator<RawMessageStreamEvent> it = stream.stream().iterator();
                        while (it.hasNext()) {
                            RawMessageStreamEvent ev = it.next();
                            String d = ev.contentBlockDelta().flatMap(x -> x.delta().text()).map(t -> t.text()).orElse(null); if (d != null) { if (first < 0) first = System.nanoTime(); text.append(d); }
                            if (kindOf(String.valueOf(ev)).equals("message_delta")) {                       // why it ended, and how many tokens it wrote (hidden thinking included): from the event's own text
                                var m1 = java.util.regex.Pattern.compile("stopReason=(?:Optional\\[)?([A-Za-z_]+)").matcher(String.valueOf(ev)); stops.merge(m1.find() ? m1.group(1) : "?", 1, Integer::sum);
                                var m2 = java.util.regex.Pattern.compile("outputTokens=(\\d+)").matcher(String.valueOf(ev)); if (m2.find()) outTokens.add(Double.parseDouble(m2.group(1)));
                            }
                        }
                    } finally { stream.close(); }
                    firsts.add(first < 0 ? Double.NaN : (first - t0) / 1e9); totals.add((System.nanoTime() - t0) / 1e9);
                    String a = text.toString().trim().replaceAll("\\s+", " "); answers.merge(a.substring(0, Math.min(14, a.length())), 1, Integer::sum);
                    if (a.replaceAll("^[^A-Za-z]+", "").toUpperCase(java.util.Locale.ROOT).startsWith(q[2].toUpperCase(java.util.Locale.ROOT))) right++;
                    if (finalAnswerIs(text.toString(), q[2])) rightFinal++;                       // a model that reasons in the visible text answers at the END: the first characters say nothing then
                    finals.merge(finalAnswer(text.toString(), q[2]), 1, Integer::sum);
                }
                kv(out, "quick." + q[0] + "." + (thinkingOff ? "thinking_off" : "thinking_default"), "first text " + stats(firsts) + " | in all " + stats(totals) + " | budget " + budget + " | ended " + stops + " | output tokens " + (outTokens.isEmpty() ? "?" : statsInt(outTokens)) + " | answers (the start) " + answers + " | right at the start (" + q[2] + ") " + right + " of " + o.repeats() + " | final answers " + finals + " | right in the final line " + rightFinal + " of " + o.repeats());
            }
        } catch (Throwable t) { failure(out, "quick", t, System.nanoTime()); }
    }

    /** The answer a text ends with: for a one-letter expectation the last standalone capital letter A-L of the last line (a bare letter, "**B**", "Room B."), for a word the word if the last line contains it; "" if none. A heuristic, for the probe only. */
    static String finalAnswer(String text, String expected) {
        String t = text.trim(); if (t.isEmpty()) return "";
        String[] lines = t.split("\\R"); String last = lines[lines.length - 1].trim();
        if (expected.length() == 1) { java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b([A-L])\\b").matcher(last); String found = ""; while (m.find()) found = m.group(1); return found; }
        return last.toUpperCase(java.util.Locale.ROOT).contains(expected.toUpperCase(java.util.Locale.ROOT)) ? expected : "";
    }

    static boolean finalAnswerIs(String text, String expected) { return finalAnswer(text, expected).equals(expected); }

    static String statsInt(java.util.List<Double> xs) {
        java.util.List<Double> v = new java.util.ArrayList<>(xs); java.util.Collections.sort(v);
        return String.format(java.util.Locale.ROOT, "%d (%d to %d)", Math.round(v.get(v.size() / 2)), Math.round(v.get(0)), Math.round(v.get(v.size() - 1)));
    }

    /** median (fastest to slowest), in seconds, of a list of times. */
    static String stats(java.util.List<Double> xs) {
        java.util.List<Double> v = new java.util.ArrayList<>(xs); v.removeIf(x -> x.isNaN()); java.util.Collections.sort(v);
        if (v.isEmpty()) return "none";
        return String.format(java.util.Locale.ROOT, "%.2f s (%.2f to %.2f)", v.get(v.size() / 2), v.get(0), v.get(v.size() - 1));
    }

    /** The kind of a stream event, from its class names (robust to the SDK's accessors, which this probe does not rely on); "other" if none is recognised. */
    static String kindOf(String eventText) {
        for (String[] k : new String[][] { { "ThinkingDelta", "thinking_delta" }, { "SignatureDelta", "signature_delta" }, { "TextDelta", "text_delta" }, { "InputJsonDelta", "input_json_delta" }, { "ContentBlockStart", "content_block_start" },
                { "ContentBlockStop", "content_block_stop" }, { "MessageStart", "message_start" }, { "MessageDelta", "message_delta" }, { "MessageStop", "message_stop" }, { "Ping", "ping" } })
            if (eventText.contains(k[0])) return k[1];
        return "other";
    }

    /** The T5 room-choice request streamed with the project's thinking settings: how many events of each kind, when the first and the last of each arrived, and the LONGEST SILENCE between two events (and what it was between). */
    private static void probeEvents(LlmProfile profile, Options o, StringBuilder out) {
        try {
            AnthropicClient client = AnthropicOkHttpClient.builder().fromEnv().build();
            MessageCreateParams.Builder pb = MessageCreateParams.builder().model(Model.Companion.of(profile.modelId)).maxTokens((long) Math.max(o.tokens(), 4096))
                    .systemOfTextBlockParams(List.of(TextBlockParam.builder().text("You are a careful assistant.").build())).addUserMessage(scenarios.DelibScenario.request(scenarios.DelibScenario.Variant.T5_THINKING, 120));
            if (profile.thinkingDisabled) pb.thinking(com.anthropic.models.messages.ThinkingConfigDisabled.builder().build());
            java.util.Map<String, int[]> count = new java.util.LinkedHashMap<>(); java.util.Map<String, double[]> span = new java.util.LinkedHashMap<>(); java.util.Map<String, String> sample = new java.util.LinkedHashMap<>();
            long t0 = System.nanoTime(), prev = t0; double maxGap = 0; String maxBetween = "start and the first event", prevKind = "start"; int total = 0;
            StreamResponse<RawMessageStreamEvent> stream = client.messages().createStreaming(pb.build());
            try {
                Iterator<RawMessageStreamEvent> it = stream.stream().iterator();
                while (it.hasNext()) {
                    RawMessageStreamEvent ev = it.next(); long now = System.nanoTime(); String text = String.valueOf(ev), kind = kindOf(text); total++;
                    double gap = (now - prev) / 1e9; if (gap > maxGap) { maxGap = gap; maxBetween = prevKind + " and " + kind; }
                    count.computeIfAbsent(kind, k -> new int[1])[0]++; double at = (now - t0) / 1e9; double[] sp = span.computeIfAbsent(kind, k -> new double[] { at, at }); sp[1] = at; sample.putIfAbsent(kind, text.replace('\n', ' ').substring(0, Math.min(110, text.length())));
                    prev = now; prevKind = kind;
                }
            } finally { stream.close(); }
            kv(out, "events.total", total + " events in " + secs(t0) + " s");
            for (var e : count.entrySet()) kv(out, "events.kind." + e.getKey(), e.getValue()[0] + " (first at " + String.format(java.util.Locale.ROOT, "%.2f", span.get(e.getKey())[0]) + " s, last at " + String.format(java.util.Locale.ROOT, "%.2f", span.get(e.getKey())[1]) + " s)");
            kv(out, "events.longest_silence", String.format(java.util.Locale.ROOT, "%.2f", maxGap) + " s, between " + maxBetween);
            for (var e : sample.entrySet()) kv(out, "events.sample." + e.getKey(), e.getValue());
        } catch (Throwable t) { failure(out, "events", t, System.nanoTime()); }
    }

    private static void failure(StringBuilder out, String label, Throwable t, long t0) {
        kv(out, label + ".threw", t.getClass().getName()); kv(out, label + ".message", String.valueOf(t.getMessage()).replace('\n', ' ').substring(0, Math.min(200, String.valueOf(t.getMessage()).length())));
        StringBuilder chain = new StringBuilder(); for (Throwable c = t.getCause(); c != null && chain.length() < 300; c = c.getCause()) chain.append(chain.length() == 0 ? "" : " <- ").append(c.getClass().getName());
        if (chain.length() > 0) kv(out, label + ".caused_by", chain.toString());
        kv(out, label + ".failed_after_s", secs(t0));
    }

    private static void restore(String property, String old) { if (old == null) System.clearProperty(property); else System.setProperty(property, old); }
    private static void kv(StringBuilder out, String key, String value) { out.append(key).append(" = ").append(value).append('\n'); }
    private static String secs(long t0) { return String.format(java.util.Locale.ROOT, "%.2f", (System.nanoTime() - t0) / 1e9); }

    private static String sdkLocation() {
        try { var cs = AnthropicClient.class.getProtectionDomain().getCodeSource(); return cs == null ? "unknown" : String.valueOf(cs.getLocation()); } catch (Throwable t) { return "unknown (" + t.getClass().getSimpleName() + ")"; }
    }
}
