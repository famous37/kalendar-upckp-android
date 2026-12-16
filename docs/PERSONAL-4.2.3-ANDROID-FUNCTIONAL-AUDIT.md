# Android functional audit — personal 4.2.3

Static inspection only; no runtime PASS claims. Reviewed branch test/personal-4.2.2: manifest, DailyReminder, CalendarWidget, CompactCalendarWidget, LargeCalendarWidget, CalendarPreferences and personal-test workflow.

## Findings
- Manifest: INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, POST_NOTIFICATIONS; cleartext and backup disabled. Immutable explicit pending intents in widget and reminder.
- Reminder: inexact RTC_WAKEUP, permission/channel checks, boot/time/timezone/package-replaced rescheduling. DST gap risk: Calendar normalization followed by add(DAY_OF_MONTH,1) may retain normalized hour for next day. Recompute target wall time on next date; test gap, overlap, midnight, invalid saved minutes, denied/regranted permission. No exact alarm permission needed.
- Widgets: shared renderer, adaptive sizes, locale/style/theme and offline asset decode. DATE_CHANGED and CONFIGURATION_CHANGED manifest delivery cannot be assumed on modern Android; inspect periodic update configuration and test overnight rollover, boot, timezone, settings, resize and launcher restart. Consider a dedicated inexact rollover alarm if required. Exported receivers need input validation review.
- Preferences: system uk/ru -> Ukrainian, otherwise English; explicit language overrides; font size whitelist and accessibility scaling. Test persistence and migration.
- CI: personal-test workflow uses debug lint/unit/instrumentation and report upload; no release build. Push trigger currently restricted to workflow file, so ordinary source changes do not automatically run this audit. Review safe trigger expansion before production changes.

## Remaining gates
Runtime widget/reminder tests, airplane mode, timezone/DST, settings migration, external URL and WebView security, performance, current Play policy and physical-device testing. PDF baseline unchanged. Main and release APK/AAB must remain untouched. User-provided archive status 57/58 not independently verified here.

## Widget security and CI follow-up
- f825d65: personal debug QA now triggers on app source and test changes; no release package tasks added.
- 5cc7e7b: widget update and resize validate provider ownership; 8942779 adds four JVM tests.
- 3cfd25a: all three widget receivers are non-exported; system/launcher behavior requires instrumentation verification.
- All three widget XML providers already request 30-minute periodic updates. Midnight timing remains inexact; no exact-alarm permission introduced.
- Android QA 49918700212 was in progress at last inspection; no runtime PASS claimed. DailyReminder tests remain unverified. Main and release packages untouched.
