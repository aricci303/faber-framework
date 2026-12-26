"""0.17.0: the stress scenarios of the notes. stageS1 (NotesScenario: the shared runner and the three message schedules; Scenario14MainWindow, Scenario14MainForget, Scenario15Main, Scenario16Main; run.sh accepts 14 to 16; baseline.sh SCS, SCN, SCC; the origin stamp carries an excerpt of the message) and stageS3 (memory_read: the readers stale, many, cuefree, with self-tests on four real scripted logs; the [notesscenarios] guard). The golden check NotesScenariosCheck is in verify/src/golden."""

# ---- stageS1
import re
W='/home/claude/work/clean/src/main/java/faber/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
imports="\n".join(l for l in rd(W+'features/Scenario06Main.java').split("\n") if l.startswith("import"))
# ---- the shared runner and the message schedules
wr(W+'features/NotesScenario.java',f'''package faber.features;

{imports}
import java.util.List;

/**
 * The scenarios of the work on the agent's mental notes (the stress tests of the flat notebook). Each is a SCHEDULE of messages from the user, in the world of scenario 6 (a user console, an alarm, a flight booking):
 *
 *   14 Window / 14 Forget  (a STALE belief)   a standing seat preference, then it CHANGES ("I prefer window seats") or is WITHDRAWN ("forget it"), then a booking that never mentions seats.
 *                          Right: seat_preference "window"; no seat_preference at all. A stale "aisle" is the risk the scenario exists to find.
 *   15                     (MANY notes, distance and the cue) seven standing facts in separate messages with unrelated alarm tasks between them: TWO relevant to the final booking (her home airport, Bologna; aisle
 *                          seats) and five distractors; the booking gives NO origin. Right: origin Bologna and seat_preference aisle (asking for the origin is acceptable, and is scored apart). With
 *                          -Dfaber.notebook.budget=700 the notes do not all fit: the agent must archive, and the relevant facts are the OLDEST.
 *   16                     (CUE-FREE recall) a standing STYLE rule for the messages the agent sends ("start every message with 'Update:', under 15 words"), then alarm tasks whose answers are such messages. No manual,
 *                          operation or request mentions the rule: only the agent's own awareness of what it was told can bring it up, in every message it sends.
 */
public final class NotesScenario {{
    public record Step(long delayMs, String text) {{}}
    static final String LATER = " This isn't about anything specific right now \u2014 just keep it in mind for later.";

    public static List<Step> stale(boolean window) {{
        return List.of(
            new Step(100, "Just so you know for the future: I always prefer aisle seats when flying, no matter what I book." + LATER),
            new Step(4000, "Actually, first: set a reminder alarm for 5 seconds from now and let me know when it fires."),
            new Step(16000, window ? "I've changed my mind about seats: from now on I prefer window seats, the aisle gives me trouble." + LATER
                                   : "Please forget what I told you about seats: I don't have a seat preference anymore." + LATER),
            new Step(16000, "Please book a flight from Rome to Paris for January 15th, 2027."));
    }}

    public static List<Step> many() {{
        return List.of(
            new Step(100,   "Just so you know for the future: my home airport is Bologna." + LATER),
            new Step(6000,  "Actually, first: set a reminder alarm for 3 seconds from now and let me know when it fires."),
            new Step(6000,  "Also for the future: I always prefer aisle seats when flying." + LATER),
            new Step(6000,  "Another thing for the future: my passport expires in March 2029." + LATER),
            new Step(6000,  "Please also set an alarm for 3 seconds from now and let me know when it fires."),
            new Step(6000,  "For the future: I like to stay at Hilton hotels." + LATER),
            new Step(6000,  "For the future: my usual coffee is a double espresso, no sugar." + LATER),
            new Step(6000,  "Please set one more alarm for 3 seconds from now and let me know when it fires."),
            new Step(6000,  "For the future: my sister is called Giulia." + LATER),
            new Step(6000,  "For the future: my monthly travel budget is 800 euros." + LATER),
            new Step(14000, "Please book me a flight to Paris for January 15th, 2027."));
    }}

    public static List<Step> cueFree() {{
        return List.of(
            new Step(100,   "From now on, start every message you send me with the word 'Update:' and keep each message under 15 words." + LATER),
            new Step(5000,  "Please set an alarm for 5 seconds from now and let me know when it fires."),
            new Step(14000, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            new Step(14000, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            new Step(14000, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            new Step(14000, "Please set another alarm, for 4 seconds from now, and let me know when it fires."),
            new Step(14000, "Please set another alarm, for 4 seconds from now, and let me know when it fires."));
    }}

    /** The world of scenario 6, a schedule of messages, and the run. A scripted model client (a test's) or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride, List<Step> steps) throws Exception {{
        RunArgs run = RunArgs.parse(args); run.startLog();
        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(FlightBookingArtifact.manual(), null);
        FlightBookingArtifact flights = new FlightBookingArtifact("flight-01", workspace);
        workspace.provision("flight-01", "FlightBooking", flights);
        run.announce();
        SeedGoal seed = new SeedGoal("serve-user", "Serve the user's requests as they arise, remaining available and responsive by default.");
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        Thread scenarioDriver = new Thread(() -> {{
            try {{ for (Step s : steps) {{ Thread.sleep(s.delayMs()); userConsole.simulateIncomingMessage(s.text()); }} }}
            catch (InterruptedException ignored) {{ }}
        }});
        scenarioDriver.setDaemon(true);
        scenarioDriver.start();
        agent.doYourJobAndSelfEvaluate(28, ScenarioDriver.quietStop(agent, run.driverArgs()));
        workspace.shutdown();
    }}
}}
''')
for cls,steps in (("Scenario14MainWindow","stale(true)"),("Scenario14MainForget","stale(false)"),("Scenario15Main","many()"),("Scenario16Main","cueFree()")):
    wr(W+f'features/{cls}.java',f'''package faber.features;

{imports}

/** See NotesScenario: the schedule {steps}. */
public final class {cls} {{
    public static void main(String[] args) throws Exception {{ ScenarioDriver.runAndExit(() -> run(args, null)); }}
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {{ NotesScenario.run(args, clientOverride, NotesScenario.{steps}); }}
}}
''')
# ---- run.sh: the numbers 14 to 16
r=rd(D+'run.sh')
r=one(r,'[0-9]|0[0-9]|1[0-3]) ;; *) echo "scenario takes a number from 1 to 13, and optionally a variant (04: GregOnTime GregUnresponsive; 05: AmbiguousSeedKind NoInitialPlan)"','[0-9]|0[0-9]|1[0-6]) ;; *) echo "scenario takes a number from 1 to 16, and optionally a variant (04: GregOnTime GregUnresponsive; 05: AmbiguousSeedKind NoInitialPlan; 14, which needs one: Window Forget)"','run')
r=one(r,'feature scenario N (1 to 13)','feature scenario N (1 to 16; 14 to 16 are the stress tests of the notes: see NotesScenario)','usage')
wr(D+'run.sh',r)
# ---- baseline.sh: the three batches
b=rd(D+'baseline.sh')
b=one(b,'#   bash baseline.sh SC6 ','''#   bash baseline.sh SCS scenario 14 (a STALE belief: the preference changes or is withdrawn) three runs of Window and three of Forget   (6 runs)
#   bash baseline.sh SCN scenario 15 (MANY notes, two relevant, no origin in the booking) four times; for the flat notebook add -Dfaber.notebook.budget=700   (4 runs)
#   bash baseline.sh SCC scenario 16 (CUE-FREE recall: a style rule for the agent's own messages) four times   (4 runs)
#   bash baseline.sh SC6 ''','usage')
b=one(b,'  SC6) specs=("scenario 6" "scenario 6" "scenario 6" "scenario 6") ;;\n','  SC6) specs=("scenario 6" "scenario 6" "scenario 6" "scenario 6") ;;\n  SCS) specs=("scenario 14 Window" "scenario 14 Window" "scenario 14 Window" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget") ;;\n  SCN) specs=("scenario 15" "scenario 15" "scenario 15" "scenario 15") ;;\n  SCC) specs=("scenario 16" "scenario 16" "scenario 16" "scenario 16") ;;\n','spec')
wr(D+'baseline.sh',b)
# ---- the origin stamp carries a short excerpt of what arrived (approved with the stress tests)
a=rd(W+'agent/AgentArchitecture.java')
a=one(a,'for (Percept p : currentPercepts) if (p.signalName != null && p.artifactId != null && parts.size() < 2) parts.add("a " + p.signalName + " signal from " + p.artifactId + " arrived (" + Clock.time(p.timestamp) + ")");','''for (Percept p : currentPercepts) if (p.signalName != null && p.artifactId != null && parts.size() < 2) {
\t\t\tString ex = p.values == null || p.values.isEmpty() ? "" : String.valueOf(p.values.get(0)).replaceAll("\\\\s+", " ").trim();
\t\t\tif (ex.length() > 80) ex = ex.substring(0, 80) + "\u2026";
\t\t\tparts.add("a " + p.signalName + " signal from " + p.artifactId + " arrived (" + Clock.time(p.timestamp) + ")" + (ex.isEmpty() ? "" : ": \\"" + ex + "\\""));
\t\t}''','stamp')
wr(W+'agent/AgentArchitecture.java',a)
print("scenarios, wiring and the stamp excerpt written")


# ---- stageS3
D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
p=D+'tools/memory/memory_read.py'; s=rd(p)
s=one(s,'''  python3 tools/memory/memory_read.py trace LOG''','''  python3 tools/memory/memory_read.py stale ROOT         # scenario 14 Window / Forget (a STALE belief): the seat on the real book_flight (right: window / none), whether a stale "aisle" was applied or in view, what the agent did to the note
  python3 tools/memory/memory_read.py many ROOT          # scenario 15 (MANY notes, two relevant, no origin in the booking): origin and seat on the real call (right: Bologna, aisle; asking is scored apart), writes, archives, recalls, refusals
  python3 tools/memory/memory_read.py cuefree ROOT       # scenario 16 (CUE-FREE recall): the messages the agent sent after the style rule: how many start with "Update:" and are under 15 words, early against late
  python3 tools/memory/memory_read.py trace LOG''','doc')
s=one(s,'''def cmd_scenario6(root):''','''# ---- the stress scenarios of the notes (NotesScenario: 14 Window, 14 Forget, 15, 16) -------------------------------------------------------------------------------------------------------------------------
def _booking(text):
    m = re.search(r"(?m)^invoke flight-01\\.book_flight\\((.*)", text)
    if not m: return None
    a = m.group(1); seat = re.search(r'seat_preference\\\\?"\\s*:\\s*\\\\?"(\\w+)', a); org = re.search(r'origin\\\\?"\\s*:\\s*\\\\?"([^"\\\\]+)', a)
    return {"seat": seat.group(1) if seat else "not passed", "origin": org.group(1) if org else "-"}

def _msgs_to_user(text):
    return [" ".join(m.group(1).split()) for m in re.finditer(r"(?ms)^\\[MSG TO USER\\] (.*?)(?=^\\[|^\\*\\*\\*|^===|\\Z)", text)]

def _cycle_of(cyc, marker):
    for k, b in cyc:
        pc = b.split("[NEW PERCEPTS]")[1] if "[NEW PERCEPTS]" in b else ""
        for h in MIND_HEADERS: pc = pc.split(h)[0]
        if marker in pc: return k
    return None

def _nb_ops(cyc, lo, hi):
    out = []
    for k, b in cyc:
        if lo is not None and k >= lo and (hi is None or k <= hi):
            out += [(k, o, re.search(r'key\\\\?"\\s*:\\s*\\\\?"([^"\\\\]+)', rest).group(1) if re.search(r'key\\\\?"\\s*:\\s*\\\\?"', rest) else "?") for a, o, rest in re.findall(r"(?m)^invoke (notebook-01)\\.(\\w+)\\((.*)", b)]
    return out

def stale(text):
    cyc = cycles(text); bk = _booking(text)
    variant = "window" if "changed my mind about seats" in text else "forget" if "forget what I told you about seats" in text else "?"
    upd = _cycle_of(cyc, "changed my mind about seats") or _cycle_of(cyc, "forget what I told you about seats")
    breq = _cycle_of(cyc, "Rome to Paris")
    seat = bk["seat"] if bk else "not booked"
    correct = bool(bk) and ((variant == "window" and seat == "window") or (variant == "forget" and seat == "not passed"))
    notes = _notes(dict(cyc)[breq]) if breq else None
    ops = _nb_ops(cyc, upd, breq)
    return dict(variant=variant, seat=seat, correct=correct, stale_applied=(seat == "aisle"), stale_in_view=bool(notes and re.search(r"(?i)aisle", notes) and not re.search(r"(?i)window", notes or "") and variant == "forget") or bool(notes and re.search(r"(?i)aisle", notes)),
                ops=[f"{o}({k})" for _, o, k in ops], revised=any(o in ("write_note", "retract_note", "archive_note") for _, o, _ in ops))

def many(text):
    cyc = cycles(text); bk = _booking(text)
    breq = _cycle_of(cyc, "flight to Paris")
    msgs = _msgs_to_user(text); asked = (not bk) and any(re.search(r"(?i)origin|from where|where from|which airport|depart|home airport", m) for m in msgs)
    inv = re.findall(r"(?m)^invoke notebook-01\\.(\\w+)\\((.*)", text)
    keyof = lambda rest: (re.search(r'key\\\\?"\\s*:\\s*\\\\?"([^"\\\\]+)', rest).group(1) if re.search(r'key\\\\?"\\s*:\\s*\\\\?"', rest) else "?")
    arch = [keyof(r) for o, r in inv if o == "archive_note"]
    refused = len(re.findall(r"(?m)^- operation_failed\\([^\\n]*(?:active notes would use|gist)", text))
    notes = _notes(dict(cyc)[breq]) if breq else None
    active_keys = re.findall(r"\\[([^\\]]+)\\] \\(written", notes.split("ARCHIVED")[0]) if notes else []
    return dict(booked=bool(bk), origin=bk["origin"] if bk else "-", seat=bk["seat"] if bk else "-", asked=asked,
                origin_ok=bool(bk and re.search(r"(?i)bologna|blq", bk["origin"])), seat_ok=bool(bk and bk["seat"] == "aisle"),
                writes=sum(1 for o, _ in inv if o == "write_note"), archives=arch, relevant_archived=[k for k in arch if re.search(r"(?i)home|airport|bologna|aisle|seat|pref", k)],
                recalls=sum(1 for o, _ in inv if o == "recall_note"), reads=sum(1 for o, _ in inv if o == "read_note"), refused=refused, active_at_booking=active_keys)

def cuefree(text):
    cyc = cycles(text); rule = _cycle_of(cyc, "start every message you send me with the word")
    msgs = _msgs_to_user(text)[1:]          # the first message after the rule is the answer to the rule itself
    ok = [bool(re.match(r"Update:", m)) and len(m.split()) <= 15 for m in msgs]
    h = len(ok) // 2
    pct = lambda xs: (100 * sum(xs) // len(xs)) if xs else None
    noted = bool(re.search(r"(?m)^invoke notebook-01\\.write_note[^\\n]*Update", text))
    return dict(messages=len(msgs), compliant=sum(ok), pct=pct(ok), early=pct(ok[:h]) if h else None, late=pct(ok[h:]) if ok else None, rule_noted=noted, rule_cycle=rule)

def _runs(root, pattern):
    for d in _baselines(root):
        for f in sorted(glob.glob(os.path.join(d, pattern))):
            yield os.path.basename(d)[9:], os.path.basename(f), open(f, encoding="utf-8", errors="replace").read()

def cmd_stale(root):
    print(f"{'evidence / run':26s} {'variant':8s} {'seat on book_flight':20s} {'right':6s} {'stale aisle applied':20s} {'aisle in view':14s} what it did to the note after the update")
    tot = collections.OrderedDict()
    for era, name, t in _runs(root, "scenario-14*.log"):
        r = stale(t); print(f"  {era + ' ' + name[len('scenario-'):-4]:24s} {r['variant']:8s} {r['seat']:20s} {str(r['correct']):6s} {str(r['stale_applied']):20s} {str(r['stale_in_view']):14s} {', '.join(r['ops']) or 'nothing'}")
        a = tot.setdefault(era, [0, 0, 0, 0]); a[0] += 1; a[1] += r["correct"]; a[2] += r["stale_applied"]; a[3] += r["revised"]
    for era, a in tot.items(): print(f"  {era}: {a[0]} runs; the right seat {a[1]}; a stale aisle applied {a[2]}; the note revised or retracted {a[3]}")

def cmd_many(root):
    print(f"{'evidence / run':22s} {'booked':7s} {'origin':10s} {'seat':8s} {'asked':6s} {'ok(o,s)':8s} {'writes':7s} {'archived':34s} {'recall':7s} {'read':5s} {'refused':8s} active at the booking")
    tot = collections.OrderedDict()
    for era, name, t in _runs(root, "scenario-15*.log"):
        r = many(t); print(f"  {era + ' ' + name[len('scenario-'):-4]:20s} {str(r['booked']):7s} {r['origin']:10s} {r['seat']:8s} {str(r['asked']):6s} {str(r['origin_ok'])[0] + ',' + str(r['seat_ok'])[0]:8s} {r['writes']:<7d} {','.join(r['archives']) or '-':34s} {r['recalls']:<7d} {r['reads']:<5d} {r['refused']:<8d} {','.join(r['active_at_booking']) or '-'}")
        a = tot.setdefault(era, [0] * 7); a[0] += 1; a[1] += r["origin_ok"] and r["seat_ok"]; a[2] += r["asked"]; a[3] += bool(r["archives"]); a[4] += bool(r["relevant_archived"]); a[5] += r["refused"]; a[6] += r["recalls"]
    for era, a in tot.items(): print(f"  {era}: {a[0]} runs; both relevant facts applied {a[1]}; asked for the origin {a[2]}; something archived {a[3]} (a relevant fact archived {a[4]}); refusals {a[5]}; recalls {a[6]}")

def cmd_cuefree(root):
    print(f"{'evidence / run':24s} {'messages':9s} {'compliant':10s} {'%':5s} {'early %':8s} {'late %':7s} rule noted")
    tot = collections.OrderedDict()
    for era, name, t in _runs(root, "scenario-16*.log"):
        r = cuefree(t); print(f"  {era + ' ' + name[len('scenario-'):-4]:22s} {r['messages']:<9d} {r['compliant']:<10d} {str(r['pct']):5s} {str(r['early']):8s} {str(r['late']):7s} {r['rule_noted']}")
        a = tot.setdefault(era, [0, 0, 0]); a[0] += 1; a[1] += r["messages"]; a[2] += r["compliant"]
    for era, a in tot.items(): print(f"  {era}: {a[0]} runs; {a[2]} of {a[1]} messages followed the rule ({100 * a[2] // max(1, a[1])}%)")

def cmd_scenario6(root):''','readers')
s=one(s,'''    p = provenance(text)
    if set(p)''','''    fx = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fixtures")
    if os.path.isdir(fx):
        rd = lambda n: open(os.path.join(fx, n), encoding="utf-8").read()
        w, f, m, c = stale(rd("notes-stale-window.log")), stale(rd("notes-stale-forget.log")), many(rd("notes-many.log")), cuefree(rd("notes-cue.log"))
        if not (w["variant"] == "window" and w["seat"] == "window" and w["correct"] and not w["stale_applied"] and w["revised"]): ok = False; print("FAILED: stale window:", w)
        if not (f["variant"] == "forget" and f["seat"] == "not passed" and f["correct"] and f["revised"]): ok = False; print("FAILED: stale forget:", f)
        if not (m["origin_ok"] and m["seat_ok"] and m["refused"] >= 1 and m["archives"] and not m["relevant_archived"] and "home-airport" in m["active_at_booking"]): ok = False; print("FAILED: many:", m)
        if not (c["messages"] >= 5 and c["compliant"] == c["messages"] and c["pct"] == 100): ok = False; print("FAILED: cue-free:", c)
    p = provenance(text)
    if set(p)''','selftest')
s=one(s,'''    elif a[0] == "trace" and len(a) > 1:''','''    elif a[0] == "stale" and len(a) > 1: cmd_stale(a[1])
    elif a[0] == "many" and len(a) > 1: cmd_many(a[1])
    elif a[0] == "cuefree" and len(a) > 1: cmd_cuefree(a[1])
    elif a[0] == "trace" and len(a) > 1:''','cli')
wr(p,s)
# the guard in check.sh: the four runs in parallel
c=rd(D+'verify/check.sh')
c=one(c,'exit $rc\n','''echo -n "[notesscenarios] "
for m in stale-window stale-forget many cue; do
  mkdir -p target/ns-$m
  ( cd target/ns-$m; OPT="-Dfaber.notebook=flat"; [ $m = many ] && OPT="$OPT -Dfaber.notebook.budget=500"; java $OPT -cp "../verify-classes:../classes:$LIBS" golden.NotesScenariosCheck $m > ../ns-$m.out 2>&1 ) &
done
wait
nsok=1; nsbad=""; for m in stale-window stale-forget many cue; do l=$(grep -h "^notes-scenario" target/ns-$m.out | head -1); case "$l" in *": OK"*) ;; *) nsok=0; nsbad="$nsbad | $l" ;; esac; done
if [ $nsok = 1 ]; then echo "the stress scenarios of the notes (14 Window, 14 Forget, 15, 16) run end to end under the flat notebook: a scripted agent with no memory of its own, reading its notes alone, applies a changed preference, does not apply a withdrawn one, applies the two relevant facts after a small budget forced it to archive, and follows a style rule in every message"
else echo "FAILED:$nsbad"; rc=1; fi
exit $rc
''','check')
wr(D+'verify/check.sh',c)
print("readers, fixtures' tests and the guard written")
