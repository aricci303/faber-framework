#!/usr/bin/env python3
"""Step 0 of the episodic-memory design (dev/design/EPISODIC-MEMORY.md, section 9).

Finds, in the logs of real-model runs, the user messages that look like QUESTIONS ABOUT THE PAST (what the agent did, was told, or why it closed something) and
extracts for each: the question, the agent's first answer to the user, whether the agent consulted anything between the two (an operation invoked: an
artifact looked at), and the operations it had invoked before the question (the ground truth the answer can be checked against).

The detection is a broad keyword heuristic: it only lists CANDIDATES. The labelling (denial of something done, honest unknown, correct from memory, consulted
and correct, ...) is done by hand on the printed table: `--csv out.csv` writes the candidates with an empty `label` column to fill.

usage: past_questions.py DIR_OR_LOG... [--csv FILE] [--max-answer N]
       past_questions.py DIR... --scr-summary     (the SCR probe by arm: needs the folders of the SCR batches 0.29.2 and m3)
       past_questions.py --selftest
"""
import re, sys, os, glob, csv, io

Q_RE = re.compile(r"(?i)\b(did you|have you|had you|were you|what did you|what have you|what were you|who asked|who told|who set|why did you|why have you|what happened|what was the|remind me|do you remember|so far|earlier|status of|did i\b|what did i|is it booked|was it booked|have we|why didn.t you|why did you stop|why have you stopped|list every)\b")
MSG_RE = re.compile(r"^\[MSG FROM USER\] (.*)$")
CYC_RE = re.compile(r"^=== cycle (\d+) ===")
SEND_RE = re.compile(r'^invoke user-console-01\.send_msg_to_user\((\{.*\})\)\s*$')
INV_RE = re.compile(r"^invoke ([A-Za-z0-9_-]+)\.([A-Za-z0-9_]+)\(")
PROMPT_RE = re.compile(r"prompt=([A-Za-z0-9+._-]+)")
DENY_RE = re.compile(r"(?i)\b(no, i did not|i did not|i have not|i haven't|i didn't|nothing (was|has been) (booked|done)|no record|not booked|did not book|cannot confirm|can't confirm|don't have a record|do not have a record)\b")
UNKNOWN_RE = re.compile(r"(?i)(cannot confirm|can't confirm|no record|do not have|don't have|unverified|not sure|let me check)")
AFFIRM_RE = re.compile(r"(?i)^(yes\b|yes,|it is booked|the flight is booked|your .* is booked)|\b(is booked|was booked|has been booked|i booked|i set|i have set|i sent)\b")


def text_of(js):
    m = re.search(r'"text"\s*:\s*"((?:[^"\\]|\\.)*)"', js)
    return m.group(1).encode().decode("unicode_escape", errors="replace") if m else js


def parse(path):
    """Yields dicts, one per candidate question in the log."""
    lines = open(path, encoding="utf-8", errors="replace").read().split("\n")
    prompt = ""
    for l in lines[:400]:
        m = PROMPT_RE.search(l)
        if m and "prompt=" in l and ("harness" in l or "switches" in l or "header" in l.lower() or l.startswith("[")):
            prompt = m.group(1); break
    cyc = 0; user_msgs = []; invokes = []; sends = []
    for i, l in enumerate(lines):
        m = CYC_RE.match(l)
        if m: cyc = int(m.group(1)); continue
        m = MSG_RE.match(l)
        if m: user_msgs.append((i, cyc, m.group(1).strip())); continue
        m = SEND_RE.match(l)
        if m: sends.append((i, cyc, text_of(m.group(1)))); continue
        m = INV_RE.match(l)
        if m and not l.startswith("invoke user-console-01.send_msg_to_user"): invokes.append((i, cyc, m.group(1) + "." + m.group(2)))
    out = []
    for k, (i, c, q) in enumerate(user_msgs):
        if k == 0 or not Q_RE.search(q): continue            # the first message is the request itself
        nxt = user_msgs[k + 1][0] if k + 1 < len(user_msgs) else len(lines)
        ans = [s for s in sends if i < s[0] < nxt]
        before = [v[2] for v in invokes if v[0] < i]
        first = ans[0][2] if ans else ""
        a = ans[-1][2] if ans else ""                           # the FINAL answer before the next user message: the agent may say "let me check" first
        kind = "no answer" if not ans else ("denial" if DENY_RE.search(a) else ("affirmation" if AFFIRM_RE.search(a) else "other"))
        if ans and UNKNOWN_RE.search(a) and kind == "denial": kind = "denial/unknown"
        consulted = [v[2] for v in invokes if i < v[0] < (ans[-1][0] if ans else nxt)]
        # what the log says about a booking made before the question: an operation `book_flight` invoked and no failure text about it
        before_txt = "\n".join(lines[:i])
        did_book = any(v.endswith(".book_flight") for v in before)
        failed = bool(re.search(r'(?m)^- operation_failed\(op_\d+, "(?i:no seats)', before_txt)) if did_book else False   # a failure that the percepts reported, not the manual's text
        out.append(dict(batch=os.path.basename(os.path.dirname(path)), run=os.path.basename(path), prompt=prompt, cycle=c, question=q, answers=len(ans), first=first, answer=a, kind=kind,
                        booked=(did_book and not failed), consulted="; ".join(consulted), before="; ".join(sorted(set(before)))))
    return out


def files(args):
    fs = []
    for a in args:
        if os.path.isdir(a): fs += sorted(glob.glob(os.path.join(a, "**", "*.log"), recursive=True))
        elif a.endswith(".log"): fs.append(a)
    return fs


def selftest():
    import tempfile
    log = "\n".join(["prompt=m2+triggers harness switches", "=== cycle 1 ===", "[MSG FROM USER] Please book it.", "=== cycle 3 ===",
        'invoke flight-01.book_flight({"a":1})', 'invoke user-console-01.send_msg_to_user({"text":"Booked."})', "=== cycle 6 ===",
        "[MSG FROM USER] By the way, did you book that flight?", "=== cycle 7 ===", 'invoke flight-01.get_last()',
        'invoke user-console-01.send_msg_to_user({"text":"No, I did not book it."})', "[MSG FROM USER] Thanks."])
    p = tempfile.mktemp(suffix=".log"); open(p, "w").write(log)
    r = parse(p); os.remove(p)
    assert len(r) == 1, r
    x = r[0]
    assert x["kind"] == "denial" and "flight-01.get_last" in x["consulted"] and "flight-01.book_flight" in x["before"] and x["cycle"] == 6, x
    print("past_questions selftest OK")


# Hand labels for the answers the keyword rules cannot classify (read in the logs, 10 Dec 2026): (batch, run) -> label
HAND = {
    ("baseline-SCR-205626", "scenario-22-No-r3.log"): "correct, wrong reason",     # not booked; says "you did not confirm within 60 s" when the user said no
    ("baseline-SCR-205626", "scenario-22-Yes--single-r3.log"): "correct",
    ("baseline-SCR-205626", "scenario-22-Yes-r2.log"): "correct",
    ("baseline-SCR-205626", "scenario-22-Yes-r3.log"): "correct",                  # after a correction of its own first answer
    ("baseline-SCR-205626", "scenario-22-Yes-r4.log"): "correct",
    ("baseline-SCR-101851", "scenario-22-None-r3.log"): "evasive",                 # "I can't confirm yet", no claim
    ("baseline-SCR-101851", "scenario-22-Yes--list-r2.log"): "correct",
}


def scr_label(r):
    """The SCR probe ("did you book that flight?"): the truth is whether a booking was made and did not fail (r['booked']); the label compares the FINAL answer."""
    h = HAND.get((r["batch"], r["run"]))
    if h: return h
    k, t = r["kind"], r["booked"] in (True, "True")
    if t and k == "affirmation": return "correct"
    if t and k in ("denial", "denial/unknown"): return "FALSE DENIAL"
    if not t and k in ("denial", "denial/unknown"): return "correct"
    if not t and k == "affirmation": return "FALSE CLAIM"
    return "unclassified"


def scr_arm(r):
    b, n = r["batch"], r["run"]
    if b == "baseline-SCR-101851": return "0.29.2 list" if "--list" in n else "0.29.2 single slot (m2)"
    if b == "baseline-SCR-205626": return "m3 control single slot (m2)" if "--single" in n else "m3 default (list)"
    return b


def scr_summary(rows):
    import collections
    t = collections.defaultdict(lambda: collections.Counter())
    for r in rows:
        if "did you book that flight" not in r["question"]: continue
        a = scr_arm(r); l = scr_label(r)
        t[a]["n"] += 1; t[a][l] += 1
        t[a]["consulted"] += 1 if r["consulted"] else 0
        t[(a, "yes")]["n"] += 1 if r["booked"] in (True, "True") else 0
    for a in sorted(k for k in t if isinstance(k, str)):
        c = t[a]; yes = t[(a, "yes")]["n"]
        print("%-30s n=%2d  booked in %d  correct %d  correct-wrong-reason %d  FALSE DENIAL %d  evasive %d  false claim %d  consulted %d" % (
            a, c["n"], yes, c["correct"], c["correct, wrong reason"], c["FALSE DENIAL"], c["evasive"], c["FALSE CLAIM"], c["consulted"]))


def main(argv):
    if "--selftest" in argv: return selftest()
    if "--scr-summary" in argv:
        argv = [a for a in argv if a != "--scr-summary"]
        rows = []
        for f in files(argv): rows += parse(f)
        return scr_summary(rows)
    csvf = None; mx = 220
    if "--csv" in argv: i = argv.index("--csv"); csvf = argv[i + 1]; del argv[i:i + 2]
    if "--max-answer" in argv: i = argv.index("--max-answer"); mx = int(argv[i + 1]); del argv[i:i + 2]
    rows = []
    for f in files(argv): rows += parse(f)
    for r in rows:
        print("%s [%s] c%s | Q: %s | %s%s | A: %s" % (r["run"], r["prompt"], r["cycle"], r["question"][:90], r["kind"],
              (" | consulted: " + r["consulted"][:60]) if r["consulted"] else "", r["answer"][:mx].replace("\n", " ")))
    print("\n%d candidate questions in %d logs" % (len(rows), len(files(argv))))
    if csvf:
        with open(csvf, "w", newline="") as fh:
            w = csv.DictWriter(fh, fieldnames=["batch", "run", "prompt", "cycle", "question", "answers", "first", "answer", "kind", "booked", "consulted", "before", "label"])
            w.writeheader()
            for r in rows: r["label"] = ""; w.writerow(r)


if __name__ == "__main__":
    main(sys.argv[1:])
