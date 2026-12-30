#!/usr/bin/env bash
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.shlemko.upckpcalendar.beta.personaltest
ns=com.shlemko.upckpcalendar
out="$RUNNER_TEMP/device"
mkdir -p "$out"
trap 'adb logcat -b crash -d > "$out/crash.txt" || true; adb exec-out screencap -p > "$out/last.png" || true' EXIT
adb shell cmd connectivity airplane-mode enable
adb install -t app/build/outputs/apk/debug/app-debug.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb logcat -c
adb shell am start -W -n "$app/$ns.MainActivity"
adb shell uiautomator dump /sdcard/day.xml
adb pull /sdcard/day.xml "$out/day.xml"
adb exec-out screencap -p > "$out/day.png"
timeout 480s adb shell am instrument -w -r -e class "$ns.NextCalendarTest,$ns.EnglishCalendarTest,$ns.LiturgicalSurfaceTest,$ns.BackupFileTest,$ns.ReminderCategoriesTest,$ns.ShareCardContentTest,$ns.ReaderSelectionsTest" "$app.test/$ns.CalendarTestRunner" | tee "$out/tests.txt"
grep -Eq 'OK \([1-9][0-9]* tests?\)' "$out/tests.txt"
! grep -Eq 'INSTRUMENTATION_STATUS_CODE: -[1-4]' "$out/tests.txt"
