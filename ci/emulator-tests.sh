#!/usr/bin/env bash
set -euo pipefail
status=0
gradle --no-daemon --continue connectedDebugAndroidTest || status=$?
# Surface assertion messages directly in the job log.
find liquidglass/build sample/build -name 'TEST-*.xml' -exec grep -h -A4 -E '<testcase|<failure' {} + || true
mkdir -p shots
adb pull /data/local/tmp/liqueed-shots/. shots/ || true
exit $status
