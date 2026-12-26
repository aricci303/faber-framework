#!/bin/bash
# Compiles the clean tree into target/classes (Java 17). LIBS: the dependency jars, colon separated (the org.json jar and the Anthropic SDK and its dependencies);
# if it is not set, target/classpath.txt is used (the file `mvn dependency:build-classpath -Dmdep.outputFile=target/classpath.txt` writes).
set -e; cd "$(dirname "$0")"
LIBS=${LIBS:-$(cat target/classpath.txt 2>/dev/null || true)}
[ -z "$LIBS" ] && { echo "set LIBS to the dependency jars (colon separated), or write target/classpath.txt" >&2; exit 1; }
rm -rf target/classes.new && mkdir -p target/classes.new
javac -encoding UTF-8 --release 17 -Xlint:none -d target/classes.new -cp "$LIBS" $(find src/main/java -name '*.java')       # a failed compile leaves target/classes as it was
cp -r src/main/resources/* target/classes.new/
rm -rf target/classes && mv target/classes.new target/classes
echo "built: $(find target/classes -name '*.class' | wc -l) classes, $(find src/main/java -name '*.java' | xargs cat | wc -l) lines of source"
