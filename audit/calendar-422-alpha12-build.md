# Stage 422 — explicitly authorised personal test build

Source of the local full build: stage 421, `be09069335056b01b36d35bd7284f577ca1b2d9c`.
Version 4.3.0-alpha.12, code 43012, separate personal test application ID.

The actual Android Gradle build (AGP 8.9.2 / SDK 36) uses the pinned Scripture source and complete private bilingual shelf: 1,691 index keys, 1,675 paired texts, 366 days, 3,351 shelf assets; reproducible corpus digest `70add21add3dae09104b56f8108b4e762f2c9265a8f1169364fab9bc4da5898e`. Private archives and signing credentials are not committed.

Actual Gradle `:app:testDebugUnitTest :app:lintDebug` at stage 421: 289/289 tests, 78 suites, zero failures/skips; Lint zero errors, 43 warnings. Build SUCCESSFUL. Prior CI source-generation and Android test-environment regressions were resolved without removing assertions. Previous full browser job (run 52997344025) passed; stage 420/421 changes are JVM-test dependency and identical-value Android line-break constants.

This checkpoint triggers the explicitly requested isolated device checks. Public CI uses only a 42-pair sample; it is not the complete personal APK. Full personal build and signing/verification are local. No stable release, AAB, main branch or Pages deployment.
