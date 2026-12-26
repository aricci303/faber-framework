"""Forced races for the references of the expense cases (0.5.0): throwaway copies of Agent and Artifact with test-only delays, identical in the research and the clean tree.
   python3 batch11-forced-races.py OUT_DIR   (reads the two trees from /home/claude/work/r13 and /home/claude/work/clean: change the roots below)
THE GAP: in Agent.doYourJobAndSelfEvaluate, before the sensing of cycle i == -Dfaber.test.cycleGapAt, sleep -Dfaber.test.cycleGapMs: completions then reach the next context early.
THE LATE COMPLETION: in Artifact.invoke, before the completion (and the failure) percept of operation op_N, N == -Dfaber.test.completionDelayOp, sleep -Dfaber.test.completionDelayMs: the completion reaches the context one call later.
Both default to nothing. Compile each copy into its own directory and put it FIRST on the classpath of the build it belongs to; never deliver these copies. Record with TranscriptRecorder expense-N (the research build
   as `scenarios.ExpenseSeedMain --request=N --arm=textmissionb ...`, see the recorder) and compare the clean recording with the research one: they must be identical, context by context."""
import os
LOOP='\t\tfor (int i = 0; i < cyclesBudget; i++) {\n'
GAP=('\t\t\t{ long g = Long.getLong("faber.test.cycleGapMs", 0L); if (g > 0 && i == Integer.getInteger("faber.test.cycleGapAt", -1)) { try { Thread.sleep(g); } catch (InterruptedException ignored) { } } }          // TEST ONLY (a throwaway copy): a gap before the sensing of one chosen cycle\n')
for src,dst in (('/home/claude/work/r13/src/main/java/faber/agent/Agent.java','/tmp/gap_research/faber/agent/Agent.java'),('/home/claude/work/clean/src/main/java/faber/agent/Agent.java','/tmp/gap_clean/faber/agent/Agent.java')):
    t=open(src,encoding='utf-8').read(); assert t.count(LOOP)==1,(src,t.count(LOOP))
    os.makedirs(os.path.dirname(dst),exist_ok=True); open(dst,'w',encoding='utf-8').write(t.replace(LOOP,LOOP+GAP)); print(dst.split('/')[2],"patched")

# ---- the late completion
import os
ANCHOR='                requestor.notifyNewPercept(Percept.operationCompleted(correlationId, outputs));\n'
ADD=('                { long d = Long.getLong("faber.test.completionDelayMs", 0L); if (d > 0 && correlationId.equals("op_" + Integer.getInteger("faber.test.completionDelayOp", -1))) { try { Thread.sleep(d); } catch (InterruptedException ignored) { } } }          // TEST ONLY (a throwaway copy): delays the completion percept of one chosen operation\n')
for src,dst in (('/home/claude/work/r13/src/main/java/faber/environment/Artifact.java','/tmp/late_research/faber/environment/Artifact.java'),('/home/claude/work/clean/src/main/java/faber/environment/Artifact.java','/tmp/late_clean/faber/environment/Artifact.java')):
    t=open(src,encoding='utf-8').read(); assert t.count(ANCHOR)==1,(src,t.count(ANCHOR))
    os.makedirs(os.path.dirname(dst),exist_ok=True); open(dst,'w',encoding='utf-8').write(t.replace(ANCHOR,ADD+ANCHOR)); print(dst.split('/')[2],"patched")

ANCHOR='            \trequestor.notifyNewPercept(Percept.operationFailed(correlationId, e.getMessage()));\n'
ADD='            \t{ long d = Long.getLong("faber.test.completionDelayMs", 0L); if (d > 0 && correlationId.equals("op_" + Integer.getInteger("faber.test.completionDelayOp", -1))) { try { Thread.sleep(d); } catch (InterruptedException ignored) { } } }          // TEST ONLY (a throwaway copy)\n'
for dst in ('/tmp/late_research/faber/environment/Artifact.java','/tmp/late_clean/faber/environment/Artifact.java'):
    t=open(dst,encoding='utf-8').read(); assert t.count(ANCHOR)==1,(dst,t.count(ANCHOR)); open(dst,'w',encoding='utf-8').write(t.replace(ANCHOR,ADD+ANCHOR)); print(dst.split('/')[2],"failure path patched")
