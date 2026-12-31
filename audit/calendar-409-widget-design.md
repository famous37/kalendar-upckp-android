# Stage 409 — adaptive Android home-screen widgets

## User-facing design
The ten existing launcher provider identities, offline calendar data, themes,
language preferences, rollover schedule and per-widget settings are preserved.
No release/version change or APK build.

| Widget | Old target cells | New target cells |
|---|---:|---:|
| Compact day | 2×1 | 2×1 |
| Day | 3×2 | 3×1 |
| Large day | 4×2 | 4×2 |
| Until Pascha | 4×2 | 2×1 |
| Seven-day fasting | 4×2 | 3×2 |
| Upcoming feasts | 4×2 | 3×2 |
| Gospel of the day | 4×2 | 3×2 |
| Daily icon | 4×2 | 2×2 |
| Month | 4×3 | 3×2 |
| Patristic thought | 4×3 | 3×2 |

The sum of target grid cells falls from 80 to 49 (38.75%); the
sum of default descriptor dp areas 319,220 → 214,352 (32.85%).
Actual grid cell dimensions depend on launcher/device. Existing pinned
widgets retain their allocated size and now use the space; new widgets
receive the smaller defaults.

- Compact daily cards prioritize large primary date and readable memorial,
  suppressing decorative elements and optional secondary metadata only when
  necessary. Standard/large cards use the full width for commemorations;
  daily art scales and keeps its original aspect ratio. Fit is measured
  using the same native typeface as each layout. Complete text remains in
  accessibility descriptions.
- Pascha is a dedicated high-contrast countdown; larger sizes show the
  Pascha date. Fasting, feasts and Gospel use full-width lists, showing
  further complete entries as space grows. Compact source-qualified Gospel
  keeps a short visible reference marker even if the header cannot fit.
- Icon widget gives the icon the dominant portion of the card, without
  cropping or stretching historical artwork. Bounded decode/cache.
- Month is a true weighted native seven-column grid, including all days,
  independently scaled day/header/weekday typography and a current-day
  outline. Four- to six-week grids fill their allotted height. Compact
  grid uses the whole-card navigation; individual date targets are enabled
  only at 48×48dp or larger. The week-start switch retains its original
  operation; at minimum height its touch height can be below 48dp.
- Patristic card prioritizes source attribution, uses full-width content,
  and only displays a real excerpt when available with its source.
- All palettes use the same rounded outline; API31+ uses the system widget
  corner radius. Native font scaling and existing per-instance overrides
  remain effective.

## Real launcher dimensions
Android 12+ paired sizes from OPTION_APPWIDGET_SIZES produce a size-keyed
RemoteViews map, up to four variants with a safe minimum on unusual
launchers. Earlier launchers get separate portrait and landscape estimates
rather than combining unrelated minimum width/minimum height. Malformed
sizes fall back safely. Source:
[Android flexible widget layouts](https://developer.android.com/develop/ui/views/appwidgets/layouts).
This makes use of a larger footprint and orientation/fold changes without
forcing a single tiny layout.

## Verification (source level, no APK)
- All 10 providers × base/API31 descriptors, 14 widget layout variants,
  RemoteViews-compatible classes, unique IDs, root size, and resource
  references checked by `python tools/audit-widget-layouts.py`.
- All 126 production Java files, unit sources and 45 instrumentation source
  files type-compiled against Android API36 with actual AndroidX dependencies
  and a resource-ID compile stub.
- 40 widget JUnit tests passed; pure sizing, fitting, restoration,
  rollover-related logic, and 336 month/week-origin cases (10,228 dates)
  and 126 geometry cases checked.
- Real RemoteViews apply/measure/layout and launcher host tests prepared for
  the next authorized disposable test build, not run here. Test cases cover
  six daily sizes / four font scales / two languages / three feast dates;
  month grid six theme/language combinations / week origins / multiple
  sizes / font scales; specialized cards and the exact resize options.
- Independent source-geometry before/after sheet: all 10 providers and five
  enlarged example cards, dark/light palettes, actual 7 April 2027 Julian
  calendar content and existing icon. No overlap in the simulated sheet;
  smallest cards intentionally abbreviate lengthy commemorations.
  This is a visualization from XML/Java, NOT a launcher/device screenshot.
  Conservative wallpaper-extreme contrast minima for ink/accent are
  dark 9.98/6.95, black 12.79/8.91, light 11.84/8.54.
- No APK/AAB/CI/deployment. Actual Android launcher reflow, accessibility
  and per-device grid behavior remain to be verified in the separately
  authorized test APK.
