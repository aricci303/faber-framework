#!/usr/bin/env python3
"""
cycle_budget_report.py — how bounded are an agent's reasoning cycles? (R1.23)

  python3 tools/cycle_budget_report.py LOG [LOG ...]                       one row per log, then one per model
  python3 tools/cycle_budget_report.py LOG ... --budget 4096 --tolerance 0.05
  python3 tools/cycle_budget_report.py LOG ... --csv

Bounded rationality asks that every reasoning cycle be conceptually bounded, so that a long deliberation is spread over several cycles and the agent stays reactive between them. In this architecture the
size of a cycle is the model's output for it, visible and hidden: the log gives, for each cycle, the output tokens, the visible text, and any escalation of the budget after a call that returned nothing.
This reads them and reports, per log and per model:

  cycles, and the output tokens per cycle: p50, p90, p99 and the largest;
  cycles at or above the BUDGET (--budget, default 4096 tokens: about twice the median of the logs read so far; a starting point to calibrate, not a standard);
  cycles at or above the ceiling of 8192 tokens (the model spent the whole default budget deliberating), and ESCALATIONS (a retry with a larger budget after a call that returned no text);
  the HIDDEN SHARE of the tokens, estimated as 1 - visible_chars/3.6/output_tokens (3.6 characters per token for English and JSON mixed: an estimate): the part of the reasoning that is not in the self-narrative and so
    cannot be resumed in the next cycle;
  the tokens of a cycle in which a goal is INTRODUCED against the others (a goal's plan is written in the cycle it is adopted: how much of the reasoning is front-loaded).

and an ADVISORY verdict per log: PASS if no cycle reached the ceiling, no budget was escalated, and no more than --tolerance (default 5%) of the cycles reached the budget; otherwise REVIEW, with the reasons.
It is a measure, not a gate on anything: it blocks nothing. The thresholds are proposals, to be set from the distributions of the runs that are known to be good.
"""
import re, sys, statistics, collections

CEILING = 8192


def read(path):
    L = open(path, encoding="utf-8", errors="replace").read()
    m = re.search(r"^\[(?:devl|faber)\] llm model: (.+)$", L, re.M) or re.search(r"^\[LLM\] model in use: (\S+)", L, re.M)
    cyc = []
    for n, b in re.findall(r"=== cycle (\d+) ===(.*?)(?==== cycle \d+ ===|\Z)", L, re.S):
        t = re.search(r"^- output tokens: (\d+)", b, re.M)
        if not t: continue
        v = re.search(r"\[LLM\] output (\d+) tokens: visible text (\d+) chars", b)
        ic = re.search(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)\n\*\*\* ACTION", b, re.S)
        cyc.append({"n": int(n), "tok": int(t.group(1)), "vis": int(v.group(2)) if v else None, "new_goal": bool(ic and re.search(r"- goal_kind:", ic.group(1)))})
    return {"log": path.split("/")[-1], "model": m.group(1).strip() if m else "(not recorded)", "cycles": cyc, "escalations": len(re.findall(r"\[LLM\] ceiling escalation", L)),
            "retries": len(re.findall(r"^\[RETRY\] cycle", L, re.M))}


def q(a, p):
    a = sorted(a); return a[min(len(a) - 1, int(p * len(a)))] if a else 0


def stats(cycles, escalations, budget, tolerance):
    t = [c["tok"] for c in cycles]
    if not t: return None
    hid = [max(0.0, 1 - (c["vis"] / 3.6) / c["tok"]) for c in cycles if c["vis"] is not None and c["tok"] > 0]
    newg = [c["tok"] for c in cycles if c["new_goal"]]; oth = [c["tok"] for c in cycles if not c["new_goal"]]
    over_b = sum(1 for x in t if x >= budget); over_c = sum(1 for x in t if x >= CEILING); worst = max(cycles, key=lambda c: c["tok"])
    why = []
    if over_c: why.append(f"{over_c} cycle(s) at or above the {CEILING}-token ceiling")
    if escalations: why.append(f"{escalations} budget escalation(s)")
    if over_b / len(t) > tolerance: why.append(f"{100 * over_b / len(t):.0f}% of the cycles reached {budget} tokens (tolerance {100 * tolerance:.0f}%)")
    return {"cycles": len(t), "p50": q(t, .5), "p90": q(t, .9), "p99": q(t, .99), "max": max(t), "worst_cycle": worst["n"], "over_budget": over_b, "over_ceiling": over_c, "escalations": escalations,
            "hidden": statistics.median(hid) if hid else None, "new_goal_p50": q(newg, .5) if newg else None, "other_p50": q(oth, .5) if oth else None,
            "verdict": "PASS" if not why else "REVIEW: " + "; ".join(why)}


def line(label, s):
    h = "-" if s["hidden"] is None else f"{100 * s['hidden']:.0f}%"
    ng = "-" if s["new_goal_p50"] is None else f"{s['new_goal_p50']} vs {s['other_p50']}"
    return (f"{label[:34]:34s} {s['cycles']:6d} | {s['p50']:5d} {s['p90']:5d} {s['p99']:5d} {s['max']:6d} (cycle {s['worst_cycle']}) | {s['over_budget']:4d} {s['over_ceiling']:4d} {s['escalations']:4d} | {h:>6s} | {ng:>13s} | {s['verdict']}")


def main(argv):
    if not argv or argv[0] in ("-h", "--help"): print(__doc__); return
    budget = int(next((a.split("=", 1)[1] for a in argv if a.startswith("--budget=")), argv[argv.index("--budget") + 1] if "--budget" in argv else 4096))
    tol = float(next((a.split("=", 1)[1] for a in argv if a.startswith("--tolerance=")), argv[argv.index("--tolerance") + 1] if "--tolerance" in argv else 0.05))
    skip = {argv[i + 1] for i, a in enumerate(argv) if a in ("--budget", "--tolerance") and i + 1 < len(argv)}
    paths = [a for a in argv if not a.startswith("--") and a not in skip]
    logs = [read(p) for p in paths]; by_model = collections.OrderedDict()
    rows = []
    for L in logs:
        s = stats(L["cycles"], L["escalations"], budget, tol)
        if s: rows.append((L["log"], L["model"], s)); by_model.setdefault(L["model"], {"cycles": [], "esc": 0})["cycles"] += L["cycles"]; by_model[L["model"]]["esc"] += L["escalations"]
    if "--csv" in argv:
        import csv; w = csv.writer(sys.stdout); keys = ["cycles", "p50", "p90", "p99", "max", "worst_cycle", "over_budget", "over_ceiling", "escalations", "hidden", "new_goal_p50", "other_p50", "verdict"]
        w.writerow(["log", "model"] + keys)
        for name, model, s in rows: w.writerow([name, model] + [s[k] for k in keys])
        return
    print(f"output tokens per cycle (visible and hidden); budget {budget}, ceiling {CEILING}, tolerance {100 * tol:.0f}%   [hidden share is an estimate]")
    print(f"{'log':34s} {'cycles':>6s} | {'p50':>5s} {'p90':>5s} {'p99':>5s} {'max':>6s} {'':14s} | {'>=B':>4s} {'>=C':>4s} {'esc':>4s} | {'hidden':>6s} | {'goal intro vs':>13s} | advisory")
    for name, model, s in rows: print(line(name, s))
    if len(by_model) > 1 or len(rows) > 1:
        print("\nper model:")
        for model, d in by_model.items():
            s = stats(d["cycles"], d["esc"], budget, tol)
            if s: print(line(model, s))


if __name__ == "__main__": main(sys.argv[1:])
