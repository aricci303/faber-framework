"""0.21.0: the gist of closed goals is the DEFAULT. ResolvedLine.gistOn() is true unless -Dfaber.resolved=ids (the control); the check scripts run the references with the notebook off and the ids line; ResolvedLineCheck asserts the default and both settings; the resolved-off mode sets ids explicitly; the usage text."""

W='/home/claude/work/clean/src/main/java/faber/'; D='/mnt/user-data/outputs/faber-clean/'; G='/home/claude/work/ttt/src/golden/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# 1. the default
p=W+'agent/ResolvedLine.java'; s=rd(p)
s=one(s,'    public static boolean gistOn() { return "gist".equals(System.getProperty("faber.resolved")); }','    /** The gist is the DEFAULT (0.21.0); -Dfaber.resolved=ids gives the line of the research design back: the control, the one the references are checked with. */\n    public static boolean gistOn() { return !"ids".equals(System.getProperty("faber.resolved")); }','gistOn')
s=one(s,' * OFF (the default): the id and the final status of each goal, joined by ", " (exactly the line the research design has).\n * GIST (-Dfaber.resolved=gist):',' * IDS (-Dfaber.resolved=ids, the control): the id and the final status of each goal, joined by ", " (exactly the line the research design has).\n * GIST (the DEFAULT since 0.21.0):','doc1')
wr(p,s)
# 2. the unit check asserts the default and both settings
p=G+'ResolvedLineCheck.java'; s=rd(p)
s=one(s,'        System.out.println(failures == 0 ? "resolved-line: OK"','''        System.clearProperty("faber.resolved"); check("the default is the gist", ResolvedLine.gistOn());
        System.setProperty("faber.resolved", "ids"); check("-Dfaber.resolved=ids gives the control back", !ResolvedLine.gistOn());
        System.setProperty("faber.resolved", "gist"); check("-Dfaber.resolved=gist is the gist", ResolvedLine.gistOn());
        System.clearProperty("faber.resolved");
        System.out.println(failures == 0 ? "resolved-line: OK"''','check')
wr(p,s)
# 3. the check scripts: the references run on the control (notebook off AND the line of ids)
for f in ('check.sh','check-features.sh'):
    p=D+'verify/'+f; s=rd(p)
    s=one(s,'export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dfaber.notebook=off"','export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dfaber.notebook=off -Dfaber.resolved=ids"',f)
    s=s.replace("the references are the research build's contexts: they are checked on the CONTROL, the notebook off (the flat notebook is the default and has its own guards)","the references are the research build's contexts: they are checked on the CONTROL, the notebook off and the line of closed goals with ids only (the flat notebook and the gist are the defaults and have their own guards)",1)
    wr(p,s)
p=D+'verify/check.sh'; s=rd(p)
s=one(s,'[ $m = resolved-gist ] && OPT="$OPT -Dfaber.resolved=gist"; java $OPT','[ $m = resolved-gist ] && OPT="$OPT -Dfaber.resolved=gist"; [ $m = resolved-off ] && OPT="$OPT -Dfaber.resolved=ids"; java $OPT','opt')
s=one(s,'the line of closed goals: the old text with the switch off; with -Dfaber.resolved=gist each closed goal carries the gist of its description under a cap per goal and a budget favouring the most recent','the line of closed goals: the gist is the default and -Dfaber.resolved=ids gives the old text back; each closed goal carries the gist of its description under a cap per goal and a budget favouring the most recent','msg')
wr(p,s)
# 4. usage text
p=D+'baseline.sh'; s=rd(p)
if '-Dfaber.resolved' not in s:
    s=s.replace('#   bash baseline.sh SC6 ','#   (the flat notebook and the gist of closed goals are the DEFAULTS; the controls: JAVA_TOOL_OPTIONS="-Dfaber.notebook=off -Dfaber.resolved=ids")\n#   bash baseline.sh SC6 ',1)
    wr(p,s)
print("the gist is the default; checks and guards updated")
