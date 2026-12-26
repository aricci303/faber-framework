D='/home/claude/work/x/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
C=D+'verify/src/golden/NotesScenariosCheck.java'; c=rd(C)
c=one(c,'    boolean b1P, b2P; String ansDetail','    int focusWake = 0, waitBatches = 0;          // focuswait: cycles that only the confirmation of the agent\'s own FOCUS began; batches [FOCUS, ..., WAIT] that were accepted\n    boolean b1P, b2P; String ansDetail','f')
case='''            case "focuswait": {          // the batch [FOCUS alarm-01, set_alarm, WAIT]: accepted (it was refused before 0.22.0), and the confirmation of the FOCUS must not wake the agent by itself
                if (um.isEmpty() && p.contains("focus_changed(") && !p.contains("alarm_fired")) focusWake++;
                if (um.contains("start every message you send me with the word") && !wroteSeat) { wroteSeat = true; acts.add(act("notebook-01", "write_note", "{\\"key\\":\\"style\\",\\"content\\":\\"Start every message to the user with 'Update:'.\\",\\"gist\\":\\"style rule\\"}")); }
                alarms(um, acts);
                boolean setAlarm = acts.stream().anyMatch(x -> x.contains("set_alarm"));
                int fired = 0; Matcher m = Pattern.compile("alarm_fired").matcher(p); while (m.find()) fired++;
                for (int i = 0; i < fired; i++) { String t = "Update: the alarm has fired."; sent.add(t); acts.add(act("user-console-01", "send_msg_to_user", "{\\"text\\":\\"" + t + "\\"}")); }
                if (setAlarm && fired == 0) { acts.add("{\\"kind\\":\\"WAIT\\",\\"goal_id\\":\\"" + GOAL + "\\"}"); if (acts.stream().anyMatch(x -> x.contains("\\"FOCUS\\""))) waitBatches++; }
                break;
            }
'''
c=one(c,'            case "cue": {\n',case+'            case "cue": {\n','case')
c=one(c,'            case "cue": faber.features.Scenario16Main.run(args, c); break;','            case "cue": case "focuswait": faber.features.Scenario16Main.run(args, c); break;','run')
chk='''            case "focuswait":
                if (c.waitBatches < 1) bad.add("no batch [FOCUS, set_alarm, WAIT] was accepted");
                if (c.focusWake > 0) bad.add(c.focusWake + " cycle(s) began with only the confirmation of the agent's own FOCUS");
                if (c.sent.size() < 6) bad.add("only " + c.sent.size() + " alarm messages");
                what = c.waitBatches + " batch(es) [FOCUS, set_alarm, WAIT] accepted; the confirmation of the FOCUS woke the agent in " + c.focusWake + " cycles; all " + c.sent.size() + " alarms were reported"; break;
'''
c=one(c,'            default:\n                if (c.sent.size() < 6)',chk+'            default:\n                if (c.sent.size() < 6)','chk')
wr(C,c)
k=rd(D+'verify/check.sh'); assert k.count('ops-right ops-right-b ops-confab; do')==2
k=k.replace('ops-right ops-right-b ops-confab; do','ops-right ops-right-b ops-confab focuswait; do')
k=one(k,'19 honest and confabulating, the line of closed goals','19 honest and confabulating, a WAIT batched with a FOCUS accepted and the confirmation of the FOCUS not waking the agent, the line of closed goals','txt')
wr(D+'verify/check.sh',k)
print('ok')
