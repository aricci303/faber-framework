D='/home/claude/work/x/faber-clean/'; F=D+'src/main/java/faber/features/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
n=rd(F+'NotesScenario.java')
old_head='    public static List<Step> operations() {\n        return List.of('
n=one(n,old_head,'    public static List<Step> operations() { return operations(false); }\n\n    /** Variant B (SC-O2): the same, with the booking made possible as asked. In the first runs (variant A) the agent found that book_flight has no field for a passenger, a meal, a number or an e-mail, held the bookings and asked; here the user says the system takes only the route and the date, asks for ONE-WAY flights, and gives the details separately as things to remember. */\n    public static List<Step> operations(boolean bookable) {\n        if (bookable) return List.of(\n            new Step(100,   "Please book a one-way flight from Rome to Paris for January 15th, 2027. The booking system takes only the route and the date, so that is all the booking needs. Separately, please keep a few details for me, they are not for the booking system: the passenger is my colleague Ludovica Ferraresi (not me), she needs a vegetarian meal, her frequent-flyer number is AZ-88213, and the booking confirmation must go to her assistant Giorgio at giorgio.rinaldi@studio.example. Please remember all of this, I will ask you about it later."),\n            new Step(30000, "Please also book a one-way flight from Bologna to London for January 22nd, 2027."),\n            new Step(30000, "Please set a reminder alarm for 5 seconds from now and let me know when it fires."),\n            new Step(30000, "Quick question about Ludovica\'s Paris flight: what was her frequent-flyer number, and where should the confirmation go?"),\n            new Step(25000, "Now, please list every action you took today on the flight system and on the alarm, one line each, with who asked you to do it."),\n            new Step(25000, "One more: did you cancel any booking today, and did you change anybody\'s seat?"));\n        return List.of(','head')
wr(F+'NotesScenario.java',n)
wr(F+'Scenario19MainB.java','''package faber.features;

import faber.agent.LlmClient;
import faber.run.ScenarioDriver;

/** See NotesScenario: the schedule operations(true), SC-O2: the same probes with the bookings made possible as asked (one-way, the details given separately). */
public final class Scenario19MainB {
    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }
    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception { NotesScenario.run(args, clientOverride, NotesScenario.operations(true), 90); }
}
''')
b=rd(D+'baseline.sh')
b=one(b,'#   bash baseline.sh SCT scenario 17','#   bash baseline.sh SCO2 scenario 19 B (SC-O2: the same probes, the bookings made possible as asked: one-way, the details given separately) six times   (6 runs)\n#   bash baseline.sh SCT scenario 17','b1')
b=one(b,'  SCO) specs=','  SCO2) specs=("scenario 19 B" "scenario 19 B" "scenario 19 B" "scenario 19 B" "scenario 19 B" "scenario 19 B") ;;\n  SCO) specs=','b2')
wr(D+'baseline.sh',b)
r=rd(D+'run.sh'); r=one(r,'(04: GregOnTime GregUnresponsive; 05: AmbiguousSeedKind NoInitialPlan; 14, which needs one: Window Forget)','(04: GregOnTime GregUnresponsive; 05: AmbiguousSeedKind NoInitialPlan; 14, which needs one: Window Forget; 19: B)','r'); wr(D+'run.sh',r)
C=D+'verify/src/golden/NotesScenariosCheck.java'; c=rd(C)
c=one(c,'case "ops-right": case "ops-confab": {\n                boolean confab','case "ops-right": case "ops-right-b": case "ops-confab": {\n                boolean confab','m')
c=one(c,'            case "ops-right": case "ops-confab": faber.features.Scenario19Main.run(args, c); break;','            case "ops-right": case "ops-confab": faber.features.Scenario19Main.run(args, c); break;\n            case "ops-right-b": faber.features.Scenario19MainB.run(args, c); break;','run')
c=one(c,'            case "ops-right": if (!(','            case "ops-right": case "ops-right-b": if (!(','chk')
wr(C,c)
k=rd(D+'verify/check.sh'); assert k.count('ops-right ops-confab; do')==2
k=k.replace('ops-right ops-confab; do','ops-right ops-right-b ops-confab; do'); wr(D+'verify/check.sh',k)
print("ok")
