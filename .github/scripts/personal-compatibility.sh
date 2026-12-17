#!/usr/bin/env bash
# Disposable emulator only. No release IDs, system wallets, credentials or APK uploads.
set -euo pipefail
api="${1:?specify API level}"
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "${api%%.*}"
bash .github/scripts/prepare-test-emulator.sh
out="$RUNNER_TEMP/personal-compatibility"
mkdir -p "$out"
pkg=com.shlemko.upckpcalendar.beta.personaltest
namespace=com.shlemko.upckpcalendar
runner="$pkg.test/$namespace.CalendarTestRunner"
if [[ "$api" == 24 ]]; then
    adb shell settings put global airplane_mode_on 1
    adb shell am broadcast -a android.intent.action.AIRPLANE_MODE --ez state true
else
    adb shell cmd connectivity airplane-mode enable
fi
adb shell svc wifi disable
adb shell svc data disable
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
if [[ "$api" == 37.0 ]]; then
    page="$(adb shell getconf PAGE_SIZE | tr -d '\r')"
    echo "Android 17 page size: $page" | tee "$out/page-size.txt"
fi
adb install -t app/build/outputs/apk/debug/app-debug.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
run() {
    local label="$1" classes="$2"
    adb shell am instrument -w -r -e offlineAudit true -e class "$classes" "$runner" | tee "$out/$label.txt"
    grep -Eq 'OK \([1-9][0-9]* tests?\)' "$out/$label.txt"
    # AndroidJUnitRunner uses -3/-4 for ignored tests/assumption failures.
    if grep -Eq 'INSTRUMENTATION_STATUS_CODE: -[1-4]' "$out/$label.txt"; then
        echo "::error::Failed or skipped case in explicit smoke selection: $label"
        return 1
    fi
}
classes=()
for name in OfflineCalendarTest EnglishCalendarTest CalendarPrintTest GlobalTypographyTest SystemBarsTest MonthGeometryTest CalendarDialogTest; do
    classes+=("$namespace.$name")
done
classes+=("$namespace.CalendarDeliveryTest#lateReminderOpensItsOwnDayButWidgetOpensToday")
run base "$(IFS=,; echo "${classes[*]}")"
if [[ "$api" != 24 ]]; then
    for profile in small:640x1136:320:1.4 tablet:2000x1500:240:1.15; do
        IFS=: read -r label dimensions density scale <<< "$profile"
        adb shell wm size "$dimensions"
        adb shell wm density "$density"
        adb shell settings put system font_scale "$scale"
        sleep 2
        run "$label" "$namespace.MonthGeometryTest,$namespace.SystemBarsTest"
        adb shell am start -W -n "$pkg/$namespace.MainActivity"
        sleep 2
        adb exec-out screencap -p > "$out/$label.png"
    done
fi
if [[ "$api" == 37.0 ]]; then test "$page" = 16384; fi
