# Personal test branch

Based on v4.2.2 (26f84817144eb6d622da700704203f18234cb34d). No release or Pages deployment from this branch.

Build locally: `gradle -PpersonalTest :app:assembleDebug`. The separate package `com.shlemko.upckpcalendar.beta.personaltest` does not replace the stable installation; the build uses Play-style update restrictions. Debug signing only. Do not submit this debug APK to Google Play.

The release workflow is not enabled on this branch. CI runs lint, unit tests, debug assembly and Android 35 instrumentation tests. The personal launcher label identifies the separate installation. Play-style builds clear legacy GitHub update state and notifications. APK upload is restricted to private repositories, because the current repository is public. No private APK is published here.

All 18 article references are retained; 15 target pages opened in the external review of 2026-12-16. GOARCH (two URLs) and Armenian Prelacy could not be opened by the review tool; this is not proof of a policy violation. The Coptic calendar landing page has changing year-specific content; its bibliographic description no longer asserts a fixed year. Recheck all live destinations before production submission.

Google Play metadata must separately use a compliant app support page and privacy policy. Do not link to direct APK downloads in the store listing. This branch does not modify Play Console or certify review approval.

## 4.2.3-personal
Three additional historical works pinned to reviewed Commons file revisions. Build requires all 60 images. Image viewer shows progress and handles invalid individual icon records. No publication.

## Expanded iconography
70 artwork entries targeted, including additional images for Circumcision, Beheading, Great Thursday and Saturday, Thomas Sunday, Myrrhbearers, Akathist, Olga, Barbara and John of Damascus. Great feast coverage is tested across all three calendar styles for 2026–2035, including date collisions. More saints remain to be sourced; not every saint in the menologion has an image. New source records include explicit licenses and original-file checks. No publication.

## Editorial pause
Automatic personal builds are disabled; only a manually confirmed build is permitted. See ICONOGRAPHY_ROADMAP.md.
