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
ADB_TIMEOUT="$(printenv ADB_TIMEOUT 2>/dev/null || true)"; [[ -n "$ADB_TIMEOUT" ]] || ADB_TIMEOUT=8
ADB_RETRY_ATTEMPTS="$(printenv ADB_RETRY_ATTEMPTS 2>/dev/null || true)"; [[ -n "$ADB_RETRY_ATTEMPTS" ]] || ADB_RETRY_ATTEMPTS=3
ADB_RETRY_DELAY="$(printenv ADB_RETRY_DELAY 2>/dev/null || true)"; [[ -n "$ADB_RETRY_DELAY" ]] || ADB_RETRY_DELAY=2
POST_TEST_RECONNECT_TIMEOUT="$(printenv POST_TEST_RECONNECT_TIMEOUT 2>/dev/null || true)"; [[ -n "$POST_TEST_RECONNECT_TIMEOUT" ]] || POST_TEST_RECONNECT_TIMEOUT=45
POLL_SECONDS="$(printenv POLL_SECONDS 2>/dev/null || true)"; [[ -n "$POLL_SECONDS" ]] || POLL_SECONDS=5
OUT_DIR="$(printenv OUT_DIR 2>/dev/null || true)"; [[ -n "$OUT_DIR" ]] || OUT_DIR="$PWD/emulator-results/$module"
LOG="$OUT_DIR/gradle.log"
SHOTS=/data/local/tmp/liqueed-shots
mkdir -p "$OUT_DIR/shots"

adb_t() { timeout --foreground --signal=TERM --kill-after=3s "$ADB_TIMEOUT"s adb -s "$ANDROID_SERIAL" "$@"; }
adb_server_t() { timeout --foreground --signal=TERM --kill-after=3s "$ADB_TIMEOUT"s adb "$@"; }

# A single failed adb get-state is not proof that the emulator is gone.
# Recover the host adb daemon once and retry before reporting the device offline.
online() {
  local attempt state
  for ((attempt = 1; attempt <= ADB_RETRY_ATTEMPTS; attempt++)); do
    state="$(adb_t get-state 2>/dev/null)" || state=""
    if [[ "$state" == device ]]; then
      return 0
    fi
    if (( attempt == 1 )); then
      adb_server_t start-server >/dev/null 2>&1 || true
    fi
    if (( attempt < ADB_RETRY_ATTEMPTS )); then
      sleep "$ADB_RETRY_DELAY"
    fi
  done
  return 1
}

wait_until_online() {
  local timeout_seconds="$1"
  local deadline=$((SECONDS + timeout_seconds))
  while (( SECONDS < deadline )); do
    if online; then return 0; fi
    sleep "$POLL_SECONDS"
  done
  return 1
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

# Headless Android emulators can boot with automatic brightness or a dim display state.
# Force a deterministic, awake, full-brightness display before pixel-based screenshots.
prepare_display() {
  local setting_error=false
  adb_t shell settings put system screen_brightness_mode 0 || setting_error=true
  adb_t shell settings put system screen_brightness 255 || setting_error=true
  adb_t shell settings put system screen_brightness_float 1.0 || setting_error=true
  adb_t shell settings put system screen_auto_brightness_adj 0 || setting_error=true
  adb_t shell settings put system screen_off_timeout 2147483647 || setting_error=true
  adb_t shell settings put global low_power 0 || setting_error=true
  adb_t shell svc power stayon true || setting_error=true
  adb_t shell input keyevent KEYCODE_WAKEUP || setting_error=true
  sleep 2

  {
    echo "screen_brightness_mode=$(adb_t shell settings get system screen_brightness_mode 2>&1)"
    echo "screen_brightness=$(adb_t shell settings get system screen_brightness 2>&1)"
    echo "screen_brightness_float=$(adb_t shell settings get system screen_brightness_float 2>&1)"
    echo "screen_auto_brightness_adj=$(adb_t shell settings get system screen_auto_brightness_adj 2>&1)"
    echo "screen_off_timeout=$(adb_t shell settings get system screen_off_timeout 2>&1)"
    adb_t shell dumpsys power
  } > "$OUT_DIR/display-state.txt" 2>&1 || setting_error=true

  if [[ "$setting_error" == true ]]; then
    fail "Could not force and verify a stable full-brightness emulator display."
    return 1
  fi
  echo "Emulator display forced to manual brightness 255 / float 1.0; stay-awake enabled."
}

if ! prepare_display; then
  exit 70
fi

if ! adb_t shell mkdir -p "$SHOTS" >/dev/null 2>&1; then
  fail "ADB failed before tests while preparing screenshot storage."
  exit 70
fi

echo "Running ${tasks[*]} (max $TEST_TIMEOUT seconds)..."
setsid timeout --foreground --signal=TERM --kill-after=10s "$TEST_TIMEOUT"s gradle --no-daemon "${tasks[@]}" >"$LOG" 2>&1 &
pid=$!
wait "$pid"
status=$?
tail -n 120 "$LOG" || true

# Allow a short ADB recovery window after instrumentation completes. If the device
# still cannot be reached, do not issue logcat/pull commands against a missing device.
if ! wait_until_online "$POST_TEST_RECONNECT_TIMEOUT"; then
  fail "Device remained unavailable after tests; skipping logcat and screenshot collection."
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
