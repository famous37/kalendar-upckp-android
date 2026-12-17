#!/usr/bin/env bash
# Only the fresh personal-test AVD, never a physical phone or a production package.
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 35
out="$RUNNER_TEMP/personal-runtime"
mkdir -p "$out/screens"
adb logcat -s PersonalCalendarQA:I > "$out/measurements.txt" &
stream=$!
collect_screens() {
    adb pull /sdcard/Pictures/KalendarThemeQA/. "$out/screens" || true
}
trap 'collect_screens; kill "$stream" 2>/dev/null || true' EXIT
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
# The user's tall dark print dialog lost its footer. Use the package already
# built by the connected debug test on a narrow disposable AVD, in both
# orientations at an enlarged system font. These are targeted form tests only.
app=com.shlemko.upckpcalendar.beta.personaltest
runner="$app.test/com.shlemko.upckpcalendar.CalendarTestRunner"
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
old_font="$(adb shell settings get system font_scale | tr -d '\r')"
old_ime="$(adb shell settings get secure show_ime_with_hard_keyboard | tr -d '\r')"
old_size="$(adb shell wm size | tr -d '\r' | sed -n 's/^Override size: //p')"
old_rotation="$(adb shell wm user-rotation | tr -d '\r')"
old_fixed="$(adb shell wm fixed-to-user-rotation | tr -d '\r')"
restore_display() {
    if [[ "$old_font" == null ]]; then adb shell settings delete system font_scale; else adb shell settings put system font_scale "$old_font"; fi
    if [[ "$old_ime" == null ]]; then adb shell settings delete secure show_ime_with_hard_keyboard; else adb shell settings put secure show_ime_with_hard_keyboard "$old_ime"; fi
    if [[ -z "$old_size" ]]; then adb shell wm size reset; else adb shell wm size "$old_size"; fi
    case "$old_fixed" in enabled|disabled|default)
        adb shell wm fixed-to-user-rotation "$old_fixed";;
        *) adb shell wm fixed-to-user-rotation default;;
    esac
    case "$old_rotation" in
        "lock 0"|"lock 1"|"lock 2"|"lock 3") adb shell wm user-rotation $old_rotation ;;
        *) adb shell wm user-rotation free ;;
    esac
}
trap 'restore_display || true; collect_screens; kill "$stream" 2>/dev/null || true' EXIT
adb shell wm size 840x1380
adb shell settings put system font_scale 1.6
adb shell settings put secure show_ime_with_hard_keyboard 1
# Lock actual display orientation, not just the user's preferred angle.
# API 35 can remain portrait while the launcher or picker requests portrait.
adb shell wm fixed-to-user-rotation enabled
for spec in "0 narrow-portrait" "1 narrow-landscape"; do
    read -r angle profile <<< "$spec"
    adb shell am force-stop "$app"
    adb shell wm user-rotation lock "$angle"
    test "$(adb shell wm user-rotation | tr -d '\r')" = "lock $angle"
    # Capture independently for triage. PrintFormTest still asserts the live
    # app configuration, actual keyboard visibility and footer geometry.
    adb shell dumpsys window displays > "$out/display-$profile.txt"
    adb shell cmd connectivity airplane-mode | grep -qi enabled
    adb shell am instrument -w -r -e class com.shlemko.upckpcalendar.PrintFormTest \
        -e printConfiguration "$profile" "$runner" | tee "$out/print-$profile.txt"
    grep -q '^OK (4 tests)' "$out/print-$profile.txt"
    if [[ "$profile" == narrow-portrait ]]; then
        adb shell am instrument -w -r -e class 'com.shlemko.upckpcalendar.CalendarNavigationPolishTest#narrowMonthKeepsSundayInViewAndExposesSelectedNode' \
          -e auditNarrowMonth true "$runner" | tee "$out/calendar-narrow-sunday.txt"
        grep -q '^OK (1 test)' "$out/calendar-narrow-sunday.txt"
    fi
done
restore_display
trap 'kill "$stream" 2>/dev/null || true' EXIT
adb pull /sdcard/Pictures/KalendarThemeQA/. "$out/screens"
grep -F 'TransitionsUs=' "$out/measurements.txt"
grep -F 'indexUs=' "$out/measurements.txt"
for theme in light dark system amoled; do
    for screen in home month about; do
        test -s "$out/screens/$theme-$screen.png"
    done
done
for screen in settings search favorites; do test -s "$out/screens/light-$screen.png"; done
for screen in print-dark-footer-{normal,narrow-portrait,narrow-landscape} ui-icon-atlas-{light,dark}; do
    test -s "$out/screens/$screen.png"
done
