# Android stabilization audit — 2026-12-07

Scope: beta/4.2.0-calendar-traditions; baseline f40b8754ef78d4d6bbbeb87c7a308823bae71aa6 (Actions run 47855296181). Android source changes only; no APK/AAB, release, signing changes, emulator run or browser deployment requested or initiated in this audit.

## Changes
1. f12a667: correct Cassian leap-day test; search index uses year, style and locale.
2. 539f31b: Pascha-relative day favorites; retain legacy fixed-date keys.
3. 4cf8c39: explicit widget and reminder calendar/locale context.
4. b55f88e: validate bilingual fixed-date corpus; shared February leap-day rule.
5. 3c50c88: civil-date UTC bridge; consistent Paschal year for movable titles.
6. 49bc726: shared fasting interval context and collision checks.
7. c3d6e3d: count suppressed Saturday reading rows only when a valid transfer exists.
8. c647213: validate lectionary inventory; distinguish conditional service appointments; avoid unverified Gregorian Mark chapters.
9. 79efbcb: atomic icon catalogue validation, Mary of Egypt Sunday icon; Android-only import flag.
10. Current commit: extend independent source-level audit with UA/EN movable title checks.

## Checks actually performed
- Repository reads and comparison of the specified branch.
- Static inspection of 366 fixed date keys in both language assets; no missing keys or empty day without a heading.
- 329,967 independent arithmetic checks of 11 Pascha-relative offsets in 9,999 years and three styles: no event outside its civil Paschal year.
- Lectionary JSON: 50 Paschal, 230 ordinary, 35 Triodion pairs; 473 total pair-shaped rows including service readings. No empty/malformed pair-shaped row observed.
- Icon metadata: 20 tracked base entries and 37 generated entries; 57 unique identifiers, no missing mapped identifier or exact duplicate source URL; 37 generated entries have syntactically valid pinned SHA-1, source and download URLs. Original binaries were not re-downloaded; CI import was successful at the baseline, not re-executed here.
- Static movable title inventory matched to English translations, including Bright Week.

## Limits and release gates
- The baseline successful mathematical test (94,135,648 checks) belongs to the old commit. New Java/JUnit and instrumentation tests have not been executed. A fresh clone was unavailable in this environment because GitHub DNS was not reachable. Do not treat new test definitions as passing tests.
- The baseline API 24 instrumentation failure is likely the obsolete common-year Cassian assertion, but the log did not identify its exact failing line.
- The fixed-date datasets retain their own source traditions. Structural parity is not saint-by-saint translation or completeness verification. Favorites are day-level; historical fixed bookmarks cannot be safely inferred to represent a particular movable feast or saint.
- Reading transfer recovery remains conservative; local choices, the complete winter schedule, all parish/temple rubrics and all Mark-chapter combinations require further primary-source comparison. Gregorian Paschalion is supported mathematically but not fully verified for Slavonic rubrics.
- No new historical image content or visual review was performed; metadata and references are distinct from image authentication.
- Browser calendar remains deferred. No changes to docs/ were made.
- Before stable release, run standalone JVM audit, unit/instrumentation tests, icon import and all intended Android API emulators; verify version/signature continuity. No stable release is implied by completion of source edits.
