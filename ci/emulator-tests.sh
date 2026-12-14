#!/usr/bin/env bash
set -euo pipefail
status=0
gradle --no-daemon :liquidglass:connectedDebugAndroidTest || status=$?
# Surface assertion messages directly in the job log.
find liquidglass/build -name 'TEST-*.xml' -exec grep -h -A6 -E '<testcase|<failure' {} + || true
exit $status
