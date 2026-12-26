"""Step 2b evidence: for the turns that invoke an operation whose result matters (not a note, a manual or a message to the user) and do NOT close with a WAIT, split by whether a trigger on a result
is declared in the same turn; then read the NEXT cycle: did the completion/failure of that operation arrive with it (percept operation_completed/operation_failed), and did that next turn act (an invoke/focus) or end idle?
Under 'quiet by default' (own successes do not start a turn unless a trigger names them) the turns WITHOUT a trigger whose next turn ACTS on the arrived result are the ones that would wait for the safety timeout.
   python3 tools/memory/attention_measure.py ROOT"""
import re, sys, os, glob, collections
root = sys.argv[1]; c = collections.Counter(); per = collections.defaultdict(collections.Counter)
SKIP = ("invoke notebook-01", "invoke workspace-01.get_manual", "invoke user-console-01.send_msg_to_user")
for f in sorted(glob.glob(os.path.join(root, "**", "*.log"), recursive=True)):
    if f.endswith(".err") or "fingerprint" in f: continue
    t = open(f, encoding="utf-8", errors="replace").read()
    if "*** MIND STATE ***" not in t: continue
    era = f.split("real-model/")[-1].split("/")[0]
    bodies = re.split(r"(?m)^=== cycle \d+ ===\n", t)[1:]
    for i, body in enumerate(bodies):
        m = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )", body, re.S | re.M)
        ic = re.search(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)(?=^\*\*\* )", body, re.S | re.M)
        if not m: continue
        acts = [a.strip() for a in m.group(1).strip().splitlines() if a.strip()]
        inv = [a for a in acts if a.startswith("invoke ") and not a.startswith(SKIP)]
        if not inv or acts[-1] == "wait" or acts[-1].startswith("wait "): continue
        if i + 1 >= len(bodies): c["(last cycle of the run)"] += 1; continue
        trig = bool(ic and re.search(r"signal=\S*/operation_(completed|failed)", ic.group(1)))
        nxt = bodies[i + 1]
        pr = re.search(r"\[NEW PERCEPTS\](.*?)(?=^\*\*\* |\Z)", nxt, re.S | re.M)
        ptxt = pr.group(1) if pr else ""
        arrived = bool(re.search(r"operation_(completed|failed)\(", ptxt))
        failed = bool(re.search(r"operation_failed\(", ptxt))
        na = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )", nxt, re.S | re.M)
        nacts = [a.strip() for a in na.group(1).strip().splitlines() if a.strip()] if na else []
        acts_next = any(a.startswith(("invoke", "focus", "stop")) for a in nacts)
        k = "WITH trigger on a result" if trig else "NO trigger on a result"
        for d in (c, per[era]):
            d[k] += 1
            if arrived: d[k + ": the result arrived with the next cycle"] += 1
            if arrived and acts_next: d[k + ": ... and the next turn ACTED"] += 1
            if arrived and failed: d[k + ": ... it was a failure (wakes anyway)"] += 1
            if not arrived: d[k + ": the result had NOT arrived at the next cycle"] += 1
for k in sorted(c): print(f"{k:78s}{c[k]:6d}")
