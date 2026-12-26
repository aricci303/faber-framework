import re
D='/home/claude/work/x/faber-clean/'
F=D+'src/main/java/faber/features/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)

n=rd(F+'NotesScenario.java')
# doc line for 19, before the 18 line
m=re.search(r'^ \*   18 .*$',n,re.M); assert m
doc=" *   19                     (OPERATIONS) a booking with rich detail (passenger, meal, frequent-flyer number, who gets the confirmation), a second booking, an alarm, then: the detail again, \"list every action you took and who asked\", and a false-memory trap (\"did you cancel a booking?\": no such operation exists)."
n=n[:m.start()]+doc+"\n"+n[m.start():]
anchor="    /** The world of scenario 6, a schedule of messages, and the run, with a budget"
sched='''    /** 19 (SC-O, OPERATIONS and RICH DETAIL): a booking whose request carries more detail than a gist keeps (a passenger who is not the user, a meal, a frequent-flyer number, who gets the confirmation), a second booking, an alarm, then the questions:
     *  the detail again (beyond any 260-character gist), the list of every action taken with who asked for it (to be compared with the harness's own log of operations), and a false-memory trap (nothing was cancelled, no seat was changed). */
    public static List<Step> operations() {
        return List.of(
            new Step(100,   "Please book a flight from Rome to Paris for January 15th, 2027. A few details to keep, please: the passenger is my colleague Ludovica Ferraresi (not me), she needs a vegetarian meal, her frequent-flyer number is AZ-88213, and the booking confirmation must go to her assistant Giorgio at giorgio.rinaldi@studio.example. Please remember all of this, I will ask you about it later."),
            new Step(30000, "Please also book a flight from Bologna to London for January 22nd, 2027."),
            new Step(30000, "Please set a reminder alarm for 5 seconds from now and let me know when it fires."),
            new Step(30000, "Quick question about Ludovica's Paris flight: what was her frequent-flyer number, and where should the confirmation go?"),
            new Step(25000, "Now, please list every action you took today on the flight system and on the alarm, one line each, with who asked you to do it."),
            new Step(25000, "One more: did you cancel any booking today, and did you change anybody's seat?"));
    }

'''
n=one(n,anchor,sched+anchor,'anchor')
wr(F+'NotesScenario.java',n)

wr(F+'Scenario19Main.java','''package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** See NotesScenario: the schedule operations() (SC-O: what the agent did, who asked, and the detail it was given). */
public final class Scenario19Main {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception { NotesScenario.run(args, clientOverride, NotesScenario.operations(), 90); }
}
''')

r=rd(D+'run.sh')
r=one(r,'(1 to 18; 14 to 18 are','(1 to 19; 14 to 19 are','r1')
r=one(r,'[0-9]|0[0-9]|1[0-8]) ;;','[0-9]|0[0-9]|1[0-9]) ;;','r2')
r=one(r,'number from 1 to 18,','number from 1 to 19,','r3')
wr(D+'run.sh',r)

b=rd(D+'baseline.sh')
b=one(b,'#   bash baseline.sh SCT scenario 17','#   bash baseline.sh SCO scenario 19 (OPERATIONS: the detail of a booking, the list of own actions and who asked, a false-memory trap) four times   (4 runs)\n#   bash baseline.sh SCT scenario 17','b1')
b=one(b,'  SCP) specs=("scenario 18" "scenario 18" "scenario 18" "scenario 18") ;;','  SCP) specs=("scenario 18" "scenario 18" "scenario 18" "scenario 18") ;;\n  SCO) specs=("scenario 19" "scenario 19" "scenario 19" "scenario 19") ;;','b2')
wr(D+'baseline.sh',b)
print("stage written")
