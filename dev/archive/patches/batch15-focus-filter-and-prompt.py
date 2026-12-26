"""The refinement of the prompt for observable events and the filter of FOCUS, and the harness behind it (0.10.0): stageB (the prompt text, the validation of a filter, focus_unchanged when a filter was replaced, FOCUS and STOP_OBSERVING setting and removing a filter)
and stageB2 (the tic-tac-toe option --filter=model with its mission text, and the scripted player's focus modes). The diff of the prompt is in dev/prompt/."""

# ---- stageB
import re
P='/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md'; J='/home/claude/work/clean/src/main/java/faber/'
store={}
def get(p):
    if p not in store: store[p]=open(p,encoding='utf-8').read()
    return store[p]
def lit(p,old,new):
    t=get(p); assert t.count(old)==1,(p.split('/')[-1],old[:80],t.count(old)); store[p]=t.replace(old,new)
# ---------------- the prompt
lit(P,"(they take time, and their outcome reaches you as a percept); **observable properties**, which are its current state; and **signals**, which are events it emits. Its **manual** says what its operations, properties and signals are. To perceive an artifact's observable state and signals, you must explicitly start observing it (and you can stop); how is described under Actions.",
"(they take time, and their outcome reaches you as a percept); **observable properties**, which are its current state; and **signals**, which are events it emits. Its **manual** says what its operations, properties and signals are. Everything you perceive from an artifact is an **observable event**: the feedback of the operations you invoked (operation_started, operation_completed, operation_failed), the changes of its observable properties, and its signals. To perceive an artifact's observable state and signals, you must explicitly start observing it (and you can stop); how is described under Actions, together with the **filter** that says which of an artifact's events you want to perceive.")
lit(P,"you are always told how the operations you invoked went, but an artifact's properties and signals reach you only while you are observing it. What exists,",
"by default you are always told how the operations you invoked went, but an artifact's properties and signals reach you only while you are observing it. A filter changes these defaults for an artifact: an event that your filter does not let through neither reaches you nor makes a turn happen (your context says how many events your filters kept from you). What exists,")
lit(P,"""     stopped (observing: false). This can result from your own FOCUS /
     STOP_OBSERVING action, or from the artifact being disposed while
     you were observing it.

   In all of the above,""","""     stopped (observing: false). This can result from your own FOCUS /
     STOP_OBSERVING action, or from the artifact being disposed while
     you were observing it.

   - focus_unchanged(artifact_id, observing=true: ...)
     — your FOCUS on an artifact you already observe registered nothing,
     because you were already observing it. If that FOCUS carried a
     filter, the event says that the filter was replaced.

   Which of these events reach you is, by default, as described under
   Working with artifacts; a filter you set on an artifact (see FOCUS,
   under Actions) replaces that default for it. An event that your filter
   does not let through is not among your percepts at all, and does not
   make a turn happen. What it announced is not lost: the current state
   of every artifact you observe is in WORKSPACE, every turn.

   In all of the above,""")
lit(P,"""   the specific artifact or operation it concerns.

Remarks:""","""   the specific artifact or operation it concerns.

6. **SUPPRESSED EVENTS** — present only on a turn when your filters kept
   events from reaching you since your last turn: how many, by artifact
   and kind (for example, "board-01: operation_completed 1,
   property_changed 2"). It is information, not an event: nothing in it
   asks for a reaction, and what those events announced is already in the
   state shown in WORKSPACE. To perceive such events again, FOCUS the
   artifact with another filter (an empty filter, {}, lets everything
   through).

Remarks:""")
lit(P,"""governed by two different mechanisms. Your own operation_started,
operation_completed, and operation_failed — the lifecycle of whatever
you yourself just invoked — reach you directly, every time, regardless
of whether you are observing that artifact at all; that is a fixed,
unconditional guarantee, not something FOCUS affects. But anything else""","""which by default work differently. Your own operation_started,
operation_completed, and operation_failed — the lifecycle of whatever
you yourself just invoked — are events of that artifact that reach you
directly, every time, whether or not you are observing it, because you
invoked the operation (a default, which a filter can change: see FOCUS
under Actions). But anything else""")
lit(P,"""artifacts, for the clearest concrete case of this).""","""artifacts, for the clearest concrete case of this). A filter replaces
these defaults for its artifact: with a filter, an event reaches you if
and only if the filter lets it through, whatever the event is, the
feedback of your own operations included.""")
lit(P,"""FOCUS / STOP_OBSERVING — start or stop observing a specific artifact (an
artifact whose manual says it is always observed refuses
STOP_OBSERVING).""","""FOCUS / STOP_OBSERVING — start or stop observing a specific artifact (an
artifact whose manual says it is always observed refuses
STOP_OBSERVING). A FOCUS may carry a filter, which says which of the
artifact's events you want to perceive (see the shape of FOCUS, below).""")
lit(P,"""FOCUS and STOP_OBSERVING may never both target the same artifact within""","""A FOCUS may also carry a **filter**: which of the artifact's events you
want to perceive, and which not. It is optional; without one you perceive
everything, by default, as described under NEW PERCEPTS.

  {"kind": "FOCUS", "artifact_id": "<id>", "filter": {"include": [<pattern>, ...], "exclude": [<pattern>, ...]}, "goal_id": "<the already-registered goal this focus serves — never omit>"}

Either list may be absent. A pattern is an object with any of these keys,
and it matches an event when every key it has matches: "kind"
(operation_started, operation_completed, operation_failed,
property_changed, property_removed or signal), "name" (the property, the
signal or the operation), "cause" (self: an operation of yours produced
the event; other: an operation of another agent; none: nothing an agent
did, for instance a person using an interface, or a timer) and "value"
(the new value of a property, as text). An event reaches you if the
include list is empty or matches it, and the exclude list does not match
it. A filter replaces the defaults for that artifact, the feedback of your
own operations included. A filter on an artifact you do not otherwise
observe makes you an observer of it, but only of what the filter lets
through: {"include": [{"kind": "operation_failed"}]} keeps only the
failures of what you invoke there. A FOCUS with a filter on an artifact
you already observe replaces its filter (without one it registers
nothing, as before), and {} is a filter that lets everything through;
STOP_OBSERVING removes the filter.
Use a filter to drop what you never need to react to, for instance the
echo of your own move: {"exclude": [{"kind": "property_changed", "name": "board", "cause": "self"}]}.
Dropping an event does not lose what it announced, since the current
state of every artifact you observe is in WORKSPACE every turn; but a
pending trigger, or a reflex, that waits for an event your filter keeps
from you will never fire. If you invoke operations whose success your
filter keeps from you, you need not WAIT afterwards: the next event that
passes your filter wakes you (a failure does, unless you filtered it out
too), or, if none does, a timeout.

FOCUS and STOP_OBSERVING may never both target the same artifact within""")
# ---------------- the harness
lit(J+'agent/PlanResult.java','            String actionGoalId = optStr(parsed, "goal_id");\n            actions.add(new ActionInfo(kind, actionGoalId, parsed));','''            if (kind == ActionKind.FOCUS && parsed.has("filter") && !parsed.isNull("filter")) {          // a filter that cannot be read is refused with the reason, through the ordinary retry
                try { EventFilter.parse(String.valueOf(parsed.get("filter"))); }
                catch (RuntimeException ex) { throw new IllegalStateException("The filter of a FOCUS must be {\\"include\\": [...], \\"exclude\\": [...]}, each a list of patterns with the keys kind, name, cause and value: " + ex.getMessage() + " — in " + parsed); }
            }
            String actionGoalId = optStr(parsed, "goal_id");
            actions.add(new ActionInfo(kind, actionGoalId, parsed));''')
lit(J+'agent/Percept.java','    public static Percept focusChanged(String artifactId, boolean observing) {','''    /** A FOCUS with a filter on an artifact already observed: the filter was replaced. */
    public static Percept focusFilterReplaced(String artifactId) {
        return new Percept(Type.FOCUS_CHANGED, artifactId, null, null, null, null, null, null, null, "filter replaced", true);
    }

    public static Percept focusChanged(String artifactId, boolean observing) {''')
lit(J+'agent/Percept.java','if (reason != null) return "focus_unchanged(" + artifactId + ", observing=true: already observing, nothing changed)";','if (reason != null) return "focus_unchanged(" + artifactId + ", observing=true: already observing, " + (reason.equals("filter replaced") ? "the filter was replaced)" : "nothing changed)");')
lit(J+'agent/AgentArchitecture.java','''				String artifactId = content.getString("artifact_id");
				if (workspace.instanceOf(artifactId) != null && workspace.isObserving(agent, artifactId)) {      // Focus once: nothing is registered a second time, and the agent is told
					eventQueue.publish(Percept.focusAlready(artifactId));
					actDescriptions.add("focus " + artifactId + " (already observing: nothing changed)");
					break;
				}
				try {
					workspace.startObserving(agent, artifactId);
					actDescriptions.add("focus " + artifactId);
				} catch (IllegalArgumentException e) {''','''				String artifactId = content.getString("artifact_id");
				EventFilter focusFilter = content.has("filter") && !content.isNull("filter") ? EventFilter.parse(String.valueOf(content.get("filter"))) : null;
				if (workspace.instanceOf(artifactId) != null && workspace.isObserving(agent, artifactId)) {      // Focus once: nothing is registered a second time, and the agent is told
					if (focusFilter != null) {          // a filter on an artifact already observed replaces its filter
						agent.setFilter(artifactId, focusFilter);
						eventQueue.publish(Percept.focusFilterReplaced(artifactId));
						actDescriptions.add("focus " + artifactId + " (already observing: the filter was replaced)");
					} else {
						eventQueue.publish(Percept.focusAlready(artifactId));
						actDescriptions.add("focus " + artifactId + " (already observing: nothing changed)");
					}
					break;
				}
				try {
					if (focusFilter != null) agent.setFilter(artifactId, focusFilter);          // set BEFORE observing starts, so that the first events already pass through it
					workspace.startObserving(agent, artifactId);
					actDescriptions.add("focus " + artifactId + (focusFilter != null ? " (with a filter)" : ""));
				} catch (IllegalArgumentException e) {
					if (focusFilter != null) agent.setFilter(artifactId, null);''')
lit(J+'agent/AgentArchitecture.java','''					workspace.stopObserving(agent, artifactId);
					actDescriptions.add("stop_observing " + artifactId);''','''					workspace.stopObserving(agent, artifactId);
					agent.setFilter(artifactId, null);          // stopping removes the filter
					actDescriptions.add("stop_observing " + artifactId);''')
for p,t in store.items(): open(p,'w',encoding='utf-8').write(t)
print("prompt and harness edited:",sorted(p.split('/')[-1] for p in store))


# ---- stageB2
import json,re
W='/home/claude/work/'; J=W+'clean/src/main/java/faber/example/tictactoe/'; R=W+'clean/src/main/resources/faber/example/tictactoe/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
m=json.loads(rd(R+'mission.json')); M=m['mission']
M3=one(M,"\n\nBetween your moves","\n\nWhat costs you: every event that reaches you makes you take a turn, and turns cost. Perceive only what you need to do your work.\n\nBetween your moves",'mission')
wr(R+'mission-filter.json',json.dumps({"id":"tictactoe-player","version":"1","mission":M3},indent=2,ensure_ascii=False)+"\n")
t=rd(J+'TicTacToe.java')
t=one(t,'MISSION_STRATEGY = "/faber/example/tictactoe/mission-strategy.json";','MISSION_STRATEGY = "/faber/example/tictactoe/mission-strategy.json", MISSION_FILTER = "/faber/example/tictactoe/mission-filter.json";','const')
t=one(t,'[--filter=off|echo|turn] [--move-timeout=SECONDS] [--model=ID]','[--filter=off|echo|turn|model] [--move-timeout=SECONDS] [--model=ID]','doc usage')
t=one(t,'[--filter=off|echo|turn] [--move-timeout=SECONDS] " + RunArgs.USAGE;','[--filter=off|echo|turn|model] [--move-timeout=SECONDS] " + RunArgs.USAGE;','USAGE')
t=one(t,' or turn (it perceives only the turn becoming its own, the status changing, and failures).',' or turn (it perceives only the turn becoming its own, the end of a game, and failures); both are set by the application. With model the application sets nothing: the mission only says that events cost a turn, and the agent may write its own filters (FOCUS with a filter).','doc')
t=one(t,'if (!filterName.equals("off") && !filterName.equals("echo") && !filterName.equals("turn")) throw new IllegalArgumentException("--filter takes off, echo or turn");','if (!List.of("off", "echo", "turn", "model").contains(filterName)) throw new IllegalArgumentException("--filter takes off, echo, turn or model");\n        if (filterName.equals("model") && strategy) throw new IllegalArgumentException("--filter=model and --strategy=on are two different missions: choose one");','validate')
t=one(t,'String missionResource = strategy ? MISSION_STRATEGY : MISSION;','String missionResource = strategy ? MISSION_STRATEGY : filterName.equals("model") ? MISSION_FILTER : MISSION;','mission')
t=one(t,'if (!filterName.equals("off")) {          // what the agent wants to perceive, set by the application (the model does not write filters yet)','if (filterName.equals("echo") || filterName.equals("turn")) {          // what the agent wants to perceive, set by the application (with "model" the agent decides)','set')
wr(J+'TicTacToe.java',t)
# the scripted player: a valid FOCUS with filters on its first turn, or a badly written one first
p=W+'ttt/src/golden/TttScriptedPlayer.java'; s=rd(p)
s=one(s,'public int calls = 0;','public int calls = 0; private int focusStep = 0;','field')
s=one(s,'''        Matcher m = PROPS.matcher(context);''','''        String base = mode.split("\\\\+")[0];
        boolean wantFocus = mode.contains("+focus") || mode.contains("+badfocus");
        if (wantFocus && (focusStep == 0 || (focusStep == 1 && mode.contains("+badfocus")))) {
            boolean bad = focusStep == 0 && mode.contains("+badfocus"); focusStep++;
            String goal = faber.cases.MissionSeed.ID;
            String boardFilter = bad ? "{\\"drop\\":[]}" : "{\\"include\\":[{\\"kind\\":\\"property_changed\\",\\"name\\":\\"turn\\",\\"value\\":\\"O\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"X_wins\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"O_wins\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"draw\\"},{\\"kind\\":\\"operation_failed\\"}]}";
            String consoleFilter = "{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"operation_completed\\"}]}";
            String acts = "{\\"kind\\":\\"FOCUS\\",\\"artifact_id\\":\\"board-01\\",\\"filter\\":" + boardFilter + ",\\"goal_id\\":\\"" + goal + "\\"},{\\"kind\\":\\"FOCUS\\",\\"artifact_id\\":\\"user-console-01\\",\\"filter\\":" + consoleFilter + ",\\"goal_id\\":\\"" + goal + "\\"}";
            return new LlmCallResult("<state_of_mind>s</state_of_mind>\\n<intention_changes>\\n[]\\n</intention_changes>\\n<actions>\\n[" + acts + "]\\n</actions>", 1, 1, 0, 0);
        }
        Matcher m = PROPS.matcher(context);''','focus')
s=one(s,'int cell = mode.equals("perfect") ? best.get(0) : mode.equals("flawed") && rnd.nextBoolean() ? best.get(0) : legal.get(rnd.nextInt(legal.size()));','int cell = base.equals("perfect") ? best.get(0) : base.equals("flawed") && rnd.nextBoolean() ? best.get(0) : legal.get(rnd.nextInt(legal.size()));','cell')
wr(p,s)
print("tic-tac-toe model filter and the scripted modes written")
