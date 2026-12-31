# Stage 423 — personal alpha.12 APK handoff

The user authorised a separate **test** build, not a stable or public release. The full signed APK was delivered privately. No personal reading archive, private key, APK, or access link is stored in this repository.

- Version: `4.3.0-alpha.12` / 43012; application ID `com.shlemko.upckpcalendar.beta.personaltest`; min API 24, target API 36. Stable package is unchanged.
- Build source: `be09069335056b01b36d35bd7284f577ca1b2d9c` (stage 421); actual local Android Gradle compile, 289/289 JVM tests and lint 0 errors / 43 warnings. Stage 422 is an audit-only checkpoint running the isolated device checks.
- Full private shelf: 1,691 keys; 1,675 paired Ukrainian and English texts; 366 complete calendar dates; 3,351 exact shelf files, corpus digest `70add21add3dae09104b56f8108b4e762f2c9265a8f1169364fab9bc4da5898e`.
- Verified all 1,037 shared offline resources byte-for-byte against the generated APK input, digest `df89441f96e65f5f85eaab33988eee3cb4ff738378023a754519641e5d477e33`; both prayerbook data hashes exactly match stages 415/416. Re-signing left 4,989 non-signature archive members byte-identical. No INTERNET permission. Zip alignment, archive CRC, and APK signature verified.
- Final installed-package life mapping audit: 21,912 day views, 117,765 links, all 1,675 texts, 366 dates, 1,691 IDs, zero unlinked/unseen.
- APK size: **105,815,026 bytes**. SHA-256: `4a7d5077acc809198ab1201c307accc78e6dc339d8dad26d69a847070852b3de`.
- Dedicated new test-only signing certificate SHA-256: `6fdcead32a694ffc89e9e3840109df1b03659bf467fcd4481b11f2f964ff7ba4`. Old personal test certificate differs. Back up the previous test installation before changing it; do not touch the stable package.
- Additional [actual emulator run](https://github.com/famous37/kalendar-upckp-android/actions/runs/52999713529) was still in progress at handoff; browser job succeeded. The complete private APK is not the public CI sample, which intentionally contains only 42 pairs.
