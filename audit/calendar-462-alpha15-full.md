# Stage 462 — full personal alpha.15

[Validation run 53099248849](https://github.com/famous37/kalendar-upckp-android/actions/runs/53099248849) passed for bf13c411ec31ba8f8009444ec37d0d7c86aefb99. Android API 35 in airplane mode reported no default network. All 114 tests passed across 11 suites (35, 1, 8, 10, 6, 8, 13, 7, 15, 8, 3). All 323 unit tests passed without skips. Lint reported 0 errors and 44 warnings. Web validation passed.

The tests exercised the selected prayer and full book, four reading modes, A5/A4, live page preview, nonblank bitmaps, contents bounds and links, attribution, picker cancellation, Android provider writes and reopen checks for the prayer and January 2027 A5 parish bulletin. The Noto Serif copy fix changes the Unicode mapping without changing PDF page drawing. Navigation checks included repeated date selection, both prayer gestures, text selection, compact readings and real bibliography sources.

The public CI build contains 42 pairs. After successful tests, the private APK was assembled locally by replacing only the sample shelf with the full verified alpha.12 shelf and signing the isolated test package. The full signed file was checked independently of the emulator run. All 1,647 non-shelf program and resource entries were byte-identical to the tested APK and all 3,351 shelf entries were byte-identical to the private reference. All 1,675 pairs, 1,691 keys, 366 dates, 3,992 direct references, 1,041 shared resources and 4,089 bibliography entries were checked. The complete private file was not installed on the CI emulator.

- Application ID `com.shlemko.upckpcalendar.beta.alpha15.personaltest`, version 4.3.0-alpha.15, code 43015. Installs separately from alpha.14. No INTERNET permission.
- ZIP alignment and CRC passed. APK v2 and v3 signatures verified. Dedicated test certificate SHA-256 `40a3b8cc5ca631acc5c54e55feb4a6dcbdf85b77a7b9dc6c58ce0cf58de7f508`.
- Private APK size 102493901 bytes. SHA-256 `a5e156bc4ab91834bb9d51d55c01170a3de1c92c004c7544c8232d3775e38635`.
- No private text, private download links or signing material committed. Stable distribution and Pages unchanged.
