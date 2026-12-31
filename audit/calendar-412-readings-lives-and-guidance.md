# Stage 412 — daily reading, life, fasting, and source presentation

Integrated bilingual improvements requested after the 2027 print/widget review:

- Original, matching Android vector and web name-day icon: a person, an
  Orthodox cross, and name-list lines. It is distinct from the app brand,
  Gospel and bookmark symbols.
- Corrected life heading and the reviewed chronology from the existing
  LifePeriods register share one line. No date is invented for unknown
  periods. Native sharing and browser share/copy expose the complete
  selected-language life and its chronology, not the user's personal list
  or a network URL; starter profiles are labelled separately.
- Daily readings are rendered as service cards, preserving source order,
  conditional/parish rules, supplements, exact citation targets and the
  daily Psalter/offline reading links. Source and legitimate no-service
  distinctions remain accurate, not fabricated.
- Date-aware fasting guidance includes permitted/avoided foods, examples,
  spiritual purpose, the distinction between strict Typikon and lay
  practice, adequate nutrition/hydration, medication safety, and individual
  pastoral/clinical care where needed. Exact existing fasting calculations
  and Finnish/Annunciation rules are retained. See FASTING_GUIDANCE.md.
- About is concise; source provenance, rights, component notices and
  per-artwork credits are in the separate bilingual offline Sources and
  Licences register. The historical calendar article and dedication are
  retained. Links to sources do not claim blanket redistribution rights.
- The Android and web presentation both retain the dietary-detail preference,
  and new local resources are included in browser precache.

## Verification

- Readings: 30,684 bilingual date/style presentations in 2027–2040,
  284,830 source-row occurrences and 97,672 exact Scripture-reference
  occurrences preserved; 730 Finnish-published and 9,498 calculated
  Gregorian status labels, 3,048 no-Liturgy cases preserved.
- Fasting: separately tested 30,684 dates/styles/languages and exceptional
  feast collision cases from 1900–2200.
- Chronology: checked existing 1,687 entries (54 unknown periods, not
  fabricated). Life share JVM and Node tests include all paragraphs and a
  62,732-character payload; native implementation/instrumentation source
  compilation against Android API36 passed. Real Chromium mobile checks
  in Ukrainian and English passed exact share/copy and cancellation flow.
- Source index: validated 61 source links, all 120 editorial stage registers,
  36 print artwork records, bilingual strings, URL validation and offline
  inventory including rights notices.
- Glass calculator follow-up: 48 actual browser combinations (two
  languages, six viewports including landscape, 100/150% type, two styles)
  passed; 22 feast rows each, no horizontal overflow, first and last
  row reachable. No browser redesign needed for that already-working shell.

No APK, AAB, CI or publication performed. Native runtime visuals still need
the separately authorized build; source tests are not device results.

Integrated checks: API36 Java production, unit and instrumentation sources
type-checked; 82 selected JVM regression tests and 5 reading-presentation
JUnit tests passed. Node fasting/privacy, full-life sharing, three
reading-renderer tests, and source-register tests passed. The rebuilt
TeaVM browser engine passed the shared engine/bilingual offline pack tests
and an additional 4,380 date/style/language presentation sweep preserving
14,758 source reference occurrences. Local precache integrity verified 76
required resources, including source register and legal notices.
