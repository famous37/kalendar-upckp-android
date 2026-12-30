# Android · Перевірка етапу 72 / Stage 72 verification

[Звіт Android / Android job](https://github.com/famous37/kalendar-upckp-android/actions/runs/52705377809/job/163114453342) · 185/185 · Android Lint 0 errors, 12 warnings.

Перевірено код і компіляцію тестів для пристрою. Тестового пакета не створено. Попередження залишено видимими. Перед випуском кожну групу можна перевірити окремо.

Unit tests ran and instrumentation tests compiled. The device suite was not executed. Each row lists a remaining check.

| Lint | Кількість / Count | Що перевірити / What to verify |
|---|---:|---|
| UnusedAttribute | 2 | Повернення й вибір мови на старих Android. Check the pre-33 back handler and in-app language selection alongside the newer manifest settings. |
| GradleDependency | 1 | Перевірити сумісність новішої бібліотеки WorkManager із проєктом. Test reminders, rescheduling and older Android versions before upgrading. |
| UnusedTranslation | 1 | Для системної російської мови ярлики українські. Validate the launcher fallback and the two choices in the language picker. |
| ObsoleteSdkInt | 1 | У MainActivity перевірити відступи та клавіятуру на Android 7–10. Check navigation and keyboard insets before changing the version condition. |
| UnusedResources | 1 | Назва стабільної версії потрібна в Gradle. Keep launcher_name for the production manifest placeholder even though the debug variant uses launcher_personal. |
| UselessParent | 3 | Перевірити вкладені контейнери трьох віджетів. Test resize, dark backgrounds and tap targets before changing RemoteViews. |
| MonochromeLauncherIcon | 1 | Окремий ресурс є в mipmap-anydpi-v33. Verify both the themed icon and the older v26 foreground on a launcher. |
| ViewConstructor | 2 | CalendarToggle і DayList створюються в коді. Review custom constructors before introducing XML inflation. |

## Перенесення даних · Data migration

Особистий пом’яник зберігається на пристрої. До зміни інсталяції треба перевірити ручну копію JSON. Вона не зашифрована. Копія вихідного коду не містить приватних записів користувача.

The reserved test version is 4.3.0-alpha.3 (43003). Before an update, compare the actual signing certificate with the installed test app. Do not remove the existing app or clear its data to resolve an incompatible signature. Confirm export, restore and conflict handling in a separate test profile. The stable 4.2.4 application ID and version remain unchanged.
