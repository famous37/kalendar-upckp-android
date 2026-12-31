# Stage 425 — alpha.13 local build gates

Exact source: stage 424 `dcd2839e3c8ae0e709904c9df1d7b61c979a7db9`.

Full private local Gradle build: 289/289 unit tests (78 suites), lint 0 errors / 43 warnings, Android instrumentation Java compilation successful, `:app:assembleDebug` successful. The complete offline shelf remains 1,675 bilingual lives, 1,691 references, 366 dates, and 1,037 shared assets, verified byte-for-byte. ZIP integrity/alignment and local debug signature verified. Version code43013, application `com.shlemko.upckpcalendar.beta.personaltest`, no INTERNET permission.

This audit-only commit triggers the user-authorised full emulator checks. The corrected personal APK will be signed separately with the same dedicated test certificate as the alpha.12 handoff after the device checks. No private archive or credentials in public artifacts. The CI artifact checks app code on a 42-pair sample; the full private personal APK is separately verified and delivered. No stable release.
