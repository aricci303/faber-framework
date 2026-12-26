#!/usr/bin/env python3
"""Compares a candidate transcript with a REFERENCE made of one or more recordings of the research build (the hash of the system prompt, then every context).
usage: compare.py CANDIDATE REFERENCE [REFERENCE ...]      (a reference is a file, or a directory of recordings)
The system prompt must be identical. For each call, the candidate's context must be one of the contexts that the reference produced at that call: where a scripted counterpart reacts
(a principal that answers, a monitor that amends the mission) the reaction lands in one of two neighbouring contexts, depending on timing, and the research build does both; every
variant that it did is accepted, and the report says how many calls have more than one. Exits 1 if the prompt differs, the number of calls differs, or a context is none of the variants."""
import glob, os, re, sys
def split(f):
    t = open(f, encoding="utf-8").read(); head, *calls = re.split(r"\n######## CALL \d+\n", t); return head.strip().split(": ")[-1], calls
args = sys.argv[1:]; cand = args[0]; refs = []
for r in args[1:]: refs += sorted(glob.glob(os.path.join(r, "*.txt"))) if os.path.isdir(r) else [r]
ch, cc = split(cand); R = [split(r) for r in refs]
hashes = {h for h, _ in R}; lens = {len(c) for _, c in R}
variants = [{c[i] for _, c in R if i < len(c)} for i in range(max(lens))]
multi = [i + 1 for i, v in enumerate(variants) if len(v) > 1]
# The clean tree's prompt is the research prompt PLUS a documented refinement (0.10.0: observable events, the filter of FOCUS): verify/golden/PROMPT-LINEAGE pins the pair (the research hash the references were recorded with, and the clean hash). Any other difference is a failure.
lineage = {}
lf = os.path.join(os.path.dirname(os.path.abspath(__file__)), "golden", "PROMPT-LINEAGE")
if os.path.exists(lf):
    for l in open(lf, encoding="utf-8"):
        if "=" in l and not l.startswith("#"): k, v = l.strip().split("=", 1); lineage[k] = v
lineage_ok = bool(lineage) and hashes == {lineage.get("research")} and ch == lineage.get("clean")
ok_prompt = lineage_ok if lineage else hashes == {ch}          # once a lineage is pinned, the clean prompt must be exactly the pinned one: a revert to the research prompt is a failure too
ok_len = len(cc) in lens                       # a run may end after fewer calls, when the scenario's own stop condition fires first: any length that the research build produced is accepted
matched = [i for i in range(len(cc)) if i < len(variants) and cc[i] in variants[i]]
ok = ok_prompt and ok_len and len(matched) == len(cc)
print(f"verify: system prompt {'the research prompt + the pinned refinement' if lineage_ok else 'IDENTICAL' if (hashes == {ch} and not lineage) else 'DIFFERENT (reference ' + ','.join(sorted(hashes)) + ', build ' + ch + ')'}; contexts {len(matched)} of {len(cc)} are one of the contexts the reference produced at that call "
      f"({len(refs)} reference recording{'s' if len(refs) != 1 else ''}; the build made {len(cc)}" + (f"; the references have {sorted(lens)} contexts: the run ends earlier when the scenario's stop condition fires first" if len(lens) > 1 else "")
      + (f"; calls {multi} have more than one variant: the reaction of a scripted counterpart lands in one of two contexts" if multi else "") + ")")
if not ok:
    if not ok_len: print(f"the build made {len(cc)} calls; the research build made {sorted(lens)}")
    bad = [i for i in range(len(cc)) if i >= len(variants) or cc[i] not in variants[i]]
    if bad and bad[0] < len(variants):
        i = bad[0]; best = max(variants[i], key=lambda v: sum(1 for x, y in zip(v.split("\n"), cc[i].split("\n")) if x == y)); a, b = best.split("\n"), cc[i].split("\n"); d = [(x, y) for x, y in zip(a, b) if x != y][:2]
        print(f"first context that is none of the variants: call {i + 1}"); [print("  CLOSEST REFERENCE:", x[:170], "\n  THIS BUILD       :", y[:170]) for x, y in d]
sys.exit(0 if ok else 1)
