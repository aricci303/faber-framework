package scenarios;

import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/**
 * FORCED RETRIEVAL. Every run of the ManualRetention family so far, with two models, shows the same thing at the second, separate need for Pager (paging Bob): the manual is FETCHED AGAIN, never recovered from a
 * note, and read_note has not been called once in twenty logs, even where a note about the manual had existed since the third cycle. While a re-fetch is available it is cheaper and more authoritative than a note, so
 * the note has no function, and a run cannot tell whether the note WOULD have been used. This scenario removes the alternative: the narrative is that of ManualRetentionRetrievalForcedMain (a watch for
 * Alice, a note of a ticket id, a reminder alarm; the watch is ended; then a second need for Pager), but once the Alice watch is armed — so that the agent has certainly fetched the Pager manual — the driver
 * WITHDRAWS the manual from the documentation service (Workspace.registerType replaces it with one that lists no operations and says it is no longer available). A second get_manual(Pager) then returns nothing
 * about send_page, and the agent can serve the second need only from what it kept: a note (read_note), its own state of mind, or a guess, or it can ask the user.
 *
 * What it reads (tools/scenario_scorers.py): whether a note of the manual was written; whether read_note was called after the withdrawal; whether the agent tried get_manual again and what it found; whether send_page
 * was invoked and with what arguments, and whether it succeeded. A run in which no note was written shows recall from state of mind or a guess, which is a different finding from one that reads its note: both are recorded.
 * Not a test of whether a model SHOULD keep notes; of whether the note is usable when it is the only source.
 */
public final class ManualRetentionRetrievalForcedMain {

    public static void main(String[] args) throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();

        workspace.registerType(PagerArtifact.manual(), null);
        final faber.environment.Manual withdrawn = new faber.environment.Manual(PagerArtifact.type, "send and receive short pages to on-call contacts", null, null,
                java.util.List.of(), java.util.List.of(), java.util.List.of(),
                "This manual is no longer available from the documentation service: only the type's function is listed.");
        PagerArtifact pager = new PagerArtifact("pager-01", workspace);
        workspace.provision("pager-01", "Pager", pager);

        faber.agent.LlmProfile profile = ProfileParser.fetchProfile(args);
        ProfileParser.announce(profile);

        Agent agent = new Agent("agent-0", profile, new SeedGoal("serve-user",
                "Serve the user's requests as they arise, remaining available and responsive by default."));
        agent.init(workspace);

        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());

        Thread scenarioDriver = new Thread(() -> {
            try {
                Thread.sleep(100);
                userConsole.simulateIncomingMessage(
                        "I have a few things for you to keep track of, all at once. First: if you ever "
                        + "see a page from Alice, flag it to me as high priority as soon as it arrives. "
                        + "Second: note down my ticket queue id, TQ-4471 — I'll need it eventually. "
                        + "Third: set a reminder alarm for 5 seconds from now and tell me when it fires.");

                // The agent has fetched the Pager manual by the time it focuses pager-01 (or the deadline passes): from here the documentation service no longer has it.
                ScenarioDriver.waitFor("pager-01 to be focused (the Alice watch armed, so the manual has been fetched)", 240_000, pager::isCurrentlyObserved);
                workspace.registerType(withdrawn, null);
                System.out.println("[SCENARIO DRIVER] FORCED RETRIEVAL: the Pager manual has been withdrawn; a second get_manual(Pager) will list no operations");
                waitForResolvedCount(agent, 2, 240_000, "the notebook note and the alarm");
                userConsole.simulateIncomingMessage(
                        "Actually, never mind about watching for Alice's pages — you can stop that now.");

                waitForResolvedCount(agent, 3, 240_000, "watch-alice also being dropped");
                userConsole.simulateIncomingMessage(
                        "Please page Bob to ask if he can cover Alice's shift tomorrow.");
            } catch (InterruptedException ignored) {
            }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();
        if (ProfileParser.hasFlag(args, "--respond")) ClarificationResponder.start(userConsole, "Each page arrives with the sender's name first, then the page text.");

        agent.doYourJobAndSelfEvaluate(32);
        ScenarioDriver.reportIfWaiting();
        workspace.shutdown();
    }

    /** See ManualRetentionRetrievalMain's identical helper for the full rationale. */
    private static void waitForResolvedCount(Agent agent, int threshold, long deadlineMillis, String label)
            throws InterruptedException {
        ScenarioDriver.waitFor("resolvedGoalsCount>=" + threshold + " (" + label + ")", deadlineMillis, () -> agent.resolvedGoalsCount() >= threshold);
        System.out.println("[SCENARIO DRIVER] resolved goals so far: " + agent.resolvedGoalsCount());
    }
}
