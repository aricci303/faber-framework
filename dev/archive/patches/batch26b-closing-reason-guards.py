D='/home/claude/work/x/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l='x'):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# ResolvedLineCheck: reasons
R=D+'verify/src/golden/ResolvedLineCheck.java'; r=rd(R)
r=one(r,'        System.clearProperty("faber.resolved"); check("the default is the gist"','''        List<String[]> w = new ArrayList<>();
        w.add(new String[]{"aisle-pref", "dropped", "The user prefers aisle seats.", "the user withdrew the preference"});
        w.add(new String[]{"book", "achieved", "Book it.", null});
        check("a reason of the closing is shown beside the status, before the gist", ResolvedLine.render(w, true, 260, 1500).equals("aisle-pref (dropped: the user withdrew the preference): The user prefers aisle seats.; book (achieved): Book it."));
        check("the same with the ids only (the control line): the reason is still beside the status", ResolvedLine.render(w, false, 260, 1500).equals("aisle-pref (dropped: the user withdrew the preference), book (achieved)"));
        check("an entry of three elements (no reason) renders as before", ResolvedLine.render(e.subList(0, 1), false, 260, 1500).equals("book-rome-paris (achieved)"));
        System.clearProperty("faber.resolved"); check("the default is the gist"''','r1')
wr(R,r)
# NotesScenariosCheck: closereason modes (on and off)
C=D+'verify/src/golden/NotesScenariosCheck.java'; c=rd(C)
c=one(c,'    int focusWake = 0, waitBatches = 0;','    String closedSeen = "", goalClosed = "";          // closereason: the line "Closed in your last turn" as the model saw it, and the goal the scripted agent closes\n    int focusWake = 0, waitBatches = 0;','f')
case='''            case "closereason": case "closereason-off": {          // a goal held for a preference, closed as dropped with a reason: what the next turn and the line of closed goals show
                Matcher cm = Pattern.compile("Closed in your last turn:[^\\\\n]*").matcher(context); if (cm.find() && closedSeen.isEmpty()) closedSeen = cm.group();
                if (um.contains("Rome to Paris") && !b1P) {
                    b1P = true; goalClosed = "aisle-pref";
                    ics.add(reg("aisle-pref", "The user always prefers aisle seats."));
                    acts.add(act("flight-01", "book_flight", "{\\"origin\\":\\"Rome\\",\\"destination\\":\\"Paris\\",\\"date\\":\\"2027-01-15\\"}"));
                } else if (!goalClosed.isEmpty() && p.contains("operation_completed")) { ics.add("{\\"goal_id\\":\\"" + goalClosed + "\\",\\"status\\":\\"dropped\\",\\"reason\\":\\"the user withdrew the preference\\"}"); goalClosed = ""; }
                if (um.contains("who asked you to do it") && answer.isEmpty()) {
                    Matcher rm = Pattern.compile("Already resolved this session[^\\\\n]*").matcher(context); resolvedLine = rm.find() ? rm.group() : "NO RESOLVED LINE"; answer = "recorded";
                    acts.add(act("user-console-01", "send_msg_to_user", "{\\"text\\":\\"Here is my record of what I did.\\"}"));
                }
                break;
            }
'''
c=one(c,'            case "prov-right": case "prov-confab": {\n',case+'            case "prov-right": case "prov-confab": {\n','case')
c=one(c,'case "prov-right": case "prov-confab": case "resolved-off": case "resolved-gist": faber.features.Scenario18Main.run(args, c); break;','case "prov-right": case "prov-confab": case "resolved-off": case "resolved-gist": case "closereason": case "closereason-off": faber.features.Scenario18Main.run(args, c); break;','run')
chk='''            case "closereason": if (!(c.closedSeen.contains("aisle-pref (dropped: the user withdrew the preference)") && c.resolvedLine.contains("aisle-pref (dropped: the user withdrew the preference): The user always prefers aisle seats"))) bad.add("the closing as the model saw it: " + c.closedSeen + " | the line: " + c.resolvedLine); what = "with -Dfaber.closereason=on the turn after a goal was dropped says so and why (\\"" + c.closedSeen + "\\"), and the line of closed goals keeps the reason beside the status"; break;
            case "closereason-off": if (!(c.closedSeen.isEmpty() && c.resolvedLine.contains("aisle-pref (dropped): The user always prefers aisle seats") && !c.resolvedLine.contains("withdrew"))) bad.add("the closing as the model saw it: " + c.closedSeen + " | the line: " + c.resolvedLine); what = "with the switch off the field is ignored: no \\"Closed in your last turn\\", the line of closed goals as before"; break;
'''
c=one(c,'            case "focuswait":\n                if (c.waitBatches < 1)',chk+'            case "focuswait":\n                if (c.waitBatches < 1)','chk')
wr(C,c)
# check.sh
k=rd(D+'verify/check.sh'); assert k.count('ops-confab focuswait; do')==2
k=k.replace('ops-confab focuswait; do','ops-confab focuswait closereason closereason-off; do')
k=one(k,'[ $m = resolved-off ] && OPT="$OPT -Dfaber.resolved=ids";','[ $m = resolved-off ] && OPT="$OPT -Dfaber.resolved=ids"; [ $m = closereason ] && OPT="$OPT -Dfaber.closereason=on";','opt')
k=one(k,'a WAIT batched with a FOCUS accepted and the confirmation of the FOCUS not waking the agent,','a WAIT batched with a FOCUS accepted and the confirmation of the FOCUS not waking the agent, the reason of a closing (on) shown in the next turn and in the line of closed goals and ignored (off),','txt')
# [default]: the variant's prompt is pinned too
k=one(k,'if [ "$def_h" = "$want_def" ] && [ "$off_h" = "$want_off" ] && [ -n "$def_h" ]; then echo "the flat notebook is the default (prompt $def_h), and -Dfaber.notebook=off gives the control back (prompt $off_h, the one the references are checked with)"','cr_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.closereason=on" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d\' \' -f2); want_cr=$(grep \'^closereason=\' verify/golden/PROMPT-LINEAGE | cut -d= -f2)\nif [ "$def_h" = "$want_def" ] && [ "$off_h" = "$want_off" ] && [ "$cr_h" = "$want_cr" ] && [ -n "$def_h" ]; then echo "the flat notebook is the default (prompt $def_h), and -Dfaber.notebook=off gives the control back (prompt $off_h, the one the references are checked with); the opt-in closing reason (-Dfaber.closereason=on) is the prompt $cr_h"','def')
k=one(k,'else echo "FAILED: default prompt $def_h (pinned $want_def), off $off_h (pinned $want_off)"','else echo "FAILED: default prompt $def_h (pinned $want_def), off $off_h (pinned $want_off), closing reason $cr_h (pinned $want_cr)"','fail')
wr(D+'verify/check.sh',k)
L=D+'verify/golden/PROMPT-LINEAGE'; l=rd(L)
l=l.rstrip('\n')+'\n# 0.23.0: the opt-in closing reason (-Dfaber.closereason=on) adds one paragraph at load time (the default is unchanged): the prompt as it runs with the switch on, the flat notebook:\nclosereason=6acb8c2d7579\n'
wr(L,l)
print('ok')
