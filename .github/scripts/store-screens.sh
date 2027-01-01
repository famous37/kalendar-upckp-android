#!/bin/bash
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.shlemko.upckpcalendar.beta
ns=com.shlemko.upckpcalendar
out="$RUNNER_TEMP/store"
mkdir -p "$out"
adb shell wm size 1080x1920
adb shell wm density 420
adb shell wm dismiss-keyguard
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb install -t app/build/outputs/apk/debug/app-debug.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r -e storeScreens true -e offlineAudit true -e class "$ns.StoreScreensTest" "$app.test/$ns.CalendarTestRunner" | tee "$RUNNER_TEMP/screens.log"
grep -Fq 'OK (1 test)' "$RUNNER_TEMP/screens.log"
for name in $(adb shell run-as "$app" ls files |tr -d '\r' | grep '^menu-.*png$');do
  adb exec-out run-as "$app" cat "files/$name" > "$out/$name"
done
test "$(find "$out" -name '*.png'|wc -l)" = 32
