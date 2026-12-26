#!/usr/bin/env python3
"""Step 2a (timed WAIT) read per batch folder: python3 tools/memory/timedwait_measure.py DIR...  Counts, from the harness log only: cycles, turns by kind (no action / lone timed WAIT / batch closed by a timed WAIT / batch closed by a bare WAIT / lone bare WAIT / act without WAIT),
the seconds written (distribution), the [WAIT] and [IDLE] notices, the refusals about seconds, the input tokens per cycle. Header switches are printed so that the arm is identified."""
import re, sys, os, glob, collections
def read(d):
    c = collections.Counter(); secs = []; hdr = set(); inp = 0
    for f in glob.glob(os.path.join(d, "**", "*.log"), recursive=True):
        if "fingerprint" in f: continue
        t = open(f, encoding="utf-8", errors="replace").read()
        if "*** MIND STATE ***" not in t: continue
        c["runs"] += 1
        m = re.search(r"harness switches: ([^\n]*)", t)
        if m: hdr.add(m.group(1).strip())
        c["notice_WAIT_bare_batch"] += len(re.findall(r"(?m)^\[WAIT\] the model closed a batch", t))
        c["notice_IDLE_alias"] += len(re.findall(r"(?m)^\[IDLE\] the model wrote a lone WAIT", t))
        c["refusal_seconds"] += len(re.findall(r"The seconds of a WAIT must be a whole number", t))
        for body in re.split(r"(?m)^=== cycle \d+ ===\n", t)[1:]:
            m = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )", body, re.S | re.M)
            if not m: continue
            act = [a.strip() for a in m.group(1).strip().splitlines() if a.strip()]
            if not act: continue
            c["cycles"] += 1
            for x in re.findall(r"input tokens[^:]*: (\d+)", body): inp += int(x)
            last = act[-1]; tw = re.fullmatch(r"wait (\d+)s", last); n = len(act)
            if tw: secs.append(int(tw.group(1)))
            if act == ["no action (idle)"]: c["no action"] += 1
            elif tw and n == 1: c["lone timed WAIT"] += 1
            elif tw: c["batch closed by a timed WAIT"] += 1
            elif last == "wait" and n == 1: c["lone bare WAIT"] += 1
            elif last == "wait": c["batch closed by a bare WAIT"] += 1
            else: c["act without WAIT"] += 1
    return c, secs, hdr, inp
for d in sys.argv[1:]:
    c, secs, hdr, inp = read(d)
    print(os.path.basename(d.rstrip("/")), "|", "; ".join(sorted(hdr)))
    for k in ["runs", "cycles", "no action", "lone timed WAIT", "batch closed by a timed WAIT", "lone bare WAIT", "batch closed by a bare WAIT", "act without WAIT", "notice_WAIT_bare_batch", "notice_IDLE_alias", "refusal_seconds"]:
        print(f"   {k:34s}{c[k]}")
    if secs:
        s = sorted(secs); q = lambda p: s[min(len(s) - 1, int(p * len(s)))]
        print(f"   seconds written: n={len(s)} min={s[0]} median={q(.5)} p90={q(.9)} max={s[-1]}; within 1..60: {sum(1 for x in s if x <= 60)}/{len(s)}; histogram {dict(sorted(collections.Counter(s).items()))}")
    if c["cycles"]: print(f"   input tokens per cycle (all attempts as logged): {inp / c['cycles']:.0f}")
