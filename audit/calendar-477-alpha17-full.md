# Stage 477 — Android 4.3.0-alpha.17

The [final workflow](https://github.com/famous37/kalendar-upckp-android/actions/runs/53108895274) passed on 6236ca97197c5da8a1a1e09269e6ff86b4049b25. The 37 modified files compared with stage 470 matched the committed blobs. The PDF layout classes PrayerPrintPdf, PrayerPrintModel and CalendarPrintPdf retain the same Git blobs as stage 448.

## Navigation and display

- Ordinary visits to the day or month resume at the top of today's page. Opening a notification or a widget with a specific destination takes precedence. Rotation, an ongoing reader session, an active form, a document picker and sharing preserve the task.
- Short choices, date entry, quotes and confirmations use bounded panels when the display accommodates them. Larger text and short windows get the full inset-aware layout. Long readings, calculators, the year overview, gallery, image inspection, PDF preview and detailed searches use full windows.
- The calendar, prayer book and bulletin share form controls and fixed preview and create actions. Direct printer access remains available in the bulletin. Android can still create a bulletin PDF without a printer service.
- Cards can start at the selected day's Scripture or patristic excerpt, with its reference. The editor also supports events, custom quotations, personal greetings and available troparia. It uses the same bitmap for preview and PNG output. Rotation restores the draft and its origin. A large bitmap never enters saved instance state.
- The shared dialog and screen transitions respect disabled animation settings. Common controls use the palette, selection marks and touch sizes of the existing themes.

## Verification

The JVM suite passed 324 tests. Android lint reported zero errors and the same 43 warnings as alpha.16. Browser checks passed. The Android API 35 emulator in airplane mode passed 131 distinct tests in 14 groups with no failures or skipped cases. The crash log was empty. Evidence includes 24 main screen captures, 16 menu captures, two icon atlases and two rendered PNGs. The final Scripture and Fathers images match the preceding run pixel for pixel and byte for byte.

Stage 474 identified a line-breaking API lint error. Stage 475 corrected it and added draft restoration. Its device run passed 129 of 131 tests. Stage 476 sent Back to the actual picker window after resumption and accounted for dismissal of the native text-selection toolbar before the next single prayer swipe. All cases ran again, including prayer navigation, text extraction, contents links, native preview and saving and reopening PDFs.

The public emulator used the 42-pair sample with motion disabled. Device-specific haptics and perceived motion on a physical phone remain outside the automated checks.

## Full personal test package

The offline shelf was restored locally after CI passed. The full APK was verified separately without installing it on the public emulator. No private lives, signing keys or download links are stored here.

- The 1,649 application and shared resource files match the tested package. The 3,351 private shelf files match the verified alpha.12 reference. Checks cover 1,675 bilingual pairs, 366 dates, 1,691 lookup keys, 3,992 references, 1,041 shared resources and 4,089 bibliography entries.
- All 3,359 prayer book, font and lives files match the prior personal edition. Checks of adjacent prayer sections covered 2,316 directional transitions in four reading modes.
- The debuggable package com.shlemko.upckpcalendar.beta.alpha15.personaltest, version code 43017, updates the same personal test line as alpha.15 and alpha.16 and remains separate from alpha.14. It has no INTERNET permission.
- APK signature schemes v2 and v3, ZIP alignment and archive integrity verified. Certificate SHA-256 40a3b8cc5ca631acc5c54e55feb4a6dcbdf85b77a7b9dc6c58ce0cf58de7f508.
- Size 102502244 bytes. SHA-256 c0d440977737c28e6b9ec3f6a272b6c0cbf168f2ad82c267445b132cdbd6200d.
- The private Drive copy has the same byte count and SHA-256 as the signed file.
