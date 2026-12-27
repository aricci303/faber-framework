#!/usr/bin/env python3
"""What closing a goal left behind (0.44.0, ISS-12). For each log: every closing (status, whether it says what came of it, the goal above and whether its plan was revised in the same turn), then every message sent to the user, with its time.
Usage: python3 tools/features/closing_report.py LOG...        Facts only: whether a message is true is for the reader, against [TRUTH]."""
import re, sys

def entries(block):
    """the entries of one INTENTION CHANGES block: {goal id: {field: text}}"""
    out = {}
    for part in re.split(r"^- goal id: ", block, flags=re.M)[1:]:
        head, _, rest = part.partition("\n"); e = out.setdefault(head.strip(), {})
        for m in re.finditer(r"^ - (status|outcome|reason|parent_goal_id|plan): (.*?)(?=^ - |\Z)", rest, re.M | re.S): e[m.group(1)] = m.group(2).strip()
    return out

for f in sys.argv[1:]:
    t = open(f, encoding="utf-8", errors="replace").read(); parent, closed, n = {}, set(), dict(closings=0, said=0, above=0, revised=0)
    print("=====", f); h = re.search(r"prompt=(\S+?),", t); print("  arm:", h.group(1) if h else "?")
    for c in re.split(r"^=== cycle ", t, flags=re.M)[1:]:
        num = c.split(" ", 1)[0]; now = re.search(r"^now (\d\d:\d\d:\d\d)", c, re.M); now = now.group(1) if now else "?"
        m = re.search(r"^\*\*\* INTENTION CHANGES \*\*\*\n(.*?)(?=^\*\*\* )", c, re.M | re.S); es = entries(m.group(1)) if m else {}
        for g, e in es.items():
            if "parent_goal_id" in e: parent.setdefault(g, e["parent_goal_id"])
        for g, e in es.items():
            if "status" not in e or g in closed: continue
            closed.add(g); n["closings"] += 1; said = e.get("outcome") or e.get("reason"); up = parent.get(g); active = up is not None and not (up in closed or "status" in es.get(up, {}))
            n["said"] += bool(said); n["above"] += active; rev = active and "plan" in es.get(up, {}); n["revised"] += rev
            print(f"  [{num} {now}] closed {g} ({e['status']}: {said or '-'}); above: {up or '-'}{', plan revised' if rev else ', plan NOT revised' if active else ''}")
            if rev: print("        plan of", up, "->", re.sub(r"\s+", " ", es[up]["plan"])[:700])
        for a in re.findall(r"^invoke user-console-01\.send_msg_to_user\((.*)\)$", c, re.M): print(f"  [{num} {now}] to the user: {a}")
    print(f"  closings {n['closings']}, with an outcome or a reason {n['said']}; with an active goal above {n['above']}, its plan revised in the same turn {n['revised']}")
