"""0.14.0: stageG (a WAIT may close a batch of INVOKEs: the plan invariant, the wake-aware wait, the held-back starts and successful completions; the filter confirmation in the focus percepts; the scripted player's batch modes; the prompt text) and stageH (the audit's batched-WAIT metric, the guard in check.sh)."""

# ---- stageG
import re,shutil
J='/home/claude/work/clean/src/main/java/faber/agent/'; PR='/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# ---- PlanResult: WAIT may close a batch of INVOKEs
p=rd(J+'PlanResult.java')
m=re.search(r'        // Invariant 1:.*?\n(        // Invariant 2:)',p,re.S); assert m,"invariant 1"
NEWINV='''        // Invariant 1: WAIT is a decision to do nothing more this cycle. Alone, it is the idle turn; as the LAST action of a batch of INVOKEs it says that nothing is to be done until something new arrives (the successful
        // completions of those operations do not wake the agent: they are delivered with the next event). Anything else contradicts itself.
        boolean anyWait = actions.stream().anyMatch(a -> a.kind() == ActionKind.WAIT);
        if (anyWait && actions.size() > 1) {
            boolean last = actions.get(actions.size() - 1).kind() == ActionKind.WAIT;
            boolean onlyInvokesBefore = actions.subList(0, actions.size() - 1).stream().allMatch(a -> a.kind() == ActionKind.INVOKE);
            if (!last || !onlyInvokesBefore) throw new IllegalStateException("WAIT can be batched only as the LAST action of a batch of INVOKEs: [INVOKE, ..., WAIT] says that, after these operations, you have nothing to do until something new arrives. "
                    + "It cannot come before another action, nor be batched with a FOCUS or a STOP_OBSERVING: if another action is ready, take it and drop the WAIT; if none is, WAIT alone.");
        }

'''
p=p[:m.start()]+NEWINV+m.group(1)+p[m.end():]
wr(J+'PlanResult.java',p)
# ---- EventQueue: wait for a waking percept; hold back the non-waking ones
q=rd(J+'EventQueue.java')
q=one(q,'    public boolean isEmpty() {','''    /** Waits for a percept that WAKES the agent, or for the timeout. The percepts that do not wake it (the starts and the successful completions of the operations of a batch closed by WAIT) are held and returned with the next
     *  waking percept, or at the timeout: delivered always, never waking by themselves. */
    public List<Percept> awaitWake(long timeoutMillis, java.util.function.Predicate<Percept> nonWaking) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        List<Percept> held = new ArrayList<>();
        while (true) {
            long left = deadline - System.currentTimeMillis();
            Percept p = left > 0 ? queue.poll(left, TimeUnit.MILLISECONDS) : null;
            if (p == null) break;                       // the timeout: what was held is delivered with this cycle
            held.add(p);
            if (!nonWaking.test(p)) break;              // a waking percept: this cycle starts
        }
        queue.drainTo(held);
        return held;
    }

    public boolean isEmpty() {''','awaitWake')
wr(J+'EventQueue.java',q)
# ---- the architecture
a=rd(J+'AgentArchitecture.java')
a=one(a,'\tprivate ActResult currentActResult;\n','\tprivate ActResult currentActResult;\n\t/** The operations of the last act when it ended in a WAIT (a batch of INVOKEs closed by WAIT): their starts and successful completions do not wake the agent; they are delivered with the next event, or at the timeout. A failure wakes it at once. */\n\tprivate java.util.Set<String> currentActOps = java.util.Set.of();\n','field')
a=one(a,'\t\t\tcurrentPercepts = eventQueue.awaitAtLeastOne(PERCEPT_TIMEOUT);','\t\t\tcurrentPercepts = eventQueue.awaitWake(PERCEPT_TIMEOUT, p -> p.correlationId != null && currentActOps.contains(p.correlationId) && (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_STARTED));','sense')
a=one(a,'\t\tboolean committedToWait = false;\n','\t\tboolean committedToWait = false;\n\t\tjava.util.Set<String> actOps = new java.util.HashSet<>();\n','vars')
a=one(a,'\t\t\t\ttarget.invoke(agent, operation, args, correlationId); // publishes operation_started itself, synchronously\n','\t\t\t\ttarget.invoke(agent, operation, args, correlationId); // publishes operation_started itself, synchronously\n\t\t\t\tactOps.add(correlationId);\n','invoke')
a=one(a,'\t\tcurrentActResult = new ActResult(String.join("\\n", actDescriptions), committedToWait);','\t\tcurrentActOps = committedToWait ? actOps : java.util.Set.of();\n\t\tcurrentActResult = new ActResult(String.join("\\n", actDescriptions), committedToWait);','result')
a=one(a,'sb.append("- ").append(p.toContextLine()).append(stamps.get(pi)).append(\'\\n\'); pi++;','sb.append("- ").append(perceptLine(p)).append(stamps.get(pi)).append(\'\\n\'); pi++;','line1')
a=one(a,'sb.append("- ").append(p.toContextLine()).append(pi < currentPerceptStamps.size()','sb.append("- ").append(perceptLine(p)).append(pi < currentPerceptStamps.size()','line2')
a=one(a,'\tvoid hiddenEvent(Percept p) {','''\t/** A percept as the context shows it. A focus says which filter is in force, so that the agent need not repeat its FOCUS to find out. */
\tprivate String perceptLine(Percept p) {
\t\tString s = p.toContextLine();
\t\tif (p.type == Percept.Type.FOCUS_CHANGED && Boolean.TRUE.equals(p.observing) && p.artifactId != null) { EventFilter f = agent.filterOf(p.artifactId); if (f != null) s += " — with your filter " + f; }
\t\treturn s;
\t}

\tvoid hiddenEvent(Percept p) {''','helper')
wr(J+'AgentArchitecture.java',a)
# ---- the scripted player: a move batched with WAIT, and a refused move batched with WAIT (a failure wakes at once)
sp='/home/claude/work/ttt/src/golden/TttScriptedPlayer.java'; s=rd(sp)
s=one(s,'public int calls = 0; private int focusStep = 0;','public int calls = 0; private int focusStep = 0; private boolean badDone = false;','fields')
s=one(s,'                    action = act("board-01", "play", "{\\"cell\\":" + cell + "}");','''                    if (mode.contains("+batchbad") && !badDone) { for (int i = 0; i < 9; i++) if (cells[i] != '.') { cell = i + 1; break; } badDone = true; }          // a move that the board will refuse
                    action = act("board-01", "play", "{\\"cell\\":" + cell + "}");
                    if (mode.contains("+batch")) action += ",{\\"kind\\":\\"WAIT\\",\\"goal_id\\":\\"" + faber.cases.MissionSeed.ID + "\\"}";          // [INVOKE, WAIT]: nothing to do until something new arrives''','move')
wr(sp,s)
# ---- the prompt
t=rd(PR); shutil.copy(D+'src/main/resources/faber/agent/system-prompt.md',D+'dev/prompt/system-prompt-0.13.md')
t=one(t,"WAIT can never appear in a batch alongside\nanything else (see WAIT's own shape below for why), and FOCUS /","WAIT may appear in a batch only as its last\naction, after INVOKEs only (see WAIT's own shape below), and FOCUS /",'P1')
P2_OLD="commitment you make before waiting on it. WAIT can never be batched\nalongside another action: it is a decision to do nothing this cycle,\nwhich cannot coexist with also committing to something else — if any\naction is genuinely ready, take it instead of WAIT, and if none is,\nWAIT alone."
P2_NEW="""commitment you make before waiting on it.

WAIT can be batched in one way only: **as the last action of a batch of
INVOKEs**, [INVOKE, ..., WAIT]. It says that, after these operations, you
have nothing to do until something new arrives. Their results still
reach you, always (operation_completed with its outputs, operation_failed
with its reason), but a successful completion does not wake you: you see
it together with the next event (or after a timeout), whereas a failure
wakes you at once. Use it when you do not need to read a result now: a
move, a message, a note, a booking whose confirmation you will see anyway.
Do not use it after an operation whose output you need in order to decide
your next step (list_emails, inspect, any read): then take no WAIT, so
that your next turn starts when the result arrives. A WAIT can never come
before another action, nor be batched with a FOCUS or a STOP_OBSERVING: if
another action is genuinely ready, take it instead of WAIT, and if none
is, WAIT alone."""
t=one(t,P2_OLD,P2_NEW,'P2')
t=one(t,"     STOP_OBSERVING action, or from the artifact being disposed while\n     you were observing it.\n","     STOP_OBSERVING action, or from the artifact being disposed while\n     you were observing it. When you gave a filter, the line ends with it\n     (\"with your filter {...}\"), so that you know which filter is in force.\n",'P3')
t=one(t,"filter, the event says that the filter was replaced.","filter, the event says that the filter was replaced, and ends with the\n     filter now in force.",'P4')
wr(PR,t)
print("batched WAIT, the focus confirmation, the scripted modes and the prompt text written")


# ---- stageH
import re,os,shutil,difflib
D='/mnt/user-data/outputs/faber-clean/'; W='/home/claude/work/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
q=D+'tools/audit/view_audit.py'; s=rd(q)
s=one(s,'def read_run(path):\n','''OUTPUT_OPS = {"list_emails", "list_available_dates", "inspect", "list_pending", "get_expense", "read_note", "list_notes", "get_manual", "list_alerts", "choose_info"}


def batch_wait_of(cycles):
    """The batched WAIT ([INVOKE..., WAIT] in one act): how many, how many after an operation whose output the agent needs (the misuse: it will see the result only with the next event), and how many were followed by an idle gap above 20 s."""
    def clock(b):
        m = re.search(r"now (\\d\\d):(\\d\\d):(\\d\\d)", b); return int(m.group(1)) * 3600 + int(m.group(2)) * 60 + int(m.group(3)) if m else None
    out = {"batched_waits": 0, "batched_wait_output_ops": 0, "batched_wait_idle": 0}
    for i, (n, body) in enumerate(cycles):
        inv = [m.group(1).split(".")[-1] for m in re.finditer(r"(?m)^invoke ([\\w-]+\\.\\w+)\\(", body) if "get_manual" not in m.group(1)]
        if inv and re.search(r"(?m)^wait\\s*$", body):
            out["batched_waits"] += 1
            if any(o in OUTPUT_OPS for o in inv): out["batched_wait_output_ops"] += 1
            if i + 1 < len(cycles):
                a, b = clock(body), clock(cycles[i + 1][1])
                if a is not None and b is not None and b - a > 20: out["batched_wait_idle"] += 1
    return out


def read_run(path):
''','fn')
m=re.search(r'(    return )dict\((\{"path": path, "layout": layout_of\(t\).*\}), \*\*churn_of\(cycles\)\)\n',s); assert m,"return"
s=s[:m.start()]+m.group(1)+'dict('+m.group(2)+', **churn_of(cycles), **batch_wait_of(cycles))\n'+s[m.end():]
s=one(s,"    if per_folder:\n        by = collections.defaultdict(list)","""    if runs:
        bw = sum(r["batched_waits"] for r in runs)
        out.append(f"  BATCHED WAIT over {len(runs)} runs: {bw} ([INVOKE..., WAIT] in one act) in {n(runs, lambda r: r['batched_waits'] > 0)} runs; after an operation whose output is needed (the misuse: the result is seen only with the next event) {sum(r['batched_wait_output_ops'] for r in runs)}; followed by an idle gap above 20 s {sum(r['batched_wait_idle'] for r in runs)}")
    if per_folder:
        by = collections.defaultdict(list)""",'report')
s=one(s,'    want("a FOCUS that equals the default delivery, and the same filter said again"','''    log("bw.log", cyc(2, ["user-console-01", "mission-01"], 'invoke board-01.play({"cell":5})\\nwait\\n') + cyc(3, ["user-console-01", "mission-01"], 'invoke email-01.list_emails({})\\nwait\\n') + cyc(4, ["user-console-01", "mission-01"], 'invoke board-01.play({"cell":1})\\n'))
    R["bw.log"] = read_run(os.path.join(d, "bw.log"))
    want("the batched WAIT: two of them, one after an operation whose output is needed", (R["bw.log"]["batched_waits"], R["bw.log"]["batched_wait_output_ops"]), (2, 1))
    want("a FOCUS that equals the default delivery, and the same filter said again"''','selftest')
wr(q,s)
c=rd(D+'verify/check.sh')
c=one(c,'exit $rc\n','''echo -n "[batchwait] "
for m in perfect+batchwait perfect+batchbad; do timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer $m --opponent=sloppy --games=1 --seed=3 --think-ms=400 --filter=turn > target/ttt-$m.log 2>&1; done
c_bw=$(grep -c '^=== cycle' target/ttt-perfect+batchwait.log); ok_bw=$(grep "scenario_end" target/ttt-perfect+batchwait.log | grep -c "stalled=0 reported=1 .*refused=0")
ok_bb=$(grep "scenario_end" target/ttt-perfect+batchbad.log | grep -c "stalled=0 reported=1 .*refused=1")
wake=$(python3 - target/ttt-perfect+batchbad.log << 'PYEND'
import re,sys
t=open(sys.argv[1],encoding="utf-8").read()
parts=re.split(r"(?m)^=== cycle (\\d+) ===\\n",t); cyc=[(int(parts[i]),parts[i+1]) for i in range(1,len(parts),2)]
def secs(b):
    m=re.search(r"now (\\d\\d):(\\d\\d):(\\d\\d)",b); return int(m.group(1))*3600+int(m.group(2))*60+int(m.group(3))
gap=99
for i,(k,b) in enumerate(cyc):
    pc=re.search(r"\\[NEW PERCEPTS\\]\\n(.*?)(?=\\n\\*\\*\\* |\\n\\[[A-Z])",b,re.S)
    if pc and "operation_failed(" in pc.group(1) and i>0: gap=secs(b)-secs(cyc[i-1][1]); break
print(gap)
PYEND
)
if [ "$ok_bw" = 1 ] && [ "$c_bw" -le 11 ] && [ "$ok_bb" = 1 ] && [ "$wake" -le 10 ]; then
  echo "a batched WAIT lets an agent that dropped the echo of its own moves play a game in $c_bw cycles (14 without it), and the refusal of a batched move woke the agent after $wake s: the results still arrive, and a failure wakes at once"
else echo "FAILED: batched game ok $ok_bw in $c_bw cycles; refused-move game ok $ok_bb, the failure woke the agent after $wake s"; rc=1; fi
exit $rc
''','check')
wr(D+'verify/check.sh',c)
print("audit and check updated")
