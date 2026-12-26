"""0.13.0: the results of an agent's own operations (operation_completed, operation_failed) are never filtered and always reach the agent that executed the operation. stageE: the harness (the door, the filter language that refuses a filter naming them, the silenced-feedback rule removed), the tic-tac-toe presets and the scripted player; efc: the filter language check; stageF: the prompt; checkpatch: the guards in check.sh."""

# ---- stageE
import re
J='/home/claude/work/clean/src/main/java/faber/'; W='/home/claude/work/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
def rx(t,pat,new,l):
    t2,n=re.subn(pat,lambda m:new,t,count=1,flags=re.S); assert n==1,(l,n); return t2
# ---- 1. the door: the results of one's own operations always reach the invoker
g=rd(J+'agent/Agent.java')
g=one(g,'\t\tEventFilter filter = p.sourceArtifactId == null ? null : filters.get(p.sourceArtifactId);','''\t\t// The results of the agent's own operations (operation_completed, operation_failed) ALWAYS reach it, whatever it observes and whatever its filters say; only the agent that executed the operation receives them.
\t\tboolean result = p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED;
\t\tEventFilter filter = (result || p.sourceArtifactId == null) ? null : filters.get(p.sourceArtifactId);''','door')
wr(J+'agent/Agent.java',g)
# ---- 2. the filter language: the results cannot be named; they always pass
f=rd(J+'agent/EventFilter.java')
f=one(f,'            if (kind != null && !KINDS.contains(kind)) throw new IllegalArgumentException("kind is one of " + KINDS + ", not \'" + kind + "\'");','''            if ("operation_completed".equals(kind) || "operation_failed".equals(kind)) throw new IllegalArgumentException("operation_completed and operation_failed always reach you, whatever your filter says (only you receive them): do not name them in a filter. A filter is about the observable events of the artifact: " + FILTERABLE);
            if (kind != null && !KINDS.contains(kind)) throw new IllegalArgumentException("kind is one of " + FILTERABLE + ", not '" + kind + "'");''','refuse')
f=one(f,'    private static final List<String> KINDS = List.of("operation_started", "operation_completed", "operation_failed", "property_changed", "property_removed", "signal");','    private static final List<String> KINDS = List.of("operation_started", "operation_completed", "operation_failed", "property_changed", "property_removed", "signal");\n    private static final List<String> FILTERABLE = List.of("operation_started", "property_changed", "property_removed", "signal");','kinds')
f=one(f,'    public boolean passes(Percept p, String agentId) {\n','    public boolean passes(Percept p, String agentId) {\n        if ("operation_completed".equals(p.kind()) || "operation_failed".equals(p.kind())) return true;          // never filtered\n','passes')
f=one(f,' *     kind   operation_started | operation_completed | operation_failed | property_changed | property_removed | signal',' *     kind   operation_started | property_changed | property_removed | signal      (operation_completed and operation_failed are NOT filterable: they always reach the agent that executed the operation)','doc kinds')
f=one(f,' * An event passes if the include list is empty or matches it, and the exclude list does not. A filter REPLACES the defaults for the artifact it is set for (an artifact\'s events to those who observe it; the feedback of an operation\n * to the agent that invoked it, whether it observes the artifact or not).',' * An event passes if the include list is empty or matches it, and the exclude list does not. A filter decides which of the artifact\'s observable events reach the agent that observes it. The results of the agent\'s own operations\n * (operation_completed, operation_failed) are not events of that kind: they always reach the agent that executed the operation, whatever it observes and whatever its filters say.','doc')
wr(J+'agent/EventFilter.java',f)
# ---- 3. the rule that let a filtered agent skip the cycle after its own action cannot apply any more
a=rd(J+'agent/AgentArchitecture.java')
a=rx(a,r'\t\t\tString act,\n\t\t\tboolean committedToWait,\n\t\t\t/\*\*.*?\*/\n\t\t\tboolean feedbackSilenced\) \{\}','\t\t\tString act,\n\t\t\tboolean committedToWait) {}','record')
a=one(a,'\t\tboolean anyInvokes = false, silentInvokes = true;\n','','vars')
a=one(a,'\t\t\t\t\tsilentInvokes = false;\n','','refused')
a=rx(a,r'\t\t\t\tanyInvokes = true;\n\t\t\t\tEventFilter ef = agent\.filterOf\(artifactId\);\n\t\t\t\tif \(ef == null.*?silentInvokes = false;\n','','invoke')
a=rx(a,r'\t\tboolean feedbackSilenced = anyInvokes.*?\n\t\tcurrentActResult = new ActResult\(String\.join\("\\n", actDescriptions\), committedToWait, feedbackSilenced\);','\t\tcurrentActResult = new ActResult(String.join("\\n", actDescriptions), committedToWait);','result')
a=one(a,'(currentActResult.committedToWait() || currentActResult.feedbackSilenced())','currentActResult.committedToWait()','sense')
a=one(a,'\t\tif (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_FAILED) mechanicalLog.resolve(p.correlationId);\n','','resolve')
wr(J+'agent/AgentArchitecture.java',a)
# ---- 4. tic-tac-toe: the presets, the scripted player, the checks
t=rd(J+'example/tictactoe/TicTacToe.java')
t=one(t,'{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"operation_completed\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"board\\",\\"cause\\":\\"self\\"}','{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"board\\",\\"cause\\":\\"self\\"}','echo')
t=one(t,'{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"draw\\"},{\\"kind\\":\\"operation_failed\\"}]}";','{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"draw\\"}]}";','turn')
t=one(t,'static final String FILTER_CONSOLE = "{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"operation_completed\\"}]}";','static final String FILTER_CONSOLE = "{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"}]}";','console')
t=re.sub(r"echo: not the feedback of its own operations, not the board and the turn as changed by its own move, and not a status that stays in_progress \(the board announces it at every move\); the end of a game always reaches it\. turn: only the turn becoming O, the end of a game \(the status X_wins, O_wins or draw\), and failures\.","echo: not operation_started, not the board and the turn as changed by its own move, and not a status that stays in_progress (the board announces it at every move); the end of a game always reaches it. turn: only the turn becoming O and the end of a game (the status X_wins, O_wins or draw). The results of its own operations always reach it, whatever the filter.",t,count=1)
wr(J+'example/tictactoe/TicTacToe.java',t)
p=W+'ttt/src/golden/TttScriptedPlayer.java'; s=rd(p)
s=one(s,',{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"draw\\"},{\\"kind\\":\\"operation_failed\\"}]}";',',{\\"kind\\":\\"property_changed\\",\\"name\\":\\"status\\",\\"value\\":\\"draw\\"}]}";','focus filter')
s=one(s,'String consoleFilter = "{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"operation_completed\\"}]}";','String consoleFilter = "{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"}]}";','console filter')
# a mode in which the first FOCUS names operation_completed: it must be refused, with the reason, and retried
s=one(s,'boolean wantFocus = mode.contains("+focus") || mode.contains("+badfocus");','boolean wantFocus = mode.contains("+focus") || mode.contains("+badfocus") || mode.contains("+namesop");','want')
s=one(s,'boolean bad = focusStep == 0 && mode.contains("+badfocus"); focusStep++;','boolean bad = focusStep == 0 && (mode.contains("+badfocus") || mode.contains("+namesop")); focusStep++;','bad')
s=one(s,'String boardFilter = bad ? "{\\"drop\\":[]}" :','String boardFilter = bad ? (mode.contains("+namesop") ? "{\\"exclude\\":[{\\"kind\\":\\"operation_completed\\"}]}" : "{\\"drop\\":[]}") :','bad filter')
s=one(s,'(focusStep == 0 || (focusStep == 1 && mode.contains("+badfocus")))','(focusStep == 0 || (focusStep == 1 && (mode.contains("+badfocus") || mode.contains("+namesop"))))','steps')
wr(p,s)
print("harness, presets and scripted player changed")


# ---- efc
p='/home/claude/work/ttt/src/golden/EventFilterCheck.java'; t=open(p,encoding='utf-8').read()
def one(old,new,l):
    global t; assert t.count(old)==1,(l,t.count(old)); t=t.replace(old,new)
one('EventFilter.parse("{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"},{\\"kind\\":\\"operation_completed\\"}]}");','EventFilter.parse("{\\"exclude\\":[{\\"kind\\":\\"operation_started\\"}]}");','ex')
one('check("exclude: the feedback of success is kept out, a failure and a property are not", !ex.passes(started, me) && !ex.passes(completed, me) && ex.passes(failed, me) && ex.passes(prop("board", "X", null), me));','check("exclude: operation_started is kept out, a property is not, and the results of operations always pass", !ex.passes(started, me) && ex.passes(completed, me) && ex.passes(failed, me) && ex.passes(prop("board", "X", null), me));','ex check')
one('{\\"kind\\":\\"property_changed\\",\\"name\\":\\"turn\\",\\"value\\":\\"O\\"},{\\"kind\\":\\"operation_failed\\"}]}");','{\\"kind\\":\\"property_changed\\",\\"name\\":\\"turn\\",\\"value\\":\\"O\\"}]}");','inc')
one('&& inc.passes(failed, me) && !inc.passes(started, me) && !inc.passes(sig, me));','&& inc.passes(failed, me) && inc.passes(completed, me) && !inc.passes(started, me) && !inc.passes(sig, me));','inc check')
one('        check("... an unknown cause", refused(','''        check("a result cannot be named in a filter: operation_completed in an exclude", refused("{\\"exclude\\":[{\\"kind\\":\\"operation_completed\\"}]}", "always reach you"));
        check("... operation_failed in an include", refused("{\\"include\\":[{\\"kind\\":\\"operation_failed\\",\\"name\\":\\"play\\"}]}", "always reach you"));
        EventFilter nothing = EventFilter.parse("{\\"include\\":[{\\"kind\\":\\"signal\\",\\"name\\":\\"never\\"}]}");
        check("whatever the filter, the results of the agent's operations pass (a filter that lets nothing else through)", nothing.passes(completed, me) && nothing.passes(failed, me) && !nothing.passes(prop("turn", "O", null), me));
        check("... an unknown cause", refused(''','refusals')
open(p,'w',encoding='utf-8').write(t); print("filter check updated")


# ---- stageF
import re,os,shutil
P='/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md'; D='/mnt/user-data/outputs/faber-clean/'
t=open(P,encoding='utf-8').read()
def one(old,new,l):
    global t; assert t.count(old)==1,(l,t.count(old)); t=t.replace(old,new)
shutil.copy(D+'src/main/resources/faber/agent/system-prompt.md',D+'dev/prompt/system-prompt-0.12.md')
one("(operation_completed and operation_failed, and operation_started if you ask for it)","(operation_completed and operation_failed, which always reach you, and operation_started, which reaches you only if you observe the artifact)",'A1')
one("together with the **filter** that says which of an artifact's events you want to perceive.","together with the **filter** that says which of its observable events (its properties, its signals) you want to perceive.",'A2')
one("A filter changes these defaults for an artifact: an event that your filter does not let through neither reaches you nor makes a turn happen (your context says how many events your filters kept from you).","A filter lets you choose which of an artifact's observable events (its properties and signals) reach you: an event that your filter does not let through neither reaches you nor makes a turn happen (your context says how many events your filters kept from you). The results of your own operations are never filtered: they always reach you.",'B')
C_OLD="   - operation_completed(op_id, output_values)\n     — an operation you invoked completed. output_values is a list, in"
C_NEW="   - operation_completed(op_id, output_values)\n     — an operation you invoked completed. This event and operation_failed\n     ALWAYS reach you, and only you, whatever you observe and whatever\n     filter you write. output_values is a list, in"
one(C_OLD,C_NEW,'C')
one('and kind (for example, "board-01: operation_completed 1,\n   property_changed 2").','and kind (for example, "board-01: property_changed 2, signal 1").','D')
E1_OLD="not you are observing it, because you invoked the operation (a default,\nwhich a filter can change: see FOCUS under Actions); operation_started\ndoes not, because it adds nothing to MECHANICAL LOG, and reaches you only\nif you observe the artifact, as one of its events."
E1_NEW="not you are observing it, because you invoked the operation: no FOCUS and\nno filter can stop them, and no other agent receives them. operation_started\ndoes not reach you by default, because it adds nothing to MECHANICAL LOG: it\nreaches you only if you observe the artifact, as one of its events (subject\nto your filter)."
one(E1_OLD,E1_NEW,'E1')
E2_OLD="A filter replaces\nthese defaults for its artifact: with a filter, an event reaches you if\nand only if the filter lets it through, whatever the event is, the\nfeedback of your own operations included."
E2_NEW="A filter decides\nwhich of the artifact's observable events (its properties, its signals,\noperation_started) reach you; it never touches operation_completed and\noperation_failed."
one(E2_OLD,E2_NEW,'E2')
one('"kind"\n(operation_started, operation_completed, operation_failed,\nproperty_changed, property_removed or signal)','"kind"\n(operation_started, property_changed, property_removed or signal)','F1')
F2_OLD="it. A filter replaces the defaults for that artifact, the feedback of your\nown operations included. A filter on an artifact you do not otherwise"
F2_NEW="it. A filter decides which of the artifact's observable events reach you;\nthe results of your own operations (operation_completed, operation_failed)\nalways reach you and cannot be named in a filter. A filter on an artifact you do not otherwise"
one(F2_OLD,F2_NEW,'F2')
TAIL_OLD="from you will never fire. If you invoke operations whose success your\nfilter keeps from you, you need not WAIT afterwards: the next event that\npasses your filter wakes you (a failure does, unless you filtered it out\ntoo), or, if none does, a timeout.\n"
one(TAIL_OLD,"from you will never fire.\n",'tail')
a=t.index('**Choosing what to perceive.** Every event that reaches you makes you'); b=t.index('Dropping an event does not lose what it announced,')
NEW='''**Choosing what to perceive.** Every event that reaches you makes you
take a turn, and each turn costs time and tokens: perceive what your work
needs, and no more. A FOCUS is a **standing decision about an artifact**,
for as long as your goals involve it, and it is about its **observable
properties and signals**: the results of your own operations
(operation_completed with its outputs, operation_failed with the reason)
always reach you, whatever you observe and whatever filter you write, so
you never FOCUS an artifact to get them and a filter cannot hide them. The
question to ask, once, when you decide to observe an artifact: **which of
its observable properties and signals do I need to be aware of, over the
whole time my goals involve it, in order to use it properly?** Its manual
says what it generates and when, including the changes that your own
operations cause. For each, decide whether you must be woken by it,
whether it only matters as state (the current state of everything you
observe is in WORKSPACE every turn anyway), or whether it is irrelevant.
**If you know in advance that you need only some of its events, use a
filter that lets through just those; use no filter only when every event
of the artifact serves you.** When you wait for a property to reach a
value, filter on that value (name and value), not on every change of the
property. An include list names what you want to hear and drops the rest;
an exclude list drops only what you name.

**Typically a single FOCUS per artifact is enough; do not repeat it.** A
second FOCUS with the same filter changes nothing. Write the filter once,
for all the goals of that artifact that you can foresee; change it only if
your goals change or its manual tells you something you did not know, or
if turns of yours keep ending in a WAIT because nothing that matters
happened: never action by action. If you must observe an artifact before
you can read its manual, do it without a filter, and narrow it once,
right after reading.

**When you FOCUS an artifact, write one short line starting with
"Perception:" in the plan of the goal that the FOCUS serves**, once per
artifact: the properties and signals you need, and what you drop and why
(if you use no filter, say that every event serves you). If you decide to
narrow your perception, do it in that same turn, in that same FOCUS; do
not postpone it. Example, for a board that announces its own changes as
events: Perception of board-01, for the game: I need the turn becoming
mine and the end of a game; I drop the echo of my own move, since the
board shows the result. The filter: {"include": [{"kind":
"property_changed", "name": "turn", "value": "O"}, {"kind":
"property_changed", "name": "status", "value": "draw"}]}.
'''
t=t[:a]+NEW+t[b:]
open(P,'w',encoding='utf-8').write(t)
print("prompt rewritten for the constraint; chars:",len(t))


# ---- checkpatch
import re
D='/mnt/user-data/outputs/faber-clean/'
c=open(D+'verify/check.sh',encoding='utf-8').read()
def sub(pat,new,l,flags=re.S):
    global c; c2,n=re.subn(pat,lambda m:new,c,count=1,flags=flags); assert n==1,(l,n); c=c2
# the [events] block: the guarantees of the new rule, not cycle savings
sub(r'ok_turn=\$\(grep "scenario_end" target/ttt-turn.log.*?rc=1; fi\n',r'''ok_turn=$(grep "scenario_end" target/ttt-turn.log | grep -c "stalled=0 reported=1 .*refused=0")
res_turn=$(grep -c '^- operation_completed(' target/ttt-turn.log)
for m in perfect+focus perfect+badfocus perfect+namesop; do timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer $m --opponent=sloppy --games=1 --seed=3 --think-ms=400 --filter=model > target/ttt-$m.log 2>&1; done
ok_focus=$(grep "scenario_end" target/ttt-perfect+focus.log | grep -c "stalled=0 reported=1 .*refused=0")
retries_bad=$(grep -c '^\[RETRY\] cycle' target/ttt-perfect+badfocus.log); ok_bad=$(grep "scenario_end" target/ttt-perfect+badfocus.log | grep -c "stalled=0 reported=1 .*refused=0")
retries_ops=$(grep -c '^\[RETRY\] cycle' target/ttt-perfect+namesop.log); ok_ops=$(grep "scenario_end" target/ttt-perfect+namesop.log | grep -c "stalled=0 reported=1 .*refused=0"); why_ops=$(grep -c "always reach you" target/ttt-perfect+namesop.log)
if [ "$ev" = "events: OK" ] && [ "$ok_turn" = 1 ] && [ "$res_turn" -ge 3 ] && [ "$ok_focus" = 1 ] && [ "$retries_bad" -ge 1 ] && [ "$ok_bad" = 1 ] && [ "$retries_ops" -ge 1 ] && [ "$ok_ops" = 1 ] && [ "$why_ops" -ge 1 ]; then
  echo "the filter language holds; with a filter (set by the application, or written by the agent) the results of its own operations still reach the agent ($res_turn operation_completed percepts in a game); a badly written filter, and a filter that names operation_completed, are refused with their reasons and retried, and the game still completes"
else echo "FAILED: $ev | results delivered with the turn filter $res_turn; ok: $ok_turn $ok_focus $ok_bad $ok_ops; retries bad $retries_bad names-a-result $retries_ops (reason said $why_ops)"; rc=1; fi
''','events')
old2='[ "$ok_ag" = 1 ] && [ "$c_ag" -le 9 ]; then'
assert c.count(old2)==1,('started',c.count(old2)); c=c.replace(old2,'[ "$ok_ag" = 1 ]; then')
open(D+'verify/check.sh','w',encoding='utf-8').write(c)
print("check.sh: the [events] block asserts the guarantees of the new rule")
