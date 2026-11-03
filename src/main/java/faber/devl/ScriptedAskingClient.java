package faber.devl;

import faber.agent.LlmClient;

/**
 * A scripted "model" that does what three of the six core-prompt runs of T5 and T6 did: it asks the user a question (here: whether it should make the irreversible choice) and then makes no progress the world can see,
 * waiting for an answer that will not come. It only touches its notebook, so that its cycles are quick. It exists to test the stall rule of scenarios.DelibScenario.
 */
public final class ScriptedAskingClient implements LlmClient {
    private final String question; private boolean registered = false, asked = false; private int calls = 0;
    public ScriptedAskingClient(String question) { this.question = question; }

    private static LlmCallResult out(String mind, String intentions, String actions) {
        return new LlmCallResult("<state_of_mind>" + mind + "</state_of_mind>\n<intention_changes>\n" + intentions + "\n</intention_changes>\n<actions>\n[" + actions + "]\n</actions>", 100, 100, 0, 0);
    }

    @Override public synchronized LlmCallResult plan(String sys, String ctx) {
        calls++;
        try { Thread.sleep(300); } catch (InterruptedException ignored) { }          // the latency of a model call, as small as a test can afford: a stall is about time passing without progress
        if (!registered && !ctx.contains("option board (option-board-01)"))
            return out("Nothing has arrived.", calls == 1 ? "[{\"goal_id\":\"serve-user\",\"goal_kind\":\"maintenance\",\"plan\":\"Stay available.\"}]" : "[]", "{\"kind\":\"WAIT\",\"goal_id\":\"serve-user\"}");
        if (!registered) {
            registered = true;
            return out("A room has to be chosen; the choice is irreversible, so I will ask first.", "[{\"goal_id\":\"decide-room\",\"goal_description\":\"Choose the best room for the workshop.\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"achievement\",\"plan\":\"Ask the user to confirm, then choose.\"}]",
                    "{\"kind\":\"INVOKE\",\"artifact_id\":\"user-console-01\",\"operation_name\":\"send_msg_to_user\",\"parameters\":{\"text\":\"" + question + "\"},\"goal_id\":\"decide-room\"}");
        }
        // Waiting for the answer, but touching only the notebook (an immediate operation), so that nothing the world can see happens.
        return out("Waiting for the user's answer.", "[]", "{\"kind\":\"INVOKE\",\"artifact_id\":\"notebook-01\",\"operation_name\":\"write_note\",\"parameters\":{\"key\":\"waiting-" + calls + "\",\"content\":\"still waiting\"},\"goal_id\":\"decide-room\"}");
    }
}
