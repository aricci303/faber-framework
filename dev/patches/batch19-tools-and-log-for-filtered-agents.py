"""0.11.1: the tools and the log made to read agents that filter: calls() of the scorer module also reads the committed actions (with identity matching, resynchronised ids for the harness operations, no inference for the last cycle), the building reader counts a filter replacement apart, and the harness writes the events kept from the agent into a log-only block."""

# ---- calls_fix
import re
p='/mnt/user-data/outputs/faber-clean/tools/features/scenario_scorers.py'; t=open(p,encoding='utf-8').read()
m=re.search(r'(def calls\(log\):\n    """)(.*?)(""")\n(    out = collections\.OrderedDict\(\)\n.*?)(    return list\(out\.values\(\)\)\n)',t,re.S)
assert m,"calls() not found"
doc=m.group(2).replace("from the percepts it was shown:","from the percepts it was shown AND from its committed actions (operation_started is not delivered by default, and an agent's filter may drop any event, so an operation that no percept named is taken from the action the agent committed: 'inferred', with the outcome 'completed' unless a failure was shown):",1)
assert doc!=m.group(2)
body='''    out = collections.OrderedDict()
    for c in log["cycles"]:                                                      # 1. the operations that a percept named
        for m in re.finditer(r"operation_started\\((op_\\d+), ([\\w-]+\\.\\w+)\\((\\{.*\\})\\)\\)", c["block"]):
            if m.group(1) in out: continue
            try: args = json.loads(m.group(3))
            except Exception: args = {}
            out[m.group(1)] = {"op": m.group(1), "target": m.group(2), "args": args, "cycle": c["n"], "status": "pending", "seen": None, "error": "", "inferred": False}
    k = 0                                                                        # 2. the operations that the agent invoked and no percept named: op ids are a run-wide counter
    for c in log["cycles"]:
        for m in re.finditer(r"(?m)^invoke ([\\w-]+\\.\\w+)\\((\\{.*\\})\\)\\s*$", c["actions"] or ""):
            k += 1
            try: args = json.loads(m.group(2))
            except Exception: args = {}
            while ("op_%d" % k) in out and not (out["op_%d" % k]["target"] == m.group(1) and out["op_%d" % k]["args"] == args): k += 1       # that id is an operation of the harness (a reflex)
            if ("op_%d" % k) not in out: out["op_%d" % k] = {"op": "op_%d" % k, "target": m.group(1), "args": args, "cycle": c["n"], "status": "pending", "seen": None, "error": "", "inferred": True}
    for c in log["cycles"]:                                                      # 3. the outcomes that the percepts showed
        for m in re.finditer(r"operation_completed\\((op_\\d+),", c["block"]):
            o = out.get(m.group(1))
            if o and o["status"] == "pending": o["status"], o["seen"] = "completed", c["n"]
        for m in re.finditer(r'operation_failed\\((op_\\d+), "([^"]*)"', c["block"]):
            o = out.get(m.group(1))
            if o and o["status"] == "pending": o["status"], o["seen"], o["error"] = "failed", c["n"], m.group(2)
    for o in out.values():
        if o["inferred"] and o["status"] == "pending": o["status"] = "completed"       # no failure was shown
'''
new=m.group(1)+doc+m.group(3)+"\n"+body+"    return sorted(out.values(), key=lambda o: int(o[\"op\"][3:]))\n"
t=t[:m.start()]+new+t[m.end():]
open(p,'w',encoding='utf-8').write(t); print("calls() reads the committed actions too")
# the building reader: a FOCUS that replaces a filter is not the misreading of the list
q='/mnt/user-data/outputs/faber-clean/tools/building/building_read.py'; b=open(q,encoding='utf-8').read()
n=len(re.findall(r'already observing',b)); print("building_read: 'already observing' mentions:",n)


# ---- hidden_log
J='/home/claude/work/clean/src/main/java/faber/agent/'
def rd(p): return open(J+p,encoding='utf-8').read()
def wr(p,t): open(J+p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
a=rd('AgentArchitecture.java')
a=one(a,'\tprivate String currentSuppressedBlock = "";\n','''\tprivate String currentSuppressedBlock = "";
\t/** What was kept from the agent (by its filters, or by the defaults), as the lines that the percepts would have been: for the LOG only, never for the model, so that the tools (and the researcher) see what really happened while the agent sees what it chose. */
\tprivate final java.util.List<String> hiddenForLog = new java.util.ArrayList<>();
\tprivate String currentHiddenLog = "";

\tvoid hiddenEvent(Percept p) { synchronized (hiddenForLog) { hiddenForLog.add("- " + p.toContextLine()); } }

\t/** The log-only block of the last cycle (empty if nothing was kept from the agent). */
\tpublic String hiddenBlockForLog() { return currentHiddenLog; }

\tprivate String takeHiddenLog() {
\t\tsynchronized (hiddenForLog) {
\t\t\tif (hiddenForLog.isEmpty()) return "";
\t\t\tString s = String.join("\\n", hiddenForLog) + "\\n";
\t\t\thiddenForLog.clear();
\t\t\treturn s;
\t\t}
\t}
''','fields')
a=one(a,'\t\tcurrentSuppressedBlock = takeSuppressedBlock();\n','\t\tcurrentSuppressedBlock = takeSuppressedBlock();\n\t\tcurrentHiddenLog = takeHiddenLog();\n','take')
a=one(a,'\tvoid suppressed(Percept p) {\n','\tvoid suppressed(Percept p) {\n\t\thiddenEvent(p);\n','suppressed')
wr('AgentArchitecture.java',a)
g=rd('Agent.java')
g=one(g,'!agentArch.isObservingArtifact(p.sourceArtifactId)) return;','!agentArch.isObservingArtifact(p.sourceArtifactId)) { agentArch.hiddenEvent(p); return; }','default')
g=one(g,'\t            System.out.println("- output tokens: " + cycleResult.llmCallResult().numOutputTokens());\n','\t            System.out.println("- output tokens: " + cycleResult.llmCallResult().numOutputTokens());\n\t            String hid = agentArch.hiddenBlockForLog();\n\t            if (!hid.isEmpty()) System.out.print("*** NOT SHOWN TO THE AGENT (kept out by its filters or by the defaults; for the tools only) ***\\n" + hid);\n','log')
wr('Agent.java',g)
print("log-only block of the events kept from the agent")
