# Android functional audit — personal 4.2.3

## 17.12.2026 • NOT READY • 3df3a10f9247b7caa726e33f390b9364743d226d

[Єдиний актуальний звіт і перелік блокерів](PERSONAL-4.2.3-FINAL-RELEASE-READINESS.md). Тільки test/personal-4.2.2, без merge, релізного APK/AAB і публікації. Останній підтверджений попередній Android 35 d241d08: 129/0/0 JVM, 61/0/1 Android, lint 0 помилок і 48 попереджень. Після виправлення панелі малого екрана, нерухомих пам’ятей та перевірки офлайн-стану звірити [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141453), [версії ОС](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141416) та [PDF](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141366) із SHA коду. Календар [успішний](https://github.com/famous37/kalendar-upckp-android/actions/runs/50009141501); 57/58 архівних груп, 247/249 екранних сюжетів, 35/35 друкованих репродукцій залишені без заміни. Ручне тестування і підписана міграція не закриті.

## Попередні контрольні точки (історія, не статус останнього SHA)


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

## 2026-12-17 — Reminder delivery and midnight calculations
- Supersedes the earlier pending reminder status. [Android 35 run 49983680543](https://github.com/famous37/kalendar-upckp-android/actions/runs/49983680543) at 604f572 passed debug lint, unit tests, artwork checks and emulator instrumentation. 55 passed, zero failed. Only CalendarPrintExportTest.exportApprovedAnnualPrintSuite skipped (separate PDF workflow).
- A manually triggered broadcast posted notification 673 with content, channel and tap intent on the emulator. Disabled reminders suppressed posting. No claim about scheduled delivery latency under Doze or physical-device visibility.
- Receiver and settings now share validated reminder values. Invalid minutes fall back to 08:00. Strings containing valid minutes are supported. Only a boolean true opts in.
- Verified the shared midnight calculation and civil day boundary for Berlin's 23/25-hour days. Launcher rendering and real alarm delivery across midnight remain open for all three widget sizes.
- Personal CI retries transient dependency failures using the existing Google Maven Central mirror. No release packaging or publication.
- Next checks include actual launcher refresh, airplane mode, physical-device delivery and upgrade testing.

## 2026-12-17 — Offline Android 35
[Run 49984719053](https://github.com/famous37/kalendar-upckp-android/actions/runs/49984719053) on 20924081d76484fb11aab01b79590bf69eae1573 succeeded. Of 57 instrumentation tests, 56 passed and only the separate annual PDF export skipped. The disposable emulator entered airplane mode with Wi-Fi and mobile data disabled before instrumentation. OfflineCalendarTest confirmed airplane mode and a null active network before and after checking 18 day headings (2027-01-07, 2028-02-29, 2028-12-31 across three styles and Ukrainian/English) and decoding downsampled WebP images for every entry returned by Artwork.catalogue. This checks availability, not textual accuracy or full-resolution quality. Network restoration, real launcher rollover, Doze delivery and signed in-place upgrades remain unverified.

## 2026-12-17 — Bound widgets and scheduled idle delivery
- [Run 49985711865](https://github.com/famous37/kalendar-upckp-android/actions/runs/49985711865) at 6fb86f7 bound all three providers to Android AppWidgetHost and read widget_date from each host view before and after switching the app process from GMT-12 to GMT+12 and sending the rollover broadcast. All three rendered the next date. Actual launcher timing across a natural midnight remains unmeasured.
- [Run 49986640108](https://github.com/famous37/kalendar-upckp-android/actions/runs/49986640108) at 0fef5e13 passed offline on API 35. IdleReminderTest scheduled through DailyReminder.schedule with no manual fire broadcast. Android registered notification 673 on church_day during forced deep idle, at or after the target minute within the 180-second test window. This does not establish exact timing, repeated idle delivery or physical-device behavior.
- Zero failures. Only annual PDF export skipped. Runner progress counted 60/59, so use individual outcomes. No changes to production permissions or release packaging. Remaining checks include signed upgrade, physical launcher and notification behavior, performance and Play readiness.
