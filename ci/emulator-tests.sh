#!/usr/bin/env bash
# Run one or both instrumentation-test modules on the already booted emulator.
# Exit 70 means emulator/ADB infrastructure failure; other nonzero codes are Gradle failures.
set -uo pipefail

if (( $# < 1 )); then echo "usage: emulator-tests.sh <liquidglass|sample|all>" >&2; exit 64; fi
module="$1"
case "$module" in
  liquidglass)
    tasks=(:liquidglass:connectedDebugAndroidTest)
    collect_screenshots=false
    ;;
  sample)
    tasks=(:sample:connectedDebugAndroidTest)
    collect_screenshots=true
    ;;
  all)
    tasks=(:liquidglass:connectedDebugAndroidTest :sample:connectedDebugAndroidTest)
    collect_screenshots=true
    ;;
  *)
    echo "Unsupported module: $module (use liquidglass, sample, or all)" >&2
    exit 64
    ;;
esac

ANDROID_SERIAL="$(printenv ANDROID_SERIAL 2>/dev/null || true)"
[[ -n "$ANDROID_SERIAL" ]] || ANDROID_SERIAL=emulator-5554
export ANDROID_SERIAL
BOOT_TIMEOUT="$(printenv BOOT_TIMEOUT 2>/dev/null || true)"; [[ -n "$BOOT_TIMEOUT" ]] || BOOT_TIMEOUT=180
TEST_TIMEOUT="$(printenv TEST_TIMEOUT 2>/dev/null || true)"; [[ -n "$TEST_TIMEOUT" ]] || TEST_TIMEOUT=900
ADB_TIMEOUT="$(printenv ADB_TIMEOUT 2>/dev/null || true)"; [[ -n "$ADB_TIMEOUT" ]] || ADB_TIMEOUT=15
POLL_SECONDS="$(printenv POLL_SECONDS 2>/dev/null || true)"; [[ -n "$POLL_SECONDS" ]] || POLL_SECONDS=5
OUT_DIR="$(printenv OUT_DIR 2>/dev/null || true)"; [[ -n "$OUT_DIR" ]] || OUT_DIR="$PWD/emulator-results/$module"
LOG="$OUT_DIR/gradle.log"
SHOTS=/data/local/tmp/liqueed-shots
mkdir -p "$OUT_DIR/shots"

adb_t() { timeout --foreground --signal=TERM --kill-after=5s "$ADB_TIMEOUT"s adb -s "$ANDROID_SERIAL" "$@"; }
online() {
  local state
  state="$(adb_t get-state 2>/dev/null)" || return 1
  [[ "$state" == device ]]
}
fail() { echo "::error title=Emulator/ADB failure::$1"; }

deadline=$((SECONDS + BOOT_TIMEOUT))
booted=false
echo "Waiting for Android boot on $ANDROID_SERIAL (max $BOOT_TIMEOUT seconds)..."
while (( SECONDS < deadline )); do
  if online; then
    boot="$(adb_t shell getprop sys.boot_completed 2>/dev/null)" || boot=""
    boot="$(printf '%s' "$boot" | tr -d '\r')"
    if [[ "$boot" == 1 ]] && adb_t shell pm path android >/dev/null 2>&1; then
      booted=true
      break
    fi
  fi
  sleep "$POLL_SECONDS"
done
if [[ "$booted" != true ]]; then
  fail "Device did not boot; instrumentation tests were not started."
  exit 70
fi

if ! adb_t shell mkdir -p "$SHOTS" >/dev/null 2>&1; then
  fail "ADB failed before tests while preparing screenshot storage."
  exit 70
fi

echo "Running ${tasks[*]} (max $TEST_TIMEOUT seconds)..."
setsid timeout --foreground --signal=TERM --kill-after=10s "$TEST_TIMEOUT"s gradle --no-daemon "${tasks[@]}" >"$LOG" 2>&1 &
pid=$!
while kill -0 "$pid" 2>/dev/null; do
  if ! online; then
    fail "$ANDROID_SERIAL disconnected during $module tests; stopping Gradle and issuing no further ADB commands."
    kill -TERM -- "-$pid" 2>/dev/null || true
    sleep 2
    kill -KILL -- "-$pid" 2>/dev/null || true
    wait "$pid" 2>/dev/null || true
    tail -n 120 "$LOG" || true
    exit 70
  fi
  sleep "$POLL_SECONDS"
done

wait "$pid"
status=$?
tail -n 120 "$LOG" || true

# Check once. If disconnected, never follow with logcat or pull.
if ! online; then
  fail "Device disappeared after tests; skipping logcat and screenshot collection."
  exit 70
fi
if ! adb_t logcat -d -b crash >"$OUT_DIR/crash-log.txt" 2>&1; then
  fail "Could not read crash log; skipping remaining ADB commands."
  exit 70
fi
if [[ "$collect_screenshots" == true ]]; then
  if ! adb_t pull "$SHOTS/." "$OUT_DIR/shots/"; then
    fail "Screenshot collection failed."
    exit 70
  fi
fi
if (( status != 0 )); then
  echo "::error title=Instrumentation test failure::${tasks[*]} exited with $status"
  exit "$status"
fi
echo "PASS: $module"
