import re
p='/mnt/user-data/outputs/faber-clean/tools/audit/view_audit.py'; t=open(p,encoding='utf-8').read()
def one(old,new,l):
    global t; assert t.count(old)==1,(l,t.count(old)); t=t.replace(old,new)
# 1. the churn of one run, from the committed actions (always in the log)
one('def read_run(path):\n','''FOCUS_LINE = re.compile(r"(?m)^focus (\\S+)(?: \\((with a filter|already observing: the filter was replaced)\\) (\\{.*\\}))?")
INVOKE_LINE = re.compile(r"(?m)^invoke ([\\w-]+\\.\\w+)\\(")


def churn_of(cycles):
    """How much the agent works its FOCUS and its filters, from the committed actions: the FOCUS actions, the filters written, the filters REPLACED (a change of mind), those in the same cycle as an invocation (a filter tuned to the action about to run) and the late ones (after cycle 3)."""
    c = {"focus_total": 0, "filters_new": 0, "filters_replaced": 0, "replaced_same_invoke": 0, "replaced_late": 0}
    for n, body in cycles:
        inv = [m.group(1) for m in INVOKE_LINE.finditer(body) if "get_manual" not in m.group(1)]
        for m in FOCUS_LINE.finditer(body):
            c["focus_total"] += 1
            if m.group(2) == "with a filter": c["filters_new"] += 1
            elif m.group(2): 
                c["filters_replaced"] += 1; c["replaced_same_invoke"] += 1 if inv else 0; c["replaced_late"] += 1 if n > 3 else 0
    return c


def read_run(path):
''','churn fn')
m=re.search(r'(    return )(\{"path": path, "layout": layout_of\(t\).*\})\n',t); assert m,"return line"
t=t[:m.start()]+m.group(1)+'dict('+m.group(2)+', **churn_of(cycles))\n'+t[m.end():]
# 2. the report
one('    if per_folder:\n        by = collections.defaultdict(list)','''    if runs:
        k = len(runs); ft = sum(r["focus_total"] for r in runs); rp = [r for r in runs if r["filters_replaced"]]
        out.append(f"  FILTER CHURN over {k} runs: FOCUS actions {ft} (mean {ft / k:.1f} a run, max {max(r['focus_total'] for r in runs)}); runs that wrote a filter {n(runs, lambda r: r['filters_new'] + r['filters_replaced'] > 0)}; filters REPLACED {sum(r['filters_replaced'] for r in runs)} in {len(rp)} runs (max {max(r['filters_replaced'] for r in runs)} in one run); "
                   f"of those in the same cycle as an invocation (a filter tuned to the action about to run) {sum(r['replaced_same_invoke'] for r in runs)}; after cycle 3: {sum(r['replaced_late'] for r in runs)}")
    if per_folder:
        by = collections.defaultdict(list)''','report')
# 3. the self-test
one('    txt = report([d])\n','''    log("churn.log", cyc(2, ["user-console-01", "mission-01"], 'focus board-01 (with a filter) {"include":[{"kind":"signal","name":"x"}]}\\ninvoke board-01.play({"cell":5})\\n') + cyc(4, ["user-console-01", "mission-01"], 'focus board-01 (already observing: the filter was replaced) {"include":[{"kind":"operation_completed"}]}\\ninvoke board-01.play({"cell":9})\\n') + cyc(9, ["user-console-01", "mission-01"], 'focus board-01 (already observing: the filter was replaced) {"exclude":[]}\\n'))
    R["churn.log"] = read_run(os.path.join(d, "churn.log"))
    want("the churn of a run: 3 FOCUS, 1 filter written, 2 replaced, 1 of them in the cycle of an invocation, both late", tuple(R["churn.log"][k] for k in ("focus_total", "filters_new", "filters_replaced", "replaced_same_invoke", "replaced_late")), (3, 1, 2, 1, 2))
    txt = report([d])
''','selftest')
open(p,'w',encoding='utf-8').write(t); print("the churn metric is in the audit")
