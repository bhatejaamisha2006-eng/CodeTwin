#!/bin/sh
# Builds and opens the CodeTwin window. Extra arguments are passed on, for example:
#   ./run.sh samples/class_lab3/Aarav.java samples/class_lab3/Diya.java
#   ./run.sh --folder samples/class_lab3
cd "$(dirname "$0")"
JAVA_BIN=$( [ -x /opt/homebrew/opt/openjdk@21/bin/java ] && echo /opt/homebrew/opt/openjdk@21/bin/ || echo "" )
./build.sh > /dev/null && "${JAVA_BIN}java" -cp out codetwin.Main "$@"
