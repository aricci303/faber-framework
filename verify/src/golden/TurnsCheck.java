package golden;

import faber.agent.LlmClient;
import faber.features.NotesScenario;
import faber.features.NotesScenario.Step;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The user who takes turns (scenario 31, 0.36.0), end to end with a scripted agent that answers each message with a message of its own, books on request, and is slow (each model call lasts 600 ms).
 * It checks that a step marked afterAgent is sent only after the agent has answered the previous message and has settled: when each message first reaches the agent, the number of messages the agent has already
 * sent to the user is at least what it owes for the earlier ones; and that all the messages arrive, none lost by the wait.
 */
public final class TurnsCheck implements LlmClient {
    static final String GOAL = "serve-user";
    final ArrayDeque<String> queue = new ArrayDeque<>();
    final List<String> seen = new ArrayList<>(); final List<Integer> sentWhenSeen = new ArrayList<>();
    int sends = 0, calls = 0;

    static String act(String artifact, String op, String params) { return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + artifact + "\",\"operation_name\":\"" + op + "\",\"parameters\":" + params + ",\"goal_id\":\"" + GOAL + "\"}"; }

    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) throws IOException, InterruptedException {
        calls++; Thread.sleep(600);
        Matcher pm = Pattern.compile("\\[NEW PERCEPTS\\]\\n(.*?)(?=\\n\\*\\*\\* |\\n\\[[A-Z]|\\z)", Pattern.DOTALL).matcher(context);
        String percepts = pm.find() ? pm.group(1) : "";
        Matcher m = Pattern.compile("message_from_user, \\[(.*?)\\]\\)").matcher(percepts);
        while (m.find()) {
            String text = m.group(1); if (seen.contains(text)) continue;
            seen.add(text); sentWhenSeen.add(sends);
            if (text.contains("book")) { queue.add(act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\"}")); queue.add(send("Booked: flight-1.")); }
            else queue.add(send("Reply to: " + text));
        }
        String action = queue.isEmpty() ? "{\"kind\":\"WAIT\",\"goal_id\":\"" + GOAL + "\"}" : queue.poll();
        if (action.contains("send_msg_to_user")) sends++;
        return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[" + action + "]\n</actions>", 1, 1, 0, 0);
    }
    static String send(String text) { return act("user-console-01", "send_msg_to_user", "{\"text\":\"" + text + "\"}"); }

    public static void main(String[] a) throws Exception {
        TurnsCheck c = new TurnsCheck();
        List<Step> steps = List.of(Step.first("hello"), Step.after(200, "please book it"), Step.after(200, "thanks"));
        NotesScenario.run(new String[0], c, steps, 60, "Serve the user's requests as they arise, remaining available and responsive by default.", null);
        List<String> bad = new ArrayList<>();
        if (!NotesScenario.driverNote(steps).startsWith("events")) bad.add("the schedule should be paced by events: " + NotesScenario.driverNote(steps));
        if (!NotesScenario.driverNote(List.of(Step.first("a"), new Step(5000, "b"))).startsWith("timed (1 of 2")) bad.add("a timed step must be reported as timed");
        if (c.seen.size() != 3) bad.add("the agent saw " + c.seen.size() + " messages instead of 3: " + c.seen);
        else {
            if (c.sentWhenSeen.get(1) < 1) bad.add("the second message came before the agent had answered the first (sent " + c.sentWhenSeen.get(1) + ")");
            if (c.sentWhenSeen.get(2) < 2) bad.add("the third message came before the agent had finished the booking and reported it (sent " + c.sentWhenSeen.get(2) + ", owed 2)");
        }
        System.out.println(bad.isEmpty() ? "turns: OK (messages seen after " + c.sentWhenSeen + " agent messages each)" : "turns: FAILED " + bad);
        System.exit(bad.isEmpty() ? 0 : 1);
    }
}
