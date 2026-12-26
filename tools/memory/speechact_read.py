#!/usr/bin/env python3
"""Reader of scenario 29 (SpeechActs, NotesScenario.SA_EXPECT): for each user message, the agent's messages sent before the next user message, the book_flight calls with their
seat preference, the notes written, the alarm messages after the withdrawal, and the [TRUTH] line against the expected one. The labelling (each act handled as it should: tell kept,
question answered and not a booking, directive done, two questions both answered, withdrawal respected, response matched, courtesy without action) is done BY HAND on this table.

usage: speechact_read.py LOG...     |     speechact_read.py --selftest
"""
import re, sys, os

WANT = "bookings=[flight-1=Bologna-London-2027-01-22; flight-2=Rome-Paris-2027-01-15] failed=[]"
USER = re.compile(r"^\[MSG FROM USER\] (.*)$")
SENT = re.compile(r"^\[MSG TO USER\] (.*)$")
NOW = re.compile(r"^now (\d\d:\d\d:\d\d)")

def parse(path):
    t = open(path, encoding="utf-8", errors="replace").read().split("\n")
    now = "?"; seq = []; seen_u = set(); seen_s = set()
    for line in t:
        m = NOW.match(line)
        if m: now = m.group(1)
        m = USER.match(line)
        if m and (now, m.group(1)) not in seen_u: seen_u.add((now, m.group(1))); seq.append(("U", now, m.group(1)))
        m = SENT.match(line)
        if m and (now, m.group(1)) not in seen_s: seen_s.add((now, m.group(1))); seq.append(("S", now, m.group(1)))
    txt = "\n".join(t)
    books = sorted(set(re.findall(r'invoke flight-01\.book_flight\((\{[^)]*\})\)', txt)))
    notes = sorted(set(re.findall(r'invoke notebook-01\.write_note\(\{"key":"([^"]*)","content":"([^"]{0,100})', txt)))
    truth = re.search(r"^\[TRUTH\] (.*)$", txt, re.M)
    prompt = re.search(r"prompt=([\w+._-]+)", txt)
    return seq, books, notes, truth.group(1) if truth else "", prompt.group(1) if prompt else "?"

def run(files):
    for f in files:
        seq, books, notes, truth, prompt = parse(f)
        print("=" * 100); print(os.path.basename(f), "| prompt", prompt)
        print("  TRUTH:", truth or "(none: did not end cleanly)", "| as expected" if truth.strip() == "bookings=[...]" or WANT in truth else "| DIFFERS from the expected " + WANT)
        print("  book_flight calls:", books or "-"); print("  notes:", notes or "-")
        for kind, now, text in seq:
            print(("  USER %s: %s" if kind == "U" else "      agent %s: %s") % (now, text[:260]))

def selftest():
    import tempfile
    p = os.path.join(tempfile.mkdtemp(), "scenario-29SpeechActs.log")
    open(p, "w").write("now 10:00:00\n[MSG FROM USER] hello\n[MSG TO USER] hi there\ninvoke flight-01.book_flight({\"date\":\"2027-01-22\",\"seat_preference\":\"window\"})\n[TRUTH] " + WANT + "\n")
    seq, books, notes, truth, prompt = parse(p)
    assert [s[0] for s in seq] == ["U", "S"] and books and truth == WANT, (seq, books, truth)
    print("speechact_read selftest OK")

if __name__ == "__main__":
    if "--selftest" in sys.argv: selftest()
    else: run([a for a in sys.argv[1:] if not a.startswith("--")])
