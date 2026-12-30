#!/usr/bin/env python3
"""The story of one run, to be read by a person: for each cycle what arrived, what the agent wrote (its mental flow, the changes to its intentions, what it noted) and what it did. Nothing is judged.
   python3 tools/features/story.py LOG [--find WORD ...]     --find: at the end, for each cycle, where the word is (goal, plan, beliefs, notes, mental flow)"""
import re, sys

def cut(s, n): return s if len(s) <= n else s[:n] + f"... [{len(s)} characters]"
def between(b, start, ends):
    i = b.find(start)
    if i < 0: return ""
    i += len(start); js = [j for j in (b.find(e, i) for e in ends) if j >= 0]
    return b[i:min(js) if js else len(b)].strip("\n")

def cycles(t):
    parts = re.split(r"(?m)^=== cycle (\d+) ===\n", t)
    return parts[0], [(int(parts[i]), parts[i + 1]) for i in range(1, len(parts), 2)]

def manual(p): return '"artifact-type"' in p
def percepts(b):
    s = between(b, "[NEW PERCEPTS]\n", ["\n*** MIND", "\n[SUPPRESSED"]); out = []
    for p in re.split(r"(?m)^(?=- )", s):
        p = p.strip()
        if p and p != "(none)": out.append("(a manual) " + re.search(r'"artifact-type": "(\w+)"', p).group(1) if manual(p) else cut(" ".join(p.split()), 400))
    return out

def main(a):
    find = a[a.index("--find") + 1:] if "--find" in a else []; path = a[0]
    t = open(path, encoding="utf-8").read(); head, cs = cycles(t); rows = []
    m = re.search(r"prompt=\S+.*", head); print(path.split("/")[-1]); print(cut(m.group(0), 200) if m else "")
    for n, b in cs:
        # a flow state is in the block twice: first the one the agent was given (inside the context), then the one it wrote
        ctx = b.partition("*** INTENTION CHANGES ***")[0]
        at = re.search(r"now (\d\d:\d\d:\d\d)", b); print("\n--- cycle " + str(n) + "  " + (at.group(1) if at else ""))
        for s in re.findall(r"(?m)^\[STEP\] .*$", b): print("    " + s)
        for p in percepts(b): print("  IN    " + (p[2:] if p.startswith("- ") else p))
        flow = between(ctx, "[MENTAL FLOW STATE]\n", []); print("  FLOW  " + cut(" ".join(flow.split()), 1500))
        ch = between(b, "*** INTENTION CHANGES ***\n", ["\n*** ACTION"])
        if ch.strip() not in ("", "(none)"): print("  MIND  " + "\n        ".join(cut(l, 1200) for l in ch.splitlines()))
        act = between(b, "*** ACTION COMMITTED ***\n", ["\n*** "]); print("  DO    " + "\n        ".join(cut(l, 700) for l in act.splitlines() if l.strip() and not l.startswith("[")))
        if find:
            mind = between(ctx, "[ONGOING INTENTIONS]\n", ["\n[BELIEFS]", "\n[MENTAL FLOW"]); part = {"G": "", "P": "", "B": between(ctx, "[BELIEFS]\n", ["\n[MENTAL FLOW"]), "N": between(ctx, "{notes=", ["}\n"]), "F": flow}; k = ""
            for l in mind.splitlines():          # a line belongs to the last heading seen
                k = "G" if l.startswith((" - goal_description", "Already resolved")) else "P" if l.startswith((" - plan:", " - waiting for", " - reflex")) else "B" if l.startswith((" - beliefs:", "Beliefs kept with")) else k if l.startswith("    ") or (l and not l.startswith((" - ", "- goal:", "Closed in"))) else ""
                if k: part[k] += l + "\n"
            rows.append((n, ["".join(x if w.lower() in part[x].lower() else "." for x in "GPBNF") for w in find]))
    print()
    for l in t.splitlines():
        if re.match(r"\[(TRUTH|READING|ORDER|EXPECT)\]", l): print(l)
    if find:
        print("\nWhere each word is, cycle by cycle: G in a goal, P in a plan or a trigger, B in the beliefs, N in the notes (goals, plans and beliefs as they were at the end of the cycle), F in the mental flow it wrote")
        print("cycle " + " ".join(f"{w[:12]:>12}" for w in find))
        for n, r in rows: print(f"{n:>5} " + " ".join(f"{x:>12}" for x in r))

if __name__ == "__main__":
    if len(sys.argv) < 2: sys.exit(__doc__)
    main(sys.argv[1:])
