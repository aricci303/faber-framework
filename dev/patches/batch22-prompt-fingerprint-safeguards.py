import re,os,shutil
W='/home/claude/work/clean/src/main/java/faber/run/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# 1. the helper: the prompt that the JVM really loads
wr(W+'PromptFingerprint.java','''package faber.run;

/** Prints the fingerprint of the system prompt that this JVM loads (the size and the first bytes of its SHA-256), with the classpath it is started with: how a batch and the control script know WHICH prompt they are about to run. */
public final class PromptFingerprint {
    private PromptFingerprint() {}

    public static void main(String[] args) { System.out.println("[prompt] " + faber.agent.SystemPrompt.fingerprint()); }
}
''')
# 2. run.sh: a fingerprint mode
r=rd(D+'run.sh')
r=one(r,'  example) shift; main=faber.example.Main; name=example ;;','  example) shift; main=faber.example.Main; name=example ;;\n  fingerprint) shift; main=faber.run.PromptFingerprint; name=fingerprint ;;','run')
wr(D+'run.sh',r)
# 3. baseline.sh: the prompt of this build, before the first run and at the end
b=rd(D+'baseline.sh')
b=one(b,'out=logs/baseline-$batch-$(date +%H%M%S); mkdir -p "$out"; summary=$out/summary.txt\n','''out=logs/baseline-$batch-$(date +%H%M%S); mkdir -p "$out"; summary=$out/summary.txt
fp0=$(bash run.sh fingerprint 2>&1 | grep -o 'sha256 [0-9a-f]*' | head -1); rm -f logs/fingerprint-*.log logs/fingerprint-*.log.err
echo "the system prompt of this build: ${fp0:-unknown}   (the research prompt of 0.9 is sha256 4db1f7a9582d; the revised one is pinned in verify/golden/PROMPT-LINEAGE)" | tee "$summary"
''','start')
b=one(b,'printf \'%-34s %-7s %-7s %-34s %s\\n\' "run" "result" "cycles" "tokens (input / output)" "flags: retry repair notice terms reflex reasoning trigger-warn" | tee "$summary"','printf \'%-34s %-7s %-7s %-34s %s\\n\' "run" "result" "cycles" "tokens (input / output)" "flags: retry repair notice terms reflex reasoning trigger-warn" | tee -a "$summary"','tee a')
b=one(b,'echo; echo "logs and summary: $out/','fpl=$(grep -h -m1 -o \'sha256 [0-9a-f]*\' "$out"/*.log 2>/dev/null | sort -u | tr \'\\n\' \' \'); echo "system prompt in the logs: ${fpl:-?}" | tee -a "$summary"\necho; echo "logs and summary: $out/','end')
wr(D+'baseline.sh',b)
# 4. the control script verifies itself
c=rd(D+'dev/prompt/old-prompt-control.sh')
c=one(c,'echo "built: $dest (the prompt of 0.9, fingerprint 4db1f7a9582d)"','''# VERIFY: the file that was built in, and the prompt that the JVM really loads with the classpath the runs use. A copy that does not load the old prompt is not a control.
want=4db1f7a9582d
got_file=$(sha256sum "$dest/target/classes/faber/agent/system-prompt.md" | cut -c1-12)
LIBS=${LIBS:-$(cat "$dest/target/classpath.txt" 2>/dev/null || true)}
got_jvm=$(cd "$dest" && java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o 'sha256 [0-9a-f]*' | cut -d' ' -f2)
if [ "$got_file" != "$want" ] || [ "$got_jvm" != "$want" ]; then
  echo "FAILED: the copy in $dest does not load the old prompt (the built file $got_file, the JVM $got_jvm; wanted $want). Do not run the control from it." >&2; exit 1
fi
echo "OK: $dest loads the old prompt (sha256 $want), the one of 0.9; the batches print it in their summary too"''','control')
wr(D+'dev/prompt/old-prompt-control.sh',c)
print("safeguards written")
