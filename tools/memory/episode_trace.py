#!/usr/bin/env python3
"""A readable trace of one log, cycle by cycle, for watching how the mental flow uses (or does not use) the Episodes record.

Per cycle: the messages that arrived, what the agent said to the user, the percepts it received (the result of a consult in full), the coverage line it had in view,
its mental-flow Delta (its own account of what changed and what it decides), the intention changes and the action it committed.

usage: episode_trace.py LOG [--consults] [--from N] [--to M] [--width W]
  --consults   only the cycles with a consult of episodes-01, the cycle before it (what led to it) and the one after (what it did with the answer)
"""
import re, sys, textwrap

def cycles(path):
    t = open(path, encoding="utf-8", errors="replace").read()
    parts = re.split(r"(?m)^=== cycle (\d+) ===\n", t)
    hdr = parts[0]
    return hdr, [(int(parts[i]), parts[i + 1]) for i in range(1, len(parts), 2)]

def grab(block, pat, flags=re.M):
    return re.findall(pat, block, flags)

def render(n, b, width):
    out = ["", "=" * 100, "CYCLE %d" % n]
    for m in grab(b, r"^\[MSG FROM USER\] (.*)$"): out.append("  USER SAYS      : " + m)
    for m in grab(b, r"^\[MSG TO USER\] (.*)$"): out.append("  AGENT SAID     : " + m[:600])
    cov = grab(b, r'id: "episodes-01", current properties: \{coverage=([^}]*)\}')
    if cov: out.append("  IN VIEW (coverage): " + cov[0][:230])
    pcs = re.search(r"\[NEW PERCEPTS\]\n(.*?)\n\*\*\* MIND STATE", b, re.S)
    if pcs:
        txt = pcs.group(1)
        for line in txt.split("\n"):
            if line.startswith("- "):
                out.append("  PERCEPT        : " + line[2:2 + 260])
            elif line.strip() and not line.startswith("["):
                out.append("                   | " + line[:260])
    d = re.search(r"(?m)^Delta: (.*?)(?=\n\*\*\* )", b, re.S)
    if d: out.append("  MENTAL FLOW    : " + "\n                   ".join(textwrap.wrap(d.group(1).replace("\n", " "), width)))
    ic = re.search(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)\n\*\*\* ACTION", b, re.S)
    if ic and ic.group(1).strip() != "(none)": out.append("  INTENTIONS     : " + ic.group(1).strip()[:400].replace("\n", " "))
    ac = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)\n\*\*\* LLM CALL", b, re.S)
    if ac: out.append("  ACTION         : " + ac.group(1).strip()[:500].replace("\n", " "))
    return "\n".join(out)

def main(a):
    if not a or a[0] in ("-h", "--help"): print(__doc__); return
    path = a[0]; only = "--consults" in a
    lo = int(a[a.index("--from") + 1]) if "--from" in a else 0
    hi = int(a[a.index("--to") + 1]) if "--to" in a else 10 ** 9
    width = int(a[a.index("--width") + 1]) if "--width" in a else 110
    hdr, cs = cycles(path)
    print("LOG:", path); m = re.search(r"prompt=([\w+._-]+)", hdr); print("prompt:", m.group(1) if m else "?")
    t = re.search(r"(?m)^\[TRUTH\] (.*)$", open(path, encoding="utf-8", errors="replace").read()); print("TRUTH:", t.group(1) if t else "(none)")
    idx = [n for n, b in cs if re.search(r"(?m)^invoke episodes-01\.", b)]
    show = set(range(lo, min(hi, 10 ** 8) + 1)) if not only else {x for n in idx for x in (n - 1, n, n + 1)}
    print("consults of episodes-01 in cycles:", idx or "none")
    for n, b in cs:
        if n in show and lo <= n <= hi: print(render(n, b, width))

if __name__ == "__main__": main(sys.argv[1:])
