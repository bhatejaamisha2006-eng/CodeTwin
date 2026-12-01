#!/bin/sh
# Builds CodeTwin and starts the website at http://localhost:8080 (or the port given).
cd "$(dirname "$0")"
JAVA_BIN=$( [ -x /opt/homebrew/opt/openjdk@21/bin/java ] && echo /opt/homebrew/opt/openjdk@21/bin/ || echo "" )
./build.sh > /dev/null && "${JAVA_BIN}java" -cp out codetwin.web.WebServer "$@"
