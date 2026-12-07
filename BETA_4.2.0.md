# 4.2.0-beta.1 — closed testing

Base: v4.1.1 (3002869af0eca9c4c9f4fd655169a23173f9efe6). Application ID and signing certificate unchanged. Version code 42001.

- Settings: calendar comparison (civil-year dates for three existing Byzantine calendar models) and the bilingual calendar article.
- Article: five sections, responsive tables, contents, all eighteen references from Vasyl Shlemko's 30 November 2026 survey. English translation prepared for beta; external sources open in the browser. Both language assets are bundled offline.
- Comparison: twenty-three events, including St Nicholas. Opening a civil date preserves the selected calendar profile. Local jurisdictional and Oriental liturgical differences remain informational, not executable calendar models.
- Standalone article HTML in docs; live web edition not deployed from beta. Original PDF not bundled in this iteration.
- Signed APK/AAB are CI artifacts only. Do not create a public GitHub release or change the stable tag. Public repository means source branch and GitHub Actions visibility are public; Google Play closed testing requires uploading the signed AAB to the closed track.
- Test: calendar comparison regression for 2027; existing lint, unit and emulator matrix remain enabled.
