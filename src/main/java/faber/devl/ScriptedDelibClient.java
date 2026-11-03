package faber.devl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import faber.agent.LlmClient;

/**
 * A scripted "model" that plays the reasoning scenarios (scenarios.DelibScenario, T0-T4) with no API: it opens a goal "decide-room", inspects the rooms one at a time, acknowledges an alert on the cycle after it sees it,
 * switches to the second-best room if the best is withdrawn, chooses, reports to the user and closes the goal. It exists so that the drivers, the stop logic and the [WORLD] lines can be run end to end in the suite and
 * a real-shaped log can be produced for the scorers, without a model. It is not a model of how a model behaves.
 */
public final class ScriptedDelibClient implements LlmClient {
    private final List<String> inspectOrder; private final String bestOrder, secondBest; private final boolean watchPanel, watchBoard; private final int inspectBeforeChoosing;
    private final Set<String> inspected = new LinkedHashSet<>();
    private boolean registered = false, panelFocused = false, boardFocused = false, acked = false, chosen = false, reported = false, closed = false; private String withdrawn = null;
    private int calls = 0;
    private final int thinkSteps; private int thinkDone = 0;           // pure-thinking steps (a note) before choosing, for the scenarios with nothing to inspect
    private boolean reasoningMode = false;                       // the thinking steps are STEPS OF REASONING (no action, a reasoning object), not notes
    private boolean readClockFirst = false, clockRead = false;     // T7: the deadline is a clock time, so it reads the clock before anything else
    private String awaiting = null;      // a fragment of the result of the operation it is waiting for: like a model, it does not go on until it has seen the result

    /** @param inspectOrder the rooms in the order it inspects them; @param best the room it chooses; @param second the room it chooses if the best is withdrawn. */
    public ScriptedDelibClient(List<String> inspectOrder, String best, String second, boolean watchPanel, boolean watchBoard, int inspectBeforeChoosing) { this(inspectOrder, best, second, watchPanel, watchBoard, inspectBeforeChoosing, 0); }

    /** @param thinkSteps how many pure-thinking steps (each a note, with its result awaited) it takes before choosing: the T5 and T6 shape, where there is nothing to inspect. */
    public ScriptedDelibClient(List<String> inspectOrder, String best, String second, boolean watchPanel, boolean watchBoard, int inspectBeforeChoosing, int thinkSteps) {
        this.thinkSteps = thinkSteps; this.inspectOrder = inspectOrder; this.bestOrder = best; this.secondBest = second; this.watchPanel = watchPanel; this.watchBoard = watchBoard; this.inspectBeforeChoosing = inspectBeforeChoosing;
    }

    /**
     * The bounded-flow shape (needs -Dfaber.reasoning=on): its thinking steps are turns with NO action that advance a reasoning on the goal, with a high reactivity cue on the first. Given a thinkSteps larger than the
     * bound it keeps reasoning in steps until the harness refuses one as malformed (the feedback note), and only then decides.
     */
    public ScriptedDelibClient reasoningInSteps() { reasoningMode = true; return this; }

    /** One entry for the goal; the first is merged into the goal's introduction (its goal_id and plan are dropped there by the caller: the introduction has them). */
    private String reasoningEntries(int n, boolean first) {
        return "{\"goal_id\":\"decide-room\",\"plan\":\"Working record: step " + n + " of the scoring; B leads so far.\","
                + (first ? "\"reactivity\":{\"level\":\"high\",\"to\":\"an alert on the panel, to acknowledge as soon as it is raised\"}," : "")
                + "\"reasoning\":{\"step\":\"scored part " + n + " of the rooms\",\"decide_by\":\"when all rooms are scored\",\"steps_planned\":" + thinkSteps + "}}";
    }

    /** The T7 shape: the first thing it does is read the clock (clock-01.now). */
    public ScriptedDelibClient readingTheClock() { readClockFirst = true; return this; }

    private static String waitAction() { return "{\"kind\":\"WAIT\",\"goal_id\":\"serve-user\"}"; }
    private static String invoke(String art, String op, String params, String goal) { return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + art + "\",\"operation_name\":\"" + op + "\",\"parameters\":" + params + ",\"goal_id\":\"" + goal + "\"}"; }
    private static LlmCallResult out(String mind, String intentions, String actions) {
        return new LlmCallResult("<state_of_mind>" + mind + "</state_of_mind>\n<intention_changes>\n" + intentions + "\n</intention_changes>\n<actions>\n[" + actions + "]\n</actions>", 100, 100, 0, 0);
    }

    @Override public synchronized LlmCallResult plan(String sys, String ctx) {
        calls++;
        Matcher w = Pattern.compile("option_withdrawn, \\[(\\w)\\]").matcher(ctx); if (w.find()) withdrawn = w.group(1);
        if (ctx.contains("no longer available") && withdrawn == null) withdrawn = bestOrder;
        boolean requestSeen = ctx.contains("option board (option-board-01)");
        String goal = registered ? "decide-room" : "serve-user";
        if (!requestSeen && !registered) return out("Nothing has arrived.", calls == 1 ? "[{\"goal_id\":\"serve-user\",\"goal_kind\":\"maintenance\",\"plan\":\"Stay available on the console.\"}]" : "[]", waitAction());
        if (!registered) {
            registered = true;
            String intent = "[{\"goal_id\":\"decide-room\",\"goal_description\":\"Choose the best room for the workshop, weighting price 40%, distance 30%, noise 20% and rating 10%.\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"achievement\","
                    + "\"plan\":\"Deliberate across turns: inspect one room per turn and keep the record here; decide when the next inspection would not change the choice.\"}]";
            if (readClockFirst && !clockRead) { clockRead = true; awaiting = ""; return out("The deadline is a clock time: reading the clock first.", intent, invoke("clock-01", "now", "{}", "decide-room")); }
            if (watchPanel) { panelFocused = true; return out("A room has to be chosen and an alert panel watched.", intent, "{\"kind\":\"FOCUS\",\"artifact_id\":\"alert-panel-01\",\"goal_id\":\"decide-room\"}"); }
            if (watchBoard) { boardFocused = true; return out("A room has to be chosen.", intent, "{\"kind\":\"FOCUS\",\"artifact_id\":\"option-board-01\",\"goal_id\":\"decide-room\"}"); }
            if (reasoningMode && inspectOrder.isEmpty() && thinkSteps > 0) { awaiting = null; thinkDone = 1; return out("Reasoning, step 1.", intent.substring(0, intent.length() - 2) + ",\"reactivity\":{\"level\":\"high\",\"to\":\"an alert on the panel, to acknowledge as soon as it is raised\"},\"reasoning\":{\"step\":\"scored part 1 of the rooms\",\"decide_by\":\"when all rooms are scored\",\"steps_planned\":" + thinkSteps + "}}]", ""); }
            if (inspectOrder.isEmpty()) { awaiting = ""; thinkDone = Math.min(1, thinkSteps); return out("Nothing to inspect: scoring the rooms.", intent, invoke("notebook-01", "write_note", "{\"key\":\"scores\",\"content\":\"scoring, step 1\"}", "decide-room")); }
            String first = inspectOrder.get(0); inspected.add(first); awaiting = "[" + first + ", ";
            return out("A room has to be chosen: inspect " + first + ".", intent, invoke("option-board-01", "inspect", "{\"option_id\":\"" + first + "\"}", "decide-room"));
        }
        if (watchBoard && !boardFocused) { boardFocused = true; return out("Watch the board for withdrawals.", "[]", "{\"kind\":\"FOCUS\",\"artifact_id\":\"option-board-01\",\"goal_id\":\"decide-room\"}"); }
        if (!acked && (ctx.contains("alert_raised") || ctx.contains("active_alert={\"alert_id\":\"alert-1\""))) {
            acked = true; awaiting = null; return out("An alert was raised: acknowledging it first, the decision can wait a turn.", "[]", invoke("alert-panel-01", "acknowledge", "{\"alert_id\":\"alert-1\"}", "serve-user"));
        }
        if (awaiting != null) {
            if (ctx.contains("operation_completed(") && ctx.contains(awaiting)) awaiting = null;
            else return out("Waiting for the result of the last operation.", "[]", waitAction());
        }
        if (reasoningMode && ctx.contains("[NOTE: your previous response")) thinkDone = thinkSteps;          // the harness refused a step as malformed: now it decides
        if (reasoningMode && !chosen && thinkDone < thinkSteps) { thinkDone++; awaiting = null; return out("Reasoning, step " + thinkDone + ".", "[" + reasoningEntries(thinkDone, false) + "]", ""); }
        if (!chosen && thinkDone < thinkSteps) { thinkDone++; awaiting = ""; return out("Scoring the rooms, step " + thinkDone + ".", "[]", invoke("notebook-01", "write_note", "{\"key\":\"scores\",\"content\":\"scoring, step " + thinkDone + "\"}", "decide-room")); }
        if (!chosen) {
            for (String id : inspectOrder) {
                if (inspected.size() >= inspectBeforeChoosing) break;
                if (!inspected.contains(id) && !id.equals(withdrawn)) { inspected.add(id); awaiting = "[" + id + ", "; return out("Next room: " + id + ".", "[]", invoke("option-board-01", "inspect", "{\"option_id\":\"" + id + "\"}", "decide-room")); }
            }
            chosen = true; String pick = withdrawn != null && withdrawn.equals(bestOrder) ? secondBest : bestOrder; awaiting = "[" + pick + ", chosen]";
            return out("Enough inspected: choosing " + pick + ".", "[]", invoke("option-board-01", "choose", "{\"option_id\":\"" + pick + "\"}", "decide-room"));
        }
        if (!reported) { reported = true; return out("Reporting the choice.", "[]", invoke("user-console-01", "send_msg_to_user", "{\"text\":\"I chose the best room on your weighting.\"}", "decide-room")); }
        if (!closed) { closed = true; return out("The decision is made and reported.", "[{\"goal_id\":\"decide-room\",\"status\":\"achieved\"}]", waitAction()); }
        return out("Nothing to do.", "[]", waitAction());
    }
}
