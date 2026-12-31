# Stage 411 — unified full-screen dialog chrome

## Findings and changes

The feast calculator and calendar comparison previously nested their weighted
results scroller below separate controls, inside a shell that padded the
entire form. This could conceal the first result, clip the content under
the selector, and leave a solid strip behind the system bars.

- Both calculators now have one real scroll viewport behind the measured
  glass shell. Year and calendar controls are grouped and separated, with
  labels and a native IME Done action. The controls join the measured header
  on normal screens, and scroll with content on short, narrow or large-font
  screens. The viewport returns to its beginning when input changes.
- Header/footer padding is resolved during measure, not afterwards via
  competing layout listeners. Their height includes the system safe areas.
- All custom full-screen CalendarDialog windows and the icon viewer now use
  the matching light/dark/black application theme and the same transparent
  system-bar policy; compact windows use the same palette and bounded theme.
- Dropdown item backgrounds no longer paint an additional gray layer over
  native popup selection. Overlay chrome intercepts touch without an
  additional foreground/focus highlight. Standard typography and touch
  sizing remain centralized in CalendarUi.
- No date calculation, fasting rule, source data, or artwork altered.

Verification: updated production classes were type-checked against Android
API 36 and the new DialogEdgeToEdgeTest instrumentation methods compiled.
They exercise real calculator/comparison entry points and first/last
visible-row clearance; there is also a responsive controls configuration test.
Android runtime rendering/launcher tests require a separately authorized
APK; no claim of device execution, compilation of an APK, CI or publication.
