# Stage 410 — optical centering of widget numerals

The stage 409 source schematic had a visible baseline/ink mismatch: the selected
day numeral appeared at the top of its highlighted cell. Native text views
already used centered gravity with font padding disabled, but a line's
ascent/descent midpoint is not necessarily the visible glyph midpoint.

- Month date cells now use the measured glyph bounds of regular or bold numerals
  and adjust content padding by the difference between line and ink centers.
  Corrections are bounded by available space to preserve compact cells.
- Pascha's single-line countdown uses the same optical centering. The intended
  expanded font target now scales gradually to 44sp instead of jumping to 52sp.
- Month grid, feast highlighting, selected-day background, date navigation,
  per-widget themes, and calendar computations are unchanged.
- The source-composed design comparison was corrected to use visible ink centers;
  it is an illustration, not a launcher screenshot.

Verification: 14 targeted JVM tests passed, including month geometry (336
month/week-start combinations, 10,228 dates), bounded numeric padding, and
Pascha target sizing. Source compiled against Android API 36; updated two
instrumentation-test sources compiled. Widget XML/resource audit passed.
No APK, AAB, device execution, CI run or publication performed in this stage.
Actual launcher rendering remains for an explicitly authorized device build.
