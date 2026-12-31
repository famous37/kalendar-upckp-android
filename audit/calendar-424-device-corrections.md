# Stage 424 — corrections identified by the Android device check

The user authorised the corrected test edition after the first alpha.12 handoff. Version `4.3.0-alpha.13` / 43013 retains the same personal test application ID and dedicated test signer; the stable release is untouched.

Actual run 52999713529 completed the browser job, packaged the control APK and ran the first 35 device tests with eight failures. Comparison with current data, UI hierarchy and exact earlier source decisions identified two actual app issues:

1. Leap-day fixed saint aliases were also present in the movable alias index. On church February 28 of a leap year, a lookup could incorrectly fall through to one of those aliases. Native and browser now guard the exact February 29 aliases while retaining common-year transfer and direct fixed-date priority. Verified 90 actual native lookup assertions and 108 actual browser-engine/lookup assertions across all 3 styles, 2 languages, common and leap dates.
2. Offline native Psalter repeated the same canonical psalm number as both the heading and online action. The action now has a distinct localized label with the same psalm number (matching the web); the canonical heading, source link and verse text remain unchanged.

The remaining outdated device assertions were made precise: exact Christmas wording rather than old all-caps; Gregory title and chronology by known full or sample shelf edition; exact Matthias heading and period; actual expanded Holy Saturday rubrics and source readings; exact Finnish ordinary Psalter guidance rather than earlier no-schedule wording. The distinct heading list, leap-year absence and exact dates/source assertions are retained (not weakened).

The device script now collects all 10 independent suites (106 expected tests), records failures including missing evidence and exact count violations, and exits nonzero if any required suite fails; failure of one suite no longer suppresses the rest. Mocked success and intentionally failed/timeout/wrong-count/missing-artifact behavior verified. Real device retest still pending at this checkpoint.

No private content changed. Full 1,675-pair personal shelf remains separately packaged; public CI control still contains only its 42-pair sample. No stable or public release.
