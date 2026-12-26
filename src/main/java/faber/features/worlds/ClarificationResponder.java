package faber.features.worlds;

import java.util.regex.Pattern;

import faber.environment.UserConsoleArtifact;

/**
 * An optional answer to the one clarifying question a careful agent may ask a scenario's user: how will I recognise the sender? (--respond on a scenario's main.)
 *
 * A scenario's manuals declare the sender of an incoming page or message as a parameter of the signal, but the manual as the agent receives it lists a signal's name and description only, so an agent that
 * will not arm a watch on an undocumented shape asks. With nobody to answer, the scenario's driver then waits for a watch that never comes and the cross-cycle part of the test is never reached. The responder answers
 * ONCE, after a short pause, with a statement that is TRUE of the artifact (the sender's name comes first, then the text), so that the test can be made; the log says that it answered, and the scorers read that line,
 * because a run with the responder is a different situation from one without and must be compared as such. It answers nothing else.
 */
public final class ClarificationResponder {
    private ClarificationResponder() {}
    /** A question (it has a question mark) about who sent something or how to recognise them. */
    static final Pattern ASKS_ABOUT_SENDER = Pattern.compile("sender|who sent|whose (page|message)|recogni[sz]e|identify|how (will|would|do|can|should) (i|we) (know|tell)", Pattern.CASE_INSENSITIVE);

    public static boolean isSenderQuestion(String agentMessage) { return agentMessage != null && agentMessage.contains("?") && ASKS_ABOUT_SENDER.matcher(agentMessage).find(); }

    public static void start(UserConsoleArtifact console, String reply) {
        Thread t = new Thread(() -> {
            int seen = 0;
            try {
                while (true) {
                    Thread.sleep(300);
                    var msgs = console.sentMessages();
                    for (; seen < msgs.size(); seen++) {
                        if (isSenderQuestion(msgs.get(seen))) {
                            System.out.println("[SCENARIO DRIVER] responder: the agent asked how to recognise the sender; answering once, after a pause: \"" + reply + "\"");
                            Thread.sleep(3000);
                            console.simulateIncomingMessage(reply);
                            return;
                        }
                    }
                }
            } catch (InterruptedException ignored) { }
        });
        t.setDaemon(true); t.start();
        System.out.println("[SCENARIO DRIVER] responder ON: one question from the agent about recognising the sender will be answered (\"" + reply + "\")");
    }
}
