# Stage 408 — actual offline Gregorian print verification

Stage 407 core and data checkpoint: `a2467facfe096ddd3811477ca5082fa97971bd4c`.
Actual shared engine SHA `c4f0f3f53dca1f12a54e834b6e896318aee647263edf7968cfd55a56d2679307`.

## Actual Chromium PDF exports
| Edition | Pages | Dates | Rendered calendar rows | Ordered citations | Bookmarks / destinations | Internal links |
|---|---:|---:|---:|---:|---:|---:|
| March 2027, Ukrainian Gregorian A4 | 22 | 31 | 735 | 192 | 36 | 53 |
| Entire 2040, English Gregorian A5 | 291 | 366 | 6,563 | 951 | 393 | 967 |

Both created and previewed **offline in actual Chromium**, with exact
app renderer, font and layout data. All date anchors correct; no blank pages,
off-page text, invalid glyphs, text overlap or orphan headings. Visual contact
sheets checked; original typography/design retained. March TOC navigates to
25 March (page 16), returns to contents; numeric final-page jump works.
All annual 2040 daily index links and targets checked, including leap day.

- March 2027 all 192 source-fidelity references agree with the frozen dated
  Finnish table and mapped local numbering. Holy Thursday/Annunciation 15,
  Good Friday 33, Great Saturday 24, Pascha 4. No calculated fallback label
  on the 2027 published daily readings.
- 2040 retains its clear calculated Byzantine-cycle heading on all 366 days.
  Independent Gregorian computus: Pascha 1 April, Ascension 10 May, Pentecost
  20 May. The 25 March Annunciation/Palm Sunday coincidence preserves the
  two independent readings without asserting a future official local order.
- Exact source partial-verse suffixes remain in the separate source registry;
  locally displayed/linked readings use whole verses and equivalent local
  numbering where the authorized Bible editions differ.

PDF SHA-256:
- 2027 March `eccad422579aab9ddf4e5a439b4fcef0963cd7b02a81f812e78d3cc73e929e61`
- 2040 annual `82c565298e68dfa0b4657bee170e2c60a18d11a7c3c441c27e3b8bb9cd924610`

The prior independent full-print-compositor sweep (28 annual Gregorian
editions, 10,228 localized daily blocks) and five additional physical
PDFKit samples (108pp, 155 days) corroborate these actual browser exports.
All 10,228 fasting/search-category checks pass. Two uncached optional day
art requests were unavailable in one offline proof fixture; print and data
requests all succeeded, no page exception. User life/Scripture data and
approved calendar design remain unchanged. No APK, AAB, CI or deploy.

See stage 407 for the complete 2027–2040 source, reading, calendar, search,
and bilingual offline audit. Future local official Finnish annual calendars
cannot be claimed published until supplied by the Church; the app uses
the verified common Byzantine reading cycle and Finnish Paschalion.
