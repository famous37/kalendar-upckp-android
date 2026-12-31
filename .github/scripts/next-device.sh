#!/usr/bin/env bash
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.shlemko.upckpcalendar.beta.personaltest
ns=com.shlemko.upckpcalendar
out="$RUNNER_TEMP/device"
mkdir -p "$out"
trap 'adb logcat -b crash -d > "$out/crash.txt" || true; adb exec-out screencap -p > "$out/last.png" || true' EXIT
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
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
    local label=$1 suite=$2 expected=${3:-} report="$out/$1.txt"
    timeout 480s adb shell am instrument -w -r -e offlineAudit true -e class "$suite" "$app.test/$ns.CalendarTestRunner" | tee "$report"
    grep -Eq 'OK \([1-9][0-9]* tests?\)' "$report"
    if grep -Eq 'INSTRUMENTATION_STATUS_CODE: -[1-4]' "$report"; then return 1; fi
    # A positive total alone could hide an unselected/undiscovered new class.
    if [[ -n "$expected" ]]; then grep -Eq "OK \($expected tests?\)" "$report"; fi
}
run_calendar_checks glass "$ns.GlassReaderTest"
adb exec-out run-as "$app" cat cache/glass.jpg > "$out/glass.jpg"
test -s "$out/glass.jpg"
run_calendar_checks delivery "$ns.CalendarDeliveryTest,$ns.ReminderRecoveryTest,$ns.WidgetHostRolloverTest"
run_calendar_checks controls "$ns.CalendarDialogTest,$ns.PreferenceCompatibilityTest,$ns.DayScrollTest"
# New reader/shell gates are explicit so the user-approved APK cannot be
# delivered after only the older calendar smoke selection.
run_calendar_checks prayerbook "$ns.PrayerBookNavigationTest" 4
run_calendar_checks chrome "$ns.SystemBarsTest,$ns.BottomNavigationStyleTest,$ns.UiFeedbackAndSettingsTest,$ns.UiIconAuditTest,$ns.GlobalTypographyTest" 8
for theme in 1 2 3; do
    for screen in DAY MONTH SEARCH FAVORITES PRAYERBOOK SETTINGS ABOUT ARTICLE; do
        adb exec-out run-as "$app" cat "files/chrome-$theme-$screen.png" > "$out/chrome-$theme-$screen.png"
        test -s "$out/chrome-$theme-$screen.png"
    done
done
adb exec-out run-as "$app" cat files/translucent-bars.png > "$out/translucent-bars.png"
test -s "$out/translucent-bars.png"
for theme in light dark; do
    adb pull "/sdcard/Pictures/KalendarThemeQA/ui-icon-atlas-$theme.png" "$out/ui-icon-atlas-$theme.png"
    test -s "$out/ui-icon-atlas-$theme.png"
done

# Original navigation, actual airplane-mode asset loading and new widget
# rendering at real Android sizes (including the new daily quotations).
run_calendar_checks navigation "$ns.CalendarNavigationPolishTest#relatedCommemorationsBackAndReturnAfterRecreation,$ns.CalendarNavigationPolishTest#pickerRejectsCivilCenturyLeapAndAcceptsJulianLeap,$ns.CalendarNavigationPolishTest#searchBackRetainsYearAndFixedBookmarkStaysInThatCivilYear,$ns.CalendarNavigationPolishTest#monthPickerKeepsTheSelectedDayWhenDatesAreConfirmedUnchanged,$ns.OfflineCalendarTest,$ns.LocalePreferenceTest,$ns.CommemorationUiTest,$ns.LifeShareIntentTest" 10
run_calendar_checks widgets "$ns.DayWidgetRenderingTest,$ns.MonthWidgetRenderingTest,$ns.WidgetHighlightsLayoutTest,$ns.DailyThoughtWidgetTest,$ns.BibleQuoteWidgetRenderingTest" 7

run_calendar_checks print "$ns.CalendarPrintTest,$ns.PrintFormTest#realPrintEntryKeepsActionsVisibleAndSettingsAcrossRecreation,$ns.PrintFormTest#tallFormAndNumericKeyboardDoNotHideFooter"
# The CI shelf is a sample. These tests exercise native page flow, contents
# links, book-format UI and explicit refusal of a partial lives collection;
# they do not claim a complete annual lives PDF from the sample.
run_calendar_checks print_links "$ns.CalendarPrintLivesTest,$ns.CalendarPrintNavigationTest,$ns.PrintLivesTest,$ns.PrintFormTest#livesEditionUsesBookFormatsAndSurvivesRecreation" 8
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
