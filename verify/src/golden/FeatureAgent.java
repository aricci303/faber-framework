package golden;

import faber.agent.LlmClient;
import java.io.IOException;
import java.util.*;
import java.util.regex.*;

/**
 * A scripted agent for any scenario: it reads its first context, focuses every artifact that is not standard equipment, and then fetches, one call each, the manual of every non-standard type,
 * of the alarm and of the notebook; then the run is ended by an IOException. The script is derived from the context, so it is the same on two builds whenever their first contexts are. Everything the model would be sent is recorded.
 */
public final class FeatureAgent implements LlmClient {
    public final List<String> contexts = new ArrayList<>();
    public String systemPromptHash = "";
    public long pauseMs = 600;
    private final String goal; private List<String[]> plan = null; private int n = 0;
    private static final Set<String> STANDARD = Set.of("UserConsole", "Workspace", "Alarm", "Notebook");

    public FeatureAgent(String goalId) { this.goal = goalId; }

    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) throws IOException, InterruptedException {
        if (systemPromptHash.isEmpty()) systemPromptHash = GoldenAgent.sha(systemPrompt);
        contexts.add(GoldenAgent.normalise(context));
        if (plan == null) {
            plan = new ArrayList<>(); TreeSet<String> types = new TreeSet<>(); List<String> focus = new ArrayList<>();
            Matcher m = Pattern.compile("(?m)^  - id: \"([^\"]+)\", type: \"([^\"]+)\"").matcher(context.substring(context.indexOf("[WORKSPACE]"), context.indexOf("[ONGOING INTENTIONS]")));
            while (m.find()) if (!STANDARD.contains(m.group(2))) { types.add(m.group(2)); focus.add(m.group(1)); }
            List<String[]> first = new ArrayList<>(); for (String id : focus) first.add(new String[] { "FOCUS", id });
            if (first.isEmpty()) first.add(new String[] { "INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}" });
            plan.add(null); firstActions = first;
            for (String t : types) plan.add(new String[] { "INVOKE", "workspace-01", "get_manual", "{\"type\":\"" + t + "\"}" });
            plan.add(new String[] { "INVOKE", "workspace-01", "get_manual", "{\"type\":\"Alarm\"}" });
            plan.add(new String[] { "INVOKE", "workspace-01", "get_manual", "{\"type\":\"Notebook\"}" });
        }
        if (n >= plan.size()) throw new IOException("golden script finished");
        Thread.sleep(pauseMs);
        StringBuilder acts = new StringBuilder();
        if (n == 0) for (String[] a : firstActions) { if (acts.length() > 0) acts.append(','); acts.append(GoldenAgent.act(goal, a)); }
        else acts.append(GoldenAgent.act(goal, plan.get(n)));
        n++;
        return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[" + acts + "]\n</actions>", 1, 1, 0, 0);
    }
    private List<String[]> firstActions;

    public String transcript() {
        StringBuilder sb = new StringBuilder("SYSTEM PROMPT SHA-256 (first 6 bytes): " + systemPromptHash + "\n");
        for (int i = 0; i < contexts.size(); i++) sb.append("\n######## CALL ").append(i + 1).append("\n").append(contexts.get(i)).append("\n");
        return sb.toString();
    }
}
