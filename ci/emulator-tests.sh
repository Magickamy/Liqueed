#!/usr/bin/env bash
set -euo pipefail
status=0
report() {
  # Surface assertion messages directly in the job log.
  find "$1/build" -name 'TEST-*.xml' -exec grep -h -A4 -E '<testcase|<failure' {} + || true
}
# One module at a time: they share a single emulator.
gradle --no-daemon :liquidglass:connectedDebugAndroidTest || status=$?
report liquidglass
gradle --no-daemon :sample:connectedDebugAndroidTest || status=$?
report sample
adb logcat -d -b crash | tail -40 || true
mkdir -p shots
adb pull /data/local/tmp/liqueed-shots/. shots/ || true
exit $status
