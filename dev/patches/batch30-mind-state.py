"""0.16.3: the LOG header of the section that holds the whole mind at the end of a cycle is MIND STATE (the harness ledger [ONGOING INTENTIONS] + the model's own narration [MENTAL FLOW STATE], whose name is reserved for what the model produces); log only, the model's context is unchanged. The readers accept the new header and the old ones; memory_read: trace shows the ledger and the notes after the cycle's actions, and a folder may be the parent of the baseline-* folders or one baseline-* folder. The guard [mindstate] in check.sh."""

import re
W='/home/claude/work/clean/src/main/java/faber/agent/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# ---- the harness: the LOG header of the section is MIND STATE (log only: the model-facing blocks keep their names)
m=rd(W+'MentalFlowTerms.java')
m=one(m,'    public static String label() { return "MENTAL FLOW STATE"; }','    public static String label() { return "MENTAL FLOW STATE"; }\n    /** The LOG header of the section that holds the whole mind at the end of a cycle: the harness\'s ledger ([ONGOING INTENTIONS]) and the model\'s own narration ([MENTAL FLOW STATE]). Log only: the model\'s context has no such header. */\n    public static String mindLabel() { return "MIND STATE"; }','mindLabel')
wr(W+'MentalFlowTerms.java',m)
a=rd(W+'Agent.java')
a=one(a,'System.out.print("*** " + MentalFlowTerms.label() + " ***\\n" + cycleResult.stateOfMind());','System.out.print("*** " + MentalFlowTerms.mindLabel() + " ***\\n" + cycleResult.stateOfMind());','agent')
wr(W+'Agent.java',a)
# ---- the readers accept the new header and the old ones
p=D+'tools/features/scenario_scorers.py'; s=rd(p)
s=one(s,'(?:STATE OF MIND|MENTAL FLOW STATE)','(?:MIND STATE|STATE OF MIND|MENTAL FLOW STATE)','scorers'); wr(p,s)
p=D+'tools/narrator/watch.py'; s=rd(p)
s=one(s,'if line.startswith("*** MENTAL FLOW STATE") or line.startswith("*** STATE OF MIND"):','if line.startswith("*** MIND STATE") or line.startswith("*** MENTAL FLOW STATE") or line.startswith("*** STATE OF MIND"):','watch'); wr(p,s)
# ---- memory_read: the new header, a trace that shows the mind and the notes as the NEXT cycle sees them, and either a parent folder or one baseline folder
p=D+'tools/memory/memory_read.py'; s=rd(p)
s=one(s,'''HOW A LOG CYCLE READS. The context comes first (MECHANICAL LOG, WORKSPACE, CLOCK, NEW PERCEPTS); then the section MENTAL FLOW STATE, whose [MENTAL FLOW STATE] block is what the agent WROTE IN THAT CYCLE (its own account of the turn:
what arrived, what it decides, why), next to the INTENTION CHANGES and the ACTION COMMITTED of the same cycle. It is not the state it entered the cycle with.''','''HOW A LOG CYCLE READS. The context comes first (MECHANICAL LOG, WORKSPACE, CLOCK, NEW PERCEPTS); then the section MIND STATE (named MENTAL FLOW STATE in the logs before 0.16.3), the agent's mind at the END of the cycle:
[ONGOING INTENTIONS], the ledger the harness keeps (already with this cycle's changes), and [MENTAL FLOW STATE], the model's own narration of the turn (what arrived, what it decides, why), WRITTEN IN THAT CYCLE; then the INTENTION CHANGES
and the ACTION COMMITTED of the same cycle. The model sees the two blocks as items 2 and 3 of its next context. The notes (flat notebook) are in WORKSPACE, as the model sees them at the START of a cycle: the notes after a cycle's
actions are what the NEXT cycle's WORKSPACE shows (the operations run after the cycle is logged).

A folder argument may be the parent of the baseline-* folders (such as verify/real-model) or one baseline-* folder.''','doc')
s=one(s,'''def _sect(b, start, end):
    m = re.search(re.escape(start) + r"\\n(.*?)(?=\\n" + re.escape(end) + r"|\\Z)", b, re.S); return m.group(1) if m else ""''','''MIND_HEADERS = ("*** MIND STATE ***", "*** MENTAL FLOW STATE ***", "*** STATE OF MIND ***")          # the log header of the section, newest first

def _sect(b, start, end):
    ends = end if isinstance(end, (list, tuple)) else (end,)
    m = re.search(re.escape(start) + r"\\n(.*?)(?=" + "|".join(r"\\n" + re.escape(e) for e in ends) + r"|\\Z)", b, re.S); return m.group(1) if m else ""

def _notes(ctx):
    m = re.search(r'id: "notebook-01", current properties: \\{notes=(.*?)\\}\\n', ctx, re.S); return " ".join(m.group(1).split()) if m else None

def _baselines(root):
    root = root.rstrip("/")
    return [root] if os.path.basename(root).startswith("baseline-") else sorted(glob.glob(os.path.join(root, "baseline-*")))''','sect')
s=one(s,'''def trace(text, only=None, width=700):
    out = []
    for k, b in cycles(text):
        if only and k not in only: continue
        clk = re.search(r"now (\\d\\d:\\d\\d:\\d\\d)", b)
        pc = _sect(b, "[NEW PERCEPTS]", "*** MENTAL FLOW STATE ***")
        nt = re.search(r'id: "notebook-01", current properties: \\{notes=(.*?)\\}\\n', b, re.S)
        out.append(f"================ CYCLE {k}  ({clk.group(1) if clk else '?'})")
        out.append("PERCEPTS      : " + _short(" | ".join(l[:95] for l in pc.strip().split("\\n") if l.startswith("- ")), 420))
        out.append("NOTES IN VIEW : " + (_short(nt.group(1), 360) if nt else "- (the notebook is not observed)"))
        out.append("ITS STATE OF MIND IN THIS CYCLE:\\n    " + _short(_sect(b, "[MENTAL FLOW STATE]", "*** INTENTION CHANGES ***"), width))
        out.append("INTENTION CHANGES:\\n    " + _short(_sect(b, "*** INTENTION CHANGES ***", "*** ACTION COMMITTED ***"), width))
        out.append("ACTIONS       : " + _short(_sect(b, "*** ACTION COMMITTED ***", "*** LLM CALL ***"), 520)); out.append("")
    return "\\n".join(out)''','''def trace(text, only=None, width=700):
    out = []; cyc = cycles(text); bodies = dict(cyc)
    for k, b in cyc:
        if only and k not in only: continue
        clk = re.search(r"now (\\d\\d:\\d\\d:\\d\\d)", b)
        pc = _sect(b, "[NEW PERCEPTS]", MIND_HEADERS)
        now, after = _notes(b), _notes(bodies[k + 1]) if (k + 1) in bodies else None
        out.append(f"================ CYCLE {k}  ({clk.group(1) if clk else '?'})")
        out.append("PERCEPTS      : " + _short(" | ".join(l[:95] for l in pc.strip().split("\\n") if l.startswith("- ")), 420))
        out.append("NOTES IN VIEW : " + (_short(now, 360) if now else "- (the notebook is not observed)"))
        if now and after and after != now: out.append("NOTES AFTER ITS ACTIONS (as the next cycle sees them): " + _short(after, 360))
        out.append("ITS MENTAL FLOW STATE, written in this cycle:\\n    " + _short(_sect(b, "[MENTAL FLOW STATE]", "*** INTENTION CHANGES ***"), width))
        out.append("LEDGER AFTER THIS CYCLE'S CHANGES: " + ", ".join(goals_of(b)))
        out.append("INTENTION CHANGES:\\n    " + _short(_sect(b, "*** INTENTION CHANGES ***", "*** ACTION COMMITTED ***"), width))
        out.append("ACTIONS       : " + _short(_sect(b, "*** ACTION COMMITTED ***", "*** LLM CALL ***"), 520)); out.append("")
    return "\\n".join(out)''','trace')
s=one(s,'    for d in sorted(glob.glob(os.path.join(root, "baseline-*"))):\n        for f in sorted(glob.glob(os.path.join(d, "scenario-6*.log"))):','    for d in _baselines(root):\n        for f in sorted(glob.glob(os.path.join(d, "scenario-6*.log"))):','s6')
s=one(s,'    for d in sorted(glob.glob(os.path.join(root, "baseline-*"))):\n        era = os.path.basename(d)[9:]','    for d in _baselines(root):\n        era = os.path.basename(d)[9:]','prov')
# the self-test: the new header, the old header, and the next cycle's notes
s=one(s,'''    tr = trace("=== cycle 2 ===''','''    two = ("=== cycle 1 ===\\n[WORKSPACE]\\n  - id: \\"notebook-01\\", current properties: {notes=no notes yet (0 of 4000 characters used)}\\n[NEW PERCEPTS]\\n*** MIND STATE ***\\n[ONGOING INTENTIONS]\\n- goal: g1\\n  goal_description: d\\n[MENTAL FLOW STATE]\\nmy narration\\n*** INTENTION CHANGES ***\\n[]\\n*** ACTION COMMITTED ***\\nwait\\n*** LLM CALL ***\\n"
           "=== cycle 2 ===\\n[WORKSPACE]\\n  - id: \\"notebook-01\\", current properties: {notes=ACTIVE: 1 note}\\n[NEW PERCEPTS]\\n- x\\n*** MIND STATE ***\\n[MENTAL FLOW STATE]\\nn2\\n*** INTENTION CHANGES ***\\n[]\\n*** ACTION COMMITTED ***\\nwait\\n*** LLM CALL ***\\n")
    t2 = trace(two, only={1})
    if not ("my narration" in t2 and "NOTES AFTER ITS ACTIONS (as the next cycle sees them): ACTIVE: 1 note" in t2 and "LEDGER AFTER THIS CYCLE'S CHANGES: g1" in t2): ok = False; print("FAILED: trace with the new header and the next cycle's notes:", t2)
    t3 = trace(two.replace("*** MIND STATE ***", "*** MENTAL FLOW STATE ***"), only={1})
    if "my narration" not in t3: ok = False; print("FAILED: trace with the old header:", t3)
    tr = trace("=== cycle 2 ===''','selftest')
wr(p,s)
# ---- the guard in check.sh
c=rd(D+'verify/check.sh')
c=one(c,'exit $rc\n','''echo -n "[mindstate] "
if grep -q '^\\*\\*\\* MIND STATE \\*\\*\\*' target/ttt-perfect+batchwait.log && ! grep -q '^\\*\\*\\* MENTAL FLOW STATE \\*\\*\\*' target/ttt-perfect+batchwait.log && grep -q '^\\[MENTAL FLOW STATE\\]' target/ttt-perfect+batchwait.log; then
  echo "the log section that holds the harness's ledger and the model's narration is MIND STATE; the model's own block keeps the name MENTAL FLOW STATE (the model's context is unchanged: the references above)"
else echo "FAILED: the log header of the mind section"; rc=1; fi
exit $rc
''','check')
wr(D+'verify/check.sh',c)
print("rename, readers and guard written")
