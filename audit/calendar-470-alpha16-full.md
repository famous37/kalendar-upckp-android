# Stage 470 — personal Android alpha.16

[Run 53104010993](https://github.com/famous37/kalendar-upckp-android/actions/runs/53104010993) passed on c3280651310bf370f8c084acdde6efe95e0e59de. Earlier runs 53103135990 and 53103640119 also passed. The final run passed 324 JVM tests with no skips, web validation and 118 distinct Android tests across 12 suites on API 35 in airplane mode. Lint reported 0 errors and 43 existing warnings. The captured crash log was empty.

## Changes and evidence

- Stages 463–465 added a recurring parish date editor with conversion, preview and explicit save/clear, a prayer book print shortcut in settings and one entry for readings and fasting. Back returns to the two choices. Service notes are directly visible.
- Stages 466–469 unified directional transitions, prayer turns, taps and drag cancellation. The system back gesture and the toolbar still return to the list. The test exercised both directions, list boundaries, active text selection, long press, scroll, language controls and repeated calendar taps.
- The complete prayer book is the only edition exposed by the print form. Tests verified real rendered preview pages, the expected full page count at save, contents targets, extracted text in four representations, A5 and A4, cancellation and reopening saved documents, including the parish bulletin. The PDF renderer and assets are unchanged.
- The Android evidence contains 24 main screen captures across three themes, two icon atlases and ten menu captures in Ukrainian dark mode and enlarged English light mode.

## Full personal APK

The public emulator used the 42-pair CI sample. After the final run passed, the private offline shelf was restored from the validated alpha.12 archive, verified against alpha.15 and signed locally. The full APK was verified separately and was not installed on the CI emulator. No private texts, download links or signing material are stored here.

- 1,647 program and shared resource files matched the tested output byte for byte. 3,351 private shelf entries matched the reference. All 1,675 bilingual pairs, 1,691 keys, 366 dates, 3,992 references, 1,041 shared resources and 4,089 bibliography entries passed their checks.
- Android package com.shlemko.upckpcalendar.beta.alpha15.personaltest, version 4.3.0-alpha.16 (43016), with the same application ID and signing certificate as alpha.15. This is a debuggable personal build, separate from alpha.14, with no INTERNET permission.
- APK signatures v2 and v3, ZIP alignment and CRC verified. Certificate SHA-256 40a3b8cc5ca631acc5c54e55feb4a6dcbdf85b77a7b9dc6c58ce0cf58de7f508.
- File size 102493901 bytes. SHA-256 265ff60abbc79a7f0db9e6720d58e1bc4b55f67daf3a8bf9c1000a5fb14d2172. Private Drive metadata matches the signed file.
