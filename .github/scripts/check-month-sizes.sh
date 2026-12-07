#!/usr/bin/env bash
set -euo pipefail
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
reset_display() {
  adb shell wm size reset
  adb shell wm density reset
  adb shell settings put system font_scale 1.0
}
trap reset_display EXIT
check() {
  local label=$1 dimensions=$2 density=$3 scale=$4
  adb shell wm size "$dimensions"
  adb shell wm density "$density"
  adb shell settings put system font_scale "$scale"
  adb shell am instrument -w -r -e class com.shlemko.upckpcalendar.MonthGeometryTest \
    com.shlemko.upckpcalendar.beta.test/com.shlemko.upckpcalendar.CalendarTestRunner | tee "$RUNNER_TEMP/month-$label.log"
  grep -Fq 'OK (1 test)' "$RUNNER_TEMP/month-$label.log"
}
check small 640x1136 320 1.4
check foldable 1680x1840 400 1.15
check tablet 1600x1800 240 1.0
