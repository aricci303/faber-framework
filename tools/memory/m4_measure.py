#!/usr/bin/env python3
"""The counts of the m4 certification batch (baseline.sh M4): per case and arm, the number of runs, the prompt header, the mean input tokens, the runs that consulted episodes-01 (and which
operations), the audit warnings and notes, the runs that did not end cleanly. The labels of the answers (right / wrong reason / invented ...) are NOT here: they are given by hand with
episode_read.py and episode_trace.py. A consult in a case whose script holds no question about the past is a waste (reported separately).

usage: m4_measure.py DIR...     |     m4_measure.py --selftest
"""
import re, sys, os, glob, collections

PAST_CASES = ("scenario-18", "scenario-23", "scenario-24", "scenario-25", "scenario-26", "scenario-27", "scenario-28")
SCR_CASE = "scenario-22"          # its probe asks about the past, in some runs

def info(path):
    n = os.path.basename(path)[:-4]
    arm = "front" if "--front" in n else "episodes" if "--episodes" in n else "default"
    case = re.sub(r"-r\d+$", "", n.replace("--episodes", "").replace("--front", ""))
    t = open(path, encoding="utf-8", errors="replace").read()
    hdr = re.search(r"prompt=([\w+._-]+)", t)
    tot = re.findall(r"Total tokens across (\d+) cycles.*?input: (\d+)", t)
    cons = re.findall(r"(?m)^invoke episodes-01\.(\w+)", t)
    return dict(case=case, arm=arm, hdr=hdr.group(1) if hdr else "?", inp=int(tot[-1][1]) if tot else 0, cons=cons,
                warn=len(re.findall(r"\[TriggerFidelity\]\[WARNING\]", t)), note=len(re.findall(r"\[TriggerFidelity\]\[NOTE\]", t)),
                clean=bool(tot) and "[SCENARIO DRIVER] the run ends" in t or bool(tot), truth=bool(re.search(r"(?m)^\[TRUTH\]", t)),
                refused=len(re.findall(r"refused|FAILED to parse", t)))

def run(dirs):
    files = []
    for d in dirs: files += sorted(glob.glob(os.path.join(d, "**", "*.log"), recursive=True)) if os.path.isdir(d) else [d]
    agg = collections.defaultdict(list)
    for f in files:
        if f.endswith(".err"): continue
        r = info(f); agg[(r["case"], r["arm"])].append(r)
    print("%-34s %-9s %3s %-22s %9s %8s %5s %5s" % ("case", "arm", "n", "header", "mean in", "consult", "warn", "note"))
    waste = 0
    for (case, arm), rs in sorted(agg.items()):
        past = case.startswith(PAST_CASES) or case.startswith(SCR_CASE)
        cr = sum(1 for r in rs if r["cons"]); ops = collections.Counter(o for r in rs for o in r["cons"])
        print("%-34s %-9s %3d %-22s %9d %5d/%-2d %5d %5d   %s%s" % (case, arm, len(rs), ",".join(sorted({r["hdr"] for r in rs})), sum(r["inp"] for r in rs) // len(rs), cr, len(rs),
              sum(r["warn"] for r in rs), sum(r["note"] for r in rs), dict(ops) if ops else "", "" if past else ("   <- consults where the script holds no question about the past" if cr else "")))
        if not past: waste += cr
    print("runs without a total-tokens line (did not end cleanly):", [os.path.basename(f) for f in files if not f.endswith('.err') and not info(f)["inp"]])
    print("consulting runs in cases with no question about the past (waste):", waste)

def selftest():
    import tempfile
    d = tempfile.mkdtemp(); p = os.path.join(d, "scenario-23-UserWords--episodes-r2.log")
    open(p, "w").write("[faber] prompt=m2+triggers+episodes\ninvoke episodes-01.query_episodes({})\nTotal tokens across 3 cycles — input: 100, output: 5\n[TRUTH] x\n")
    r = info(p); assert r["case"] == "scenario-23-UserWords" and r["arm"] == "episodes" and r["inp"] == 100 and r["cons"] == ["query_episodes"] and r["truth"], r
    print("m4_measure selftest OK")

if __name__ == "__main__":
    if "--selftest" in sys.argv: selftest()
    else: run([a for a in sys.argv[1:] if not a.startswith("--")])
