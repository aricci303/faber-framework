import re
p='/mnt/user-data/outputs/faber-clean/tools/audit/view_audit.py'; t=open(p,encoding='utf-8').read()
def one(old,new,l):
    global t; assert t.count(old)==1,(l,t.count(old)); t=t.replace(old,new)
FALSE_OLD='            if any(x in ctx for x in prev): false += 1; break'
FALSE_NEW='''            subject = re.findall(r"[a-z]+(?:-[a-z]+)*-\\d\\d", body[max(0, mm.start() - 120):mm.start()])          # the artifact the sentence is about: the last id before it (an id that merely appears nearby does not make it false)
            if (subject[-1] in prev) if subject else any(x in ctx for x in prev): false += 1; break'''
INIT_OLD='''    c = {"focus_total": 0, "filters_new": 0, "filters_replaced": 0, "replaced_same_invoke": 0, "replaced_late": 0}
    for n, body in cycles:'''
INIT_NEW='''    c = {"focus_total": 0, "filters_new": 0, "filters_replaced": 0, "replaced_same_invoke": 0, "replaced_late": 0, "replaced_identical": 0, "redundant_with_default": 0}
    last = {}
    for n, body in cycles:'''
LOOP_OLD='''            if m.group(2) == "with a filter": c["filters_new"] += 1
            elif m.group(2): 
                c["filters_replaced"] += 1; c["replaced_same_invoke"] += 1 if inv else 0; c["replaced_late"] += 1 if n > 3 else 0'''
LOOP_NEW='''            if m.group(2) == "with a filter":
                c["filters_new"] += 1
                try: f = json.loads(m.group(3))
                except Exception: f = {}
                kinds = {pt.get("kind") for pt in f.get("include", [])}
                if kinds == {"operation_completed", "operation_failed"} and not f.get("exclude") and all(set(pt) <= {"kind"} for pt in f.get("include", [])):
                    c["redundant_with_default"] += 1          # a FOCUS whose filter is exactly what an invoker receives by default
            elif m.group(2):
                c["filters_replaced"] += 1; c["replaced_same_invoke"] += 1 if inv else 0; c["replaced_late"] += 1 if n > 3 else 0
                if last.get(m.group(1)) == m.group(3): c["replaced_identical"] += 1          # the same filter said again: not a change at all
            if m.group(3): last[m.group(1)] = m.group(3)'''
REP_OLD="of those in the same cycle as an invocation (a filter tuned to the action about to run) {sum(r['replaced_same_invoke'] for r in runs)}; after cycle 3: {sum(r['replaced_late'] for r in runs)}\")"
REP_NEW="of those in the same cycle as an invocation (a filter tuned to the action about to run) {sum(r['replaced_same_invoke'] for r in runs)}; the SAME filter said again (not a change) {sum(r['replaced_identical'] for r in runs)}; after cycle 3: {sum(r['replaced_late'] for r in runs)}; filters that equal the DEFAULT feedback delivery (a FOCUS for the result of an action) {sum(r['redundant_with_default'] for r in runs)}\")"
ST_OLD='    want("the churn of a run: 3 FOCUS, 1 filter written, 2 replaced, 1 of them in the cycle of an invocation, both late"'
ST_NEW='''    log("churn2.log", cyc(2, ["user-console-01", "mission-01"], 'focus flight-01 (with a filter) {"include":[{"kind":"operation_completed"},{"kind":"operation_failed"}]}\\ninvoke flight-01.book_flight({})\\n') + cyc(5, ["user-console-01", "mission-01"], 'focus flight-01 (already observing: the filter was replaced) {"include":[{"kind":"operation_completed"},{"kind":"operation_failed"}]}\\n'))
    R["churn2.log"] = read_run(os.path.join(d, "churn2.log"))
    want("a FOCUS that equals the default delivery, and the same filter said again", (R["churn2.log"]["redundant_with_default"], R["churn2.log"]["replaced_identical"], R["churn.log"]["replaced_identical"]), (1, 1, 0))
''' + ST_OLD
one(FALSE_OLD,FALSE_NEW,'false'); one(INIT_OLD,INIT_NEW,'init'); one(LOOP_OLD,LOOP_NEW,'loop'); one(REP_OLD,REP_NEW,'report'); one(ST_OLD,ST_NEW,'selftest')
if not re.search(r'(?m)^import .*\bjson\b',t): t=t.replace('import glob, os, re, sys','import glob, json, os, re, sys',1)
open(p,'w',encoding='utf-8').write(t); print("audit updated")
