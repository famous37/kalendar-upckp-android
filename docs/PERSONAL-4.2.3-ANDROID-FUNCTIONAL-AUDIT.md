# Android functional audit — personal 4.2.3

**Поточний етап:** [Відшліфовано Android-інтерфейс і перевірено в Android-емуляторі](PERSONAL-4.2.3-NATIVE-UI-POLISH.md) (код [`e0fc4d6`](https://github.com/famous37/kalendar-upckp-android/commit/e0fc4d6678417aad038ec1b067b63e2f223b2fcc)). Код готовий до нової окремої тестової збірки на Pixel після дозволу; пакет цього етапу для передавання не створювався. [Раніше переданий Pixel APK](PERSONAL-4.2.3-PIXEL-POLISHED-HANDOFF.md) не містить цього оновлення. Офіційний реліз **NOT READY**.

## Попередня контрольна точка 17.12.2026 • NOT READY • [2c8da28](https://github.com/famous37/kalendar-upckp-android/commit/2c8da280fd927e0199a0c929ef290f3129618f71)

[Єдиний актуальний звіт і ручні перевірки](PERSONAL-4.2.3-FINAL-RELEASE-READINESS.md) · [Лічильники і SHA-256](../audit/personal-runtime-evidence-2026-12-17.json) · [Звірка джерел](../audit/personal-source-followup-2026-12-17.json)

- Тільки `test/personal-4.2.2`. HEAD коду та тестів: [2c8da280fd927e0199a0c929ef290f3129618f71](https://github.com/famous37/kalendar-upckp-android/commit/2c8da280fd927e0199a0c929ef290f3129618f71). Звіт є окремим комітом документації. Перед відновленням перевірити гілку і нові запуски.
- [Календар](https://github.com/famous37/kalendar-upckp-android/actions/runs/50020754671) 64/0/0, [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/50020754605) JVM 130/0/0; Android 68/0/1 за 137,60 с; lint 0 помилок і 48 попереджень, артефакт 17100457515, [сумісність](https://github.com/famous37/kalendar-upckp-android/actions/runs/50020754629) API 24: 26/0/0 після одного повтору; API 30 і 36: по 30/0/0 (26 основних + 2 малий екран + 2 планшет). API 37 не запускався, [річний PDF](https://github.com/famous37/kalendar-upckp-android/actions/runs/50020754578) Android 1/0/0; PDF 5/5, друковані образи 35/35, 365/365 дат; артефакт 17100017594.
- [Звірка 27 дат UA/EN](../audit/personal-bilingual-fixed-review-2026-12-17.json): 25 без пропусків, інше групування; різдвяна примітка в обох мовах, англійський Собор 12 апостолів без повтору, дві текстові правки за УПЦ КП. Оригінальні джерела та іконографія без змін.
- Попередній 9f99db5: [Календар](https://github.com/famous37/kalendar-upckp-android/actions/runs/50017555568) 64/0/0, [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/50017555553) JVM 130/0/0; Android 66/0/1 за 150,239 с; lint 0 помилок і 48 попереджень, артефакт 17099576079. Річний експорт виокремлено в [окремий прогін](https://github.com/famous37/kalendar-upckp-android/actions/runs/50017555473): Android 1/0/0; PDF 5/5, друковані образи 35/35; 365/365 дат з днями тижня, артефакт 17098651522.
- [Чотири виправлення за Тріоддю УПЦ КП](../audit/personal-triodion-2026-12-17.json): Перший час Великого четверга, Дев’ятий час та вечірня Великої п’ятниці, вечірня Великої суботи. Спільне джерело текстів для екрана і друку A5.
- [Попередня матриця](https://github.com/famous37/kalendar-upckp-android/actions/runs/50011746555): API 24 — 25/0/0, API 30 і 36 — по 29/0/0. Не екстраполювати на всі ОС. [API 37.0](https://github.com/famous37/kalendar-upckp-android/actions/runs/50012834937) і [37.2 QPR](https://github.com/famous37/kalendar-upckp-android/actions/runs/50013561497) — помилка системного середовища до встановлення; на 37.2 перевірено тільки розмір сторінки пам’яті 16 КіБ. Не повторювати автоматично; `workflow_dispatch(android17=true)` лише для цілеспрямованої проби після оновлення середовища.
- [Дві історичні лютневі репродукції](../audit/personal-february-screen-plates-2026-12-17.json) довели каталог до **249/249**. [c95259c](https://github.com/famous37/kalendar-upckp-android/actions/runs/50016010561): усі декодовано offline на Android 35, візуально перевірено обидва нові повноекранні знімки. Для світлого Різдва перший кадр був порожній, на другому у тих самих межах ікону вже видно (71/132). Збережено перевірку пікселів, а не саму перевірку наявності Drawable.
- Закрито 57/58 архівних груп. Не закрито Євр. 318 для свт. Феодосія, решту уставних і джерельних питань, повну звірку UA/EN та прав. Не змінювати затверджені 35 друкованих образів та 5 форматів.
- Наступне: Android 17 на стабільному пристрої, справжній лаунчер і природна північ, перезапуск, 2–3 доби сповіщень і батареї, TalkBack, експорт і пробний друк, виробнича міграція під оригінальним підписом — лише коли буде окремий дозвіл і підписаний файл. **Не будувати release, не змінювати main, не виконувати merge та не публікувати.**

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
