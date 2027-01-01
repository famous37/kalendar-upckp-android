#!/bin/bash
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.shlemko.upckpcalendar.beta
activity=com.shlemko.upckpcalendar.MainActivity
out="$RUNNER_TEMP/upgrade"
mkdir -p "$out"
adb shell svc power stayon true
adb shell wm dismiss-keyguard
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb install "$RUNNER_TEMP/previous.apk"
adb logcat -c
adb shell am start -W -n "$app/$activity"
adb shell dumpsys package "$app" > "$RUNNER_TEMP/before.txt"
grep 'versionCode=42041 ' "$RUNNER_TEMP/before.txt"
adb shell am force-stop "$app"
adb install -r signed-release/calendar.apk
adb shell dumpsys package "$app" > "$RUNNER_TEMP/after.txt"
grep 'versionCode=43020 ' "$RUNNER_TEMP/after.txt"
diff <(grep 'firstInstallTime=' "$RUNNER_TEMP/before.txt") <(grep 'firstInstallTime=' "$RUNNER_TEMP/after.txt")
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$app/$activity"
python3 tools/test-return-to-today.py "$app" "$activity" "$out"
adb logcat -b crash -d > "$out/crash.log"
test ! -s "$out/crash.log"
