# Календар УПЦ КП · 30 грудня 2026

**Поточна тестова версія — [4.3.0-alpha.3](TESTING-ALPHA3.md).** Етап 192 перевірено на Android та у браузері. Збережено Апостол і Євангеліє. Розгорнуті служби й Октоїх вилучено. Публічну версію не змінено.

## Зміна плану від етапу 188

Зберігаємо щоденні читання Апостола та Євангелія з повним текстом. З пунктів 2 і 3 вилучено офлайн-Октоїх, розгорнуті служби, вибір ролей і подальше укладання піснеспівів. Для пунктів 5, 6, 18 і 21 зберігаємо вечірній перегляд, навігацію за датами, окремий Псалтир та перевірку решти офлайн-файлів. Нижче наведено історичний огляд етапу 175. Перелік богослужбових книг у ньому не є переліком завдань для нового випуску.

## Історичний огляд етапу 175 · Archived review

**Робоча гілка, без нового APK.** Вихідний код обох версій збережено в `dev/calendar-next`. Перевірки засвідчують поведінку програми в описаних випадках. Вони не засвідчують повноти богослужбових книг. Стабільний випуск і публічний сайт без змін. Показники нижче зафіксовано на етапі 175. Подальші зміни наведено в [журналі](CONTINUE.md).

**Development branch, no new APK.** This review supersedes the [alpha.2 inventory](AUDIT-4.3.0-alpha.2.md) for current development. Earlier emulator evidence and package checksums apply only to alpha.2. No production deployment. This snapshot covers stage 175. Later changes are recorded in [the progress log](CONTINUE.md).

[Код етапу 175 · Stage 175 source](https://github.com/famous37/kalendar-upckp-android/commit/dc777358b948af73403ef6c422a49b9aae5901ec) · [Перевірки · Actions](https://github.com/famous37/kalendar-upckp-android/actions/runs/52741981165) · [Як відновити · Recovery](RESTORE.md) · [Хід роботи · Progress](CONTINUE.md)

## Відновлення · Recovery

Останню копію розпаковано в новій теці. Дерево Git відновлено повністю. Архів містить 975 файлів. Ідентифікатор збігся з GitHub. Номер 4.3.0-alpha.3 (43003) зарезервовано в коді. APK для цієї версії ще немає.

The Git tree rebuilt from 975 files matched the source commit. The portable archive contains source code only. The repository retains the history once the seven-day workflow artifact expires. Rebuilding requires the external dependencies described in [RESTORE.md](RESTORE.md). Never include personal records in a source archive.

| Перевірка · Check | Значення · Value |
|---|---|
| Commit | `dc777358b948af73403ef6c422a49b9aae5901ec` |
| Git tree | `4541666ad572dfaaa45fbcb2a18b3f2d15b43e9e` |
| SHA-256 · dc777358b948 source ZIP inside the artifact | `9186a32fcb156c10d956f0dc7080b06062fa1fb0a83ca06702440142f606a5f6` |

## 24 пункти · Current scope

| № | Українською | English |
|---|---|---|
| 1 | Писання. Для кожного з 901 покликання доступні відповідні глави. Відмінності нумерації та окремого перекладу показано явно. | Scripture. All 901 references link to chapters. See edition breakdown below. |
| 2 | [Октоїх офлайн](audit/OCTOECHOS-WITNESSES.md). На етапі 175 — по 120 добірок, 960 розділів і 4 560 позицій кожною мовою. У перших чотирьох гласах канони утрені доступні окремо й за піснями. Мінея охоплює [17 дат](audit/FIXED_HYMNS.md). | 24 Sunday canons across eight tones. Tones 1–4 have 48 weekday Matins canons, 24 Compline canons and 24 other selections. Each reading links to the corresponding English PDF and Ukrainian chapter or chapters. Editorial review is pending. |
| 3 | Священник, дяк, реґент. Шість доборів служб, чотири розміри тексту, зміст і повернення до місця. [332 наголоси](audit/HYMN-ACCENTS.md) у 16 українських текстах. | All three roles have section navigation. Optional Ukrainian stress marks cover Sunday troparia and kontakia only. One adjective is deliberately left unmarked. |
| 4 | [Десять груп Маркових глав](audit/MARK_CHAPTERS.md). Враховано перенесення передсвята Благовіщення та травневі збіги. Для Мінеї розрізнено нерухому пам’ять і перенесену службу. | The ordinary afterfeast pair is omitted for three May coincidences with the Sunday of the Fathers. Both evenings of Ascension are distinguished. The Third Finding on Ascension remains conditional in each role and office. The parish feast setting does not determine an order. |
| 5 | За ввімкненого вечірнього перегляду й першого розділу «До богослужіння» читання перемикаються автоматично. | Evening preview switches the readings when service preparation is first. The civil date is retained. |
| 6 | Синаксар. 62 житія, 113 прив’язок до дат, 29 перевірених образів і 151 покликання на джерела. Із дати пам’яті можна відкрити службу й додати іменини. | 62 lives, 113 commemoration links, 29 reviewed images and 151 source links. The selection includes 15 additional apostolic lives. The annual cycle remains incomplete. |
| 7 | Тлумачення є для 171 українського та 536 англійських покликань. Звірено [23 прив’язки у 17 уривках Єроніма](audit/JEROME-BOUNDARIES.md). Збережено початкові заголовки. | 14 links cross verse divisions, nine concern a broader context. All 1,397 English links remain available. Not every reference has a commentary. |
| 8 | Галерея. 221 образ, порівняння двох, 169 датувань за століттям. Для 52 збережено каталогове датування. Є керування з клавіятури та позначення масштабу. | Keyboard zoom and panning. 28 unavailable catalogue keys remain excluded, including the prohibited July KP-215 crop. Undocumented schools and inscriptions remain unspecified. |
| 9 | 30 історичних подій. Із них 16 пов’язані з житіями та 14 мають окремі записи. Кожна історична дата зберігає свій стиль. | 30 historical events. Their anniversaries use the source calendar independently of the selected style. The timeline is a selection. |
| 10 | Пом’яник. Додано поминальні суботи до нагадувань. Паперовий друк записок не перевіряли. | Prayer lists and memorial Saturday alerts. Physical printing remains untested. |
| 11 | Іменини можна додати з житія на одну з дат пам’яті. Ім’я людини й привітання вводять за власним вибором. | Choose a specific saint and commemoration, then enter a personal name. No automatic assignment by occupation or need. |
| 12 | Пости. Відлік днів і приховування відомостей про їжу. Парафіяльні послаблення й особисті приписи автоматично не визначаються. | Fasting countdown and dietary visibility. Individual dispensations are outside the rules supplied by the sources. |
| 13 | Вісім категорій для вибору нагадувань у файлі ICS. Доставлення системних сповіщень треба перевірити на телефоні. | Eight optional ICS categories. Real device alarm delivery still needs a test. |
| 14 | У річному огляді позначено поминальні суботи та суцільні седмиці. | Annual view marks memorial Saturdays and fast-free periods. |
| 15 | Доступні три стилі. За григоріянською пасхалією немає звіреного повного уставу. | Three calendar styles. Gregorian Paschalion coverage remains restricted. |
| 16 | Пошук у Синаксарі за іменем, ликом і роками життя. Століття без точного року не перетворено на вигадану дату. | Category and lifetime filters apply to indexed lives. Exact year searches exclude records that supply only a century. |
| 17 | Для десяти віджетів Android розділено параметри розміру за версіями системи. Назва для встановлення вебверсії залежить від мови. | Ten widget definitions, including seven additional widgets. English and Ukrainian web manifests share one app ID. Launcher behaviour still needs a device test. |
| 18 | [Псалтир](audit/PSALM-SELECTIONS.md). Усі 150 псалмів за номером, 20 кафизм, Шестипсалміє, чотири звичайні часи. Перехід до цілих кафизм із розкладу. | The liturgical layout and service reader use the same source. Partial, conditional and disputed appointments have no direct whole-kathisma shortcut. Manual browsing remains available. |
| 19 | Парафіяльні A4, A5, A6. Тиждень, місяць, Великий піст і Страсна седмиця. QR-коди за бажанням. | A4, A5 and A6 bulletins for four periods with optional QR links. Physical printer checks pending. |
| 20 | Листівки у чотирьох форматах. Додатково доступні тропар із добірки, цитата із зазначеним джерелом або особисте привітання. | Four image sizes with an available troparion, a user-supplied quote and citation or an optional personal message. |
| 21 | У браузері перевіряється SHA-256 для 63 обов’язкових файлів. Пошкоджену книгу можна відновити. Додаткові ілюстрації й тлумачення можна вилучати окремо. Android перевіряє вбудовані файли. | The worker installs a complete set from a single build. Browser storage supports selective repair. Android still bundles these assets and cannot remove one pack independently. |
| 22 | Вибіркове відновлення JSON v1 і v2. Для приватних даних Android задано окремі заборони автоматичного копіювання й перенесення. Ручна копія не зашифрована. | Manual backup supports both versions. Keep the file private. Android backup rules verified in source, physical device transfer untested. |
| 23 | Великі свята, початки постів, поминальні суботи, Євангеліє, храмове свято, вибране, іменини та дні пам’яті. Приватні дати щоразу треба вибирати окремо. | Export eight categories without private names. Re-import and alarm behaviour depend on the receiving calendar. |
| 24 | Спільний рушій Android і браузера. Для цієї редакції перевірено компіляцію коду й тестів Android. Запуск на пристрої відкладено до тестової збірки. | Shared Java and TeaVM calculations. Device tests compiled. Execution and packaged-file parity remain pending for the next APK. |

## Октоїх · Offline reading edition

| Глас · Tone | Недільні канони · Sunday | Буденні канони утрені · Matins | Повечір’я · Compline | Інші добірки · Other | Позиції · Rows |
|---|---:|---:|---:|---:|---:|
| 1 | 3 | 12 | 6 | 6 | 1 045 |
| 2 | 3 | 12 | 6 | 6 | 1 040 |
| [3](audit/OCTOECHOS-TONE-3.md) | 3 | 12 | 6 | 6 | 1 032 |
| [4](audit/OCTOECHOS-TONE-4.md) | 3 | 12 | 6 | 6 | 1 046 |
| 5–8 | 12 | 0 | 0 | 0 | 397 |
| Разом · Total | 24 | 48 | 24 | 24 | 4 560 |

На етапі 136 було 2 659 позицій. Додано 1 901 кожною мовою. Нині маємо по 3 919 різних текстових рядків. Позначка «двічі» не створює нового рядка. У суботу першого гласу є окрема вказівка на поминання над кутею. Для другого, третього й четвертого гласів залишено лише умову відсутности Мінеї. Сам календар не призначає заупокійної служби за цією ознакою.

The reader offers 24 Matins pairs and the individual canons. Each ode in the paired view retains the order of the two canons and the day’s own closing directions. The 64 Ukrainian chapters and 64 English PDFs in the online menu are external references. They are excluded from the offline totals. The working translations require editorial review. Weekday material for Tones 5–8 remains open.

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

Усі етапи від 138 до 175 мають окремі збереження на GitHub. Для кожного перевірено Android і браузер. Номери запусків наведено в [журналі перевірок](audit/NEXT-COVERAGE.json). Під час першої перевірки етапу 141 затяглося отримання пакетів Ubuntu. Повторний запуск пройшов успішно. Починаючи з етапу 168, встановлення браузерів і самі тести мають окремі часові межі.

- [Відтворення читання без мережі](archive/services/audit-octoechos-offline.mjs). У Chromium на екрані завширшки 320 пікселів перевірено 9 120 позицій українською й англійською разом. Після перезавантаження без мережі звірено тексти, заголовки, покликання, парні канони та збереження вибраного дня. No external request was made by either reader during this browser check.
- У чистій теці зібрано мовні пакети із 975 файлів відновленого архіву. Обидва пакети збіглися з файлами вебзбірки побайтно. All 63 required web assets were independently checked against the hashes in the service worker.
- [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/52741981165/job/163237210994) · 212/212 модульних тестів. Lint · 0 помилок, 6 попереджень. Перевірено 124 пари ресурсів двома мовами й позначення параметрів. Android tests compiled. No APK packaging, installation or device tests in this run.
- [Web](https://github.com/famous37/kalendar-upckp-android/actions/runs/52741981165/job/163237211448) · Chromium, Firefox, WebKit. Перемикання мов, навігація, друк, адаптивна верстка. Chromium also verified offline reload and the English installation manifest.
- [Виміри · Machine-readable evidence](audit/NEXT-COVERAGE.json) · [Вебверсія етапу 175](https://github.com/famous37/kalendar-upckp-android/actions/runs/52741981165). Перевірено 10 956 поєднань дати, стилю й мови за 2026–2030 роки. For each language, 12,635 rows have recognised references. Exact labels resolve 12,625 Ukrainian and 12,495 English rows. Alternate numbering raises these counts to 12,635 and 12,515. Including separate comparison passages, all 12,635 rows per language have an available source. This does not establish liturgical completeness.
- 39 420 поєднань ролей і фільтрів за 2027 рік. У 2 022 поєднаннях немає окремих текстів для вибраної служби. Загальний огляд дня має записи в усіх 2 190 поєднаннях мови, стилю та дати. Role-specific ordering retains all available sections. A special office may be empty even where the whole day has content.
- 3 390 перевірок іменин, 180 перевірок історичних дат. У браузері перевірено обидві дати Василія Великого з поверненням до відкритого житія. [Compiled engine check](tools/audit-commemorations.mjs) includes 520 checks on 26 hymn dates, eight additional checks of assigned dates and 260 checks of the Gregorian restrictions. The years tested are 2027, 2099, 2100, 2799 and 2800.

### Додаткові результати етапу 101 · Earlier evidence

- 96 PDF у Chromium, 438 сторінок, 2 016 зчитаних QR-кодів. Перевірено дати, стиль, межі, цілість рядків, підпис і відсутність приватних імен. Four content lengths, two languages, three page formats and four periods. All QR payloads decoded locally. Handling by the production website after scanning was not tested.
- Перевірено копію й відновлення, експорт 22 подій без імен, PNG 3840 × 2160, зміну дня на межі року та збереження відкритої дати. Separate Chromium checks used 390 and 320 px screens. Android and web preparation produced the same 999-file digest in the final validation run. Comparing installed Android assets requires a future APK.
- [Богослужбові книги УПЦ КП](https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/) · [English service books](https://www.st-sergius.org/) · [Service texts, Orthodox Church in America](https://www.oca.org/liturgics/service-texts). Посилання відкриваються лише за вибором читача. Verified the online book menus in all three roles and on the preparation page at 390 and 320 px. Opening a menu made no requests to external publishers. Book indexes do not resolve missing local orders.

### Окремі перевірки етапу 101 · Earlier independent checks

Код і дані для повторної перевірки взято з [етапу 101](https://github.com/famous37/kalendar-upckp-android/actions/runs/52716339577). Зіставлено окремо відновлені файли Октоїха із файлами готового вебзастосунку. Вони збігаються побайтно. The two Octoechos packs regenerated from the restored source match the web preview. Both build jobs report the same digest for 999 offline resources.

- У Chromium на екранах завширшки 390 і 320 пікселів, після завантаження книги й від’єднання мережі, звірено всі розділи й тексти за двома мовними пакетами. Перевірено сім днів тижня, збереження добору після повернення та перехід між гласами. The reader rendered 2,544 placements across the two languages without a page error or an external request.
- У двох календарних стилях за 1900–2200 роки перевірено, що на вечірню напередодні Вознесіння та ввечері на саме свято немає безумовного переходу до цілої кафизми. The automated reader audit also checks Ascension in eight date and style combinations and the Third Finding in 72 combinations of date, language, role and office.
- Для перевірки першого встановлення затримано запуск служби автономного доступу. Перевірено скасування, повторну спробу й завантаження дев’яти груп файлів. Retried a delayed first visit in both languages.

- Із відновленого архіву перевірено 3 652 059 цивільних днів за 1–9999 роки, 150 778 684 перевірки обчислень. Додатково виконано 2 368 986 перевірок нерухомих читань. Independent date counters for 1900–2200 covered 109,938 civil days, 329,814 style conversions, 903 Paschal dates and 3,612 month grids. This verifies calculations within the tested models.
- Встановлення вебверсії перевіряє 63 файли. У Chromium зіпсовано тестову копію англійського Октоїха, відхилено хибне повторне завантаження й перевірено відновлення з наступним відкриттям без мережі. The deployed site is unchanged. The future Pages workflow in this branch accepts a validated artifact from main only. Live publication has not been tested.
- [Звірка добірок для читання](tools/audit-liturgical-readers.mjs) охопила 10 956 поєднань дат, мов і стилів. Звірено 24 874 переходів до кафизм. The same run compared 990 Menaion sections and verified all 16 accent variants against the unmarked texts.

### Що змінилося у читаннях · Reading differences

У порівнянні з етапом 91 змінилося 24 з 10 956 перевірених поєднань дати, стилю й мови. Усі зміни стосуються лише 12-ї або 15-ї кафизми на двох вечірнях Вознесіння. Інші переходи збігаються. All 24 removed shortcuts were unconditional Vespers links. No other kathisma links changed. The full Psalter remains available for manual reading.

Зіставлено покликання етапів 71 та 90 за п’ять років у трьох стилях. За юліянським календарем три покликання для Третього знайдення глави Предтечі перенесено з 7 на 5 червня 2026 року за цивільним календарем. За новоюліянським календарем на утрені 22 лютого 2026 року збережено воскресне Євангеліє. Додаткове Лк. 7:17–30 в цій добірці знято згідно з [перевіркою Маркових глав](audit/MARK_CHAPTERS.md).

The comparison of English reference keys found three civil dates with changed assignments. Three readings moved together from 7 to 5 June 2026 in the Julian calendar. On 22 February 2026 the Revised Julian Sunday Matins order accounts for the single-row reduction. The packaged Scripture inventory still contains 901 references in each language.

## До тестового APK · Before the next test APK

1. Звірити потрібні уставні призначення, піснеспіви та наголоси з конкретним виданням для парафій УПЦ КП. Для продовження потрібні буденні служби гласів 5–8, подальша звірка перекладів та джерела для решти збігів. Немає прямого свідчення для наголосу «спасительному». Confirm the ecclesiastical edition, text reuse permissions, calendar styles and transfer rules. Do not automatically apply Julian combinations to Gregorian Pascha.
2. Для решти житій, проповідей і тлумачень потрібні тексти й точні атрибуції обома мовами. Зберегти виключення образів. Continue bilingual source review and keep the artwork exclusion list.
3. Розглянути [решту попереджень Android Lint](audit/ANDROID-NEXT.md) і постачання додаткових файлів. Звірити підпис до спроби оновити попередню тестову інсталяцію. Перед перенесенням даних зберегти особисту копію. Verify signing compatibility and migration before installing over a test build. Keep the stable version separate.
4. Коли зміст узгоджено, провести окремий тест зі збиранням APK, звіренням файлів і запуском на емуляторі. Далі перевірити сповіщення, віджети, перезапуск, TalkBack, друк та імпорт календарів на фізичному телефоні. Real Android launcher, accessibility, alarm, printing and external calendar checks require the next device build.
