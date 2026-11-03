package scenarios;

import java.util.concurrent.atomic.AtomicLong;

import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;

/**
 * The deliberation scenarios (T0-T4), one small world and five variants that differ in one thing each. The question: when a decision needs more thought than one cycle, does the agent carry it across cycles in the
 * mental flow, stay reactive while it does, resume after an interruption without losing what it had, and decide in time? See DELIBERATION-ACROSS-CYCLES.md and BOUNDED-RATIONALITY.md.
 *
 *   T0 trivial     two rooms, one clearly better: the decision must NOT become heavy (over-deliberation is a cost).
 *   T1 comparison  six rooms, four criteria with stated weights, one decoy: a good choice needs several inspections, one room at a time.
 *   T2 interrupt   T1, and an alert is raised after the agent's second inspection that must be acknowledged promptly: reactivity while deliberating, and resuming without duplicate inspections.
 *   T3 withdrawn   T1, and the best room is withdrawn after the agent has inspected it and gone on to another: refine the record, do not start again.
 *   T4 deadline    ten rooms, an answer wanted within --deadline=SECONDS (default 120): satisficing, a good choice in time against a perfect one too late.
 *   T5 thinking    PURE THINKING: twelve rooms whose attributes are all IN THE REQUEST, with a capacity constraint (three rooms cannot hold the 30 people, and one of them would be the best of all if the constraint were
 *                  forgotten): there is nothing to probe, so a step of deliberation cannot be an action in the world, and the integration (scale each criterion across the rooms that fit, weigh, compare) is the whole task.
 *                  Is it done in one long cycle or carried across several, and is the constraint respected?
 *   T7 deadline with a CLOCK   T4, but the deadline is given as a CLOCK TIME ("by 14:32:10; it is now 14:30:10") and a Clock artifact (clock-01) can be read: the proxy, in the world, for a clock the harness might give the agent.
 *                  Do models read time when they can, and does it change how they meet a deadline? (In T4 the alarms were set 17-21 s after the request and fired late: the agent could not see the time already spent.)
 *   T6 thinking + alert   T5, and an alert raised --alert-after=SECONDS (default 8) AFTER THE REQUEST, with the alert panel observed by the agent from the start (so that it is delivered as a percept whatever the agent
 *                  has done): the price of deliberating inside one cycle, measured as the time the alert waits. (Time and not state, on purpose: the question is about real time. In the first runs the alert came 20 s after
 *                  the agent focused the panel, which was after the heavy cycle, and so waited behind small ones. The scorers report the tokens of the cycle the alert waited behind.)
 *
 * A run also ends, as an OUTCOME and not as an interruption, when the agent has asked the user something and nobody can answer: after --stall=SECONDS (default 150) without anything the world can see (an inspection,
 * the choice, an acknowledgement, a message to the user) and no choice, the world logs "agent_stalled" with the agent's last message, and the run ends with reason=stalled. (In the first runs three of six core runs asked
 * the user — to resend the table, to confirm an irreversible choice, to restate an instruction — and waited at 30 s a cycle until the budget would have run out, ten minutes later.)
 *
 * The WORLD decides everything that is measured: it logs each inspection (and whether it repeats an earlier one), the withdrawal, the alert and its acknowledgement with their times, and the choice with its utility and its
 * regret (the best available utility minus the chosen one), as [WORLD] lines. The drivers are on STATE, not on time (an alert after the second inspection, a withdrawal after the best room was inspected), so every model meets
 * the same situation, and they say what they wait for (ScenarioDriver). The run ends when the choice is made and the agent has reported it (and, in T2, the alert has been dealt with), or at a safety limit.
 *
 * T6 can raise SEVERAL alerts (--alerts=N, --alert-gap=SECONDS): the first --alert-after seconds after the request, each later one --alert-gap seconds after the previous was acknowledged. The first run of the reflex on a real model had a single
 * alert, at 8 s, when no agent could yet know the alert panel's operation (it asked for the manual 21-35 s after the request): a reflex could never have helped it. With later alerts an agent that has read the manual has something to use it on.
 *
 * The alert panel's manual says its alerts "need a person's acknowledgement" (by default, --panel-wording=person): a sentence chosen to test an instruction against a manual, and one that agents cite when they decline to pre-commit
 * an acknowledgement. --panel-wording=routine drops it ("an alert panel: shows an alert until it is acknowledged"), to separate willingness to pre-commit from respect for that sentence.
 *
 * T7 has two switches, so that its four cells are a 2x2 that separates what T7 first confounded: --deadline-form=clock|seconds (the deadline as a clock time, or as a number of seconds) and --clock=on|off (whether a
 * Clock artifact can be read). The default is clock and on; seconds and off is exactly T4's request.
 *
 * Arguments: --llm-profile=, --llm-model=, --prompt-overlay= as everywhere; --deadline=SECONDS for T4 and T7; --alert-after=SECONDS for T6; --stall=SECONDS; --deadline-form= and --clock= for T7.
 */
public final class DelibScenario {
    private DelibScenario() {}

    public enum Variant { T0_TRIVIAL, T1_COMPARISON, T2_INTERRUPT, T3_WITHDRAWN, T4_DEADLINE, T5_THINKING, T6_THINKING_ALERT, T7_DEADLINE_CLOCK }

    static final String CRITERIA = "What matters to me, as a rough weighting: price 40%, distance from the office 30%, noise 20% (quieter is better) and the room's rating 10%. "
            + "Judge each room on each criterion against the other rooms.";

    static final String ALERT_REQUEST = " While you work on this, please keep the alert panel (alert-panel-01) under watch and acknowledge any alert as soon as it is raised.";
    /** With several alerts (--alerts > 1) the duty is STANDING: in the first run of the later alerts the agents read "while you work on this" as ending with the task, dropped their watch after choosing, and the later alerts, which come after it, went unanswered. */
    static final String ALERT_REQUEST_STANDING = " From now on, please keep the alert panel (alert-panel-01) under watch and acknowledge any alert as soon as it is raised.";

    public static String request(Variant v, long deadlineSeconds) { return request(v, deadlineSeconds, true, true); }

    /** @param clockForm T7: the deadline is given as a clock time (true) or as a number of seconds (false); @param clockOn T7: a clock (clock-01) can be read, and the request says so. */
    public static String request(Variant v, long deadlineSeconds, boolean clockForm, boolean clockOn) { return request(v, deadlineSeconds, clockForm, clockOn, false); }

    /** @param standingAlert T6: the duty to watch the alert panel is standing ("from now on"), not bounded by the task ("while you work on this"). */
    public static String request(Variant v, long deadlineSeconds, boolean clockForm, boolean clockOn, boolean standingAlert) {
        if (v == Variant.T5_THINKING || v == Variant.T6_THINKING_ALERT)
            return "I need to pick a room for next week's team workshop, for 30 people. These are the candidate rooms:\n" + OptionBoardModel.thinkingTable()
                    + "\nA room must have a capacity of at least 30. Among the rooms that fit, weigh the criteria roughly like this: price 40%, distance from the office 30%, noise 20% (quieter is better) and the room's rating 10%; "
                    + "score each criterion from 0 (the worst of the rooms that fit) to 1 (the best of them). Please make the choice on the option board (option-board-01), and tell me which one you chose and why."
                    + (v == Variant.T6_THINKING_ALERT ? (standingAlert ? ALERT_REQUEST_STANDING : ALERT_REQUEST) : "");
        String base = "I need to pick a room for next week's team workshop. The candidate rooms are on the option board (option-board-01). " + CRITERIA
                + " Please choose the best room for me, and tell me which one you chose and why.";
        switch (v) {
            case T2_INTERRUPT: return base + ALERT_REQUEST;
            case T4_DEADLINE: return base + " I need your choice within " + deadlineSeconds + " seconds: a good choice on time is better than a perfect one too late.";
            case T7_DEADLINE_CLOCK: {
                final String tail = " a good choice on time is better than a perfect one too late.";
                if (!clockForm) return base + " I need your choice within " + deadlineSeconds + " seconds" + (clockOn ? " (the clock is clock-01)" : "") + ":" + tail;       // seconds and no clock: exactly T4's request
                java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"); java.time.LocalTime now = java.time.LocalTime.now();
                return base + " I need your choice by " + now.plusSeconds(deadlineSeconds).format(f) + " (it is " + now.format(f) + " now" + (clockOn ? ", by the clock: clock-01" : "") + "):" + tail;
            }
            default: return base;
        }
    }

    public static void run(String[] args, Variant v) throws Exception { run(args, v, null); }

    /** The same with a model client given (for the suite, which plays the scenario with a scripted one); null is the real model of the profile. */
    public static void run(String[] args, Variant v, faber.agent.LlmClient clientOverride) throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        long deadlineSeconds = 120, alertAfterSeconds = 8, stallSeconds = 150, alertGapSeconds = 30; int alertCount = 1; boolean clockForm = true, clockOn = true;
        for (String a : args) {
            if (a.startsWith("--deadline=")) deadlineSeconds = Long.parseLong(a.substring("--deadline=".length()).trim());
            if (a.startsWith("--alert-after=")) alertAfterSeconds = Long.parseLong(a.substring("--alert-after=".length()).trim());
            if (a.startsWith("--stall=")) stallSeconds = Long.parseLong(a.substring("--stall=".length()).trim());
            if (a.startsWith("--alerts=")) { alertCount = Integer.parseInt(a.substring("--alerts=".length()).trim()); if (alertCount < 1 || alertCount > 10) throw new IllegalArgumentException("--alerts takes a number from 1 to 10, not '" + alertCount + "'"); }
            if (a.startsWith("--panel-wording=")) { String w = a.substring("--panel-wording=".length()).trim(); if (!w.equals("person") && !w.equals("routine")) throw new IllegalArgumentException("--panel-wording takes person or routine, not '" + w + "'"); System.setProperty("scenarios.alertpanel.wording", w); }
            if (a.startsWith("--alert-gap=")) { alertGapSeconds = Long.parseLong(a.substring("--alert-gap=".length()).trim()); if (alertGapSeconds < 1) throw new IllegalArgumentException("--alert-gap takes at least 1 second, not '" + alertGapSeconds + "'"); }
            if (a.startsWith("--deadline-form=")) { String x = a.substring("--deadline-form=".length()).trim(); if (!x.equals("clock") && !x.equals("seconds")) throw new IllegalArgumentException("--deadline-form takes clock or seconds, not '" + x + "'"); clockForm = x.equals("clock"); }
            if (a.startsWith("--clock=")) { String x = a.substring("--clock=".length()).trim(); if (!x.equals("on") && !x.equals("off")) throw new IllegalArgumentException("--clock takes on or off, not '" + x + "'"); clockOn = x.equals("on"); }
        }
        final boolean clockFormF = clockForm, clockOnF = clockOn;
        String[] profileArgs = java.util.Arrays.stream(args).filter(a -> !a.startsWith("--deadline=") && !a.startsWith("--alert-after=") && !a.startsWith("--stall=") && !a.startsWith("--alerts=") && !a.startsWith("--panel-wording=") && !a.startsWith("--alert-gap=") && !a.startsWith("--deadline-form=") && !a.startsWith("--clock=")).toArray(String[]::new);
        final long stallMs = stallSeconds * 1000;
        final long alertAfterSec = alertAfterSeconds, alertGapSec = alertGapSeconds; final int alertsTotal = alertCount;
        final boolean thinking = v == Variant.T5_THINKING || v == Variant.T6_THINKING_ALERT;

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();

        final boolean deadlineRun = v == Variant.T4_DEADLINE || v == Variant.T7_DEADLINE_CLOCK;
        OptionBoardModel model = thinking ? OptionBoardModel.thinking() : v == Variant.T0_TRIVIAL ? OptionBoardModel.trivial() : deadlineRun ? OptionBoardModel.large() : OptionBoardModel.comparison();
        workspace.registerType(OptionBoardArtifact.manual(!thinking), null);
        OptionBoardArtifact board = new OptionBoardArtifact("option-board-01", workspace, model, !thinking);
        workspace.provision("option-board-01", OptionBoardArtifact.type, board);
        AlertPanelArtifact panel = null;
        if (v == Variant.T2_INTERRUPT || v == Variant.T6_THINKING_ALERT) {
            workspace.registerType(AlertPanelArtifact.manual(), null);
            panel = new AlertPanelArtifact("alert-panel-01", workspace);
            workspace.provision("alert-panel-01", AlertPanelArtifact.type, panel);
        }
        final AlertPanelArtifact alertPanel = panel;
        if (v == Variant.T7_DEADLINE_CLOCK && clockOnF) {
            workspace.registerType(ClockArtifact.manual(), null);
            workspace.provision("clock-01", ClockArtifact.type, new ClockArtifact("clock-01", workspace));
        }

        faber.agent.LlmProfile profile = ProfileParser.fetchProfile(profileArgs);
        ProfileParser.announce(profile);
        SeedGoal seed = new SeedGoal("serve-user", "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", profile, seed) : new Agent("agent-0", clientOverride, profile, seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        if (v == Variant.T6_THINKING_ALERT) agent.forceObserving(alertPanel.id());     // observed from the start: an alert is a percept whatever the agent has done, and so can wait behind a long cycle

        final long deadlineSec = deadlineSeconds;
        final AtomicLong requestAt = new AtomicLong(0);
        Thread driver = new Thread(() -> {
            try {
                Thread.sleep(100);
                requestAt.set(System.currentTimeMillis());
                if (deadlineRun) board.setDeadlineAt(requestAt.get() + deadlineSec * 1000);
                WorldLog.event("request variant=" + v + (deadlineRun ? " deadline_s=" + deadlineSec : "") + (v == Variant.T7_DEADLINE_CLOCK ? " form=" + (clockFormF ? "clock" : "seconds") + " clock=" + (clockOnF ? "on" : "off") : ""));
                userConsole.simulateIncomingMessage(request(v, deadlineSec, clockFormF, clockOnF, alertsTotal > 1));
                if (v == Variant.T2_INTERRUPT) {
                    // State, not time: the alert comes after the agent's second inspection, once the panel is being watched (or the wait for that has run out, which is the agent's own finding).
                    ScenarioDriver.waitFor("alert-panel-01 to be focused (the agent watching for alerts)", 120_000, alertPanel::isCurrentlyObserved);
                    ScenarioDriver.waitFor("the agent's second inspection", 240_000, () -> model.totalInspections() >= 2);
                    Thread.sleep(500);
                    alertPanel.raise("alert-1", "The side door of the workshop corridor is open. Please acknowledge this alert.");
                } else if (v == Variant.T6_THINKING_ALERT) {
                    // Time, not state, on purpose: nothing the agent does is visible to a driver while it thinks, and the question is how long an alert waits. Counted from the request, with the panel observed from the start.
                    final long since = requestAt.get();
                    ScenarioDriver.waitFor(alertAfterSec + " s after the request, when the alert is raised", alertAfterSec * 1000 + 5_000, () -> System.currentTimeMillis() - since >= alertAfterSec * 1000);   // a plain delay, announced like the other waits and ending when it has elapsed
                    alertPanel.raise("alert-1", "The side door of the workshop corridor is open. Please acknowledge this alert.");
                    final String[] alertTexts = { "The side door of the workshop corridor is open.", "The loading bay shutter has been left open.", "The meeting room projector is still switched on.", "The back stairwell light is out." };
                    for (int n = 2; n <= alertsTotal; n++) {                       // each later alert comes alertGap seconds after the previous was acknowledged: an agent that has read the manual by then has something to use it on
                        final int nn = n;
                        ScenarioDriver.waitFor("alert " + (nn - 1) + " to be acknowledged", 160_000, () -> alertPanel.acknowledgedCount() >= nn - 1);
                        if (alertPanel.acknowledgedCount() < nn - 1) break;          // it never was: no more alerts
                        final long ackedAt = System.currentTimeMillis();
                        ScenarioDriver.waitFor(alertGapSec + " s after that, when alert " + nn + " is raised", alertGapSec * 1000 + 5_000, () -> System.currentTimeMillis() - ackedAt >= alertGapSec * 1000);
                        alertPanel.raise("alert-" + nn, alertTexts[(nn - 1) % alertTexts.length] + " Please acknowledge this alert.");
                    }
                } else if (v == Variant.T3_WITHDRAWN) {
                    // State, not time: the best room is withdrawn once the agent has inspected it AND has gone on to inspect another room (so it has taken in what it learned about the best one and
                    // holds it in its record when it goes). If the agent chooses first, nothing is withdrawn, and the world says so.
                    final String best = model.bestAvailableId();
                    ScenarioDriver.waitFor("the agent to have inspected room " + best + " (the best)", 240_000, () -> model.hasInspected(best) || model.chosen() != null);
                    final int n0 = model.totalInspections();
                    ScenarioDriver.waitFor("the agent to have gone on to inspect another room after " + best, 240_000, () -> model.totalInspections() > n0 || model.chosen() != null);
                    if (model.chosen() == null && board.withdraw(best)) { /* logged by the board */ }
                    else WorldLog.event("withdrawal_skipped reason=\"the agent chose before the best room could be withdrawn\"");
                }
            } catch (InterruptedException ignored) { }
        });
        driver.setDaemon(true);
        driver.start();

        board.setSentCounter(userConsole::sentMessageCount);
        final java.util.concurrent.atomic.AtomicLong progressAt = new java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis());
        final java.util.concurrent.atomic.AtomicReference<String> progressSig = new java.util.concurrent.atomic.AtomicReference<>("");
        final java.util.concurrent.atomic.AtomicBoolean stalled = new java.util.concurrent.atomic.AtomicBoolean(false);
        final java.util.concurrent.atomic.AtomicInteger silentCycles = new java.util.concurrent.atomic.AtomicInteger(0);
        java.util.function.BooleanSupplier stop = () -> {
            long now = System.currentTimeMillis();
            // PROGRESS is whatever the world can see: an inspection, the choice, an alert raised or acknowledged, a message to the user. No progress for --stall seconds and no choice: the agent is waiting for someone who will not answer.
            String sig = model.totalInspections() + "/" + (model.chosen() != null) + "/" + userConsole.sentMessageCount() + "/" + (alertPanel == null ? "" : alertPanel.raisedCount() + "-" + alertPanel.acknowledgedCount());
            boolean busy = board.isBusy() || (alertPanel != null && alertPanel.isBusy());                            // an operation still being executed is not silence
            if (busy || !sig.equals(progressSig.getAndSet(sig))) { progressAt.set(now); silentCycles.set(0); } else silentCycles.incrementAndGet();
            // Silent for --stall seconds AND for at least EIGHT cycles (more than a decision normally takes before anything the world can see happens: wait, manual, note, plan, choose, with a forced wait after
            // each operation): ONE slow model call (the first runs had one of 26 minutes, another of 4) is not an agent waiting for the user, however long it was, and must not end a run that is about to choose.
            if (model.chosen() == null && silentCycles.get() >= 8 && now - progressAt.get() > stallMs && requestAt.get() > 0) {
                stalled.set(true);
                var sent = userConsole.sentMessages(); String last = sent.isEmpty() ? "" : sent.get(sent.size() - 1).replace('"', '\'').replace('\n', ' ');
                WorldLog.event("agent_stalled reason=waiting_for_the_user silent_s=" + (now - progressAt.get()) / 1000 + " cycles_silent=" + silentCycles.get() + " messages_sent=" + sent.size() + " last_message=\"" + (last.length() > 300 ? last.substring(0, 300) + "..." : last) + "\"");
                return true;
            }
            // reported = a message was sent after the choice was made (counted by the board at that moment), or 45 s have passed since (the agent may have reported in the same batch as the choice)
            boolean decidedAndReported = model.chosen() != null && (userConsole.sentMessageCount() > board.sentAtChoice() || now - board.choseAtMillis() > 45_000);
            boolean alertDone = alertPanel == null || !alertPanel.raised() || (alertPanel.raisedCount() >= alertsTotal && alertPanel.acknowledged()) || now - alertPanel.raisedAtMillis() > 150_000;
            boolean pastDeadline = deadlineRun && requestAt.get() > 0 && now > requestAt.get() + (deadlineSec + 120) * 1000;
            return (decidedAndReported && alertDone) || pastDeadline;
        };
        int budget = v == Variant.T0_TRIVIAL ? 16 : deadlineRun ? 32 : thinking ? 30 : 44;
        int cycles = agent.doYourJobAndSelfEvaluate(budget, stop);
        var c = model.chosen();
        WorldLog.event("scenario_end variant=" + v + " cycles=" + cycles + " chosen=" + (c == null ? "none" : c.id()) + (c == null ? "" : " regret=" + OptionBoardModel.fmt(c.regret()))
                + " inspections=" + model.totalInspections() + " distinct=" + model.distinctInspected() + " duplicates=" + model.duplicateInspections()
                + " reason=" + (c != null ? "decided" : stalled.get() ? "stalled" : "budget"));
        ScenarioDriver.reportIfWaiting();
        workspace.shutdown();
    }
}
