# Stage 447 — corrected alpha.15 device gate

Previous CI run 53027444025: web success and 109/111 actual Android tests. Two new prayer PDF device tests failed at PrayerPrintPdf.drawContents with Prayer contents overflow, preventing native preview. This checkpoint is audit-only; production repair is ff013c661536f047c7b67c5f3a6100cc4510be59 (stage 446). It retains measured StaticLayout instances and integer row placements for the same drawing and planning geometry. Strict bounds and completeness maintained, no weakened tests. Added 288 placement cases and real selected/native TOC bounds checks.

Exact full personal alpha.15 rebuild PASS: 323/323 host tests (87 suites), Android instrumentation compilation, Lint 0 errors/43 warnings, full packaging with 1675 bilingual lives/1691 keys/366 dates and 1041 shared resources. Raw candidate SHA256 8d64bf507a075aba16a77fdb6c64090d0a64a9a069bf0381f5173dd0cf89f21b (106432329 bytes). Prior local candidates preserved. Browser full focused and standard Chromium pass; all 1050 pages of 8 books exactly same rendered pixels and text, bookmarks and attribution, all 31 prior calendar PDF pages unchanged.

This audit triggers authorized Android/web validation, expected 111 device tests in airplane mode. Public CI artifact remains CONTROL-SAMPLE-42-LIVES; only private complete signed APK is for user. Do not release pending file until PASS.
