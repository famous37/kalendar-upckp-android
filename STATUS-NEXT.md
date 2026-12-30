# Календар УПЦ КП · 30 грудня 2026
## Android and browser · 30 December 2026

**Робоча гілка, без нового APK.** Вихідний код обох версій збережено в `dev/calendar-next`. Перевірки засвідчують поведінку програми в описаних випадках. Вони не засвідчують повноти богослужбових книг. Стабільний випуск і публічний сайт без змін.

**Development branch, no new APK.** This review supersedes the [alpha.2 inventory](AUDIT-4.3.0-alpha.2.md) for current development. Earlier emulator evidence and package checksums apply only to alpha.2. No production deployment.

[Код етапу 72 · Stage 72 source](https://github.com/famous37/kalendar-upckp-android/commit/c2c3f4aa6fdb09f8dd350fb01c2e99ebc1f2ef58) · [Перевірки · Actions](https://github.com/famous37/kalendar-upckp-android/actions/runs/52705377809) · [Як відновити · Recovery](RESTORE.md) · [Хід роботи · Progress](CONTINUE.md)

## Відновлення · Recovery

Останню копію розпаковано в новій теці. З усіх 883 файлів відновлено дерево Git. Ідентифікатор збігся з GitHub. Номер 4.3.0-alpha.3 (43003) зарезервовано в коді. APK для цієї версії ще немає.

The Git tree rebuilt from 883 files matched the source commit. The portable archive contains source code only. The repository retains the history once the seven-day workflow artifact expires. Rebuilding requires the external dependencies described in [RESTORE.md](RESTORE.md). Never include personal records in a source archive.

| Перевірка · Check | Значення · Value |
|---|---|
| Commit | `c2c3f4aa6fdb09f8dd350fb01c2e99ebc1f2ef58` |
| Git tree | `7b8f8e45d4f9b5f827da101b2807c0d8fc1eb192` |
| SHA-256 · c2c3f4aa6fdb source ZIP inside the artifact | `43124b6380762a3914617c0a1f6c04bca428df4e5388183be5b1f992aa9b9833` |

## 24 пункти · Current scope

| № | Українською | English |
|---|---|---|
| 1 | Писання. Усі 901 покликання мають перехід до глав. Відмінності нумерації та окремого перекладу показано явно. | Scripture. All 901 references link to chapters. See edition breakdown below. |
| 2 | Додано [дев’ять пар тропарів і кондаків](audit/APOSTLE_HYMNS.md) до апостольських пам’ятей. Сім замінюють загальний текст, дві заповнюють прогалини. Доступні сім українських покажчиків богослужбових книг. | Nine pairs of reading translations and six English service book indexes. Complete canons, stichera, antiphons and prokeimena still require editorial review. |
| 3 | Для священника, дяка й реґента є шість режимів добору, чотири розміри тексту та відновлення місця. Повного наголошеного служебника немає. | Three roles, six service filters, four text sizes and resume. A complete accentuated service book is outstanding. |
| 4 | «Чому саме так?» пояснює ранґ, збіг і варіянти перенесення. Місцева дата храмового свята не визначає автоматично уставу. Частина Маркових глав потребує звірення. | Rank and transfer explanations, candidate Mark chapters and a local parish date. Some combinations remain unresolved. |
| 5 | За ввімкненого вечірнього перегляду й першого розділу «До богослужіння» читання перемикаються автоматично. | Evening preview switches the readings when service preparation is first. The civil date is retained. |
| 6 | Синаксар. 47 житій, 80 прив’язок до дат, 21 перевірений образ і 93 покликання на джерела. Із кожної дати можна відкрити службу й додати іменини. | 47 lives, 80 commemorations, 21 reviewed depictions and 93 source links. Full lives and proper hymns for every saint remain incomplete. |
| 7 | Тлумачення є для 171 українського та 536 англійських покликань. Звірено [23 прив’язки у 17 уривках Єроніма](audit/JEROME-BOUNDARIES.md). Збережено початкові заголовки. | 14 links cross verse divisions, nine concern a broader context. All 1,397 English links remain available. Not every reference has a commentary. |
| 8 | Галерея. 221 образ, порівняння двох, 169 датувань за століттям. Для 52 збережено каталогове датування. Є керування з клавіятури та позначення масштабу. | Keyboard zoom and panning. 28 unavailable catalogue keys remain excluded, including the prohibited July KP-215 crop. Undocumented schools and inscriptions remain unspecified. |
| 9 | 30 історичних подій. Із них 16 пов’язані з житіями та 14 мають окремі записи. Кожна історична дата зберігає свій стиль. | 30 historical events. Their anniversaries use the source calendar independently of the selected style. The timeline is a selection. |
| 10 | Пом’яник. Додано поминальні суботи до нагадувань. Паперовий друк записок не перевіряли. | Prayer lists and memorial Saturday alerts. Physical printing remains untested. |
| 11 | Іменини можна додати з житія на одну з дат пам’яті. Ім’я людини й привітання вводять за власним вибором. | Choose a specific saint and commemoration, then enter a personal name. No automatic assignment by occupation or need. |
| 12 | Пости. Відлік днів і приховування відомостей про їжу. Парафіяльні послаблення й особисті приписи автоматично не визначаються. | Fasting countdown and dietary visibility. Individual dispensations are outside the rules supplied by the sources. |
| 13 | Вісім категорій для вибору нагадувань у файлі ICS. Доставлення системних сповіщень треба перевірити на телефоні. | Eight optional ICS categories. Real device alarm delivery still needs a test. |
| 14 | У річному огляді позначено поминальні суботи та суцільні седмиці. | Annual view marks memorial Saturdays and fast-free periods. |
| 15 | Доступні три стилі. За григоріянською пасхалією немає звіреного повного уставу. | Three calendar styles. Gregorian Paschalion coverage remains restricted. |
| 16 | Пошук за іменем, ликом і роками життя охоплює наявні житія. | Category and lifetime filters apply to indexed lives only. |
| 17 | Для десяти віджетів Android розділено параметри розміру за версіями системи. Назва для встановлення вебверсії залежить від мови. | Ten widget definitions, including seven additional widgets. English and Ukrainian web manifests share one app ID. Launcher behaviour still needs a device test. |
| 18 | Богослужбовий вигляд відкриває читання й устав на головній сторінці. | Inline liturgical view uses the same material as the service reader. |
| 19 | Парафіяльні A4, A5, A6. Тиждень, місяць, Великий піст і Страсна седмиця. QR-коди за бажанням. | A4, A5 and A6 bulletins for four periods with optional QR links. Physical printer checks pending. |
| 20 | Листівки у чотирьох форматах. Додатково доступні тропар із добірки, цитата із зазначеним джерелом або особисте привітання. | Four image sizes with an available troparion, a user-supplied quote and citation or an optional personal message. |
| 21 | Браузер дає оновлювати й вилучати додаткові пакети. Android перевіряє цілість вбудованих файлів. Для окремого вилучення потрібна інша схема постачання. | Browser packs are individually managed. Android checks bundled files. It cannot uninstall individual assets inside the APK. |
| 22 | Вибіркове відновлення JSON v1 і v2. Для приватних даних Android задано окремі заборони автоматичного копіювання й перенесення. Ручна копія не зашифрована. | Manual backup supports both versions. Keep the file private. Android backup rules verified in source, physical device transfer untested. |
| 23 | Великі свята, початки постів, поминальні суботи, Євангеліє, храмове свято, вибране, іменини та дні пам’яті. Приватні дати щоразу треба вибирати окремо. | Export eight categories without private names. Re-import and alarm behaviour depend on the receiving calendar. |
| 24 | Спільний рушій Android і браузера. Для цієї редакції перевірено компіляцію коду й тестів Android. Запуск на пристрої відкладено до тестової збірки. | Shared Java and TeaVM calculations. Device tests compiled. Execution and packaged-file parity remain pending for the next APK. |

## Писання · Scripture

| Покриття · Coverage | Українська | English |
|---|---:|---:|
| Вихідні покликання · Inventory | 901 | 901 |
| Точні номери в основному виданні · Exact source labels | 900 | 887 |
| Інша нумерація в тому самому виданні · Same edition, alternate labels | 1 | 2 |
| Окремий переклад за вибором · Separate translation on request | 0 | 12 |

Первісне покликання залишається видимим. Для славослов’я в Рим. 16:25–27 наведено нумерацію Рим. 14:24–26. Для англійського Йоіл 3:12–21 показано 4:12–21. За відсутности потрібних номерів у головному виданні повні глави можна читати офлайн. Окремий переклад не змінює покажчика тлумачень.

The [source checks](tools/build-calendar-readings.py) keep four things distinct — lectionary citation, printed verse labels, whole chapters for context and an explicitly selected comparison edition. [Young’s Literal Translation, 1898](tools/data/README.md) supplies 233 separately checked verse labels in twelve complete passages. Its English text is never interleaved with the main translation. The comparison is not a ruling on the liturgical reading.

## Перевірки · Evidence

- [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/52705377809/job/163114453342) · 185/185 модульних тестів. Lint · 0 помилок, 12 попереджень. Перевірено 124 пари ресурсів двома мовами й позначення параметрів. Android tests compiled. No APK packaging, installation or device tests in this run.
- [Web](https://github.com/famous37/kalendar-upckp-android/actions/runs/52705377809/job/163114454012) · Chromium, Firefox, WebKit. Перемикання мов, навігація, друк, адаптивна верстка. Chromium also verified offline reload and the English installation manifest.
- [Виміри · Machine-readable evidence](audit/NEXT-COVERAGE.json) · [Вебверсія етапу 71](https://github.com/famous37/kalendar-upckp-android/actions/runs/52704820214). Перевірено 10 956 поєднань дати, стилю й мови за 2026–2030 роки. На етапі 72 вихідні файли вебверсії не змінилися. For each language, 12,636 rows have recognised references. Exact labels resolve 12,626 Ukrainian and 12,496 English rows. Alternate numbering raises these counts to 12,636 and 12,516. Including separate comparison passages, all 12,636 rows per language have an available source. This does not establish liturgical completeness.
- 39 420 поєднань ролей і фільтрів за 2027 рік. У 2 034 з них окрема вибірка порожня. Загальний огляд дня має записи в усіх 2 190 поєднаннях мови, стилю та дати. Role-specific ordering retains all available sections. A special office may be empty even where the whole day has content.
- 2 400 перевірок іменин, 180 перевірок історичних дат. У браузері перевірено обидві дати Василія Великого з поверненням до відкритого житія. [Compiled engine check](tools/audit-commemorations.mjs) includes 180 checks on nine pairs of hymns and 90 checks of the Gregorian restrictions. The years tested are 2027, 2099, 2100, 2799 and 2800.
- 96 PDF у Chromium, 438 сторінок, 2 016 зчитаних QR-кодів. Перевірено дати, стиль, межі, цілість рядків, підпис і відсутність приватних імен. Four content lengths, two languages, three page formats and four periods. All QR payloads decoded locally. Handling by the production website after scanning was not tested.
- Перевірено копію й відновлення, експорт 22 подій без імен, PNG 3840 × 2160, зміну дня на межі року та збереження відкритої дати. Separate Chromium checks used 390 and 320 px screens. Android and web preparation produced the same 997-file digest in the final validation run. Comparing installed Android assets requires a future APK.
- [Богослужбові книги УПЦ КП](https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/) · [English service books](https://www.st-sergius.org/) · [Service texts, Orthodox Church in America](https://www.oca.org/liturgics/service-texts). Посилання відкриваються лише за вибором читача. Verified the online book menus in all three roles and on the preparation page at 390 and 320 px. Opening a menu made no requests to external publishers. Book indexes do not resolve missing local orders.

## До тестового APK · Before the next test APK

1. Звірити потрібні уставні призначення, піснеспіви та наголоси з конкретним виданням для парафій УПЦ КП. Публічні покажчики книг не дають повного розкладу для трьох календарних стилів. Confirm the ecclesiastical edition, text reuse permissions, calendar styles and transfer rules. Do not automatically apply Julian combinations to Gregorian Pascha.
2. Для решти житій, проповідей і тлумачень потрібні тексти й точні атрибуції обома мовами. Зберегти виключення образів. Continue bilingual source review and keep the artwork exclusion list.
3. Розглянути [решту попереджень Android Lint](audit/ANDROID-NEXT.md) і постачання додаткових файлів. Звірити підпис до спроби оновити попередню тестову інсталяцію. Перед перенесенням даних зберегти особисту копію. Verify signing compatibility and migration before installing over a test build. Keep the stable version separate.
4. Коли зміст узгоджено, провести окремий тест зі збиранням APK, звіренням файлів і запуском на емуляторі. Далі перевірити сповіщення, віджети, перезапуск, TalkBack, друк та імпорт календарів на фізичному телефоні. Real Android launcher, accessibility, alarm, printing and external calendar checks require the next device build.
