#!/usr/bin/env bash
# Offline smoke tests for the emulator runner using mocked adb and Gradle.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/bin"

cat > "$tmp/bin/adb" <<'MOCK'
#!/usr/bin/env bash
set -u
if [[ "$1" == -s ]]; then shift 2; fi
cmd="$1"; shift
echo "$cmd $*" >> "$MOCK_CALL_LOG"
case "$cmd" in
  get-state)
    if [[ "$MOCK_MODE" == transient && ! -f "$MOCK_TRANSIENT_DONE" ]]; then
      touch "$MOCK_TRANSIENT_DONE"
      echo offline
      exit 1
    fi
    state="$(cat "$MOCK_STATE")"
    if [[ "$state" != device ]]; then echo "$state"; exit 1; fi
    echo device
    ;;
  shell)
    sub="$1"; shift
    case "$sub" in
      getprop)
        if [[ "$MOCK_MODE" == noboot ]]; then echo; else echo 1; fi
        ;;
      pm) echo package:/system/framework/framework-res.apk ;;
      *) exit 0 ;;
    esac
    ;;
  logcat) exit 0 ;;
  pull)
    dest="$2"; mkdir -p "$dest"; echo mock > "$dest/mock.png"
    ;;
  *) exit 0 ;;
esac
MOCK

cat > "$tmp/bin/gradle" <<'MOCK'
#!/usr/bin/env bash
printf '%s\n' "$@" > "$MOCK_GRADLE_CALL_LOG"
case "$MOCK_MODE" in
  ok|transient) exit 0 ;;
  testfail) exit 1 ;;
  dies) echo offline > "$MOCK_STATE"; exit 0 ;;
  hang) sleep 30 ;;
  *) exit 99 ;;
esac
MOCK
chmod +x "$tmp/bin/adb" "$tmp/bin/gradle"

case_run() {
  name="$1"; expected="$2"; mode="$3"; module=liquidglass
  if (( $# >= 4 )); then module="$4"; fi
  state="$tmp/$name.state"; calls="$tmp/$name.calls"; gradle_args="$tmp/$name.gradle-args"; transient="$tmp/$name.transient"
  echo device > "$state"
  set +e
  PATH="$tmp/bin:$PATH" MOCK_MODE="$mode" MOCK_STATE="$state" MOCK_CALL_LOG="$calls" MOCK_GRADLE_CALL_LOG="$gradle_args" MOCK_TRANSIENT_DONE="$transient" \
    ANDROID_SERIAL=emulator-5554 ADB_TIMEOUT=2 ADB_RETRY_ATTEMPTS=2 ADB_RETRY_DELAY=1 \
    BOOT_TIMEOUT=3 TEST_TIMEOUT=2 POST_TEST_RECONNECT_TIMEOUT=4 POLL_SECONDS=1 \
    OUT_DIR="$tmp/$name-out" bash "$root/ci/emulator-tests.sh" "$module"
  got=$?
  set -e
  if [[ "$got" != "$expected" ]]; then echo "$name: expected $expected, got $got" >&2; exit 1; fi
  echo "PASS $name (exit=$got)"
}

case_run ok 0 ok
for expected in \
  'shell settings put system screen_brightness_mode 0' \
  'shell settings put system screen_brightness 255' \
  'shell settings put system screen_brightness_float 1.0' \
  'shell svc power stayon true' \
  'shell input keyevent KEYCODE_WAKEUP'; do
  if ! grep -Fxq "$expected" "$tmp/ok.calls"; then
    echo "display setup: expected adb call: $expected" >&2
    exit 1
  fi
done
if [[ ! -s "$tmp/ok-out/display-state.txt" ]]; then
  echo "display setup: expected a saved display-state diagnostic" >&2
  exit 1
fi
case_run sample 0 ok sample
case_run transient 0 transient
if ! grep -Fxq 'start-server ' "$tmp/transient.calls"; then
  echo "transient: expected adb server recovery attempt" >&2
  exit 1
fi
case_run all 0 ok all
if ! grep -Fxq ':liquidglass:connectedDebugAndroidTest' "$tmp/all.gradle-args" || \
   ! grep -Fxq ':sample:connectedDebugAndroidTest' "$tmp/all.gradle-args"; then
  echo "all: expected both instrumentation tasks in one Gradle invocation" >&2
  exit 1
fi
case_run testfail 1 testfail
case_run dies 70 dies
case_run hang 124 hang
case_run noboot 70 noboot
if grep -Eq '^(logcat|pull) ' "$tmp/dies.calls"; then
  echo "ADB command issued after device disconnect" >&2
  exit 1
fi
echo "All offline emulator runner tests passed."
