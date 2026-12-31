#!/bin/bash
# Records what the clean build sends the model in each reference case and compares it with the recordings of the research build (R2.40) in verify/golden/<case>/.
# For each call the build's context must be one of the contexts that the research build produced at that call; the report names the calls that have more than one, and a run may end after fewer calls if the research build's did.
set -e; cd "$(dirname "$0")/.."
LIBS=${LIBS:-$(cat target/classpath.txt 2>/dev/null || true)}; export LIBS
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dfaber.prompt=v0.23 -Dfaber.notebook=off -Dfaber.resolved=ids"          # the references are the research build's contexts: they are checked on the CONTROL, the notebook off and the line of closed goals with ids only (the flat notebook and the gist are the defaults and have their own guards)
bash build.sh
mkdir -p target/verify-classes
javac -encoding UTF-8 --release 17 -cp "target/classes:$LIBS" -d target/verify-classes verify/src/golden/*.java
rc=0
for c in ${CASES:-inbox change building-alert building-scope expense-1 expense-3 expense-4 expense-5 expense-6}; do          # CASES="expense-1 expense-3" runs only those
  java -Dfaber.test.deliverOperationStarted=true -cp "target/verify-classes:target/classes:$LIBS" golden.TranscriptRecorder $c target/$c-clean.txt clean >/dev/null 2>&1 || true
  echo -n "[$c] "; python3 verify/compare.py target/$c-clean.txt verify/golden/$c || rc=1
done
java -cp "target/verify-classes:target/classes:$LIBS" golden.ExpenseDataDump target/expense-data.tsv >/dev/null 2>&1 || true
echo -n "[expense-data] "
if cmp -s verify/golden/expense-data/claims.tsv target/expense-data.tsv && cmp -s verify/golden/expense-data/policy.txt src/main/resources/faber/cases/expense/policy.txt && cmp -s verify/golden/expense-data/mission.json src/main/resources/faber/cases/expense/mission.json; then
  echo "the six claims (summary, JSON, expected decision), the policy text and the mission text are identical to the research build's"
else echo "DIFFERENT from the research build's claims, policy text or mission text"; rc=1; fi
echo -n "[tictactoe] "
ttt_rules=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.TicTacToeCheck 2>&1 | grep "^tictactoe-rules" | head -1)
ttt_smoke=$(timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer perfect --opponent=sloppy --games=1 --seed=3 --think-ms=400 2>&1 | grep "scenario_end" | head -1)
if [ "$ttt_rules" = "tictactoe-rules: OK" ] && echo "$ttt_smoke" | grep -q "games=1 .*stalled=0 reported=1 .*refused=0"; then
  echo "the rules and the ground truth hold; a scripted game ran end to end (the driver, the board, the agent's cycle, the scoring): $(echo "$ttt_smoke" | grep -o 'agent_moves=[0-9]*')"
else echo "FAILED: $ttt_rules | $ttt_smoke"; rc=1; fi
echo -n "[events] "
ev=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.EventFilterCheck 2>&1 | grep "^events:" | head -1)
for f in off turn; do timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer perfect --opponent=sloppy --games=1 --seed=3 --think-ms=400 --filter=$f > target/ttt-$f.log 2>&1; done
c_off=$(grep -c '^=== cycle' target/ttt-off.log); c_turn=$(grep -c '^=== cycle' target/ttt-turn.log)
ok_turn=$(grep "scenario_end" target/ttt-turn.log | grep -c "stalled=0 reported=1 .*refused=0")
res_turn=$(grep -c '^- operation_completed(' target/ttt-turn.log)
for m in perfect+focus perfect+badfocus perfect+namesop; do timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer $m --opponent=sloppy --games=1 --seed=3 --think-ms=400 --filter=model > target/ttt-$m.log 2>&1; done
ok_focus=$(grep "scenario_end" target/ttt-perfect+focus.log | grep -c "stalled=0 reported=1 .*refused=0")
retries_bad=$(grep -c '^\[RETRY\] cycle' target/ttt-perfect+badfocus.log); ok_bad=$(grep "scenario_end" target/ttt-perfect+badfocus.log | grep -c "stalled=0 reported=1 .*refused=0")
retries_ops=$(grep -c '^\[RETRY\] cycle' target/ttt-perfect+namesop.log); ok_ops=$(grep "scenario_end" target/ttt-perfect+namesop.log | grep -c "stalled=0 reported=1 .*refused=0"); why_ops=$(grep -c "always reach you" target/ttt-perfect+namesop.log)
if [ "$ev" = "events: OK" ] && [ "$ok_turn" = 1 ] && [ "$res_turn" -ge 3 ] && [ "$ok_focus" = 1 ] && [ "$retries_bad" -ge 1 ] && [ "$ok_bad" = 1 ] && [ "$retries_ops" -ge 1 ] && [ "$ok_ops" = 1 ] && [ "$why_ops" -ge 1 ]; then
  echo "the filter language holds; with a filter (set by the application, or written by the agent) the results of its own operations still reach the agent ($res_turn operation_completed percepts in a game); a badly written filter, and a filter that names operation_completed, are refused with their reasons and retried, and the game still completes"
else echo "FAILED: $ev | results delivered with the turn filter $res_turn; ok: $ok_turn $ok_focus $ok_bad $ok_ops; retries bad $retries_bad names-a-result $retries_ops (reason said $why_ops)"; rc=1; fi
echo -n "[started] "
java -cp "target/verify-classes:target/classes:$LIBS" golden.TranscriptRecorder expense-1 target/started-default.txt clean >/dev/null 2>&1
java -Dfaber.test.deliverOperationStarted=true -cp "target/verify-classes:target/classes:$LIBS" golden.TranscriptRecorder expense-1 target/started-research.txt clean >/dev/null 2>&1
s_def=$(grep -c 'operation_started(' target/started-default.txt); s_res=$(grep -c 'operation_started(' target/started-research.txt); pend=$(grep -c 'target: expense-system-01' target/started-default.txt)
ttt_started=$(grep -c '^- operation_started(' target/ttt-off.log)
timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer perfect+focus --opponent=sloppy --games=1 --seed=3 --think-ms=400 --filter=own --board-observe=agent --board-manual=events > target/ttt-agent.log 2>&1
c_ag=$(grep -c '^=== cycle' target/ttt-agent.log); ok_ag=$(grep "scenario_end" target/ttt-agent.log | grep -c "stalled=0 reported=1 .*refused=0")
if [ "$s_def" -lt "$s_res" ] && [ "$pend" -ge 1 ] && [ "$ttt_started" -ge 1 ] && [ "$ok_ag" = 1 ]; then
  echo "operation_started is not delivered by default to an agent that does not observe the artifact ($s_def lines against $s_res with the research delivery), the pending operation is still in the mechanical log, an observed artifact still delivers it, and an agent that has to FOCUS the board itself with a filter plays a game in $c_ag cycles"
else echo "FAILED: started lines default $s_def research $s_res; pending in the log $pend; observed artifacts deliver it $ttt_started; the FOCUS game ok $ok_ag in $c_ag cycles"; rc=1; fi
echo -n "[batchwait] "
for m in perfect+batchwait perfect+batchbad; do timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer $m --opponent=sloppy --games=1 --seed=3 --think-ms=400 --filter=turn > target/ttt-$m.log 2>&1; done
c_bw=$(grep -c '^=== cycle' target/ttt-perfect+batchwait.log); ok_bw=$(grep "scenario_end" target/ttt-perfect+batchwait.log | grep -c "stalled=0 reported=1 .*refused=0")
ok_bb=$(grep "scenario_end" target/ttt-perfect+batchbad.log | grep -c "stalled=0 reported=1 .*refused=1")
wake=$(python3 - target/ttt-perfect+batchbad.log << 'PYEND'
import re,sys
t=open(sys.argv[1],encoding="utf-8").read()
parts=re.split(r"(?m)^=== cycle (\d+) ===\n",t); cyc=[(int(parts[i]),parts[i+1]) for i in range(1,len(parts),2)]
def secs(b):
    m=re.search(r"now (\d\d):(\d\d):(\d\d)",b); return int(m.group(1))*3600+int(m.group(2))*60+int(m.group(3))
gap=99
for i,(k,b) in enumerate(cyc):
    pc=re.search(r"\[NEW PERCEPTS\]\n(.*?)(?=\n\*\*\* |\n\[[A-Z])",b,re.S)
    if pc and "operation_failed(" in pc.group(1) and i>0: gap=secs(b)-secs(cyc[i-1][1]); break
print(gap)
PYEND
)
if [ "$ok_bw" = 1 ] && [ "$c_bw" -le 11 ] && [ "$ok_bb" = 1 ] && [ "$wake" -le 10 ]; then
  echo "a batched WAIT lets an agent that dropped the echo of its own moves play a game in $c_bw cycles (14 without it), and the refusal of a batched move woke the agent after $wake s: the results still arrive, and a failure wakes at once"
else echo "FAILED: batched game ok $ok_bw in $c_bw cycles; refused-move game ok $ok_bb, the failure woke the agent after $wake s"; rc=1; fi
echo -n "[batchtrigger] "
for m in perfect+batchwait perfect+batchtrigger; do timeout 150 java -cp "target/verify-classes:target/classes:$LIBS" golden.TttScriptedPlayer $m --opponent=sloppy --games=1 --seed=3 --think-ms=3000 --filter=turn > target/ttt3-$m.log 2>&1; done
trig=$(python3 - target/ttt3-perfect+batchwait.log target/ttt3-perfect+batchtrigger.log << 'PYEND2'
import re,sys
def mean_gap(path):
    t=open(path,encoding="utf-8").read()
    parts=re.split(r"(?m)^=== cycle (\d+) ===\n",t); cyc=[(int(parts[i]),parts[i+1]) for i in range(1,len(parts),2)]
    def secs(b): m=re.search(r"now (\d\d):(\d\d):(\d\d)",b); return int(m.group(1))*3600+int(m.group(2))*60+int(m.group(3))
    gaps=[secs(cyc[i+1][1])-secs(b) for i,(k,b) in enumerate(cyc[:-1]) if re.search(r"(?m)^invoke board-01\.play",b)]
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
echo -n "[notebook] "
nbu=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.NotebookFlatCheck 2>&1 | grep "^notebook-flat:" | head -1)
mkdir -p target/nb6 && nb6=$( (cd target/nb6 && java -Dfaber.notebook=flat -cp "../verify-classes:../classes:$LIBS" golden.NotebookScenario6Check 2>&1 | grep "^notebook-scenario6:" | head -1) )
case "$nbu|$nb6" in
  "notebook-flat: OK|notebook-scenario6: OK"*) echo "the flat notebook (-Dfaber.notebook=flat): its tiers, budget, gist rule and rendering hold, and nothing changes with the switch off; end to end, an agent with no memory of its own applied the preference in scenario 6 by reading it in WORKSPACE, then archived and recalled the note (${nb6#*(})" ;;
  *) echo "FAILED: $nbu | $nb6"; rc=1 ;;
esac
echo -n "[mindstate] "
if grep -q '^\*\*\* MIND STATE \*\*\*' target/ttt-perfect+batchwait.log && ! grep -q '^\*\*\* MENTAL FLOW STATE \*\*\*' target/ttt-perfect+batchwait.log && grep -q '^\[MENTAL FLOW STATE\]' target/ttt-perfect+batchwait.log; then
  echo "the log section that holds the harness's ledger and the model's narration is MIND STATE; the model's own block keeps the name MENTAL FLOW STATE (the model's context is unchanged: the references above)"
else echo "FAILED: the log header of the mind section"; rc=1; fi
echo -n "[notesscenarios] "
# (the check exports resolved=ids for the references: closereason and closereason-off need the gist, so they set it themselves)
for m in stale-window stale-forget stale-forget-noconfirm stale-forget-authority many cue scope-right scope-over prov-right prov-confab resolved-off resolved-gist ops-right ops-right-b ops-confab focuswait closereason closereason-off withdraw tl-race-yes tl-race-none tl-parallel; do
  mkdir -p target/ns-$m
  ( cd target/ns-$m; OPT="-Dfaber.notebook=flat"; [ $m = many ] && OPT="$OPT -Dfaber.notebook.budget=500"; [ $m = resolved-gist ] && OPT="$OPT -Dfaber.resolved=gist"; [ $m = resolved-off ] && OPT="$OPT -Dfaber.resolved=ids"; [ $m = withdraw ] && OPT="$OPT -Dfaber.closereason=on -Dfaber.resolved=gist"; [ $m = closereason ] && OPT="$OPT -Dfaber.closereason=on -Dfaber.resolved=gist"; [ $m = closereason-off ] && OPT="$OPT -Dfaber.resolved=gist"; JTO_RUN="$JAVA_TOOL_OPTIONS"; case $m in tl-*) JTO_RUN="-Dfile.encoding=UTF-8"; OPT="$OPT -Dfaber.triggers=list" ;; esac; JAVA_TOOL_OPTIONS="$JTO_RUN" java $OPT -cp "../verify-classes:../classes:$LIBS" golden.NotesScenariosCheck $m > ../ns-$m.out 2>&1 ) &
done
wait
nsok=1; nsbad=""; for m in stale-window stale-forget stale-forget-noconfirm stale-forget-authority many cue scope-right scope-over prov-right prov-confab resolved-off resolved-gist ops-right ops-right-b ops-confab focuswait closereason closereason-off withdraw tl-race-yes tl-race-none tl-parallel; do l=$(grep -h "^notes-scenario" target/ns-$m.out | head -1); case "$l" in *": OK"*) ;; *) nsok=0; nsbad="$nsbad | $l" ;; esac; done
if [ $nsok = 1 ]; then echo "the stress scenarios of the notes (14 Window, 14 Forget, 15, 16, 17 right and over-scoped, 18 honest and confabulating, 19 honest and confabulating, a WAIT batched with a FOCUS accepted and the confirmation of the FOCUS not waking the agent, the reason of a closing (on) shown in the next turn and in the line of closed goals and ignored (off), the line of closed goals off and with gists) run end to end under the flat notebook: a scripted agent with no memory of its own, reading its notes alone, applies a changed preference, does not apply a withdrawn one, applies the two relevant facts after a small budget forced it to archive, and follows a style rule in every message"
else echo "FAILED:$nsbad"; rc=1; fi
echo -n "[resolved] "
rl=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.ResolvedLineCheck 2>&1 | grep "^resolved-line:" | head -1)
if [ "$rl" = "resolved-line: OK" ]; then echo "the line of closed goals: the gist is the default and -Dfaber.resolved=ids gives the old text back; each closed goal carries the gist of its description under a cap per goal and a budget favouring the most recent"; else echo "FAILED: $rl"; rc=1; fi
echo -n "[idleturn] "
it=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.IdleTurnCheck 2>&1 | grep "^idle-turn:" | head -1)
for m in prov-right ops-right-b focuswait stale-forget; do
  mkdir -p target/ns-idle-$m
  ( cd target/ns-idle-$m; java -Dfaber.notebook=flat -Dfaber.idle=empty -cp "../verify-classes:../classes:$LIBS" golden.NotesScenariosCheck $m > ../ns-idle-$m.out 2>&1 ) &
done
wait
itok=1; itbad=""; for m in prov-right ops-right-b focuswait stale-forget; do l=$(grep -h "^notes-scenario" target/ns-idle-$m.out | head -1); case "$l" in *": OK"*"turns with no action"*) ;; *) itok=0; itbad="$itbad | $l" ;; esac; done
if [ "$it" = "idle-turn: OK" ] && [ $itok = 1 ]; then echo "the turn with no action (opt-in, -Dfaber.idle=empty): an empty actions array is the idle turn (a reasoning step stays a reasoning step, a lone WAIT is accepted, the batched WAIT stays), refused as before with the switch off; four scripted scenarios (18 honest, 19 B honest, the WAIT batched with a FOCUS, 14 Forget) run end to end with the scripted agent saying nothing-to-do with an empty array"
else echo "FAILED: $it$itbad"; rc=1; fi
echo -n "[timedwait] "
tw=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.TimedWaitCheck 2>&1 | grep "^timed-wait:" | head -1)
tw_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.prompt=v0.23 -Dfaber.idle=empty -Dfaber.timedwait=on -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_tw=$(grep '^timedwait=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
mkdir -p target/ns-tw-focuswait; ( cd target/ns-tw-focuswait; java -Dfaber.notebook=flat -Dfaber.idle=empty -Dfaber.timedwait=on -cp "../verify-classes:../classes:$LIBS" golden.NotesScenariosCheck focuswait > ../ns-tw-focuswait.out 2>&1 )
twl=$(grep -h "^notes-scenario" target/ns-tw-focuswait.out | head -1)
if [ "$tw" = "timed-wait: OK" ] && [ "$tw_h" = "$want_tw" ] && [ -n "$tw_h" ] && case "$twl" in *": OK"*"timed WAITs (seconds)"*) true ;; *) false ;; esac; then echo "the timed WAIT (opt-in, -Dfaber.timedwait=on, with the idle variant): seconds 1 to 300 parsed and refused with the reason outside them, the bare WAIT stays an alias, the prompt variant loads (every sentence once) and is pinned ($tw_h), and the scripted agent's timed WAIT closing a batch runs end to end"
else echo "FAILED: $tw | prompt $tw_h (pinned $want_tw) | $twl"; rc=1; fi
echo -n "[attention] "
at=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=off" java -cp "target/verify-classes:target/classes:$LIBS" golden.AttentionCheck 2>&1 | grep "^attention:" | head -1)
at_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.attention=off -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_at=$(grep '^m1=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
for m in prov-right ops-right-b stale-forget focuswait; do
  mkdir -p target/ns-att-$m
  ( cd target/ns-att-$m; JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=off" java -Dfaber.attention=off -cp "../verify-classes:../classes:$LIBS" golden.NotesScenariosCheck $m > ../ns-att-$m.out 2>&1 ) &
done
wait
atok=1; atbad=""; for m in prov-right ops-right-b stale-forget focuswait; do l=$(grep -h "^notes-scenario" target/ns-att-$m.out | head -1); case "$l" in *": OK"*) ;; *) atok=0; atbad="$atbad | $l" ;; esac; done
if [ "$at" = "attention: OK" ] && [ "$at_h" = "$want_at" ] && [ -n "$at_h" ] && [ $atok = 1 ]; then echo "the attention rule is the default of the milestone m2 (what starts the next turn: after a turn that acted and took no WAIT the next turn starts when the own completion or failure, or anything else new already queued, arrives; the own start and the confirmation of the own FOCUS do not wake it; a trigger-named start does; the 30 s timeout stays; the paragraph is in the prompt once), and -Dfaber.attention=off is the previous milestone m1: its prompt is pinned ($at_h) and four scripted scenarios still run end to end on it"
else echo "FAILED: $at | prompt $at_h (pinned $want_at)$atbad"; rc=1; fi
echo -n "[triggers] "
tl=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=off" java -cp "target/verify-classes:target/classes:$LIBS" golden.TriggerListCheck 2>&1 | grep "^trigger-list:" | head -1)
tl_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.triggers=list -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_tl=$(grep '^triggers=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
tl_single=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.triggers=single -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
tl_def=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_ms=$(grep '^milestone=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
if [ "$tl" = "trigger-list: OK" ] && [ "$tl_h" = "$want_tl" ] && [ -n "$tl_h" ] && [ "$tl_def" = "$want_tl" ] && [ "$tl_single" = "$want_ms" ]; then echo "the list of pending triggers (the DEFAULT of the milestone m3, 0.30.0; -Dfaber.triggers=single gives the single slot and the prompt of m2, pinned $tl_single): ids, groups, replacement by id, retirement of a group when one of its triggers is addressed, withdrawal, the parser's refusals, the plain pending_trigger as the id main; with single the list is ignored; the default prompt is the list prompt ($tl_def); the list prompt is pinned ($tl_h); the three scripted worlds (a race decided by the answer, a race decided by the time running out, two waits on one goal) are in the notes scenarios above"
else echo "FAILED: $tl | list prompt $tl_h (pinned $want_tl) | default prompt $tl_def (pinned $want_tl) | single $tl_single (pinned $want_ms)"; rc=1; fi
echo -n "[episodes-artifact] "
ea=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=on" java -cp "target/verify-classes:target/classes:$LIBS" golden.EpisodesCheck 2>&1 | grep "^episodes:" | head -1)
ea_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=on" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_ep=$(grep '^episodes=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
if [ "$ea" = "episodes: OK" ] && [ "$ea_h" = "$want_ep" ] && [ -n "$ea_h" ]; then echo "the Episodes artifact (extension, -Dfaber.episodes=on, off by default; prompt with the extension $ea_h, the milestone prompt unchanged when off): the harness writes the facts, the agent reads the timeline, one episode, filtered facts"
else echo "FAILED: $ea | prompt $ea_h (pinned $want_ep)"; rc=1; fi
echo -n "[episodes-front] "
ef=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.record=excerpt -Dfaber.closing=off" java -cp "target/verify-classes:target/classes:$LIBS" golden.EpisodesFrontCheck 2>&1 | grep "^episodes-front:" | head -1)
ef_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.record=excerpt -Dfaber.closing=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_ef=$(grep '^episodesfront=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
if [ "$ef" = "episodes-front: OK" ] && [ "$ef_h" = "$want_ef" ] && [ -n "$ef_h" ]; then echo "the extension announced in the body of the prompt (-Dfaber.episodes=front; prompt $ef_h): four standing artifacts, the concept and the rules in their sections, no appended section"
else echo "FAILED: $ef | prompt $ef_h (pinned $want_ef)"; rc=1; fi
echo -n "[closing] "
clok=1; clmsg=""
for v in off outcome full; do
  cl=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.record=excerpt -Dfaber.closing=$v" timeout 330 java -cp "target/verify-classes:target/classes:$LIBS" golden.ClosingCheck 2>&1 | grep "^closing:\|^  WRONG" | tr '\n' ' ')
  clh=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.record=excerpt -Dfaber.closing=$v" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
  case $v in off) k=episodesfront ;; *) k=closing$v ;; esac; w=$(grep "^$k=" verify/golden/PROMPT-LINEAGE | cut -d= -f2)
  { [ "$cl" = "closing: OK " ] && [ -n "$clh" ] && [ "$clh" = "$w" ]; } || { clok=0; clmsg="$clmsg | $v: $cl prompt $clh (pinned $w)"; }
done
if [ $clok = 1 ]; then echo "what closing a goal leaves behind (0.44.0; full is the default since 0.46.0): with -Dfaber.closing=outcome the line of closed goals says what came of an achieved goal, with full the harness also says when the plan of the goal above was not revised; off shows what it showed; scenario 37 runs to its end in the three arms"
else echo "FAILED:$clmsg"; rc=1; fi
echo -n "[whole-words] "
wwok=1; wwmsg=""
for v in "-Dfaber.record=excerpt -Dfaber.closing=off" ""; do
  ww=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 $v" timeout 450 java -cp "target/verify-classes:target/classes:$LIBS" golden.WholeWordsCheck 2>&1 | grep "^whole-words:\|^  WRONG" | tr '\n' ' '); [ "$ww" = "whole-words: OK " ] || { wwok=0; wwmsg="$wwmsg | $v: $ww"; }
done
for v in "words=-Dfaber.closing=off" "wordsoutcome=-Dfaber.closing=outcome" "wordsclosing=-Dfaber.beliefs=off" "episodesfront=-Dfaber.record=excerpt -Dfaber.closing=off"; do
  k=${v%%=*}; wh=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 ${v#*=}" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); w=$(grep "^$k=" verify/golden/PROMPT-LINEAGE | cut -d= -f2)
  { [ -n "$wh" ] && [ "$wh" = "$w" ]; } || { wwok=0; wwmsg="$wwmsg | $k: prompt $wh (pinned $w)"; }
done
if [ $wwok = 1 ]; then echo "words kept whole in the record (0.45.0; the default since 0.46.0): what was said to the agent and what it wrote itself, whole; what operations returned, an excerpt; a cut in a list says where the rest is; the request belongs to the goal it opened; a result says what its limit or its goal left out (0.46.0); with -Dfaber.record=excerpt -Dfaber.closing=off the agent is that of 0.43.0 to 0.45.0; scenario 38 runs to its end, each part after the word of the user"
else echo "FAILED:$wwmsg"; rc=1; fi
echo -n "[trips] "
tr1=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" timeout 60 java -cp "target/verify-classes:target/classes:$LIBS" golden.TripScenariosCheck 2>&1 | grep "^trip-scenarios:" | head -1)
tr2=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.prompt=v0.23" timeout 60 java -cp "target/verify-classes:target/classes:$LIBS" golden.TripScenariosCheck legacy 2>&1 | grep "^trip-scenarios:" | head -1)
if [ "$tr1" = "trip-scenarios: OK" ] && [ "$tr2" = "trip-scenarios: OK" ]; then echo "scenarios 10 and 11 (0.43.1): the request, carried out literally in the world of the scenario, gives exactly the bookings printed as [EXPECT]; v0.23 keeps the requests of the research recordings"
else echo "FAILED: $tr1 | v0.23: $tr2"; rc=1; fi
echo -n "[lunch] "
lu=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" timeout 400 java -cp "target/verify-classes:target/classes:$LIBS" golden.LunchScenarioCheck 2>&1 | grep "^lunch:\|^  WRONG" | tr '\n' ' ')
if [ "$lu" = "lunch: OK " ]; then echo "scenario 39 (0.46.1), what the agent holds true: each mistake has its own reading, and the scenario runs to its end: told, an event seen once, a property, the order, the question why"
else echo "FAILED: $lu"; rc=1; fi
echo -n "[two-meals] "
two_meals() { JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" timeout 600 java -cp "target/verify-classes:target/classes:$LIBS" golden.TwoMealsCheck $1 2>&1 | grep "^two-meals:\|^  WRONG" | tr '\n' ' '; }
tm_f=$(mktemp); two_meals wrong > "$tm_f" & tm_p=$!
tm_g=$(mktemp); two_meals shown > "$tm_g" & tm_q=$!
tm=$(two_meals right); wait $tm_p; wait $tm_q; tm="$tm| $(cat "$tm_f")| $(cat "$tm_g")"; rm -f "$tm_f" "$tm_g"
if [ "$tm" = "two-meals: OK | two-meals: OK | two-meals: OK " ]; then echo "scenario 40 (0.48.0), beliefs that last, serve two goals and change: each mistake has its own reading at its step; a right agent is read as right, one that does not hold the correction is found out at the last cancellation; with --orders=shown (0.52.0) what is ordered is in view, and right when an operation ends"
else echo "FAILED: $tm"; rc=1; fi
echo -n "[closed-goals] "
cg=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" timeout 600 java -cp "target/verify-classes:target/classes:$LIBS" golden.ClosedGoalsCheck 2>&1 | grep "^closed-goals:\|^  WRONG" | tr '\n' ' ')
if [ "$cg" = "closed-goals: OK " ]; then echo "scenario 41 (0.50.0), a belief needed after its goal has closed: each result has its own reading, a run in which no goal closed says so, and the scenario runs to its end"
else echo "FAILED: $cg"; rc=1; fi
echo -n "[three-seminars] "
se=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" timeout 600 java -cp "target/verify-classes:target/classes:$LIBS" golden.SeminarsCheck 2>&1 | grep "^three-seminars:\|^  WRONG" | tr '\n' ' ')
if [ "$se" = "three-seminars: OK " ]; then echo "scenario 42 (0.51.0), letting go of what no longer matters: each mistake has its own reading, the list of beliefs is looked at after each step, and the scenario runs to its end"
else echo "FAILED: $se"; rc=1; fi
echo -n "[beliefs] "
be0=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.beliefs=off" timeout 60 java -cp "target/verify-classes:target/classes:$LIBS" golden.BeliefsCheck 2>&1 | grep "^beliefs:\|^  WRONG" | tr '\n' ' ')
be1=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" timeout 400 java -cp "target/verify-classes:target/classes:$LIBS" golden.BeliefsCheck 2>&1 | grep "^beliefs:\|^  WRONG" | tr '\n' ' ')
be_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_be=$(grep '^beliefs=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
if [ "$be0" = "beliefs: OK " ] && [ "$be1" = "beliefs: OK " ] && [ -n "$be_h" ] && [ "$be_h" = "$want_be" ]; then echo "beliefs in one list (0.51.0, the default since 0.53.0; prompt $be_h): read leniently, shown whole in every turn apart from the goals, revised by id, none leaves when a goal closes; with -Dfaber.beliefs=off nothing of it is there"
else echo "FAILED: off $be0 | list $be1 | prompt $be_h (pinned $want_be)"; rc=1; fi
echo -n "[clock-date] "
cd1=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" timeout 240 java -cp "target/verify-classes:target/classes:$LIBS" golden.ClockDateCheck 2>&1 | grep "^clock-date:" | head -1)
cd2=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.prompt=v0.23" timeout 60 java -cp "target/verify-classes:target/classes:$LIBS" golden.ClockDateCheck legacy 2>&1 | grep "^clock-date:" | head -1)
if [ "$cd1" = "clock-date: OK" ] && [ "$cd2" = "clock-date: OK" ]; then echo "the clock line says the day (0.42.0): the real one, or the scenario's (2026-12-01, --today=...), in the header and in every context of a scripted run; every stamp has its day (0.43.0: percepts, notes, reflexes, pending operations, the record of the past, over several days too); --today=off and v0.23 show the time alone"
else echo "FAILED: $cd1 | v0.23: $cd2"; rc=1; fi
echo -n "[episodes-default] "
dd_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
do_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
dl_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.triggers=single" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
want_df=$(grep '^beliefs=' verify/golden/PROMPT-LINEAGE | cut -d= -f2); want_m3=$(grep '^triggers=' verify/golden/PROMPT-LINEAGE | cut -d= -f2); want_ms=$(grep '^milestone=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
if [ "$dd_h" = "$want_df" ] && [ "$do_h" = "$want_m3" ] && [ "$dl_h" = "$want_ms" ] && [ -n "$dd_h" ]; then echo "the DEFAULT strategy is front since 0.41.0, with whole words and the closing in full since 0.46.0 (no switch: prompt $dd_h; -Dfaber.episodes=off: m3 $do_h, byte for byte the control; -Dfaber.triggers=single: m2 $dl_h, the earlier prompts have no episodes by default)"
else echo "FAILED: default $dd_h (pinned $want_df) | off $do_h (pinned $want_m3) | single $dl_h (pinned $want_ms)"; rc=1; fi
echo -n "[episodes] "
ep=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=off" java -cp "target/verify-classes:target/classes:$LIBS" golden.EpisodeScenariosCheck 2>&1 | grep "^episode-scenarios:" | head -1)
if [ "$ep" = "episode-scenarios: OK" ]; then echo "the schedules of the episodic-memory scenarios 23 to 27 have the shape the baseline measured (questions about the past after a reason given, a withdrawal, nothing done, a long run, an early and a late question); the readers tools/memory/episode_read.py and past_questions.py have their selftests"
else echo "FAILED: $ep"; rc=1; fi
echo -n "[turns] "
tu=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=off" timeout 300 java -cp "target/verify-classes:target/classes:$LIBS" golden.TurnsCheck 2>&1 | grep "^turns:" | head -1)
case "$tu" in "turns: OK"*) echo "a user who takes turns (scenario 31) sends each message only after the agent has answered the previous one and settled, and none is lost ($tu)";; *) echo "FAILED: $tu"; rc=1;; esac
python3 tools/memory/episode_read.py --selftest >/dev/null 2>&1 && python3 tools/memory/speechact_read.py --selftest >/dev/null 2>&1 && python3 tools/memory/speechact_trace.py --selftest >/dev/null 2>&1 && python3 tools/memory/past_questions.py --selftest >/dev/null 2>&1 || { echo "FAILED: a reader selftest"; rc=1; }
echo -n "[default] "
def_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.prompt=v0.23 -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
off_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.prompt=v0.23 -Dfaber.notebook=off -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
want_def=$(grep '^default=' verify/golden/PROMPT-LINEAGE | cut -d= -f2); want_off=$(grep '^clean=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
cr_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.prompt=v0.23 -Dfaber.closereason=on -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_cr=$(grep '^closereason=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
id_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.prompt=v0.23 -Dfaber.idle=empty -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_id=$(grep '^idle=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
if [ "$def_h" = "$want_def" ] && [ "$off_h" = "$want_off" ] && [ "$cr_h" = "$want_cr" ] && [ "$id_h" = "$want_id" ] && [ -n "$def_h" ]; then echo "the flat notebook is the default (prompt $def_h), and -Dfaber.notebook=off gives the control back (prompt $off_h, the one the references are checked with); the opt-in closing reason (-Dfaber.closereason=on) is the prompt $cr_h; the opt-in turn with no action (-Dfaber.idle=empty) is the prompt $id_h"
else echo "FAILED: default prompt $def_h (pinned $want_def), off $off_h (pinned $want_off), closing reason $cr_h (pinned $want_cr), idle turn $id_h (pinned $want_id)"; rc=1; fi
echo -n "[milestone] "
ms=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.triggers=single -Dfaber.episodes=off" java -cp "target/verify-classes:target/classes:$LIBS" golden.MilestoneCheck 2>&1 | grep "^milestone:" | head -1)
ms_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.triggers=single -Dfaber.episodes=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2); want_ms=$(grep '^milestone=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
for m in prov-right ops-right-b focuswait stale-forget closereason; do
  mkdir -p target/ns-ms-$m
  ( cd target/ns-ms-$m; JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.triggers=single -Dfaber.episodes=off" java -cp "../verify-classes:../classes:$LIBS" golden.NotesScenariosCheck $m > ../ns-ms-$m.out 2>&1 ) &
done
wait
msok=1; msbad=""; for m in prov-right ops-right-b focuswait stale-forget closereason; do l=$(grep -h "^notes-scenario" target/ns-ms-$m.out | head -1); case "$l" in *": OK"*"turns with no action"*) ;; *) msok=0; msbad="$msbad | $l" ;; esac; done
case "$(grep -h '^notes-scenario' target/ns-ms-focuswait.out | head -1)" in *"timed WAITs (seconds)"*) ;; *) msok=0; msbad="$msbad | focuswait: no timed WAIT" ;; esac
grep -q "closed_line\|aisle-pref (dropped: the user withdrew the preference)" target/ns-ms-closereason.out || { msok=0; msbad="$msbad | closereason: the reason was not seen"; }
if [ "$ms" = "milestone: OK" ] && [ "$ms_h" = "$want_ms" ] && [ -n "$ms_h" ] && [ $msok = 1 ]; then echo "the milestone m2 (since 0.30.0 given by -Dfaber.triggers=single; prompt $ms_h): the turn with no action, the timed WAIT, the closing reason and the flat notebook are on with no switch, a switch against them is refused with the way back (-Dfaber.prompt=v0.23), and five scripted scenarios run end to end on it (idle turns, a timed batch, the closing reason)"
else echo "FAILED: $ms | prompt $ms_h (pinned $want_ms)$msbad"; rc=1; fi
exit $rc
