#!/usr/bin/env bash
# Local type-check against the compile classpath. No output = clean. CP_DIR holds cp.txt and jars/.
cd "$(dirname "$0")/.." || exit 1
CP_DIR=${CP_DIR:-/home/claude/tylermessick/cp}; CP=$(sed "s#^#$CP_DIR/#" "$CP_DIR/cp.txt" | paste -sd:); OUT=$(mktemp -d)
find src/main/java -name '*.java' > "$OUT/s.txt"
JAVA_TOOL_OPTIONS= _JAVA_OPTIONS= javac -Xmaxerrs 200 -proc:none -nowarn -d "$OUT/c" -cp "$CP" @"$OUT/s.txt" 2>&1 | grep -v '^Note:\|^Picked'; rm -rf "$OUT"
