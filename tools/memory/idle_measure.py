import re, sys, os, glob, collections
root = sys.argv[1]
tot = collections.Counter(); per = collections.defaultdict(collections.Counter)
for f in glob.glob(os.path.join(root, "**", "*.log"), recursive=True):
    if f.endswith(".err") or "fingerprint" in f: continue
    t = open(f, encoding="utf-8", errors="replace").read()
    if "*** MIND STATE ***" not in t: continue
    era = f.split("real-model/")[-1].split("/")[0]
    for body in re.split(r"(?m)^=== cycle \d+ ===\n", t)[1:]:
        m = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )", body, re.S|re.M)
        if not m: continue
        act = m.group(1).strip().splitlines()
        if not act: continue
        kinds = [("wait" if a.strip()=="wait" else "invoke" if a.startswith("invoke") else "focus" if a.startswith(("focus","stop")) else "other") for a in act]
        c = per[era]
        if kinds == ["wait"]:
            c["lone_wait"] += 1
            blk = re.search(r"\[ONGOING INTENTIONS\](.*?)(?=\[MENTAL FLOW STATE\]|\[MIND STATE\]|\Z)", body, re.S)
            goals = re.split(r"(?m)^- goal: ", blk.group(1))[1:] if blk else []
            nonmaint = [g for g in goals if not re.search(r"(?m)^ - kind: maintenance", g)]
            if not nonmaint: c["lone_wait_only_maintenance"] += 1
            else:
                c["lone_wait_with_achievement_goal"] += 1
                if all(re.search(r"(?m)^ - condition:", g) for g in nonmaint): c["  ...all of them with a trigger"] += 1
                else: c["  ...some without a trigger"] += 1
        elif kinds[-1] == "wait": c["batched_wait"] += 1
        elif "invoke" in kinds or "focus" in kinds: c["act_no_wait"] += 1
        else: c["other"] += 1
    per[era]["_runs"] += 1
keys = ["_runs","lone_wait","lone_wait_only_maintenance","lone_wait_with_achievement_goal","  ...all of them with a trigger","  ...some without a trigger","batched_wait","act_no_wait","other"]
print(f"{'evidence':34s}" + "".join(f"{k[:14]:>15s}" for k in keys))
for era, c in sorted(per.items()):
    tot.update(c); print(f"{era[:34]:34s}" + "".join(f"{c[k]:15d}" for k in keys))
print(f"{'TOTAL':34s}" + "".join(f"{tot[k]:15d}" for k in keys))
