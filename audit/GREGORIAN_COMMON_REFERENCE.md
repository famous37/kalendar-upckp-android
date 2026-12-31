# Gregorian Paschalion: reference recurrence beyond dated sources

This fallback is not a promulgated Finnish or Kyiv Patriarchate annual calendar.
Use the separate dated Finnish source adapter first. Where it has no row, the
Gregorian Paschalion provides the movable date; the common Byzantine reference
lectionary supplies scriptural references, not a complete service order.

## Evidence and distinctions

- [Orthodox Church of Finland, church calendar, 4 January 2027](https://ort.fi/kirkkokalenteri/20270104/),
  [11 January](https://ort.fi/kirkkokalenteri/20270111/),
  [16 January](https://ort.fi/kirkkokalenteri/20270116/), and
  [17 January](https://ort.fi/kirkkokalenteri/20270117/):
  midwinter ordinary row 33, its weekday recurrence after Theophany,
  its last Saturday and the Publican and Pharisee.
- [15 September 2027](https://ort.fi/kirkkokalenteri/20270915/),
  [16 September](https://ort.fi/kirkkokalenteri/20270916/),
  [17 September](https://ort.fi/kirkkokalenteri/20270917/),
  [18 September](https://ort.fi/kirkkokalenteri/20270918/),
  [19 September](https://ort.fi/kirkkokalenteri/20270919/),
  [20 September](https://ort.fi/kirkkokalenteri/20270920/):
  the extra pre-Luke weekdays use the last weekday Matthew week (week 11),
  while the Apostle continues separately; the Cross weekend has its own
  references; Luke begins on the next Monday. Importing the Slavonic
  extra-week Mark recurrence would give the wrong Gospel on these dates.
- [2 January 2027](https://ort.fi/kirkkokalenteri/20270102/) uses
  Matthew 3:1–6 before Theophany; the shared Greek reference table has
  3:1–11. Retain the Finnish attested shorter variant here.
- [24 June 2027](https://ort.fi/kirkkokalenteri/20270624/) uses
  Romans 13:11b–14:4 for the Nativity of the Baptist. This is a
  different opening from the inherited 13:12–14:4 range.
- [Greek Orthodox Archdiocese of Canada, Lectionary](https://goarchdiocese.ca/lectionary/):
  reference tables for movable, ordinary, major fixed and near-feast
  passages. The publisher expressly distinguishes a reference table from
  a particular year's appointed service; its introduction notes variation
  by jurisdiction and parish, and its winter note allows repeated or
  omitted weeks according to the Paschal interval.
- [Orthodox Metropolitanate of Hong Kong and Southeast Asia, Lectionaries](https://omhksea.org/archives/5813):
  common Constantinopolitan relationship between Pascha, Matthew, Luke,
  the independent Apostle cycle, and Lenten weekday readings.
- *Liturgiset ohjeet 2027*, introductory note (PDF leaf 2): readings of
  elevated saints are conditional on the service rank; with doxology or a
  polyeleos, both day and saint readings, with vigil rank only the saint's
  readings, as directed locally. This is a reason not to infer an exact
  service by copying another jurisdiction's festal rank.

The app's existing indexed biblical references are used without claiming that
all verse boundary variants agree with Finland. The Finnish annual calendar
also documents local transfers: the 2027 Three Hierarchs service occurs
29 January and the Friday ordinary readings move to 28 January. Such exact
annual choices belong in published dated data, not guessed recurrence rules.

## Implemented fallback

1. Gregorian Paschal/Triodion offset resolves common movable readings and
   additional scriptural service references. The ordinary Sundays' resurrection
   Gospel and tone are references, not assertions about local precedence.
2. Ordinary Apostle follows elapsed time from Pascha/Pentecost; Gospel follows
   the independently anchored Lukan cycle. Attested extra Matthew weekdays
   repeat week 11. In a longer unverified gap, the same weekday references
   repeat and the last available Matthew weekend references are used only
   as a calculated base.
3. Winter weekdays re-align backward from the Publican and Pharisee using the
   attested final week recurrence after Theophany. If raw ordinary indices
   exhaust on other days, the corresponding aligned readings remain a
   reference; no Slavonic displaced-Saturday/Sunday inventory is invoked.
4. Named common fixed major feast and near-feast weekend references are
   separate from the movable/ordinary cycle. No inferred local Menaion saint
   rank, secular commemoration, or Slavonic adjacent-day transfer is applied.
   Nativity/Theophany Eve reference readings are retained without asserting
   whether Vespers and Liturgy are joined. At Annunciation collisions the
   independent sets remain references, with a short instruction to consult
   that year's prescribed form of celebration.
5. Lenten scriptural references and Passion Gospels are available even where
   there is no ordinary weekday Eucharistic pair. The common reference
   provider does not fabricate an ordinary Gospel on aliturgical weekdays.
6. This class does not enable the specifically Slavonic Mark chapters,
   Psalter stichology/transferred Great Canon schedule, service-language
   propers, festal rank, food permissions, or local calendar transfers.
   A separately verified Finnish source is required for those details.

The fallback is explicitly labeled a calculated Byzantine reference in UI,
print, and ancillary Gospel summaries. It is not mislabeled Finnish official.
