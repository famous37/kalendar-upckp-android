# Stage 415 — Offline Orthodox prayer book (Android and web)

Date: 2026-12-31. Development branch: `dev/calendar-next`. No APK/AAB assembled; no release or deployment.

## Scope

- Fifth primary tab, a closed prayer book with an Orthodox cross; matching vector geometry on both platforms.
- Category-first navigation, scoped or global search, separate persisted Ukrainian/Church Slavonic/English text selection, adjustable reading size, source citation, and explicit missing-edition state. Existing primary tabs and article navigation retained.
- Historical editions and direct translations with edition-level source fields. The 1917 Poltava bilingual edition remains separately identified; the modern portal named by the user is a comparison resource rather than an implied redistribution licence or ecclesiastical approval of new translations.
- All shipped prayers are for private reading; rubrics distinguish lay and priest-specific material. The historical and translated texts are not represented as a newly synodally approved service book.

## Verification

Android main, unit and instrumentation Java sources type-checked against Android API 36 using temporary resource identifiers, without building/installing an APK. 100 selected regression and new JVM tests passed. Device instrumentation prepared but not run.

## Frozen corpus

- SHA-256: `a737c53dd1a383d1c4fb38b18bd18476b8e0f41c892ab2d3a2f7932f439d6487`; 1,207,945 bytes.
- 52 distinct prayers or full rules; 156 source-labelled editions (52 in each of Ukrainian, Church Slavonic and English), all available offline, no synthetic language fallback. 12 categories; 3,305 blocks (UA 1,251; CU 997; EN 1,057).
- Categories and entry counts: morning (2), evening (2), daily (13), communion (3), repentance (1), theotokos (3), canons (7), akathists (2), psalms (7), needs (8), departed (3), feasts (1).
- Full morning and evening prayers, distinct 1917 short rules, seven complete eight-ode canons, two 13-kontakion/12-ikos akathists (with terminal repeats), twelve communion preparation prayers and five thanksgivings, seven selected psalms, seasonal Paschal Hours and daily/occasional/private memorial prayers.
- Independent source QA corrected morning incipit and dangling heading, a historical Holy Thursday rubric, four Ukrainian Akathist expressions and source wording in the additional canons. No unsupported modern full collection copied.
- Source register: 12 prayer-book links; local rights notice contains the full MIT license, specific historical text references and CC BY-SA 4.0 attribution. All 156 variants have explicit sharing permission and portable source/rights metadata.

Independent Java runtime parsing of the exact asset verified all 3,305 text/heading/rubric blocks, editions and source fields, 468 title searches, full share payloads and zero missing language slots. Bundled font audit found zero missing code points across Church Slavonic historic letters and 24,761 combining marks.

## Whole-application regression

- Repeated the actual browser/Java calendar-engine date matrix for 2027–2040: 30,684 language/date/style records and 343,474 assertions, including the four leap years, 42 Pascha dates and 13 movable/fixed Annunciation coincidences. Zero failures.
- Repeated the lives matrix over the same dates: 162,110 article occurrences, 924,616 paragraphs and 162,110 chronology labels; no missing article or paired-language ordering discrepancy. Finnish lectionary matrix: 10,228 views and 27,470 citations; 27,256 exact offline excerpts and 214 explicitly contextual citations.
- Full native source-only regression (before final narrow navigation/locale fixes): 77 JUnit classes / 285 tests, plus both standalone formula suites (2,368,986 fixed-lectionary checks), all successful. Confirmed that two standalone classes were never JUnit suites; their own main runners passed.
- Resource and source checks: 120 XML resources, 280 declarations, zero unresolved local XML references; 80 source links, 120 life-stage registers and 36 print credits; 441 patristic quotes and their 17 author periods; 1,687 life chronology records, 12 errata records.
- Real isolated production web prepare produced the exact frozen prayerbook, rights and source register. Actual Chromium service worker cached 83/83 protected files with exact integrity hashes and returned the prayer body, rights, modules and source register byte-identically without network. Shared pack checker verified 1,006 common offline resources. Future authorized Android/browser build verification now includes prayerbook corpus and rights; CI was not invoked.
- Native and browser UI visible calendar-style labels, patriarchal terminology, privacy labels and offline-material terminology are consistent with the Ukrainian editorial orthography, without changing data keys or quotations. Updated stale test selectors/assertions only where prior-stage behavior was established.

Final freeze verification:
- All 77 actual JUnit classes passed after the narrow UI and language fixes: **286 tests**. Both standalone formula mains passed (2,368,986 fixed-lectionary checks). All production, unit and instrumentation Java files type-checked; physical device/instrumentation execution still awaits a separately authorised APK.
- Actual Chromium prayerbook matrix: eight viewport/theme/font combinations (290–1360 px; 100–150%, mobile, landscape, tablet and desktop); 219 precise reader cases including all 156 editions / 3,305 blocks. Zero overflows, errors or missing editions. Offline service-worker reload, source notice, exact body, safe source links, source details, font extremes, missing-resource retry and sharing verified.
- The cumulative Chromium app regression passed navigation, date entry/rollover, leap-day bookmarks, search, articles, calculator, all dialog families, art, themes, language, offline cache recovery, Psalter and seven real PDF variants. The browser engine was regenerated from the shared Android sources (584 classes / 4,752 methods; SHA-256 `05dcd4a0967ab64b0294491c14c10eb087edcdf923fe211a74b2bfa46e43c88e`). Six further A5 full/monthly March 2027 exports in the three styles: 97 pages, exact corrected style labels, zero out-of-page text spans or invalid internal destinations.
- Final UI fixes: lazy independent first-use prayer language, compact equal selectors (UA/ЦСЛ/EN or UA/CS/EN), correct text locale, source details and local attribution, blank-touch blocking for main glass bars matching other windows, identical icon geometry, narrow-width fallback, device-ready screen/theme tests. No change to the frozen source corpus, private identifiers or user data.
