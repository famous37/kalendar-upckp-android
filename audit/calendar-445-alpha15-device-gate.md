# Alpha.15 candidate — local verification and device gate

User explicitly approved a test APK after the print toolbar/menu is complete. Source checkpoint 64c0728be1aacf62c5316f87b78373a73f282a8a (stage 444); all build inputs verified against 1,803 Git tree blobs. This checkpoint only contains audit data and starts the device validation.

- Prayerbook toolbar uses a single unified printer icon, accessible touch target and drag suppression, all catalogue/category/rule/prayer views, no duplicate body action. Existing menu offers four language/script modes, A5/A4, complete book/rule/selected prayer; no auto-export. Responsive title/control reflow; back and state retained.
- Full Chromium and focused six viewport checks passed, including actual offline header PDF, exact previous approved rendering and attribution, delayed-load race, navigation and existing calendar print regression.
- Actual local full personal-test build succeeded: 87 suites, 322/322 module tests, 0 failures/errors/skips; lint 0 errors/43 warnings; Android instrumented Java source compile passed.
- Raw full 4.3.0-alpha.15 code 43015 contains 1,675 bilingual lives, 1,691 reference keys, complete 366 days and 1,041 exact shared resources. Raw candidate SHA256 1be5ffb1a3d08a074dd386d40ec5182bfbca8b0b0b2e73906e0778db5a5e1b36, 105490293 bytes. Previous signed user APKs unchanged.
- This GitHub device workflow deliberately packages only the public **CONTROL-SAMPLE-42-LIVES**, not the owner's full corpus. Expected device tests: 111, airplane mode. Full artifact must be delivered privately only after validation and dedicated compatible personal-test signing. No stable/AAB/Pages release.
