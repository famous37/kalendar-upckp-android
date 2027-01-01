# Android 4.3.0-alpha.18 · personal test

[Source and checks](https://github.com/famous37/kalendar-upckp-android/actions/runs/53134156558) at 300de0353d664061303a3df1fe9a66f73f3913f7. The 22 changed files since the previous tested build at 6236ca97197c5da8a1a1e09269e6ff86b4049b25 matched their Git blobs, including the previous verification report. The Git blobs for PrayerPrintModel, PrayerPrintPdf and CalendarPrintPdf match stage 448.

## Reopening the calendar

Stage 478 handles a rapid return before Android stops the activity, reopening from Recents, activity reconstruction and return from another tab. An ordinary return to the calendar reopens the top of the local day and synchronizes the month. A dated reminder or widget opens its intended content. The reader, active dialogs, file pickers and rotation preserve the task. From search, reading or settings the next ordinary calendar visit starts on today.

Stages 480 and 481 distinguish today from a link back to today. The return action shows the local civil date when space permits. The day page links directly to the day's Church history. The month uses the measured viewport, keeps selected dates in view on narrow displays and exposes the date summary as an action. Dialog focus and accessibility roles follow the shared controls.

## Calendar coverage

Stage 479 adds four JVM regression tests. Stage 482 adds an external check of visible dates and button state through the Android launcher. The independent civil-date sweep covers 3,653 days from 1 January 2027 through 31 December 2036 in the Julian, Revised Julian and Gregorian settings.

- 120 month grids, three leap days, weekday and fixed-date conversions, favourite resolution and 10,959 date/style checks of fasting intervals and countdowns.
- Both sides of 14,612 local midnights in Kyiv, Addis Ababa, Palau and New York.
- 30 Paschal dates across the three settings and 300 movable feast checks. Source tables for the Eastern and Western dates are listed in CalendarDecadeTest. The 2037 anchor supports the final look-ahead only.
- These are calculation and consistency checks. Future readings and fasting instructions computed by the application do not establish future church or parish decisions.

## Stage 483 verification

The web workflow passed. All 328 JVM tests passed with zero skipped. Android lint reported no errors and the same 43 warnings as alpha.17. The Android API 35 emulator ran offline in airplane mode. Logs confirm 136 distinct successful instrumentation cases in 14 groups, no skipped cases and an empty crash log. Tests include prayer book text extraction, navigation, preview, saving, publication controls, touch and layout under resizing.

The separate launcher check moved the date from 1 January 2027 to 3 January and reopened via the launcher after Home, Back and a forced stop. The XML and screenshots show 1 January on each return with the Today button selected. Evidence also includes eight main screens in three themes. The emulator used disabled animations and a 42-pair sample. Perceived motion, physical haptics, Android 17 behaviour and a full private installation still need testing on a handset.

## Full personal APK

After CI passed, the 42-pair sample was replaced locally by the verified alpha.17 offline shelf. The debuggable package com.shlemko.upckpcalendar.beta.alpha18.personaltest, version code 43018, has no INTERNET permission. The previous private signing key was unavailable, so the new test package installs separately and has independent preferences. The Local backup screen supports voluntary data migration. No production release was created.

- All 1,649 program and shared files match the CI build. All 4,779 asset files match alpha.17, including 3,351 offline shelf files. Archive integrity, duplicate entries and ZIP alignment checked. All 4,089 bibliography entries are present.
- The final APK passed tools/personal-apk-check.py and tools/verify-decade-apk.py. All 366 fixed dates have bilingual content. The 3,992 links resolve to 1,691 keys and 1,675 distinct bilingual lives. There are 1,657 pairs linked directly by fixed dates, with 18 more through the movable or shared index. All titles match the local reader's index and every file is within the reader's size limit.
- The offline Scripture index contains 1,054 Ukrainian and 1,034 English readings. For one Ukrainian and 19 English references with different numbering or verse coverage, the local chapters are present in place of an exact passage. These are content availability checks, not a textual review.
- Android v2 and v3 signatures verified. Certificate SHA-256 f772286e645f14bab200d384fba7dfba2510ae932f722578c9c70bdee86c1957.
- APK size 102502244 bytes. SHA-256 745a39d18f8498ba6b832b8c5a4d4cbc934d719f4fe4c4db6690febf61ee37ec. The private Drive copy matches its byte count, MD5 and SHA-256.

No APK, private article data, private links or signing keys are included in this commit.
