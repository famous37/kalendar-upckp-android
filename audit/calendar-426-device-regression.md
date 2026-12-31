# Stage 426 — full device regression follow-up

Run 53002113358 executed all ten suites: 102 of 106 tests succeeded; web validation succeeded. No JVM crash logs in collected Android evidence. All prior leap-date and Psalm-reader regression checks passed. Four remaining failures were evaluated against the actual UI and evidence rather than bypassed:

- `ReaderSelectionsTest`: authorship sources intentionally moved from the About page to the dedicated offline Sources and Licenses register. Exercise the real navigation and assert full review, chronology, precise stage links, and unchanged day.
- `UiFeedbackAndSettingsTest`: Android promotes a labelled clickable tab from AUTO to YES accessibility importance. Verify the actual accessible Button node, name, selected state, one parent ripple, stable badge, and decorative glyph exclusion.
- `CalendarNavigationPolishTest`: search correctly restores an off-screen ListView position. Verify return to Search, exact saved query and year, all adapter result years and Nativity JDN, scroll the header into view and verify the original query and result.
- `WidgetHighlightsLayoutTest`: actual visible countdown ink midpoint was 4 pixels below the centre because font fitting did not reserve optical padding. Select the largest fitting size that reserves complete correction, using actual StaticLayout baseline and height. Preserve established minimum, bounded fallback and month geometry. Existing device tolerance, size/style/locale matrix retained; add complete padded line and ink containment assertions. Independent reviewer checked exact geometry. Targeted unit and API36 source compilation succeeded; full Android and device rerun pending.

The previous signed full alpha.13 candidate is held and not delivered. No public release or private corpus in GitHub artifacts. All device gates remain mandatory.
