#!/bin/bash
# Records the REFERENCE transcript from the research build (src-R2.40.zip, compiled): REF_CP is its classes directory and resources, then the dependency jars.
# Run it three times and compare the runs: a context that is not identical across runs of the same build is a race of the script, not a reference.
set -e; cd "$(dirname "$0")/.."
[ -z "${REF_CP:-}" ] && { echo "set REF_CP to the classes of the research build (R2.40), its resources and the dependency jars" >&2; exit 1; }
mkdir -p target/verify-ref && javac -encoding UTF-8 --release 17 -cp "$REF_CP" -d target/verify-ref verify/src/golden/*.java
java -cp "target/verify-ref:$REF_CP" golden.TranscriptRecorder inbox "${1:-target/inbox-reference.txt}" >/dev/null 2>&1 || true
echo "recorded ${1:-target/inbox-reference.txt}"
