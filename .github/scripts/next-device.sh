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

# Run the system checks separately so the original offline smoke report is retained.
run_calendar_checks() {
    local label=$1 suite=$2 report="$out/$1.txt"
    timeout 480s adb shell am instrument -w -r -e offlineAudit true -e class "$suite" "$app.test/$ns.CalendarTestRunner" | tee "$report"
    grep -Eq 'OK \([1-9][0-9]* tests?\)' "$report"
    if grep -Eq 'INSTRUMENTATION_STATUS_CODE: -[1-4]' "$report"; then return 1; fi
}
run_calendar_checks glass "$ns.GlassReaderTest"
adb exec-out run-as "$app" cat cache/glass.jpg > "$out/glass.jpg"
test -s "$out/glass.jpg"
run_calendar_checks delivery "$ns.CalendarDeliveryTest,$ns.ReminderRecoveryTest,$ns.WidgetHostRolloverTest"
run_calendar_checks controls "$ns.CalendarDialogTest,$ns.PreferenceCompatibilityTest,$ns.DayScrollTest"
run_calendar_checks print "$ns.CalendarPrintTest,$ns.PrintFormTest#realPrintEntryKeepsActionsVisibleAndSettingsAcrossRecreation,$ns.PrintFormTest#tallFormAndNumericKeyboardDoNotHideFooter"
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
