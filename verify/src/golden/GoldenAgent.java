package golden;

import faber.agent.LlmClient;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * A scripted agent that records EVERYTHING THE MODEL WOULD BE SENT (the system prompt and the context of every call), so that two builds of the framework can be compared byte for byte on what an agent sees.
 * It has no knowledge of any build: it implements faber.agent.LlmClient only. The clocks and durations of the contexts are normalised (they are the only things that differ between two runs of the same build).
 */
public final class GoldenAgent implements LlmClient {
    public final List<String> contexts = new ArrayList<>();
    public String systemPromptHash = "";
    private final String goal; private final String[][][] script; private int n = 0;
    /** How long the script waits before each response: long enough for the operations of the world, and for any scripted counterpart (a principal that answers), to settle. */
    public long pauseMs = 900;

    /** script[i] is the list of actions of call i+1, each as {kind, artifact, operation, parametersJson}; after the last call the run is ended by an IOException. */
    public GoldenAgent(String goalId, String[][][] script) { this.goal = goalId; this.script = script; }

    public static String act(String goal, String[] a) {
        if (a[0].equals("FOCUS") || a[0].equals("STOP_OBSERVING")) return "{\"kind\":\"" + a[0] + "\",\"artifact_id\":\"" + a[1] + "\",\"goal_id\":\"" + goal + "\"}";
        if (a[0].equals("WAIT")) return "{\"kind\":\"WAIT\",\"goal_id\":\"" + goal + "\"}";
        return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + a[1] + "\",\"operation_name\":\"" + a[2] + "\",\"parameters\":" + a[3] + ",\"goal_id\":\"" + goal + "\"}";
    }

    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) throws IOException, InterruptedException {
        if (systemPromptHash.isEmpty()) systemPromptHash = sha(systemPrompt);
        contexts.add(normalise(context));
        if (n >= script.length) throw new IOException("golden script finished");
        Thread.sleep(pauseMs);
        if (script[n][0][0].equals("RAW")) { String raw = script[n][0][1]; n++; return new LlmCallResult(raw, 1, 1, 0, 0); }          // a response written out in full, well formed or not
        StringBuilder acts = new StringBuilder();
        for (String[] a : script[n]) { if (acts.length() > 0) acts.append(','); acts.append(act(goal, a)); }
        n++;
        return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[" + acts + "]\n</actions>", 1, 1, 0, 0);
    }

    /** Clocks, ages and durations are the only things that differ between two runs. */
    public static String normalise(String s) {
        return s.replaceAll("\\b1[0-9]{12}\\b", "EPOCH_MS").replaceAll("\\d{2}:\\d{2}:\\d{2}", "hh:mm:ss")
                .replaceAll("[0-9]+(\\.[0-9]+)? (s|min)( [0-9]+ s)? ago", "N ago")
                .replaceAll("(?m)^(your previous turn began ).*$", "$1N")
                .replaceAll("(?m)^you have been running for .*$", "you have been running for N")
                .replaceAll("(?m)^now hh:mm:ss \\(the local time of the harness that runs you\\); you have been running for .*$", "now hh:mm:ss (the local time of the harness that runs you); you have been running for N");
    }

    public static String sha(String s) {
        try { byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8")); StringBuilder b = new StringBuilder(); for (int i = 0; i < 6; i++) b.append(String.format("%02x", d[i])); return b.toString(); } catch (Exception e) { throw new IllegalStateException(e); }
    }

    /** The transcript as a text: the hash of the system prompt, then every context. */
    public String transcript() {
        StringBuilder sb = new StringBuilder("SYSTEM PROMPT SHA-256 (first 6 bytes): " + systemPromptHash + "\n");
        for (int i = 0; i < contexts.size(); i++) sb.append("\n######## CALL ").append(i + 1).append("\n").append(contexts.get(i)).append("\n");
        return sb.toString();
    }
}
