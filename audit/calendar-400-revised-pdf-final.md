# Stage 400 — Revised 2027 PDFs, final integrated verification

Scope: user review only. Android and web source staged on dev/calendar-next through stages 397–399. No APK/AAB, CI run, deployment or publication.

| Ukrainian Julian sample | Pages | Original SHA-256 |
|---|---:|---|
| Liturgical A4 with full lives and chronology | 2096 | d901652d62423ec74e76c59e7c759df39e0551d6000a93a62f5fe4cc012f2741 |
| Flip A4 | 14 | 534fa5cc437486e588f27b0be66b528bf44ca5628ce65e04d0cc6712e8e60486 |
| Wall A3 | 1 | 337968384dd402a6aacde594115bf776d648e0e4a739633b85bcb50cf03fad0e |

- Annual actual offline UI export at stage 398: independent source-derived manifest reconciles 365 dates/sections, 1,676 distinct corrected identities, 1,930 complete titles with chronology, 11,009 paragraphs (10,869 unchanged source paragraphs, 140 corrected paragraphs across 21 occurrences of all 12 errata keys), and all 1,249 ordered Bible references. Zero missing, extra, blank, text-outside-page, duplicate-glyph, margin, overlapping, raster, replacement-character or orphan-title failures.
- 392 exact outline entries and named destinations, 4,576 internal links, 403 printed index rows, all 365 exact daily heading/page targets and backlinks, zero navigation errors. Reader's actual offline Ukrainian and English dates and Prophet Amos correction passed; browser preview follows internal links and accepts direct numeric page jump.
- Stage 399 typography changes affect only compact poster/flip methods, not the annual book flow. Final integrated shared engine compiled from exact production source, TeaVM 567 classes/4,654 methods (engine SHA 6780d04d4b5890772676e5ee14052bf2ba5eff1f59c94251bdd5073548b61752). All 67 required web files pinned; engine/date/reading tests and 1,004 shared offline resource checks passed.
- Final integrated offline flip/wall re-exports: every page's exact extracted text and rendered pixels match independently verified stage 399 sample files. 365 date pairs in both; all 365 daily labels in flip; 60 monthly events per edition. Fixed role sizes and original design retained.
- Native Android code type-compiled against API36, AndroidX and PDFBox; Android device runtime tests remain pending APK authorization.
- Private uploaded Library copies re-materialized: all 2,111 pages have identical dimensions and extracted text; all 392 bookmarks and 4,576 links match exactly including rects and targets; 32 inspected rendered pages pixel-identical (17 annual, all 14 flip, wall). All three files ready for private approval.
