# Stage 414 — author chronology beside each daily patristic quotation

The 441 quotation texts, IDs, tags, titles and work/section citations are unchanged.
A single bilingual author-period table keyed by the stable author identity
covers all 17 authors. The same compact period is shown with the author's
name in the native day card, full reader, share text, home-screen widget,
browser day/week card and full browser reader. The ranking still uses the
unmodified author identity, not the appended period.

## Chronology and source decisions

The existing reviewed `app/src/main/assets/saint-periods.json` and
`saints-starter.json` chronology registers are used for the identifications.
Approximate years are explicitly approximate; a century is used rather than
inventing the dates of birth/death for ancient figures with disputed or
unattested chronology. In particular the author of the *Shepherd of Hermas*
is not silently identified with a first-century homonymous apostle.

| Author | Display (UK / EN) | Basis |
|---|---|---|
| Hermas | II ст. / 2nd c. | [Oxford reference, Shepherd of Hermas](https://academic.oup.com/reference/62341/reference-article-abstract/554114229?login=false), author active first half of II c.; precise dates unknown. |
| Jerome of Stridon | IV–V ст. / 4th–5th c. | Existing `blazhennyy-iieronim-strydonskyy` register; uncertain birth, death around 420. |
| Ephrem the Syrian | бл. 306–373 / c. 306–373 | `prepodobnyy-yefrem-syrin-edeskyy-iierodyiakon` reviewed register. |
| John of Damascus | VII–VIII ст. / 7th–8th c. | Existing `prepodobnyy-ioann-damaskin` range has uncertain termini; use century, not an exact year. |
| Isaac of Nineveh | VII ст. / 7th c. | `prepodobnyy-isaak-syryn-iepyskop-nineviyskyy`, [OCA life](https://www.oca.org/saints/lives/0202/01/28/100333-saint-isaac-the-syrian-bishop-of-nineveh). |
| Justin Martyr | II ст. / 2nd c. | Existing martyrdom entry `muchenyky-iustyn-filosof-ta-inshyy-iustyn-i-z-nymy-kharyton-kharyta-yevelpist-iieraks-peon-ta-valerian`. |
| John Chrysostom | бл. 347–407 / c. 347–407 | `sviatytel-ioann-zlatoust-arkhiiepyskop-konstantynopolskyy`. |
| Athanasius of Alexandria | бл. 296–373 / c. 296–373 | Approximation in the existing range 295–298; [Wiley Encyclopedia of Christian Civilization, Athanasius](https://onlinelibrary.wiley.com/doi/abs/10.1002/9780470670606.wbecc1638). |
| Basil of Caesarea | бл. 330–379 / c. 330–379 | Existing starter `basil`, reviewed birth approximation 329–330. |
| Gregory the Theologian | бл. 329–389/390 / c. 329–389/390 | Existing starter `gregory_theologian` and [OCA life](https://www.oca.org/saints/lives/2026/01/25/100298-saint-gregory-the-theologian-archbishop-of-constantinople). |
| Gregory of Nyssa | бл. 335–395 / c. 335–395 | Existing starter `gregory_nyssa`; [Cambridge History of Philosophy in Late Antiquity](https://www.cambridge.org/core/books/abs/cambridge-history-of-philosophy-in-late-antiquity/gregory-of-nyssa/D28052D73C7E6F98C95EB6C2FAC08CA9) dates birth approximately 335–340; [Oxford, Exploring Gregory of Nyssa](https://api.pageplace.de/preview/DT0400.9780192568823_A35502782/preview-9780192568823_A35502782.pdf#page=20) gives c. 335–395. |
| Leo the Great | V ст., † 461 / 5th c., † 461 | `sviatytel-lev-papa-rymskyy`, death 461; [OCA life](https://www.oca.org/saints/lives/2026/02/18/100553-saint-leo-the-great-pope-of-rome). |
| Ignatius of Antioch | I–II ст. / 1st–2nd c. | `sviashchennomuchenyk-ihnatiy-bohonosets`. |
| Irenaeus of Lyons | II–III ст. / 2nd–3rd c. | `sviashchennomuchenyk-iryney-iepyskop-lionskyy`. |
| Cyprian of Carthage | бл. 200–258 / c. 200–258 | `sviashchennomuchenyk-kyprian-karfahenskyy-iepyskop`. |
| Clement of Rome | I–II ст. / 1st–2nd c. | `sviashchennomuchenyk-klyment-papa-rymskyy`. |
| Polycarp of Smyrna | I–II ст. / 1st–2nd c. | `sviashchennomuchenyk-polikarp-iepyskop-smyrnskyy`; exact dates uncertain. |

Web source references are listed here rather than placed on the daily thought.
No APK/AAB, CI or deployment was performed.

## Checks

- All 441 previous quotation rows and the entire provenance manifest retained
  unchanged; 17 author identities covered in both languages.
- All 15,342 date/style selector cases (2027–2040) pass.
- The 7,938 conservative Roboto production fit cases (all 441 quotations,
  two languages, three widget dimensions and three typography scales)
  retain the complete author, period and work. 5,438 full quotations and
  2,500 intentionally ellipsized quotations; zero blank, clipped or
  mid-word cuts in the model.
- Actual dark mobile Chromium checks in both languages: six feast card
  and full-reader combinations, two real cached cold-offline reloads,
  exact text/citation including period, no overflow or script errors;
  existing readings/life/source navigation still passed.
- Android API36 source typecheck including production, unit and
  instrumentation source passed; 95 selected JVM regression tests passed.
  Launcher/device execution remains unverified until authorized APK build.
