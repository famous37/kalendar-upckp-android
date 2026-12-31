# Stage 407 — Finnish Orthodox Gregorian Paschalion integration

This extends stage 406 without changing either Eastern Orthodox Paschalion or
the bilingual UOC-KP menologion. The calendar identity and source register are
separate from the reading interface. Calculated years are not represented as
published Finnish annual calendars.

## Exact published 2027
- 365 source day pages, 1,442 verified reference rows and 977 distinct source
  reference identifiers, 73 dates supplemented and six replaced by primary
  annual guide evidence; [source audit](FINNISH-READINGS-2027.md) and
  [per-day provenance](finnish-readings-2027.json).
- 200 exact positive Finnish dietary marks, 164 unmarked no-fast dates in
  the ordinary context and one unmarked Wednesday (27 January) whose exact
  dietary degree is not guessed. [Rules](FINNISH-RULES.md) and
  [dated fasting evidence](finnish-fasting-2027.tsv).
- Ukrainian/English offline Bible adapter uses 20 independently verified
  semantic numbering correspondences. All 1,442 occurrences per language
  verified against the pinned bilingual Bible, 976 unique mapped references:
  UA 975 exact passages (14,293 verse rows) + one edition parallel; EN
  959 exact passages (13,648 verse rows) + 17 context/alternate references,
  with 34 complete local chapters and 11 YLT comparison references.
  No unsupported verse fabricated; partial Finnish a/b boundaries preserved
  in source provenance. See [numbering audit](FINNISH-READING-NUMBERING.md).
- 2027-03-25 Great Thursday/Annunciation follows the printed guide, with both
  readings and Basil's Liturgy joined to Vespers. 2027-03-28 Pascha has
  procession, liturgy Acts 1:1–8 and John 1:1–17, and evening service.
- One impossible citation in the printed Finnish guide, Prov 3:19–54 on
  17 October, remains recorded separately rather than guessing its end.

## Calculated 2028–2040
- Common Byzantine scripture cycle using Gregorian Pascha, with documented
  Finnish winter and September recurrences; [method and boundaries](GREGORIAN_COMMON_REFERENCE.md).
  Dates beyond the published annual material are computed reference readings.
  Precise local Finnish future annual services cannot be pre-certified.
- No unsupported Slavonic local transfer, service rank, or Psalter numerical
  assignment is asserted. Finnish seasonal service labels, fasting and wedding
  rules and attested Psalter patterns are available; Great Saturday kathisma 17
  is directly linked. A genuine source-level uncertainty stays in the register.
- Daily details, Gospel/highlight widgets, reference lookup, dietary privacy,
  and advanced-search fasting categories use one shared core; Android and
  TeaVM browser compile the same Java sources.

## Integrated verification
- Actual shared source-built TeaVM: 573 classes, 4,700 methods; exact engine SHA
  `c4f0f3f53dca1f12a54e834b6e896318aee647263edf7968cfd55a56d2679307`.
  All 67 required PWA hashes verified; 1,004 shared offline resources.
- All 10,228 Gregorian bilingual date views (730 published + 9,498 calculated):
  27,470 Scripture-reference occurrences, 27,256 exact passages, 214 supported
  complete chapter-context occurrences, 32,723 chapter links; no missing
  reference key or unexpected Gospel omission. 874 aliturgical weekday views
  legitimately contain no Gospel. Reproduce: `node tools/audit-finnish-window.mjs <built-docs>`.
- All three styles 2027–2040: 343,474 independent calendar assertions with
  zero failures; Eastern winter fallback regression 30,684 localized views,
  exactly 94 qualified cases and widgets, 192 references, 56 Eastern Pascha
  views unchanged.
- Actual offline Chromium: 730/730 exact 2027 published views, 732/732
  calculated 2040 views; 4,786 rendered citation occurrences, 4,750 exact
  passages, 36 complete local chapter contexts, 5,971 chapter links. All 16
  user interaction checks (both languages) passed, including Pascha, combined
  Annunciation/Great Thursday, Jan5 Royal Hours, Great Saturday kathisma17,
  2040 leap day, source register. Zero page errors.
- All 10,228 fasting/wedding view and search-category checks and 10,228
  full print-compositor day blocks (28 annual style-specific editions)
  passed content equality, including the 2035 Pascha/Annunciation collision.
  Five actual font-metric PDFKit samples (2027 Jan EN, 2027 and 2035 March UA/EN),
  108 physical pages and 155 date blocks; exact fasting and wedding strings
  extracted at their named destinations.
- All production Android Java type-compiled against actual API36 and declared
  dependencies, no APK. Full JUnit first pass 236/238, two pre-existing
  localization tests exposed interference from a new book alias. Restored
  phrase-localization precedence; targeted rerun 26/26 including both
  affected tests and eight new source/rule tests. Browser shared engine,
  fasting/Psalter, Scripture and offline-pack validation passed.
- No build APK/AAB, CI, deploy or publishing. Android real-device verification
  remains separate.
