#!/bin/sh
# Compiles CodeTwin into the "out" folder.
cd "$(dirname "$0")"
JAVA_BIN=$( [ -x /opt/homebrew/opt/openjdk@21/bin/javac ] && echo /opt/homebrew/opt/openjdk@21/bin/ || echo "" )
rm -rf out && "${JAVA_BIN}javac" -Xlint:all --release 17 -d out $(find src -name '*.java') \
  && mkdir -p out/codetwin/web && cp -R src/codetwin/web/static out/codetwin/web/ && echo "Build OK"
