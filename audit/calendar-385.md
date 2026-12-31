# Stage 385 — Calendar dates and online Psalter

Baseline: b8460421e82fcaa29f01e8cb7bbf6abf32612725. No APK, AAB, publication or CI run.

## Date audit
- Universal arithmetic audit: 150,778,684 checks over all 3,652,059 civil dates in years 1–9999. All three styles, fixed/movable dates, leap boundaries and fasting contexts.
- Independent audit 1900–2200: 109,938 days, 329,814 conversions, 903 Paschas, 3,612 grids. The 2018 Kyiv Patriarchate printed table supplies 79 date anchors, 10 fast durations and 10 Annunciation categories; its 2028 Cheesefare date misprint is documented.
- Published date fixtures: [OCA Paschal cycle](https://www.oca.org/fs/paschal-cycle), [ACROD old-calendar 2027](https://www.acrod.org/prayercorner/movablefeasts/?acrod_pc_cal=old&pc_year=2027), and corresponding new-calendar fixtures. Gregorian mode intentionally uses Western computus; Julian and Revised Julian use Eastern computus. Proleptic arithmetic alone does not establish historical observance or every local Typikon variant.
- Calendar logic audit with published fixtures: 73 JUnit tests passed.

## Psalter
- Android and web readers now provide online Psalter entry and individual Psalm links, using the same Bible reader as Gospel references. The app's Septuagint numbering 1–150 is preserved; links use book 27 and current language.
- 300 language/psalm mappings tested; 10 actual public reader pages (22, 50, 90, 118, 150 in both languages) checked in Chromium against the corresponding texts. Local Psalm 118 contains 176 verses. No online access required for bundled Psalter; links are explicit user actions.
- Bilingual generated pack audit, Psalm parser and offline fixture tests passed. The full integrated browser runtime audit follows separately.
