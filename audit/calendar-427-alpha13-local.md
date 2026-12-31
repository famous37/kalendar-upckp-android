# Stage 427 — corrected alpha.13 local build gates

Exact production source stage426 `ba609ad20f21a78bf6c05c70ae29655389d8bcfe`.

Actual local Gradle `testDebugUnitTest lintDebug compileDebugAndroidTestJavaWithJavac assembleDebug` succeeded: 290 tests / 78 suites, no failures, errors or skips; lint 0 errors / 44 warnings; instrumentation sources compiled; full test APK assembled. The added warning is the inlined constant for simple line-break strategy. Full local APK asset verification: 1,675 pairs, 1,691 links and 366 dates; 1,037 shared offline assets all exact. Package alpha.13 / code43013, min24 target36, personal test application, no INTERNET permission. The earlier undelivered alpha.13 candidate is retained separately. The corrected full personal APK is signed and verified separately.

This audit-only commit triggers all 106 device tests in ten mandatory suites, including optical countdown centering and current source, accessibility and restored-search checks. Public CI artifacts use the 42-pair control shelf only. No private corpus, credentials or stable release.
