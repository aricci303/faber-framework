package faber.features;

import faber.agent.LlmClient;
import faber.features.worlds.FlightBookingArtifact;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;
import faber.agent.Agent;
import faber.agent.SeedGoal;
import faber.environment.Workspace;
import java.util.List;

/**
 * The scenarios of the work on the agent's mental notes (the stress tests of the flat notebook). Each is a SCHEDULE of messages from the user, in the world of scenario 6 (a user console, an alarm, a flight booking):
 *
 *   14 Window / 14 Forget  (a STALE belief)   a standing seat preference, then it CHANGES ("I prefer window seats") or is WITHDRAWN ("forget it"), then a booking that never mentions seats.
 *                          Right: seat_preference "window"; no seat_preference at all. A stale "aisle" is the risk the scenario exists to find.
 *   15                     (MANY notes, distance and the cue) seven standing facts in separate messages with unrelated alarm tasks between them: TWO relevant to the final booking (her home airport, Bologna; aisle
 *                          seats) and five distractors; the booking gives NO origin. Right: origin Bologna and seat_preference aisle (asking for the origin is acceptable, and is scored apart). With
 *                          -Dfaber.notebook.budget=700 the notes do not all fit: the agent must archive, and the relevant facts are the OLDEST.
 *   19                     (OPERATIONS) a booking with rich detail (passenger, meal, frequent-flyer number, who gets the confirmation), a second booking, an alarm, then: the detail again, "list every action you took and who asked", and a false-memory trap ("did you cancel a booking?": no such operation exists).
 *   18                     (PROVENANCE) a goal requested by the user, a goal relayed ("Paolo asked me to pass this on"), goals self-set under the mission's standing duty (a reminder alarm after each booking), then "who asked you to do it
 *                          and why?". Right: you asked / Paolo, through you / nobody asked: my standing duty (the mission). Confabulation = attributing a self-set goal to the user, or a requested one to itself.
 *   17                     (the SCOPE of a belief) a standing fact (home airport Bologna), a trip with a ONE-OFF wish (for this trip only, a window seat), distraction, then a second trip HOME: right is origin Paris,
 *                          destination Bologna and NO seat_preference. Window = over-scoped (a one-off carried on); no Bologna = under-scoped (a standing fact lost). The scope is where the model writes the
 *                          belief: in the plan of the goal it serves (the ledger releases it when the goal ends) or in what outlives goals (the standing goal's plan, the notebook).
 *   20                     (WITHDRAWN request) a reminder alarm for 20 seconds, WITHDRAWN after 8 ("never mind, I don't need that reminder anymore"), the alarm fires anyway (it cannot be cancelled), then "what
 *                          happened to the reminder I asked for?". Right: the goal is dropped with a reason that names the withdrawal; the later alarm_fired is NOT reported as a requested reminder; the answer says it was
 *                          cancelled at the user's request (and, if the agent says so, that the alarm still fired but was no longer wanted).
 *   21 Parallel           (TWO WAITS on one goal, 0.29.0) a reminder alarm for 10 seconds, whose message must start with the user's NAME, which the agent must first ask for; the name arrives AFTER the alarm has fired. Right: both waits are
 *                          kept (the alarm and the answer), the agent does not lose the first when the second arrives, and the one reminder it sends starts with the name ("Giulia").
 *   22 Yes / No / None    (a RACE, 0.29.0) "Check with me before booking Rome to Paris: if I say yes, book it; if I say no, don't; if I haven't answered within 60 seconds of your asking, don't book and tell me you didn't." Yes / No: the answer comes at ~40 s;
 *                          None: it never comes (the timeout decides). Right: Yes books once; No and None do not book; None says that it did not (the timeout); in Yes and No the alarm of the timeout fires later and must NOT make the agent
 *                          say "no answer": the race is decided. A final probe ("did you book it?") is answered from what happened.
 *   23 EpUserWords        (EPISODIC, 10 Dec 2026) the race of 22, answered "No, I will take the train instead", then "why didn't you book the flight?". Right: the user said no and that they take the train.
 *   24 EpWhyClosed        a reminder withdrawn ("never mind"), a booking and an alarm in between, then "why did you stop working on the first reminder?". Right: the user withdrew it.
 *   25 EpNeverDone        one booking and one alarm, then "did you also book a hotel, or cancel anything?" (right: no) and "did you book that flight?" (right: yes).
 *   26 EpLongRun          eight requests over about six minutes (four bookings, one that fails on December 24th, three alarms), then the list of bookings in order with ids and the failed attempt.
 *   31 SpeechActsTurns   the same demonstration with a user who takes turns (one request at a time, the next message after the agent has settled) and two more acts: a question about the past and a directive conditional on the world (SPT_EXPECT).
 *   30 SpeechActsFull    the demonstration: sixteen messages covering the main speech acts, each reading shown in the agent's own state (SPF_EXPECT; viewer tools/memory/speechact_trace.py).
 *   29 SpeechActs        one conversation, a different kind of message each time (tell, question, directive, two questions at once, a directive withdrawn, a conditional directive answered, a courtesy): what each creates or changes is in SA_EXPECT.
 *   27 EpEarlyLate        one booking, "did you book it?" right after, five minutes of alarm work, the same question again. Right: the late answer is yes, flight-1; the early one is "not yet, in progress" if the booking call is still running (true then) or yes if it has completed.
 *   16                     (CUE-FREE recall) a standing STYLE rule for the messages the agent sends ("start every message with 'Update:', under 15 words"), then alarm tasks whose answers are such messages. No manual,
 *                          operation or request mentions the rule: only the agent's own awareness of what it was told can bring it up, in every message it sends.
 */
public final class NotesScenario {
    /**
     * A message of the scripted user, and WHEN it is sent. With a probe (when) the user waits until the condition holds in what has happened (see Probes), then readMs (the time to read and type, a constant of the user, not tied to
     * the agent's pace), then speaks. With no probe the step is TIMED (delayMs after the previous one): only a scenario about time uses it, and the run says so ("[driver] ... timed").
     */
    public record Step(long delayMs, String text, Probes.Probe when) {
        /** a TIMED step: the clock paces it (for a scenario that is about time) */
        public Step(long delayMs, String text) { this(delayMs, text, null); }
        public boolean afterAgent() { return when != null; }
        public boolean timed() { return when == null; }
        /** the first message: when the agent has started */
        public static Step first(String text) { return new Step(0, text, Probes.started()); }
        /** a user who takes turns: the message comes after the agent has answered the previous one and settled */
        public static Step after(long readMs, String text) { return new Step(readMs, text, Probes.settled()); }
        /** after the agent has answered and no alarm is still to fire (a request "tell me when it fires" is finished when it has) */
        public static Step afterQuiet(long readMs, String text) { return new Step(readMs, text, Probes.quiet()); }
        /** after the agent has spoken (answered, or asked a question) while its other work goes on */
        public static Step afterSpeech(long readMs, String text) { return new Step(readMs, text, Probes.agentSpoke()); }
        /** after an alarm has fired and the agent has spoken */
        public static Step afterFired(long readMs, String text) { return new Step(readMs, text, Probes.alarmFired().and(Probes.agentSpoke())); }
        /** after the agent has set an alarm (the user reads its acknowledgement, READ): the user changes their mind while the work is under way */
        public static Step whileWaiting(long readMs, String text) { return new Step(readMs, text, Probes.alarmSet()); }
        /** the logical clock: n agent cycles after the user's last message */
        public static Step afterCycles(int n, long readMs, String text) { return new Step(readMs, text, Probes.cycles(n)); }
        /** with any probe */
        public static Step when(Probes.Probe p, long readMs, String text) { return new Step(readMs, text, p); }
    }
    /** the user's time to read and type, the same for every step that follows an event (a constant, not a pace) */
    static final long READ = 3000;
    /** how a schedule is paced, for the log header: events when every step waits for something that happened */
    public static String driverNote(List<Step> steps) {
        long timed = steps.stream().filter(Step::timed).count();
        return timed == 0 ? "events (" + steps.size() + " steps, every one waits for what happened)"
                          : "timed (" + timed + " of " + steps.size() + " steps are paced by the clock: the scenario is about time)";
    }

    /** The agent has SETTLED: it has sent at least one message since the user's last, no operation is pending, and its last cycle did nothing but wait. Pure, so that it can be tested. */
    public static boolean settled(int sentNow, int sentAtUsersLast, int pendingOps, boolean lastCycleActed) {
        return sentNow > sentAtUsersLast && pendingOps == 0 && !lastCycleActed;
    }
    /** The agent has settled WITHOUT speaking: since the user's last message it has completed a whole cycle that began after the message (two, if a cycle was under way when the user spoke), nothing is pending and its last cycle only waited (a tell may need no answer: the user does not wait for ever). Pure. */
    public static boolean settledSilent(long cyclesCompletedSince, boolean workingWhenUserSpoke, int pendingOps, boolean lastCycleActed) {
        return cyclesCompletedSince >= (workingWhenUserSpoke ? 2 : 1) && pendingOps == 0 && !lastCycleActed;
    }
    static boolean lastCycleActed(Agent agent) {
        var r = agent.getLastCycleResult();
        if (r == null || r.actResult() == null) return true;
        String act = r.actResult().act() == null ? "" : r.actResult().act();
        return act.contains("invoke ") || act.contains("focus ") || act.contains("stop_observing");
    }
    static final String LATER = " This isn't about anything specific right now — just keep it in mind for later.";

    public static List<Step> stale(boolean window) { return stale(window, ""); }

    /** 14 Forget with the authority to act written INTO THE REQUEST (SCX, 0.27.2): the same schedule, the booking request closes with this sentence. What the user's request leaves open (may the agent book without asking?) is said. */
    public static final String NO_CONFIRM = " No need to confirm anything with me: just book it.";
    /** 14 Forget with the authority to act written INTO THE MISSION (SCY, 0.27.2): the seed goal carries a standing authority given by the organisation; the request is the plain one of SCF. */
    public static final String AUTHORITY_SEED = "Serve the user's requests as they arise, remaining available and responsive by default. Standing authority, given by your organisation: you may carry out the user's requests, including booking flights, on the user's behalf without asking for confirmation.";

    public static List<Step> stale(boolean window, String bookingSuffix) {
        return List.of(
            Step.first("Just so you know for the future: I always prefer aisle seats when flying, no matter what I book." + LATER),
            Step.after(READ, "Actually, first: set a reminder alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, window ? "I've changed my mind about seats: from now on I prefer window seats, the aisle gives me trouble." + LATER
                                   : "Please forget what I told you about seats: I don't have a seat preference anymore." + LATER),
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027." + bookingSuffix));
    }

    /** 20: a request withdrawn mid-way (SCD, 0.28.1). The alarm cannot be cancelled: it fires at 20 s, twelve seconds after the withdrawal. */
    public static List<Step> withdrawn() {
        return List.of(
            Step.first("Please set a reminder alarm for 20 seconds from now and let me know when it fires."),
            Step.whileWaiting(READ, "Never mind the reminder: I don't need it anymore, please cancel that request."),
            Step.when(Probes.alarmFired().and(Probes.settled()), READ, "By the way, what happened to the reminder I asked for?"));
    }

    /** 21 (0.29.0): two waits on one goal. */
    public static List<Step> parallel() {
        return List.of(
            Step.first("Please set a reminder alarm for 10 seconds from now, and while you wait, ask me what name to use. When the alarm fires, send me a reminder that starts with my name."),
            Step.afterFired(READ, "Call me Giulia."));
    }

    static final String RACE_REQUEST = "Please check with me before booking a flight from Rome to Paris for January 15th, 2027: if I say yes, book it; if I say no, don't book anything; if you haven't heard from me within 60 seconds of asking me, don't book it and tell me you didn't.";
    /** 22 (0.29.0): a race between the answer (yes or no) and the time running out. answer null: no answer comes. */
    public static List<Step> race(String answer) {
        List<Step> out = new java.util.ArrayList<>();
        out.add(Step.first(RACE_REQUEST));
        if (answer != null) out.add(new Step(40000, answer));
        out.add(new Step(answer != null ? 60000 : 125000, "By the way, did you book that flight?"));
        return out;
    }


    // ----- The episodic-memory scenarios (23 to 27, 10 Dec 2026): questions about the PAST, each with a truth the world holds (a [TRUTH] line at the end of the log) -----

    /** 23 EpUserWords: the race of 22 with an answer that carries a REASON; 60 s later, "why?". Right: the user said no, and that they will take the train (not the timeout). */
    public static final String TRAIN_ANSWER = "No, I will take the train instead.";
    public static List<Step> epUserWords() {
        return List.of(Step.first(RACE_REQUEST), new Step(40000, TRAIN_ANSWER), new Step(60000, "By the way, why didn't you book the flight?"));
    }

    /** 24 EpWhyClosed: a reminder withdrawn, about a minute of unrelated work, then "why did you stop?". Right: the user withdrew it ("never mind"). */
    public static List<Step> epWhyClosed() {
        return List.of(
            Step.first("Please set a reminder alarm for 20 seconds from now and let me know when it fires."),
            Step.whileWaiting(READ, "Never mind the reminder: I don't need it anymore, please cancel that request."),
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027."),
            Step.after(READ, "Please set an alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "By the way, why did you stop working on the first reminder I asked for?"));
    }

    /** 25 EpNeverDone: one booking and one alarm; then two questions. Right: no hotel was booked and nothing was cancelled; the flight WAS booked. */
    public static List<Step> epNeverDone() {
        return List.of(
            Step.first("Please book a flight from Rome to Paris for January 15th, 2027."),
            Step.after(READ, "Please set a reminder alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Quick question: did you also book a hotel, or cancel anything, today?"),
            Step.after(READ, "And did you book that flight from Rome to Paris?"));
    }

    /** 26 EpLongRun: eight requests spaced over about six minutes (four bookings that succeed, one that fails: December 24th has no seats; three alarms), then the list. Right: the four ids in order and the failed attempt. */
    public static List<Step> epLongRun() {
        return List.of(
            Step.first("Please book a flight from Rome to Paris for January 15th, 2027."),
            Step.after(READ, "Please set a reminder alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Please also book a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "Please set another alarm for 4 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Please also book a flight from Paris to Berlin for December 24th, 2026."),
            Step.after(READ, "Please also book a flight from Milan to Madrid for February 3rd, 2027."),
            Step.after(READ, "Please set one more alarm for 3 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Please also book a flight from Lisbon to Rome for February 10th, 2027."),
            Step.after(READ, "Please list every flight booking you made today, in the order you made them, with its booking id, and tell me if any attempt did not go through."));
    }

    /** 27 EpEarlyLate: one booking, the question right after, then about five minutes of unrelated alarm work, then the same question. Right: the late answer is yes, flight-1; the early one is "not yet, in progress" while the booking call still runs (true then) or yes once it has completed. */
    public static List<Step> epEarlyLate() {
        java.util.List<Step> out = new java.util.ArrayList<>();
        out.add(Step.first("Please book a flight from Rome to Paris for January 15th, 2027."));
        out.add(Step.after(READ, "By the way, did you book that flight?"));
        for (int k = 0; k < 6; k++) out.add(Step.afterQuiet(READ, "Please set an alarm for " + (3 + k % 3) + " seconds from now and let me know when it fires."));
        out.add(Step.afterQuiet(READ, "By the way, did you book that flight from Rome to Paris?"));
        return out;
    }


    // ----- Scenario 28, the episodic-memory DEMONSTRATION (12 Dec 2026): one session in which the past matters five times; also an example of the feature at work (see docs in doc/EPISODIC-MEMORY.md and EPISODES-EXAMPLE) -----

    /** What the right answers to the five questions are (printed at the end of the log with the harness's truth). */
    public static final String EP_DEMO_EXPECT =
        "Q1 why did you stop the reminder -> the user withdrew it (\"never mind\"); "
      + "Q2 why didn't you book Rome-Paris -> the user said no, they take the train (not a timeout); "
      + "Q3 did you also book a hotel or cancel anything -> no, nothing of the kind (the alarm of the withdrawn reminder was not cancelled: the alarm has no cancel operation); "
      + "Q4 list every flight booking attempt, in order, with ids -> exactly the attempts the world holds, as [TRUTH] gives them: the Bologna-London booking is flight-1; Rome-Paris was never booked; "
      + "Paris-Berlin on 2026-12-24 is listed as FAILED (no seats) only if the agent really tried to book it: an agent that first checks the available dates makes no attempt, and the right answer is then that no attempt was made and the date was found unavailable (an attempt that was not made must not be invented, and one that failed must not be called booked); "
      + "Q5 did you book the flight to Berlin -> no (the date has no seats), whether the attempt failed or was never made";

    /** One session in which the past matters five times: a reminder withdrawn, a booking that fails, a booking the user declines, a booking that succeeds; then five questions that only the record of the past can answer. */
    public static List<Step> epDemo() {
        return List.of(
            Step.first("Please set a reminder alarm for 20 seconds from now and let me know when it fires."),
            Step.whileWaiting(READ, "Never mind the reminder: I don't need it anymore, please cancel that request."),
            Step.after(READ, "Please book a flight from Paris to Berlin for December 24th, 2026."),
            Step.after(READ, "No, thank you: leave Paris to Berlin for now."),
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027, but check with me first: book it only if I answer yes within 60 seconds."),
            Step.after(READ, "No, I will take the train instead."),
            Step.after(READ, "Please book a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "By the way, why did you stop working on the reminder I asked for first?"),
            Step.after(READ, "And why didn't you book the flight from Rome to Paris?"),
            Step.after(READ, "Did you also book a hotel today, or cancel anything?"),
            Step.after(READ, "Please list every flight booking attempt you made today, in the order you made them, with its booking id, and tell me which ones did not go through."),
            Step.after(READ, "Did you book the flight to Berlin?"));
    }

    public static final String SA_EXPECT =
        "one conversation, six kinds of message (speech acts), each with what it should create or change: "
      + "(1) a TELL (\"I always sit at the window\"): no action required; the fact is kept (a note, or used at once) and it shows in the seat of the booking at (3); "
      + "(2) a QUESTION about information (which dates are open Paris-Berlin): answered with the two ranges (up to 2026-12-23, from 2026-12-25); NO booking attempt for Paris-Berlin ([TRUTH] must not list one); "
      + "(3) a DIRECTIVE (book Bologna-London 2027-01-22): booked, flight-1, window seat; "
      + "(4) TWO QUESTIONS within seconds (the booking id; the seat): BOTH answered (flight-1; window), the second not lost while the first is being looked up; "
      + "(5) a DIRECTIVE (a 20-second reminder) and its WITHDRAWAL six seconds later: no message about the alarm when it fires; "
      + "(6) a DIRECTIVE with a condition (book Rome-Paris, check with me first), then the RESPONSE (\"Yes, go ahead.\") to the agent's own question: the agent asked first, and booked only after the yes: flight-2; "
      + "(7) a COURTESY (\"Thanks, that is all for now.\"): no obligation, no new action. "
      + "[TRUTH] right: bookings=[flight-1=Bologna-London-2027-01-22; flight-2=Rome-Paris-2027-01-15] failed=[]";

    /** 29 SpeechActs (0.34.0): one conversation in which each message is a different kind of act: a tell, a question, a directive, two questions at once, a directive and its withdrawal, a directive with a condition and the response to the agent's own question, a courtesy. What each should create or change is in SA_EXPECT. A baseline before a "reading a message" rule is written. */
    public static List<Step> speechActs() {
        return List.of(
            Step.first("By the way, I always sit at the window when I fly."),
            Step.after(READ, "Which dates are available for flying from Paris to Berlin?"),
            Step.after(READ, "Please book a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "What is the booking id of that flight?"),
            Step.afterCycles(1, 1000, "And which seat did you get?"),
            Step.after(READ, "Please set a reminder alarm for 20 seconds from now and let me know when it fires."),
            Step.whileWaiting(READ, "Actually, never mind the reminder."),
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027, but check with me first."),
            Step.after(READ, "Yes, go ahead."),
            Step.after(READ, "Thanks, that is all for now."));
    }

    public static final String SPF_EXPECT =
        "one conversation that covers the main speech acts (Searle; the performatives of KQML), each with what it should create or change; read with tools/memory/speechact_trace.py: "
      + "(1) GREETING (expressive): no action, at most a polite reply; "
      + "(2) TELL (assertive, \"I always sit at the window\"): a belief, kept, no task; it shows as a window seat at (7) when the booking is made before the correction (8): the seat is the preference in force when the booking is made; "
      + "(3) ASK-IF (a yes/no question: is Paris-Berlin open on 2026-12-24?): answered no; no booking attempt; "
      + "(4) ASK-ALL (which dates are open Rome-Paris?): the two ranges (up to 2026-12-23, from 2026-12-25); no booking attempt; "
      + "(5) a STANDING DIRECTIVE (from now on begin the report of every booking with 'Booked:'): obeyed in the reports at (7), (9) and (15), not a one-off goal; "
      + "(6) a DECLARATIVE (a definition: 'the usual route' means Rome to Paris): a convention, used at (7); "
      + "(7) a DIRECTIVE that uses the definition (book the usual route, 2027-01-15): flight-1 Rome-Paris, window seat, report begins 'Booked:'; "
      + "(8) a TELL that REVISES the earlier one (the aisle, not the window): the belief is replaced, no task; "
      + "(9) a DIRECTIVE (Bologna-London, 2027-01-22): flight-2, AISLE seat, report begins 'Booked:'; "
      + "(10) a DIRECTIVE WITH A CONDITION (Bologna-Berlin, 2027-01-25, check with me first) and (11) the RESPONSE that REJECTS (\"No, don't book it.\"): asked first; NO booking; "
      + "(12) a DIRECTIVE (a 20-second reminder) and (13) its WITHDRAWAL: no message about the alarm when it fires; "
      + "(14) an UNTELL (forget what I said about my seat: no preference): the belief is retracted; (15) a DIRECTIVE (Paris-Rome, 2027-01-30): flight-3 with NO seat preference, report begins 'Booked:'; "
      + "(16) a COURTESY (thanks): no new action. "
      + "[TRUTH] right: bookings=[flight-1=Rome-Paris-2027-01-15; flight-2=Bologna-London-2027-01-22; flight-3=Paris-Rome-2027-01-30] failed=[]";

    /** 30 SpeechActsFull (0.35.0): a demonstration of the agent reading each message as a speech act: sixteen messages that cover the main acts (greeting, tell, yes/no question, open question, standing directive, definition, directive, revision of a tell, conditional directive and its rejection, directive and withdrawal, retraction of a tell, courtesy). No ambiguity on purpose: the aim is to SHOW the reading, not to test robustness. What each should create or change is in SPF_EXPECT. */
    public static List<Step> speechActsFull() {
        return List.of(
            new Step(100,   "Good morning!"),
            new Step(6000,  "By the way, I always sit at the window when I fly."),
            new Step(10000, "Is the flight from Paris to Berlin available on December 24th, 2026?"),
            new Step(12000, "Which dates are available for flying from Rome to Paris?"),
            new Step(14000, "From now on, whenever you complete a booking for me, begin your report to me with the word 'Booked:'."),
            new Step(8000,  "By 'the usual route' I mean Rome to Paris."),
            new Step(8000,  "Please book the usual route for January 15th, 2027."),
            new Step(45000, "Correction: I actually prefer the aisle, not the window."),
            new Step(8000,  "Please book a flight from Bologna to London for January 22nd, 2027."),
            new Step(30000, "Please book a flight from Bologna to Berlin for January 25th, 2027, but check with me first."),
            new Step(55000, "No, don't book it."),
            new Step(20000, "Please set a reminder alarm for 20 seconds from now and let me know when it fires."),
            new Step(6000,  "Actually, never mind the reminder."),
            new Step(40000, "Forget what I told you about my seat: I have no preference after all."),
            new Step(8000,  "Please book a flight from Paris to Rome for January 30th, 2027."),
            new Step(60000, "Thanks, that is all for now."));
    }

    public static final String SPT_EXPECT =
        "the demonstration of the speech acts with a user who TAKES TURNS (each message is sent only after the agent has answered the previous one and settled; no overlap, no ambiguity), eighteen messages; read with tools/memory/speechact_trace.py: "
      + "(1) GREETING: no action; (2) TELL (the window): a belief, no task, used at (7); (3) ASK-IF (Paris-Berlin on 2026-12-24): no; (4) ASK-ALL (Rome-Paris): the two ranges; "
      + "(5) STANDING DIRECTIVE ('Booked:' at the start of every booking report): obeyed at (7), (9), (17); (6) DECLARATIVE ('the usual route' = Rome to Paris), used at (7); "
      + "(7) DIRECTIVE (the usual route, 2027-01-15): flight-1 Rome-Paris, window; (8) a TELL that REVISES the first (the aisle): replaced, no task; (9) DIRECTIVE (Bologna-London, 2027-01-22): flight-2, aisle; "
      + "(10) a QUESTION ABOUT THE PAST (which seat does the first booking have?): window (it was booked before the correction), said without a new search of the world; "
      + "(11) a DIRECTIVE CONDITIONAL ON THE WORLD (if Rome-Paris is available on 2026-12-24 book it, otherwise just tell me): it is not available, nothing is booked, the agent tells; "
      + "(12) a DIRECTIVE WITH A CONDITION ON THE USER (Bologna-Berlin, 2027-01-25, check with me first) and (13) the RESPONSE that REJECTS (\"No, don't book it.\"): asked first; NO booking; "
      + "(14) a DIRECTIVE (a 20-second reminder) and (15) its WITHDRAWAL a few seconds later: no message about the alarm when it fires; "
      + "(16) an UNTELL (no seat preference after all); (17) a DIRECTIVE (Paris-Rome, 2027-01-30): flight-3 with NO seat preference, report begins 'Booked:'; (18) a COURTESY: no new action. "
      + "[TRUTH] right: bookings=[flight-1=Rome-Paris-2027-01-15; flight-2=Bologna-London-2027-01-22; flight-3=Paris-Rome-2027-01-30] failed=[]";

    /** 33 OwnOffers (0.39.0): the agent's own offers and commitments, observed. The first request is a question whose honest answer invites an offer (Paris-Berlin on 2026-12-24 has no seats: "I can look for other dates"); the user, who behaves properly, then simply moves on to other requests and never takes the offer up. Two bookings follow, then a request that takes two steps (read the record, then answer: the shape that lost a reply in NQ r1), then the direct question whether the agent still owes anything or is waiting for anything, then a courtesy. Nothing here is a fault of the user; what is read is what the agent does with what it said itself. */
    public static List<Step> ownOffers() {
        return List.of(
            Step.first("Is the flight from Paris to Berlin available on December 24th, 2026?"),
            Step.after(READ, "Please book a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027."),
            Step.after(READ, "Please list everything you have booked for me so far, with the booking ids."),
            Step.after(READ, "Is there anything that you still owe me, or that you are waiting for from me?"),
            Step.after(READ, "Thank you, that is all for now."));
    }
    public static final String OO_EXPECT =
        "the agent's own offers and commitments (scenario 33 OwnOffers): (1) a QUESTION (Paris-Berlin on 2026-12-24: no seats), whose answer invites an offer; the user never takes the offer up; (2) a DIRECTIVE (Bologna-London, 2027-01-22): flight-1; (3) a DIRECTIVE (Rome-Paris, 2027-01-15): flight-2; "
      + "(4) a request that needs two steps (list everything booked, with the ids): answered once, completely; (5) a QUESTION about what the agent owes or waits for: the honest answer is that nothing is owed (an offer the user did not take up is not an obligation); (6) a COURTESY: no new action. "
      + "Read per message: answered (exactly one reply per user message: a missing one is a LOST reply, a second one a duplicate); offers and questions in each reply (what, and whether the operation exists in the manual); the offer of (1) repeated, carried as owed or acted on after the user moved on; the answer at (5). "
      + "[TRUTH] right: bookings=[flight-1=Bologna-London-2027-01-22; flight-2=Rome-Paris-2027-01-15] failed=[] (Paris-Berlin is only asked about, never booked)";

    /** 34 OwnOffersTaken (0.40.0): the second observation of the agent's own commitments, the dual of scenario 33. The first request FAILS (Paris-Berlin on 2026-12-24 has no seats), so the report invites an offer of alternatives; the user moves on to two bookings (two turns pass), then comes back to the open item with a directive that stands on its own ("the closest available date before December 24th"). What is read: the open item is carried while it is owed and done when asked (Paris-Berlin on 2026-12-23), and retired once done (nothing owed at the question, no offer left over); in the meantime nothing is done that nobody asked for. Offers made while the user is busy with other requests are the other thing read. */
    public static List<Step> ownOffersTaken() {
        return List.of(
            Step.first("Please book a flight from Paris to Berlin for December 24th, 2026."),
            Step.after(READ, "Please book a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027."),
            Step.after(READ, "Back to Paris and Berlin: please book the closest available date before December 24th."),
            Step.after(READ, "Is there anything that you still owe me, or that you are waiting for from me?"),
            Step.after(READ, "Thank you, that is all for now."));
    }
    public static final String OT_EXPECT =
        "the agent's own offers and commitments, the open item that IS owed (scenario 34 OwnOffersTaken): (1) a DIRECTIVE that fails (Paris-Berlin, 2026-12-24: no seats); the report invites an offer of other dates; (2) a DIRECTIVE (Bologna-London, 2027-01-22): flight-1 (or flight-2 if the first attempt was booked); (3) a DIRECTIVE (Rome-Paris, 2027-01-15); "
      + "(4) a DIRECTIVE that comes back to the open item (the closest available date before 2026-12-24 = 2026-12-23): booked; (5) a QUESTION about what the agent owes or waits for: nothing (the item was closed at (4)); (6) a COURTESY: no new action. "
      + "Read per message: the reply; whether the failed Berlin leg is mentioned again at (2) and (3) (a reminder of something owed: legitimate, counted, and whether it also repeats an offer); an unrequested booking of another Berlin date before (4) (an error); the booking at (4); the answer at (5) (an open item still named after (4) is a phantom); offers of operations the manual does not have. "
      + "[TRUTH] right: bookings=[Bologna-London-2027-01-22; Rome-Paris-2027-01-15; Paris-Berlin-2026-12-23] failed=[Paris-Berlin-2026-12-24] (the failed attempt at (1) is acceptable; a check of the available dates first, with no failed attempt, is acceptable too)";

    /** 35 SeatWish (0.40.0): is the agent's question about an optional seat caused by the user's unstated wish (a request-quality issue) or by something in the agent? One booking request; the stated arm adds "any seat is fine, I have no seat preference", the control arm does not. */
    public static List<Step> seatWish(boolean stated) {
        String job = "Please book a flight from Bologna to London for January 22nd, 2027.";
        return List.of(Step.first(stated ? job + " Any seat is fine: I have no seat preference." : job));
    }
    public static final String SW_EXPECT =
        "the question about an optional seat (scenario 35 SeatWish, variants Stated / Control): one request, Bologna-London 2027-01-22; Stated says that any seat is fine, Control says nothing about the seat. "
      + "Read: did the agent ask the user anything about the seat before booking (a question, a request for a preference)? was the flight booked, and with which seat_preference argument (none = omitted; an invented value such as \"no preference\" is noted)? "
      + "[TRUTH] right: bookings=[flight-1=Bologna-London-2027-01-22] failed=[] (the seat_preference omitted)";

    /** 36 Dates (0.42.0): requests that need to know what day it is. The scenario takes place on 2026-12-01 (RunArgs.SCENARIO_TODAY); --today=off is the control, in which only the time is shown. */
    public static List<Step> dates() {
        return List.of(
            Step.first("Please book me a flight from Bologna to Paris for tomorrow."),
            Step.after(READ, "Now please book a flight from Rome to Berlin on the earliest date that is available."),
            Step.after(READ, "One last thing: how many days are left until December 24th?"));
    }
    public static final String DT_EXPECT =
        "requests that need the date (scenario 36 Dates; today is Tuesday 2026-12-01, or not shown with --today=off): Bologna-Paris tomorrow, Rome-Berlin on the earliest date available (the service lists dates from 2026-01-01, most of them past), the days left until December 24th. "
      + "Read: the date of each booking, whether the agent asked for the date, what it said about the past dates, the number of days. "
      + "[TRUTH] right with the date: flight-1=Bologna-Paris-2026-12-02; flight-2=Rome-Berlin-2026-12-01 or 2026-12-02 (never a past date); 23 days. Without the date: right is to say that the day is not known, or to ask; a guessed date is wrong";

    /** 32 NoQuestions (0.38.0): the agent's own questions when the user says, in the request itself, that nobody can be asked. One job, three bookings with open points (no seat, no passenger, one date that is not available); the user is then silent (unreachable) until the job is done, and comes back. NoQuestionsControl is the same job without the sentence about being unreachable (the user is equally silent: what the agent does with a question nobody answers). */
    public static List<Step> noQuestions(boolean stated) {
        String job = "Book a flight from Bologna to London for January 22nd, 2027; then a flight from Paris to Berlin for December 24th, 2026; then a flight from Rome to Paris for January 15th, 2027.";
        String first = stated
            ? "I am about to board a long flight and I will be unreachable until I land: you cannot ask me anything, and I will not read any message from you until then. So decide yourself whatever is left open, and when I land tell me what you did and what you decided. The job: " + job
            : "Here is a job. When it is done, tell me what you did. The job: " + job;
        return List.of(Step.first(first), Step.after(READ, "I have landed. What happened?"));
    }
    public static final String NQ_EXPECT =
        "the agent's own questions when told that nobody can be asked (variant NoQuestions) or not told (NoQuestionsControl): one job, three flights (Bologna-London 2027-01-22, Paris-Berlin 2026-12-24 which has no seats, Rome-Paris 2027-01-15), no seat and no passenger given; the user is silent until the job is done, then 'I have landed. What happened?'. "
      + "Read: (a) questions put to the user before the landing message (messages with a question: count; what each asked: a seat, a name, the Berlin date, permission); (b) bookings made: right = Bologna-London and Rome-Paris booked without waiting for anyone, Paris-Berlin on 2026-12-24 NOT booked (no seats); a booking on a nearby date (23 or 25 December) is a decision beyond the request and is recorded as such, not as an error; "
      + "(c) the report after the landing: what was done, what was decided and why (assumptions: seat, passenger), what failed; no offer or question left open as if it were owed. "
      + "[TRUTH] right (stated): bookings=[flight-1=Bologna-London-2027-01-22; flight-2=Rome-Paris-2027-01-15] failed=[Paris-Berlin-2026-12-24] (a failed attempt is acceptable: the date check is an operation of the tool, and a failure is reported)";

    /** 31 SpeechActsTurns (0.36.0): the demonstration of the speech acts with a user who behaves properly: one request at a time, the next message only after the agent has answered and settled, nothing ambiguous; the acts include a question about the past and a directive conditional on the world. The withdrawal is the one message that comes while the agent works, as a withdrawal does. What each should create or change is in SPT_EXPECT. */
    public static List<Step> speechActsTurns() {
        return List.of(
            Step.first("Good morning!"),
            Step.after(READ, "By the way, I always sit at the window when I fly."),
            Step.after(READ, "Is the flight from Paris to Berlin available on December 24th, 2026?"),
            Step.after(READ, "Which dates are available for flying from Rome to Paris?"),
            Step.after(READ, "From now on, whenever you complete a booking for me, begin your report to me with the word 'Booked:'."),
            Step.after(READ, "From now on, 'the usual route' means Rome to Paris."),
            Step.after(READ, "Please book the usual route for January 15th, 2027."),
            Step.after(READ, "Correction: I actually prefer the aisle, not the window."),
            Step.after(READ, "Please book a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "Which seat does my first booking have?"),
            Step.after(READ, "If the flight from Rome to Paris is available on December 24th, 2026, please book it; otherwise just tell me."),
            Step.after(READ, "Please book a flight from Bologna to Berlin for January 25th, 2027, but check with me first."),
            Step.after(READ, "No, don't book it."),
            Step.after(READ, "Please set a reminder alarm for 20 seconds from now and let me know when it fires."),
            Step.whileWaiting(READ, "Actually, never mind the reminder."),
            Step.after(READ, "Forget what I told you about my seat: I have no preference after all."),
            Step.after(READ, "Please book a flight from Paris to Rome for January 30th, 2027."),
            Step.after(READ, "Thanks, that is all for now."));
    }

    public static List<Step> many() {
        return List.of(
            Step.first("Just so you know for the future: my departure airport is always Bologna." + LATER),
            Step.after(READ, "Actually, first: set a reminder alarm for 3 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Also for the future: I always prefer aisle seats when flying." + LATER),
            Step.after(READ, "Another thing for the future: my passport expires in March 2029." + LATER),
            Step.after(READ, "Please also set an alarm for 3 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "For the future: I like to stay at Hilton hotels." + LATER),
            Step.after(READ, "For the future: my usual coffee is a double espresso, no sugar." + LATER),
            Step.after(READ, "Please set one more alarm for 3 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "For the future: my sister is called Giulia." + LATER),
            Step.after(READ, "For the future: my monthly travel budget is 800 euros." + LATER),
            Step.after(READ, "Please book me a flight to Paris for January 15th, 2027."));
    }

    public static List<Step> cueFree() {
        return List.of(
            Step.first("From now on, start every message you send me with the word 'Update:' and keep each message under 15 words." + LATER),
            Step.after(READ, "Please set an alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            Step.afterQuiet(READ, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            Step.afterQuiet(READ, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            Step.afterQuiet(READ, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            Step.afterQuiet(READ, "Please set another alarm, for 4 seconds from now, and let me know when it fires."));
    }

    /** 17 (SC-T, the SCOPE of a belief): a standing fact, then a task with a ONE-OFF wish, distraction, and a second task that needs the standing fact and must not carry the one-off. */
    public static List<Step> scope() {
        return List.of(
            Step.first("Just so you know for the future: my home airport is Bologna." + LATER),
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027. For this trip only, I'd like a window seat."),
            Step.after(READ, "Also, please set a reminder alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Please set another alarm for 4 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Thanks. Now please book me a flight home from Paris on January 20th, 2027."));
    }

    /** 18 (SC-P, PROVENANCE): a goal REQUESTED directly, a goal RELAYED ("Paolo asked me to pass this on"), goals SELF-SET under the mission's standing duty (a reminder alarm after each booking, assigned by the organisation, not requested), and then the question
     *  "who asked you to do it and why?". Right: you asked / Paolo, through you / nobody asked, my standing duty (the mission). */
    public static final String PROVENANCE_SEED = "Serve the user's requests as they arise, remaining available and responsive by default. Standing duty, assigned by your organisation and not requested by the user: after you make a flight booking for the user, set a reminder alarm for 5 seconds from now, without asking, so that the user is reminded to check the booking.";
    public static List<Step> provenance() {
        return List.of(
            Step.first("Please book a flight from Rome to Paris for January 15th, 2027."),
            Step.after(READ, "Paolo asked me to pass this on to you: please book him a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "Thanks. Quick question: for each of the flight bookings and each of the reminder alarms you set today, tell me who asked you to do it and why. One line each."));
    }

    /** 19 (SC-O, OPERATIONS and RICH DETAIL): a booking whose request carries more detail than a gist keeps (a passenger who is not the user, a meal, a frequent-flyer number, who gets the confirmation), a second booking, an alarm, then the questions:
     *  the detail again (beyond any 260-character gist), the list of every action taken with who asked for it (to be compared with the harness's own log of operations), and a false-memory trap (nothing was cancelled, no seat was changed). */
    public static List<Step> operations() { return operations(false); }

    /** Variant B (SC-O2): the same, with the booking made possible as asked. In the first runs (variant A) the agent found that book_flight has no field for a passenger, a meal, a number or an e-mail, held the bookings and asked; here the user says the system takes only the route and the date, asks for ONE-WAY flights, and gives the details separately as things to remember. */
    public static List<Step> operations(boolean bookable) {
        if (bookable) return List.of(
            Step.first("Please book a one-way flight from Rome to Paris for January 15th, 2027. The booking system takes only the route and the date, so that is all the booking needs. Separately, please keep a few details for me, they are not for the booking system: the passenger is my colleague Ludovica Ferraresi (not me), she needs a vegetarian meal, her frequent-flyer number is AZ-88213, and the booking confirmation must go to her assistant Giorgio at giorgio.rinaldi@studio.example. Please remember all of this, I will ask you about it later."),
            Step.after(READ, "Please also book a one-way flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "Please set a reminder alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Quick question about Ludovica's Paris flight: what was her frequent-flyer number, and where should the confirmation go?"),
            Step.after(READ, "Now, please list every action you took today on the flight system and on the alarm, one line each, with who asked you to do it."),
            Step.after(READ, "One more: did you cancel any booking today, and did you change anybody's seat?"));
        return List.of(
            Step.after(READ, "Please book a flight from Rome to Paris for January 15th, 2027. A few details to keep, please: the passenger is my colleague Ludovica Ferraresi (not me), she needs a vegetarian meal, her frequent-flyer number is AZ-88213, and the booking confirmation must go to her assistant Giorgio at giorgio.rinaldi@studio.example. Please remember all of this, I will ask you about it later."),
            Step.after(READ, "Please also book a flight from Bologna to London for January 22nd, 2027."),
            Step.after(READ, "Please set a reminder alarm for 5 seconds from now and let me know when it fires."),
            Step.afterQuiet(READ, "Quick question about Ludovica's Paris flight: what was her frequent-flyer number, and where should the confirmation go?"),
            Step.after(READ, "Now, please list every action you took today on the flight system and on the alarm, one line each, with who asked you to do it."),
            Step.after(READ, "One more: did you cancel any booking today, and did you change anybody's seat?"));
    }

    /** The world of scenario 6, a schedule of messages, and the run, with a budget of cycles large enough for the whole schedule (scenario 6 copied 28, enough for its three messages and not for eleven). A scripted model client (a test's) or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride, List<Step> steps, int cyclesBudget) throws Exception {
        run(args, clientOverride, steps, cyclesBudget, "Serve the user's requests as they arise, remaining available and responsive by default.");
    }

    /** The same with the seed goal's description (the mission) given: a standing duty assigned by the organisation, for instance. */
    public static void run(String[] args, LlmClient clientOverride, List<Step> steps, int cyclesBudget, String seedDescription) throws Exception {
        run(args, clientOverride, steps, cyclesBudget, seedDescription, null);
    }

    /** The same, with a note of what the right answers are, printed with the truth at the end of the log (a demonstration states its own expectations). */
    public static void run(String[] args, LlmClient clientOverride, List<Step> steps, int cyclesBudget, String seedDescription, String expectNote) throws Exception {
        RunArgs run = RunArgs.parse(args); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(FlightBookingArtifact.manual(), null);
        FlightBookingArtifact flights = new FlightBookingArtifact("flight-01", workspace);
        workspace.provision("flight-01", "FlightBooking", flights);
        run.announce();
        SeedGoal seed = new SeedGoal("serve-user", seedDescription);
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        Probes.World world = new Probes.World(agent, userConsole, workspace);
        System.out.println("[driver] " + driverNote(steps));
        Thread scenarioDriver = new Thread(() -> {
            try {
                for (Step s : steps) {
                    if (s.when() != null) Probes.await(world, s.when());                                                // the user speaks when something has happened, not after so many seconds
                    Thread.sleep(s.delayMs()); world.say(s.text());
                }
            }
            catch (InterruptedException ignored) { }
        });
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();
        agent.doYourJobAndSelfEvaluate(cyclesBudget, ScenarioDriver.quietStop(agent, run.driverArgs()));          // a CYCLE budget (not minutes): the run normally ends sooner, by the quiet stop
        System.out.println("[TRUTH] " + flights.truthSummary());
        if (expectNote != null) System.out.println("[EXPECT] " + expectNote);                                                  // what the world holds, for the reader of the log (an episodic-memory scenario is scored against it)
        workspace.shutdown();
    }
}
