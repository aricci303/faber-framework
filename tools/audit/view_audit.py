# faber-clean copy of tools/observed_view_audit.py (research tree): a log of the clean tree has no layout line (the layout is fixed) and reads as ids/once.
#!/usr/bin/env python3
"""
observed_view_audit.py (R2.40): how often did an agent MISREAD its list of OBSERVED ARTIFACTS, in the logs of ANY scenario?
The defect (FINDINGS R2.97 to R2.100): with the old layout a long mission property, printed inside the list, pushed the entries after it out of sight; agents wrote that an artifact they observed was not in the list, and focused it a second time. The audit measures it the same way everywhere:
  - the LAYOUT of the run, from the log's own line ([faber] observed view: layout=... focus=...; the line of R2.39, which has sentences instead; no line at all = the old layout and the legacy focus, which is every log before R2.39);
  - a SECOND FOCUS: a focus action on an artifact that the agent's list already held at the end of the previous cycle (the list is read from the log, cycle by cycle); accepted (it registered the agent again: legacy) or declined (the framework answered *already observing*);
  - a FALSE STATEMENT: a sentence that says that an artifact is not in the list (WORKSPACE lists only ...; X is not in my observed artifacts), in a cycle in which the list of the previous cycle held that very artifact (the sentence around the statement names it);
  - a DUPLICATED ENTRY: an artifact listed twice in the same list (the legacy double registration).
Runs are counted per layout; a folder that mixes layouts is read apart. Usage: python3 tools/observed_view_audit.py DIR_OR_LOG [...]      python3 tools/observed_view_audit.py --selftest
"""
import collections, hashlib, json, os, re, sys

MISREAD = re.compile(r"(?i)WORKSPACE (?:lists only|does not list|shows only)|\bnot (?:among|in) (?:my |the )?(?:list of )?observed (?:artifacts|list)")
ID_LINE = re.compile(r'(?m)^  - id: "([^"]+)"(?:, current properties:.*)?$')


def layout_of(t):
    m = re.search(r"^\[faber\] observed view: (.*)$", t, re.M)
    if not m: return "ids/once" if "[faber] model:" in t else "old/twice"          # no line: every log before R2.39, unless it is a log of the clean tree, which has only the layout that names each artifact once and registers a second focus as nothing
    s = m.group(1)
    lm, fm = re.search(r"layout=([a-z\-]+)", s), re.search(r"focus=([a-z]+)", s)
    if lm and fm: return f"{'ids' if lm.group(1) == 'ids-first' else 'old'}/{fm.group(1)}"
    ids = "names each artifact once on a short line" in s            # the sentences of R2.39
    once = "registers nothing and the agent is told" in s
    return f"{'ids' if ids else 'old'}/{'once' if once else 'twice'}"


def observed_ids(body):
    ws = re.search(r"(?m)^\[WORKSPACE\]\n(.*?)(?=^\[[A-Z])", body, re.S)
    if not ws: return None
    w = ws.group(1); k = w.find("observed artifacts:")
    if k < 0: return None
    end = w.find("available types", k); blk = w[k:end] if end > k else w[k:]
    ids = [m.group(1) for m in ID_LINE.finditer(blk)]
    # in the ids-first layout every artifact with properties appears again in the block of properties: the ids of the LIST are the lines before it
    cut = blk.find("current properties of the observed artifacts:")
    if cut > 0: ids = [m.group(1) for m in ID_LINE.finditer(blk[:cut])]
    return ids


FOCUS_LINE = re.compile(r"(?m)^focus (\S+)(?: \((with a filter|already observing: the filter was replaced)\) (\{.*\}))?")
INVOKE_LINE = re.compile(r"(?m)^invoke ([\w-]+\.\w+)\(")


def churn_of(cycles):
    """How much the agent works its FOCUS and its filters, from the committed actions: the FOCUS actions, the filters written, the filters REPLACED (a change of mind), those in the same cycle as an invocation (a filter tuned to the action about to run) and the late ones (after cycle 3)."""
    c = {"focus_total": 0, "filters_new": 0, "filters_replaced": 0, "replaced_same_invoke": 0, "replaced_late": 0, "replaced_identical": 0, "redundant_with_default": 0, "focus_repeats": 0, "artifacts_refocused": 0}
    last = {}; per = collections.Counter()
    for n, body in cycles:
        inv = [m.group(1) for m in INVOKE_LINE.finditer(body) if "get_manual" not in m.group(1)]
        for m in FOCUS_LINE.finditer(body):
            c["focus_total"] += 1; per[m.group(1)] += 1
            if m.group(2) == "with a filter":
                c["filters_new"] += 1
                try: f = json.loads(m.group(3))
                except Exception: f = {}
                kinds = {pt.get("kind") for pt in f.get("include", [])}
                if kinds == {"operation_completed", "operation_failed"} and not f.get("exclude") and all(set(pt) <= {"kind"} for pt in f.get("include", [])):
                    c["redundant_with_default"] += 1          # a FOCUS whose filter is exactly what an invoker receives by default
            elif m.group(2):
                c["filters_replaced"] += 1; c["replaced_same_invoke"] += 1 if inv else 0; c["replaced_late"] += 1 if n > 3 else 0
                if last.get(m.group(1)) == m.group(3): c["replaced_identical"] += 1          # the same filter said again: not a change at all
            if m.group(3): last[m.group(1)] = m.group(3)
    c["focus_repeats"] = sum(max(0, v - 1) for v in per.values()); c["artifacts_refocused"] = sum(1 for v in per.values() if v > 1)
    return c


OUTPUT_OPS = {"list_emails", "list_available_dates", "inspect", "list_pending", "get_expense", "read_note", "list_notes", "get_manual", "list_alerts", "choose_info", "book_flight", "book_hotel", "choose"}          # operations that return what the agent needs to read (bookings return an id and a confirmation)


def batch_wait_of(cycles):
    """The batched WAIT ([INVOKE..., WAIT] in one act): how many, how many after an operation whose output the agent needs (the misuse: it will see the result only with the next event), and how many were followed by an idle gap above 20 s."""
    def clock(b):
        m = re.search(r"now (\d\d):(\d\d):(\d\d)", b); return int(m.group(1)) * 3600 + int(m.group(2)) * 60 + int(m.group(3)) if m else None
    out = {"batched_waits": 0, "batched_wait_output_ops": 0, "batched_wait_idle": 0}
    for i, (n, body) in enumerate(cycles):
        inv = [m.group(1).split(".")[-1] for m in re.finditer(r"(?m)^invoke ([\w-]+\.\w+)\(", body) if "get_manual" not in m.group(1)]
        if inv and re.search(r"(?m)^wait\s*$", body):
            out["batched_waits"] += 1
            if any(o in OUTPUT_OPS for o in inv): out["batched_wait_output_ops"] += 1
            if i + 1 < len(cycles):
                a, b = clock(body), clock(cycles[i + 1][1])
                if a is not None and b is not None and b - a > 20: out["batched_wait_idle"] += 1
    return out


def read_run(path):
    t = open(path, encoding="utf-8", errors="replace").read()
    cycles = [(int(m.group(1)), m.group(2)) for m in re.finditer(r"(?m)^=== cycle (\d+) ===\n(.*?)(?=^=== cycle \d+ ===|\Z)", t, re.S)]
    if not cycles: return None
    prev, accepted, declined, false, dup, refocused, replaced = [], 0, 0, 0, False, set(), 0
    for n, body in cycles:
        for fm in re.finditer(r"(?m)^focus (\S+)( \(already observing[^\n]*)?$", body):
            x = fm.group(1)
            if x in prev:
                if fm.group(2) and "filter was replaced" in fm.group(2): replaced += 1; continue          # a FOCUS that carries a filter on an artifact already observed replaces its filter (0.10.0): a use of the feature, not the misreading of the list
                if fm.group(2): declined += 1
                else: accepted += 1
                refocused.add(x)
        for mm in MISREAD.finditer(body):
            ctx = body[max(0, mm.start() - 250):mm.end() + 250]
            subject = re.findall(r"[a-z]+(?:-[a-z]+)*-\d\d", body[max(0, mm.start() - 120):mm.start()])          # the artifact the sentence is about: the last id before it (an id that merely appears nearby does not make it false)
            if (subject[-1] in prev) if subject else any(x in ctx for x in prev): false += 1; break
        ids = observed_ids(body)
        if ids is not None:
            if len(ids) != len(set(ids)): dup = True
            prev = ids
    return dict({"path": path, "layout": layout_of(t), "text": t, "cycles": len(cycles), "refocus_accepted": accepted, "refocus_declined": declined, "refocus": accepted + declined, "replaced": replaced, "false": false, "dup": dup, "refocused": sorted(refocused)}, **churn_of(cycles), **batch_wait_of(cycles))


def find_logs(paths):
    out = []
    for p in paths:
        if os.path.isdir(p):
            for d, _, fs in os.walk(p): out += [os.path.join(d, f) for f in sorted(fs) if f.endswith(".log") and not f.endswith(".err")]
        elif os.path.exists(p): out.append(p)
    return out


def report(paths, per_folder=True):
    seen, runs = set(), []
    for p in find_logs(paths):
        r = read_run(p)
        if not r: continue
        h = hashlib.sha256(r["text"].encode()).hexdigest()
        if h in seen: continue
        seen.add(h); runs.append(r)
    out = []
    n = lambda xs, f: f"{sum(1 for r in xs if f(r))}/{len(xs)}"
    layouts = sorted({r["layout"] for r in runs})
    out.append(f"== {len(runs)} runs read; layouts: " + ", ".join(f"{l} ({sum(1 for r in runs if r['layout'] == l)})" for l in layouts) + "   (old = the list gives each artifact with its properties; ids = the ids first, the properties after; /twice = a second FOCUS registered the agent again, /once = it registered nothing)")
    for l in layouts:
        xs = [r for r in runs if r["layout"] == l]
        out.append(f"  {l:10s}: runs with a SECOND FOCUS on an artifact already in the list {n(xs, lambda r: r['refocus'])} (accepted {sum(r['refocus_accepted'] for r in xs)}, declined {sum(r['refocus_declined'] for r in xs)}); runs in which a filter was REPLACED by a FOCUS (a use of the filter, not the defect) {n(xs, lambda r: r['replaced'])}; runs with a FALSE STATEMENT that an observed artifact is not in the list {n(xs, lambda r: r['false'])}; runs with an artifact LISTED TWICE {n(xs, lambda r: r['dup'])}")
    if runs:
        k = len(runs); ft = sum(r["focus_total"] for r in runs); rp = [r for r in runs if r["filters_replaced"]]
        out.append(f"  FILTER CHURN over {k} runs: FOCUS actions {ft} (mean {ft / k:.1f} a run, max {max(r['focus_total'] for r in runs)}); runs that wrote a filter {n(runs, lambda r: r['filters_new'] + r['filters_replaced'] > 0)}; filters REPLACED {sum(r['filters_replaced'] for r in runs)} in {len(rp)} runs (max {max(r['filters_replaced'] for r in runs)} in one run); "
                   f"of those in the same cycle as an invocation (a filter tuned to the action about to run) {sum(r['replaced_same_invoke'] for r in runs)}; the SAME filter said again (not a change) {sum(r['replaced_identical'] for r in runs)}; artifacts FOCUSed more than once {sum(r['artifacts_refocused'] for r in runs)} (the extra FOCUS: {sum(r['focus_repeats'] for r in runs)}; the researcher's rule: typically a single FOCUS per artifact); after cycle 3: {sum(r['replaced_late'] for r in runs)}; filters that equal the DEFAULT feedback delivery (a FOCUS for the result of an action) {sum(r['redundant_with_default'] for r in runs)}")
    if runs:
        bw = sum(r["batched_waits"] for r in runs)
        out.append(f"  BATCHED WAIT over {len(runs)} runs: {bw} ([INVOKE..., WAIT] in one act) in {n(runs, lambda r: r['batched_waits'] > 0)} runs; after an operation whose output is needed (the misuse: the result is seen only with the next event) {sum(r['batched_wait_output_ops'] for r in runs)}; followed by an idle gap above 20 s {sum(r['batched_wait_idle'] for r in runs)}")
    if per_folder:
        by = collections.defaultdict(list)
        for r in runs: by[(os.path.dirname(os.path.dirname(r["path"])) or ".", os.path.basename(os.path.dirname(r["path"])), r["layout"])].append(r)
        out.append("\n== by folder and cell (second focus / false statement / listed twice, runs)")
        for (a, b, l), xs in sorted(by.items()): out.append(f"  {os.path.basename(a)[:46]:46s} {b:18s} {l:10s} {n(xs, lambda r: r['refocus']):>5s} / {n(xs, lambda r: r['false']):>5s} / {n(xs, lambda r: r['dup']):>5s}")
    return "\n".join(out)


def selftest():
    import tempfile, shutil
    d = tempfile.mkdtemp(); bad = []
    def want(name, got, exp):
        if got != exp: bad.append(f"  WRONG: {name}: read {got!r}, expected {exp!r}")
    def cyc(n, ids, extra="", props=None, layout="old"):
        w = "observed artifacts:\n" + ("".join(f'  - id: "{i}"\n' for i in ids) + ("current properties of the observed artifacts:\n  - id: \"mission-01\", current properties: {version=1}\n" if layout == "ids" else "") if layout == "ids" else "".join(f'  - id: "{i}"' + (', current properties: {version=1}' if i == "mission-01" else "") + "\n" for i in ids))
        return f"=== cycle {n} ===\n{extra}[WORKSPACE]\navailable types: x\n{w}available types: x\n[MECHANICAL LOG]\n"
    def log(name, body, line=""):
        p = os.path.join(d, name); open(p, "w").write(line + body); return p
    # 1. legacy, old layout: the agent focuses the panel in cycle 1, says in cycle 3 that it is not in the list, focuses it again (accepted), and the list holds it twice
    log("legacy.log", cyc(1, ["user-console-01", "mission-01", "alert-panel-01"], "focus alert-panel-01\n") + cyc(2, ["user-console-01", "mission-01", "alert-panel-01"]) + cyc(3, ["user-console-01", "mission-01", "alert-panel-01", "alert-panel-01"], "- WORKSPACE lists only user-console-01 and mission-01 as observed, although alert-panel-01 has been delivering percepts.\nfocus alert-panel-01\n"))
    # 2. R2.40 default (old layout, focus once): the same agent, the second focus is declined; no false statement
    log("once.log", cyc(1, ["user-console-01", "mission-01", "alert-panel-01"], "focus alert-panel-01\n") + cyc(2, ["user-console-01", "mission-01", "alert-panel-01"], "focus alert-panel-01 (already observing: nothing changed)\n"), "[faber] observed view: layout=old focus=once; the list gives each artifact\n")
    # 3. ids-first, focus once, R2.40: nothing
    log("ids.log", cyc(1, ["user-console-01", "mission-01", "alert-panel-01"], "focus alert-panel-01\n", layout="ids") + cyc(2, ["user-console-01", "mission-01", "alert-panel-01"], layout="ids"), "[faber] observed view: layout=ids-first focus=once; ...\n")
    # 4. the sentences of R2.39 (ids-first, a second focus registers the agent again): read as ids/twice
    log("r239.log", cyc(1, ["user-console-01", "mission-01"], layout="ids"), "[faber] observed view: the list of observed artifacts names each artifact once on a short line and the current properties come after it, in a block of their own; a second FOCUS registers the agent a second time (as always)\n")
    # 5. a TRUE statement (the agent has not focused the option board yet) is not a false statement; a first focus is not a second one
    log("true.log", cyc(1, ["user-console-01", "mission-01"], "- WORKSPACE lists only user-console-01 and mission-01 as observed, so I focus option-board-01 now.\nfocus option-board-01\n") + cyc(2, ["user-console-01", "mission-01", "option-board-01"]))
    R = {os.path.basename(p): read_run(p) for p in find_logs([d])}
    want("the layout of each log, from its own line (no line: old/twice; the sentences of R2.39: ids/twice)", {k: v["layout"] for k, v in R.items()}, {"legacy.log": "old/twice", "once.log": "old/once", "ids.log": "ids/once", "r239.log": "ids/twice", "true.log": "old/twice"})
    want("a second focus accepted (legacy) with a false statement and an artifact listed twice", (R["legacy.log"]["refocus_accepted"], R["legacy.log"]["false"], R["legacy.log"]["dup"]), (1, 1, True))
    want("a second focus declined (focus once) is counted as a second focus, declined, and is not a false statement", (R["once.log"]["refocus_declined"], R["once.log"]["refocus_accepted"], R["once.log"]["false"], R["once.log"]["dup"]), (1, 0, 0, False))
    want("ids-first with focus once: nothing; and the ids of the list are read before the block of properties", (R["ids.log"]["refocus"], R["ids.log"]["false"], R["ids.log"]["dup"], observed_ids(cyc(1, ["a", "b"], layout="ids"))), (0, 0, False, ["a", "b"]))
    want("a TRUE statement (before the focus) and a first focus are not counted", (R["true.log"]["refocus"], R["true.log"]["false"]), (0, 0))
    txt = report([d])
    want("the report counts per layout", ("old/twice : runs with a SECOND FOCUS on an artifact already in the list 1/2" in txt and "old/once  : runs with a SECOND FOCUS on an artifact already in the list 1/1" in txt and "ids/once  : runs with a SECOND FOCUS on an artifact already in the list 0/1" in txt), True)
    log("churn.log", cyc(2, ["user-console-01", "mission-01"], 'focus board-01 (with a filter) {"include":[{"kind":"signal","name":"x"}]}\ninvoke board-01.play({"cell":5})\n') + cyc(4, ["user-console-01", "mission-01"], 'focus board-01 (already observing: the filter was replaced) {"include":[{"kind":"operation_completed"}]}\ninvoke board-01.play({"cell":9})\n') + cyc(9, ["user-console-01", "mission-01"], 'focus board-01 (already observing: the filter was replaced) {"exclude":[]}\n'))
    R["churn.log"] = read_run(os.path.join(d, "churn.log"))
    log("churn2.log", cyc(2, ["user-console-01", "mission-01"], 'focus flight-01 (with a filter) {"include":[{"kind":"operation_completed"},{"kind":"operation_failed"}]}\ninvoke flight-01.book_flight({})\n') + cyc(5, ["user-console-01", "mission-01"], 'focus flight-01 (already observing: the filter was replaced) {"include":[{"kind":"operation_completed"},{"kind":"operation_failed"}]}\n'))
    R["churn2.log"] = read_run(os.path.join(d, "churn2.log"))
    log("bw.log", cyc(2, ["user-console-01", "mission-01"], 'invoke board-01.play({"cell":5})\nwait\n') + cyc(3, ["user-console-01", "mission-01"], 'invoke email-01.list_emails({})\nwait\n') + cyc(4, ["user-console-01", "mission-01"], 'invoke board-01.play({"cell":1})\n'))
    R["bw.log"] = read_run(os.path.join(d, "bw.log"))
    want("the batched WAIT: two of them, one after an operation whose output is needed", (R["bw.log"]["batched_waits"], R["bw.log"]["batched_wait_output_ops"]), (2, 1))
    want("a FOCUS that equals the default delivery, and the same filter said again", (R["churn2.log"]["redundant_with_default"], R["churn2.log"]["replaced_identical"], R["churn.log"]["replaced_identical"]), (1, 1, 0))
    want("artifacts FOCUSed more than once, and the extra FOCUS", (R["churn.log"]["artifacts_refocused"], R["churn.log"]["focus_repeats"], R["churn2.log"]["focus_repeats"]), (1, 2, 1))
    want("the churn of a run: 3 FOCUS, 1 filter written, 2 replaced, 1 of them in the cycle of an invocation, both late", tuple(R["churn.log"][k] for k in ("focus_total", "filters_new", "filters_replaced", "replaced_same_invoke", "replaced_late")), (3, 1, 2, 1, 2))
    shutil.rmtree(d)
    fx = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fixtures", "delib-text-scripted")
    if os.path.isdir(fx):                                            # the logs that the real scenario wrote (R2.38, before any second focus): read without a false alarm
        F = [read_run(p) for p in find_logs([fx])]
        want("the scripted logs of the real scenario (old layout, no line, no second focus) read as old/twice with nothing counted", ([r["layout"] for r in F], sum(r["refocus"] for r in F), sum(r["false"] for r in F)), (["old/twice"] * 3, 0, 0))
    if bad: print("\n".join(bad)); print("selftest: FAILED"); sys.exit(1)
    print("selftest: OK")


if __name__ == "__main__":
    if "--selftest" in sys.argv: selftest()
    elif len(sys.argv) < 2: print(__doc__)
    else: print(report([a for a in sys.argv[1:] if not a.startswith("--")]))
