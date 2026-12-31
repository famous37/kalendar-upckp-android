# Finnish Orthodox Gregorian Paschalion source extraction — 2027

## Scope and integrity

* Primary source: Orthodox Church of Finland's official dated pages, `https://ort.fi/kirkkokalenteri/YYYYMMDD/`. All Gregorian civil dates 2027-01-01 through 2027-12-31 were retrieved and checked against page title (365/365).
* Official annual liturgical guide: [Liturgiset ohjeet 2027](https://ort.fi/wp-content/uploads/2026/08/Liturgiset_ohjeet_2027.pdf), scanned 98 pages; SHA-256 `2903b6c325eb4cf66897b415a319af1912f4d21cd75dc5d650f78f50779c364b`. Citation-only transcriptions from the checked guide supplement the dated webpages. Exact printed and physical page numbers are in the provenance.
* 365 nonempty dates, 1,442 appointment/reference rows, 977 distinct reference identifiers. 900 Liturgy, 328 Vespers, 122 Matins, 47 Sixth Hour, 12 Third Hour, 12 Ninth Hour, 10 First Hour, 11 actual other rites (procession or water blessing). No exact duplicate office/reference pair within a date. 6 exact guide overrides and 73 additional guide-supplemented dates.
* `normalized-2027.json` SHA-256 `00769ac34f01bcbd278f2cc456611cf46d0e60b8fa76ffc910c4345604fc7d37`. `provenance-2027.json` SHA-256 `7bcf6834b8c1266fb5b77ccf1787e564917f2be64a66c45894fa463de53f9436`. Runtime contains reference identifiers and office names only, not Scripture verse text, guide prose, or saints' biographies.
* Dated source citations and hashes retained per date. Printed alternatives and independent service readings are preserved separately in provenance rather than treated as simultaneously prescribed main readings. Additional dedicated saint readings without a confirmed normative appointment were not indiscriminately appended. Optional transfers, suppressed commemorations and exceptional Finnish rite instructions are likewise retained in the guide audit. Main dataset does not represent every possible parish service option.
* Preserve original Finnish source verse numbers and partial a/b boundaries in provenance. The on-device display links to whole verses in the authorized bilingual editions, using the 20 separately verified semantic numbering correspondences; source text is not silently reconstructed. No foreign-language Bible text is copied into this deliverable.

## Confirmed examples and source errata

* Jan 1: Vespers group reclassified from unqualified accordion to guide-confirmed Vespers (printed p4).
* Jan 5: guide pp6–8 gives Royal Hours, 13 enumerated parimias (heading itself says 12), Vespers+Basil Liturgy, water blessing. All listed readings preserved.
* Jan 6: guide p9 explicitly repeats the Jan5 water-blessing readings after Liturgy.
* Jan 28: both Finnish sources print unusual Gal 3:22–6:2. Independent [Menaion for Ephrem Jan28](https://myrrh-bearers.org/english/january/M01-28-Ephraim.html) and [Greek Orthodox Archdiocese](https://greekorthodox.org.au/event/ephraim-the-syrian-3/) support Gal 5:22–6:2; corrected for runtime, exact source retained.
* Jan 29: Three Hierarchs transferred from Jan30 because of memorial Saturday. Ignatius separate transfer remains optional audit evidence.
* Feb 2: p16 first parimia explicitly combines Ex12:51–13:3,10–12,14–16,22:29; Lev12:1–4,6,8; Num8:16–17. Website begins Ex12:50 and omits Lev/Num. Guide preferred, then Isaiah6 and Isaiah19.
* Feb 24: guide p22 explicitly includes Mal3:17–18 (website only 17) and exact Wisdom parimia, both alongside ordinary Triodion readings.
* Mar 8–9: guide pp26–27 distinguishes saint John Vespers and subsequent Sebaste martyrs' parimias. The latter assigned to the March9 liturgical date (printed March8 evening service), avoiding duplicate readings falsely combined into one service.
* Mar 19: official calendar repeatedly prints nonexistent Prov31:32 (same error in 2025 and 2026 Pascha−9). [OCA Triodion Sixth Friday Vespers](https://www.oca.org/files/PDF/Music/Lent/6th.Fri.Lent.vespers.prok.serb.pdf) and local UOC-KP seasonalOffice−9 identify endpoint31. Runtime corrected.
* Mar 21: website erroneously lists Prov3:14–19 for Palm Sunday; official guide p33 explicitly Zeph3:14–19. Runtime corrected.
* Mar 22–24: dated pages offer only Matins Gospel; guide pp33–35 supplies complete Hours Gospel spans, Vespers OT and Presanctified Gospel. March24 includes Annunciation eve parimias.
* Mar 25: webpage erroneously prints Wednesday readings while actual Wednesday is March24. Guide pp35–38 combines Holy Thursday and Annunciation, including explicitly combined Liturgy Gospel segments. Retained Annunciation Matins as printed, no fabricated extra Matins Gospel.
* Mar 26–27: complete Great Friday Passion Gospels, Hours, Vespers; Great Saturday Matins, fifteen parimias, Liturgy. Guide p40 prints nonexistent Ex14:32; endpoint31 is correct, exact source retained. Guide also identifies Moses thanksgiving and Azariah/Three Youths songs; 2026 dated source April4 gives exact parallel ranges Ex13:20–15:19 and Dan additions C24–45/46–88a. Runtime uses Ex15:1–19 separately after the appropriate reading as printed sequence; integrated Daniel numbering. Jonah entire book expanded to 1:1–4:11.
* May 8: website heading says Friday but date Saturday; actual references Acts20:7–12 and Jn14:10b–21 agree with Saturday Pascha+41; preserve actual citations, flag stale weekday.
* May 21: printed source p56 says 4 Kingdoms8:22–23,27–30 (2 Kings chapter8 ends29). Correct to 1 Kings8:22–23,27–30 from guide p63/July15 and August16 repeated exact passage. Pentecost alternative set is not simultaneously appended.
* July 18: guide malformed Gen14:14–20:5 / unnumbered Moses citations; correct Gen14:14–20, Deut1:8–11,15–17, Deut10:14–21 using guide May9/other Fathers parallels.
* Sept 6: website lead impossible Matthew10:46–52, same-day Gospel accordion identifies Mark10:46–52. Correct book only.
* Oct10: Fathers transfer from Oct17, printed p83 Vespers added. Oct17 Finnish joint unmercenary celebration includes Isaiah61 and Isaiah35; printed Prov3:19–54 impossible. No exact local corroboration for terminal verse found; omitted only that citation and documented unresolved source defect. [2026 guide](https://ort.fi/wp-content/uploads/2025/10/Liturgiset_ohjeet_2026.pdf) instead specifies Apostle Luke NT parimias for coinciding Oct18; cannot use to infer Oct17 2027.
* Oct22: James transfer from Oct23 memorial Saturday; exact web day + apostle citations retained. Dec12 Spyridon not served separately on Forefathers Sunday; Dec26 combined Nativity/Sunday, no unconditional separate Theotokos service appended. Dec31 source reflects transferred Saturday-after-Nativity readings.

## Historical/horizon limitation

The optional historical samples (2025 and 2026) include 91 retrieved pages each, not full yearly datasets. Two historical Palm Sunday Zephaniah headings use the abbreviation Sefan., unparsed in this frozen extraction; 2026 Dec24 is guide-only and no full guide transcription was attempted. Uncorrected historic typo Acts28:1–33 remains flagged in the historical reference validation and must not seed recurrence. These are comparative sources, not publication-grade historical annual calendars.

Future exact Finnish pages checked: 2028-01-01, 2028-04-16, 2030-04-21, 2040-04-01, 2040-12-31 and 2050-01-01 all returned HTTP404. The WordPress public REST schema has no accessible calendar-day endpoint. No exact published 2028–2040 appointments inferred from these probes. Future recurrence requires explicitly labelled derived Byzantine/Finnish-pattern calculation and annual source review, not an assertion that future Finnish calendars have already been published.

## Reproduction

1. In `tools/finnish-source/`, `python fetch.py 2027` fetches all actual day pages (cached extracted source rows in `days/`); `fetch.py 2026 2025` retrieves representative historical anchors. Raw source excerpts used for parsing not part of runtime deliverable.
2. `normalize.py` extracts biblical references, explicitly handles office and saint/weekday context, source a/b suffixes and alternatives.
3. Exact guide files `guide-overrides.json`, `guide-rest-2027.json`, `guide-composites-2027.json`; `merge_guide.py` merges source-backed references and distinguishes optional services; `reference-adjudications.json` records objectively proven source typos.
4. The existing `tools/build-calendar-readings.py` and `tools/check-bilingual-packs.py` validate the normalized runtime references against the authorized pinned bilingual Bible. See the separate numbering audit for semantic correspondence and edition gaps.
