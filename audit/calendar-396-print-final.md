# Stage 396 — Verified print samples and cumulative QA

Final application source: stage 395, commit 703f8da0e28239bc233fd07936a967a975fe4df9. The user requested private PDF samples for approval, not a release. No APK/AAB, CI or publication was performed.

## 2027 Ukrainian, Julian style, actual offline browser export

| Sample | Pages | Physical format | Exact original exported SHA-256 |
|---|---:|---|---|
| Liturgical calendar with full lives | 2058 | A4 portrait | dd2297cd33b3cbffb31f838c592ff9aee02f858770c2db5134870c3ea48b2ba5 |
| Flip calendar | 14 | A4 landscape | 45037953531d972d4e7e48807c21dc55e07117330cb11a4636a4713220d61632 |
| Annual wall calendar with icon | 1 | A3 landscape | bc278ca25205efa3343f2ef4c8aed72d823ad9d00514de73b95b09c059b53bfa |
| Classical menologion without icon, cross | 1 | A2 landscape | 5449c98b6eb4947c939c14d552aedced5a1139a5417c15c4a167fc6bea2bdbef |

### Exact content, typography and source fidelity
- Independent full book audits: 365/365 chronological date headings, 365/365 life sections, 1,930/1,930 dated life occurrences (1,675 genuinely distinct complete lives), 10,955/10,955 source body paragraphs plus 1,930 titles, 1,249/1,249 ordered scriptural references. Total 726,657 PDF words. Zero missing paragraphs, unwanted interstitial text, blank or sparse (<12 words) pages, duplicate glyphs, overlapping lines, text outside page or orphan section/liturgical headings. Both exact independent source/geometry audits passed; continuations excluded only as actual correctly positioned running headers. No corpus modifications.
- Flip: 365/365 pairs of civil/church dates and 365/365 complete meaningful source-derived labels; 60/60 dated full titles in monthly footer; zero ellipses, overflow or text below 7pt physical. Independent glyph check minimum 8.08pt physical A4. The cell on 4 April validly selects the same-day hieromartyr Basil; the full Sunday of the Veneration of the Cross remains in the monthly footer.
- Wall: all 365 exact date pairs, all 60 shortened dated feast titles under their respective 12 months, central approved icon/fasting calendar. Classic: 365 exact date pairs and selected commemorations, 12 month columns, central proportional cross, no raster icons. All three have zero off-page spans, blank pages or actual duplicate glyphs.
- Actual visual review of annual book cover and distributed interior pages, flip months, wall and classical cross sheet. Existing artwork, paper sizes, burgundy/gold ornament and typography preserved. Printed text is selectable and searchable.
- Saved four samples privately, materialized the uploaded copies again: **all 2,074 pages' text and box dimensions identical to original**; 15 sampled annual pages, all 14 flip pages and both one-page posters pixel-identical. Hosted document metadata/encoding can change container SHA, not the validated content or visible layout.

## Functional verification

- Final real Java typecheck: all 113 production classes against official Android API 36 SDK and declared AndroidX; new test sources compiled (not executed on device). Tests for system pane insets, one ripple, setting-session reset, full-life preflight and pagination added. Android physical transparency and animation smoothness need actual device testing after separate authorization.
- Final TeaVM shared-engine compile SHA-256 909d10c6280e79636efc9c1c2371d9f881c1b8535a17608d6f29de080dd5b76d; 555 classes, 4,565 methods. Real Chromium 159.0.8154.112 actual offline export: 13 representative combinations of five edition types, UA/EN, three styles, all supported A1–A5 and two-up, colour and monochrome, art/no art; physical geometry passed, no page errors, no true duplicate glyphs. The additional 462 synthetic print layout test editions supplement actual output, not replace it.
- Complete corpus offline preflight, negative/missing/corrupt pair checks; actual English Revised Julian A5 monochrome February 288 pages, 28/28 dates, 972 exact titles/body paragraphs; actual Ukrainian Gregorian A4 February 174 pages, 28/28 dates, 997 exact title/body paragraphs; no clipping, missing text/blank pages. 2028 provider leap-day coverage passed in all six language/style combinations. No private reader source is stored in repository.
- Missing/corrupt optional icon browser tests: six monthly/annual modes, no images and exact raster match to explicit no-icons cross variant; partial monthly images and cancel behavior also passed. Browser settings persisted-return test passed both languages: selections retained, all settings groups collapsed, active print/reading uninterrupted.
- Cumulative full Chromium browser regression on the final shared-engine source passed: both languages and all date-navigation/bookmark edge cases, midnight rollover, advanced search and aliases, seven viewport sizes, calendar navigation, language/theme, protected offline cache, all seven existing PDF format/page counts, including the added PDF.js exact-text regression. Device instrumentation remains pending explicit APK authorization.
