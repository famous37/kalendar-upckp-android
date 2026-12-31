# Stage 413 — Scripture and genuine patristic thoughts of the day

## Editorial corpus

- 496 distinct bilingual Scripture quotations, checked against the owner's
  existing offline Bible (same edition and verse labels). 366 ordinary
  church-date positions, 110 Pascha-relative and 20 fixed-feast positions.
  118 Old Testament quotations. Seven shorter contiguous source excerpts
  are marked explicitly; all others are exact numbered verse/range texts.
  Selection rotates by year within each month and preserves the theme of
  the liturgical day. These are devotional quotations, not new appointments
  of the liturgical lectionary. See DAILY_BIBLE_QUOTES.md.
- 441 distinct, paired Ukrainian/English patristic quotations, 17 authors,
  28 themes. Source-verified excerpts from the owner's own translation
  project and freshly translated historical public-domain witnesses. Exact
  book/homily/chapter/paragraph citations, source edition, rights and
  original-language or project text anchors are recorded individually.
  Neither modern third-party translations imported for personal use nor
  unverified/ambiguous detached quotations are included. One Damascene
  candidate was deliberately excluded in the final contextual review.
- 53 project files were independently retrieved and verified against
  their recorded Git blobs; all 290 literal Ukrainian excerpts matched.
  Separate verification covered 63 Apostolic-Father and 25 Athanasius
  Greek passages against the exact edition XML, 29 Leo Latin quotations,
  and the Damascene printed Greek sections. The final detached ambiguous
  Damascene candidate was excluded. The runtime has no external URL or
  private source path.
- Separate rights/provenance link and offline explanatory notice in
  Sources and Licences; applicable OGL / First1KGreek CC BY-SA 4.0
  attribution preserved. No license declared for unrelated code or art.
  The full provenance manifest is `audit/daily-thoughts-provenance.json`.

## UI and selection

- Native daily page and browser have a compact Scripture quotation and
  source-attributed patristic thought. A tap opens the complete local
  quotation; the former external commentary-title shortcut is not the
  daily quote. The independent long-form commentary reader is retained.
- Both languages choose the same source ID. Patristic selection prioritizes
  the exact feast, season and relevant readings before general spiritual
  themes. Deterministic 14-day bucket rotation avoids consecutive identical
  quotations and prefers a different author when equally apt. No unrelated
  quotation is invented for sparse themes.
- Patristic widget displays the quote above its author and source rather than
  a title-only toggle. The dedicated optional 11th home-screen widget shows
  the daily Scripture quote, retaining the existing Gospel-reference widget.
  Compact quotations may shorten only at a word boundary with a visible
  ellipsis; the full text and work are accessible in the local reader.
- Both widget intents carry the displayed date even across midnight and
  consume their one-shot open action. Existing per-widget settings,
  update/rollover/restore and all ten prior providers are preserved.

No APK, AAB, CI or publication performed. Native instrumentation tests are
provided and type-checked only; actual launcher/device rendering requires
the separately authorized test build.

## Verification

- Final source/provenance pair: 441 unique IDs and normalized Ukrainian and
  English texts; 17 authors, 28 tags; all major feast tags represented.
  Source manifest and runtime asset checksums match
  `audit/daily-thoughts-validation.json`.
- Exact Java/browser selection parity for 15,342 date/style combinations
  (2027–2040, all 42 year/style sequences); all 17 authors used in each year,
  219–245 distinct quotes annually, zero adjacent identical quotes, seven
  adjacent same-author instances, 77 repeats within seven days (0.50%).
  Detailed counts: `audit/daily-thoughts-annual-selection.json`.
- Native/JVM Scripture date and actual TeaVM browser audit: 30,684 bilingual
  date/style combinations per runtime, zero duplicated Scripture quote
  within a civil year/style/language, leap days and Pascha verified.
- Patristic conservative Roboto-metric production fit: 7,938 cases
  (441 quotes × both languages × three sizes × three type scales), all
  full citations, 5,839 full quotes and 2,099 whole-word ellipsized quotes;
  zero empty, overlapping, clipped or mid-word truncations in the model.
  Bible quote fit: 3,968 compact/full configurations passed.
- Provider and RemoteViews XML audit: 11 providers, 22 descriptor variants,
  14 layout variants. Widget routing and instrumented device tests included
  but not executed. Source compile against API36 and standard regressions
  passed. Browser rebuilt with 46 exact shared Java modules and 80
  precached resources; quote assets and source rights offline.
- Separate Node tests verify quotation/source identity, word boundaries,
  markup, year/style selection, and Bible source card, and regression tests
  for fasting, readings, life sharing, day layout, week widgets and source
  register passed. No external URL on the daily patristic quote card.
- Real Chromium mobile integration: 42 online combinations (two languages,
  all three calendar styles, six major feasts and an ordinary date) plus
  two service-worker cached cold-offline reloads. The two local quotation
  dialogs, exact author/work and verse citations, same Father IDs between
  locales, 2027 Finnish Palm Sunday reading groups and seven local verses,
  existing life chronology and source-rights register all passed; no script
  errors or horizontal overflow. Final devotional card typography is
  unified by semantic role, preserving the same controls/source text.
