#!/usr/bin/env bash
set -euo pipefail
out="${RUNNER_TEMP:?}/print-qa"
mkdir -p "$out/pdfs"
pkg=com.shlemko.upckpcalendar.beta.personaltest
testpkg="$pkg.test"
runner="$testpkg/com.shlemko.upckpcalendar.CalendarTestRunner"
adb wait-for-device
# Exercise the actual export and all five layouts without a default network.
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
bash .github/scripts/prepare-test-emulator.sh
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | grep -qi enabled
trap 'adb logcat -d -t 3000 > "$out/logcat.txt" || true' EXIT
adb install -t app/build/outputs/apk/debug/app-debug.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
# Setup may finish while the sizeable packages install and reconnect the radio.
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | grep -qi enabled
adb shell pm list instrumentation | tee "$out/instrumentation.txt"
grep -F "$runner" "$out/instrumentation.txt"
set +e
adb shell am instrument -w -r -e class com.shlemko.upckpcalendar.CalendarPrintExportTest -e exportPrintSuite true "$runner" | tee "$out/android-test.txt"
instrument_rc=${PIPESTATUS[0]}
set -e
# Transfer each actual Android export directly from the debuggable app sandbox.
# Avoid silent adb pull directory failures on emulated external storage.
transfer_rc=0
adb shell run-as "$pkg" ls -l files/calendar-print-qa-2027 | tee "$out/device-files.txt" || transfer_rc=1
for name in liturgical-A5.pdf flip-A5.pdf wall-A3.pdf menologion-A2.pdf menologion-A1.pdf; do
  tmp="$out/pdfs/$name.part"
  if adb exec-out run-as "$pkg" cat "files/calendar-print-qa-2027/$name" > "$tmp" && test "$(wc -c < "$tmp")" -gt 1000 && test "$(head -c 5 "$tmp")" = "%PDF-"; then
    mv "$tmp" "$out/pdfs/$name"
    sha256sum "$out/pdfs/$name"
  else
    echo "::error::Android PDF transfer failed: $name"
    rm -f "$tmp"
    transfer_rc=1
  fi
done
qa_rc=0
python tools/check_print_release.py "$out/pdfs" --output "$out/report.json" --render-dir "$out/rendered" || qa_rc=$?
python -c 'import json,sys; r=json.load(open(sys.argv[1])); print(json.dumps({k:{"status":v.get("status"),"error":v.get("error"),"text_errors":v.get("text_errors"),"geometry_errors":v.get("geometry",{}).get("errors"),"identity_errors":v.get("identity",{}).get("errors")} for k,v in r["files"].items()},ensure_ascii=False,indent=2))' "$out/report.json"
# Transfer extension PDFs to transient scratch only. Publish the all-page
# proof/contact sheets and original five review PDFs, never any APK.
extra="$RUNNER_TEMP/print-matrix-pdfs"
mkdir -p "$extra"
python tools/check_print_matrix.py --names > "$out/matrix-expected.txt"
test "$(wc -l < "$out/matrix-expected.txt")" -eq 18
while IFS= read -r name; do
  tmp="$extra/$name.part"
  if adb exec-out run-as "$pkg" cat "files/calendar-print-qa-2027/typography/$name" > "$tmp" && test "$(wc -c < "$tmp")" -gt 1000 && test "$(head -c 5 "$tmp")" = "%PDF-"; then
    mv "$tmp" "$extra/$name"
  else
    echo "::error::Android PDF transfer failed: $name"
    rm -f "$tmp"
    transfer_rc=1
  fi
done < "$out/matrix-expected.txt"
matrix_rc=0
python tools/check_print_matrix.py "$out/pdfs" "$extra" \
  --output "$out/typography/report.json" --contact-dir "$out/typography/contact-sheets" \
  | tee "$out/typography-summary.txt" || matrix_rc=$?
test "$instrument_rc" -eq 0
grep -F 'OK (1 test)' "$out/android-test.txt"
test "$transfer_rc" -eq 0
test "$qa_rc" -eq 0
test "$matrix_rc" -eq 0
