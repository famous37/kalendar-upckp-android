#!/usr/bin/env bash
# Only the fresh personal-test AVD, never a physical phone or a production package.
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 35
out="$RUNNER_TEMP/personal-runtime"
mkdir -p "$out/screens"
adb logcat -s PersonalCalendarQA:I > "$out/measurements.txt" &
stream=$!
trap 'kill "$stream" 2>/dev/null || true' EXIT
gradle --offline --no-daemon -PpersonalTest -Pandroid.testInstrumentationRunnerArguments.offlineAudit=true :app:connectedDebugAndroidTest
adb pull /sdcard/Pictures/KalendarThemeQA/. "$out/screens"
grep -F 'TransitionsUs=' "$out/measurements.txt"
grep -F 'indexUs=' "$out/measurements.txt"
for theme in light dark system amoled; do
    for screen in home month about; do
        test -s "$out/screens/$theme-$screen.png"
    done
done
for screen in settings search favorites; do test -s "$out/screens/light-$screen.png"; done
