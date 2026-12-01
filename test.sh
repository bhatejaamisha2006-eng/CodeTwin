#!/bin/sh
# Builds CodeTwin and runs the automated checks.
cd "$(dirname "$0")"
JAVA_BIN=$( [ -x /opt/homebrew/opt/openjdk@21/bin/java ] && echo /opt/homebrew/opt/openjdk@21/bin/ || echo "" )
./build.sh > /dev/null && "${JAVA_BIN}javac" -cp out -d out-test test/codetwin/SelfTest.java && "${JAVA_BIN}java" -cp out:out-test codetwin.SelfTest
