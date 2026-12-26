"""0.14.4: stageJ (a completion that a pending trigger is waiting for wakes the agent inside a batched WAIT; the prompt says what a batched WAIT does not mean, and the catch-up practice; the scripted mode +batchtrigger; the prompt guards) and stageK (the [batchtrigger] guard in check.sh)."""

# ---- stageJ
import re,shutil
J='/home/claude/work/clean/src/main/java/faber/agent/'; PR='/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# ---- 1. the harness: a completion that a pending trigger is waiting for wakes the agent inside a batched WAIT
a=rd(J+'AgentArchitecture.java')
a=one(a,'(p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_STARTED));','(p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_STARTED) && !awaitedByATrigger(p));','sense')
a=one(a,'\t/** A percept as the context shows it. A focus says which filter is in force','''\t/** A held start or completion that a PENDING TRIGGER of the agent is waiting for: the agent has declared its interest in it, so it wakes the agent even inside a batched WAIT ("I will check when it comes" cannot be defeated by the batch).
\t *  The operation is still pending in the mechanical log at this point, which is how the trigger's artifact and operation are resolved. */
\tprivate boolean awaitedByATrigger(Percept p) {
\t\tif (p.correlationId == null) return false;
\t\tMechanicalLog.PendingOp op = mechanicalLog.peek(p.correlationId);
\t\tif (op == null) return false;
\t\tString outcome = p.type == Percept.Type.OPERATION_COMPLETED ? "operation_completed" : p.type == Percept.Type.OPERATION_FAILED ? "operation_failed" : "operation_started";
\t\tfor (Intention.PendingTrigger t : List.copyOf(intentionLedger.pendingTriggers().values()))
\t\t\tif (t.signalArtifactId != null && t.signalName != null && t.matches(op.artifactId, outcome, op.operationName, p.toContextLine())) return true;
\t\treturn false;
\t}

\t/** A percept as the context shows it. A focus says which filter is in force''','helper')
wr(J+'AgentArchitecture.java',a)
# ---- 2. the prompt: what a batched WAIT does not mean; the catch-up practice (general, no domain operations)
shutil.copy(D+'src/main/resources/faber/agent/system-prompt.md',D+'dev/prompt/system-prompt-0.15.md')
t=rd(PR)
t=one(t,"intend to use does. A WAIT can never come","""intend to use does.

A WAIT in a batch does not wait for these results: it says that you do
not need them now. To wait for a result, take no WAIT, so that your next
turn starts when it arrives (a completion that a pending trigger of yours
is waiting for also wakes you, even inside a batch).

A WAIT can never come""",'wait meaning')
t=one(t,"an exclude list drops only what you name.\n","""an exclude list drops only what you name. Observation starts now: what
happened before your FOCUS is not delivered to you, so when what you wait
for may already have happened, read the artifact's current state (its
properties, or an operation that reports it) before you rely on a future
event.
""",'catch up')
wr(PR,t)
# ---- 3. the scripted player: a trigger on the completion of its own move, with a WAIT batched
sp='/home/claude/work/ttt/src/golden/TttScriptedPlayer.java'; s=rd(sp)
s=one(s,'private boolean badDone = false, movePending = false;','private boolean badDone = false, movePending = false, trig = false;','fields')
s=one(s,'                    if (mode.contains("+batch")) action +=','                    trig = mode.contains("+batchtrigger");          // I declare that I wait for the completion of this move: it must wake me even inside the batch\n                    if (mode.contains("+batch")) action +=','trigger flag')
s=one(s,'        return new LlmCallResult("<state_of_mind>s</state_of_mind>\\n<intention_changes>\\n[]\\n</intention_changes>\\n<actions>\\n[" + action + "]\\n</actions>", 1, 1, 0, 0);\n    }\n\n    public static void main','        String intent = trig ? "[{\\"goal_id\\":\\"" + faber.cases.MissionSeed.ID + "\\",\\"pending_trigger\\":{\\"condition\\":\\"my move has completed\\",\\"signal_artifact_id\\":\\"board-01\\",\\"signal_name\\":\\"operation_completed\\",\\"operation_name\\":\\"play\\",\\"planned_action\\":\\"read the result of my move\\"}}]" : "[]";\n        trig = false;\n        return new LlmCallResult("<state_of_mind>s</state_of_mind>\\n<intention_changes>\\n" + intent + "\\n</intention_changes>\\n<actions>\\n[" + action + "]\\n</actions>", 1, 1, 0, 0);\n    }\n\n    public static void main','return')
wr(sp,s)
# ---- 4. the guards on the prompt text
p='/home/claude/work/ttt/src/golden/EventFilterCheck.java'; e=rd(p)
e=one(e,'        } catch (Exception e) { failures++; System.out.println("FAILED: the prompt could not be read: " + e); }','''            check("the prompt says what a batched WAIT does not mean, and the catch-up practice, in general terms", prompt.contains("does not wait for these results") && prompt.contains("Observation starts now") && prompt.contains("a pending trigger of yours"));
        } catch (Exception e) { failures++; System.out.println("FAILED: the prompt could not be read: " + e); }''','guards')
wr(p,e)
print("harness, prompt, scripted mode and guards written")


# ---- stageK
import re,os,shutil,difflib
D='/mnt/user-data/outputs/faber-clean/'; W='/home/claude/work/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
c=rd(D+'verify/check.sh')
c=one(c,'exit $rc\n','''echo -n "[batchtrigger] "
for m in perfect+batchwait perfect+batchtrigger; do timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer $m --opponent=sloppy --games=1 --seed=3 --think-ms=3000 --filter=turn > target/ttt3-$m.log 2>&1; done
trig=$(python3 - target/ttt3-perfect+batchwait.log target/ttt3-perfect+batchtrigger.log << 'PYEND2'
import re,sys
def mean_gap(path):
    t=open(path,encoding="utf-8").read()
    parts=re.split(r"(?m)^=== cycle (\\d+) ===\\n",t); cyc=[(int(parts[i]),parts[i+1]) for i in range(1,len(parts),2)]
    def secs(b): m=re.search(r"now (\\d\\d):(\\d\\d):(\\d\\d)",b); return int(m.group(1))*3600+int(m.group(2))*60+int(m.group(3))
    gaps=[secs(cyc[i+1][1])-secs(b) for i,(k,b) in enumerate(cyc[:-1]) if re.search(r"(?m)^invoke board-01\\.play",b)]
    end=re.search(r"scenario_end.*",t); ok="stalled=0 reported=1" in (end.group(0) if end else "")
    return (sum(gaps)/max(1,len(gaps)), ok)
bw,okb=mean_gap(sys.argv[1]); tr,okt=mean_gap(sys.argv[2])
print(("OK" if (okb and okt and bw>=2.5 and tr<=1.5) else "FAIL")+f" batched {bw:.1f} s, with a trigger on the completion {tr:.1f} s")
PYEND2
)
case "$trig" in
  OK*) echo "a move batched with a WAIT waits for the person's move (${trig#OK }); with a pending trigger on the move's completion the completion wakes the agent inside the batch: the declared interest decides" ;;
  *) echo "FAILED: $trig"; rc=1 ;;
esac
exit $rc
''','check')
wr(D+'verify/check.sh',c)
# the record, the pin, the diff
NEW=None
print("check.sh: the trigger guard added")
