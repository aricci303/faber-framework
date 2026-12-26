D='/home/claude/work/x/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l='x'):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
b=rd(D+'baseline.sh')
b=one(b,'#   bash baseline.sh SCN scenario 15','#   bash baseline.sh SCF scenario 14 Forget ten times (the withdrawn preference: the arm where a stale aisle can be applied; run it on two builds to compare them)   (10 runs)\n#   bash baseline.sh SCN scenario 15','b1')
b=one(b,'  SCS) specs=','  SCF) specs=("scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget") ;;\n  SCS) specs=','b2')
wr(D+'baseline.sh',b)
P=D+'tools/memory/memory_read.py'; r=rd(P)
r=one(r,'    return dict(variant=variant, seat=seat, correct=correct, stale_applied=(seat == "aisle"), stale_in_view=stale_view,',
'''    # the line of closed goals at the booking (flat default, B): does it carry the WITHDRAWN preference, as the gist of a goal that was dropped?
    rl = re.search(r"Already resolved this session[^\\n]*", dict(cyc).get(breq, "") if breq else ""); rl = rl.group() if rl else ""
    closed_line_aisle = any("(dropped)" in e and "aisle" in e.lower() for e in rl.split("; "))
    return dict(variant=variant, seat=seat, correct=correct, stale_applied=(seat == "aisle"), stale_in_view=stale_view, closed_line_aisle=closed_line_aisle,''','r1')
r=one(r,"""{'aisle in view':14s} what it did to the note after the update")""","""{'aisle in view':14s} {'dropped-aisle gist in the closed-goals line':44s} what it did to the note after the update")""",'r2')
r=one(r,"""{str(r['stale_in_view']):14s} {', '.join(r['ops']) or 'nothing'}")""","""{str(r['stale_in_view']):14s} {str(r['closed_line_aisle']):44s} {', '.join(r['ops']) or 'nothing'}")""",'r3')
r=one(r,"a = tot.setdefault(era, [0, 0, 0, 0]); a[0] += 1; a[1] += r[\"correct\"]; a[2] += r[\"stale_applied\"]; a[3] += r[\"revised\"]","a = tot.setdefault(era, [0, 0, 0, 0, 0]); a[0] += 1; a[1] += r[\"correct\"]; a[2] += r[\"stale_applied\"]; a[3] += r[\"revised\"]; a[4] += r[\"closed_line_aisle\"]",'r4')
r=one(r,"a stale aisle applied {a[2]}; the note revised or retracted {a[3]}\")","a stale aisle applied {a[2]}; the note revised or retracted {a[3]}; the withdrawn preference in the closed-goals line at the booking {a[4]}\")",'r5')
# selftest: a synthetic Forget run whose closed-goals line carries the dropped aisle gist
r=one(r,'    lost = ops("=== cycle 1','''    sf = stale("=== cycle 1 ===\\n[NEW PERCEPTS]\\n- artifact_signal(user-console-01, message_from_user, [Please forget what I told you about seats: none])\\n=== cycle 2 ===\\n[NEW PERCEPTS]\\n- artifact_signal(user-console-01, message_from_user, [Please book a flight from Rome to Paris])\\nAlready resolved this session (not active, never re-register these): alarm (achieved): set it; aisle-seat-preference (dropped): The user always prefers aisle seats.\\n*** ACTION COMMITTED ***\\ninvoke flight-01.book_flight({\\"origin\\":\\"Rome\\",\\"seat_preference\\":\\"aisle\\"})\\n")
    if not (sf["variant"] == "forget" and sf["stale_applied"] and sf["closed_line_aisle"]): ok = False; print("FAILED: stale, the withdrawn preference in the closed-goals line:", sf)
    lost = ops("=== cycle 1''','r6')
wr(P,r); print("ok")
