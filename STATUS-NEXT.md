# Календар УПЦ КП · 30 грудня 2026
## Android and browser · 30 December 2026

**Робоча гілка, без нового APK.** Вихідний код обох версій збережено в `dev/calendar-next`. Перевірки засвідчують поведінку програми в описаних випадках. Вони не засвідчують повноти богослужбових книг. Стабільний випуск і публічний сайт без змін.

**Development branch, no new APK.** This review supersedes the [alpha.2 inventory](AUDIT-4.3.0-alpha.2.md) for current development. Earlier emulator evidence and package checksums apply only to alpha.2. No production deployment.

[Код етапу 61 · Stage 61 source](https://github.com/famous37/kalendar-upckp-android/commit/1ba89a149a54a4d48d6636c4c1681a180c010913) · [Перевірки · Actions](https://github.com/famous37/kalendar-upckp-android/actions/runs/52701869590) · [Хід роботи · Progress](CONTINUE.md)

## 24 пункти · Current scope

| № | Українською | English |
|---|---|---|
| 1 | Писання. Усі 901 покликання мають перехід до глав. Відмінності нумерації та окремого перекладу показано явно. | Scripture. All 901 references link to chapters. See edition breakdown below. |
| 2 | Є змінні піснеспіви, тексти Мінеї та Октоїха, сім українських покажчиків богослужбових книг. Повноти канонів, стихир, антифонів і прокимнів за кожну дату не потверджено. | Selected variable hymns and six English online indexes. Complete canons, stichera, antiphons and prokeimena still require source review. |
| 3 | Для священника, дяка й реґента є шість режимів добору, чотири розміри тексту та відновлення місця. Повного наголошеного служебника немає. | Three roles, six service filters, four text sizes and resume. A complete accentuated service book is outstanding. |
| 4 | «Чому саме так?» пояснює ранґ, збіг і варіянти перенесення. Місцева дата храмового свята не визначає автоматично уставу. Частина Маркових глав потребує звірення. | Rank and transfer explanations, candidate Mark chapters and a local parish date. Some combinations remain unresolved. |
| 5 | За ввімкненого вечірнього перегляду й першого розділу «До богослужіння» читання перемикаються автоматично. | Evening preview switches the readings when service preparation is first. The civil date is retained. |
| 6 | Синаксар. 35 житій, 58 прив’язок до дат, 19 індивідуальних зображень, 68 посилань. Повних житій і власних піснеспівів для всіх святих бракує. | 35 lives, 58 service links, 19 individual depictions and 68 source links. Extended lives and proper hymns remain incomplete. |
| 7 | Тлумачення. 171 українське і 536 англійських покликань. Виправлено пошкоджений грецький текст у тлумаченні на Гал. 1. Залишається звірити 23 прив’язки у 17 англійських уривках. | Partial patristic coverage. Reviewed one corrupted Greek transcription. Check 23 annotation boundaries across 17 English excerpts. A link to a work need not be a verse commentary. |
| 8 | Галерея. 221 образ, порівняння двох, 169 датувань за століттям. Для 52 збережено каталогове датування. Не заповнено недокументовані школи й написи. | 221 images, side-by-side comparison, 169 precise centuries. 28 unavailable catalogue keys remain excluded, including the prohibited July KP-215 crop. |
| 9 | Додано 14 подій до семи попередніх. Перевіряються стиль і дата кожної з 21 події. | 21 sourced historical entries. The selection is not a comprehensive chronology. |
| 10 | Пом’яник. Додано поминальні суботи до нагадувань. Паперовий друк записок не перевіряли. | Prayer lists and memorial Saturday alerts. Physical printing remains untested. |
| 11 | Іменини й дні пам’яті вибирає людина. Особисте привітання додається на її вибір. Розрізнення однойменних святих залежить від опису в джерелі. | User-selected name days and commemorations with optional personal cards. No patronage by profession or need. |
| 12 | Пости. Відлік днів і приховування відомостей про їжу. Парафіяльні послаблення й особисті приписи автоматично не визначаються. | Fasting countdown and dietary visibility. Individual dispensations are outside the rules supplied by the sources. |
| 13 | Вісім категорій для вибору нагадувань у файлі ICS. Доставлення системних сповіщень треба перевірити на телефоні. | Eight optional ICS categories. Real device alarm delivery still needs a test. |
| 14 | У річному огляді позначено поминальні суботи та суцільні седмиці. | Annual view marks memorial Saturdays and fast-free periods. |
| 15 | Доступні три стилі. За григоріянською пасхалією немає звіреного повного уставу. | Three calendar styles. Gregorian Paschalion coverage remains restricted. |
| 16 | Пошук за іменем, ликом і роками життя охоплює наявні житія. | Category and lifetime filters apply to indexed lives only. |
| 17 | Є сім додаткових віджетів і окреме оформлення кожного екземпляра. Перевірка на робочому столі Android попереду. | Seven additional widgets with independent appearance. Launcher behaviour still unverified. |
| 18 | Богослужбовий вигляд відкриває читання й устав на головній сторінці. | Inline liturgical view uses the same material as the service reader. |
| 19 | Парафіяльні A4, A5, A6. Тиждень, місяць, Великий піст і Страсна седмиця. QR-коди за бажанням. | A4, A5 and A6 bulletins for four periods with optional QR links. Physical printer checks pending. |
| 20 | Листівки у чотирьох форматах. Додатково доступні тропар із добірки, цитата із зазначеним джерелом або особисте привітання. | Four image sizes with an available troparion, a user-supplied quote and citation or an optional personal message. |
| 21 | Браузер дає оновлювати й вилучати додаткові пакети. Android перевіряє цілість вбудованих файлів. Для окремого вилучення потрібна інша схема постачання. | Browser packs are individually managed. Android checks bundled files. It cannot uninstall individual assets inside the APK. |
| 22 | Копія v2 підтримує v1, вибіркове відновлення, налаштування та нагадування. JSON містить відкриті особисті дані. | Backups import versions 1 and 2 with preview and selective restore. Files contain unencrypted personal data. |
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

- [Android](https://github.com/famous37/kalendar-upckp-android/actions/runs/52701869590/job/163102982371) · 182/182 модульних тестів. Lint · 0 помилок, 58 попереджень. Android tests compiled. No APK packaging, installation or device tests in this run.
- [Web](https://github.com/famous37/kalendar-upckp-android/actions/runs/52701869590/job/163102982118) · Chromium, Firefox, WebKit. Перемикання мов, навігація й адаптивна верстка. Offline reload tested in Chromium.
- [Виміри · Machine-readable evidence](audit/NEXT-COVERAGE.json) · [Етап 58](https://github.com/famous37/kalendar-upckp-android/actions/runs/52700439137). Перевірено 10 956 комбінацій календарних дат, стилів і мов за 2026–2030 роки. Результати цієї перевірки й огляду служб збіглися на етапах 58 і 61. Для кожної мови по 12 636 рядків із розпізнаними покликаннями. Exact labels covered 12,626 Ukrainian and 12,496 English rows. With alternate numbering, 12,636 and 12,516. Counting separate comparison passages, all 12,636 per language have an available source. This measures recognised references, not whether the lectionary contains every required reading.
- 39 420 комбінацій ролей і фільтрів за 2027 рік. У 2 034 з них окрема вибірка порожня. Кожну дату перевірено для трьох ролей і двома мовами. Загальний огляд дня мав записи в усіх 2 190 поєднаннях мови, стилю та дати. The role comparison checks that section order can change without losing material. It does not infer a service where the sources are silent. In the [stage 60 preview](https://github.com/famous37/kalendar-upckp-android/actions/runs/52701022232), 2 January 2027, Julian mode, the empty special-order view returned to the whole day in both languages.
- 96 PDF у Chromium, 438 сторінок, 2 016 зчитаних QR-кодів. Перевірено дати, стиль, межі, цілість рядків, підпис і відсутність приватних імен. Four content lengths, two languages, three page formats and four periods. All QR payloads decoded locally. Handling by the production website after scanning was not tested.
- Перевірено копію й відновлення, експорт 22 подій без імен, PNG 3840 × 2160, зміну дня на межі року та збереження відкритої дати. Separate Chromium checks used 390 and 320 px screens. Android and web preparation produced the same 997-file digest in the final validation run. Comparing installed Android assets requires a future APK.
- [Богослужбові книги УПЦ КП](https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/) · [English service books](https://www.st-sergius.org/) · [Service texts, Orthodox Church in America](https://www.oca.org/liturgics/service-texts). Посилання відкриваються лише за вибором читача. Verified the online book menus in all three roles and on the preparation page at 390 and 320 px. Opening a menu made no requests to external publishers. Book indexes do not resolve missing local orders.

## До тестового APK · Before the next test APK

1. Звірити потрібні уставні призначення, піснеспіви та наголоси з конкретним виданням для парафій УПЦ КП. Публічні покажчики книг не дають повного розкладу для трьох календарних стилів. Confirm the ecclesiastical edition, text reuse permissions, calendar styles and transfer rules. Do not automatically apply Julian combinations to Gregorian Pascha.
2. Для решти житій, проповідей і тлумачень потрібні тексти й точні атрибуції обома мовами. Зберегти виключення образів. Continue bilingual source review and keep the artwork exclusion list.
3. Перевірити застереження Android Lint, окрему модель постачання додаткових файлів, майбутній номер версії та підпис. Do not reuse alpha.2 artefact names for new packages. Verify backup migration before any clean installation.
4. Коли зміст узгоджено, провести окремий тест зі збиранням APK, звіренням файлів і запуском на емуляторі. Далі перевірити сповіщення, віджети, перезапуск, TalkBack, друк та імпорт календарів на фізичному телефоні. Real Android launcher, accessibility, alarm, printing and external calendar checks require the next device build.
