# Stage 390 — Settings session and one touch response

User feedback 31 December 2026: reset settings accordions on closing the app; remove double gray button feedback. Preserve the established palette, icons, typography and functionality.

- A genuine background/stop resets only the settings accordion mask and its scroll position. The chosen options, selected date, text size and other preferences are untouched. A process/session token prevents stale saved UI state from reopening groups after a cold restart. The current configuration/theme recreation and system PDF picker retain transient editing state. Returning to a stopped settings page refreshes it only when necessary.
- The cached browser settings page resets expanded groups on a persisted history return (ordinary close/reload already clears them); it does not dismiss the reader or interfere with active PDF generation.
- The selected tab badge now has a plain stable background; only the parent has the touch ripple. Shared custom buttons, links, date cells and switches use a single gold/wine-accent ripple with a distinct keyboard focus outline; framework foreground and default focus highlights are disabled on these custom controls. Native control highlight uses the same palette; no gray stock overlay or second selected-glyph ripple.
- Added instrumented regressions for settings lifecycle and parent-only ripple/foreground (not executable without a new Android build).
- Source audit: 213 Java compilation units parsed, 96 XML resources/353 resource references/118 bilingual locale resources verified; 17 preference/date and 108 link fixture checks passed, as did widget/layout/launcher and offline index checks. Browser JavaScript syntax passed. Actual browser lifecycle test follows the cumulative browser verification; Android device visual/touch testing remains pending separately authorized APK.

The existing print paths and artwork are unchanged by this checkpoint. No APK/AAB, CI, or publishing.
