#!/usr/bin/env bash
set -euo pipefail
adb wait-for-device
for attempt in $(seq 1 60); do
  if [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; then break; fi
  sleep 2
done
test "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1"
adb shell settings put global device_provisioned 1
adb shell settings put secure user_setup_complete 1
adb shell svc power stayon true
adb shell settings put system screen_off_timeout 2147483647
adb shell settings put secure lockscreen.disabled 1
adb shell locksettings set-disabled true || true
adb shell input keyevent 224
adb shell wm dismiss-keyguard || true
adb shell input keyevent 82
adb shell cmd statusbar collapse || true
adb shell input keyevent 3
# Android 7 can report boot completion while setup/keyguard still owns focus.
for attempt in $(seq 1 15); do
  focus="$(adb shell dumpsys window windows | grep -E 'mCurrentFocus|mFocusedApp' || true)"
  printf '%s\n' "$focus"
  if printf '%s\n' "$focus" | grep -Eiq 'mCurrentFocus=.*(launcher|nexuslauncher|Launcher)'; then break; fi
  adb shell input keyevent 224
  adb shell input keyevent 82
  adb shell input keyevent 3
  sleep 2
done
adb shell dumpsys window policy | grep -Ei 'keyguard|screenOn' || true
