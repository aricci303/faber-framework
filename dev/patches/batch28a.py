# Step 2a of the WAIT refinement (0.25.0): the timed WAIT, opt-in -Dfaber.timedwait=on (needs -Dfaber.idle=empty)
import re
def sub(path, old, new, count=1):
    t = open(path, encoding='utf-8').read()
    assert t.count(old) == count, (path, old[:70], t.count(old))
    open(path, 'w', encoding='utf-8').write(t.replace(old, new))

java = r'''package faber.agent;

import org.json.JSONObject;

/**
 * The TIMED WAIT (0.25.0, opt-in: -Dfaber.timedwait=on, which needs -Dfaber.idle=empty). Step 2a of the refinement of WAIT (dev/design/WAIT-and-pending-triggers.md): a WAIT is something the agent does now,
 * {"kind": "WAIT", "seconds": N}: let up to N seconds pass (1 to 300) and start the next turn then, or earlier on what wakes an agent (a failure, a message, an event that a pending trigger names; the own
 * successful completions and confirmations of a batch it closes are held, as before). It is the last action of the turn, alone or after INVOKEs, FOCUSes and STOP_OBSERVINGs. A WAIT without seconds is still
 * accepted (an alias: the 30 s of before, with a console notice when it closes a batch; alone it is the turn with no action, as in step 1). The wait for an EVENT is not an action: it is the turn with no action
 * and a registered trigger (step 1). The prompt variant replaces, each exactly once, the sentences of the prompt of step 1 that speak of the shape of WAIT and of its duration.
 */
public final class TimedWait {
    private TimedWait() {}
    public static boolean on() { return "on".equals(System.getProperty("faber.timedwait")); }
    public static final int MIN_SECONDS = 1, MAX_SECONDS = 300;

    /** The seconds of a WAIT: -1 when it has none (the alias); an IllegalStateException with a message the model can act on when they are not a whole number from 1 to 300. */
    public static int seconds(JSONObject wait) {
        if (!wait.has("seconds") || wait.isNull("seconds")) return -1;
        Object v = wait.get("seconds");
        double d;
        if (v instanceof Number) d = ((Number) v).doubleValue();
        else { try { d = Double.parseDouble(String.valueOf(v).trim()); } catch (NumberFormatException e) { d = Double.NaN; } }
        if (Double.isNaN(d) || d != Math.rint(d) || d < MIN_SECONDS || d > MAX_SECONDS)
            throw new IllegalStateException("The seconds of a WAIT must be a whole number from " + MIN_SECONDS + " to " + MAX_SECONDS + " (a longer delay, or a date, is an alarm: alarm-01): " + wait);
        return (int) d;
    }

    private static final String[][] EDITS = {
        {"  {\"kind\": \"WAIT\"}     (only as the LAST entry of a batch, below: it takes no parameters and no goal_id)\n\nA turn with no action is not a WAIT: leave <actions> empty. Waiting is\nnever itself parameterized by a duration: if you need to be woken by a\ndeadline rather than only by whatever arrives next, that is what alarm-01\nis for: set_alarm before you end a turn with no action, exactly like any\nother commitment you make before waiting on it.",
         "  {\"kind\": \"WAIT\", \"seconds\": <a whole number from 1 to 300>}     (always the LAST action of the turn; no goal_id)\n\nWAIT is a timed pause, something you do now: take no other action for up to\n`seconds` seconds, and the next turn starts when they have passed, or earlier\nif something arrives that matters to you (a failure, a message, an event that\na pending trigger of yours names). Use it when what you need is a moment, not\nan event: a result that usually comes within seconds and that nothing names, a\nstate you want to look at again shortly. If what you wait for is an event, do\nnot wait with an action: write it in your plan, register its trigger, and end\nthe turn with no action (leave <actions> empty). For a date, a time of day or\na delay that outlives this turn, set an alarm (alarm-01): an alarm is a\ncommitment to be notified, set with set_alarm like any other commitment you\nmake before ending a turn; a WAIT is a pause of at most 300 seconds."},
        {"WAIT can be batched in one way only: **as the last action of a batch**,\n[INVOKE or FOCUS or STOP_OBSERVING, ..., WAIT]. It says that, after these\nactions, you have nothing to do until something new arrives. Their results",
         "WAIT can follow other actions in one way only: **as the last action of a batch**,\n[INVOKE or FOCUS or STOP_OBSERVING, ..., WAIT]. It says that, after these\nactions, you have nothing to do for up to `seconds` seconds. Their results"},
        {"you see it together with the next event (or after a\ntimeout), whereas a failure wakes you at once.",
         "you see it together with the next event (or when the\nseconds have passed), whereas a failure wakes you at once."},
        {"by acting (INVOKE, FOCUS, STOP_OBSERVING),",
         "by acting (INVOKE, FOCUS, STOP_OBSERVING, or a timed WAIT),"},
        {"waiting is never itself parameterized by a duration (see the shape of WAIT, in Actions).",
         "a WAIT is a pause of at most 300 seconds (see WAIT, in Actions); a date, a time of day or a longer delay is perceived only through an alarm."}
    };

    /** The prompt of step 1 with the sentences about the shape and the duration of WAIT replaced; every one of them must be found exactly once. */
    public static String apply(String t) {
        if (!on()) return t;
        if (!IdleTurn.on()) throw new IllegalStateException("-Dfaber.timedwait=on needs -Dfaber.idle=empty: the timed WAIT is written for the prompt with the turn with no action");
        for (String[] e : EDITS) {
            int i = t.indexOf(e[0]);
            if (i < 0 || i != t.lastIndexOf(e[0])) throw new IllegalStateException("the timed-wait variant: a sentence of the prompt was not found exactly once: " + e[0].substring(0, Math.min(60, e[0].length())));
            t = t.replace(e[0], e[1]);
        }
        return t;
    }
}
'''
open('src/main/java/faber/agent/TimedWait.java', 'w', encoding='utf-8').write(java)

sub('src/main/java/faber/agent/SystemPrompt.java', 'faber.agent.IdleTurn.apply(closingReason(notebookVariant(t)))', 'faber.agent.TimedWait.apply(faber.agent.IdleTurn.apply(closingReason(notebookVariant(t))))')
sub('src/main/java/faber/run/RunArgs.java', '", idle=" + (faber.agent.IdleTurn.on() ? "empty" : "wait"));', '", idle=" + (faber.agent.IdleTurn.on() ? "empty" : "wait") + ", timedwait=" + (faber.agent.TimedWait.on() ? "on" : "off"));')

P = 'src/main/java/faber/agent/PlanResult.java'
sub(P, '            String actionGoalId = optStr(parsed, "goal_id");\n            actions.add(new ActionInfo(kind, actionGoalId, parsed));',
       '            if (kind == ActionKind.WAIT && TimedWait.on()) TimedWait.seconds(parsed);          // 0.25.0 (opt-in): the seconds of a timed WAIT, refused with the reason when they are not a whole number from 1 to 300\n            String actionGoalId = optStr(parsed, "goal_id");\n            actions.add(new ActionInfo(kind, actionGoalId, parsed));')

A = 'src/main/java/faber/agent/AgentArchitecture.java'
sub(A, 'boolean committedToWait) {}', 'boolean committedToWait,\n\t\t\tlong waitMillis) {}')
sub(A, 'currentPercepts = eventQueue.awaitWake(PERCEPT_TIMEOUT, p ->', 'currentPercepts = eventQueue.awaitWake(currentActResult.waitMillis() > 0 ? currentActResult.waitMillis() : PERCEPT_TIMEOUT, p ->')
sub(A, 'boolean committedToWait = false;', 'boolean committedToWait = false;\n\t\tlong waitMillis = 0;          // a timed WAIT (0.25.0, opt-in): the seconds it asks, otherwise the safety timeout')
sub(A, '''				if (IdleTurn.on() && !impliedIdle && currentPlanResult.getActions().size() == 1) System.out.println(''', '''				int waitSeconds = TimedWait.on() && !impliedIdle ? TimedWait.seconds(content) : -1;
				if (waitSeconds > 0) waitMillis = waitSeconds * 1000L;
				else if (TimedWait.on() && !impliedIdle && currentPlanResult.getActions().size() > 1) System.out.println("[WAIT] the model closed a batch with a WAIT that has no seconds where the prompt in force asks for them (accepted: the safety timeout of 30 s applies)");
				if (IdleTurn.on() && !impliedIdle && waitSeconds < 0 && currentPlanResult.getActions().size() == 1) System.out.println(''')
sub(A, 'actDescriptions.add(impliedIdle ? IdleTurn.LOG_IDLE : "wait");', 'actDescriptions.add(impliedIdle ? IdleTurn.LOG_IDLE : waitSeconds > 0 ? "wait " + waitSeconds + "s" : "wait");')
sub(A, 'new ActResult(String.join("\\n", actDescriptions), committedToWait);', 'new ActResult(String.join("\\n", actDescriptions), committedToWait, waitMillis);')

V = 'verify/src/golden/NotesScenariosCheck.java'
sub(V, 'int focusWake = 0, waitBatches = 0;', 'int timedWaits = 0;          // WAITs written with seconds (faber.timedwait=on)\n    int focusWake = 0, waitBatches = 0;')
sub(V, 'if (setAlarm && fired == 0) { acts.add("{\\"kind\\":\\"WAIT\\",\\"goal_id\\":\\"" + GOAL + "\\"}");', 'if (setAlarm && fired == 0) { if ("on".equals(System.getProperty("faber.timedwait"))) { acts.add("{\\"kind\\":\\"WAIT\\",\\"seconds\\":2}"); timedWaits++; } else acts.add("{\\"kind\\":\\"WAIT\\",\\"goal_id\\":\\"" + GOAL + "\\"}");')
sub(V, 'if ("empty".equals(System.getProperty("faber.idle"))) { if (c.idleTurns < 1)', 'if ("on".equals(System.getProperty("faber.timedwait")) && mode.equals("focuswait")) { if (c.timedWaits < 1) bad.add("no WAIT with seconds was written"); else what += "; " + c.timedWaits + " timed WAITs (seconds)"; }\n        if ("empty".equals(System.getProperty("faber.idle"))) { if (c.idleTurns < 1)')
print("batch28a applied")
