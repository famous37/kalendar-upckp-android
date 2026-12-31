# Stage 387 — Stability, bilingual feast links and offline corpus

## Confirmed defects and fixes

- Life links for 29 February commemorations were absent when moved to 28 February in a common calendar year. Android and web now check the actual date first and only then the leap-day entries on the transferred day. Original IDs, dates and complete texts remain unchanged.
- Eight fixed great feasts lost the Ukrainian life link because printed uppercase headings did not match the bilingual index. CalendarData now uses the same canonical heading already used in the web engine. All eight targets were verified in both language dictionaries: Theophany, Meeting, Transfiguration, Dormition, Nativity of the Theotokos, Exaltation, Entry and Nativity of Christ.
- Malformed or outdated Android preferences (integer, boolean, dates, themes, favorites) no longer cause the audited startup/display paths to throw; invalid dates are rejected. Clock rollover saves the visible reading position before updating. Invalid or unavailable life links show truthful feedback.
- Expanded offline pack verification includes the bundled lives and all indexed private bilingual files, not only the index. It distinguishes the public sample from the private complete pack.

## Verification

- Rebuilt the private bilingual editorial data (not an APK): 1675 pairs, 1691 keys, 366 dates; exact unchanged corpus SHA-256 `70add21add3dae09104b56f8108b4e762f2c9265a8f1169364fab9bc4da5898e`.
- 56 ancillary JUnit tests passed using the real source and a JVM file-IO adapter; 5478 exact daily bilingual link sets matched (2026–2030 across all styles), including 120 restored festal links. Standalone runner: `bash audit/run-calendar-ancillary-audit.sh`.
- JS synaxarion test: 10956 dated links and omissions verified across both languages and three styles.
- Integrated Android source check: 212 Java compilation units parsed at Java 17; 96 XML files, 353 resource references and 118 bilingual resource keys; 17 isolated preference/date scenarios and 108 life-link cases. Existing private pack had 3351 indexed ZIP entries checked, public sample 85. The JVM and XML tests do not substitute for actual installed Android instrumentation.
- No APK, AAB, CI, public website update or publication performed. Final browser runtime testing and any resulting corrections follow.
