#!/usr/bin/env bash
set -euo pipefail
api="${1:?Android API is required}"
temp="${RUNNER_TEMP:-/tmp}"
collect_diagnostics() {
  adb shell dumpsys window > "$temp/window-focus-$1.txt" || true
  adb logcat -d -t 2000 > "$temp/emulator-logcat.txt" || true
}
adb wait-for-device
bash .github/scripts/prepare-test-emulator.sh
if ! gradle --offline --no-daemon :app:connectedDebugAndroidTest; then
  collect_diagnostics first
  if [ "$api" != "24" ]; then exit 1; fi
  bash .github/scripts/prepare-test-emulator.sh
  if ! gradle --offline --no-daemon :app:connectedDebugAndroidTest; then
    collect_diagnostics second
    exit 1
  fi
fi
mkdir -p screenshots
if [ "$api" = "37.0" ]; then bash .github/scripts/check-month-sizes.sh; fi
if [ "$api" != "24" ]; then adb pull /sdcard/Pictures/KalendarThemeQA/. screenshots/; fi
