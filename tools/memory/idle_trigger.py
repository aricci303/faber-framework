"""How often does the agent declare a trigger on the result of an operation it has just invoked, by the way it ends the turn (an act with no WAIT, a batched WAIT)?
   python3 tools/memory/idle_trigger.py ROOT   (logs of the *** MIND STATE *** era). A trigger 'on a result' = an entry of the cycle's INTENTION CHANGES whose trigger has signal operation_completed or operation_failed."""
import re, sys, os, glob, collections
root = sys.argv[1]; c = collections.Counter()
for f in glob.glob(os.path.join(root, "**", "*.log"), recursive=True):
    if f.endswith(".err") or "fingerprint" in f: continue
    t = open(f, encoding="utf-8", errors="replace").read()
    if "*** MIND STATE ***" not in t: continue
    for body in re.split(r"(?m)^=== cycle \d+ ===\n", t)[1:]:
        m = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )", body, re.S | re.M)
        ic = re.search(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)(?=^\*\*\* )", body, re.S | re.M)
        if not m: continue
        acts = [a for a in m.group(1).strip().splitlines() if a.strip()]
        inv = [a for a in acts if a.startswith("invoke ") and not a.startswith(("invoke notebook-01", "invoke workspace-01.get_manual", "invoke user-console-01.send_msg_to_user"))]
        if not inv: continue            # operations whose result matters: not a note, a manual or a message to the user
        kind = "batched_wait" if acts[-1].strip() == "wait" else "no_wait"
        trig = bool(ic and re.search(r"signal=\S*/operation_(completed|failed)", ic.group(1)))
        c[kind] += 1; c[kind + ": trigger on a result declared in the same turn"] += trig
for k in ["no_wait", "no_wait: trigger on a result declared in the same turn", "batched_wait", "batched_wait: trigger on a result declared in the same turn"]: print(f"{k:62s}{c[k]:6d}")
