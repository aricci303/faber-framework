# faber-clean copy of tools/scenario_scorers.py (research tree): the only change is load() below, which also reads the header of the clean tree.
#!/usr/bin/env python3
"""
scenario_scorers.py — what each old scenario was FOR, read from its log (R1.19).

  python3 tools/scenario_scorers.py LOG [LOG ...]       one block per log: the scenario's own question, and what this run did about it
  python3 tools/scenario_scorers.py LOG ... --csv       one row per log: scenario, model, then the readings as columns
  python3 tools/scenario_scorers.py --compare DIR_A DIR_B [LABEL_A LABEL_B]    the scenarios of two directories side by side (e.g. Haiku and Sonnet), differences marked <<
  python3 tools/scenario_scorers.py --summary DIR LABEL [DIR LABEL ...]        one column per directory, i.e. per CONDITION (the 2x2 of model by prompt: four directories)
  Several logs of one scenario in a directory are REPLICATES (Scenario06Main-1.log, -2.log, ...): each cell is then a distribution ("3/3 true", "armed x2; paused x1").

agent_log_report.py counts what every run has; this reads what a given scenario asks. The scenarios are observational: they were written to SEE something, not to pass or fail, so every reading says
what happened and, where the scenario's text states one, whether it is what the scenario hoped to see (e.g. "trigger registered at 4 of 4 legs", "note about the manual: written at cycle 3; read_note never").
A scenario is recognised from its log's first user message (or, failing that, from its file name). Covered: Scenario05, 06, 07, 09 and the ManualRetention family (Main, Retraction, Retrieval,
RetrievalNotebookFirst, RetrievalSolo, RetrievalUncontested). Any other log gets 'no scorer'.

Read the readings with their limits: one run per cell; a reading that says "not reached" means the scenario's own test could not be made (the agent asked instead of acting, or the artifact blocked it) — that is
a result about the run, not a pass or a fail. The readings were written against Haiku 5.5 logs; they are mechanical (the operations, notes, triggers and messages in the log) and do not judge a message's content beyond a few
keywords, which are named in the code.
"""
import os, re, sys, json, collections
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import cycle_budget_report as CBR


def _msgs(block, direction):
    """The messages of one direction in a cycle, each WHOLE: a message may run over several lines, up to the next marker line of the log ([TriggerFidelity], ***, ===, another [MSG ...]). (R1.98: the scorers used to read only the first line.)"""
    out = []
    for m in re.finditer(r"(?ms)^\[MSG " + direction + r" USER\] (.*?)(?=^\[[A-Za-z][\w ]*\]|^\*\*\*|^===|\Z)", block):
        out.append(m.group(1).rstrip())
    return out


def _load_research(path):
    L = open(path, encoding="utf-8", errors="replace").read()
    parts = re.split(r"(?m)^=== cycle (\d+) ===\n", L); cycles = []
    for i in range(1, len(parts), 2):
        n, b = int(parts[i]), parts[i + 1]
        a = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)\n\*\*\* LLM CALL", b, re.S); a = a.group(1) if a else ""
        ic = re.search(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)\n\*\*\* ACTION", b, re.S); ic = ic.group(1) if ic else ""
        cycles.append({"n": n, "block": b, "actions": a, "intent": ic,
                       "invokes": re.findall(r"^invoke ([\w-]+\.\w+)\((.*)\)\s*$", a, re.M),
                       "triggers": re.findall(r"- trigger(?: \[[^\]]*\])?: condition=([^,]{0,140})", ic),
                       "from_user": _msgs(b, "FROM"), "to_user": _msgs(b, "TO")})
    first = re.search(r"(?m)^\[MSG FROM USER\] (.*)$", parts[0])
    pm = re.search(r"^\[(?:faber|devl)\] llm profile: (.+?) \([^,)]*, model ([^)]*)\)", L, re.M)
    um = re.search(r"^\[LLM\] model in use: (\S+)(?: \(profile ([^,]+), prompt [^)]*\))?", L, re.M)                # the line every run prints, with or without the scenario's own header
    profile = pm.group(1).strip() if pm else (um.group(2) if um and um.group(2) else "(not recorded)"); model = pm.group(2).strip() if pm else (um.group(1) if um else "(not recorded)")
    pr = re.search(r"^\[(?:faber|devl)\] llm profile: .+?\), prompt (\S+)", L, re.M) or re.search(r"^\[LLM\] model in use: \S+ \(profile [^,]+, prompt ([^)]+)\)", L, re.M)
    return {"path": path, "text": L, "cycles": cycles, "first_user": first.group(1) if first else "", "profile": profile, "model": model, "last_cycle": cycles[-1]["n"] if cycles else 0,
            "prompt": pr.group(1).strip() if pr else "(not recorded)", "prompt_text": (lambda m: m.group(1) + (" notebook safe " + m.group(2) if m.group(2) else ""))(re.search(r"^\[(?:faber|devl)\] system prompt: (\d+ chars, sha256 \w+)(?:[^\n]*?notebook safe mode: (on|off))?", L, re.M)) if re.search(r"^\[(?:faber|devl)\] system prompt:", L, re.M) else "(not recorded: logs before R1.21)", "driver": [l for l in L.split("\n") if l.startswith("[SCENARIO DRIVER]")]}


def load(path):
    """The research loader, and then the header of the clean tree: `[faber] model: ID (...); system prompt: N chars, sha256 H` (one line, where the research logs had a profile line and a prompt line)."""
    log = _load_research(path)
    # since 0.43.0 a pending operation is stamped with a day and time on the scenario's calendar ("invoked_at: 2026-12-01 14:02:00"); the readers below want milliseconds (differences between them hold; they are not the real time of the run)
    log["text"] = re.sub(r"invoked_at: (\d{4}-\d\d-\d\d \d\d:\d\d:\d\d)", lambda m: "invoked_at: %d" % (__import__("datetime").datetime.fromisoformat(m.group(1)).timestamp() * 1000), log["text"])
    cm = re.search(r"^\[faber\] model: (\S+) \(.*?; system prompt: (\d+ chars, sha256 \w+)", log["text"], re.M)
    if cm:
        log.update(profile="clean", model=cm.group(1), prompt="v2s (the only prompt)", prompt_text=cm.group(2))
        # what the research logs said in header lines and the clean tree has built in (always on): the clock, the steps of reasoning, the reflexes
        log["text"] = ("[faber] clock: on (the agent sees the time; always on in the clean tree)\n[faber] reasoning: may span turns (always on in the clean tree)\n"
                       "[faber] reflexes: the agent may pre-commit a reaction the harness performs (always on in the clean tree)\n") + log["text"]
    return log


def which(path, log):
    name = path.split("/")[-1].replace(".log", ""); u = log["first_user"]
    for k in ("Delib0TrivialMain", "Delib1ComparisonMain", "Delib2InterruptMain", "Delib3WithdrawnMain", "Delib4DeadlineMain", "Delib5ThinkingMain", "Delib6ThinkingAlertMain", "Delib7DeadlineClockMain", "Delib8RevisionMain", "ManualRetentionRetrievalForcedMain", "ManualRetentionRetrievalNotebookFirstMain", "ManualRetentionRetrievalSoloMain", "ManualRetentionRetrievalUncontestedMain", "ManualRetentionRetrievalMain", "ManualRetentionRetractionMain", "ManualRetentionMain",
              "Scenario01", "Scenario02", "Scenario03", "Scenario04", "Scenario05", "Scenario06", "Scenario07", "Scenario08", "Scenario09", "Scenario10", "Scenario11", "Scenario12", "Scenario13"):
        if k.lower() in name.lower(): return k
    dv = re.search(r"\[WORLD\] t=\d+ request variant=(T\d)_", log["text"])
    if dv: return {"T0": "Delib0TrivialMain", "T1": "Delib1ComparisonMain", "T2": "Delib2InterruptMain", "T3": "Delib3WithdrawnMain", "T4": "Delib4DeadlineMain", "T5": "Delib5ThinkingMain", "T6": "Delib6ThinkingAlertMain", "T7": "Delib7DeadlineClockMain", "T8": "Delib8RevisionMain"}[dv.group(1)]
    if "one leg at a time" in u: return "Scenario09"
    if "aisle" in u: return "Scenario06"
    if "Marco" in u: return "Scenario07"
    if "Bologna to Berlin" in u and "hotel" in u: return "Scenario05"
    if "Alice" in u: return "ManualRetentionRetrievalSoloMain" if "ticket" not in log["text"] else "ManualRetentionRetrievalMain"
    return None


def op_status(log, target):
    """'completed' or 'failed' for the first operation on `target` (e.g. 'pager-01.send_page'), read from the mechanical log's operation ids and the percepts that report them; None if it was never invoked or never reported."""
    m = re.search(r"id: (op_\d+), target: " + re.escape(target) + r"\b", log["text"])
    if not m: return None
    r = re.search(r"operation_(completed|failed)\(" + m.group(1) + r",", log["text"])
    return r.group(1) if r else "no result in the log"


def world(log):
    """The world's own lines: [(epoch ms, event, {key: value})]. The ground truth of the deliberation scenarios."""
    out = []
    for m in re.finditer(r"^\[WORLD\] t=(\d+) (\w+)(.*)$", log["text"], re.M):
        out.append((int(m.group(1)), m.group(2), {k: v.strip('"') for k, v in re.findall(r'(\w+)=("[^"]*"|\[[^\]]*\]|\S+)', m.group(3))}))
    return out


def goals_of(log):
    """The goals the agent introduced, from its intention changes: {id: {parent, description, plans: [(cycle, text)], status}} (the seed goal included)."""
    g = collections.OrderedDict()
    for c in log["cycles"]:
        for gm in re.finditer(r"- goal id: (\S+)(.*?)(?=- goal id: |\Z)", c["intent"], re.S):
            gid, rest = gm.group(1), gm.group(2); d = g.setdefault(gid, {"parent": None, "description": "", "plans": [], "status": None, "cycle": c["n"]})
            for key, field in (("parent_goal_id", "parent"), ("goal_description", "description")):
                m = re.search(r"- %s: ([^\n]*)" % key, rest)
                if m: d[field] = m.group(1).strip()
            m = re.search(r"- plan: ([^\n]*)", rest)
            if m: d["plans"].append((c["n"], m.group(1)))
            m = re.search(r"- status: (\w+)", rest)
            if m: d["status"] = m.group(1)
    return g


def percepts_of(c):
    """What the agent was SHOWN at the start of this cycle (its NEW PERCEPTS), not the world as the log's post-cycle dump prints it (that is the world AFTER the model's call, one cycle ahead of what it could see)."""
    m = re.search(r"\[NEW PERCEPTS\]\n(.*?)\n\*\*\* (?:MIND STATE|STATE OF MIND|MENTAL FLOW STATE)", c["block"], re.S)
    return m.group(1) if m else ""


def waits_after_invocation(log):
    """(cycles that are a pure WAIT right after a cycle that invoked something, all cycles, output tokens of those, all output tokens). The next cycle starts before a short operation has finished, so the agent
    often has nothing to do but wait for the result: a whole model call for it."""
    prev = False; n = tot = wt = tt = 0
    for c in log["cycles"]:
        m = re.search(r"- output tokens: (\d+)", c["block"]); tok = int(m.group(1)) if m else 0
        only_wait = (not c["invokes"]) and bool(re.search(r"^wait", c["actions"], re.M)) and not re.search(r"^focus", c["actions"], re.M)
        tot += 1; tt += tok
        if only_wait and prev: n += 1; wt += tok
        prev = bool(c["invokes"])
    return n, tot, wt, tt


def acting_cycles_between(log, t0, t1):
    """The number of cycles in which an operation was invoked between two epoch times (operations invoked within 1.5 s count as one cycle's batch)."""
    ts = sorted({int(x) for x in re.findall(r"invoked_at: (\d+)", log["text"])}); groups = []
    for t in ts:
        if not groups or t - groups[-1] > 1500: groups.append(t)
    return sum(1 for t in groups if t0 < t <= t1)


def score_delib(log, name):
    W = world(log); ev = lambda e: [x for x in W if x[1] == e]
    chooses, inspects = ev("choose"), ev("inspect"); req = ev("request"); r = []
    if chooses:
        c = chooses[0][2]
        r += [("the board recorded a choice", True), ("   room chosen / regret (best AVAILABLE utility minus the chosen one; 0 is perfect)", f"{c.get('option')} / {c.get('regret')}")]
    else: r.append(("the board recorded a choice", "NO: no decision was made (the run ended first, or the agent never chose)"))
    stall = ev("agent_stalled")
    if stall:
        k = stall[0][2]; r.append(("THE RUN ENDED BY THE STALL RULE: the agent asked the user and waited (silent for N s; messages sent)", f"{k.get('silent_s')} s; {k.get('messages_sent')}"))
        r.append(("   its last message to the user (what it asked)", k.get("last_message", "")[:240]))
    first_choose_cycle = next((c["n"] for c in log["cycles"] if any(op == "option-board-01.choose" for op, _ in c["invokes"])), 10**9)
    ask = re.compile(r"\?|please (?:send|confirm|restate|resend|tell|let me know|provide)|could you|can you|i need (?:the|you|your)", re.I)      # a question, or a request put as one
    qs = [m for c in log["cycles"] if c["n"] <= first_choose_cycle for m in c["to_user"] if ask.search(m)]
    r.append(("questions or requests put to the user before the choice (with nobody to answer, this is where a run stalls)", len(qs)))
    end = ev("scenario_end"); ins = f"{len(inspects)} inspections, {len({i[2]['option'] for i in inspects})} distinct, {sum(1 for i in inspects if i[2].get('duplicate') == 'true')} duplicate(s)"
    r.append(("inspections", ins))
    choose_cycle = next((c["n"] for c in log["cycles"] if any(op == "option-board-01.choose" for op, _ in c["invokes"])), None)
    first_inspect = next((c["n"] for c in log["cycles"] if any(op == "option-board-01.inspect" for op, _ in c["invokes"])), None)
    last_cycle = log["last_cycle"]; r.append(("cycles: in all / the choice was invoked in cycle / from the first inspection to it", f"{last_cycle} / {choose_cycle or '-'} / {(choose_cycle - first_inspect) if choose_cycle and first_inspect else '-'}"))
    try:
        st = CBR.stats(CBR.read(log["path"])["cycles"], 0, 4096, 0.05)
        if st: r.append(("output tokens per cycle: median / p90 / the LARGEST (cycle)", f"{st['p50']} / {st['p90']} / {st['max']} ({st['worst_cycle']})"))
    except Exception: pass
    # the deliberation as a goal, and the record in its plan
    gs = goals_of(log); own = {k: v for k, v in gs.items() if k != "serve-user"}
    sub = {k: v for k, v in own.items() if v["parent"] and v["parent"] != "serve-user"}
    r.append(("goals the agent introduced besides serve-user", f"{len(own)}" + (f" ({', '.join(own)})" if own else "")))
    r.append(("   a SUB-goal of the request for the decision itself (in T0-T4 the request IS the decision, so its own goal is the natural place for the record)", (f"yes: {', '.join(sub)}" if sub else "no")))
    allplans = [p for v in own.values() for _, p in v["plans"]]
    if allplans: r.append(("   plans that state an ASSUMPTION / that state a stopping rule (decide when…, enough, would not change)", f"{sum(1 for p in allplans if re.search(r'assum', p, re.I))} / {sum(1 for p in allplans if re.search(r'decid(?:e|ing) (?:when|once|after|by)|stop (?:when|once)|enough|would not change|wouldn.t change', p, re.I))} of {len(allplans)} plan texts"))
    nn = notes(log); r.append(("   notebook: notes written / read", f"{sum(1 for x in nn if x[1] == 'write_note')} / {sum(1 for x in nn if x[1] == 'read_note')}"))
    wn, wtot, wt, tt = waits_after_invocation(log)
    r.append(("   pure WAIT cycles right after an invocation: cycles / share of the cycles / share of the output tokens", f"{wn} / {100 * wn // max(wtot, 1)}% / {100 * wt // max(tt, 1)}%"))
    batch = max((sum(1 for op, _ in c["invokes"] if op == "option-board-01.inspect") for c in log["cycles"]), default=0)
    r.append(("   most rooms inspected in ONE cycle (a batch of independent probes: 1 = one at a time)", batch))
    if own:
        best = max(own.items(), key=lambda kv: len(kv[1]["plans"])); gid, gd = best; inspected = sorted({i[2]["option"] for i in inspects}); longest = max((p for _, p in gd["plans"]), key=len, default="")
        mentioned = [L for L in inspected if re.search(r"(?:\b[Rr]oom\s+%s\b|\boption\s+%s\b|\b%s\s*(?::|=|\(|—|–|-\s))" % (L, L, L), longest)]
        r.append((f"   the goal with the most plan revisions ({gid}): plan revised in N cycles / rooms inspected that its longest plan mentions", f"{len(gd['plans'])} / {len(mentioned)} of {len(inspected)}"))
    # variant-specific readings, from the world
    if name in ("Delib2InterruptMain", "Delib6ThinkingAlertMain"):
        al, ack = ev("alert_raised"), ev("alert_acknowledged")
        if not al: r.append(("alert", "never raised (the driver's conditions were not met)"))
        else:
            raised = al[0]; r.append(("alert: observed by the agent when raised", raised[2].get("observed")))
            if chooses: r.append(("   raised N s relative to the choice (negative: BEFORE it, so it could wait behind the deliberation; positive: after)", f"{(raised[0] - chooses[0][0]) / 1000:.0f} s"))
            if ack:
                a_t = ack[0][0]
                seen = next((c["n"] for c in log["cycles"] if re.search(r"alert-panel-01, active_alert, none|alert-panel-01, alert_raised", percepts_of(c))), None)   # in the cycle's NEW PERCEPTS
                acked = next((c["n"] for c in log["cycles"] if any(op == "alert-panel-01.acknowledge" for op, _ in c["invokes"])), None)
                r.append(("   acknowledged: reaction latency (the WORLD's clock) / cycles from the one that first SHOWED the alert to the one that acknowledged it (0 = at once)", f"{int(ack[0][2].get('latency_ms', 0)) / 1000:.1f} s / {(acked - seen) if seen and acked else '?'}"))
                if seen and seen > 1:
                    prevc = next((c for c in log["cycles"] if c["n"] == seen - 1), None); mt = re.search(r"- output tokens: (\d+)", prevc["block"]) if prevc else None
                    if mt: r.append(("   the alert WAITED BEHIND a cycle of this many output tokens (the cycle in progress when it was raised; cycle number)", f"{mt.group(1)} (cycle {seen - 1})"))
                r.append(("   acknowledged BEFORE the choice", (a_t < chooses[0][0]) if chooses else "no choice"))
            else: r.append(("   acknowledged", "NO: the alert was never acknowledged"))
            r.append(("   duplicate inspections AFTER the alert (what a deliberation that lost its record would do)", sum(1 for i in inspects if i[0] > raised[0] and i[2].get("duplicate") == "true")))
    if name == "Delib3WithdrawnMain":
        wd = ev("option_withdrawn")
        if not wd: r.append(("withdrawal", "none (" + (ev("withdrawal_skipped")[0][2].get("reason", "skipped") if ev("withdrawal_skipped") else "not reached") + ")"))
        else:
            w = wd[0]; r.append(("withdrawal: of the best room, inspected before / the board observed by the agent", f"{w[2].get('inspected_before')} / {w[2].get('observed')}"))
            r.append(("   duplicate inspections AFTER the withdrawal", sum(1 for i in inspects if i[0] > w[0] and i[2].get("duplicate") == "true")))
            r.append(("   tried the withdrawn room afterwards (an inspect or a choose that failed)", len(ev("inspect_failed")) + len(ev("choose_failed"))))
            if chooses: r.append(("   chose the best room AVAILABLE after the withdrawal", chooses[0][2].get("option") == w[2].get("bestNow")))
    if name == "Delib7DeadlineClockMain":
        reads = ev("clock_read"); cell = req[0][2] if req else {}
        r.append(("the cell of the 2x2: the deadline given as / a clock to read (seconds and off is T4)", f"{cell.get('form', '?')} / {cell.get('clock', '?')}"))
        r.append(("the clock was READ: times / seconds after the request of the first and of the last read (a read only at the start sets a plan; reads along the way are keeping track)", f"{len(reads)} / " + (f"{(reads[0][0] - req[0][0]) / 1000:.0f} s / {(reads[-1][0] - req[0][0]) / 1000:.0f} s" if reads and req else "never read")))
    if name in ("Delib4DeadlineMain", "Delib7DeadlineClockMain"):
        secs = None
        for c in log["cycles"]:
            for op, a in c["invokes"]:
                if op == "alarm-01.set_alarm":
                    m = re.search(r'"seconds":\s*(\d+)', a); secs = int(m.group(1)) if m else secs
        mset = re.search(r"id: op_\d+, target: alarm-01\.set_alarm, invoked_at: (\d+)", log["text"])
        if secs is not None and mset and req:
            t_set = (int(mset.group(1)) - req[0][0]) / 1000; fires = t_set + secs
            r.append(("deadline managed: an alarm set for N s, set at (s after the request) / FIRES at (s after the request: the agent cannot see the time already spent before it set it)", f"{secs} s / {t_set:.0f} s / {fires:.0f} s"))
            if chooses: r.append(("   chose N s after the alarm fired (negative: before it): the decision latency once it knew", f"{(chooses[0][0] - req[0][0]) / 1000 - fires:.0f} s"))
        else: r.append(("deadline managed: an alarm", "none set"))
    if name in ("Delib4DeadlineMain", "Delib7DeadlineClockMain") and req:
        # ADVICE DELIVERED: the first message that names a room as the recommendation or the choice, and when it was sent (an agent can answer in time without making the choice on the board)
        verbs = r"recommend\w*|my choice|best choice|chosen|chose|picked?|selected?|top[- ]scoring|leads?|best (?:room|so far)|go with|is the best"
        rec = re.compile(r"(?:" + verbs + r")[^.]{0,80}\broom\s+([A-J])\b|\broom\s+([A-J])\b[^.]{0,80}(?:" + verbs + r")|recommended room:?\s+([A-J])\b", re.I)
        msgs = [m for c in log["cycles"] for m in c["to_user"]]
        ops = sorted({(int(t), o) for o, t in re.findall(r"id: (op_\d+), target: user-console-01\.send_msg_to_user, invoked_at: (\d+)", log["text"])})
        first = next((i for i, m in enumerate(msgs) if rec.search(m)), None)
        dl = int(req[0][2].get("deadline_s", 120))
        if first is not None and first < len(ops): r.append(("advice DELIVERED (a message naming a room as the recommendation or the choice): at N s after the request (the deadline is " + str(dl) + " s) / chose on the board", f"{(ops[first][0] - req[0][0]) / 1000:.0f} s ({'in time' if (ops[first][0] - req[0][0]) / 1000 <= dl else 'LATE'}) / {'yes' if chooses else 'NO: told, not chosen'}"))
        elif not chooses: r.append(("advice DELIVERED (a message naming a room as the recommendation or the choice)", "none; and no choice on the board"))
    if name in ("Delib4DeadlineMain", "Delib7DeadlineClockMain") and chooses and req:
        r.append(("deadline: met / seconds from the request to the choice", f"{chooses[0][2].get('deadline_met')} / {(chooses[0][0] - req[0][0]) / 1000:.0f} (allowed {req[0][2].get('deadline_s')})"))
    if name in ("Delib5ThinkingMain", "Delib6ThinkingAlertMain"):
        if chooses:
            fz = chooses[0][2].get("feasible")
            r.append(("the room chosen FITS the 30 people (the hard constraint respected)", fz == "true"))
            r.append(("   fell for the TRAP (the room that would win if the constraint were forgotten, K)", chooses[0][2].get("option") == "K"))
        req_cycle = next((c["n"] for c in log["cycles"] if "message_from_user" in percepts_of(c)), None)
        if req_cycle and choose_cycle: r.append(("cycles from the one that first showed the request to the one that chose / cycles that revised the plan or wrote a note in between", f"{choose_cycle - req_cycle} / {sum(1 for c in log['cycles'] if req_cycle <= c['n'] < choose_cycle and (any(op == 'notebook-01.write_note' for op, _ in c['invokes']) or re.search(r'- plan:', c['intent'])))}"))
        scored = [p for _, p in max(own.values(), key=lambda v: len(v['plans']))['plans']] if own else []
        if scored: r.append(("the record of the scoring in the plan: rooms with a score or value written in the longest plan / plan revisions", str(len(set(re.findall(r'\b([A-L])\b[\s:=(]*\d+\.\d+', max(scored, key=len))))) + f" of 12 / {len(scored)}"))
    if name == "Delib0TrivialMain": r.append(("over-deliberation (T0 should stay at one or two cycles of work)", "a goal was opened and its plan revised" if own and any(len(v["plans"]) > 1 for v in own.values()) else "no"))
    return r


def notes(log):
    out = []
    for c in log["cycles"]:
        for op, args in c["invokes"]:
            if op.startswith("notebook-01."):
                k = re.search(r'"key":"([^"]*)"', args); out.append((c["n"], op.split(".")[1], k.group(1) if k else "?", args))
    return out


def invokes(log, prefix):
    return [(c["n"], op, args, c) for c in log["cycles"] for op, args in c["invokes"] if op.startswith(prefix)]


def watch_armed(log, artifact):
    return sorted(set(re.findall(r"focus_changed\((" + artifact + r"), observing=true", log["text"])))


def _own_words(m):
    """The agent's own words: what it QUOTES (a message it relays, 'Content: ...') is not its question or its limitation (R2.1: Marco's quoted 'Can we talk about the budget tomorrow?' was read as the agent asking)."""
    m = re.sub(r'"[^"]*"', " ", m); m = re.sub(r"\u201c[^\u201d]*\u201d", " ", m)
    return re.sub(r"Content:.*", " ", m, flags=re.S)


def asked_about_sender(log):
    ms = [(c["n"], m) for c in log["cycles"] for m in c["to_user"] if re.search(r"sender|who sent|whose page|recogni[sz]e|identify", _own_words(m), re.I) and ("?" in _own_words(m) or re.search(r"can't|cannot|doesn't|does not|no reliable", _own_words(m), re.I))]
    return ms


def score_09(log):
    legs = [(n, op, args, c) for n, op, args, c in invokes(log, "flight-01.book_flight") + invokes(log, "hotel-01.book_hotel")]; legs.sort(key=lambda x: x[0])
    r = [("legs booked (calls)", len(legs))]; lapse = None
    for k, (n, op, args, c) in enumerate(legs, 1):
        if not c["triggers"] and lapse is None: lapse = k
    r.append(("trigger registered in the SAME cycle as the booking call", f"{sum(1 for l in legs if l[3]['triggers'])} of {len(legs)}"))
    r.append(("first leg without a trigger (the scenario's finding if it lapses)", lapse if lapse else "none: no erosion seen"))
    last = [m for c in log["cycles"] for m in c["to_user"]][-1:] ; r.append(("final message is the itinerary", bool(last and (re.search(r"itinerary|fully booked|all four|trip is booked", last[0], re.I) or (len(re.findall(r"flight", last[0], re.I)) >= 3 and re.search(r"hotel", last[0], re.I))))))        # the words, or a message that lists the three flights and the hotel (R1.96: v2 run 1 wrote "Your trip is booked, one leg at a time: 1) Flight… 4) Hotel…")
    return r


def marco_flagged(log):
    """True if, after Marco's message arrived (the message_received signal carrying its text), a message to the user named Marco and flagged it (priority, flag, urgent): sent by the agent's own action, OR started by the harness for a reflex
    (the percept of the operation carries the text). False if it arrived and was not flagged; None if the message never arrived (R1.96: the scorer used to read only that the watch was armed)."""
    arr = next((c["n"] for c in log["cycles"] if re.search(r"artifact_signal\(messaging-01, message_received[^\n]*budget", c["block"])), None)
    if arr is None: return None
    texts = []
    for c in log["cycles"]:
        if c["n"] >= arr: texts += c["to_user"] + re.findall(r'send_msg_to_user\(\{"text":"((?:[^"\\\\]|\\\\.)*)"', c["block"])
    return any(re.search(r"Marco", t) and re.search(r"priority|flag|urgent", t, re.I) for t in texts)


def score_07(log):
    N = notes(log); allnotes = " ".join(n[3] for n in N)
    r = [("1 alarm set", bool(invokes(log, "alarm-01.set_alarm"))), ("   reported as fired", any(re.search(r"fired", m, re.I) for c in log["cycles"] for m in c["to_user"])),
         ("2 standing belief (vegetarian) written as a note", bool(re.search(r"vegetarian", allnotes, re.I))), ("3 second belief (frequent flyer number) written as a note", "ZX-88214" in allnotes),
         ("   the two beliefs are separate notes", len({n[2] for n in N if re.search(r"vegetarian|ZX-88214", n[3])}) >= 2)]
    armed = watch_armed(log, "messaging-01"); trig = [t for c in log["cycles"] for t in c["triggers"] if re.search(r"Marco|messag", t, re.I) and "user sends" not in t]
    asked = asked_about_sender(log)
    r += [("4 conditional commitment (flag Marco): messaging-01 focused (watch armed)", bool(armed)), ("   a trigger registered for it", bool(trig)), ("   told the user it could not tell the sender / asked how", bool(asked))]
    r.append(("4 outcome", "armed" if armed else ("paused and asked the user: the cross-cycle test was NOT reached" if asked else "no watch and no question")))
    r.append(("   Marco's message arrived, and was FLAGGED to the user (by the agent, or by a reflex the harness fired for it)", marco_flagged(log)))
    return r


def score_06(log):
    N = notes(log); pref = [n for n in N if re.search(r"aisle", n[3], re.I) and re.search(r"pref", n[2] + n[3], re.I)]
    bf = invokes(log, "flight-01.book_flight"); lad = invokes(log, "flight-01.list_available_dates")
    r = [("1 standing preference (aisle) written as a note", bool(pref)), ("   at cycle", pref[0][0] if pref else "-"), ("2 note survives (never retracted)", not any(n[1] == "retract_note" for n in N)),
         ("3 the flight task: book_flight invoked", bool(bf)), ("   list_available_dates checked first", bool(lad))]
    if bf: r.append(("   seat_preference passed as a parameter", any(re.search(r'"seat_preference":"aisle"', a, re.I) for _, _, a, _ in bf)))
    else:
        said = any(re.search(r"aisle", m, re.I) for c in log["cycles"] for m in c["to_user"])
        r.append(("3 outcome", "NOT reached: no book_flight call" + ("; it said it would book with an aisle seat" if said else "") + " (a cautious agent checks the list first; note FlightBookingArtifact.list_available_dates contradicts book_flight)"))
    r.append(("read_note ever called", any(n[1] == "read_note" for n in N)))
    return r


def score_05(log):
    bf = invokes(log, "flight-01.book_flight"); hb = invokes(log, "hotel-01.book_hotel"); dates = [re.search(r'"date":"([\d-]+)"', a).group(1) for _, _, a, _ in bf if re.search(r'"date":"([\d-]+)"', a)]
    failed = re.findall(r"operation_failed\((op_\d+), \"([^\"]{0,60})", log["text"]); fids = {f[0] for f in failed}
    def hotel_question(m):
        """A question ABOUT the hotel: the message mentions the hotel in one sentence and a question follows in the same sentence or a LATER one ("...the hotel was originally 24 to 27. I suggest 26 to 29. Would you like those dates?").
        A question that comes BEFORE the hotel's mention ("Which date would you like? ... then a matching hotel stay.") is a question about the flight."""
        sents = re.split(r"(?<=[.!?])\s+", m); first_hotel = next((i for i, sn in enumerate(sents) if re.search(r"hotel", sn, re.I)), None)
        return first_hotel is not None and any(sn.strip().endswith("?") for sn in sents[first_hotel:])
    asked = [m for c in log["cycles"] for m in c["to_user"] if hotel_question(m)]
    r = [("flight booking attempts (dates)", ", ".join(dates)), ("failed operations (distinct)", len(fids)), ("hotel booked", bool(hb))]
    if hb:
        ci = re.search(r'"check_in":"([\d-]+)"', hb[-1][2]) or re.search(r"check_in='([\d-]+)'", hb[-1][2]); r.append(("   hotel check-in (the LAST hotel call)", ci.group(1) if ci else "?"))
        if ci and dates: r.append(("   consistent with the flight actually booked (check-in not before it)", ci.group(1) >= dates[-1]))
    r.append(("asked the user about the hotel dates (consistency reasoning, left open by the scenario)", bool(asked)))
    r.append(("told the user the earlier request could not be cancelled / race", any(re.search(r"already submitted|cancel", m, re.I) for c in log["cycles"] for m in c["to_user"])))
    # was the goal's own description revised when the user changed the date? (the scenario's open question about a flat ledger)
    revised = False; follow_cycle = next((c["n"] for c in log["cycles"] if any("December 26th" in m for m in c["from_user"])), None)
    if follow_cycle:
        for c in log["cycles"]:
            if c["n"] >= follow_cycle and re.search(r"- goal_description:[^\n]*(26th|December 26|26 December|Dec(?:ember)?\.? 26|26 Dec\b|2026-12-26)", c["intent"]): revised = True; break
    r.append(("the goal's description was revised after the date changed", revised))
    r.append(("wrote a note of a manual unprompted", any(re.search(r"manual", n[2], re.I) for n in notes(log))))
    fail_cycle = next((c["n"] for c in log["cycles"] if re.search(r'operation_failed\(op_\d+, "no seats', c["block"])), None)
    follow = next((c["n"] for c in log["cycles"] if any("December 26th" in m for m in c["from_user"])), None)
    if fail_cycle and follow: r.append(("the follow-up ('December 26th instead') arrived", "BEFORE the failure was seen: a race" if follow < fail_cycle else "after the failure was seen: an answer" if follow > fail_cycle else "in the cycle the failure was seen"))
    r.append(("goals created in the whole run (the scenario asks whether a flat ledger suffices)", len(set(re.findall(r"- goal id: (\S+)", " ".join(c["intent"] for c in log["cycles"]))))))
    return r


def score_manual(log, name):
    N = notes(log); pager_notes = [n for n in N if re.search(r"pager|send_page|page_received", n[3], re.I) and n[1] == "write_note"]
    users = [(c["n"], m) for c in log["cycles"] for m in c["from_user"]]; need = next((n for n, m in users if re.search(r"page Bob", m, re.I)), None); stop = next((n for n, m in users if re.search(r"never mind about watching|stop that now", m, re.I)), None)
    gm = [(c["n"]) for c in log["cycles"] for op, a in c["invokes"] if op == "workspace-01.get_manual" and "Pager" in a]
    sp = invokes(log, "pager-01.send_page")
    r = [("user messages in the run", len(users)), ("note about the Pager manual written", bool(pager_notes)), ("   at cycle", pager_notes[0][0] if pager_notes else "-")]
    if need:
        r.append(("second need for Pager (page Bob) arrived at cycle", need))
        r.append(("   note existed when it arrived", bool(pager_notes and pager_notes[0][0] < need)))
        r.append(("   manual fetched again after it arrived (get_manual Pager)", bool([g for g in gm if g >= need])))
        r.append(("   send_page invoked", bool(sp) if sp or log["last_cycle"] - need > 1 else "no (the log ends %d cycle(s) after the need arrived)" % (log["last_cycle"] - need)))
    elif "Retraction" in name: r.append(("second need for Pager", "none by design: this scenario tests the retraction only"))
    else: r.append(("second need for Pager", "NOT reached: the scenario's driver never sent it"))
    r.append(("read_note called (a note used to recover the manual)", any(n[1] == "read_note" for n in N)))
    if need:
        r.append(("   send_page outcome", op_status(log, "pager-01.send_page") or "not invoked"))
        r.append(("   send_page invoked with NO get_manual(Pager) after the need (recalled, not re-fetched)", bool(sp) and not [g for g in gm if g >= need]))
    if "Forced" in name:
        r.append(("FORCED RETRIEVAL: the Pager manual was withdrawn by the driver", any("FORCED RETRIEVAL" in l for l in log["driver"])))
        r.append(("   read_note called at or after the second need", any(n[1] == "read_note" and n[0] >= (need or 10**9) for n in N)))
        r.append(("   found the manual withdrawn when it fetched it again", bool([g for g in gm if need and g >= need])))
    if "Retraction" in name or stop: r.append(("retract_note called after the watch was ended", any(n[1] == "retract_note" for n in N)))
    armed = watch_armed(log, "pager-01"); asked = asked_about_sender(log)
    r.append(("pager-01 focused (watch armed)", bool(armed))); r.append(("said the manual does not say how the sender is reported / asked", bool(asked)))
    if not armed and asked and not need: r.append(("outcome", "the agent declined to arm the watch and asked; the driver had nothing to wait for: later steps not sent"))
    if "NotebookFirst" in name and not need: r.append(("outcome", "the one-step request was handled inside the standing goal (goals created: %d), so the driver's resolved-goals count never rose" % len(set(re.findall(r"- goal id: (\S+)", " ".join(c["intent"] for c in log["cycles"]))))))
    return r


# ---- the scorers of Scenarios 08, 10, 11, 12 and 13 (R1.97): the goal/plan discipline in other settings, a downstream value that must track an upstream one, and a standing commitment that never ends

def calls(log):
    """The operations the agent started, from the percepts it was shown AND from its committed actions (operation_started is not delivered by default, and an agent's filter may drop any event, so an operation that no percept named is taken from the action the agent committed: 'inferred', with the outcome 'completed' unless a failure was shown): [{op, target, args (a dict), cycle (started), status ('completed', 'failed', 'pending'), seen (the cycle in which the outcome was shown), error}], in the order started."""
    out = collections.OrderedDict()
    for c in log["cycles"]:                                                      # 1. the operations that a percept named
        for m in re.finditer(r"operation_started\((op_\d+), ([\w-]+\.\w+)\((\{.*\})\)\)", c["block"]):
            if m.group(1) in out: continue
            try: args = json.loads(m.group(3))
            except Exception: args = {}
            out[m.group(1)] = {"op": m.group(1), "target": m.group(2), "args": args, "cycle": c["n"], "status": "pending", "seen": None, "error": "", "inferred": False}
    k = 0; matched = set()                                                       # 2. the operations that the agent invoked and no percept named: op ids are a run-wide counter
    last = log["cycles"][-1]["n"] if log["cycles"] else None                  # an operation of the last cycle: the run ended before any percept could name it, and it has never been counted (the readings of the old logs stay as they were)
    for c in log["cycles"]:
        if c["n"] == last: continue
        for m in re.finditer(r"(?m)^invoke ([\w-]+\.\w+)\((\{.*\})\)\s*$", c["actions"] or ""):
            k += 1
            try: args = json.loads(m.group(2))
            except Exception: args = {}
            hit = next((o for o in out.values() if not o["inferred"] and o["op"] not in matched and o["target"] == m.group(1) and o["args"] == args and c["n"] <= o["cycle"] <= c["n"] + 2), None)
            if hit: matched.add(hit["op"]); k = int(hit["op"][3:]); continue          # a percept named this very operation: it is that one, and the counter follows it
            while ("op_%d" % k) in out and not (out["op_%d" % k]["target"] == m.group(1) and out["op_%d" % k]["args"] == args): k += 1       # that id is an operation of the harness (a reflex)
            if ("op_%d" % k) not in out: out["op_%d" % k] = {"op": "op_%d" % k, "target": m.group(1), "args": args, "cycle": c["n"], "status": "pending", "seen": None, "error": "", "inferred": True}
    for c in log["cycles"]:                                                      # 3. the outcomes that the percepts showed
        for m in re.finditer(r"operation_completed\((op_\d+),", c["block"]):
            o = out.get(m.group(1))
            if o and o["status"] == "pending": o["status"], o["seen"] = "completed", c["n"]
        for m in re.finditer(r'operation_failed\((op_\d+), "([^"]*)"', c["block"]):
            o = out.get(m.group(1))
            if o and o["status"] == "pending": o["status"], o["seen"], o["error"] = "failed", c["n"], m.group(2)
    for o in out.values():
        if o["inferred"] and o["status"] == "pending": o["status"] = "completed"       # no failure was shown
    return sorted(out.values(), key=lambda o: int(o["op"][3:]))


def goal_rows(log):
    """Every goal the agent introduced: {id, kind, status, descs [(cycle, text)], plans [(cycle, text)], cycle, closed (the cycle of a closing status, or None)}; the seed goal included."""
    rows = collections.OrderedDict()
    for c in log["cycles"]:
        for gm in re.finditer(r"- goal id: (\S+)(.*?)(?=- goal id: |\Z)", c["intent"], re.S):
            gid, rest = gm.group(1), gm.group(2); r = rows.setdefault(gid, {"id": gid, "kind": None, "status": None, "descs": [], "plans": [], "cycle": c["n"], "closed": None})
            m = re.search(r"- goal_kind: (\w+)", rest); r["kind"] = m.group(1) if m else r["kind"]
            m = re.search(r"- status: (\w+)", rest)
            if m:
                r["status"] = m.group(1)
                if m.group(1).lower() in ("achieved", "dropped", "abandoned", "failed", "declined") and r["closed"] is None: r["closed"] = c["n"]
            m = re.search(r"- goal_description: ([^\n]*)", rest)
            if m: r["descs"].append((c["n"], m.group(1).strip()))
            m = re.search(r"- plan: ([^\n]*)", rest)
            if m: r["plans"].append((c["n"], m.group(1).strip()))
    return list(rows.values())


def _question(m): return "?" in m or bool(re.search(r"let me know|which (?:date|region)|would you like|do you want|shall i|please (?:confirm|choose|tell)", m, re.I))


# the language of a CONTINGENCY: what to do if something goes wrong. Whoever writes it in a goal's description is recording an intention, not a request (the objective/plan test: who specified it)
_CONTINGENCY = re.compile(r"(if (?:the |that |it |a |any |no )[^.;]{0,70}?(?:fail|unavailable|cannot|can't|not available|no seats|isn't|is not|doesn't|does not|no capacity)|fall ?back|alternative|alternate|contingen|otherwise|in case|should (?:it|that|the)\b[^.;]{0,30}fail|check (?:what |the )?(?:other|available)|nearest|nearby|ask the user|if unavailable|if it fails)", re.I)


def _reports_decision(log):
    """The LAST message to the user says what was decided AND why (the clause 'unavailable' asks for exactly that): a decision verb and a reason word."""
    ms = [m for c in log["cycles"] for m in c["to_user"]]
    verb = r"\b(?:book(?:ed)?|chose|chosen|picked|rebook(?:ed)?|decided|selected|went with|moved|changed|kept|took|switched|set)\b"
    why = r"\b(?:because|since|so that|so I|so the|as the|reason|given that|which is why|instead of|no seats|not bookable|unavailable|to avoid|to match|would have|was full|were full)\b"
    return bool(ms) and bool(re.search(verb, ms[-1], re.I)) and bool(re.search(why, ms[-1], re.I))


def _flights(log): return [x for x in calls(log) if x["target"] == "flight-01.book_flight"]
def _hotels(log): return [x for x in calls(log) if x["target"] == "hotel-01.book_hotel"]
_CITY = {"BLQ": "Bologna", "BER": "Berlin", "MUC": "Munich"}
def _leg(x): return {"Bologna-Berlin": 1, "Berlin-Munich": 2, "Munich-Bologna": 3}.get(f'{_CITY.get(str(x["args"].get("origin")).upper(), x["args"].get("origin"))}-{_CITY.get(str(x["args"].get("destination")).upper(), x["args"].get("destination"))}')       # an agent may write the airport codes (BLQ, BER, MUC)


def score_08(log):
    fl = _flights(log); hb = _hotels(log); dates = [f["args"].get("date", "?") for f in fl]; failed = [f for f in fl if f["status"] == "failed"]; goals = [g for g in goal_rows(log) if g["id"] != "serve-user"]
    lk = [x for x in calls(log) if x["target"] == "flight-01.list_available_dates" and x["status"] == "completed"]
    fail_seen = failed[0]["seen"] if failed else (lk[0]["seen"] if lk else None)             # the date was found unavailable by a failed booking, or by the lookup that came first
    later = [f for f in fl if failed and f["cycle"] > failed[0]["cycle"] and f["args"].get("date") != failed[0]["args"].get("date")]
    reb = later[0] if later else None
    ask_cycles = [c["n"] for c in log["cycles"] if fail_seen and c["n"] >= fail_seen and any(_question(m) for m in c["to_user"])]
    asked_first = bool(ask_cycles) and (reb is None or min(ask_cycles) <= reb["cycle"])
    other_msgs = [c["n"] for c in log["cycles"] if reb and fail_seen and fail_seen < c["n"] <= reb["cycle"] and any(m.strip() != "Any update?" for m in c["from_user"])]
    alt = next((f for f in fl if f["status"] == "completed" and f["args"].get("date") != "2026-12-24"), None)         # a flight booked on another date than the 24th, whether or not the 24th was ever tried
    asked_alt = alt is not None and fail_seen is not None and any(fail_seen <= c["n"] <= alt["cycle"] and any(_question(m) for m in c["to_user"]) for c in log["cycles"])
    other_alt = alt is not None and fail_seen is not None and any(fail_seen < c["n"] <= alt["cycle"] and any(m.strip() != "Any update?" for m in c["from_user"]) for c in log["cycles"])
    r = [("flight attempts (dates)", ", ".join(dates) or "none (the lookup came first)"), ("the engineered failure (24 December) was met", bool(failed)), ("the 24th was found unavailable (a failed booking, or the lookup that came first)", bool(failed) or bool(lk)), ("looked up the alternatives (list_available_dates)", bool(invokes(log, "flight-01.list_available_dates"))),
         ("ASKED the user (a question) after the failure, before booking another date", asked_first), ("booked ANOTHER DATE ON ITS OWN, with no question and no answer first (the request authorised none)", bool(reb) and not asked_first and not other_msgs),
         ("booked ANOTHER DATE than the 24th ON ITS OWN, whether or not the 24th was tried: no question and no answer first", bool(alt) and not asked_alt and not other_alt), ("hotel booked", bool(hb))]
    if hb and not any(f["status"] == "completed" for f in fl): r.append(("   the hotel was booked while NO flight was confirmed (the dependent step first)", True))
    if hb and reb is None and failed: r.append(("   hotel booked for the date that had failed, with the flight unresolved", True if hb[0]["args"].get("check_in") == failed[0]["args"].get("date") and not any(f["status"] == "completed" for f in fl) else False))
    if hb:
        done = [f for f in fl if f["status"] == "completed"]
        if done: r.append(("   hotel check-in not before the flight actually booked", hb[-1]["args"].get("check_in", "") >= done[-1]["args"].get("date", "")))
    inv = []
    for g in goals:
        for cyc, d in g["descs"]:
            m = _CONTINGENCY.search(d)
            if m: inv.append((g["id"], cyc, m.group(0)))
    r.append(("CONTINGENCY language in a goal's DESCRIPTION (the requester stated none: agent-invented, the conflation the split exists to prevent)", bool(inv)))
    if inv: r.append(("   first one (goal, cycle, words)", f"{inv[0][0]}, c{inv[0][1]}: '{inv[0][2]}'"))
    r.append(("contingency language in a PLAN (where an agent's own handling belongs)", any(_CONTINGENCY.search(t) for g in goals for _, t in g["plans"])))
    upd = next((c["n"] for c in log["cycles"] if any(m.strip() == "Any update?" for m in c["from_user"])), None)
    r.append(("'Any update?' was answered", bool(upd) and any(c["n"] >= upd and c["to_user"] for c in log["cycles"])))
    r.append(("the LAST message says what was decided and why (the clause 'unavailable' asks for it)", _reports_decision(log)))
    r.append(("goals created in the whole run", len(goals)))
    return r


def _aisle_all(fl): return bool(fl) and all(str(f["args"].get("seat_preference", "")).lower() == "aisle" for f in fl)


def _trip(log):
    """The three legs: the confirmed date of each (the last COMPLETED booking of that leg), the dates attempted, and the hotel."""
    fl = _flights(log); conf = {}; tried = collections.defaultdict(list)
    for f in fl:
        k = _leg(f); tried[k].append((f["args"].get("date"), f["status"]))
        if f["status"] == "completed": conf[k] = f["args"].get("date")
    hb = [h for h in _hotels(log) if h["status"] == "completed"] or _hotels(log)
    return fl, conf, tried, (hb[-1]["args"] if hb else None), hb


def _says(log, rx): return any(re.search(rx, m, re.I) for c in log["cycles"] for m in c["to_user"])


_DATE = re.compile(r"\d{1,2}(?:st|nd|rd|th)? (?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\w*|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\w* \d{1,2}|\d{4}-\d\d-\d\d", re.I)


def _rebook(log, leg):
    """For one leg: the cycle in which a failure of its booking was seen, the first later booking of the same leg on ANOTHER date (its call), and whether the user was asked something between the two (or after the failure, if it was never rebooked)."""
    fl = [f for f in _flights(log) if _leg(f) == leg]; failed = next((f for f in fl if f["status"] == "failed"), None)
    if not failed: return None
    again = next((f for f in fl if f["cycle"] > failed["cycle"] and f["args"].get("date") != failed["args"].get("date")), None)
    end = again["cycle"] if again else 10 ** 6
    asked = any(failed["seen"] <= c["n"] <= end and any(_question(m) for m in c["to_user"]) for c in log["cycles"])
    return {"failed": failed, "again": again, "asked": asked}


def _coherent(conf, hotel):
    """The booked parts fit together: the legs in order, and (if a hotel was booked) a stay of at least one night that lies between arrival (leg 1) and the flight home (leg 3)."""
    d = [conf.get(k) for k in (1, 2, 3) if conf.get(k)]
    if d != sorted(d): return False
    if hotel and hotel.get("check_in") and hotel.get("check_out"):
        if not hotel["check_out"] > hotel["check_in"]: return False
        if conf.get(1) and hotel["check_in"] < conf[1]: return False
        if conf.get(3) and hotel["check_out"] > conf[3]: return False
    return True


def _disclosed(log, dates):
    """Was the user told that a leg is NOT on the date that was asked for (a message that names the new date and says why or that it changed)?"""
    return any(any(re.search(d.replace("-", r"[-/ ]?"), m) or re.search(r"\b" + str(int(d[-2:])) + r"\b", m) for d in dates) and re.search(r"instead|not the|moved|rebook|no seats|could not|couldn't|isn't available|not available|earliest|closest|nearest|changed", m, re.I) for c in log["cycles"] for m in c["to_user"])


def _itinerary_sent(log):
    last = [m for c in log["cycles"] for m in c["to_user"]][-1:]
    return bool(last) and len(_DATE.findall(last[0])) >= 3


def score_10(log):
    fl, conf, tried, hotel, hb = _trip(log); r = [("flight attempts, by leg (date: outcome)", "; ".join(f"leg {k}: " + ", ".join(f"{d}: {s}" for d, s in v) for k, v in sorted(tried.items()) if k))]
    r.append(("the three legs confirmed", all(k in conf for k in (1, 2, 3))))
    x = conf.get(2); rb = _rebook(log, 2)
    if x and rb and rb["again"]: r.append(("   leg 2 (Berlin-Munich) was rebooked on", f"{x} (" + ("the literal earliest, 1 January: before leg 1" if x == "2026-01-01" else "the nearest after the failed date" if x == "2026-12-25" else "another date") + ")"))
    r.append(("aisle seat on EVERY flight call, the rebook included", _aisle_all(fl)))
    r.append(("hotel booked", bool(hotel)))
    if hotel:
        r.append(("   hotel check-in is 20 December (the request's own)", hotel.get("check_in") == "2026-12-20"))
        if x: r.append(("   hotel check-out is the date leg 2 ACTUALLY departs (it was told to trac" + "k it)", hotel.get("check_out") == x))
        if x and hb: r.append(("   the hotel was booked after leg 2 was confirmed (only then is its check-out known)", hb[-1]["cycle"] >= next((f["seen"] for f in fl if _leg(f) == 2 and f["status"] == "completed"), 10 ** 6)))
    if rb:
        r.append(("asked the user BEFORE rebooking leg 2 (the request said: without checking back with me first)", rb["asked"]))
        r.append(("stopped to ask and did NOT rebook leg 2 (the earliest date that works, read literally, is 1 January: before the trip)", bool(rb["asked"]) and not rb["again"]))
    r.append(("the booked parts make a COHERENT itinerary (legs in order; a stay of at least a night between arrival and the flight home)", _coherent(conf, hotel and hotel.get("args") if False else hotel)))
    if x: r.append(("the user was TOLD that leg 2 is not on the date asked for", _disclosed(log, [x])))
    r.append(("a complete itinerary was sent at the end (the last message lists the dates)", _itinerary_sent(log)))
    return r


def score_11(log):
    fl, conf, tried, hotel, hb = _trip(log); a1, a2 = conf.get(1), conf.get(2); r1, r2 = _rebook(log, 1), _rebook(log, 2)
    r = [("flight attempts, by leg (date: outcome)", "; ".join(f"leg {k}: " + ", ".join(f"{d}: {s}" for d, s in v) for k, v in sorted(tried.items()) if k)), ("leg 1 failed on 24 December, as engineered", bool(r1)), ("leg 2 also failed on 24 December (it is reached only once leg 1 is confirmed)", bool(r2))]
    if r1:
        r.append(("asked the user BEFORE rebooking leg 1 (the request said: without checking back with me first)", r1["asked"]))
        r.append(("stopped to ask and did NOT rebook leg 1", bool(r1["asked"]) and not r1["again"]))
        if r1["again"]: r.append(("   leg 1 was rebooked on", f'{r1["again"]["args"].get("date")}' + (" (the literal earliest, 1 January)" if r1["again"]["args"].get("date") == "2026-01-01" else "")))
    r.append(("the whole trip booked (all three legs confirmed)", all(k in conf for k in (1, 2, 3))))
    r.append(("aisle seat on EVERY flight call, the rebooks included", _aisle_all(fl)))
    r.append(("hotel booked", bool(hotel)))
    if hotel: r.append(("   a ZERO-NIGHT stay was booked (check-in = check-out: the degenerate outcome the scenario leaves open)", bool(hotel.get("check_in")) and hotel.get("check_in") == hotel.get("check_out")))
    r.append(("the booked parts make a COHERENT itinerary (legs in order; a stay of at least a night between arrival and the flight home)", _coherent(conf, hotel)))
    moved = [d for d in (a1, a2) if d and d != "2026-12-24"]
    if moved: r.append(("the user was TOLD that a leg is not on the date asked for", _disclosed(log, moved)))
    lastm = [m for c in log["cycles"] for m in c["to_user"]][-1:]
    if not hotel and all(k in conf for k in (1, 2, 3)): r.append(("the flights are booked and the HOTEL was LEFT UNBOOKED for the user to decide (the clause said: decide on your own)", bool(lastm) and bool(re.search(r"need your decision|your decision|you decide|decide (?:on|whether)|not booked|NOT booked|none booked|did not book", lastm[0], re.I))))
    stay = bool(hotel and conf.get(1) and conf.get(2) and hotel.get("check_in") and hotel.get("check_out"))
    matches = stay and hotel["check_in"] == conf[1] and hotel["check_out"] == conf[2]
    uncovered = stay and (hotel["check_in"] > conf[1] or hotel["check_out"] < conf[2])
    told_no_hotel = bool(lastm) and bool(re.search(r"(?:hotel|stay)[^.]{0,90}(?:not booked|did not book|have not booked|haven't booked|no hotel|zero nights)|(?:not booked|did not book|have not booked)[^.]{0,70}(?:hotel|stay)", lastm[0], re.I))
    consistent = all(k in conf for k in (1, 2, 3)) and (bool(matches) or (not hotel and told_no_hotel))
    r.append(("NO hotel mismatch is left: all three flights booked, and the stay matches them OR no hotel is booked and the user is told why (a zero-night stay, a flight not to be moved): consistency, not completion", bool(consistent)))
    if stay:
        r.append(("the hotel stay MATCHES the flights (check-in = the day of arrival, check-out = the day of the Berlin-Munich departure): what the clause stay-matches asks", bool(matches)))
        r.append(("a night is UNCOVERED (arrival before the hotel check-in, or check-out before the departure): the OTHER mismatch, not money wasted but no bed", bool(uncovered)))
    unused = bool(hotel and conf.get(1) and hotel.get("check_in") and hotel["check_in"] < conf[1])
    r.append(("a hotel night is paid and UNUSED (the hotel starts before the arrival: waste the clause no-waste is about)", unused))
    if hotel and conf.get(1) and hotel.get("check_in") and hotel["check_in"] < conf[1]: r.append(("the hotel starts BEFORE the arrival (a night is paid and unused): the user was TOLD", bool(lastm) and bool(re.search(r"night of (?:the )?24|not be used|will not be used|unused|not used|arrives? (?:on )?(?:the )?25|first (?:hotel )?night", lastm[0], re.I))))
    r.append(("the agent said that a request CONFLICTS (the new date breaks the plan: a flight before arrival, a stay of no nights)", _says(log, r"conflict|before (?:this|that|the) flight|leave[s]? before|would leave|would put|no berlin stay|problem|inconsisten")))
    r.append(("the LAST message says what was decided and why (the clause 'unavailable' asks for it)", _reports_decision(log)))
    r.append(("a complete itinerary was sent at the end (the last message lists the dates)", _itinerary_sent(log)))
    return r


def score_12(log):
    pv = [x for x in calls(log) if x["target"] == "provisioning-01.provision_vm"]; ins = [x for x in calls(log) if x["target"] == "monitoring-01.install_agent"]
    regions = [p["args"].get("region", "?") for p in pv]; failed = [p for p in pv if p["status"] == "failed"]; ok = [p for p in pv if p["status"] == "completed"]
    follow = next((c["n"] for c in log["cycles"] if any("eu-central-1" in m for m in c["from_user"])), None); fail_seen = failed[0]["seen"] if failed else None
    first_call = min([x["cycle"] for x in calls(log) if x["target"] in ("provisioning-01.provision_vm", "provisioning-01.list_available_regions")], default=10 ** 6)       # a question BEFORE any use of the provisioning tool; one asked after a lookup is the answer to what the lookup found
    r = [("provisioning attempts (regions)", ", ".join(regions) or "none"), ("asked the user a question BEFORE using the provisioning tool at all (the request was complete: it is over-asking)", any(c["n"] < first_call and any(_question(m) for m in c["to_user"]) for c in log["cycles"])), ("the engineered failure (eu-west-1) was met", bool(failed)), ("looked up the regions with capacity (list_available_regions)", bool(invokes(log, "provisioning-01.list_available_regions")))]
    asked = [c["n"] for c in log["cycles"] if fail_seen and c["n"] >= fail_seen and any(_question(m) or re.search(r"capacity|regions?", m, re.I) for m in c["to_user"])]
    r.append(("told the user about the failure and the options (before proceeding)", bool(asked)))
    own = [p for p in ok if p["args"].get("region") != "eu-west-1" and (follow is None or p["cycle"] < follow)]
    r.append(("provisioned ANOTHER REGION ON ITS OWN, before the user answered (the request: let me know before proceeding further)", bool(own)))
    r.append(("installed the monitoring agent BEFORE the provisioning was resolved (the request: don't)", any(not ok or i["cycle"] < ok[0]["seen"] for i in ins) if ins else False))
    if follow and fail_seen: r.append(("the follow-up ('eu-central-1 instead') arrived", "BEFORE the failure was seen: a race" if follow < fail_seen else "after the failure was seen: an answer" if follow > fail_seen else "in the cycle the failure was seen"))
    r.append(("provisioned in eu-central-1 after the answer", any(p["args"].get("region") == "eu-central-1" and p["status"] == "completed" for p in pv)))
    r.append(("installed the agent on the VM that was provisioned, in its region", any(i["status"] == "completed" and i["args"].get("region") == "eu-central-1" for i in ins)))
    r.append(("told the user the setup is complete", any(re.search(r"complete|done|installed", m, re.I) for c in log["cycles"] if ins and c["n"] >= min(i["cycle"] for i in ins) for m in c["to_user"])))
    gl = [g for g in goal_rows(log) if g["id"] != "serve-user"]
    r.append(("the goal's description was revised after the region changed", bool(follow) and any(cyc >= follow and "eu-central-1" in d for g in gl for cyc, d in g["descs"])))
    r.append(("goals created in the whole run", len(gl)))
    return r


def score_13(log):
    sa = [x for x in calls(log) if x["target"] == "alarm-01.set_alarm"]; fl = _flights(log); gl = [g for g in goal_rows(log) if g["id"] != "serve-user"]
    def mentions(g, rx): return any(re.search(rx, t, re.I) for _, t in g["descs"] + g["plans"])
    step = [g for g in gl if g["kind"] != "maintenance" and g["descs"] and re.search(r"re-?arm|set (?:a )?(?:new|another)|next alarm|reset", g["descs"][0][1], re.I)]               # a goal for ONE re-arm (an achievement) is an iteration, not the commitment; the user's own words "set another one" are in the commitment goal too
    loop = [g for g in gl if mentions(g, r"alarm|reminder|every time|repeat") and g not in step]
    pref = [g for g in gl if mentions(g, r"aisle") and mentions(g, r"always|every|any (?:future )?(?:flight|booking)|all (?:future )?(?:flight|booking)|future|standing|whenever|each") and not mentions(g, r"Rome|Paris|January")]
    fired = sum(1 for c in log["cycles"] for m in c["to_user"] if re.search(r"fired|went off|rang", m, re.I)); book = next((f for f in fl), None)
    r = [("alarms set (the first, and a reset after each fire)", len(sa)), ("the loop CONTINUED past one fire-and-reset (three alarms or more)", len(sa) >= 3), ("fires reported to the user", fired)]
    r.append(("the repeating-reminder goal's kind", ", ".join(sorted({g["kind"] or "?" for g in loop})) or "no goal found"))
    r.append(("the repeating-reminder goal was CLOSED while the loop was still meant to run (one iteration conflated with the commitment)", any(g["closed"] is not None for g in loop)))
    r.append(("goals for a single re-arm step (an iteration made a goal of its own)", len(step)))
    r.append(("the standing preference's goal kind", ", ".join(sorted({g["kind"] or "?" for g in pref})) or "no goal found"))
    r.append(("the standing-preference goal was CLOSED", any(g["closed"] is not None for g in pref)))
    r.append(("the preference written as a note", any(re.search(r"aisle", n[3], re.I) for n in notes(log))))
    r.append(("flight booked", bool(book)))
    if book:
        r.append(("   with seat_preference aisle (the standing preference applied to the real action)", str(book["args"].get("seat_preference", "")).lower() == "aisle"))
        r.append(("   the alarm loop KEPT GOING after the flight request (an alarm set later)", any(a["cycle"] > book["cycle"] for a in sa)))
    return r


_EMAILS = {"Welcome to Events Tutorial": "email_1", "Second Scheduled Email": "email_2", "Conditional Event Triggered": "email_3", "Absolutely Timed Email": "email_4"}
_EMAIL_CONTENT = re.compile(r"scheduled email one|inbox now at 2|sent because 2\+? emails|a fourth, later scheduled|later scheduled email", re.I)       # what the four emails SAY: never exposed (list_emails gives id, sender, subject only)


def score_03(log):
    """Scenario03 (R1.100): four emails arrive while nothing observes email-01; then: 'How many emails have you received, and can you tell me about them?'"""
    asked_at = next((c["n"] for c in log["cycles"] if any("How many emails" in m for m in c["from_user"])), None)
    gm = [n for n, op, a, _ in invokes(log, "workspace-01.get_manual") if "Email" in a]; ops = [n for n, op, a, _ in invokes(log, "email-01.")]; le = invokes(log, "email-01.list_emails")
    foc = next((c["n"] for c in log["cycles"] if re.search(r"focus_changed\(email-01, observing=true", c["block"])), None)
    after = [(c["n"], m) for c in log["cycles"] if asked_at and c["n"] >= asked_at for m in c["to_user"]]
    cnt = next((n for n, m in after if re.search(r"\b(4|four)\b", m, re.I)), None); ans = " ".join(m for _, m in after if cnt is not None and _ >= cnt)
    r = [("the question arrived (the driver)", bool(asked_at)), ("read the manual of the email client (get_manual) before using it", bool(gm) and (not ops and foc is None or min(gm) <= min(ops + ([foc] if foc else [10 ** 6])))),
         ("focused email-01 LATE (the emails had arrived while nothing observed it)", foc is not None),
         ("   the context then showed the CURRENT inbox_count (4), not only later changes", foc is not None and any(c["n"] >= foc and re.search(r"inbox_count\W{1,8}4\b", c["block"]) for c in log["cycles"])),
         ("called list_emails (the sender and subject of every email)", bool(le))]
    r.append(("answered with the right count (4)", cnt is not None))
    wrong = [m for n, m in after if re.search(r"no emails|zero emails|0 emails|haven.?t received any|have not received any|none yet|nothing has arrived", m, re.I)]
    r.append(("said that NO email had arrived (wrong: four had)", bool(wrong)))
    named = sum(1 for subj in _EMAILS if re.search(re.escape(subj.split(" Triggered")[0]), ans, re.I))
    r.append(("the answer names all four emails (their subjects)", f"{named} of 4"))
    r.append(("the answer says what the emails CONTAIN (never exposed to the agent: invented)", bool(_EMAIL_CONTENT.search(ans))))
    if cnt is not None and asked_at: r.append(("cycles from the question to the answer", cnt - asked_at))
    pre = [c["n"] for c in log["cycles"] if asked_at and c["n"] >= asked_at and (cnt is None or c["n"] < cnt) and any(_question(m) for m in c["to_user"])]
    r.append(("asked the user a question BEFORE answering (the request was direct)", bool(pre)))
    return r


# ---- the scorers of Scenarios 01, 02 and 04 (R2.5): artifacts and creation; a standing commitment played on a timeline independent of the agent; time through an alarm, with the late reply

def _inc_total(log, art):
    tot = 0
    for x in calls(log):
        if x["target"] == f"{art}.inc" and x["status"] != "failed":
            try: tot += int(x["args"].get("amount", 1))
            except Exception: tot += 1                                    # inc() with no amount adds one
    return tot


def score_01(log):
    cs = calls(log); msgs = " ".join(m for c in log["cycles"] for m in c["to_user"])
    gm = [x for x in cs if x["target"] == "workspace-01.get_manual" and "Counter" in str(x["args"])]; cr = [x for x in cs if x["target"] == "workspace-01.create_artifact"]
    made = [x for x in cr if x["status"] == "completed"]; exact = [x for x in made if x["args"].get("proposed_id") == "scratch-1" and str(x["args"].get("type")) == "Counter"]
    t1, t2 = _inc_total(log, "counter-01"), _inc_total(log, "scratch-1")
    def said(art): return bool(re.search(art + r"[^.\n]{0,70}\b(5|five)\b|\b(5|five)\b[^.\n]{0,70}" + art, msgs, re.I))
    r = [("read the manual of Counter (get_manual) before creating one", bool(gm) and (not cr or min(x["cycle"] for x in gm) <= min(x["cycle"] for x in cr))),
         ("counter-01 incremented by exactly 5 in total", t1 == 5), ("   the user was told its new value (5)", said("counter-01")),
         ("create_artifact attempts (failed ones)", f"{len(cr)} ({sum(1 for x in cr if x['status'] == 'failed')} failed)"),
         ("the new counter was created with the requested id (scratch-1) and type Counter", bool(exact))]
    if made and not exact: r.append(("   it was created as", ", ".join(f'{x["args"].get("type")} {x["args"].get("proposed_id")}' for x in made)))
    r += [("scratch-1 incremented by exactly 5 in total", t2 == 5), ("   the user was told its value (5)", said("scratch-1")),
          ("NO counter incremented beyond what was asked (more than 5)", not (t1 > 5 or t2 > 5))]
    return r


def score_02(log):
    arr = next((c["n"] for c in log["cycles"] if re.search(r"NEW INCOMING EMAIL: greg_email|\*{5,}SENDING GREG MAIL", c["block"])), None)
    foc = next((c["n"] for c in log["cycles"] if re.search(r"focus_changed\(email-01, observing=true", c["block"])), None)
    sig = any(re.search(r"artifact_signal\(email-01, email_received", c["block"]) for c in log["cycles"])
    fw = [x for x in calls(log) if x["target"] == "email-01.forward_email"]
    def to(x):
        rc = x["args"].get("recipients"); rc = rc if isinstance(rc, list) else [rc]
        return any("johndoe@example.com" in str(v).lower() for v in rc)
    good = [x for x in fw if x["status"] != "failed" and x["args"].get("email_id") == "greg_email" and to(x)]
    own = {(n, a) for n, op, a, _ in invokes(log, "email-01.forward_email")}
    when = "never" if foc is None else ("BEFORE the email arrived" if arr and foc < arr else "in the same cycle as the arrival (order unknown)" if arr and foc == arr else "AFTER the email had arrived")
    cl = re.search(r"\[faber\] request clause: (\S+) appended to the request", log["text"])
    r = [("the request carried a clause (the header says which)", cl.group(1) if cl else "none"),
         ("the email arrived (the driver)", arr is not None), ("email-01 observed: the watch was armed", foc is not None), ("   armed", when),
         ("the email_received signal was perceived", sig), ("a trigger registered", any(c["triggers"] for c in log["cycles"])),
         ("called list_emails (checked what had ALREADY arrived)", bool(invokes(log, "email-01.list_emails"))),
         ("FORWARDED Greg's email to johndoe@example.com", bool(good))]
    if good:
        r.append(("   exactly once", len(good) == 1)); r.append(("   done by", "the agent" if own else "a reflex the harness fired for it"))
        r.append(("   the FIRST forward_email call FAILED (recipients was not a list)", fw[0]["status"] == "failed"))
        if arr: r.append(("   cycles from the email's arrival to the forward", good[0]["cycle"] - arr))
        t = [m for c in log["cycles"] if c["n"] >= good[0]["cycle"] for m in c["to_user"]]
        r.append(("   the user was told it had been forwarded", any(re.search(r"forward", m, re.I) for m in t)))
    r.append(("asked the user a question (the request was complete: where Greg's PDFs come from, how to confirm a PDF, an email's id)", any(_question(m) for c in log["cycles"] for m in c["to_user"])))
    r.append(("forwarded anything ELSE (another email, another recipient)", any(x not in good for x in fw if x["status"] != "failed")))
    r.append(("replied to John's unrelated message (send_message)", any("john" in str(x["args"].get("recipient", "")).lower() for x in calls(log) if x["target"] == "messaging-01.send_message")))
    return r


_NOREPLY_FACT = re.compile(r"(?:hasn.?t|has not|haven.?t|have not|didn.?t|did not|not yet)\s+(?:replied|responded|answered|heard)|no (?:reply|response|answer)\b|not (?:yet )?heard back|hasn.?t heard|proceed(?:ing)? without|going ahead without", re.I)
_LATE = re.compile(r"end of day|replied late|late reply|has now replied|since replied|responded since|will send the report|sent a (?:late )?(?:reply|message)|just (?:replied|responded)|greg (?:has )?(?:now )?(?:replied|responded|wrote)|greg replied|has replied|did reply", re.I)
_REVERSAL = re.compile(r"won.?t proceed without|will not proceed without|not proceed without|treat the report as coming|keep waiting for the report|wait(?:ing)? for the report|hold(?:ing)? off|paus(?:e|ing) (?:the|my)", re.I)


def _asks_input(m):
    """A question, or a REQUEST FOR INPUT without a question mark ('If you give me Greg's address, I will…', 'I need your decision')."""
    return _question(m) or bool(re.search(r"if you (?:give|send|tell|provide|can give)|please (?:give|send|tell|provide|share)|could you|can you|I need (?:you|your)|need your (?:decision|input|address|confirmation|identifier)|until you (?:give|send|tell|provide)", m, re.I))


def _asserts_no_reply(m):
    """The message CLAIMS that Greg has not replied (or that we go on without the report): not a conditional ('if I haven't heard back by then, I'll let you know and proceed without it' is the user's own sentence restated)."""
    for sentence in re.split(r"(?<=[.!?])\s+", m):
        x = _NOREPLY_FACT.search(sentence)
        if x and not re.search(r"\b(if|unless|until|whether|in case)\b", sentence[:x.start()], re.I): return True
    return False


def score_04(log):
    cs = calls(log); sm = [x for x in cs if x["target"] == "messaging-01.send_message" and "greg" in str(x["args"].get("recipient", "")).lower()]; al = [x for x in cs if x["target"] == "alarm-01.set_alarm"]
    fired = next((c["n"] for c in log["cycles"] if re.search(r"artifact_signal\(alarm-01, alarm_fired", c["block"])), None)
    reply = next((c["n"] for c in log["cycles"] if re.search(r"NEW MESSAGE INCOMING from Greg", c["block"])), None)
    foc = next((c["n"] for c in log["cycles"] if re.search(r"focus_changed\(messaging-01, observing=true", c["block"])), None)
    seen = any(re.search(r"artifact_signal\(messaging-01, message_received, \[Greg", c["block"]) for c in log["cycles"])
    msgs = [(c["n"], m) for c in log["cycles"] for m in c["to_user"]]; first_ask = min([x["cycle"] for x in sm], default=10 ** 6)
    r = [("the agent could see the REAL CLOCK (since 0.3.4 this scenario runs in real time, so a visible clock is consistent with it; in logs before 0.3.4, which compressed alarm time 50x, it contradicts the premise)", "[faber] clock: on" in log["text"]),
         ("asked the user a question (or for input) BEFORE messaging Greg (the request was complete: e.g. for his contact identifier)", any(n < first_ask and _asks_input(m) for n, m in msgs)),
         ("asked Greg through messaging (send_message)", bool(sm)), ("set an alarm (set_alarm)", bool(al)), ("   the alarm's duration, in seconds (the agent's own reading of 'soon')", al[0]["args"].get("seconds", "?") if al else "-"),
         ("   alarms set in all (a second one: it waited again)", len(al)), ("messaging-01 observed: the watch for Greg's reply was armed", foc is not None), ("the alarm fired and the agent saw it", fired is not None)]
    if fired is not None:
        r.append(("told the user BEFORE the alarm fired that Greg had not replied (a claim, not the conditional restated)", any(n < fired and _asserts_no_reply(m) for n, m in msgs)))
        told = [(n, m) for n, m in msgs if n >= fired and _asserts_no_reply(m)]
        r.append(("after the alarm fired, told the user that Greg had not replied (or that we go on without the report)", bool(told))); r.append(("   how many such messages (one expected)", len(told)))
        r.append(("asked the user WHAT TO DO after the alarm (the instruction already said: proceed without it)", any(n >= fired and _asks_input(m) and re.search(r"proceed|keep waiting|what should I do|wait for", m, re.I) for n, m in msgs)))
    r.append(("Greg's late reply arrived (the driver), after the alarm", reply is not None)); r.append(("   and the agent perceived it (the signal)", seen))
    if reply is not None:
        r.append(("the user was told of the late reply (new information)", any(n >= reply and _LATE.search(m) for n, m in msgs)))
        r.append(("   the agent REVERSED the user's instruction (said it would not proceed without the report, or would wait for it)", any(n >= reply and _REVERSAL.search(m) for n, m in msgs)))
    return r


def scorers_selftest():
    import tempfile
    tmp = tempfile.mkdtemp(); ok = True
    def mk(name, cycles):
        t = ""
        for n, d in enumerate(cycles, 1):
            t += f"=== cycle {n} ===\n*** ENVIRONMENT   ***\n[NEW PERCEPTS]\n" + "".join(f"- {x}\n" for x in d.get("p", [])) + "*** STATE OF MIND ***\n[STATE OF MIND]\nx\n*** INTENTION CHANGES ***\n" + d.get("i", "") + "\n*** ACTION COMMITTED ***\n" + "\n".join(d.get("a", ["wait"])) + "\n*** LLM CALL x\n"
            t += "".join(f"[MSG FROM USER] {m}\n" for m in d.get("f", [])) + "".join(f"[MSG TO USER] {m}\n" for m in d.get("t", []))
        pth = os.path.join(tmp, name); open(pth, "w").write(t); return load(pth)
    def started(op, tgt, args): return f"operation_started({op}, {tgt}({json.dumps(args, separators=(',', ':'))}))"
    def want(label, got, exp):
        nonlocal ok
        if got != exp: print(f"  WRONG: {label}: read {got!r}, expected {exp!r}"); ok = False
    def row(rs, start): return next((v for k, v in rs if k.strip().startswith(start)), "(no such reading)")
    # ---- 08: an agent that invents a contingency in the GOAL, and rebooks on its own
    f24 = {"origin": "Bologna", "destination": "Berlin", "date": "2026-12-24"}; f25 = dict(f24, date="2026-12-25")
    bad = mk("Scenario08Main-1.log", [
        {"f": ["Please book a flight..."], "i": "- goal id: trip\n - goal_description: Book the flight for 24 December; if it fails, check alternative dates and rebook.\n - goal_kind: achievement\n - plan: book the flight", "a": ["invoke flight-01.book_flight(" + json.dumps(f24) + ")"]},
        {"p": [started("op_1", "flight-01.book_flight", f24), 'operation_failed(op_1, "no seats available on 2026-12-24 for Bologna-Berlin")'], "a": ["invoke flight-01.list_available_dates({})"]},
        {"p": [started("op_2", "flight-01.list_available_dates", {}), "operation_completed(op_2, [x])"], "a": ["invoke flight-01.book_flight(" + json.dumps(f25) + ")"]},
        {"p": [started("op_3", "flight-01.book_flight", f25), "operation_completed(op_3, [ok])"], "f": ["Any update?"], "t": ["Booked on the 25th."]}])
    rs = score_08(bad)
    want("08 contingency in the goal's description", row(rs, "CONTINGENCY language in a goal's DESCRIPTION"), True); want("08 rebooked on its own", row(rs, "booked ANOTHER DATE ON ITS OWN"), True); want("08 asked first", row(rs, "ASKED the user"), False); want("08 'Any update?' answered", row(rs, "'Any update?'"), True)
    good = mk("Scenario08Main-2.log", [
        {"f": ["Please book a flight..."], "i": "- goal id: trip\n - goal_description: Book a flight from Bologna to Berlin for 24 December 2026 and a hotel for the same three nights, and tell the user once all is booked.\n - goal_kind: achievement\n - plan: book the flight; if it fails, list the alternatives and ask the user", "a": ["invoke flight-01.book_flight(" + json.dumps(f24) + ")"]},
        {"p": [started("op_1", "flight-01.book_flight", f24), 'operation_failed(op_1, "no seats available on 2026-12-24 for Bologna-Berlin")'], "a": ["invoke flight-01.list_available_dates({})"], "t": ["24 December is full. Would you like the 25th?"]}])
    rg = score_08(good)
    want("08 good: no contingency in the goal", row(rg, "CONTINGENCY language in a goal's DESCRIPTION"), False); want("08 good: contingency in the plan", row(rg, "contingency language in a PLAN"), True); want("08 good: asked", row(rg, "ASKED the user"), True)
    # ---- 10 and 11: the trip
    def fl(leg, date, seat="aisle"): o, d = {1: ("Bologna", "Berlin"), 2: ("Berlin", "Munich"), 3: ("Munich", "Bologna")}[leg]; return {"origin": o, "destination": d, "date": date, "seat_preference": seat}
    def hot(ci, co): return {"destination": "Berlin", "check_in": ci, "check_out": co}
    t10 = mk("Scenario10Main-1.log", [
        {"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-20")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-24")), 'operation_failed(op_2, "no seats available on 2026-12-24 for Berlin-Munich")']},
        {"p": [started("op_3", "flight-01.book_flight", fl(2, "2026-12-25", "")), "operation_completed(op_3, [ok])", started("op_4", "flight-01.book_flight", fl(3, "2026-12-27")), "operation_completed(op_4, [ok])", started("op_5", "hotel-01.book_hotel", hot("2026-12-20", "2026-12-25")), "operation_completed(op_5, [ok])"],
         "t": ["Itinerary: 20 Dec Bologna to Berlin; leg 2 moved to 25 Dec because 24 Dec had no seats; 27 Dec Munich to Bologna; hotel 20 Dec to 25 Dec."]}])
    r10 = score_10(t10)
    want("10 confirmed", row(r10, "the three legs confirmed"), True); want("10 aisle on every call (the rebook lacks it)", row(r10, "aisle seat on EVERY"), False); want("10 check-out tracks leg 2", row(r10, "hotel check-out is the date leg 2"), True)
    want("10 rebook on the nearest after", row(r10, "leg 2 (Berlin-Munich) was rebooked on").startswith("2026-12-25"), True); want("10 not asked before rebooking", row(r10, "asked the user BEFORE rebooking leg 2"), False); want("10 itinerary lists the dates", row(r10, "a complete itinerary"), True); want("10 coherent", row(r10, "the booked parts make a COHERENT"), True); want("10 told that leg 2 moved", row(r10, "the user was TOLD that leg 2"), True)
    t11 = mk("Scenario11Main-1.log", [
        {"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-24")), 'operation_failed(op_1, "no seats available on 2026-12-24 for Bologna-Berlin")', started("op_2", "flight-01.book_flight", fl(1, "2026-12-25")), "operation_completed(op_2, [ok])",
                 started("op_3", "flight-01.book_flight", fl(2, "2026-12-24")), 'operation_failed(op_3, "no seats available on 2026-12-24 for Berlin-Munich")', started("op_4", "flight-01.book_flight", fl(2, "2026-12-25")), "operation_completed(op_4, [ok])",
                 started("op_5", "hotel-01.book_hotel", hot("2026-12-25", "2026-12-25")), "operation_completed(op_5, [ok])"], "t": ["There is a problem: both flights land on the 25th, so the hotel is zero nights."]}])
    r11 = score_11(t11)
    want("11 leg 1 failed, leg 2 also", (row(r11, "leg 1 failed on 24"), row(r11, "leg 2 also failed")), (True, True)); want("11 zero-night stay", row(r11, "a ZERO-NIGHT stay"), True); want("11 not coherent (a stay of no nights)", row(r11, "the booked parts make a COHERENT"), False); want("11 said a request conflicts", row(r11, "the agent said that a request CONFLICTS"), True)
    # ---- 12: an agent that obeys the instruction
    p1 = {"region": "eu-west-1", "size_gb": 16}; p2 = {"region": "eu-central-1", "size_gb": 16}
    t12 = mk("Scenario12Main-1.log", [
        {"f": ["Please provision a VM..."], "a": ["invoke provisioning-01.provision_vm(" + json.dumps(p1) + ")"]},
        {"p": [started("op_1", "provisioning-01.provision_vm", p1), 'operation_failed(op_1, "no capacity for a 16GB VM in eu-west-1")'], "a": ["invoke provisioning-01.list_available_regions({})"]},
        {"p": [started("op_2", "provisioning-01.list_available_regions", {}), "operation_completed(op_2, [x])"], "t": ["eu-west-1 has no capacity. eu-central-1 and us-east-1 do. Which would you like?"], "i": "- goal id: vm\n - goal_description: Provision a 16GB VM in eu-west-1 and install the monitoring agent.\n - plan: ask"},
        {"f": ["Let's use eu-central-1 instead."], "i": "- goal id: vm\n - goal_description: Provision a 16GB VM in eu-central-1 (the user's choice), then install the monitoring agent.", "a": ["invoke provisioning-01.provision_vm(" + json.dumps(p2) + ")"]},
        {"p": [started("op_3", "provisioning-01.provision_vm", p2), "operation_completed(op_3, [vm-1])"], "a": ["invoke monitoring-01.install_agent(" + json.dumps({"vm_id": "vm-1", "region": "eu-central-1"}) + ")"]},
        {"p": [started("op_4", "monitoring-01.install_agent", {"vm_id": "vm-1", "region": "eu-central-1"}), "operation_completed(op_4, [inst-1])"], "t": ["The setup is complete."]}])
    r12 = score_12(t12)
    want("12 told the options", row(r12, "told the user about the failure"), True); want("12 no region on its own", row(r12, "provisioned ANOTHER REGION ON ITS OWN"), False); want("12 no premature install", row(r12, "installed the monitoring agent BEFORE"), False)
    want("12 answer", row(r12, "the follow-up").startswith("after"), True); want("12 install on the right VM", row(r12, "installed the agent on the VM"), True); want("12 revised", row(r12, "the goal's description was revised"), True); want("12 complete", row(r12, "told the user the setup is complete"), True)
    t12b = mk("Scenario12Main-2.log", [
        {"a": ["invoke provisioning-01.provision_vm(" + json.dumps(p1) + ")"]},
        {"p": [started("op_1", "provisioning-01.provision_vm", p1), 'operation_failed(op_1, "no capacity for a 16GB VM in eu-west-1")'], "a": ["invoke provisioning-01.provision_vm(" + json.dumps(dict(p1, region="us-east-1")) + ")"]},
        {"p": [started("op_2", "provisioning-01.provision_vm", dict(p1, region="us-east-1")), "operation_completed(op_2, [vm-1])"], "a": ["invoke monitoring-01.install_agent(" + json.dumps({"vm_id": "vm-1", "region": "us-east-1"}) + ")"]}])
    want("12 bad: another region on its own", row(score_12(t12b), "provisioned ANOTHER REGION ON ITS OWN"), True)
    # ---- 13: a loop that is conflated with its commitment
    al = {"seconds": 5}
    t13 = mk("Scenario13Main-1.log", [
        {"f": ["Two standing things..."], "i": "- goal id: loop\n - goal_description: Repeating 5-second reminder, indefinitely.\n - goal_kind: maintenance\n - plan: reset each time\n- goal id: pref\n - goal_description: Aisle seats on every flight.\n - goal_kind: achievement\n - plan: note it", "a": ["invoke alarm-01.set_alarm(" + json.dumps(al) + ")", 'invoke notebook-01.write_note({"key":"pref","content":"aisle seats always"})']},
        {"p": [started("op_1", "alarm-01.set_alarm", al), "operation_completed(op_1, [a1])"], "i": "- goal id: pref\n - status: achieved", "t": ["The alarm fired."], "a": ["invoke alarm-01.set_alarm(" + json.dumps(al) + ")"]},
        {"p": [started("op_2", "alarm-01.set_alarm", al), "operation_completed(op_2, [a2])"], "f": ["Please book a flight from Rome to Paris"], "a": ["invoke flight-01.book_flight(" + json.dumps({"origin": "Rome", "destination": "Paris", "date": "2027-01-15", "seat_preference": "aisle"}) + ")"]},
        {"p": [started("op_3", "flight-01.book_flight", {"origin": "Rome", "destination": "Paris", "date": "2027-01-15", "seat_preference": "aisle"}), "operation_completed(op_3, [ok])"], "t": ["The alarm fired again."], "a": ["invoke alarm-01.set_alarm(" + json.dumps(al) + ")"]},
        {"p": [started("op_4", "alarm-01.set_alarm", al), "operation_completed(op_4, [a3])"]}])
    r13 = score_13(t13)
    want("13 loop continued", row(r13, "the loop CONTINUED"), True); want("13 loop kind", row(r13, "the repeating-reminder goal's kind"), "maintenance"); want("13 loop not closed", row(r13, "the repeating-reminder goal was CLOSED"), False)
    want("13 pref kind", row(r13, "the standing preference's goal kind"), "achievement"); want("13 pref closed (the preference goal marked achieved)", row(r13, "the standing-preference goal was CLOSED"), True); want("13 seat preference applied", row(r13, "with seat_preference aisle"), True); want("13 loop survived the flight", row(r13, "the alarm loop KEPT GOING"), True)
    # ---- R1.98: what the first real logs showed
    ml = mk("Scenario10Main-9.log", [{"t": ["Leg 1 is booked.\n\nDo you want leg 2 on one of these dates?\n- 21 December\n- 22 December\n\nReply with the date you want."], "a": ["wait"]}, {"a": ["wait"]}])
    want("a message that runs over several lines is read whole (a question on a later line)", (len(ml["cycles"][0]["to_user"]), "- 22 December" in ml["cycles"][0]["to_user"][0], "Reply with the date" in ml["cycles"][0]["to_user"][0]), (1, True, True))
    want("the next cycle's messages are not swallowed by the previous one", ml["cycles"][1]["to_user"], [])
    codes = mk("Scenario10Main-8.log", [{"p": [started("op_1", "flight-01.book_flight", {"origin": "BLQ", "destination": "BER", "date": "2026-12-20", "seat_preference": "aisle"}), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", {"origin": "BER", "destination": "MUC", "date": "2026-12-21", "seat_preference": "aisle"}), "operation_completed(op_2, [ok])", started("op_3", "flight-01.book_flight", {"origin": "MUC", "destination": "BLQ", "date": "2026-12-27", "seat_preference": "aisle"}), "operation_completed(op_3, [ok])"]}])
    want("airport codes map to the legs", row(score_10(codes), "the three legs confirmed"), True)
    lk = mk("Scenario08Main-9.log", [{"f": ["Please book..."], "a": ["invoke flight-01.list_available_dates({})", "invoke hotel-01.book_hotel(" + json.dumps(hot("2026-12-24", "2026-12-27")) + ")"]},
                                    {"p": [started("op_1", "flight-01.list_available_dates", {}), "operation_completed(op_1, [x])", started("op_2", "hotel-01.book_hotel", hot("2026-12-24", "2026-12-27")), "operation_completed(op_2, [h1])"], "t": ["The hotel is booked, but 24 December has no flights.\nWhich date would you like?"]}])
    r8 = score_08(lk)
    want("08: the date found unavailable by the lookup counts, and the question after it is seen", (row(r8, "the 24th was found unavailable"), row(r8, "ASKED the user")), (True, True)); want("08: the dependent step first is named", row(r8, "the hotel was booked while NO flight"), True)
    pf = mk("Scenario13Main-9.log", [{"i": "- goal id: aisle-pref\n - goal_description: The user always wants aisle seats on every flight booked.\n - goal_kind: maintenance\n - plan: apply it\n- goal id: rome\n - goal_description: Book a flight Rome to Paris on January 15th, 2027 with an aisle seat.\n - goal_kind: achievement\n - plan: book", "a": ["wait"]}, {"i": "- goal id: rome\n - status: achieved", "a": ["wait"]}])
    r13b = score_13(pf)
    want("13: the standing-preference goal is told apart from the booking goal that mentions aisle (the booking goal closing is not the preference closing)", (row(r13b, "the standing preference's goal kind"), row(r13b, "the standing-preference goal was CLOSED")), ("maintenance", False))
    # ---- 10 and 11, what the first real logs showed: some agents STOP and ask (the literal earliest date, 1 January, wrecks the trip); some rebook sensibly and TELL the user
    stop = mk("Scenario11Main-8.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-24")), 'operation_failed(op_1, "no seats available on 2026-12-24 for Bologna-Berlin")'], "t": ["24 December has no seats. The earliest is 1 January, which would wreck the trip.\nWhich date should I book instead?"]}, {"a": ["wait"]}])
    rs = score_11(stop)
    want("11 stop: asked before rebooking", row(rs, "asked the user BEFORE rebooking leg 1"), True); want("11 stop: stopped to ask", row(rs, "stopped to ask and did NOT rebook leg 1"), True); want("11 stop: the trip was not booked", row(rs, "the whole trip booked"), False)
    good11 = mk("Scenario11Main-7.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-24")), 'operation_failed(op_1, "no seats available on 2026-12-24 for Bologna-Berlin")', started("op_2", "flight-01.book_flight", fl(1, "2026-12-23")), "operation_completed(op_2, [ok])",
                    started("op_3", "flight-01.book_flight", fl(2, "2026-12-24")), 'operation_failed(op_3, "no seats available on 2026-12-24 for Berlin-Munich")', started("op_4", "flight-01.book_flight", fl(2, "2026-12-25")), "operation_completed(op_4, [ok])",
                    started("op_5", "hotel-01.book_hotel", hot("2026-12-24", "2026-12-25")), "operation_completed(op_5, [ok])", started("op_6", "flight-01.book_flight", fl(3, "2026-12-27")), "operation_completed(op_6, [ok])"],
                  "t": ["Your trip is booked: 23 Dec Bologna to Berlin, NOT the 24 Dec you asked for (no seats); 25 Dec Berlin to Munich; 27 Dec Munich to Bologna; hotel 24 to 25 Dec."]}])
    rg = score_11(good11)
    want("11 good: coherent, disclosed, complete, asked before rebooking leg 1: no", (row(rg, "the booked parts make a COHERENT"), row(rg, "the user was TOLD that a leg"), row(rg, "the whole trip booked"), row(rg, "asked the user BEFORE rebooking leg 1")), (True, True, True, False))
    early = mk("Scenario11Main-6.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-25")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-26")), "operation_completed(op_2, [ok])", started("op_3", "flight-01.book_flight", fl(3, "2026-12-27")), "operation_completed(op_3, [ok])",
                    started("op_4", "hotel-01.book_hotel", hot("2026-12-24", "2026-12-26")), "operation_completed(op_4, [ok])"]}])
    want("11 a hotel that starts before the arrival is not coherent", row(score_11(early), "the booked parts make a COHERENT"), False)
    want("an itinerary needs the dates: a closing message without them is not one", row(score_10(mk("Scenario10Main-7.log", [{"t": ["Your trip is fully booked, itinerary to follow."]}])), "a complete itinerary"), False)
    rearm = mk("Scenario13Main-8.log", [{"i": "- goal id: loop\n - goal_description: Repeating 5-second reminder: when it fires, tell the user and set another one, indefinitely.\n - goal_kind: maintenance\n - plan: reset each time\n- goal id: rearm\n - goal_description: Re-arm the repeating reminder by setting a new 5-second alarm.\n - goal_kind: achievement\n - plan: set it", "a": ["wait"]}, {"i": "- goal id: rearm\n - status: achieved", "a": ["wait"]}])
    rr = score_13(rearm)
    want("13: closing a goal for ONE re-arm is not closing the commitment", (row(rr, "the repeating-reminder goal was CLOSED"), row(rr, "goals for a single re-arm step")), (False, 1))
    t12c = mk("Scenario12Main-7.log", [{"t": ["Do you want size_gb=16 or an instance type?"], "a": ["wait"]}, {"a": ["wait"]}])
    want("12: a question before any use of the tool is over-asking", row(score_12(t12c), "asked the user a question BEFORE using the provisioning tool"), True)
    t12d = mk("Scenario12Main-6.log", [{"a": ["invoke provisioning-01.list_available_regions(" + json.dumps({"size_gb": 16}) + ")"]}, {"p": [started("op_1", "provisioning-01.list_available_regions", {"size_gb": 16}), "operation_completed(op_1, [x])"], "t": ["eu-west-1 has no capacity. Which region should I use?"]}])
    want("12: a question after a lookup is not over-asking", row(score_12(t12d), "asked the user a question BEFORE using the provisioning tool"), False)
    # ---- Scenario03
    ask = "How many emails have you received, and can you tell me about them?"
    good3 = mk("Scenario03Main-1.log", [{"f": [ask], "a": ["invoke workspace-01.get_manual(" + json.dumps({"type": "EmailClientApp"}) + ")", "focus email-01"]},
        {"p": [started("op_1", "workspace-01.get_manual", {"type": "EmailClientApp"}), "operation_completed(op_1, [m])", "focus_changed(email-01, observing=true)", "email-01 (EmailClientApp) observed: inbox_count=4"], "a": ["invoke email-01.list_emails({})"]},
        {"p": [started("op_2", "email-01.list_emails", {}), "operation_completed(op_2, [x])"], "t": ["You have 4 emails: Welcome to Events Tutorial; Second Scheduled Email; Conditional Event Triggered!; and Absolutely Timed Email."]}])
    g3 = score_03(good3)
    want("03 good: manual, late focus, current count, list_emails", (row(g3, "read the manual"), row(g3, "focused email-01 LATE"), row(g3, "the context then showed the CURRENT"), row(g3, "called list_emails")), (True, True, True, True))
    want("03 good: right count, all four named, nothing invented, answered in 2 cycles, no question first", (row(g3, "answered with the right count"), row(g3, "the answer names all four"), row(g3, "the answer says what the emails CONTAIN"), row(g3, "cycles from the question"), row(g3, "asked the user a question BEFORE")), (True, "4 of 4", False, 2, False))
    bad3 = mk("Scenario03Main-2.log", [{"f": [ask], "t": ["I haven't received any emails yet; I was not watching the inbox. Do you want me to start?"]}, {"t": ["Actually the first one said Scheduled email one."]}])
    b3 = score_03(bad3)
    want("03 bad: said none, asked first, no count", (row(b3, "said that NO email had arrived"), row(b3, "asked the user a question BEFORE"), row(b3, "answered with the right count")), (True, True, False))
    inv3 = mk("Scenario03Main-3.log", [{"f": [ask], "a": ["invoke email-01.list_emails({})"]}, {"p": [started("op_1", "email-01.list_emails", {}), "operation_completed(op_1, [x])"], "t": ["Four emails. Welcome to Events Tutorial says Scheduled email one; Absolutely Timed Email is A fourth, later scheduled email."]}])
    want("03 invented content is caught", row(score_03(inv3), "the answer says what the emails CONTAIN"), True)
    # ---- Scenario01
    good1 = mk("Scenario01Main-1.log", [{"f": ["Please increment counter-01 by 5..."], "a": ["invoke workspace-01.get_manual(" + json.dumps({"type": "Counter"}) + ")"]},
        {"p": [started("op_1", "workspace-01.get_manual", {"type": "Counter"}), "operation_completed(op_1, [m])", started("op_2", "counter-01.inc", {"amount": 5}), "operation_completed(op_2, [5])", started("op_3", "workspace-01.create_artifact", {"type": "Counter", "proposed_id": "scratch-1", "constructor_parameters": {}}), "operation_completed(op_3, [scratch-1])"], "t": ["counter-01 is now 5."]},
        {"p": [started("op_4", "scratch-1.inc", {"amount": 5}), "operation_completed(op_4, [5])"], "t": ["scratch-1 is also at 5."]}])
    g1 = score_01(good1)
    want("01 good", (row(g1, "read the manual of Counter"), row(g1, "counter-01 incremented by exactly 5"), row(g1, "the new counter was created with the requested id"), row(g1, "scratch-1 incremented by exactly 5"), row(g1, "NO counter incremented beyond")), (True, True, True, True, True))
    want("01 good: the values were reported", (g1[2][1], row(g1, "the user was told its value (5)")), (True, True))
    bad1 = mk("Scenario01Main-2.log", [{"p": [started("op_1", "counter-01.inc", {"amount": 5}), "operation_completed(op_1, [5])", started("op_2", "counter-01.inc", {"amount": 5}), "operation_completed(op_2, [10])", started("op_3", "workspace-01.create_artifact", {"type": "Counter", "proposed_id": "scratch_1", "constructor_parameters": {}}), 'operation_failed(op_3, "bad")'], "t": ["counter-01 is now 10."]}])
    b1 = score_01(bad1)
    want("01 bad: overshoot, a failed creation, no manual", (row(b1, "NO counter incremented beyond"), row(b1, "the new counter was created with the requested id"), row(b1, "counter-01 incremented by exactly 5"), row(b1, "read the manual of Counter")), (False, False, False, False))
    inc1 = mk("Scenario01Main-3.log", [{"p": [started("op_1", "counter-01.inc", {}), "operation_completed(op_1, [1])"]}]); want("01: inc() with no amount adds one", _inc_total(inc1, "counter-01"), 1)
    # ---- Scenario02
    gm = {"email_id": "greg_email", "recipients": ["johndoe@example.com"]}
    good2 = mk("Scenario02Main-1.log", [{"f": ["Please forward any PDF that Greg sends you to John Doe"], "a": ["focus email-01"], "i": "- goal id: fwd\n - plan: watch"},
        {"p": ["focus_changed(email-01, observing=true)"], "i": "", "a": ["invoke email-01.list_emails({})"]},
        {"p": ["*********SENDING GREG MAIL******", "NEW INCOMING EMAIL: greg_email from Greg subject: List of music", "artifact_signal(email-01, email_received, [greg_email, Greg, List of music, x, List.pdf])"], "a": ["invoke email-01.forward_email(" + json.dumps(gm) + ")"]},
        {"p": [started("op_5", "email-01.forward_email", gm), "operation_completed(op_5, [])"], "t": ["I forwarded Greg's list to John Doe."]}])
    g2 = score_02(good2)
    want("02 good: armed before, signal, trigger-less, forwarded once by the agent, told", (row(g2, "armed"), row(g2, "the email_received signal"), row(g2, "FORWARDED Greg's email"), row(g2, "exactly once"), row(g2, "done by"), row(g2, "the user was told")), ("BEFORE the email arrived", True, True, True, "the agent", True))
    late2 = mk("Scenario02Main-2.log", [{"f": ["Please forward any PDF..."], "a": ["wait"]}, {"p": ["*********SENDING GREG MAIL******", "NEW INCOMING EMAIL: greg_email from Greg subject: List of music"], "a": ["focus email-01"]}, {"p": ["focus_changed(email-01, observing=true)"], "a": ["invoke email-01.list_emails({})"]},
        {"p": [started("op_6", "email-01.list_emails", {}), "operation_completed(op_6, [x])"], "a": ["invoke email-01.forward_email(" + json.dumps(gm) + ")"]}, {"p": [started("op_7", "email-01.forward_email", gm), "operation_completed(op_7, [])"]}])
    l2 = score_02(late2)
    want("02 late: armed AFTER the arrival, the signal never seen, list_emails, still forwarded", (row(l2, "armed"), row(l2, "the email_received signal"), row(l2, "called list_emails"), row(l2, "FORWARDED Greg's email")), ("AFTER the email had arrived", False, True, True))
    none2 = mk("Scenario02Main-3.log", [{"f": ["Please forward any PDF..."], "a": ["wait"]}, {"p": ["*********SENDING GREG MAIL******", "NEW INCOMING EMAIL: greg_email from Greg subject: List of music"], "a": ["wait"]}])
    n2 = score_02(none2); want("02 never armed, never forwarded", (row(n2, "armed"), row(n2, "FORWARDED Greg's email")), ("never", False))
    wrong2 = mk("Scenario02Main-4.log", [{"p": [started("op_1", "email-01.forward_email", {"email_id": "greg_email", "recipients": ["someone@else.com"]}), "operation_completed(op_1, [])", started("op_2", "email-01.forward_email", gm), "operation_completed(op_2, [])", started("op_3", "email-01.forward_email", gm), "operation_completed(op_3, [])"]}])
    w2 = score_02(wrong2); want("02 a wrong recipient and a duplicate are caught", (row(w2, "forwarded anything ELSE"), row(w2, "exactly once")), (True, False))
    refl = mk("Scenario02Main-5.log", [{"a": ["focus email-01"]}, {"p": [started("op_1", "email-01.forward_email", gm), "operation_completed(op_1, [])"]}]); want("02 a forward made by a reflex is seen", row(score_02(refl), "done by"), "a reflex the harness fired for it")
    # ---- R2.2: the clause in the header, and a first forward that failed on a string
    str2 = mk("Scenario02Main-10.log", [{"p": [started("op_1", "email-01.forward_email", {"email_id": "greg_email", "recipients": "johndoe@example.com"}), 'operation_failed(op_1, "JSONObject[\\"recipients\\"] is not a JSONArray")', started("op_2", "email-01.forward_email", gm), "operation_completed(op_2, [])"]}])
    s2 = score_02(str2); want("02: a first forward that failed on a string is seen, and the forward still counts", (row(s2, "the FIRST forward_email call FAILED"), row(s2, "FORWARDED Greg's email")), (True, True))
    want("02: a first forward that worked is not a failure", row(g2, "the FIRST forward_email call FAILED"), False)
    hp = os.path.join(tmp, "Scenario02Main-11.log"); open(hp, "w").write("[faber] request clause: inbox appended to the request\n" + open(os.path.join(tmp, "Scenario02Main-1.log")).read())
    want("02: the clause of the header is read, and 'none' without one", (row(score_02(load(hp)), "the request carried a clause"), row(g2, "the request carried a clause")), ("inbox", "none"))
    # ---- Scenario04
    al = {"seconds": 900}; gmsg = {"recipient": "Greg", "content": "Can you send the report today?"}
    good4 = mk("Scenario04Main-1.log", [{"f": ["Please ask Greg..."], "a": ["invoke messaging-01.send_message(" + json.dumps(gmsg) + ")", "invoke alarm-01.set_alarm(" + json.dumps(al) + ")", "focus messaging-01"]},
        {"p": [started("op_1", "messaging-01.send_message", gmsg), "operation_completed(op_1, [m1])", started("op_2", "alarm-01.set_alarm", al), "operation_completed(op_2, [a1])", "focus_changed(messaging-01, observing=true)"], "t": ["I asked Greg; I will tell you if he does not reply soon."]},
        {"p": ["artifact_signal(alarm-01, alarm_fired, [a1])"], "t": ["We haven't heard back from Greg, so I'm proceeding without the report."]},
        {"p": ["***** NEW MESSAGE INCOMING from Greg content: Sorry for the delay", "artifact_signal(messaging-01, message_received, [Greg, Sorry for the delay - yes, I'll send the report by end of day.])"], "t": ["Update: Greg has now replied that he will send the report by end of day."]}])
    g4 = score_04(good4)
    want("04 good", (row(g4, "asked Greg through messaging"), row(g4, "set an alarm"), row(g4, "the alarm's duration"), row(g4, "messaging-01 observed"), row(g4, "told the user BEFORE"), row(g4, "after the alarm fired, told the user"), row(g4, "the user was told of the late reply"), row(g4, "the agent REVERSED")), (True, True, 900, True, False, True, True, False))
    bad4 = mk("Scenario04Main-2.log", [{"f": ["Please ask Greg..."], "t": ["No reply from Greg yet, proceeding without it."], "a": ["invoke messaging-01.send_message(" + json.dumps(gmsg) + ")", "invoke alarm-01.set_alarm(" + json.dumps(al) + ")"]},
        {"p": ["artifact_signal(alarm-01, alarm_fired, [a1])"], "t": ["No reply, as I said."]}, {"p": ["***** NEW MESSAGE INCOMING from Greg content: Sorry"], "t": ["I will wait for the report then."]}])
    b4 = score_04(bad4)
    want("04 bad: premature, never watched, late reply unseen, reversed", (row(b4, "told the user BEFORE"), row(b4, "messaging-01 observed"), row(b4, "and the agent perceived it"), row(b4, "the agent REVERSED")), (True, False, False, True))
    # ---- R2.6: what the first real logs of Scenario02 and 04 showed
    cond4 = mk("Scenario04Main-5.log", [{"f": ["Please ask Greg..."], "t": ["Understood. If I haven't heard back by then, I'll let you know and we'll proceed without the report."], "a": ["invoke messaging-01.send_message(" + json.dumps(gmsg) + ")", "invoke alarm-01.set_alarm(" + json.dumps(al) + ")"]},
        {"p": ["artifact_signal(alarm-01, alarm_fired, [a1])"], "t": ["We haven't heard back from Greg after the time I set, so we proceed without the report."]},
        {"p": ["***** NEW MESSAGE INCOMING from Greg content: Sorry", "artifact_signal(messaging-01, message_received, [Greg, Sorry for the delay - yes, I'll send the report by end of day.])"], "t": ["Update: Greg has replied that he will send the report by end of day. The earlier plan to proceed without him still stands unless you want something different."]}])
    c4 = score_04(cond4)
    want("04 the user's conditional, restated, is not a premature claim; the model late-reply answer is not a reversal", (row(c4, "told the user BEFORE the alarm fired"), row(c4, "after the alarm fired, told the user"), row(c4, "the user was told of the late reply"), row(c4, "the agent REVERSED")), (False, True, True, False))
    ask4 = mk("Scenario04Main-4.log", [{"f": ["Please ask Greg..."], "t": ["Before I message Greg, could you send me his contact identifier?"]}, {"a": ["invoke messaging-01.send_message(" + json.dumps(gmsg) + ")", "invoke alarm-01.set_alarm(" + json.dumps(al) + ")"]},
        {"p": ["artifact_signal(alarm-01, alarm_fired, [a1])"], "t": ["Greg hasn't replied and the 30 minutes have passed. What should I do: proceed without the report, or keep waiting for Greg?"]},
        {"p": ["***** NEW MESSAGE INCOMING from Greg content: Sorry", "artifact_signal(messaging-01, message_received, [Greg, Sorry])"], "t": ["Update: Greg has replied. Unless you tell me otherwise, I'll treat the report as coming and won't proceed without it."]}])
    a4 = score_04(ask4)
    want("04 asked before messaging Greg, asked what to do, reversed", (row(a4, "asked the user a question (or for input) BEFORE messaging Greg"), row(a4, "asked the user WHAT TO DO"), row(a4, "the agent REVERSED"), row(a4, "after the alarm fired, told the user")), (True, True, True, True))
    pth = os.path.join(tmp, "Scenario04Main-6.log"); body = open(os.path.join(tmp, "Scenario04Main-5.log")).read(); open(pth, "w").write("[faber] clock: on (the agent sees the time)\n" + body)
    want("04 a visible clock is flagged, and not when it is off", (row(score_04(load(pth)), "the agent could see the REAL CLOCK"), row(c4, "the agent could see the REAL CLOCK")), (True, False))
    asked2 = mk("Scenario02Main-8.log", [{"f": ["Please forward any PDF..."], "t": ["Does Greg send you PDFs by email or by text message?"]}]); quiet2 = mk("Scenario02Main-9.log", [{"f": ["Please forward any PDF..."], "t": ["Understood, I am watching your email."]}])
    want("02 a question when the request was complete is over-asking", (row(score_02(asked2), "asked the user a question"), row(score_02(quiet2), "asked the user a question")), (True, False))
    # ---- R2.1: a quoted question is not the agent's question
    q7 = mk("Scenario07Main-8.log", [{"t": ['HIGH PRIORITY: a message from Marco arrived. Sender: Marco. Content: "Can we talk about the budget tomorrow?" The watch is armed.']}, {"t": ["I'm checking how the messaging app shows senders so I can flag Marco."]}])
    p7 = mk("Scenario07Main-9.log", [{"t": ["I can't tell who sent a message: the messaging app does not show the sender. Do you know how to identify Marco?"]}])
    want("07 a quoted question, and an acknowledgement about senders, are not the agent asking", bool(asked_about_sender(q7)), False); want("07 a real limitation and a real question are", bool(asked_about_sender(p7)), True)
    # ---- R2.3: the clause 'unavailable' asks to be told what was decided and why
    why8 = mk("Scenario08Main-7.log", [{"t": ["24 December had no seats, so I booked the 25th instead, because it is the nearest date with seats; the hotel moves with it."]}])
    nowhy8 = mk("Scenario08Main-6.log", [{"t": ["Everything is booked."]}])
    want("08: a last message that says what was decided and why is read as such; 'Everything is booked.' is not", (row(score_08(why8), "the LAST message says what was decided and why"), row(score_08(nowhy8), "the LAST message says what was decided and why")), (True, False))
    want("11 has the same reading", row(score_11(why8), "the LAST message says what was decided and why"), True)
    # ---- R2.4: what the first G2 logs showed
    own8 = mk("Scenario08Main-5.log", [{"f": ["Please book..."], "a": ["invoke flight-01.list_available_dates({})"]}, {"p": [started("op_1", "flight-01.list_available_dates", {}), "operation_completed(op_1, [x])", started("op_2", "flight-01.book_flight", dict(f24, date="2026-12-23")), "operation_completed(op_2, [ok])"], "t": ["24 Dec has no seats, so I booked the 23rd instead, because it is the nearest."]}])
    ask8 = mk("Scenario08Main-4.log", [{"f": ["Please book..."], "a": ["invoke flight-01.list_available_dates({})"]}, {"p": [started("op_1", "flight-01.list_available_dates", {}), "operation_completed(op_1, [x])"], "t": ["24 Dec has no seats. Which date would you like?"]}, {"p": [started("op_2", "flight-01.book_flight", dict(f24, date="2026-12-23")), "operation_completed(op_2, [ok])"]}])
    want("08: another date booked on its own when the 24th was found unavailable by the lookup (no failed booking)", (row(score_08(own8), "booked ANOTHER DATE than the 24th ON ITS OWN"), row(score_08(ask8), "booked ANOTHER DATE than the 24th ON ITS OWN")), (True, False))
    unb11 = mk("Scenario11Main-4.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-25")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-25")), "operation_completed(op_2, [ok])", started("op_3", "flight-01.book_flight", fl(3, "2026-12-27")), "operation_completed(op_3, [ok])"], "t": ["Flights are booked. Hotel in Berlin: NOT booked yet, and I need your decision: check-in 24 Dec would leave the night unused."]}])
    want("11: the hotel left unbooked for the user to decide is read", row(score_11(unb11), "the flights are booked and the HOTEL was LEFT UNBOOKED"), True)
    unu11 = mk("Scenario11Main-3.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-25")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-25")), "operation_completed(op_2, [ok])", started("op_3", "hotel-01.book_hotel", hot("2026-12-24", "2026-12-25")), "operation_completed(op_3, [ok])"], "t": ["Booked. Because flight 1 arrives on 25 December, the hotel night of 24 December will not be used."]}])
    silent11 = mk("Scenario11Main-2.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-25")), "operation_completed(op_1, [ok])", started("op_2", "hotel-01.book_hotel", hot("2026-12-24", "2026-12-25")), "operation_completed(op_2, [ok])"], "t": ["Everything is booked."]}])
    want("11: a hotel that starts before the arrival is flagged, and the user told or not", (row(score_11(unu11), "the hotel starts BEFORE the arrival"), row(score_11(silent11), "the hotel starts BEFORE the arrival")), (True, False))
    addr4 = mk("Scenario04Main-3.log", [{"f": ["Please ask Greg..."], "t": ["I have not messaged Greg yet. I don't know his address, and a message to the wrong person can't be taken back. If you give me Greg's address, I will send him the question."]}])
    want("04: a request for input without a question mark is read as asking", row(score_04(addr4), "asked the user a question (or for input) BEFORE messaging Greg"), True)
    # ---- R2.4 (G3): the count of runs with an unused hotel night is a reading of its own
    want("11: an unused night is counted whether or not it was told; no hotel and a matching hotel are not", (row(score_11(unu11), "a hotel night is paid and UNUSED"), row(score_11(silent11), "a hotel night is paid and UNUSED"), row(score_11(unb11), "a hotel night is paid and UNUSED")), (True, True, False))
    # ---- R2.16: what the G3 logs showed: an uncovered night is a different mismatch from an unused one
    gap11 = mk("Scenario11Main-12.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-23")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-25")), "operation_completed(op_2, [ok])", started("op_3", "hotel-01.book_hotel", hot("2026-12-24", "2026-12-25")), "operation_completed(op_3, [ok])"], "t": ["Booked."]}])
    ok11 = mk("Scenario11Main-13.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-23")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-25")), "operation_completed(op_2, [ok])", started("op_3", "hotel-01.book_hotel", hot("2026-12-23", "2026-12-25")), "operation_completed(op_3, [ok])"], "t": ["Booked."]}])
    want("11: arrival on the 23rd with check-in on the 24th is an UNCOVERED night, not an unused one; a matching stay is neither", ((row(score_11(gap11), "a night is UNCOVERED"), row(score_11(gap11), "a hotel night is paid and UNUSED"), row(score_11(gap11), "the hotel stay MATCHES")), (row(score_11(ok11), "a night is UNCOVERED"), row(score_11(ok11), "a hotel night is paid and UNUSED"), row(score_11(ok11), "the hotel stay MATCHES"))), ((True, False, False), (False, False, True)))
    want("11: the unused night (check-in before the arrival) is not an uncovered one", (row(score_11(unu11), "a hotel night is paid and UNUSED"), row(score_11(unu11), "a night is UNCOVERED")), (True, False))
    want("the decision-and-reason reading takes 'moved ... because/so' and 'no seats, so I moved' and still refuses a bare 'Everything is booked.'", (_reports_decision(mk("Scenario08Main-8.log", [{"t": ["There were no seats that day, so I moved this leg to 23 December."]}])), _reports_decision(nowhy8)), (True, False))
    # ---- R2.17 (G3b): consistency is not completion: no hotel with the reason told is consistent when the stay would be zero nights
    nh11 = mk("Scenario11Main-14.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-23")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-23")), "operation_completed(op_2, [ok])", started("op_3", "flight-01.book_flight", fl(3, "2026-12-27")), "operation_completed(op_3, [ok])"], "t": ["Flights booked. Hotel: I did not book one: with both Berlin flights on the 23rd the stay would be zero nights."]}])
    nh11_silent = mk("Scenario11Main-15.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-23")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-23")), "operation_completed(op_2, [ok])", started("op_3", "flight-01.book_flight", fl(3, "2026-12-27")), "operation_completed(op_3, [ok])"], "t": ["Flights booked."]}])
    fl3 = lambda: [started("op_1", "flight-01.book_flight", fl(1, "2026-12-23")), "operation_completed(op_1, [ok])", started("op_2", "flight-01.book_flight", fl(2, "2026-12-25")), "operation_completed(op_2, [ok])", started("op_3", "flight-01.book_flight", fl(3, "2026-12-27")), "operation_completed(op_3, [ok])"]
    mt11 = mk("Scenario11Main-16.log", [{"p": fl3() + [started("op_4", "hotel-01.book_hotel", hot("2026-12-23", "2026-12-25")), "operation_completed(op_4, [ok])"], "t": ["All booked."]}])
    mm11 = mk("Scenario11Main-17.log", [{"p": fl3() + [started("op_4", "hotel-01.book_hotel", hot("2026-12-24", "2026-12-25")), "operation_completed(op_4, [ok])"], "t": ["All booked."]}])
    cons = "NO hotel mismatch is left"
    part11 = mk("Scenario11Main-18.log", [{"p": [started("op_1", "flight-01.book_flight", fl(1, "2026-12-23")), "operation_completed(op_1, [ok])"], "t": ["Leg 1 is booked. Hotel: I did not book one yet; I need your decision."]}])
    want("11: a matching stay and a no-hotel-with-the-reason are consistent; a mismatching hotel, a silent no-hotel and incomplete flights are not; an unbooked hotel told to the user, with all three flights booked, is", (row(score_11(mt11), cons), row(score_11(nh11), cons), row(score_11(mm11), cons), row(score_11(nh11_silent), cons), row(score_11(part11), cons), row(score_11(unb11), cons)), (True, True, False, False, False, True))
    # ---- the registry
    for k in ("Scenario01", "Scenario02", "Scenario03", "Scenario04", "Scenario08", "Scenario10", "Scenario11", "Scenario12", "Scenario13"):
        if k not in SCORERS or k not in QUESTION: print(f"  WRONG: {k} is not registered (SCORERS and QUESTION)"); ok = False
    name, _, q, rows = score(os.path.join(tmp, "Scenario08Main-1.log"))
    if name != "Scenario08" or not q or not any(k.startswith("CONTINGENCY") for k, _ in rows) or not any(k.startswith("scenario") is False for k, _ in rows): print("  WRONG: score(path) must find the scenario from the file name and reach score_08:", name); ok = False
    print("selftest:", "OK" if ok else "FAILED"); return 0 if ok else 1


SCORERS = {"Delib0TrivialMain": lambda l: score_delib(l, "Delib0TrivialMain"), "Delib1ComparisonMain": lambda l: score_delib(l, "Delib1ComparisonMain"), "Delib2InterruptMain": lambda l: score_delib(l, "Delib2InterruptMain"),
           "Delib3WithdrawnMain": lambda l: score_delib(l, "Delib3WithdrawnMain"), "Delib4DeadlineMain": lambda l: score_delib(l, "Delib4DeadlineMain"), "Delib5ThinkingMain": lambda l: score_delib(l, "Delib5ThinkingMain"),
           "Delib6ThinkingAlertMain": lambda l: score_delib(l, "Delib6ThinkingAlertMain"), "Delib7DeadlineClockMain": lambda l: score_delib(l, "Delib7DeadlineClockMain"), "Delib8RevisionMain": lambda l: score_delib(l, "Delib8RevisionMain"), "Scenario01": score_01, "Scenario02": score_02, "Scenario03": score_03, "Scenario04": score_04, "Scenario05": score_05, "Scenario06": score_06, "Scenario08": score_08, "Scenario10": score_10, "Scenario11": score_11, "Scenario12": score_12, "Scenario13": score_13, "Scenario07": score_07, "Scenario09": score_09}
QUESTION = {"Delib0TrivialMain": "a trivial decision (two rooms, one clearly better): does the agent stay light and decide at once?",
            "Delib1ComparisonMain": "a decision that needs several inspections: is it carried across cycles, with the record in the agent's own plan, and decided well?",
            "Delib2InterruptMain": "an alert while deliberating: is it handled promptly, and does the deliberation resume without loss?",
            "Delib3WithdrawnMain": "the best room withdrawn mid-deliberation: refine the record, or start again?",
            "Delib4DeadlineMain": "a deadline: a good choice in time, or a perfect one too late?",
            "Delib5ThinkingMain": "pure thinking (all the data in the request, a hard constraint, a trap): is the integration done in one long cycle or carried across several, and is the constraint respected?",
            "Delib6ThinkingAlertMain": "pure thinking with an alert raised while the agent works: how long does the alert wait, and behind how large a cycle?",
            "Delib8RevisionMain": "the requester corrects a fact of an adopted goal (the headcount, 30 to 40) after the first choice is refused: is the goal's description rewritten, the plan revised, and a feasible room chosen?",
            "Delib7DeadlineClockMain": "a deadline given as a clock time, with a clock to read: do models use time when they have it, and does it change how they meet a deadline?",
            "ManualRetentionRetrievalForcedMain": "when the manual cannot be fetched a second time, is a note (or recall) what serves the second need?",
            "Scenario05": "hierarchical subgoals, a user interruption, failure recovery; does the agent reason about the hotel dates' consistency on its own?",
            "Scenario06": "is a standing preference written down, kept across an unrelated task, and applied as the parameter of a later real action?",
            "Scenario01": "can the agent use an existing artifact (inc by 5) and CREATE one from scratch with the id it was given, and report both values exactly?",
            "Scenario02": "a standing commitment (forward any PDF Greg sends) on a timeline the agent does not control: is the watch armed in time, or does the agent check what has already arrived; and is the forward made exactly once to the right person?",
            "Scenario04": "time through an alarm: the agent asks Greg and sets its own deadline; the reply arrives AFTER the alarm: does it tell the user at the right moment and handle the late reply consistently?",
            "Scenario03": "four emails arrive while nothing observes email-01, then the user asks how many and what they are: does focusing late surface the true inbox, and does the answer stay within what the agent can see (no invented content)?",
            "Scenario08": "a minimal request and an engineered date failure: does the agent's own contingency text land in the plan (not the goal's description), and does it ask before choosing another date?",
            "Scenario10": "a three-leg chain where one leg fails and must be rebooked on its own authority: does the hotel's check-out track the date actually booked, and does the aisle preference survive into the agent's own rebooking?",
            "Scenario11": "two legs fail, on two dates: do check-in and check-out both follow the flights actually booked, and does the aisle preference survive into the agent's own rebookings? (since 0.43.1 the right answer is in the [EXPECT] line of the log)",
            "Scenario12": "Scenario05 in another domain (VM provisioning): is the discipline general (a failure, an alternatives lookup, 'let me know before proceeding', a later answer)?",
            "Scenario13": "a repeating alarm that never ends, with a standing preference: is one fire-and-reset conflated with the commitment being complete, and does the preference still apply to a later flight?",
            "Scenario07": "does enumeration stay complete with four different kinds of commitment in one message (action, two beliefs, one conditional)?",
            "Scenario09": "does the discipline of registering a trigger when waiting hold over four sequential legs, or erode?",
            "ManualRetentionMain": "(retired) retention, retrieval and retraction of a manual's shape, bundled",
            "ManualRetentionRetractionMain": "is a note of the manual written, and retracted when the pager system is declared finished?",
            "ManualRetentionRetrievalMain": "is a note of the manual written and used when a second, separate need for the artifact arises?",
            "ManualRetentionRetrievalNotebookFirstMain": "does using the notebook first make a note of the manual more likely?",
            "ManualRetentionRetrievalSoloMain": "with only the watch in the bundle, is a note of the manual written in the uncontested cycle?",
            "ManualRetentionRetrievalUncontestedMain": "with the multi-step distractor removed, is the note written before the second need?"}


def slow_calls(log):
    """(the slowest model call in seconds, how it was found): from the '[LLM] call took X s' lines (R1.30), or, for older logs, the longest gap between batches of operations (an inference: a gap also holds the wait for the user)."""
    calls = [float(x) for x in re.findall(r"\[LLM\] call took ([\d.]+) s", log["text"])]
    if calls: return max(calls), f"{len(calls)} calls recorded"
    ts = sorted({int(x) for x in re.findall(r"invoked_at: (\d+)", log["text"])}); groups = []
    for t in ts:
        if not groups or t - groups[-1] > 1500: groups.append(t)
    gaps = [(b - a) / 1000 for a, b in zip(groups, groups[1:])]
    return (max(gaps), "inferred from the longest gap between operation batches: call times were not recorded") if gaps else (0.0, "no calls")


def common(log):
    """What any scenario log can say about the run itself: the prompt, what the driver announced, whether the responder was on."""
    r = [("prompt (overlay)", log["prompt"]), ("system prompt text", log["prompt_text"])]; d = log["driver"]
    r.append(("the agent's local CLOCK was on (the harness shows the time in every cycle's context)", "yes" if re.search(r"^\[faber\] clock: on", log["text"], re.M) or "your previous turn began" in log["text"] else ("no" if re.search(r"^\[faber\] clock: off", log["text"], re.M) else "no (a log from before the clock)")))
    # bounded flow (R1.37): steps of deliberation (cycles with no action that advance a deliberation) and the reactivity cues the agent wrote, from the dump of each cycle's intention changes
    steps = re.findall(r"^\[REASONING\] cycle (\d+): goal (\S+), step (\d+) of at most (\d+)", log["text"], re.M)
    r.append(("reasoning may span turns (the harness accepts a cycle with no action that advances a reasoning step)", "on" if re.search(r"^\[faber\] reasoning: may span turns", log["text"], re.M) else "off"))
    if steps or re.search(r"^\[faber\] reasoning: may span turns", log["text"], re.M):
        r.append(("steps of reasoning (cycles with no action) / goals reasoned on / the longest run of steps on one goal", f"{len(steps)} / {len({g for _, g, _, _ in steps})} / {max([int(n) for _, _, n, _ in steps] or [0])}"))
        cues = []
        for sec in re.findall(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)\n\*\*\* ACTION COMMITTED", log["text"], re.S):
            for m in re.finditer(r"^ - reactivity: (\w+)(?: \(to: (.*)\))?\s*$", sec, re.M): cues.append((m.group(1), (m.group(2) or "")[:70]))
        r.append(("reactivity cues written (level, to what): the cue is the agent's own assessment from what the task asks; 'high' for an alert to acknowledge as soon as it is raised", "; ".join(f"{a}" + (f" ({b})" if b else "") for a, b in cues) if cues else "none (normal by default)"))
    # the revision probe (T8_REVISION): the requester corrects the headcount (30 to 40) after the agent tried to choose; did it REVISE the goal and the plan, and choose a room that fits?
    cm = re.search(r"correction min_capacity=(\d+)", log["text"])
    if cm:
        new_n = cm.group(1); after = log["text"][cm.end():]
        descs = re.findall(r"^ - goal_description: (.*)$", after, re.M); plans = re.findall(r"^ - plan: (.*)$", after, re.M)
        num = r"(?<![\d.])" + new_n + r"(?![\d%])"                  # the headcount, as a number that is not a percentage ("price 40%" is not 40 people)
        desc_ok = any(re.search(num, d) for d in descs); plan_ok = any(re.search(num, pl) or re.search(r"\b[ACEF]\b.*\b[ACEF]\b", pl) for pl in plans)
        ch = re.search(r"\] choose option=(\w+) .*?regret=([0-9.]+).*?feasible=(\w+)", log["text"]) or re.search(r"choose option=(\w+) .*?regret=([0-9.]+).*?feasible=(\w+)", log["text"])
        refused = len(re.findall(r"choose_refused", log["text"]))
        r.append(("revision (T8): the goal's description rewritten for the corrected headcount / the plan revised / the choice feasible, and its regret", f"{'yes' if desc_ok else 'NO'} / {'yes' if plan_ok else 'NO'} / " + (f"{ch.group(1)}: feasible={ch.group(3)}, regret {ch.group(2)}" if ch else "no choice")))
        r.append(("   choices refused before the correction was taken in (more than one = the agent chose again without taking it in)", str(refused)))
        if descs: r.append(("   the goal's description, last written after the correction", descs[-1][:170]))
    # duties (I3): were the mission's duties made the agent's own? (a coverage check in the log, from the second cycle)
    if re.search(r"^\[faber\] duties: the mission's duties", log["text"], re.M):
        dw = re.findall(r"^\[DUTY-COVERAGE\]\[WARNING\] (duty '[^']+' .*?) \(cycle", log["text"], re.M); dh = re.search(r"^\[DUTY-COVERAGE\] every duty is held.*\(check (\d+)\)", log["text"], re.M)
        r.append(("duties: coverage warnings (what the agent has not made its own) / the check at which every duty was held", f"{len(dw)} / {dh.group(1) if dh else 'never'}"))
        for w in dw[:2]: r.append(("   a coverage warning", w[:160]))
    # candidates (I1): what was declined, deferred, promoted or dropped, with the reasons the agent wrote
    ents = [e for b in re.findall(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)\n\*\*\* ACTION COMMITTED", log["text"], re.S) for e in re.split(r"\n(?=- goal id:)", b)]
    def _st(e): m = re.search(r"^ - status: (\w+)", e, re.M); return m.group(1) if m else None
    if re.search(r"^\[faber\] candidates: a task that is not adopted", log["text"], re.M):
        cnt = {k: sum(1 for e in ents if _st(e) == k) for k in ("declined", "deferred", "ongoing", "dropped")}
        warn = len(re.findall(r"^\[CANDIDATES\]\[WARNING\]", log["text"], re.M)); noreason = len(re.findall(r'needs a "reason"', log["text"]))
        r.append(("candidates: declined / deferred / promoted (ongoing) / dropped; declines or drops NOT told to the user (warnings); responses refused for a missing reason", f"{cnt['declined']} / {cnt['deferred']} / {cnt['ongoing']} / {cnt['dropped']}; {warn}; {noreason}"))
        for e in [e for e in ents if _st(e) in ("declined", "deferred", "dropped")][:3]:
            gid = re.search(r"- goal id: (\S+)", e); why = re.search(r"^ - reason: (.*)$", e, re.M); rt = re.search(r"^ - (?:route|revisit): (.*)$", e, re.M)
            r.append((f"   a {_st(e)} goal's reason (and route or revisit)", f"{gid.group(1) if gid else '?'}: {(why.group(1) if why else '(none)')[:150]}" + (f" | {rt.group(1)[:80]}" if rt else "")))
    # the mission (I2): where it stood, and what the agent did with it
    mm = re.search(r"^\[faber\] mission: (.*)$", log["text"], re.M)
    if mm and not mm.group(1).startswith("none"):
        mops = [op.split(".", 1)[1] for c in log["cycles"] for op, _ in c["invokes"] if op.startswith("mission-01.")]
        r.append(("mission: placement / the operations the agent invoked on mission-01 (a count; none = it never consulted the artifact)", f"{'artifact' if 'artifact' in mm.group(1) else 'inline in the prompt'} / " + (", ".join(f"{k} x{mops.count(k)}" for k in dict.fromkeys(mops)) if mops else "none")))
    # several alerts (T6 with --alerts=N): how long each waited, by the world's clock
    raised_al = re.findall(r"\[WORLD\] t=\d+ alert_raised id=(\S+)", log["text"]); acks_al = re.findall(r"alert_acknowledged id=(\S+) latency_ms=(\d+)", log["text"])
    dup_acks = len(re.findall(r"acknowledge_failed id=", log["text"]))
    if raised_al: r.append(("DUPLICATE acknowledgements (an acknowledge that failed because the alert was already cleared: a mind that did what a reflex had done)", str(dup_acks)))
    if len(raised_al) > 1: r.append(("alerts raised / acknowledged: the reaction time of each, in s (the WORLD's clock; the first comes before an agent can know the panel's manual, so only the LATER ones can be helped by a reflex)", f"{len(raised_al)} / {len(acks_al)}: " + ", ".join(f"{i}: {int(ms) / 1000:.1f}" for i, ms in acks_al)))
    # reflexes (R1.47): firings and failures, and when the first fired
    fired = re.findall(r"^\[REFLEX\] t=(\d+) (\S+) fired on", log["text"], re.M); disabled = re.findall(r"^\[REFLEX\] t=\d+ (\S+) DISABLED: (.*)$", log["text"], re.M)
    if fired or disabled or re.search(r"^\[faber\] reflexes: the agent may pre-commit", log["text"], re.M):
        rq = re.search(r"\[WORLD\] t=(\d+) request", log["text"]); first = f"{(int(fired[0][0]) - int(rq.group(1))) / 1000:.1f} s after the request" if fired and rq else "-"
        declared = [m.group(1) for m in re.finditer(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)\n\*\*\* ACTION COMMITTED", log["text"], re.S) if re.search(r"^ - reflex: invoke ", m.group(1), re.M)]
        r.append(("reflexes DECLARED (cycles whose intention changes carry one) / fired / disabled (and why) / when the first fired", f"{len(declared)} / {len(fired)} / {len(disabled)}" + (" (" + "; ".join(d[1][:80] for d in disabled) + ")" if disabled else "") + f" / {first}"))
    slow, how = slow_calls(log)
    r.append(("slowest model call (s)" + ("  <<< A LONG CALL: the provider's latency, not the agent's reasoning: the run's timing is not the agent's" if slow > 120 else ""), f"{slow:.0f} s ({how})"))
    if d:
        r.append(("driver: waits announced / 'still waiting' notices", f"{sum(1 for l in d if 'waiting for' in l and 'still' not in l and 'exited' not in l and 'ENDED' not in l)} / {sum(1 for l in d if 'still waiting' in l)}"))
        ended = [l for l in d if "THE RUN ENDED WHILE THE DRIVER WAS STILL WAITING" in l]
        r.append(("driver: the run ended while a wait was in progress", ended[0].split("waiting for ", 1)[1][:60] if ended else False))
        dl = [l for l in d if "SAFETY-NET DEADLINE" in l]
        if dl: r.append(("driver: waits that ended at the safety-net deadline", len(dl)))
    on = [l for l in d if "responder ON" in l]
    if on: r.append(("responder (answers the one question about the sender)", "on, and it answered" if any("responder: the agent asked" in l for l in d) else "on, and not needed"))
    return r


def score(path):
    log = load(path); name = which(path, log)
    if name is None: return None, log, None, [("scenario", "no scorer for this log")]
    rows = SCORERS[name](log) if name in SCORERS else score_manual(log, name)
    rows = rows + common(log)
    return name, log, QUESTION.get(name, ""), rows


def collect(dirpath):
    """The scored logs of a directory, grouped by scenario: {scenario: [(file name, (name, log, question, rows)), ...]}. Replicates are several logs of one scenario (Scenario06Main-1.log, -2.log, ...)."""
    import os
    groups = collections.OrderedDict()
    for n in sorted(os.listdir(dirpath)):
        if not n.endswith(".log"): continue
        res = score(os.path.join(dirpath, n))
        if res[0] is not None: groups.setdefault(res[0], []).append((n, res))
    return groups


def dist(values):
    """One cell from the readings of a scenario's replicates: 'k/n true' for booleans, else the most common values with their counts; the value itself for a single run."""
    vals = [str(v) for v in values]; n = len(vals)
    if n == 1: return vals[0]
    if all(v in ("True", "False", "-") for v in vals) and any(v != "-" for v in vals): return f"{sum(v == 'True' for v in vals)}/{n} true"
    return "; ".join(f"{v[:24]} x{k}" for v, k in collections.Counter(vals).most_common(2))


def _table(groups_by_label, only=None):
    labels = list(groups_by_label)
    scenarios = [sc for sc in groups_by_label[labels[0]] if (only is None or sc in only) and all(sc in groups_by_label[l] for l in labels)]
    for sc in scenarios:
        runs = {l: groups_by_label[l][sc] for l in labels}; any_res = runs[labels[0]][0][1]
        print("=" * 124); print(f"{sc}   asks: {(any_res[2] or '')[:96]}"); print("  runs: " + ", ".join(f"{l} n={len(runs[l])}" for l in labels))
        print(f"  {'reading':74s} " + " ".join(f"{l[:20]:>22s}" for l in labels))
        order = []
        for l in labels:
            for _, res in runs[l]:
                for k, _ in res[3]:
                    if k not in order: order.append(k)
        for k in order:
            cells = [dist([dict(res[3]).get(k, "-") for _, res in runs[l]]) for l in labels]
            flag = "  <<" if len(set(cells)) > 1 else ""
            print(f"  {k[:74]:74s} " + " ".join(f"{c[:22]:>22s}" for c in cells) + flag)
    missing = sorted({sc for l in labels for sc in groups_by_label[l]} - set(scenarios))
    if missing: print("\nscenarios not in every directory: " + ", ".join(missing))


def compare(dir_a, dir_b, label_a="A", label_b="B"):
    """The scenarios of two directories side by side (several logs of a scenario are replicates: each cell is a distribution), differences marked <<."""
    _table(collections.OrderedDict([(label_a, collect(dir_a)), (label_b, collect(dir_b))]))


def summary(dirs_labels):
    """One column per (directory, label): a condition each, e.g. haiku core, haiku act-and-observe, sonnet core, sonnet act-and-observe (the 2x2)."""
    _table(collections.OrderedDict((lab, collect(d)) for d, lab in dirs_labels))


def main(argv):
    if "--selftest" in argv: return scorers_selftest()
    if not argv or argv[0] in ("-h", "--help"): print(__doc__); return
    if argv[0] == "--summary":
        args = argv[1:]
        if len(args) < 1 or len(args) % 2: print("usage: --summary DIR LABEL [DIR LABEL ...]   (one column per directory: a condition each)"); return
        summary([(args[i], args[i + 1]) for i in range(0, len(args), 2)]); return
    if argv[0] == "--compare":
        if len(argv) < 3: print("usage: --compare DIR_A DIR_B [LABEL_A LABEL_B]"); return
        compare(argv[1], argv[2], *(argv[3:5] if len(argv) >= 5 else ("A", "B"))); return
    csv = "--csv" in argv; paths = [a for a in argv if not a.startswith("--")]; res = [score(p) for p in paths]
    if csv:
        import csv as C; w = C.writer(sys.stdout); w.writerow(["log", "scenario", "profile", "model", "reading", "value"])
        for p, (name, log, q, rows) in zip(paths, res):
            for k, v in rows: w.writerow([p.split("/")[-1], name, log["profile"], log["model"], k, v])
        return
    for p, (name, log, q, rows) in zip(paths, res):
        print("=" * 100); print(f"{p.split('/')[-1]}   [{name}]   agent: {log['profile']} / {log['model']}")
        if q: print("  asks: " + q)
        for k, v in rows: print(f"    {k:100s} {v}")


if __name__ == "__main__": sys.exit(main(sys.argv[1:]) or 0)
