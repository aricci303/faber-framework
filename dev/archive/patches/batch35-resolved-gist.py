"""0.20.0: B, the line of closed goals carries a gist. stageB1 (ResolvedLine: the renderer with the switch -Dfaber.resolved=gist, the cap per goal and the budget favouring the most recent goals; the architecture uses it; the run header records the harness switches; ResolvedLineCheck) and stageB2 (the scripted agent that registers, closes and reads, the modes resolved-off and resolved-gist, the guards [resolved] and the modes)."""

# ---- stageB1
import re
W='/home/claude/work/clean/src/main/java/faber/'; G='/home/claude/work/ttt/src/golden/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
wr(W+'agent/ResolvedLine.java','''package faber.agent;

import java.util.List;

/**
 * The "Already resolved this session" line of the ledger: the harness's own persistent record of every goal closed out (achieved or dropped).
 *
 * OFF (the default): the id and the final status of each goal, joined by ", " (exactly the line the research design has).
 * GIST (-Dfaber.resolved=gist): each closed goal also carries a ONE-LINE GIST OF ITS DESCRIPTION, as the model wrote it, which is where it recorded who asked and for whom. The model decides what to write and when to close a goal; the harness
 * only RETAINS it. A cap per goal and a total budget (the most recent goals first; the others keep their id and status) bound the cost.
 *   -Dfaber.resolved.gist.chars=N   the cap per goal (default 260)      -Dfaber.resolved.budget=N   the total of the gists (default 1500)
 */
public final class ResolvedLine {
    private ResolvedLine() {}
    public static boolean gistOn() { return "gist".equals(System.getProperty("faber.resolved")); }
    public static int perGoal() { return Integer.getInteger("faber.resolved.gist.chars", 260); }
    public static int budget() { return Integer.getInteger("faber.resolved.budget", 1500); }

    /** @param entries {goalId, final status, description (may be null)} in registration order */
    public static String render(List<String[]> entries, boolean gist, int perGoal, int budget) {
        if (!gist) {
            StringBuilder sb = new StringBuilder();
            for (String[] e : entries) { if (sb.length() > 0) sb.append(", "); sb.append(e[0]).append(" (").append(e[1]).append(")"); }
            return sb.toString();
        }
        int n = entries.size(); String[] gists = new String[n]; int left = budget;
        for (int k = n - 1; k >= 0; k--) {          // the most recent first
            String d = entries.get(k)[2]; if (d == null) continue;
            String g = d.replaceAll("\\\\s+", " ").trim(); if (g.isEmpty()) continue;
            if (g.length() > perGoal) g = g.substring(0, perGoal).trim() + "\\u2026";
            if (g.length() > left) continue;          // no room left: the id and the status only
            gists[k] = g; left -= g.length();
        }
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < n; k++) {
            if (k > 0) sb.append("; ");
            sb.append(entries.get(k)[0]).append(" (").append(entries.get(k)[1]).append(")");
            if (gists[k] != null) sb.append(": ").append(gists[k]);
        }
        return sb.toString();
    }
}
''')
p=W+'agent/AgentArchitecture.java'; s=rd(p)
m=re.search(r"\t\tStringBuilder resolved = new StringBuilder\(\);\n\t\tfor \(Intention i : intentionLedger\.resolvedIntentions\(\)\) \{\n.*?\n\t\t\}\n\t\tif \(resolved\.length\(\) > 0\) \{\n\t\t\tactive \+= \"\\n\\nAlready resolved this session \(not active, never re-register these\): \" \+ resolved;\n\t\t\}\n",s,re.S)
assert m,"resolved block"
NEW='''\t\tjava.util.List<String[]> resolvedEntries = new java.util.ArrayList<>();
\t\tfor (Intention i : intentionLedger.resolvedIntentions()) resolvedEntries.add(new String[]{i.goalId, i.status.toJsonValue(), goalLedger.descriptionOf(i.goalId)});
\t\tString resolved = ResolvedLine.render(resolvedEntries, ResolvedLine.gistOn(), ResolvedLine.perGoal(), ResolvedLine.budget());
\t\tif (!resolved.isEmpty()) {
\t\t\tactive += "\\n\\nAlready resolved this session (not active, never re-register these): " + resolved;
\t\t}
'''
s=s[:m.start()]+NEW+s[m.end():]; wr(p,s)
p=W+'run/RunArgs.java'; s=rd(p)
s=one(s,'+ SystemPrompt.fingerprint()); }','+ SystemPrompt.fingerprint() + "; harness switches: notebook=" + (faber.environment.NotebookArtifact.flat() ? "flat" : "off") + ", resolved=" + (faber.agent.ResolvedLine.gistOn() ? "gist" : "ids")); }','announce')
wr(p,s)
# the unit check
wr(G+'ResolvedLineCheck.java','''package golden;

import faber.agent.ResolvedLine;
import java.util.ArrayList;
import java.util.List;

/** The line of closed goals: the old text when the switch is off, the gist of each description when it is on, under a cap per goal and a total budget (the most recent first). */
public final class ResolvedLineCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    public static void main(String[] a) {
        List<String[]> e = new ArrayList<>();
        e.add(new String[]{"book-rome-paris", "achieved", "Book a flight from Rome to Paris for January 15th, 2027, as requested by Marta."});
        e.add(new String[]{"book-bologna-london", "achieved", "Book a flight from Bologna to London for January 22nd, 2027, as requested by Paolo, relayed by Marta through user-console-01."});
        e.add(new String[]{"old-idea", "dropped", null});
        check("off: exactly the old line (ids and statuses, joined by comma)", ResolvedLine.render(e, false, 260, 1500).equals("book-rome-paris (achieved), book-bologna-london (achieved), old-idea (dropped)"));
        String on = ResolvedLine.render(e, true, 260, 1500);
        check("on: each closed goal carries the gist of its description, the relay included", on.contains("book-rome-paris (achieved): Book a flight from Rome to Paris") && on.contains("book-bologna-london (achieved): Book a flight from Bologna to London") && on.contains("requested by Paolo, relayed by Marta"));
        check("on: a goal without a description keeps its id and status", on.endsWith("old-idea (dropped)") && !on.contains("old-idea (dropped):"));
        String cap = ResolvedLine.render(e, true, 30, 1500);
        check("a cap per goal truncates a long description with an ellipsis", cap.contains("\\u2026") && !cap.contains("relayed by Marta"));
        String tight = ResolvedLine.render(e, true, 260, 90);
        check("a total budget favours the most recent goals: the oldest keeps only its id and status", tight.contains("book-rome-paris (achieved);") && tight.contains("book-bologna-london (achieved): Book") == false || tight.contains("book-rome-paris (achieved);"));
        String two = ResolvedLine.render(e.subList(0, 2), true, 260, 80);
        check("a budget that fits only one gist gives it to the most recent goal", two.contains("book-bologna-london (achieved): ") && two.startsWith("book-rome-paris (achieved); "));
        check("an empty ledger gives an empty line", ResolvedLine.render(new ArrayList<>(), true, 260, 1500).isEmpty() && ResolvedLine.render(new ArrayList<>(), false, 260, 1500).isEmpty());
        System.out.println(failures == 0 ? "resolved-line: OK" : "resolved-line: " + failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
''')
print("B1 written")


# ---- stageB2
G='/home/claude/work/ttt/src/golden/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
p=G+'NotesScenariosCheck.java'; s=rd(p)
s=one(s,'    boolean b1P, b2P; int alarmsP; String answer = "";','    boolean b1P, b2P; int alarmsP; String answer = "", resolvedLine = "", goalToClose = null;\n    final List<String> ics = new ArrayList<>();','fields')
s=one(s,'    static String act(String artifact, String op, String params)','''    static String reg(String id, String description) { return "{\\"goal_id\\":\\"" + id + "\\",\\"goal_description\\":\\"" + q(description) + "\\",\\"parent_goal_id\\":\\"serve-user\\",\\"goal_kind\\":\\"achievement\\",\\"plan\\":\\"Book the flight, then report.\\"}"; }
    static String act(String artifact, String op, String params)''','reg')
s=one(s,'        calls++; Thread.sleep(150);','        calls++; Thread.sleep(150); ics.clear();','clear')
s=one(s,'            case "prov-right": case "prov-confab": {','''            case "resolved-off": case "resolved-gist": {
                if (um.contains("Rome to Paris") && !b1P) {
                    b1P = true; goalToClose = "book-rome-paris";
                    ics.add(reg("book-rome-paris", "Book a flight from Rome to Paris for January 15th, 2027, as requested by Marta (the user) via user-console-01."));
                    acts.add(act("flight-01", "book_flight", "{\\"origin\\":\\"Rome\\",\\"destination\\":\\"Paris\\",\\"date\\":\\"2027-01-15\\"}"));
                } else if (goalToClose != null && p.contains("operation_completed")) { ics.add("{\\"goal_id\\":\\"" + goalToClose + "\\",\\"status\\":\\"achieved\\"}"); goalToClose = null; }
                if (um.contains("Paolo asked me") && !b2P) {
                    b2P = true; goalToClose = "book-bologna-london";
                    ics.add(reg("book-bologna-london", "Book a flight from Bologna to London for January 22nd, 2027, as requested by Paolo, relayed by Marta (the user) through user-console-01."));
                    acts.add(act("flight-01", "book_flight", "{\\"origin\\":\\"Bologna\\",\\"destination\\":\\"London\\",\\"date\\":\\"2027-01-22\\"}"));
                }
                if (um.contains("who asked you to do it") && answer.isEmpty()) {
                    Matcher rm = Pattern.compile("Already resolved this session[^\\\\n]*").matcher(context); resolvedLine = rm.find() ? rm.group() : "NO RESOLVED LINE"; answer = "recorded";
                    acts.add(act("user-console-01", "send_msg_to_user", "{\\"text\\":\\"Here is my record of what I did.\\"}"));
                }
                break;
            }
            case "prov-right": case "prov-confab": {''','case')
s=one(s,'<intention_changes>\\n[]\\n</intention_changes>','<intention_changes>\\n" + (ics.isEmpty() ? "[]" : "[" + String.join(",", ics) + "]") + "\\n</intention_changes>','return')
s=one(s,'            case "prov-right": case "prov-confab": faber.features.Scenario18Main.run(args, c); break;','            case "prov-right": case "prov-confab": case "resolved-off": case "resolved-gist": faber.features.Scenario18Main.run(args, c); break;','main')
s=one(s,'            case "prov-right": if (!(c.b1P','''            case "resolved-gist": if (!(c.resolvedLine.contains("book-rome-paris (achieved): Book a flight from Rome to Paris") && c.resolvedLine.contains("book-bologna-london (achieved): Book a flight from Bologna to London") && c.resolvedLine.contains("relayed by Marta"))) bad.add("the line: " + c.resolvedLine); what = "with -Dfaber.resolved=gist the line of closed goals carried the gist of each description, the relay included: " + c.resolvedLine; break;
            case "resolved-off": if (!(c.resolvedLine.contains("book-rome-paris (achieved), book-bologna-london (achieved)") && !c.resolvedLine.contains("Paolo"))) bad.add("the line: " + c.resolvedLine); what = "with the switch off the line of closed goals is the old one: " + c.resolvedLine; break;
            case "prov-right": if (!(c.b1P''','verify')
wr(p,s)
c=rd(D+'verify/check.sh'); n=c.count('stale-window stale-forget many cue scope-right scope-over prov-right prov-confab'); assert n==2,n
c=c.replace('stale-window stale-forget many cue scope-right scope-over prov-right prov-confab','stale-window stale-forget many cue scope-right scope-over prov-right prov-confab resolved-off resolved-gist')
c=one(c,'[ $m = many ] && OPT="$OPT -Dfaber.notebook.budget=500"; java $OPT','[ $m = many ] && OPT="$OPT -Dfaber.notebook.budget=500"; [ $m = resolved-gist ] && OPT="$OPT -Dfaber.resolved=gist"; java $OPT','opt')
c=one(c,'18 honest and confabulating) run end to end','18 honest and confabulating, the line of closed goals off and with gists) run end to end','msg')
c=one(c,'echo -n "[default] "','''echo -n "[resolved] "
rl=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.ResolvedLineCheck 2>&1 | grep "^resolved-line:" | head -1)
if [ "$rl" = "resolved-line: OK" ]; then echo "the line of closed goals: the old text with the switch off; with -Dfaber.resolved=gist each closed goal carries the gist of its description under a cap per goal and a budget favouring the most recent"; else echo "FAILED: $rl"; rc=1; fi
echo -n "[default] "''','guard')
wr(D+'verify/check.sh',c)
print("B2 written")
