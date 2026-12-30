# Android · Перевірка етапу 175 / Stage 175 verification

[Звіт Android / Android job](https://github.com/famous37/kalendar-upckp-android/actions/runs/52741981165/job/163237210994) · 212/212 · Android Lint 0 errors, 6 warnings.

Перевірено код і компіляцію тестів для пристрою. Тестового пакета не створено. Попередження залишено видимими. Перед випуском кожну групу можна перевірити окремо.

Unit tests ran and instrumentation tests compiled. The device suite was not executed. Each row lists a remaining check.

| Lint | Кількість / Count | Що перевірити / What to verify |
|---|---:|---|
| UnusedAttribute | 2 | Повернення й вибір мови на старих Android. Check the pre-33 back handler and in-app language selection alongside the newer manifest settings. |
| GradleDependency | 1 | Перевірити сумісність новішої бібліотеки WorkManager із проєктом. Test reminders, rescheduling and older Android versions before upgrading. |
| UnusedTranslation | 1 | Для системної російської мови ярлики українські. Validate the launcher fallback and the two choices in the language picker. |
| ViewConstructor | 2 | CalendarToggle і DayList створюються в коді. Review custom constructors before introducing XML inflation. |

У класі ReaderSelectionsTest є одинадцять сценаріїв. Для середи третього гласу перевіряється перехід з повечір’я на обидва канони утрені й зміна прикінцевих молитов. Додано спільне читання обох канонів за піснями й перевірку цивільного вечора в другому гласі. Перевіряються зміна гласу й дня служби, повернення до списку, вечір напередодні, суботні хвалітні, ірмос восьмого гласу, пошкоджений Октоїх, добірки псалмів, граничні номери та пошук апостолів. Ці тести скомпільовано. Запуск на пристрої ще попереду.

ReaderSelectionsTest is included in the explicit device suite. Android compilation and unit results do not demonstrate touch handling, TalkBack operation, or successful execution on an emulator. Check the keyboard on narrow screens and repeat with a large system font.

[На етапі 101](https://github.com/famous37/kalendar-upckp-android/actions/runs/52716339577/job/163150821233) було 204 модульні тести та 11 попереджень. У поточному звіті немає трьох попереджень про вкладені контейнери, одного про ресурс назви й одного про монохромний шар піктограми. Оновлення віджетів і відновлення їхніх номерів треба окремо перевірити в системній оболонці.

## Перенесення даних · Data migration

Особистий пом’яник зберігається на пристрої. До зміни інсталяції треба перевірити ручну копію JSON. Вона не зашифрована. Копія вихідного коду не містить приватних записів користувача.

The reserved test version is 4.3.0-alpha.3 (43003). Before an update, compare the actual signing certificate with the installed test app. Do not remove the existing app or clear its data to resolve an incompatible signature. Confirm export, restore and conflict handling in a separate test profile. The stable 4.2.4 application ID and version remain unchanged.

## Додаткова перевірка віджетів та ярликів · Launcher follow-up

У трьох віджетах Android 7 картка з тлом і ділянкою натискання тепер займає всю надану площу. Збережено відступи, шрифти, розміри зображень і дочірні елементи. Для Android 8 і новіших у [визначенні адаптивної піктограми](https://developer.android.com/develop/ui/views/launch/icon_design_adaptive) є окремий монохромний шар. Кольорові шари й піктограма Android 7 залишилися без змін.

`tools/test-calendar-launchers.py` checks all six widget layouts and all three icon variants. Two device tests in `NextCalendarTest` exercise the two labels in four locale configurations, icon inflation and `RemoteViews` measurement. They complement the separate `WidgetHostRolloverTest` for real host updates. The default device workflow uses API 35. Android 7 and 8 need separate runs.

- Two API 33 manifest attributes stay enabled. Older devices retain `MainActivity.onBackPressed()` and in-app language selection. Android 13 system app-language changes still need a check against manual choices.
- The Russian resource directory contains only Ukrainian launcher and widget labels. Keeping the two offered interface languages and the stable label for the production build is deliberate.
- WorkManager remains at 2.10.1 pending compatibility testing. Both custom views require runtime data. Keep their existing constructors until a real XML use case is tested. No warnings were suppressed.

### Перенесення параметрів віджетів · Widget remapping

Під час відновлення два віджети можуть обмінятися номерами. Попередній запис параметрів по одному міг затерти значення другого віджета. Тепер програма зчитує оформлення й перемикачі з однієї копії параметрів і записує зміни разом. Якщо списки номерів неповні, містять дублікати або недійсні номери, збережені значення не змінюються.

Five tests in `WidgetRestoreTest` cover swaps, overlapping IDs, regular widgets, invalid batches and damaged values. An isolated Java check also exercised all 720 permutations of six IDs with all 64 combinations of panel flags. A real launcher restore remains a device check.
