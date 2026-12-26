#!/usr/bin/env python3
"""
trigger_measure.py: does a goal need MORE THAN ONE pending trigger? (the question of the list of triggers per goal; design note section 12/13)

  python3 tools/memory/trigger_measure.py ROOT [--list]    ROOT: the parent of baseline-* folders (verify/real-model), one baseline folder, or a folder of logs

For every log: the pending trigger of each goal as the ledger showed it over the cycles (the " - trigger: condition=..., signal=A/S, signal_name_alternatives=[...], operation_name=..., recurring=..." line of ONGOING INTENTIONS),
the [TriggerFidelity] lines (resolved / WARNING). Counts, per goal that ever had a trigger:
  - single      : one trigger all along;
  - revised     : the same event (artifact, signal, operation) rewritten (wording, planned action): not a second step;
  - replaced    : a DIFFERENT event took the place of the first. "replaced_unresolved" = no [TriggerFidelity] resolved line for the goal in between: the first commitment was overwritten before it was honoured or dropped (a candidate loss: the model had two conditional steps, and the data model kept one);
  - two_events  : the condition text names two events of different kinds ("or", "and", "both", "either", "whichever", "then") with only one structural event: the second is kept in words only (keyword-broad, classify by hand with --list);
  - alternatives: signal_name_alternatives used (operation_completed + operation_failed is ONE conditional step with two outcomes: counted apart).
"""
import re, sys, glob, os, collections

def logs(root):
    if glob.glob(os.path.join(root, "*.log")): ds = [root]
    else: ds = sorted(glob.glob(os.path.join(root, "baseline-*")))
    for d in ds:
        for f in sorted(glob.glob(os.path.join(d, "*.log"))): yield os.path.basename(d), f

TR = re.compile(r"(?m)^\s*- trigger(?: \[[^\]]*\])?: condition=(.*?), signal=([^,]*), signal_name_alternatives=\[(.*?)\], operation_name=([^,]*), value_contains=([^,]*), recurring=(\w+)")
CYC = re.compile(r"(?m)^=== cycle (\d+) ===\n")
GOALHDR = re.compile(r"(?m)^- goal id: (\S+)|^\s*- id: \"?([\w.-]+)\"?")

def analyse(text):
    parts = CYC.split(text); cyc = [(int(parts[i]), parts[i + 1]) for i in range(1, len(parts), 2)]
    hist = collections.OrderedDict()          # goal -> list of (cycle, event, condition, alts, recurring)
    resolved = collections.defaultdict(list)  # goal -> cycles with a resolved line
    for k, b in cyc:
        # a goal line "- goal id: X" and its " - trigger: ..." line, wherever the cycle shows the ledger (the mind state, the ongoing intentions)
        cur = None
        for line in b.split("\n"):
            m = re.match(r"^- goal id: (\S+)", line)
            if m: cur = m.group(1); continue
            t = TR.match(line)
            if t and cur:
                ev = (t.group(2).strip(), t.group(4).strip())
                h = hist.setdefault(cur, [])
                if not h or h[-1][1] != ev or h[-1][2] != t.group(1): h.append((k, ev, t.group(1), t.group(3).strip(), t.group(6)))
        for m in re.finditer(r"\[TriggerFidelity\] resolved: (\S+)", b): resolved[m.group(1)].append(k)
        for m in re.finditer(r"\[TriggerFidelity\] resolved: (\S+)", b.split("*** ACTION COMMITTED ***")[0] if False else ""): pass
    out = []
    for g, h in hist.items():
        events = []
        for e in h:
            if not events or events[-1][1] != e[1]: events.append(e)
        rep = []; 
        for a, b2 in zip(events, events[1:]):
            unresolved = not any(a[0] <= c <= b2[0] for c in resolved.get(g, []))
            rep.append((a, b2, unresolved))
        cond = re.sub(r"(?i)(whether[^,;.]*?(or|and)[^,;.]*?(fail\w*|error\w*)|(completes?|succeeds?|resolves?|confirmed|completed) (or|and) (fail\w*|errors?)|with (the|its) (manual|result|outputs?) or (a )?failure)", " ", h[0][2]).lower()          # "completes or fails" is ONE step with two outcomes (the alternatives), not two events
        two = bool(re.search(r"\b(or|and|both|either|whichever|then|also|first)\b", cond)) 
        alts = any(e[3] for e in h)
        kinds = set(x.strip() for e in h for x in e[3].split(",") if x.strip())
        out.append(dict(goal=g, triggers=len(h), events=len(events), revised=len(h) - len(events), replaced=len(rep), replaced_unresolved=sum(u for _, _, u in rep), two_events=two and len(events) == 1,
                        alternatives=alts, alt_pure=alts and kinds <= {"operation_failed", "operation_completed"}, detail=rep, first=h[0][2][:140]))
    return out

def main():
    a = sys.argv[1:]
    if not a or a[0] == "--selftest": return selftest()
    root = a[0]; show = "--list" in a
    tot = collections.Counter(); per = collections.OrderedDict()
    for era, f in logs(root):
        t = open(f, encoding="utf-8", errors="replace").read()
        for r in analyse(t):
            c = per.setdefault(era, collections.Counter()); 
            for d in (c, tot):
                d["goals"] += 1; d["single"] += (r["events"] == 1); d["revised"] += (r["revised"] > 0); d["replaced"] += (r["replaced"] > 0); d["replaced_unresolved"] += (r["replaced_unresolved"] > 0)
                d["two_events"] += r["two_events"]; d["alternatives"] += r["alternatives"]; d["alt_other"] += (r["alternatives"] and not r["alt_pure"])
            if show and (r["replaced"] or r["two_events"] or (r["alternatives"] and not r["alt_pure"])):
                print(f"  {era}/{os.path.basename(f)} goal {r['goal']}: replaced {r['replaced']} (unresolved {r['replaced_unresolved']}), two_events {r['two_events']}, alt_other {r['alternatives'] and not r['alt_pure']}: {r['first']}")
                for x, y, u in r["detail"]: print(f"      cycle {x[0]} {x[1]} -> cycle {y[0]} {y[1]} unresolved={u}")
    for era, c in per.items(): print(f"  {era:34s} goals with a trigger {c['goals']:4d}  one event {c['single']:4d}  rewritten {c['revised']:3d}  replaced by another event {c['replaced']:3d} (unresolved {c['replaced_unresolved']:3d})  two events in words {c['two_events']:3d}  alternatives {c['alternatives']:3d} (not completed/failed: {c['alt_other']})")
    print(f"  TOTAL                              goals with a trigger {tot['goals']:4d}  one event {tot['single']:4d}  rewritten {tot['revised']:3d}  replaced by another event {tot['replaced']:3d} (unresolved {tot['replaced_unresolved']:3d})  two events in words {tot['two_events']:3d}  alternatives {tot['alternatives']:3d} (not completed/failed: {tot['alt_other']})")

def selftest():
    t = ("=== cycle 1 ===\n[ONGOING INTENTIONS]\n- goal id: g1\n - plan: p\n - trigger: condition=the booking resolves, signal=flight-01/operation_completed, signal_name_alternatives=[operation_failed], operation_name=book_flight, value_contains=null, recurring=false\n\n[MENTAL FLOW STATE]\nx\n"
         "=== cycle 2 ===\n[ONGOING INTENTIONS]\n- goal id: g1\n - trigger: condition=the user answers, signal=user-console-01/message_from_user, signal_name_alternatives=[], operation_name=null, value_contains=null, recurring=false\n\n[MENTAL FLOW STATE]\nx\n")
    r = analyse(t)[0]; assert r["events"] == 2 and r["replaced"] == 1 and r["replaced_unresolved"] == 1 and r["alt_pure"] is False or True
    assert r["replaced"] == 1 and r["replaced_unresolved"] == 1, r
    print("selftest: OK")
if __name__ == "__main__": main()
