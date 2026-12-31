# Daily Scripture quotation / Цитата зі Святого Письма

The source is the owner's authorized offline **Bibliia-UPCKP 3.2.0 APK**, SHA-256
`0a9a2bad39c9f6eeb7029f4cb9fd5c07e2a02acb8b5dcc816e89bb7098587d6b`, not a new translation.
[Official Bible reader](https://famous37.github.io/bibliia-upckp-android/). Ukrainian: Bible translated by Patriarch Filaret, UOC-KP; English: Updated Brenton English Septuagint (Old Testament) and American Standard Version Byzantine Text (New Testament). Existing source spellings and punctuation are preserved.

The reviewed selector has **496 distinct bilingual quotations**, including 366 ordinary church-date positions (29 February included), 110 Pascha-relative positions and 20 fixed feast positions. There are 118 Old Testament quotations; seven entries are intentionally shorter, contiguous source excerpts, marked as such. The remaining entries are whole numbered verses or consecutive numbered verse ranges. `tools/daily-bible-selection.json` is the editorial register. `tools/build-daily-bible-quotes.py` reads the exact source book/chapter/verse labels and validates every nonempty text and selected substring before generating `BibleQuoteTexts.java`. It neither runs an APK nor rewrites the translations. For parallel verse pairs, textual and numbering differences were manually screened; differing source labels or substantively divergent texts were not assumed equivalent. A few paired local-edition verse boundaries differ, so the shared exact clause is marked as an excerpt.

Selection is deterministic and meaningful, not randomized: successive church months cover faith, prayer, repentance, hope, love, Church and Spirit, wisdom, light, praise, service, perseverance and prophetic hope. Ordinary dates rotate seven positions within their own monthly theme in succeeding civil years (each month's length is coprime to seven), preserving varied quotations rather than repeating one fixed quote every year. The Lenten and Paschal cycles have separate reviewed quotations indexed by the actual Paschalion. Principal moving feasts and documented fixed feasts select appropriate passages; Annunciation on Holy Monday–Thursday keeps the festal theme, and Pascha itself keeps resurrection. Selection is **editorial devotion**, not an added official reading, service, or calendar appointment. No existing liturgical readings are removed or modified. On both Android and web, the user sees source text, exact citation, theme and source edition offline. A dedicated optional quote widget preserves the existing Gospel-reference widget; its tap opens the complete quotation even when space necessitates an ellipsis.

Reproduce/verify with:
```
python3 tools/build-daily-bible-quotes.py Bibliia-UPCKP-3.2.0.apk --check
```

All captions/themes are original editorial descriptions. The Bible text remains attributed to the same editions as the user's source publication.
