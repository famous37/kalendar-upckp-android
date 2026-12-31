# Stage 415 – private Orthodox prayerbook source audit

All 52 distinct prayerbook entries are present in all three languages (156 variants), with edition-specific source metadata. This is a selected source-reviewed collection, not a claim to reproduce the full modern 2008 Dudyk compilation from the requested site. The linked site is a reference index, not an established redistribution grant. Source differences between language variants remain labelled.

## Coverage

| Language | Entries | Blocks | Body words |
|---|---:|---:|---:|
| uk | 52 | 1251 | 25622 |
| cu | 52 | 997 | 24637 |
| en | 52 | 1057 | 33785 |

12 nonempty categories, 21 cited source URLs. The seven canons each preserve all eight prescribed odes (1,3–9), all three languages. Both Akathists preserve 13 distinct kontakia and 12 distinct ikoi with the source-prescribed repeats. Communion preparation has all twelve historical prayers and thanksgiving all five; full and 1917 shorter morning/evening rules remain separate; Paschal Hours explicitly provide lay reading. Selected Psalm numbering is LXX. All prayers are offline data, not links to remote text.

## Source boundary and rights audit

* 1917 Ukrainian/Church Slavonic facsimile, Andrii Herashchenko (d. 1920, Encyclopedia of Modern Ukraine) and Poltava ecclesiastical committee: verified historical transcription; no modern source translation copied.
* Ponomar 1978 Augmented Psalter, 1991 Chasoslov and 1992 Pentecostarion: digital Slavonic source files pinned by source Git blob SHA where the source metadata supplies it. Source text selection and newly rendered translations retain the complete traditional prayers, no priest-only sacramental rites; licensed MIT © 2018 Slavonic Computing Initiative; complete licence preserved in separate rights notice and each shareable Ponomar variant.
* Kyiv Pechersk Lavra, 1901 morning/evening prayer book facsimile: historical comparator only, not asserted digital transcription source.
* Hapgood 1906 and Shann 1891 historical English witnesses: underlying public-domain editions; selected translations into UA newly rendered, and no newer editorial matter borrowed.
* 1893 Pomyannik seven matched variants: Wikisource civil-script transcription contributors, revision 5667455, CC BY-SA 4.0 attribution/share-alike preserved.
* Six English Psalms from authorized user Bible corpus, specific Brenton-based English text provenance recorded.
* Orthodox confession of the Creed, procession of the Holy Spirit from the Father, no Filioque: verified trilingual. Trisagion and Lord’s Prayer canonical phrases verified. Clergy-only exclamations/absolution/exorcism not presented as lay formula. Historical services may be explained by rubric, not offered as conduct for lay persons.
* All traditional daily-rule openings containing Heavenly King carry separate seasonal rubric per Orthodox Church in America, and selected Bright Week Paschal Hours; no automatic substitution by date.

## Frozen reviewed contributor inputs

| File | IDs | SHA-256 |
|---|---:|---|
| uk.json | 19 | `44b0f08049c8e70b444ddf2dab0e6d27298e98acea783a399931578019466f0c` |
| uk-daily-extra.json | 15 | `b7bff12e783ff552e95069e7effa4a7f3284dcc8167575e67c1cdec271aebcc9` |
| uk-communion.json | 3 | `7447e14a1d3bcd498870ca0d6f2ee2b035d62e22e19b87046dce2606210b1a6f` |
| uk-canons.json | 3 | `69d537116c0a7ce1f8e9cffefb94cae65cd4cbc7c4a74c3ee817b44d45d77f04` |
| uk-akathist-theotokos.json | 1 | `caacd84de29b8ed9eed8b2b96d88a5648747bf31dcbaca609cd99a648ccfa213` |
| uk-psalms.json | 6 | `d4811de24deef31324ee74af01a3cfe8d60c87d6a0b2081bc0e1783e749fd02b` |
| uk-akathist-jesus.json | 1 | `31db14fb585c32c2e06a34269cb0553b363ad8beb432b297dfef21ab04343af0` |
| uk-canon-precursor.json | 1 | `0ba3bbf545f65009347a454c3916d0897eecbe7ee2e426310c398f80f08c9ada` |
| uk-canons-extra.json | 2 | `0ce7899d20b2068a6156d643995a6043dec1088c7c4977549de2e3c8e88838f1` |
| uk-paschal-hours.json | 1 | `b8f588182c8ba65e6ee641af123f1bc61b5b440c2b39025ed7b32396aa1e734a` |
| cu.json | 43 | `82fd67fb05e3ddabfb382e6dfdfd4560c770f5aca56976aa9196b5161e94f497` |
| cu-daily-extra.json | 8 | `922d54a1eba599165a898666be7b8e8d00a0057cc5155d3a5a05098b923720c1` |
| cu-paschal.json | 1 | `cddcf8c95037e827737ca1d12e7c8e34177ac0c082301ae73fe7b70b05c0c476` |
| en.json | 47 | `009ec0248904dcd0576a842b49444288403c3dc66163da2aa1ee19823cb57d58` |
| en-akathist-jesus.json | 1 | `5b8528108030ebee16f0be05929783ba1fb4b6aa0c92bf0ee9f45af2a8de6a15` |
| en-canon-precursor.json | 1 | `f69ff87bbadc45195a7e8e8ff80978e3ddcc30e7a4de1b05cce5bfd2c5c1b535` |
| en-canons-extra.json | 2 | `d5239c07dc91e59ade163d73d805b89deccba3336f6148d8cf9f9a3a9ea4062e` |
| en-paschal-hours.json | 1 | `1cf915369fcfbbeb744c82f772190ad3124171601f75e3d6ca9f900b92116509` |

## Reproducibility

Runtime SHA-256 `a737c53dd1a383d1c4fb38b18bd18476b8e0f41c892ab2d3a2f7932f439d6487`. Standalone `tools/validate-prayerbook.py` validates complete expected inventory, all language variants, metadata, shareable provenance, MIT/CC notices, canonical ode order, Akathist repeat inventory, specified full rule lengths, selected canonical phrases, and absence of unfinished placeholders or priestly absolution formulas. The exact per-variant content/source hashes are in `audit/prayerbook-provenance.json`. This confirms the frozen editorial source boundaries and detects any later omissions; it is not a claim that structural automation replaces source or philological review.
