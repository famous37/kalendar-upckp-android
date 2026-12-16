# Personal 4.2.3 — Vitis release candidate checkpoint

## Verified state
- Branch: `test/personal-4.2.2` only.
- Generator commit: `da36cb8a61dee0a1a6ba0f02c2ead3a9a8561b31`.
- Main verified unchanged: `921ba2aa5f8f019862fdb40c91c8537b2cee366f`.
- Prior Android PDF QA run 49865606921: success (older design).
- Vitis Android QA run [49887799476](https://github.com/famous37/kalendar-upckp-android/actions/runs/49887799476): completed/cancelled, no jobs or artifacts obtained. No PASS claim.
- Vitis monthly headings and grayscale correction: `90e8ce4969c4a724d9aec8769eb836db3c08edae` (confirmed branch HEAD before this handoff). Generator now uses neutral grayscale palette, materialized grayscale bitmaps, Alpha/Omega monthly ribbons for full and monthly wall editions, and a localized monochrome legend. Added 12 monthly + 4 annual instrumentation variants; their execution is not yet verified.
- Older Android PDF QA run [49888584091](https://github.com/famous37/kalendar-upckp-android/actions/runs/49888584091): completed/success; all workflow steps succeeded. This is not the new Refined design.
- Calendar logic audit [49888821697](https://github.com/famous37/kalendar-upckp-android/actions/runs/49888821697): completed/success; 53 JUnit tests and 2,328,990 fixed-lectionary checks passed.
- User approved all five Vitis Refined design samples. Integrated dynamic Java templates at `d1e44c06878814ccf849bc0ebf7803f1cbe73e8e`: top title/year, one enlarged cross in icon column, Pascha immediately below the icon, pale fasting panel, consistent botanical ornament, restrained secondary symbols, serif typography with subpixel text. No new art or calendar overrides. Exact Android visual parity has not yet been verified.
- Added actual-export poster hierarchy preflight and synthetic regression tests. Inspect fresh CI for the latest source, not the older successful run.
- All 35 previously approved historical reproductions retained; printable art selected from unrestricted approved assets. Preserve provenance in asset register.
- No release APK/AAB or Google Play publication; only isolated debug/instrumentation builds are authorized for QA.

## Approved design direction
Vitis: restrained Byzantine and early-Christian design, eight-ended Orthodox cross as central emblem, Alpha/Omega framing monthly headings, recognizable grapevine with leaves, tendrils and clusters, ichthys, anchor and Chi-Rho as secondary vector ornament. Burgundy, old gold, restrained green, light background, sharp serif type. No technical clutter. Separate titles: Православний богослужбовий календар / Orthodox Liturgical Calendar only for full A5; Православний календар / Orthodox Calendar for other editions. Author only on last page of multipage editions, unobtrusive footer of single-sheet editions; localized labels, email drvasylshlemko@gmail.com, website drshlemko.com. No overlap, use safe binding/print margins, maximize useful space. Original icons undistorted; compact PDFs. Vitis Refined PDFs were explicitly approved as the design reference, not evidence of actual Android output. Their local binary files are not included in this commit.

## Next actions
1. Find latest personal-print-pdf-qa run for the current branch/HEAD, read failures if any, fix root causes on test branch. Keep atomic commits. Never weaken tests to manufacture PASS.
2. Download actual artifacts; compare visually to Vitis design direction. Inspect all five formats: full A5 without icons, flip A5 with monthly historical icons, wall A3, menologion A2/A1. Verify text, margins, ornaments, legibility, images, file sizes, author placement, Ukrainian/English labels and zero overlap. Refine until approved. Current Java implementation is an adaptation, not verified pixel-identical to samples.
3. Run new 16 variants plus existing 36 annual classic cases and five golden exports. The new variants are representative, not a complete Cartesian matrix. Verify additional annual locales/styles/art-off as required. Calendar-only audit workflow now also triggers on the personal branch for calendar source/test changes, using existing JVM arithmetic, lectionary, fasting and source-parity tests (historical UOC-KP 2018/2019 anchors); inspect actual results. No hardcoded 2027 dates in production. Independent liturgical source validation remains necessary.
4. Before APK: audit whole app UI, localization, widgets, notifications, offline behavior, external links, permissions, migration, performance, signing/version configuration and applicable Play requirements. Test debug APK on physical device. Release APK/AAB and store publication are separate later steps; no main changes or release binaries until explicitly authorized.

Key files: app/src/main/java/com/shlemko/upckpcalendar/CalendarPrintPdf.java; tools/check_print_release.py; app/src/androidTest/java/com/shlemko/upckpcalendar/CalendarPrintExportTest.java; .github/workflows/personal-print-pdf-qa.yml.

## Static pre-APK inspection (not a runtime certification)
- Manifest declares INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED and POST_NOTIFICATIONS, with cleartext disabled and backup disabled. DailyReminder uses inexact local alarms and notification permission checks. Widget and notification delivery, offline behavior, UI and migrations still require device tests.
- Gradle: minSdk 24, target/compileSdk 36, versionCode 42030, versionName 4.2.3; isolated personal debug suffix `.personaltest`. Do not manually dispatch the general Android workflow on this branch: its build job includes release APK/AAB tasks. The personal PDF and calendar-only audit workflows do not publish release packages.

## Approved ZIP as normative design source
User re-supplied Vitis-Refined-PDF.zip, SHA-256 `53972f656afe022dd8b5eb87de7e3a9f5b4d4a037989289578efffeed1a43505`, five files (A2/A1/A3 1 page each, flip A5 14 pages, liturgical A5 288 pages). Original sample-generation script was inspected. Do not substitute previous approximate designs. Reference geometry is now encoded in Java, exact ornament curves and palette ported, real Noto Serif Bold added under existing OFL. The calendar content remains generated from selected year/style/locale, not fixed 2027 PDF pages. Reference A2 title 36 pt at y=68, art 250 × 336.8 pt around x=717/y=216.1; A1 scale follows original coordinates, A3 title 31 pt at y=68. Actual export visual parity still requires verified fresh Android rendering and comparison, including any adaptation for dynamic text. Do not claim pixel-identical output from code inspection alone.

- A5 cover/colophon coordinates now follow the original Refined sample creation scripts, including cover baseline positions, horizontal rules, decorative symbols and final-page fasting panel. Added reference-coordinate QA checks for annual poster icon rectangle and title/Pascha baselines, in addition to the existing geometry, content, artwork identity and visual approval gates.
