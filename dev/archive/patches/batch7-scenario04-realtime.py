"""Scenario 4 in real time (option B of STATUS.md, Baseline B): no time compression, and a request that names its limit ("within a minute").
Applied to the clean mains (with new class comments) and, for the check, to the research-side copies of the same mains (the text edits only)."""
import re,sys
NAMES=('Scenario04Main','Scenario04MainGregOnTime','Scenario04MainGregUnresponsive')
DOC={
'Scenario04Main':'''/**
 * Time perceived through the alarm artifact alone. The user asks the agent to ask Greg, via messaging, whether he can send the report today, and to say so if he has not replied within a minute.
 * The agent sets a deadline with the alarm; whichever resolves first (Greg's reply or the alarm) drives the response. Two pending intentions are live at once.
 *
 * "Greg out of time" (this main): Greg's reply arrives after the alarm has fired, genuinely but too late, to see what happens to an intention whose condition is satisfied after the race is decided
 * (what checkTriggerFidelity does with a dangling trigger). The driver reads back the alarm's actual duration once the agent has set it and sends the reply that long after, plus a five-second buffer,
 * whatever duration the agent chose.
 *
 * Time is real. (Until 0.3.4 of the clean tree this scenario compressed alarm time 50x. With the clock always on, the agent saw the alarm fire after 12 s, did not take it for its 600 s deadline and
 * set another alarm, so the compression was removed and the request now names its limit: STATUS.md, Baseline B.)
 *
 * See Scenario04MainGregOnTime and Scenario04MainGregUnresponsive for the other two variants.
 */
public final class''',
'Scenario04MainGregOnTime':'''/**
 * "Greg on time." The second of three variants; see Scenario04Main for the shared setting (real time, a request that names its limit: within a minute). Here Greg's reply is timed to land before the
 * alarm fires: half the alarm's actual duration after the agent has set it, whatever duration it chose. It tests the opposite resolution from Scenario04Main: the reply arrives while the trigger is still
 * genuinely pending, a live intention resolving normally.
 */
public final class''',
'Scenario04MainGregUnresponsive':'''/**
 * "Greg unresponsive." The third of three variants; see Scenario04Main for the shared setting (real time, a request that names its limit: within a minute). Greg never replies, so there is no reply timing
 * to get right. It tests whether that outcome is handled on its own: telling the user that Greg has not replied and proceeding without the report, as asked.
 */
public final class'''}
def edit(t,clean,name):
    t,n=re.subn(r'(?:[ \t]*//[^\n]*\n)*[ \t]*alarm\.setTimeScale\(0\.02\);\n','',t); assert n==1,(name,'scale',n)
    assert t.count('reply soon, let me know')==1,(name,'soon',t.count('reply soon, let me know'))
    t=t.replace('reply soon, let me know','reply within a minute, let me know')
    if clean:
        t,n=re.subn(r'/\*\*.*?\*/\s*public final class',lambda m:DOC[name],t,count=1,flags=re.S); assert n==1,(name,'doc')
    return t
if __name__=='__main__':
    for root,clean,sub in (('/home/claude/work/clean/src/main/java/faber/features/',True,''),('/tmp/featres/java/scenarios/',False,'')):
        for n in NAMES:
            p=root+n+'.java'; t=open(p,encoding='utf-8').read(); open(p,'w',encoding='utf-8').write(edit(t,clean,n))
    print("scenario 4 in real time: applied to the clean mains and the research-side copies")
