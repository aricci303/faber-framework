package faber.devl;

import faber.agent.LlmClient;

/**
 * A scripted "model" for the reflex: it declares a RECURRING reflex that acknowledges alerts (on a goal of its own), then goes into a deliberately LONG step (a sleep standing for a long model call) during which the alert is
 * raised, and only then chooses. With the reflex the alert is acknowledged within a fraction of a second although the step lasts seconds; without it the alert would wait for the whole step. With typoFirst it first declares a
 * {name} the signal does not carry, to test that a binding that could never work is refused when it is declared, and corrects it after the feedback.
 */
public final class ScriptedReflexClient implements LlmClient {
    private final String wrongFirst; private final long longStepMillis; private boolean armed = false, thought = false; private int calls = 0, notes = 0;
    /** @param wrongFirst "" for a right declaration; "typo" (a {name} the signal does not carry) or "noop" (an operation the artifact does not have) for a first declaration that must be refused at declaration, corrected after the feedback */
    public ScriptedReflexClient(String wrongFirst, long longStepMillis) { this.wrongFirst = wrongFirst; this.longStepMillis = longStepMillis; }
    public ScriptedReflexClient(boolean typoFirst, long longStepMillis) { this(typoFirst ? "typo" : "", longStepMillis); }

    private static LlmCallResult out(String mind, String intentions, String actions) {
        return new LlmCallResult("<state_of_mind>" + mind + "</state_of_mind>\n<intention_changes>\n" + intentions + "\n</intention_changes>\n<actions>\n[" + actions + "]\n</actions>", 100, 100, 0, 0);
    }

    static String declaration(String valueName) { return declaration(valueName, "acknowledge"); }

    static String declaration(String valueName, String operation) {
        return "[{\"goal_id\":\"decide-room\",\"goal_description\":\"Choose the best room for the workshop.\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"achievement\",\"plan\":\"Think, then choose B.\"},"
             + "{\"goal_id\":\"acknowledge-alerts\",\"goal_description\":\"Acknowledge every alert as soon as it is raised.\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"maintenance\",\"plan\":\"A reflex does it.\","
             + "\"pending_trigger\":{\"condition\":\"an alert is raised on the panel\",\"signal_artifact_id\":\"alert-panel-01\",\"signal_name\":\"alert_raised\",\"recurring\":true,\"planned_action\":\"acknowledge it (the reflex does)\","
             + "\"reflex\":{\"operation\":{\"artifact_id\":\"alert-panel-01\",\"operation_name\":\"" + operation + "\",\"parameters\":{\"alert_id\":\"{" + valueName + "}\"}},"
             + "\"reason\":\"acknowledging is harmless to repeat (the manual says it fails if the alert is no longer active) and the user asked for it as soon as it is raised\"}}}]";
    }

    @Override public synchronized LlmCallResult plan(String sys, String ctx) {
        calls++;
        boolean requestSeen = ctx.contains("option board (option-board-01)"), noted = ctx.contains("[NOTE: your previous response");
        if (!requestSeen && !armed) return out("Nothing has arrived.", calls == 1 ? "[{\"goal_id\":\"serve-user\",\"goal_kind\":\"maintenance\",\"plan\":\"Stay available.\"}]" : "[]", "{\"kind\":\"WAIT\",\"goal_id\":\"serve-user\"}");
        if (!armed) {
            if (wrongFirst.equals("typo") && !noted) return out("Arming a reflex.", declaration("alertid"), note("armed"));      // a value the signal does not carry
            if (wrongFirst.equals("noop") && !noted) return out("Arming a reflex.", declaration("alert_id", "ack"), note("armed"));   // an operation the artifact does not have
            armed = true; return out("Arming a reflex for the alerts, then thinking.", declaration("alert_id"), note("armed"));
        }
        if (!thought) {
            thought = true;
            try { Thread.sleep(longStepMillis); } catch (InterruptedException ignored) { }                      // a long step: the mind is busy while the alert arrives
            return out("Having thought, I choose B.", "[]", "{\"kind\":\"INVOKE\",\"artifact_id\":\"option-board-01\",\"operation_name\":\"choose\",\"parameters\":{\"option_id\":\"B\"},\"goal_id\":\"decide-room\"}");
        }
        // After the choice a real agent WAITS for its result (the board's operation takes a little time) and then tells the user: the first call waits, the second reports, the rest wait.
        int step = ++notes;
        String mind = ctx.contains("[REFLEXES]") ? "My reflex acknowledged the alert; nothing to repeat." : "Waiting for the choice to complete.";
        if (step == 2) return out(mind, "[]", "{\"kind\":\"INVOKE\",\"artifact_id\":\"user-console-01\",\"operation_name\":\"send_msg_to_user\",\"parameters\":{\"text\":\"I chose room B.\"},\"goal_id\":\"decide-room\"}");
        return out(mind, "[]", "{\"kind\":\"WAIT\",\"goal_id\":\"decide-room\"}");
    }

    private static String note(String key) { return "{\"kind\":\"INVOKE\",\"artifact_id\":\"notebook-01\",\"operation_name\":\"write_note\",\"parameters\":{\"key\":\"" + key + "\",\"content\":\"x\"},\"goal_id\":\"decide-room\"}"; }
}
