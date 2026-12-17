# Personal 4.2.3 — Vitis release candidate checkpoint

## 17.12.2026 • NOT READY • 3df3a10f9247b7caa726e33f390b9364743d226d

[Єдиний актуальний звіт і перелік блокерів](PERSONAL-4.2.3-FINAL-RELEASE-READINESS.md). Тільки test/personal-4.2.2, без merge, релізного APK/AAB і публікації. Останній підтверджений попередній Android 35 d241d08: 129/0/0 JVM, 61/0/1 Android, lint 0 помилок і 48 попереджень. Після виправлення панелі малого екрана, нерухомих пам’ятей та перевірки офлайн-стану звірити [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141453), [версії ОС](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141416) та [PDF](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141366) із SHA коду. Календар [успішний](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141501); 57/58 архівних груп, 247/249 екранних сюжетів, 35/35 друкованих репродукцій залишені без заміни. Ручне тестування і підписана міграція не закриті.

## Попередні контрольні точки (історія, не статус останнього SHA)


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

## Refined Android QA failure and adaptive layout correction
Run 49905541551 at 82123f80741e5d8aa9d176ab9154e8c1e7279131: debug/instrumentation compilation succeeded; actual five 2027 Ukrainian Julian PDFs passed structural, reference-coordinate and artwork checks (5/5; 35/35). Overall workflow failed in the additional annual classic matrix at CalendarPrintExportTest.java:117 with insufficient row height for fixed reference column widths. Artifact 17050386898 contains the five exports; visual approval remains separate. Fix: try the unchanged reference geometry first, then symmetrically lend width from the central panel to calendar text columns as needed; maintain the 6 pt A2 / 8 pt A1 text minimum, no omitted names, and retain centered art and symbols. Add precise variant diagnostics. Repeat all tests without relaxing reference-coordinate checks or accepting incomplete instrumentation. New run not yet verified.

## Android transfer correction
Run 49908212330 at e3bc2e67ffee123c8db17b82dd153dd760897d56: compilation and full instrumentation suite (including all matrix variants) succeeded, OK (1 test). External QA returned 0/5 after adb pull stopped at building file list; artifact 17050832700 was only 53,955 bytes, consistent with missing PDF exports. Fix uses debug app internal files and explicit per-file adb exec-out run-as cat, requires all five files with PDF magic and minimum size, prints transfer hashes and per-file preflight errors. No change to production PDF generator or validation thresholds. Final 5/5 and full workflow success must be confirmed in the next run.

## Verified PDF QA and transition to whole-app audit
Run [49909948353](https://github.com/famous37/kalendar-upckp-android/actions/runs/49909948353) at d843cb56365d4fa728d0a6d4db7c4570afb02cf8 completed successfully, actual Android exports 5/5 PASS, all 35 artworks verified, full instrumentation OK, no text/geometry/identity errors. Artifact 17051681032 downloaded and inspected against the user-approved ZIP: all five page counts agree (1/1/1/14/288); side-by-side rendered comparison of three annual posters, A5 covers, representative internal pages and colophons confirms close composition match, with minor differences in vector strokes and wrapping. Not a pixel-identical or exhaustive 288-page human review. No design changes made. Enabled one branch-specific push-triggered whole-app audit in personal-test.yml (lintDebug, testDebugUnitTest, offline artwork catalogue and APK assets, connected debug instrumentation on API 35). On push it uploads only test reports, never APK/AAB; existing explicit manual handoff rules remain. Review actual results before further release steps. Physical-device tests, notification delivery, widgets, migration and full liturgical source verification remain separate gates.

## Annunciation source audit
Reviewed existing liturgy selection against Shimansky, Liturgics section 4 (https://azbyka.org/otechnik/Germogen_Shimanskij/liturgika/4), and section 18 (https://azbyka.org/otechnik/Germogen_Shimanskij/liturgika/18), and 7 April 2026 service instructions (https://patriarchia.ru/bu/2026-04-07). Existing selection agrees for Lenten Sundays, weekdays, Holy Thursday, Friday, Saturday and Pascha/Bright Week. Added explicit 38-offset regression matrix and real-date example; no production change. This verifies liturgy type and Vespers association only, not full service ordering or UOC-KP-specific local practice. New tests pending CI.

## Moderate fast rank integration
Integrated existing service-day rank in Apostles and Nativity fasts, preserving final Nativity restriction and excluding unverified Gregorian rank inference. Source: Typikon ch. 33 https://azbyka.org/otechnik/Pravoslavnoe_Bogosluzhenie/tipikon/33 and Kashkin https://azbyka.ru/otechnik/Aleksej_Kashkin/ustav-pravoslavnogo-bogosluzhenija/1_54. Monday middle-rank discrepancy between chapters 33 and 48 resolved conservatively to oil, following Kashkin. Added 56 weekday/rank regression assertions; CI pending. Local temple feasts, incomplete rank catalogue and other fasting seasons remain outside this change.

## Dormition baseline refinement
Moderate fasting rank audit run 49914808560 completed successfully. Added distinct bilingual DRY and COOKED_NO_OIL degrees for ordinary Dormition weekdays, preserving Transfiguration and weekends. Based on prior documented chapter 33 review; fresh source URL was inaccessible in this pass. No claim of full local/temple exception coverage. Added 317 regression assertions; fresh CI pending. No PDF layout or release changes.

## Lenten regression baseline
Dormition audit 49915020288 passed. Added 2000–2100 three-style regression coverage for Lazarus Saturday through Holy Saturday, excluding explicit conflict and Annunciation cases. This locks existing behavior, not independent liturgical validation. Production fasting rules unchanged; fresh CI pending. Main and release untouched.

## Lenten collision regression
Run 49915217334 passed. Added explicit Annunciation fasting collision regression across 1900–2200 and three styles. Tests preserve current unresolved SPECIAL handling; not a source validation. CI pending. No production changes.

## Антипасха — додаткова джерельна звірка
Звичайна служба: утреня Мф 28:16–20 (116), літургія Діян 5:12–20 (14), Ін 20:19–31 (65). У неділю ввечері великий прокимен, окреме Євангеліє Антипасхи не призначене. Не переносити пасхальне вечірнє Євангеліє на Антипасху. Джерела: https://azbyka.org/otechnik/Ioann_Maslov/lektsii-po-liturgike/6_2_7 ; https://posledovania.ru/bogosluzhebnye-ukazaniya/2018-04-15 ; https://www.pravenc.ru/text/115800.html . Історичний єрусалимський чин відрізняється. Це підтвердження загального уставу, не звірка конкретного архівного рядка УПЦ КП; кількість 24 груп поки не змінено. Код і дані не змінено.

## Страсні Євангелія — 12/12
Зіставлено LectionaryCycle.passionGospels() з eTypikon 2021 (https://pastyr.ca/wp-content/uploads/2021/03/eTypikon_2021_pastyr.ca_.pdf, друк. с.80), https://goarchdiocese.ca/great-thursday-the-passion-in-twelve-gospel-readings/ та https://nynjoca.org/article/used-in-church . Усі 12 меж і порядок збігаються. Зачала: 46,58,109,59,111,67,113,111,61,69,62,114. Популярний огляд GOARCH USA помилково дублює дев'яте й одинадцяте читання; не використовувати для заміни. Архівні 24 групи окремо не закрито. Додано точний регресійний тест; CI pending.

## Royal Hours source comparison
Compared all 12 references in holyFridayHours() against Ukrainian Orthodox eTypikon 2021 p.80 (https://pastyr.ca/wp-content/uploads/2021/03/eTypikon_2021_pastyr.ca_.pdf) and Byzantine lectionary (https://www.byzcath.org/index.php/resources/worship-prayer-old/lectionary-mainmenu-114). 11/12 agree with both. Jeremiah ninth hour: eTypikon 12:1–5,9–11,14–15 versus Byzantine list 12:15,9–11,14–15 as currently coded. Possible transcription error; verify primary Triodion before changing. GOARCH overview also differs in third-hour Romans and Mark boundaries; eTypikon supports current code there. No production change. Added regression test for 11 corroborated references; unresolved Jeremiah excluded. Archive 24 groups unchanged.

## Royal Hours correction
Corrected Jeremiah 12:15 to 12:1-5 in ninth hour, supported by UOC USA Rubrics 2022 p.34 https://uocofusa.org/files/clergy_page/Rubrics-2022.pdf and UOCC eTypikon 2021 p.80 https://pastyr.ca/wp-content/uploads/2021/03/eTypikon_2021_pastyr.ca_.pdf . All 12 Royal Hours references now covered by regression assertions. Primary Triodion not directly inspected; two Ukrainian Orthodox jurisdictional rubrics corroborate correction. Archive 24 groups unchanged. CI pending.

CI 49916215780 failed one of 54 JUnit tests: stale Jeremiah expected value in AnnunciationPaschalTest line 51. Updated expected reference to corrected 12:1-5; production unchanged. Universal 150778684 and fixed 2328990 checks passed. Fresh CI pending.

Expanded JVM audit explicit suite with DormitionFastTest, LentenCollisionTest, LentenFastRegressionTest, ModerateFastRankTest, PassionGospelsTest, RoyalHoursTest. Previous CI did not execute these classes; fresh compilation and test results required. No production changes.

### Holy Week resource audit
CI 49916651976 completed successfully: 61 JUnit tests, 17 classes, 2328990 fixed lectionary checks. Compared lectionary_cycle.json offsets -3/-2/-1 against https://goarchdiocese.ca/lectionary/ and https://www.byzcath.org/index.php/resources/worship-prayer-old/lectionary-mainmenu-114 : Thursday composite Gospel 5/5 and prophecies 3/3, Friday composite Gospel 5/5 and prophecies 3/3, Saturday prophecies 15/15 and liturgy readings 2/2. Retain Job 42:12-16 as Greek Orthodox source uses it; https://allsaintsorthodox.org/wp-content/uploads/2025/04/Guide-to-Holy-Week.pdf gives 42:12-17; versification/text boundary not independently resolved. No production changes. This is reference-level comparison, not full archive or primary Triodion audit.

Archive Heb 318: OCU 2021 calendar PDF p12 corroborates local Feb 5 reading Heb 7:25–8:2 / Jn 10:9–16. UOC USA 2011 p16 differs. Sources recorded in structured audit; primary Menaion pending, no production change or status closure.
