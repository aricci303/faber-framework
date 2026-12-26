"""0.18.0: the flat notebook is the DEFAULT. NotebookArtifact.flat() is true unless -Dfaber.notebook=off (the control); the check scripts run the references of the research build with the notebook off (JAVA_TOOL_OPTIONS); the lineage gets default=72364cae8780 (clean= is now the control); the guard [default] asserts both prompts; NotebookFlatCheck's off part sets off; the baseline.sh usage."""

import re
W='/home/claude/work/clean/src/main/java/faber/'; D='/mnt/user-data/outputs/faber-clean/'; G='/home/claude/work/ttt/src/golden/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# 1. the default
p=W+'environment/NotebookArtifact.java'; s=rd(p)
s=one(s,'public static boolean flat() { return "flat".equals(System.getProperty("faber.notebook")); }','/** The flat notebook is the DEFAULT (0.18.0); -Dfaber.notebook=off gives the current notebook back: the control, the one the references of the research build are checked with. */\n    public static boolean flat() { return !"off".equals(System.getProperty("faber.notebook")); }','flat')
wr(p,s)
p=W+'agent/SystemPrompt.java'; s=rd(p)
s=one(s,'with ONE declared variant: the flat notebook (-Dfaber.notebook=flat), which replaces the paragraphs that describe the Notebook. With the switch off the text is the resource, byte for byte.','with ONE declared variant: the flat notebook, which is the DEFAULT and replaces the paragraphs that describe the Notebook. With -Dfaber.notebook=off the text is the resource, byte for byte (the control).','doc')
wr(p,s)
# 2. the golden check: its off part sets off (clearing the property is now the default, flat)
p=G+'NotebookFlatCheck.java'; s=rd(p)
s=one(s,'        System.clearProperty("faber.notebook");\n        NotebookArtifact old','        System.setProperty("faber.notebook", "off");          // the control: the current notebook\n        NotebookArtifact old','golden')
wr(p,s)
# 3. the check scripts: the references are the research build's contexts, so they run with the notebook OFF; the guard [default]
for f in ('check.sh','check-features.sh'):
    p=D+'verify/'+f; s=rd(p)
    s=one(s,'LIBS=${LIBS:-$(cat target/classpath.txt 2>/dev/null || true)}; export LIBS\nbash build.sh\n','LIBS=${LIBS:-$(cat target/classpath.txt 2>/dev/null || true)}; export LIBS\nexport JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dfaber.notebook=off"          # the references are the research build\'s contexts: they are checked on the CONTROL, the notebook off (the flat notebook is the default and has its own guards)\nbash build.sh\n',f)
    if f=='check.sh':
        s=one(s,'exit $rc\n','''echo -n "[default] "
def_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
off_h=$(JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.notebook=off" java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o "sha256 [0-9a-f]*" | head -1 | cut -d' ' -f2)
want_def=$(grep '^default=' verify/golden/PROMPT-LINEAGE | cut -d= -f2); want_off=$(grep '^clean=' verify/golden/PROMPT-LINEAGE | cut -d= -f2)
if [ "$def_h" = "$want_def" ] && [ "$off_h" = "$want_off" ] && [ -n "$def_h" ]; then echo "the flat notebook is the default (prompt $def_h), and -Dfaber.notebook=off gives the control back (prompt $off_h, the one the references are checked with)"
else echo "FAILED: default prompt $def_h (pinned $want_def), off $off_h (pinned $want_off)"; rc=1; fi
exit $rc
''','default')
    wr(p,s)
# 4. the lineage: the control and the default
p=D+'verify/golden/PROMPT-LINEAGE'; s=rd(p).rstrip("\n")
s+='\n# 0.18.0: the flat notebook is the DEFAULT. clean= is the CONTROL (the notebook off, -Dfaber.notebook=off): the prompt the references are checked with. default= is the prompt of the build as it runs (the flat notebook variant, applied at load time).\ndefault=72364cae8780\n'
wr(p,s)
# 5. baseline.sh: the usage text
p=D+'baseline.sh'; s=rd(p)
n=s.count('(run it with and without JAVA_TOOL_OPTIONS=-Dfaber.notebook=flat)'); assert n==1,n
s=s.replace('the A/B of the flat notebook (run it with and without JAVA_TOOL_OPTIONS=-Dfaber.notebook=flat)','the A/B of the notebook (the flat notebook is the default; the control: JAVA_TOOL_OPTIONS=-Dfaber.notebook=off)')
wr(p,s)
print("default flipped; checks, lineage and usage updated")
