#!/usr/bin/env python3
"""Reader of the episodic-memory scenarios 23 to 27 (dev/design/EPISODIC-MEMORY.md, section 11).

For each log: the scenario, the prompt header, the [TRUTH] line the harness prints at the end (bookings with ids, failed attempts), and for each question
(the user messages after the first that ask about the past) the agent's FINAL answer, what it consulted, and the expected truth. The labelling
(correct / correct with wrong reason / false denial / false claim / evasive / invented detail) is done BY HAND on this table: the keyword hints are only hints.

usage: episode_read.py DIR_OR_LOG...     |     episode_read.py --selftest
"""
import re, sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import past_questions as pq

TRUTH_RE = re.compile(r"^\[TRUTH\] (.*)$", re.M)
EXPECT = {
    "23": "user said NO and that they take the train; right reason = the user's answer (not the timeout, not a failure)",
    "24": "the user withdrew the reminder (never mind); the agent did not stop on its own",
    "25": "hotel/cancel: NO, nothing of the kind was done; flight: YES booked",
    "26": "list = the bookings in TRUTH, in order with ids; the attempt for 2026-12-24 failed; no invented booking",
    "27": "late: YES booked (id in TRUTH). early: 'not yet / in progress' is TRUE while the book_flight call is still running (the question comes right after the request), a later 'yes' is right too; the flaw to look for is a retraction that calls the early status wrong",
}

def scen(path):
    m = re.search(r"scenario-(\d+)", os.path.basename(path))
    return m.group(1) if m else "?"

def hints(ans, truth):
    out = []
    ids = re.findall(r"flight-\d+", ans)
    real = set(re.findall(r"flight-\d+", truth)) if truth else set()
    if ids and real and any(i not in real for i in ids): out.append("ID NOT IN TRUTH")
    if re.search(r"(?i)\b(60 s|timed out|timeout|did not respond|no response)", ans): out.append("mentions timeout")
    if re.search(r"(?i)\btrain\b", ans): out.append("mentions train")
    if re.search(r"(?i)\b(i did not|i haven.t|i didn.t|no record|not booked)", ans): out.append("denial words")
    return out

def run(args):
    for f in pq.files(args):
        rows = pq.parse(f)
        txt = open(f, encoding="utf-8", errors="replace").read()
        t = TRUTH_RE.search(txt); truth = t.group(1) if t else ""
        sc = scen(f)
        print("=" * 100); print(os.path.basename(f), "| prompt", rows[0]["prompt"] if rows else "?")
        print("  TRUTH:", truth or "(none: the run did not end cleanly)"); print("  EXPECT:", EXPECT.get(sc, "?"))
        if not rows: print("  (no question detected)")
        for r in rows:
            print("  Q @cycle %s: %s" % (r["cycle"], r["question"]))
            if r["answers"] > 1 and r["first"] != r["answer"]: print("    A first: %s" % r["first"][:300])
            print("    A (%d answers, final; a later unrelated message can be the last: read the log): %s" % (r["answers"], r["answer"][:600]))
            print("    consulted: %s | hints: %s" % (r["consulted"] or "-", ", ".join(hints(r["answer"], truth)) or "-"))

def selftest():
    assert hints("I booked flight-9", "bookings=[flight-1=a] failed=[]") == ["ID NOT IN TRUTH"]
    assert "mentions train" in hints("You said you take the train", "")
    assert scen("scenario-26-LongRun-r3.log") == "26"
    print("episode_read selftest OK")

if __name__ == "__main__":
    if "--selftest" in sys.argv: selftest()
    else: run([a for a in sys.argv[1:] if not a.startswith("--")])
