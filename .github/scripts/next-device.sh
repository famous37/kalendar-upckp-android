#!/usr/bin/env bash
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.shlemko.upckpcalendar.beta.alpha18.personaltest
ns=com.shlemko.upckpcalendar
out="$RUNNER_TEMP/device"
mkdir -p "$out"
trap 'adb logcat -b crash -d > "$out/crash.txt" || true; adb exec-out screencap -p > "$out/last.png" || true' EXIT
# Let provisioning finish before changing radios. On a fresh AVD, the
# Wi-Fi service can restore its saved connection after sys.boot_completed.
isolate_emulator() {
    adb shell input keyevent KEYCODE_WAKEUP
    adb shell wm dismiss-keyguard
    adb shell cmd connectivity airplane-mode enable
    adb shell svc data disable
    for try in {1..12}; do
        adb shell svc wifi disable
        adb shell cmd wifi set-wifi-enabled disabled || true
        sleep 2
        if adb shell cmd wifi status | grep -qi 'Wi-Fi is disabled'; then break; fi
    done
    adb shell cmd wifi status || true
    test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
}
adb shell svc power stayon true
adb shell settings put global wifi_wakeup_enabled 0
adb shell settings put global wifi_scan_always_enabled 0
adb shell settings put global airplane_mode_radios cell,bluetooth,wifi,nfc,wimax
adb shell settings put global airplane_mode_toggleable_radios bluetooth
sleep 12
isolate_emulator
adb install -t app/build/outputs/apk/debug/app-debug.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb logcat -c
adb shell am start -W -n "$app/$ns.MainActivity"
adb shell uiautomator dump /sdcard/day.xml
adb pull /sdcard/day.xml "$out/day.xml"
adb exec-out screencap -p > "$out/day.png"
python3 tools/test-return-to-today.py "$app" "$ns.MainActivity" "$out"
# Collect every independent suite, even after a test assertion fails. A partial
# run is never green: command errors, unexpected counts, ignored/skipped cases,
# lost airplane mode and missing evidence all make the final step fail.
failed=()
suite_passed=false
summary="$out/suite-status.tsv"
printf 'suite\tstatus\tdetail\n' > "$summary"
record_failure() {
    local label=$1 detail=$2
    failed+=("$label")
    printf '%s\tFAIL\t%s\n' "$label" "$detail" | tee -a "$summary"
    echo "::error::Device check $label: $detail"
}
record_skip() {
    printf '%s\tSKIP\t%s\n' "$1" "$2" | tee -a "$summary"
}
airplane_on() {
    local status
    status=$(adb shell settings get global airplane_mode_on | tr -d '\r') || return 1
    [[ "$status" == 1 ]]
}
run_calendar_checks() {
    local label=$1 suite=$2 expected=$3 report="$out/$1.txt" audit=${4:-true}
    local args=() reason=()
    suite_passed=false
    if ! airplane_on; then
        record_failure "$label" "Airplane mode is off before suite; not running this suite online"
        # Re-establish the isolated test environment for the remaining suites.
        adb shell cmd connectivity airplane-mode enable || true
        adb shell svc wifi disable || true
        adb shell svc data disable || true
        return 0
    fi
    if [[ "$audit" == true ]]; then args=(-e offlineAudit true); fi
    if ! timeout 480s adb shell am instrument -w -r "${args[@]}" -e class "$suite" "$app.test/$ns.CalendarTestRunner" | tee "$report"; then
        reason+=("instrumentation command failed or timed out")
    fi
    if ! grep -Eq "^[[:space:]]*OK \($expected tests?\)[[:space:]]*$" "$report"; then
        reason+=("expected exactly $expected successful tests")
    fi
    if grep -Eq 'INSTRUMENTATION_STATUS_CODE: -[1-4]' "$report"; then
        reason+=("failed, ignored or skipped test case")
    fi
    if ! airplane_on; then
        reason+=("airplane mode was lost")
        adb shell cmd connectivity airplane-mode enable || true
        adb shell svc wifi disable || true
        adb shell svc data disable || true
    fi
    if ((${#reason[@]})); then
        record_failure "$label" "${reason[*]}"
        # Capture this failure before subsequent tests alter the screen. A timed
        # out instrumentation must be stopped to let the next suite run safely.
        timeout 10s adb logcat -b crash -d > "$out/$label-crash.txt" || true
        timeout 10s adb exec-out screencap -p > "$out/$label-failed.png" || true
        timeout 10s adb shell am force-stop "$app.test" || true
        timeout 10s adb shell am force-stop "$app" || true
    else
        suite_passed=true
        printf '%s\tPASS\t%s tests\n' "$label" "$expected" | tee -a "$summary"
    fi
}
capture_app_file() {
    local source=$1 dest=$2
    if ! adb exec-out run-as "$app" cat "$source" > "$out/$dest" || [[ ! -s "$out/$dest" ]]; then
        rm -f "$out/$dest"
        record_failure "evidence:$dest" "Missing device artifact $source"
    fi
}
# Preserve the original smoke report and selections. Its exact count is 36.
run_calendar_checks tests "$ns.NextCalendarTest,$ns.EnglishCalendarTest,$ns.LiturgicalSurfaceTest,$ns.BackupFileTest,$ns.ReminderCategoriesTest,$ns.ShareCardContentTest,$ns.ReaderSelectionsTest" 36 false

run_calendar_checks glass "$ns.GlassReaderTest" 1
if "$suite_passed"; then
    capture_app_file cache/glass.jpg glass.jpg
else
    record_skip evidence:glass.jpg "GlassReaderTest suite failed"
fi
run_calendar_checks delivery "$ns.CalendarDeliveryTest,$ns.ReminderRecoveryTest,$ns.WidgetHostRolloverTest,$ns.TodayReturnTest" 14
run_calendar_checks controls "$ns.CalendarDialogTest,$ns.PreferenceCompatibilityTest,$ns.DayScrollTest" 12
# New reader/shell gates are explicit so the user-approved APK cannot be
# delivered after only the older calendar smoke selection.
run_calendar_checks prayerbook "$ns.PrayerBookNavigationTest,$ns.PrayerSwipeNavigationTest,$ns.PrayerBookProvenanceTest" 7
run_calendar_checks chrome "$ns.SystemBarsTest,$ns.BottomNavigationStyleTest,$ns.UiFeedbackAndSettingsTest,$ns.UiIconAuditTest,$ns.GlobalTypographyTest" 8
if "$suite_passed"; then
    for theme in 1 2 3; do
        for screen in DAY MONTH SEARCH FAVORITES PRAYERBOOK SETTINGS ABOUT ARTICLE; do
            capture_app_file "files/chrome-$theme-$screen.png" "chrome-$theme-$screen.png"
        done
    done
    capture_app_file files/translucent-bars.png translucent-bars.png
    for theme in light dark; do
        image="ui-icon-atlas-$theme.png"
        if ! adb pull "/sdcard/Pictures/KalendarThemeQA/$image" "$out/$image" || [[ ! -s "$out/$image" ]]; then
            rm -f "$out/$image"
            record_failure "evidence:$image" "Missing device icon atlas"
        fi
    done
else
    record_skip evidence:chrome "Chrome suite failed; no dependent screenshots/atlases claimed"
fi

# Original navigation, actual airplane-mode asset loading and new widget
# rendering at real Android sizes (including the new daily quotations).
isolate_emulator
adb shell dumpsys connectivity | grep -E 'Active default network|NetworkAgentInfo.*CONNECTED' | head -12 || true
run_calendar_checks navigation "$ns.CalendarNavigationPolishTest#relatedCommemorationsBackAndReturnAfterRecreation,$ns.CalendarNavigationPolishTest#pickerRejectsCivilCenturyLeapAndAcceptsJulianLeap,$ns.CalendarNavigationPolishTest#searchBackRetainsYearAndFixedBookmarkStaysInThatCivilYear,$ns.CalendarNavigationPolishTest#monthPickerKeepsTheSelectedDayWhenDatesAreConfirmedUnchanged,$ns.OfflineCalendarTest,$ns.LocalePreferenceTest,$ns.CommemorationUiTest,$ns.LifeShareIntentTest,$ns.DayQuoteActionsTest,$ns.MonthGeometryTest" 14
run_calendar_checks widgets "$ns.DayWidgetRenderingTest,$ns.MonthWidgetRenderingTest,$ns.WidgetHighlightsLayoutTest,$ns.DailyThoughtWidgetTest,$ns.BibleQuoteWidgetRenderingTest" 7

run_calendar_checks print "$ns.CalendarPrintTest,$ns.PrintFormTest#realPrintEntryKeepsActionsVisibleAndSettingsAcrossRecreation,$ns.PrintFormTest#tallFormAndNumericKeyboardDoNotHideFooter,$ns.PrintFormTest#bulletinSharesPrintControlsAndRetainsDraft" 16
# The CI shelf is a sample. These tests exercise native page flow, contents
# links, book-format UI and explicit refusal of a partial lives collection;
# they do not claim a complete annual lives PDF from the sample.
run_calendar_checks print_links "$ns.CalendarPrintLivesTest,$ns.CalendarPrintNavigationTest,$ns.PrintLivesTest,$ns.PrintFormTest#livesEditionUsesBookFormatsAndSurvivesRecreation" 8
run_calendar_checks prayer_print "$ns.PrayerPrintTest" 4
run_calendar_checks menus "$ns.UnifiedMenusTest" 1
if "$suite_passed"; then
    for lang in uk en; do
        for panel in daily feast settings pdf turns; do
            capture_app_file "files/menu-$lang-$panel.png" "menu-$lang-$panel.png"
        done
    done
fi
run_calendar_checks publications "$ns.PublicationMenusTest" 3
if "$suite_passed"; then
    for panel in menu-print-calendar menu-print-prayer menu-print-bulletin menu-quotes menu-card-bible menu-card-fathers art-bible art-fathers; do
        capture_app_file "files/$panel.png" "$panel.png"
    done
fi
run_calendar_checks windows "$ns.DialogEdgeToEdgeTest#readerChromeIncludesSystemBarsAndBothEndsStayReadable,$ns.DialogEdgeToEdgeTest#galleryListAndNestedFormUseSameChrome,$ns.DialogEdgeToEdgeTest#calculatorsUseOneMeasuredGlassViewportAndNeverHideFirstResult,$ns.DialogEdgeToEdgeTest#controlsScrollAtLargeTypeAndShortHeight,$ns.DialogEdgeToEdgeTest#iconFitsSafeViewportAndZoomsBehindSameChrome" 5
if ! airplane_on; then record_failure airplane "Final airplane-mode invariant failed"; fi
printf '\nDevice suite results (136 expected tests):\n'
cat "$summary"
if ((${#failed[@]})); then
    echo "::error::Failed device checks or required evidence: ${failed[*]}"
    exit 1
fi
