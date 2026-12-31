# Stage 433 — alpha.14 device follow-up

Run 53010657476 completed all 109 device tests: 107 passed, 2 failed. All print, source register, control, navigation, day quote and offline sample scenarios passed. Web CI first failed an obsolete historical-source-link selector after centralization.

- BibleQuoteWidgetRenderingTest now asserts exact complete spoken quotation and verse/excerpt marker, exact footer description, no edition/HTTP technical metadata, actual clickable root and unchanged 120 launcher size cases. This is a test-only adjustment to explicit owner feedback.
- PrayerSwipeNavigationTest passed prior negative controls/vertical/left/selection/long-hold guards but failed the final positive swipe. Independent source inspection found incorrect coordinate conversion of a scrolled View's local visible rect. Production uses root-relative visible bounds and distinguishes vertical reading container from actual controls. Test checks pristine positive and post-ActionMode-clearance positive swipe, scrolled Share drag, original negative guards and category/language fidelity. This is a genuine fix, not an assertion relaxation.
- Web standard history test now asserts two exact local events/date actions, no source links in reader, then exact per-event source links under About > Sources. Complete standard Chromium regression passed, including offline, 7 viewport classes and 7 PDF samples; WebKit/Firefox remain required remotely.
- Pack verification expanded to 1,040 exact resources including daily-thoughts.json and license notice; raw and signed stage432 candidate both verified, stale runtime or license substitutions independently rejected. New resource digest `f45f5177298593a730c0e811595fdccb76598bda81847744dbdc9cf4ae0437bc`.

Earlier stage432 candidate is withheld and remains private. Rebuild corrected full alpha.14/43014 with same personal test certificate, retain all corpus; rerun complete 109 device gates. No stable release or public private corpus.
