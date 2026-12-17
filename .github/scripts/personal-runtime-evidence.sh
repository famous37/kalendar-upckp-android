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
# Gradle's host-side Unified Test Platform dependencies may not have been
# fetched by assembleDebugAndroidTest. Do not rerun failed device tests.
# Only a documented UTP cache miss before instrumentation may warm the HOST.
connected=(--no-daemon -PpersonalTest -Pandroid.testInstrumentationRunnerArguments.offlineAudit=true :app:connectedDebugAndroidTest)
adb shell cmd connectivity airplane-mode | grep -qi enabled
if ! gradle --offline "${connected[@]}" 2>&1 | tee "$RUNNER_TEMP/connected-offline.log"; then
    grep -Fq ':app:_internal-unified-test-platform-' "$RUNNER_TEMP/connected-offline.log"
    grep -Eqi 'No cached version of .+ available for offline mode' "$RUNNER_TEMP/connected-offline.log"
    if grep -Eiq 'Starting [0-9]+ tests|Tests on .+ failed| > .+ FAILED$' "$RUNNER_TEMP/connected-offline.log"; then exit 1; fi
    echo "UTP host cache miss before instrumentation; Android device stays in airplane mode."
    adb shell cmd connectivity airplane-mode | grep -qi enabled
    gradle "${connected[@]}"
fi
adb shell cmd connectivity airplane-mode | grep -qi enabled
adb pull /sdcard/Pictures/KalendarThemeQA/. "$out/screens"
grep -F 'TransitionsUs=' "$out/measurements.txt"
grep -F 'indexUs=' "$out/measurements.txt"
for theme in light dark system amoled; do
    for screen in home month about; do
        test -s "$out/screens/$theme-$screen.png"
    done
done
for screen in settings search favorites; do test -s "$out/screens/light-$screen.png"; done
