"""The prompt revised for what to perceive and the harness behind it (0.11.0): stageC (the prompt text, the default delivery of operation feedback, the test property, the own option, the check scripts) and stageC2 (--board-observe, the re-pinned lineage, the prompt diff)."""

# ---- stageC
import re
P='/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md'; J='/home/claude/work/clean/src/main/java/faber/'; D='/mnt/user-data/outputs/faber-clean/'
store={}
def get(p):
    if p not in store: store[p]=open(p,encoding='utf-8').read()
    return store[p]
def lit(p,old,new):
    t=get(p); assert t.count(old)==1,(p.split('/')[-1],old[:90],t.count(old)); store[p]=t.replace(old,new)
# ---------------- the prompt
lit(P,"the feedback of the operations you invoked (operation_started, operation_completed, operation_failed), the changes of its observable properties, and its signals.","the feedback of the operations you invoked (operation_completed and operation_failed, and operation_started if you ask for it), the changes of its observable properties, and its signals.")
lit(P,"""   - operation_started(op_id, operation_signature)
     — an operation you invoked has been accepted and begun executing.
     op_id is its correlation identifier — the same one that will
     appear in the matching operation_completed or operation_failed
     once it resolves, and the one MECHANICAL LOG lists it under while
     pending. This is how you learn an operation's id; nothing
     communicates it earlier, so do not assume you know an op_id before
     this event names it.
""","""   - operation_started(op_id, operation_signature)
     — an operation you invoked has been accepted and begun executing.
     You do NOT receive this event by default: it adds nothing to what
     MECHANICAL LOG already shows, which lists every pending operation
     under its op_id (the correlation identifier that will appear in the
     matching operation_completed or operation_failed), so you always
     know what is in flight and under which id. You receive it for the
     operations you invoke on an artifact that you observe (FOCUS), unless
     your filter for that artifact leaves it out; a FOCUS with a filter
     that includes operation_started asks for it.
""")
lit(P,"""which by default work differently. Your own operation_started,
operation_completed, and operation_failed — the lifecycle of whatever
you yourself just invoked — are events of that artifact that reach you
directly, every time, whether or not you are observing it, because you
invoked the operation (a default, which a filter can change: see FOCUS
under Actions). But anything else""","""which by default work differently. Your own operation_completed and
operation_failed — how whatever you yourself just invoked ended — are
events of that artifact that reach you directly, every time, whether or
not you are observing it, because you invoked the operation (a default,
which a filter can change: see FOCUS under Actions); operation_started
does not, because it adds nothing to MECHANICAL LOG, and reaches you only
if you observe the artifact, as one of its events. But anything else""")
lit(P,"""operation_started/operation_completed/ operation_failed sequence as any
other operation,""","""MECHANICAL LOG, and resolved by operation_completed or operation_failed,
as any other operation,""")
lit(P,"""Use a filter to drop what you never need to react to, for instance the
echo of your own move: {"exclude": [{"kind": "property_changed", "name": "board", "cause": "self"}]}.
""","""**Choosing what to perceive.** Every event that reaches you makes you
take a turn, and each turn costs time and tokens: perceive what your work
needs, and no more. **When you decide to FOCUS an artifact, and you know
in advance that you are interested only in some of its events (its
manual says which events it generates, and when), use a filter that lets
through just those, so that the percepts you do not need never reach you;
use no filter only when every event of the artifact serves you.** To
decide, for the artifact: (1) which events it can generate (read its
manual), including those that your own operations cause; (2) what each
one means; (3) for each, whether you must be woken by it, whether it only
matters as state (the current state of everything you observe is in
WORKSPACE every turn anyway), or whether it is irrelevant. Failures
matter: keep operation_failed of what you invoke. Keep
operation_completed only for an operation whose output you need
(list_emails returns data that is nowhere in the state); when the result
is visible in the state, you can drop it. You can change a filter later,
if what you need changes, or if you notice that turns of yours end in a
WAIT because nothing that matters happened. **When you FOCUS an artifact,
write one short line starting with "Perception:" in the plan of the goal
that the FOCUS serves**: the events you need, those you drop and why, in
one or two sentences (if you use no filter, say that every event serves
you). Example, for a board that announces its own changes as events:
Perception: I need the turn becoming mine, the end of a game and any
failure; I drop the echo of my own move and operation_completed, since
the board shows the result. The filter: {"include": [{"kind":
"property_changed", "name": "turn", "value": "O"}, {"kind":
"property_changed", "name": "status", "value": "draw"}, {"kind":
"operation_failed"}]}.
""")
# ---------------- the harness: the default relevance of operation_started
lit(J+'agent/Agent.java','\t\tif (filter != null && agentArch != null && !filter.passes(p, agentId)) { agentArch.suppressed(p); return; }','''\t\tif (filter != null && agentArch != null && !filter.passes(p, agentId)) { agentArch.suppressed(p); return; }
\t\t// The default relevance of the feedback of an operation: how it ended (operation_completed, operation_failed) always reaches the agent that invoked it; that it started does not, because MECHANICAL LOG already shows it,
\t\t// unless the agent observes the artifact (FOCUS), where it is one of the artifact's events, subject to the agent's filter. It is not counted among the suppressed events: no filter of the agent kept it out.
\t\tif (filter == null && p.type == Percept.Type.OPERATION_STARTED && p.sourceArtifactId != null && !DELIVER_OPERATION_STARTED && agentArch != null && !agentArch.isObservingArtifact(p.sourceArtifactId)) return;''')
lit(J+'agent/Agent.java','\tpublic String id() { return agentId; }','''\tpublic String id() { return agentId; }

\t/** TEST ONLY (the check scripts): restores the delivery of operation_started to every invoker, as the research build does, so that the references recorded on the research build still prove that the contexts are identical. */
\tprivate static final boolean DELIVER_OPERATION_STARTED = Boolean.getBoolean("faber.test.deliverOperationStarted");''')
lit(J+'agent/AgentArchitecture.java','\t/** The block for the next context, and the count starts again.','''\t/** Whether the agent observes the artifact (a FOCUS, or an observation the application forced). */
\tboolean isObservingArtifact(String artifactId) { return workspace.instanceOf(artifactId) != null && workspace.isObserving(agent, artifactId); }

\t/** The block for the next context, and the count starts again.''')
# ---------------- tic-tac-toe: the acceptance test of the prompt (the plain mission says nothing about perception)
t=get(J+'example/tictactoe/TicTacToe.java')
store[J+'example/tictactoe/TicTacToe.java']=t
lit(J+'example/tictactoe/TicTacToe.java','[--filter=off|echo|turn|model|guided] [--board-manual=plain|events] [--move-timeout=SECONDS] [--model=ID]','[--filter=off|echo|turn|model|guided|own] [--board-manual=plain|events] [--move-timeout=SECONDS] [--model=ID]')
lit(J+'example/tictactoe/TicTacToe.java','[--filter=off|echo|turn|model|guided] [--board-manual=plain|events] [--move-timeout=SECONDS] " + RunArgs.USAGE;','[--filter=off|echo|turn|model|guided|own] [--board-manual=plain|events] [--move-timeout=SECONDS] " + RunArgs.USAGE;')
lit(J+'example/tictactoe/TicTacToe.java','List.of("off", "echo", "turn", "model", "guided").contains(filterName)) throw new IllegalArgumentException("--filter takes off, echo, turn, model or guided");','List.of("off", "echo", "turn", "model", "guided", "own").contains(filterName)) throw new IllegalArgumentException("--filter takes off, echo, turn, model, guided or own");')
lit(J+'example/tictactoe/TicTacToe.java',' With guided the same, and the mission also tells',' With own the same, and the mission says nothing about perception: it is the acceptance test of the prompt (the agent decides, from what the prompt and the manual tell it). With guided the same, and the mission also tells')
for p,t in store.items(): open(p,'w',encoding='utf-8').write(t)
# ---------------- the check scripts: the references are checked with the research delivery of operation_started
for f in ('verify/check.sh','verify/check-features.sh'):
    s=open(D+f,encoding='utf-8').read(); n=0
    out=[]
    for line in s.split("\n"):
        if ('golden.TranscriptRecorder' in line or 'golden.FeatureRecorder' in line) and 'java ' in line and 'faber.test.deliverOperationStarted' not in line:
            line=line.replace('java -cp','java -Dfaber.test.deliverOperationStarted=true -cp',1); n+=1
        out.append(line)
    assert n>=1,(f,n); open(D+f,'w',encoding='utf-8').write("\n".join(out)); print(f,"recorder lines with the test property:",n)
print("prompt revised; harness default; own option; check scripts")


# ---- stageC2
import re,os,shutil,difflib
W='/home/claude/work/'; J=W+'clean/src/main/java/faber/example/tictactoe/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# --- tic-tac-toe: who starts the observation of the board
t=rd(J+'TicTacToe.java')
t=one(t,'[--board-manual=plain|events] [--move-timeout=SECONDS] [--model=ID]','[--board-manual=plain|events] [--board-observe=forced|agent] [--move-timeout=SECONDS] [--model=ID]','doc usage')
t=one(t,'[--board-manual=plain|events] [--move-timeout=SECONDS] " + RunArgs.USAGE;','[--board-manual=plain|events] [--board-observe=forced|agent] [--move-timeout=SECONDS] " + RunArgs.USAGE;','USAGE')
t=one(t,'strategy = false, eventsManual = false;','strategy = false, eventsManual = false, agentObserves = false;','var')
t=one(t,'            else if (a.startsWith("--board-manual=")) {','            else if (a.startsWith("--board-observe=")) { String v = a.substring("--board-observe=".length()).trim(); if (!v.equals("forced") && !v.equals("agent")) throw new IllegalArgumentException("--board-observe takes forced or agent"); agentObserves = v.equals("agent"); }\n            else if (a.startsWith("--board-manual=")) {','arg')
t=one(t,' + " manual=" + (eventsManual ? "events" : "plain")\n',' + " manual=" + (eventsManual ? "events" : "plain") + " board_observed_by=" + (agentObserves ? "the agent (it has to FOCUS it)" : "the application (forced)")\n','header')
t=one(t,'        agent.forceObserving(board.id());\n','        if (!agentObserves) agent.forceObserving(board.id());          // with --board-observe=agent the agent has to decide to FOCUS the board (and may give it a filter), as it does with the alert panel\n','force')
t=one(t,' --board-manual=events gives the board a manual',' --board-observe=agent leaves the observation of the board to the agent (the application does not force it). --board-manual=events gives the board a manual','doc')
wr(J+'TicTacToe.java',t)
shutil.rmtree(D+'src'); shutil.copytree(W+'clean/src',D+'src')
NEW=open('/tmp/new_prompt_hash2.txt').read().strip(); assert len(NEW)>=8
# --- the prompt lineage: the research prompt + the refinement of 0.10 + the revision of 0.11
old=rd(D+'src/main/resources/faber/agent/system-prompt.md')   # the revised one
prev=rd(D+'dev/prompt/system-prompt-0.9.md')
shutil.copy('/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md',D+'src/main/resources/faber/agent/system-prompt.md')
# the 0.10 prompt = the one the zip 0.10.6 carried; rebuild it from the diff history: it is the delivered prompt before this step (saved by the check copy)
lin=rd(D+'verify/golden/PROMPT-LINEAGE')
lin=re.sub(r'(?m)^clean=.*$','clean='+NEW,lin)
lin=lin.replace('plus the refinement of 0.10.0.','plus the refinement of 0.10.0 and the revision of 0.11.0 (what to perceive: the default delivery of operation feedback, the rule to filter, the Perception line).')
wr(D+'verify/golden/PROMPT-LINEAGE',lin)
print("lineage re-pinned to",NEW)
