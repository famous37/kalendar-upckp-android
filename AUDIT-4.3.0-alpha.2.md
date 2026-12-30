# Церковний календар УПЦ КП · Огляд виконання 24 пунктів
## Orthodox Church Calendar · Coverage of the 24 requested features

30 грудня 2026 · 30 December 2026  
[Код збірки · Build source](https://github.com/famous37/kalendar-upckp-android/commit/131ed964b7bb92d448e37bc4012f3295121d1cc3) · [Перевірки · Actions](https://github.com/famous37/kalendar-upckp-android/actions/runs/52693851578) · [Як перевірити · Test guide](TESTING-NEXT.md) · [Журнал · Progress](CONTINUE.md)

**Висновок. Обсяг виконано частково.** Числа у першому стовпці відповідають первісному планові. Нумерація комітів відображає черговість роботи. У правому стовпці зазначено, що потрібно доробити чи перевірити. У пункті 11 враховано зміну задуму за побажанням автора.

**Result. Partial coverage.** The first column follows the original feature list. Commit numbers record development steps. The rightmost column lists work still required or unverified. Item 11 reflects the revised scope. Passing the tests below cannot establish completeness of the liturgical sources.

| № | Розділ · Feature | Що доступне · Implemented | Що залишається · Outstanding |
|---|---|---|---|
| 1 | Святе Письмо · Scripture | Читання офлайн, 20 кафизм, псалми 1–150. Переходи з тлумачень до «Біблії».<br>Offline passages, 20 kathismas and links from annotated readings. | Звірити 1 українське й 14 англійських покликань. Додати доступ до цілої глави з кожного читання.<br>Resolve edition differences and link every reading to the full chapter. |
| 2 | Тексти дня · Service texts | Добірки з Октоїха, Мінеї й Загальної Мінеї, катавасії та змінні частини служб.<br>Selected hymns, katavasias and variable portions of services. | Звірити повноту стихир, канонів, прокимнів зі стихами, антифонів та інших піснеспівів за днями.<br>Verify the full hymn inventory for each service and date. |
| 3 | **Режими служби · Service roles** | Спільна сторінка підготовки, читання та устав.<br>Shared preparation screen, readings and rubrics. | **Окремих режимів священника, дяка й реґента немає.** Потрібні послідовності вечірні, утрені, часів і літургії, наголоси та відновлення місця.<br>Missing priest, cantor and choir director views, complete orders, accents and reading positions. |
| 4 | Типікон · Typikon | Ранґи та правила для частини збігів, уставні пояснення.<br>Selected ranks, coincidences and rubrics. | Поєднання трьох циклів, Маркові глави, храмове свято, уставні знаки й точні джерела для перенесень.<br>Complete the combinations, Mark chapters, parish feast and source references. |
| 5 | Богослужбова доба · Liturgical day | Увечері за вибраною годиною з’являється посилання на завтрашню службу. Цивільна дата зберігається.<br>Timed link to tomorrow’s service with the civil date preserved. | Додати окрему можливість автоматично відкривати завтрашній порядок служби.<br>Automatic switching of the service itself is still missing. |
| 6 | Синаксар · Synaxarion | 12 двомовних житій, 24 прив’язки до дат, твори й джерела.<br>12 bilingual lives, 24 date links, works and sources. | Розширити житія, зокрема українських і печерських святих. Додати коротку й повну редакції, ікони та піснеспіви.<br>Expand the corpus, versions, icon and hymn coverage. |
| 7 | Bibliotheca Patrum | Тлумачення для 171 українського й 536 англійських покликань з видання «Біблії».<br>Attributed material for 171 Ukrainian and 536 English references. | Немає повної щоденної добірки двома мовами, корпусу проповідей і первотворів. Перевірити атрибуції.<br>Daily bilingual coverage, homilies, originals and attribution review remain incomplete. |
| 8 | Іконографія · Iconography | Галерея з 221 образу, пошук, фільтри збірок і підписи. Окремо 35 файлів для друку.<br>221 gallery items with credits and 35 separate print files. | Заповнити прогалини лише звіреними образами. Додати школи, століття, пояснення написів і порівняння композицій.<br>Match missing illustrations and add school, century, inscription and comparison tools. |
| 9 | Церковна історія · Church history | 7 подій зі збереженням первісного стилю дати.<br>Seven events with their original calendars. | Доповнити Собори, документи, події Київської Церкви й УПЦ КП.<br>Expand the council, document and Ukrainian Church chronology. |
| 10 | Пом’яник · Prayer lists | За здоров’я й за упокій, 3-й, 9-й, 40-й день, роковини, друк записок.<br>Local lists, inclusive memorial dates, anniversaries and prayer slips. | Додати окремі нагадування про поминальні суботи та перевірити фізичний друк.<br>Memorial Saturday alerts and physical print checks are outstanding. |
| 11 | Іменини та дні пам’яті · Name days and commemorations | Людина сама вибирає святого й дату. Календар не приписує святим професій чи побутових обов’язків.<br>User-selected commemorations without assigning roles or professions to saints. | Повніше розрізняти однойменних святих, додати окрему іменну листівку з іконою за бажанням користувача.<br>Improve disambiguation and add an opt-in personal name-day card. |
| 12 | Пости · Fasting | Річний огляд, ступені посту й доступні пояснення.<br>Annual overview and fasting degrees where known. | Звірити послаблення, відлік, окремі монастирські й пастирські настанови та приховування харчових приписів.<br>Review relaxations, countdowns, guidance options and food-detail visibility. |
| 13 | Нагадування · Reminders | Щоденне нагадування, події ICS на день події чи за 1, 3, 7 днів.<br>Daily reminders and calendar alerts on the day or 1, 3 or 7 days ahead. | Додати окремі розклади для Євангелія, храмового свята й поминальних субот. Перевірити доставлення на телефоні.<br>Dedicated schedules and real-device delivery checks are pending. |
| 14 | Рік · Year | Перехід між роком, місяцем, тижнем і днем, позначення постів і свят.<br>Year, month, week and day navigation with feasts and fasts. | Додати виразні позначки суцільних седмиць і поминальних субот.<br>Distinct indicators for fast-free weeks and memorial Saturdays are missing. |
| 15 | Стилі · Calendar styles | Паралельний огляд трьох стилів, дат, Пасхи й рухомих свят.<br>Three styles, date comparison and movable feasts by year. | Григоріянська пасхалія потребує окремого звірення. Для неї немає повного розкладу читань, ранґів і текстів служб.<br>Verify Gregorian rubrics and supply the missing service, rank and reading data. |
| 16 | Пошук · Search | Варіянти й відмінки імен, покликання, ранґи, пости, літургії й загальні правила вінчання.<br>Aliases, inflections, passages, ranks, fasting, liturgy and general wedding rules. | Дати життя знаходяться лише в наявних житіях. Немає повного фільтра за ликами святости.<br>Expand life-date indexing and saint-category filters. |
| 17 | Віджети · Widgets | 5 із 7 нових віджетів Android. Ікона, Євангеліє, пости, великі свята й відлік до Пасхи. Браузер має тижневий огляд.<br>Five new widgets and a related browser summary. | Немає святоотцівської думки, мінікалендаря та незалежного оформлення кожного віджета.<br>Add a patristic thought, mini month and per-widget preferences. |
| 18 | Вигляд дня · Day layout | Три режими, порядок і видимість розділів.<br>Full, concise and liturgical layouts with section ordering and visibility controls. | Богослужбовий режим веде до текстів за посиланням. Повна послідовність служби залежить від пунктів 2–4.<br>Inline service order still depends on items 2–4. |
| 19 | Парафія · Parish | Тижневий вісник A4 з назвою храму, розкладом і повідомленням.<br>Weekly A4 bulletin with parish, times and notice. | Потрібні парафіяльні A5/A6, місячний розклад, Великий піст, Страсна седмиця та QR-коди до дат.<br>Add parish-specific A5/A6, monthly, Lenten and Holy Week editions and date QR codes. |
| 20 | Листівки · Cards | PNG 1080×1080, 1080×1350, 1080×1920, 3840×2160. Дата, свято, наявна ікона з підписом.<br>Four PNG formats, feast, date and artwork where available. | Додати вибір перевіреного тропаря чи цитати з джерелом.<br>Add optional sourced troparia and quotations. |
| 21 | Офлайн · Offline | Android містить матеріяли в APK. У браузері можна дозавантажити ікони, друковані матеріяли й тлумачення та перевірити кеш.<br>Bundled Android content and selectable browser downloads. | Вибіркове встановлення та вилучення кожної категорії, особливо на Android.<br>Independent installation and removal by category on both platforms. |
| 22 | Резервна копія · Backup | Локальний JSON для вибраного, пом’яника й іменин. Перегляд перед імпортом без облікового запису.<br>Preview and restore favourites, prayer lists and name days without an account. | **Налаштування й розклади нагадувань не переносяться.** JSON містить імена у відкритому вигляді.<br>Preferences and reminder schedules are excluded. The file is unencrypted. |
| 23 | Системний календар · ICS | Вибір стилю, експорт свят і постів, окремий експорт нагадувань без приватних імен.<br>Style-aware feast and fast exports and a separate privacy-preserving alarm export. | Об’єднати вибір усіх запитаних категорій і перевірити імпорт та повторний імпорт у календарях телефонів.<br>Provide all requested categories in one export and check re-import on real devices. |
| 24 | Android і браузер · Parity | Спільні обчислення Java і TeaVM, пошук, рік, посилання зі стилем, контроль файлів обома мовами.<br>Shared engine, year selection, style-aware links and bilingual asset checks. | Звірити відсутні ранґи та поведінку на фізичному Android. Стара публічна сторінка може іґнорувати стиль.<br>Review missing ranks, physical devices and compatibility with the live site. |

## Що виправлено під час аудиту · Fixes from this review

- [21](https://github.com/famous37/kalendar-upckp-android/commit/46de7eb) · Зміна дати після опівночі зі збереженням відкритої форми й дати за посиланням. Browser rollover, forms and deep links.
- [22](https://github.com/famous37/kalendar-upckp-android/commit/5198e72) · Перевірка дат упокоєння та резервних копій, повторна дата свята в межах цивільного року. Date validation, restore and repeated calendar occurrences.
- [23](https://github.com/famous37/kalendar-upckp-android/commit/6a4fc14) · Відмінки імен, джерело історичної події, пошук року та перехід до читань. Inflected names, event provenance, years and reading navigation.
- [24](https://github.com/famous37/kalendar-upckp-android/commit/c84571d) · Сім пропусків Євангелія в юліянському огляді 2027 року, фільтр великих свят. Gospel references and the great feast filter.
- [25](https://github.com/famous37/kalendar-upckp-android/commit/596e055) · Англійські назви й підписи до 19 давніших записів каталогу. English artwork labels across browser views.
- [26](https://github.com/famous37/kalendar-upckp-android/commit/5ea6059) · 149 приміток у 146 українських псалмах, заголовки, літерні позначки віршів і розрізнення однойменних уривків. Both clients distinguish notes, headings, alphanumeric verse labels and repeated excerpt titles.
- [28](https://github.com/famous37/kalendar-upckp-android/commit/131ed964b7bb92d448e37bc4012f3295121d1cc3) · Воскресне Євангеліє утрені в огляді та віджеті, коли іншого покликання немає. У 2027 році додатково охоплено 3 новоюліянські та 49 григоріянських неділь. The summary retains the ordinary Matins label and the Gregorian caveat. No new liturgical appointments were inferred.

## Перевірка джерел і даних · Content checks

| Перевірка · Check | Українська | English |
|---|---:|---:|
| Дати × стилі, 2026–2030 · Date and style pairs | 5 478 | 5 478 |
| Рядки з розпізнаними покликаннями · Rows with recognised references | 12 636 | 12 636 |
| Цілком зіставлені рядки · Fully resolved rows | 12 626 | 12 496 |
| Окремі читання, доступні в пакеті · Distinct passages in the pack | 900 / 901 | 887 / 901 |
| Покликання з тлумаченнями в пакеті · References with commentary | 171 | 536 |
| Файли тлумачень · Commentary files | 193 | 795 |
| Прив’язки до творів · Links to works | 244 | 1 397 |

У п’ятирічному проміжку трапилося 899 різних покликань із загального переліку 901. Кількість рядків включає повтори. Перевірено відповідність дат, ознак свят, ранґів, посту та ключів ікон між мовами. Однакові результати двома мовами не гарантують правильности самого правила.

The five-year scan exercised 899 references from a 901-item inventory. Rows include repeated occurrences. The checks compare the two languages, inspect reference ranges and ensure commentary labels fall within their readings. Liturgical and editorial review is still required.

**Покликання, які потребують звірення за виданнями · Edition checks**

- Українське й англійське · Рим. 14:19–23, 16:25–27 / Rom 14:19–23, 16:25–27.
- English only · Joel 3:12–21, Prov 1:1–20, 3:34–4:22, 8:32–9:11, 10:31–11:12, 12:23–13:9, 15:20–16:9, 21:3–21, 23:15–24:5, Ezek 1:1–20, Acts 8:26–39, 15:5–34, Lk 17:26–37.

Залишено первісні покликання. В англійському тлумаченні на Послання до галатів є залишок технічної розмітки у транслітерації (індекс твору 322, абзац 18, відлік від нуля). Для 23 зв’язків у 17 англійських уривках межі заголовка й прив’язки різняться. Це місця для редакторського звірення. Текст першоджерела самовільно не виправлявся.

Keep unresolved references visible. Inspect the English Galatians transliteration in work 322, paragraph 18 (zero-based). Review 23 heading and annotation range differences across 17 English excerpts. Broader annotations may be intentional. No source passages were reconstructed.

### Ікони й устав за 2027 рік · Artwork and rubrics in 2027

| Стиль · Style | Днів з іконою · With art | Днів з виключеним ключем · Excluded key | Різних таких ключів · Distinct | Днів з явним ранґом · Explicit rank | Днів з групами текстів служб · Service groups present |
|---|---:|---:|---:|---:|---:|
| Юліянський · Julian | 222 | 21 | 19 | 53 | 365 |
| Новоюліянський · Revised Julian | 221 | 22 | 20 | 53 | 365 |
| Григоріянський · Gregorian | 219 | 18 | 17 | 0 | 0 |

[28 виключених образів · Exclusions in 4.2.4](https://github.com/famous37/kalendar-upckp-android/blob/release/4.2.4/app/src/main/assets/art/unavailable.json) · [Перевірка каталогу · Inventory check](tools/verify-personal-art.py)

Кожен з 221 образу галереї має файл. Коли образу немає, застосунок не показує випадкової заміни. Не кожна дата мусить мати окрему ікону чи ранґ. Наявність групи текстів також не означає повноти служби. Липневий фраґмент КП-215 не використано.

All 221 gallery images are present. Excluded images are omitted. An unranked day does not by itself indicate an error. A populated service group does not establish a complete order. No July KP-215 crop was used.

## Перевірена збірка · Verification of the packaged files

- [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/52693851578/job/163076796647) · 162/162 модульних тестів, 10/10 тестів у режимі польоту на емуляторі Android 15 (API 35). Журнал аварій порожній. Android lint reports zero errors and 61 warnings, including 24 unused resources, 18 unused attributes, 6 text localisation warnings and 1 touch accessibility warning.
- [Браузер · Browser](https://github.com/famous37/kalendar-upckp-android/actions/runs/52693851578/job/163076796287) · Chromium, Firefox, WebKit. Перевірено навігацію, адаптивність, перемикання мови та друк. Chromium also passed offline reload. The separate local Chromium run checked the extracted package at 390 and 320 px, both languages, JSON restore, a 22-event ICS sample, A4 bulletin, 3840×2160 PNG and year rollover with a pinned link.
- Перевірено 10 956 поєднань дати, стилю й мови за п’ять років. Для 2027 року перевірено огляд Євангелія за наявними покликаннями на всі дати трьох стилів. Залишаються дати без призначеного в застосунку читання. The full 2027 sweep found no remaining fallback in the presence of a recognised Gospel reference. Coverage of the underlying reading calendar is incomplete.
- В обох пакунках побайтово збігаються 995 файлів даних і 256 файлів WebP. The packaged shared data and artwork match byte for byte. See [SHA-256](CONTINUE.md) for the two deliverables.
- Тестові підписи alpha.1 та alpha.2 різні. Перед вилученням старої тестової версії перевірте експорт записів. Keep a separate record of preferences and reminders. No stable release or public website has been changed.
- Фізичний Android 17, віджети після перезавантаження, системні сповіщення, зовнішні календарі та паперовий друк залишаються неперевіреними. Physical Android 17, reboot behaviour, notification delivery, external calendars and physical printing still require testing.

### Повторення перевірок · Reproduction

Use a clean unpacked browser package as `preview`. Run from the repository root.

```sh
node tools/audit-calendar-preview.mjs preview 2026 2030
node tools/audit-day-coverage.mjs preview 2027
node tools/test-calendar-psalter.mjs preview/data
python3 tools/check-bilingual-packs.py preview/data Kalendar-UPCKP-4.3.0-alpha.2.apk
```
