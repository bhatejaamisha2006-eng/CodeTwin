#!/bin/sh
# Builds CodeTwin.jar and a zip with the jar, the source code and the samples, ready to share.
cd "$(dirname "$0")"
JAVA_BIN=$( [ -x /opt/homebrew/opt/openjdk@21/bin/jar ] && echo /opt/homebrew/opt/openjdk@21/bin/ || echo "" )
./build.sh > /dev/null && "${JAVA_BIN}jar" --create --file CodeTwin.jar --main-class codetwin.Main -C out . \
  && rm -f CodeTwin_share.zip \
  && zip -qr CodeTwin_share.zip CodeTwin.jar README.md Dockerfile src test samples build.sh run.sh test.sh run.bat run-web.sh run-web.bat \
  && echo "Created CodeTwin.jar and CodeTwin_share.zip"
