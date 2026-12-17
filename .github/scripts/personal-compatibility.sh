#!/usr/bin/env bash
# Disposable emulator only. No release IDs, system wallets, credentials or APK uploads.
set -euo pipefail
api="${1:?specify API level}"
target="${2:?specify emulator target}"
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "${api%%.*}"
out="$RUNNER_TEMP/personal-compatibility"
mkdir -p "$out"
diagnostics() {
    local status=$?
    if (( status != 0 )); then
        echo "AVD diagnostic on $api $target, status $status" | tee "$out/diagnostic.txt"
        timeout 10s adb shell df /data | tee -a "$out/diagnostic.txt" || true
        timeout 10s adb shell getprop sys.boot_completed | tee -a "$out/diagnostic.txt" || true
        timeout 10s adb logcat -d -b crash -t 100 | grep -E 'AndroidRuntime|Fatal signal|system_server' | tail -40 | tee -a "$out/diagnostic.txt" || true
    fi
}
trap diagnostics EXIT
# Android 17 AVDs can restart system_server shortly after sys.boot_completed.
# Require a stable, live window/input stack before any install or app tests.
if [[ "$api" == 37.0 ]]; then
    stable=0; previous=""
    for attempt in $(seq 1 40); do
        pid="$(timeout 5s adb shell pidof system_server | tr -d '\r' || true)"
        if [[ -n "$pid" && "$pid" == "$previous" ]] &&
           timeout 5s adb shell service check input | grep -q ': found' &&
           timeout 5s adb shell service check window | grep -q ': found' &&
           timeout 5s adb shell getprop sys.boot_completed | grep -q '^1'; then
            stable=$((stable+1))
            if (( stable >= 6 )); then break; fi
        else
            stable=0
        fi
        previous="$pid"
        sleep 4
    done
    test "$stable" -ge 6
    adb shell settings put system screen_off_timeout 2147483647
    adb shell input keyevent 224
    adb shell wm dismiss-keyguard
    adb shell input keyevent 3
else
    timeout 160s bash .github/scripts/prepare-test-emulator.sh
fi
printf '%s\n' "$GITHUB_SHA" > "$out/source-commit.txt"
pkg=com.shlemko.upckpcalendar.beta.personaltest
namespace=com.shlemko.upckpcalendar
runner="$pkg.test/$namespace.CalendarTestRunner"
if [[ "$api" == 24 ]]; then
    # Android 7 protects the airplane broadcast. Toggle it through Settings,
    # then verify both the global flag below and the actual network in the app.
    adb shell am start -W -a android.settings.AIRPLANE_MODE_SETTINGS
    python3 - <<'PYUI'
import re
import subprocess
import time
import xml.etree.ElementTree as ET

def shell(*args):
    return subprocess.check_output(["adb", "shell", *args], timeout=30).decode().strip()

for attempt in range(5):
    if shell("settings", "get", "global", "airplane_mode_on") == "1":
        break
    shell("uiautomator", "dump", "/data/local/tmp/airplane.xml")
    tree = ET.fromstring(shell("cat", "/data/local/tmp/airplane.xml"))
    label = next((n for n in tree.iter() if n.get("text", "").lower()=="airplane mode"), None)
    if label is not None:
        x,y,r,b = map(int,re.findall(r"\d+",label.get("bounds")))
        shell("input","tap",str((x+r)//2),str((y+b)//2))
    time.sleep(1)
PYUI
    echo "Verifying the Android 7 Settings toggle"
    timeout 15s adb shell input keyevent 3
else
    adb shell cmd connectivity airplane-mode enable
    adb shell svc wifi disable
    adb shell svc data disable
fi
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
if [[ "$api" == 37.0 ]]; then
    page="$(adb shell getconf PAGE_SIZE | tr -d '\r')"
    echo "Android 17 page size: $page" | tee "$out/page-size.txt"
fi
echo "Checking free space"
adb shell df /data
install_debug() {
    local opts=()
    if [[ "$api" == 24 ]]; then opts=(--no-streaming); fi
    echo "Installing $1"
    timeout 180s adb install "${opts[@]}" -t "$1"
}
install_debug app/build/outputs/apk/debug/app-debug.apk
install_debug app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
run() {
    local label="$1" classes="$2"
    timeout 480s adb shell am instrument -w -r -e offlineAudit true -e class "$classes" "$runner" | tee "$out/$label.txt"
    grep -Eq 'OK \([1-9][0-9]* tests?\)' "$out/$label.txt"
    # AndroidJUnitRunner uses -3/-4 for ignored tests/assumption failures.
    if grep -Eq 'INSTRUMENTATION_STATUS_CODE: -[1-4]' "$out/$label.txt"; then
        echo "::error::Failed or skipped case in explicit smoke selection: $label"
        return 1
    fi
}
echo "Starting offline debug instrumentation"
classes=()
for name in OfflineCalendarTest EnglishCalendarTest CalendarPrintTest GlobalTypographyTest SystemBarsTest MonthGeometryTest CalendarDialogTest; do
    classes+=("$namespace.$name")
done
classes+=("$namespace.CalendarDeliveryTest#lateReminderOpensItsOwnDayButWidgetOpensToday")
run base "$(IFS=,; echo "${classes[*]}")"
# Verify the changed calendar entry points on every supported smoke OS, not
# only on the default API 35 phone. No assumptions in these selections.
nav="$namespace.CalendarNavigationPolishTest"
run visual-controls "$namespace.UiIconAuditTest,$namespace.CalendarDialogTest#settingsSwitchHasNativeStatesAndMovesOnOldAndroidToo"
run calendar-surfaces "$nav#relatedCommemorationsBackAndReturnAfterRecreation,$nav#pickerRejectsCivilCenturyLeapAndAcceptsJulianLeap,$namespace.LiturgicalSurfaceTest"
if [[ "$api" != 24 ]]; then
    for profile in small:640x1136:320:1.4 tablet:2000x1500:240:1.15; do
        IFS=: read -r label dimensions density scale <<< "$profile"
        adb shell wm size "$dimensions"
        adb shell wm density "$density"
        adb shell settings put system font_scale "$scale"
        sleep 2
        run "$label" "$namespace.MonthGeometryTest,$namespace.SystemBarsTest"
        if [[ "$label" == tablet ]]; then
            run tablet-calendar-navigation "$nav#civilMonthAcrossNewYearAndStyleLanguageSurviveBack,$nav#monthPickerKeepsTheSelectedDayWhenDatesAreConfirmedUnchanged"
        fi
        adb shell am start -W -n "$pkg/$namespace.MainActivity"
        sleep 2
        adb exec-out screencap -p > "$out/$label.png"
    done
fi
if [[ "$target" == google_apis_ps16k ]]; then test "$page" = 16384; fi
