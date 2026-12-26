#!/bin/bash
# The control experiment: a copy of this tree with the OLD prompt (0.9, the research prompt) and the old delivery of operation_started, built next to it in ../faber-clean-oldprompt.
# It answers: when something changed between the baselines of the old prompt and now (the hold of request 1, the slower model calls), was it the prompt or the model/API? Run the same batches TODAY with both builds.
#   bash dev/prompt/old-prompt-control.sh
#   cd ../faber-clean-oldprompt && export JAVA_TOOL_OPTIONS="-Dfaber.test.deliverOperationStarted=true" && bash baseline.sh EXP1 && bash baseline.sh TTT1
# (the lineage check fails by design in that copy; the runs do not depend on it)
set -e
here=$(cd "$(dirname "$0")/../.." && pwd); dest="$here/../faber-clean-oldprompt"
rm -rf "$dest"; cp -r "$here" "$dest"; rm -rf "$dest/target" "$dest/logs"
cp "$here/dev/prompt/system-prompt-0.9.md" "$dest/src/main/resources/faber/agent/system-prompt.md"
(cd "$dest" && bash build.sh)
# VERIFY: the file that was built in, and the prompt that the JVM really loads with the classpath the runs use. A copy that does not load the old prompt is not a control.
want=4db1f7a9582d
got_file=$(sha256sum "$dest/target/classes/faber/agent/system-prompt.md" | cut -c1-12)
LIBS=${LIBS:-$(cat "$dest/target/classpath.txt" 2>/dev/null || true)}
got_jvm=$(cd "$dest" && java -cp "target/classes:$LIBS" faber.run.PromptFingerprint 2>/dev/null | grep -o 'sha256 [0-9a-f]*' | cut -d' ' -f2)
if [ "$got_file" != "$want" ] || [ "$got_jvm" != "$want" ]; then
  echo "FAILED: the copy in $dest does not load the old prompt (the built file $got_file, the JVM $got_jvm; wanted $want). Do not run the control from it." >&2; exit 1
fi
echo "OK: $dest loads the old prompt (sha256 $want), the one of 0.9; the batches print it in their summary too"
echo "run there, today:  export JAVA_TOOL_OPTIONS=\"-Dfaber.test.deliverOperationStarted=true\"; bash baseline.sh EXP1; bash baseline.sh TTT1"
