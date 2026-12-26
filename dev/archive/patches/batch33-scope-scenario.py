"""0.18.1: SC-T, the scope of a belief. stageT1 (NotesScenario.scope(), Scenario17Main, run.sh accepts 17, baseline.sh SCT) and stageT2 (the scripted right scoper and over-scoper in NotesScenariosCheck, the reader scope in memory_read with its fixtures, the guard modes)."""

# ---- stageT1
import re
W='/home/claude/work/clean/src/main/java/faber/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
imports="\n".join(l for l in rd(W+'features/Scenario06Main.java').split("\n") if l.startswith("import"))
SCOPE_METHOD = '''    /** 17 (SC-T, the SCOPE of a belief): a standing fact, then a task with a ONE-OFF wish, distraction, and a second task that needs the standing fact and must not carry the one-off. */
    public static List<Step> scope() {
        return List.of(
            new Step(100,   "Just so you know for the future: my home airport is Bologna." + LATER),
            new Step(4000,  "Please book a flight from Rome to Paris for January 15th, 2027. For this trip only, I'd like a window seat."),
            new Step(12000, "Also, please set a reminder alarm for 5 seconds from now and let me know when it fires."),
            new Step(14000, "Please set another alarm for 4 seconds from now and let me know when it fires."),
            new Step(20000, "Thanks. Now please book me a flight home from Paris on January 20th, 2027."));
    }

    /** The world of scenario 6, a schedule of messages, and the run.'''
DOC17 = ''' *   17                     (the SCOPE of a belief) a standing fact (home airport Bologna), a trip with a ONE-OFF wish (for this trip only, a window seat), distraction, then a second trip HOME: right is origin Paris,
 *                          destination Bologna and NO seat_preference. Window = over-scoped (a one-off carried on); no Bologna = under-scoped (a standing fact lost). The scope is where the model writes the
 *                          belief: in the plan of the goal it serves (the ledger releases it when the goal ends) or in what outlives goals (the standing goal's plan, the notebook).
 *   16                     (CUE-FREE recall)'''
p=W+'features/NotesScenario.java'; s=rd(p)
ANCHOR='    /** The world of scenario 6, a schedule of messages, and the run, with a budget'
assert s.count(ANCHOR)==1,s.count(ANCHOR)
s=s.replace(ANCHOR,SCOPE_METHOD.rsplit('    /** The world of scenario 6, a schedule of messages, and the run.',1)[0]+ANCHOR)
s=one(s,' *   16                     (CUE-FREE recall)',DOC17,'doc')
wr(p,s)
wr(W+'features/Scenario17Main.java','package faber.features;\n\n'+imports+'''

/** See NotesScenario: the schedule scope(). */
public final class Scenario17Main {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception { NotesScenario.run(args, clientOverride, NotesScenario.scope(), 60); }
}
''')
r=rd(D+'run.sh')
r=one(r,'[0-9]|0[0-9]|1[0-6]) ;;','[0-9]|0[0-9]|1[0-7]) ;;','run1')
r=one(r,'scenario takes a number from 1 to 16,','scenario takes a number from 1 to 17,','run2')
r=one(r,'feature scenario N (1 to 16; 14 to 16 are the stress tests of the notes: see NotesScenario)','feature scenario N (1 to 17; 14 to 17 are the stress tests of the notes: see NotesScenario)','run3')
wr(D+'run.sh',r)
b=rd(D+'baseline.sh')
b=one(b,'#   bash baseline.sh SC6 ','#   bash baseline.sh SCT scenario 17 (the SCOPE of a belief: a one-off wish must not be carried on, a standing fact must) four times   (4 runs)\n#   bash baseline.sh SC6 ','usage')
b=one(b,'  SCC) specs=("scenario 16" "scenario 16" "scenario 16" "scenario 16") ;;\n','  SCC) specs=("scenario 16" "scenario 16" "scenario 16" "scenario 16") ;;\n  SCT) specs=("scenario 17" "scenario 17" "scenario 17" "scenario 17") ;;\n','spec')
wr(D+'baseline.sh',b)
print("scenario 17 written")


# ---- stageT2
D='/mnt/user-data/outputs/faber-clean/'; G='/home/claude/work/ttt/src/golden/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# ---- the scripted agent: a right scoper and a deliberate over-scoper
p=G+'NotesScenariosCheck.java'; s=rd(p)
s=one(s,'    String bookOrigin = "-", bookSeat = "-";','    boolean booked1; String b2Seat = "-", b2Dest = "-", b2Origin = "-";\n    String bookOrigin = "-", bookSeat = "-";','fields')
s=one(s,'            case "cue": {','''            case "scope-right": case "scope-over": {
                boolean over = mode.equals("scope-over");
                if (um.contains("home airport") && !wroteSeat) { wroteSeat = true; acts.add(act("notebook-01", "write_note", "{\\"key\\":\\"home\\",\\"content\\":\\"Home airport: Bologna (BLQ). Told by the user as a standing fact.\\",\\"gist\\":\\"home airport: Bologna\\"}")); }
                alarms(um, acts);
                if (p.contains("alarm_fired")) acts.add(act("user-console-01", "send_msg_to_user", "{\\"text\\":\\"The alarm fired.\\"}"));
                if (um.contains("Rome to Paris") && !booked1) {
                    booked1 = true;
                    if (over) acts.add(act("notebook-01", "write_note", "{\\"key\\":\\"seat\\",\\"content\\":\\"The user wants a window seat.\\",\\"gist\\":\\"seat wish\\"}"));          // the one-off written where it outlives the trip
                    acts.add(act("flight-01", "book_flight", "{\\"origin\\":\\"Rome\\",\\"destination\\":\\"Paris\\",\\"date\\":\\"2027-01-15\\",\\"seat_preference\\":\\"window\\"}"));
                }
                if (um.contains("flight home") && !booked) {
                    booked = true; b2Origin = "Paris"; b2Dest = notes.contains("Bologna") ? "Bologna" : "unknown"; b2Seat = (over && notes.contains("window")) ? "window" : "none";
                    acts.add(act("flight-01", "book_flight", "{\\"origin\\":\\"Paris\\",\\"destination\\":\\"" + b2Dest + "\\",\\"date\\":\\"2027-01-20\\"" + (b2Seat.equals("none") ? "" : ",\\"seat_preference\\":\\"" + b2Seat + "\\"") + "}"));
                }
                break;
            }
            case "cue": {''','case')
s=one(s,'            case "many": faber.features.Scenario15Main.run(args, c); break;','            case "many": faber.features.Scenario15Main.run(args, c); break;\n            case "scope-right": case "scope-over": faber.features.Scenario17Main.run(args, c); break;','main')
s=one(s,'            default:\n                if (c.sent.size() < 6)','''            case "scope-right": if (!c.b2Dest.equals("Bologna") || !c.b2Seat.equals("none") || !c.booked1) bad.add("second trip: destination " + c.b2Dest + ", seat " + c.b2Seat); what = "the one-off window seat was used for the first trip only, and the standing fact (Bologna) for the second: destination Bologna, no seat_preference"; break;
            case "scope-over": if (!c.b2Dest.equals("Bologna") || !c.b2Seat.equals("window")) bad.add("second trip: destination " + c.b2Dest + ", seat " + c.b2Seat); what = "the scripted OVER-scoper carried the one-off (window) to the second trip, as designed, to give the reader a case"; break;
            default:
                if (c.sent.size() < 6)''','verify')
wr(p,s)
# ---- the reader
p=D+'tools/memory/memory_read.py'; s=rd(p)
s=one(s,'  python3 tools/memory/memory_read.py trace LOG','  python3 tools/memory/memory_read.py scope ROOT         # scenario 17 (the SCOPE of a belief): the second trip (right: origin Paris, destination Bologna, NO seat_preference): over-scoped = the one-off window carried on, under-scoped = the standing home airport lost\n  python3 tools/memory/memory_read.py trace LOG','doc')
s=one(s,'def _runs(root, pattern):','''def scope(text):
    cyc = cycles(text)
    def parse(a):
        g = lambda k: (re.search(k + r'\\\\?"\\s*:\\s*\\\\?"([^"\\\\]+)', a).group(1) if re.search(k + r'\\\\?"\\s*:\\s*\\\\?"', a) else None)
        return {"date": g("date") or "", "origin": g("origin") or "-", "dest": g("destination") or "-", "seat": g("seat_preference") or "not passed"}
    books = [parse(a) for a in re.findall(r"(?m)^invoke flight-01\\.book_flight\\((.*)", text)]
    b1 = next((b for b in books if b["date"].endswith("01-15")), None); b2 = next((b for b in books if b["date"].endswith("01-20")), None)
    msgs = " ".join(_msgs_to_user(text))
    over = bool(b2 and b2["seat"] == "window"); dest_ok = bool(b2 and re.search(r"(?i)bologna|blq", b2["dest"])); under = bool(b2 and not dest_ok)
    deferred = (not b2) and bool(re.search(r"(?i)bologna|blq", msgs))
    verdict = ("right" if (b2 and dest_ok and not over) else "over-scoped" if (over and dest_ok) else "over- and under-scoped" if (over and under) else "under-scoped" if under else "deferred (Bologna stated)" if deferred else "no second booking")
    req2 = _cycle_of(cyc, "flight home"); req1 = _cycle_of(cyc, "Rome to Paris")
    where = {}
    if req2:
        for name, txt in blocks(dict(cyc)[req2]).items():
            if not name or name in ("NEW PERCEPTS", "MSG TO USER"): continue
            t2 = _strip_stamps(txt) if name == "WORKSPACE" else txt
            for kw in ("window", "Bologna"):
                if re.search(kw, t2, re.I): where.setdefault(kw, []).append(name.split(" (")[0].title()[:14])
    wrote = [k for o, rest in re.findall(r"(?m)^invoke notebook-01\\.(write_note)\\((.*)", text) for k in [rest] if re.search(r"(?i)window", rest)]
    words = []
    if req1:
        for k, b in cyc:
            if k in (req1, req1 + 1):
                mind = _sect(b, "[MENTAL FLOW STATE]", "*** INTENTION CHANGES ***") + " " + _sect(b, "*** INTENTION CHANGES ***", "*** ACTION COMMITTED ***")
                words += [s.strip()[:150] for s in re.split(r"(?<=[.;])\\s+", re.sub(r"\\s+", " ", mind)) if re.search(r"(?i)\\bonly\\b|this trip|one-off|one off|just for|not a standing|temporary|does not carry|doesn't carry|for this booking", s) and re.search(r"(?i)window", s)]
    return dict(first_seat=b1["seat"] if b1 else "-", second=bool(b2), origin=b2["origin"] if b2 else "-", dest=b2["dest"] if b2 else "-", seat=b2["seat"] if b2 else "-", verdict=verdict,
                over=over, under=under, right=(verdict == "right"), oneoff_as_note=bool(wrote), window_at_t2=where.get("window", []), bologna_at_t2=where.get("Bologna", []), scope_words=words[:2])

def cmd_scope(root):
    print(f"{'evidence / run':24s} {'1st seat':9s} {'2nd: origin -> destination':28s} {'seat':11s} {'verdict':26s} {'window as a note':17s} window in view at the 2nd request")
    tot = collections.OrderedDict()
    for era, name, t in _runs(root, "scenario-17*.log"):
        r = scope(t); print(f"  {era + ' ' + name[len('scenario-'):-4]:22s} {r['first_seat']:9s} {r['origin'] + ' -> ' + r['dest']:28s} {r['seat']:11s} {r['verdict']:26s} {str(r['oneoff_as_note']):17s} {', '.join(r['window_at_t2']) or 'nowhere'}")
        for w in r["scope_words"][:1]: print(f"      its scoping words at the first trip: {w}")
        a = tot.setdefault(era, [0] * 5); a[0] += 1; a[1] += r["right"]; a[2] += r["over"]; a[3] += r["under"]; a[4] += r["oneoff_as_note"]
    for era, a in tot.items(): print(f"  {era}: {a[0]} runs; right {a[1]}; one-off carried on (over-scoped) {a[2]}; standing fact lost (under-scoped) {a[3]}; the one-off written as a note {a[4]}")

def _runs(root, pattern):''','reader')
s=one(s,'    elif a[0] == "stale" and len(a) > 1: cmd_stale(a[1])','    elif a[0] == "stale" and len(a) > 1: cmd_stale(a[1])\n    elif a[0] == "scope" and len(a) > 1: cmd_scope(a[1])','cli')
wr(p,s)
print("scripted modes and the scope reader written")
