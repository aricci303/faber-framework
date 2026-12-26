#!/bin/bash
# For every feature scenario (faber.features.ScenarioNN...) records what the clean port sends the model in a scripted run (the agent focuses the artifacts it finds and reads each manual)
# and compares it with the recordings of the research build in verify/features/reference/<Scenario>/. The example (faber.example.Main) has no research counterpart with a hook for a
# scripted client: it gets a smoke check (it runs, and the agent is sent a context that shows its counter).
set -e; cd "$(dirname "$0")/.."
LIBS=${LIBS:-$(cat target/classpath.txt 2>/dev/null || true)}; export LIBS
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dfaber.notebook=off -Dfaber.resolved=ids"          # the references are the research build's contexts: they are checked on the CONTROL, the notebook off and the line of closed goals with ids only (the flat notebook and the gist are the defaults and have their own guards)
bash build.sh
mkdir -p target/verify-classes target/features
javac -encoding UTF-8 --release 17 -cp "target/classes:$LIBS" -d target/verify-classes verify/src/golden/*.java
rc=0
for d in verify/features/reference/*/; do n=$(basename $d); goal=serve-user; [ "$n" = Scenario13Main ] && goal=track-preferences
  java -Dfaber.test.deliverOperationStarted=true -cp "target/verify-classes:target/classes:$LIBS" golden.FeatureRecorder faber.features.$n target/features/$n.txt $goal >/dev/null 2>&1 || true
  out=$(python3 verify/compare.py target/features/$n.txt $d) || rc=1
  printf '%-34s ' "$n"; printf '%s\n' "$out" | sed -n '1s/^verify: //; 1s/ are one of the contexts the reference produced at that call//; 1p; 2,4p'
done
java -Dfaber.test.deliverOperationStarted=true -cp "target/verify-classes:target/classes:$LIBS" golden.FeatureRecorder faber.example.Main target/features/example.txt >/dev/null 2>&1 || true
if grep -q 'id: "counter-01", type: "SimpleCounter"' target/features/example.txt; then echo "example (faber.example.Main)       smoke: it ran and its first context shows counter-01 (SimpleCounter)"; else echo "example (faber.example.Main)       SMOKE FAILED: its context does not show counter-01"; rc=1; fi
exit $rc
