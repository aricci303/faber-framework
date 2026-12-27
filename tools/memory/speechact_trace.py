#!/usr/bin/env python3
"""Shows, message by message, how the agent READ each user message and what it made of it (scenario 30, SpeechActsFull; also usable on 29).

For each message from the user: the text, the agent's own account of it (its Delta, or the mental-flow state it wrote in the cycle that perceived the message: the interpretation, in its words), the changes to its goals and
triggers, the actions it committed (operations, notes, replies) in that cycle and in the following cycles until the next message arrives, and its replies to the user.
The reading of each act (which speech act it was, what it created) is the agent's; the label "expected" is from SPF_EXPECT and is for the reader to compare.

usage: speechact_trace.py LOG [--width W] [--delta N]     |     speechact_trace.py --selftest
"""
import re, sys, textwrap

def cycles(path):
    t = open(path, encoding="utf-8", errors="replace").read()
    parts = re.split(r"(?m)^=== cycle (\d+) ===\n", t)
    return [(int(parts[i]), parts[i + 1]) for i in range(1, len(parts), 2)]

SIG = re.compile(r"artifact_signal\(user-console-01, message_from_user, \[(.*?)\]\) \[at (?:\d{4}-\d\d-\d\d )?(\d\d:\d\d:\d\d)")

def per_cycle(b):
    msgs = SIG.findall(b)
    d = re.search(r"(?m)^Delta: (.*?)(?=\n\*\*\* )", b, re.S)
    ic = re.search(r"\*\*\* INTENTION CHANGES \*\*\*\n(.*?)\n\*\*\* ACTION", b, re.S)
    ac = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)\n\*\*\* LLM CALL", b, re.S)
    st = re.search(r"\[MENTAL FLOW STATE\]\n(.*?)\n\*\*\* INTENTION CHANGES", b, re.S)
    reading = d.group(1) if d else (st.group(1) if st else "")
    return msgs, reading.replace("\n", " "), (ic.group(1).strip() if ic else ""), (ac.group(1).strip() if ac else "")

def goals_of(ic):
    out = []
    for m in re.finditer(r"- goal id: ([\w-]+)", ic): out.append(m.group(1))
    return [g for g in out if g != "serve-user"]

def summarize(action):
    out = []
    for line in action.split("\n"):
        m = re.match(r"invoke ([\w-]+)\.(\w+)\((.*)\)\s*$", line)
        if not m: continue
        art, op, args = m.groups()
        if op == "send_msg_to_user":
            t = re.search(r'"text":"(.*)"', args); out.append("SAYS      " + (t.group(1) if t else args)[:300])
        elif op == "write_note": out.append("NOTE      " + args[:200])
        elif op == "book_flight": out.append("BOOKS     " + args[:160])
        elif op in ("list_available_dates", "set_alarm", "query_episodes", "get_manual", "recall", "read_episode"): out.append("CALLS     %s.%s %s" % (art, op, args[:100]))
        else: out.append("INVOKES   %s.%s %s" % (art, op, args[:120]))
    return out

def trace(path, width=110, dmax=700):
    cs = cycles(path)
    cur = None
    print("=" * 110); print(path)
    for n, b in cs:
        msgs, delta, ic, ac = per_cycle(b)
        for text, at in msgs:
            print("\n" + "-" * 110)
            print("USER %s  \"%s\"" % (at, text))
            cur = n
            if delta:
                print("  reading (cycle %d, the agent's own words):" % n)
                for l in textwrap.wrap(delta[:dmax] + ("..." if len(delta) > dmax else ""), width): print("     " + l)
        if cur is None: continue
        gs = goals_of(ic)
        if gs: print("  [cycle %d] goals/intentions touched: %s" % (n, ", ".join(sorted(set(gs)))))
        for s in summarize(ac): print("  [cycle %d] %s" % (n, s))
    t = open(path, encoding="utf-8", errors="replace").read()
    tr = re.search(r"(?m)^\[TRUTH\] (.*)$", t)
    print("\n" + "=" * 110); print("[TRUTH]", tr.group(1) if tr else "(none)")

def selftest():
    import tempfile, os
    p = os.path.join(tempfile.mkdtemp(), "x.log")
    open(p, "w").write('=== cycle 1 ===\n[NEW PERCEPTS]\n- artifact_signal(user-console-01, message_from_user, [hello]) [at 10:00:00, 1 s ago]\n*** MIND STATE ***\nDelta: a greeting, no task.\n*** INTENTION CHANGES ***\n(none)\n*** ACTION COMMITTED ***\ninvoke user-console-01.send_msg_to_user({"text":"Hi"})\n*** LLM CALL ***\n[TRUTH] bookings=[] failed=[]\n')
    import io, contextlib
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf): trace(p)
    o = buf.getvalue()
    assert 'USER 10:00:00  "hello"' in o and "a greeting" in o and "SAYS      Hi" in o and "bookings=[]" in o, o
    print("speechact_trace selftest OK")

if __name__ == "__main__":
    a = sys.argv[1:]
    if "--selftest" in a: selftest()
    else:
        w = int(a[a.index("--width") + 1]) if "--width" in a else 110
        d = int(a[a.index("--delta") + 1]) if "--delta" in a else 700
        trace([x for x in a if not x.startswith("--") and not x.isdigit()][0], w, d)
