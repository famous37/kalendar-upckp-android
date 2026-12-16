# Personal 4.2.3 — Vitis release candidate checkpoint

## Verified state
- Branch: `test/personal-4.2.2` only.
- Generator commit: `da36cb8a61dee0a1a6ba0f02c2ead3a9a8561b31`.
- Main verified unchanged: `921ba2aa5f8f019862fdb40c91c8537b2cee366f`.
- Prior Android PDF QA run 49865606921: success (older design).
- New Vitis Android QA run [49887799476](https://github.com/famous37/kalendar-upckp-android/actions/runs/49887799476): pending, no jobs/artifacts at checkpoint. Do not claim success until confirmed.
- All 35 previously approved historical reproductions retained; printable art selected from unrestricted approved assets. Preserve provenance in asset register.
- No release APK/AAB or Google Play publication; only isolated debug/instrumentation builds are authorized for QA.

## Approved design direction
Vitis: restrained Byzantine and early-Christian design, eight-ended Orthodox cross as central emblem, Alpha/Omega framing monthly headings, recognizable grapevine with leaves, tendrils and clusters, ichthys, anchor and Chi-Rho as secondary vector ornament. Burgundy, old gold, restrained green, light background, sharp serif type. No technical clutter. Separate titles: Православний богослужбовий календар / Orthodox Liturgical Calendar only for full A5; Православний календар / Orthodox Calendar for other editions. Author only on last page of multipage editions, unobtrusive footer of single-sheet editions; localized labels, email drvasylshlemko@gmail.com, website drshlemko.com. No overlap, use safe binding/print margins, maximize useful space. Original icons undistorted; compact PDFs. Vitis demonstration PDFs were user-approved as design direction, not evidence of actual Android output. Their local binary files are not included in this commit.

## Next actions
1. Inspect run 49887799476, read failures if any, fix root causes on test branch. Keep atomic commits. Never weaken tests to manufacture PASS.
2. Download actual artifacts; compare visually to Vitis design direction. Inspect all five formats: full A5 without icons, flip A5 with monthly historical icons, wall A3, menologion A2/A1. Verify text, margins, ornaments, legibility, images, file sizes, author placement, Ukrainian/English labels and zero overlap. Refine until approved. Current Java implementation is an adaptation, not verified pixel-identical to samples.
3. Extend regression coverage beyond existing classic matrix (2024, 2027, 2100; three styles; UA/EN): all formats, annual/monthly, leap years, art on/off, monochrome, two-up. No hardcoded 2027 dates; use calendar engine. Verify calendar data, readings, fasts and rubrics independently.
4. Before APK: audit whole app UI, localization, widgets, notifications, offline behavior, external links, permissions, migration, performance, signing/version configuration and applicable Play requirements. Test debug APK on physical device. Release APK/AAB and store publication are separate later steps; no main changes or release binaries until explicitly authorized.

Key files: app/src/main/java/com/shlemko/upckpcalendar/CalendarPrintPdf.java; tools/check_print_release.py; app/src/androidTest/java/com/shlemko/upckpcalendar/CalendarPrintExportTest.java; .github/workflows/personal-print-pdf-qa.yml.
