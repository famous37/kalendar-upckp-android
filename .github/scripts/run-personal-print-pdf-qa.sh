#!/usr/bin/env bash
set -euo pipefail
out="${RUNNER_TEMP:?}/print-qa"
mkdir -p "$out/pdfs"
pkg=com.shlemko.upckpcalendar.beta.personaltest
testpkg="$pkg.test"
runner="$testpkg/com.shlemko.upckpcalendar.CalendarTestRunner"
adb wait-for-device
trap 'adb logcat -d -t 3000 > "$out/logcat.txt" || true' EXIT
adb install -t app/build/outputs/apk/debug/app-debug.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm list instrumentation | tee "$out/instrumentation.txt"
grep -F "$runner" "$out/instrumentation.txt"
set +e
adb shell am instrument -w -r -e class com.shlemko.upckpcalendar.CalendarPrintExportTest -e exportPrintSuite true "$runner" | tee "$out/android-test.txt"
instrument_rc=${PIPESTATUS[0]}
set -e
# Keep partial exports even if an edition fails to render.
adb pull "/sdcard/Android/data/$pkg/files/calendar-print-qa-2027/." "$out/pdfs/" || true
qa_rc=0
python tools/check_print_release.py "$out/pdfs" --output "$out/report.json" --render-dir "$out/rendered" || qa_rc=$?
test "$instrument_rc" -eq 0
grep -F 'OK (1 test)' "$out/android-test.txt"
test "$qa_rc" -eq 0
