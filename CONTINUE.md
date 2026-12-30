[Етапи 251–257 · 4.3.0-alpha.11](audit/alpha11.md)

[Етапи 247–250 · Друга редакція житій alpha.10](audit/alpha10-r2.md)

[Етапи 239–246 · Особисте видання 4.3.0-alpha.10](audit/alpha10.md)

# Церковний календар · Orthodox Church Calendar
Робоча гілка dev/calendar-next. Збірка Android має суфікс .personaltest. Стабільні APK, Google Play і Pages не оновлюються.
Development starts at Android 98f801e and web 0d3d553. Check both jobs for each exact SHA in Calendar · Android and web validation. Use one commit per stage, both languages and both clients. Never use the July KP-215 crop.

## Звідки продовжити · Resume here

[Поточний огляд 24 пунктів · Current coverage](STATUS-NEXT.md) · [Відновлення · Recovery](RESTORE.md) · [Код · Source](https://github.com/famous37/kalendar-upckp-android/commit/908349ea9f0c7ab9406945af6ecb116ddfea72b4) · [Тести · Actions](https://github.com/famous37/kalendar-upckp-android/actions/runs/52774325961)

Актуальна особиста версія **4.3.0-alpha.8**. [Встановлення, обсяг, контрольні суми](STATUS-NEXT.md). Під час оновлення збережіть особисті записи за межами програми. Повний особистий APK зберігайте для відновлення. Відкрита збірка GitHub Actions перевіряє читач на власних статтях проєкту.

Use the branch tip for development. The executable was verified at stage 228. Keep the private APK for offline shelf recovery as described in RESTORE.md. The CI sample does not contain personal reading material.

### Подальші перевірки · Follow-up

- Продовжувати історичну й мовну звірку житій, насамперед найкоротших записів. Не повертати фонове завантаження житій.
- Перевірити перший запуск підписаної особистої версії на фізичному телефоні без мережі.

- Перед публічним випуском перевірити нагадування після перезапуску телефону, TalkBack, друк і перенесення даних на фізичному пристрої.

- Залишити Апостол і Євангеліє за кнопкою «Читання дня». Не повертати тексти Октоїха й розгорнуті служби. Не переносити приписи між календарними стилями без підтвердження.
- Зберегти [межі уривків](audit/JEROME-BOUNDARIES.md), обмеження щодо непідтверджених образів і заборону на фраґмент КП-215 за липень.
- [Попередження Android](audit/ANDROID-NEXT.md) та перевірки на справжніх пристроях врахувати перед публічним випуском.

### Попередні пакети · Historical 4.3.0-alpha.2 only

[Попередній код](https://github.com/famous37/kalendar-upckp-android/commit/131ed964b7bb92d448e37bc4012f3295121d1cc3) · [Старий огляд](AUDIT-4.3.0-alpha.2.md) · [Інструкція для alpha.2](TESTING-NEXT.md)

| File | SHA-256 |
| --- | --- |
| Kalendar-UPCKP-4.3.0-alpha.2-web.zip | `8d419d8bb4903b2749b47b5a79fcfea1a449cc5931118ff8f791e14e209a3351` |
| Kalendar-UPCKP-4.3.0-alpha.2.apk | `b1cda73d435984d0b2ef45ef527b0be010591b0c51ed608535d7e70aa3457218` |

## Хід роботи · Progress
1. Пошук і поширення · Bilingual search, civil year, style-aware date links, upcoming dates. Legacy website ignores style until updated.

2. Пом’яник та іменини · Private local names, inclusive 3rd, 9th and 40th days, anniversaries, saved calendar style, print slips and selected saint from the day. Check the two PDF print paths on devices. No private names in normal calendar exports.

3. Біблійні читання · The workflow verifies Bible 3.2.0 and generates offline passages in both languages. Before a local Gradle or web build run the Scripture preparation step from .github/workflows/calendar-next.yml. Preserve source numbering and never fill gaps with inferred text. The Psalter and initial commentary index were added in stages 14–15. See below for coverage.

4. Огляд року · Year, month and week navigation, fasting periods, comparison of three styles with service readings, selectable feast and fast ICS export. Test selected date near New Year in all styles.

5. До богослужіння · Existing reading editions of the Octoechos, Menaion, Common Menaion, katavasias, preceding evening, liturgy and Psalter are now available through the shared engine. These selections do not determine local combinations or replace an official service book.

6. Галерея ікон · Settings opens the existing historical catalogue with title and author search, collection filters and source details. Originals are unchanged.

7. Резервна копія · The local JSON format includes prayer lists, name days and favourites. No automatic sync. Files are unencrypted. Review changes before import, keep local data on conflicts. UI preferences are outside this first schema.

8. Листівки · Settings → Create a card. Four PNG layouts, public date and feast only, optional original artwork with attribution. Keep prayer names outside this path.

9. Віджети й огляд тижня · Five additional Android widgets for the Pascha countdown, seven days of fasting, upcoming feasts, Gospel references and icon of the day. The browser week overview uses the same Java module. No private names are displayed.

10. Вигляд дня · Full, concise and liturgical layouts, section ordering and an optional time-based link to tomorrow’s service. The selected day stays intact.

11. Розширений пошук · Search by reading, book, verse range, Liturgy and general wedding rules in the selected year. Local parish decisions take precedence.

12. Вибрані нагадування · Opt-in annual ICS with reminders the same day or 1, 3 or 7 days before. Delivery depends on calendar import and alarm settings. Private reminders omit names.

13. Парафіяльний вісник · Week from Monday through Sunday, optional parish, service times and notices in an A4 print preview. No personal list is used.

14a. Джерела · First bilingual Synaxarion selection, historical dates and a build-time patristic index. Only precise verse links in the public Bible edition are eligible. Reader integration follows in 14b.

15a. Псалтир · Check source book, chapter inventory and Septuagint numbering before grouping Psalms 1–150 into 20 kathismas. Psalm 151 is outside the cycle.

14b. Синаксар і тлумачення · 12 bilingual lives, 24 date links, 7 historical events. Existing editorial commentary links match 171 Ukrainian and 536 English readings. Different source corpora. No association of saints with professions or requests.

15b. Псалтир · Open Service preparation → Psalter for the daily rule, 20 kathismas and source text in the selected language.

16. Матеріяли офлайн · Check installed Android assets or the current PWA cache by category. The browser can save missing packs of icons, print assets and commentaries on demand. No user data in the inventory.

17. Ранґ і ступінь посту · Filters use the Android calendar engine on both clients. Missing rank or uncertain fasting never matches an explicit choice. Unverified Gregorian rubrics are excluded. Show the fasting section by default on both clients.

18. Перевірка · Android airplane-mode and browser tests now open the new tools, check Psalms 118 and 150 and exercise combined rank and reading searches. Check both CI jobs before selecting an APK.

19. Ізольована збірка 4.3.0-alpha.1 · Separate test package, SHA-256 and 995 shared files validated in APK and web preview. Calendar in the browser requires a local HTTP server or HTTPS. Do not publish this branch to the stable channels. The personal debug key is temporary.

19b. Перевірка пакування · The web job copies the Synaxarion in prepare.py. The independent Android job now also copies that input into its parity fixture before comparing all 995 resources byte for byte.

20. Контроль якости · 159 Android unit tests, 10 emulator checks in airplane mode, zero lint errors. Browser tests include Chromium, WebKit and Firefox. Separately checked JSON restore, A4 bulletin, ICS reminders, 4K PNG and attributed commentary on both language interfaces. Physical printing and device-specific background behaviour remain unverified.

21. Зміна дати · Reproduced the unchanging day in an open browser across 31 December and 1 January. Recheck local time on resume, at midnight and after closing a form. Explicitly opened links stay on the requested date.

22. Пом’яник і експорт · Browser skips future repose dates on entry, rejects ambiguous JSON backups, trims names before comparing, and includes both occurrences of bookmarked fixed feasts in a civil year such as Revised Julian 2800.

23. Пошук і навігація · Added Ukrainian name inflection cases on both platforms, limited Synaxarion history matches to the event requested, and kept the year loader alive while opening readings from comparison.

24. Євангеліє та свята · Use the actual Gospel references in weekend, Royal Hours and Holy Week readings if there is no labelled Gospel. Distinguish Johannine epistles. The dedicated widget and week overview now filter great feasts.

25. Англійські підписи · Reuse the English catalogue titles and credits for the day, companion icons, week, viewer and postcards. The 19 legacy records without a title_en now use the gallery’s English labels on all these pages. Museum inventory numbers remain in their original script.

26. Псалтир і тлумачення. Заголовки та 149 українських приміток відокремлено від номерів віршів. Уривки з однаковими заголовками розрізнено на обох платформах. Preserve alphanumeric verses and clearly label excerpts with the same title in each language.

27. Збірка 4.3.0-alpha.2 для окремого встановлення. Перевірка Псалтиря на зібраних файлах і запуск тестів без мережі на емуляторі Android. Build the isolated APK and browser preview from the same revision and run offline device checks.

28. Додаткова річна перевірка виявила пропуски недільного Євангелія утрені в огляді тижня та віджеті. Показувати його, коли немає іншого євангельського читання, разом із назвою служби та застереженням щодо пасхалії. Scan every day, language and style in 2027 for missing Gospel highlights. Rebuild the test candidate before distribution.

29. Аудит 24 пунктів, 162 модульні тести, 10 тестів без мережі на емуляторі Android 15, три браузерні рушії. Five-year bilingual check and file comparison on the exact packages. Review remaining limitations in the coverage report before promotion.

30. Перевіряти код без проміжного тестового APK. Окремо перевіряти нумерацію в шести біблійних книгах. Android compilation, tests and lint run on every code change. Packaging requires a separate device run.

31. У річному огляді розрізнено суцільні седмиці й поминальні суботи. Added an accessible legend, explicit dates and regression cases covering all three styles in 2027.

32. Розподіл читань і піснеспівів за службами для священника, дяка й реґента. One Android and TeaVM service plan groups material at its source. Roles change reading priority, keeping feast combinations and parish caveats visible. The complete edition remains available.

33. У синаксарі поєднано пошук імені, лику святости та років життя. The filters work on the verified twelve lives only. The app distinguishes approximate years and unknown birth dates.

34. Резервна копія v2 із сумісністю v1. Оформлення, година щоденного нагадування та параметри ICS імпортуються окремо за згодою. Validate settings before restoration and require explicit permission before enabling notifications.

35. З усіх 901 покликань кожною мовою відкриваються відповідні глави. Де нумерація відрізняється, збережено вихідне покликання й окремі глави видання. Chapter access and edition-specific gaps are distinct from an exact pericope match. Never fill omitted verses by inference.

36. Окремі повноекранні режими священника, дяка й реґента зі зміною служби та розміру шрифту, переходом до Письма й відновленням позиції. Role views use the edition already in the app. Screen wake lock depends on browser support. A complete service book and accented edition still need source work.

37. Розділено вибір покажчика й фільтр лику в браузерній перевірці. Check the new category selector separately, including result counts, and keep the reading cursor scoped to the original date and language.

38. Коли розділ «До богослужіння» стоїть першим, читання й устав показано на головній. За ввімкненої вечірньої підготовки вони переходять на завтра без зміни цивільної дати. Test the switch at 18:00 in both languages, keep pinned dates and hidden sections intact.

39. Мінікалендар і святоотцівські уривки. Перевірено зв’язок 18 уривків із джерелами. Two new Android widgets and web week panels show a month and a linked reading. Keep source titles when no excerpt is verified.

40. Спільні для обох платформ межі тижня, місяця, Чотиридесятниці та Страсної седмиці. Generate QR codes locally using only the public date and style. Unit coverage includes leap days and calendar endpoints.

41. Об’єднано вісім категорій нагадувань в одному ICS. Власні записи не розкривають імен. Choose Gospel days, memorial Saturdays, parish feasts, name days and anniversaries separately. Overlaps yield a single alert. A 29 February parish date uses 28 February in non-leap years.

42. Чотири формати й чотири види листівки. Ім’я вводиться вручну, для цитати обов’язкове джерело, тропарі доступні лише за наявности тексту. Test the 4K, square, portrait and story layouts with the selected language.

43. Парафіяльний друк A4, A5, A6 на тиждень, місяць, Чотиридесятницю та Страсну седмицю. QR-коди кожної дати за бажанням. Print weekly, monthly, Lenten and Holy Week editions. Round-trip the date and style with an independent QR decoder.

44. Відлік до багатоденного посту або його завершення та вибір, чи показувати харчові настанови. Count remaining days inclusively and separate general guidance from the Typikon. The dietary visibility switch is local to each device.

45. Порівняння двох ікон і пошук за століттям там, де датування підтверджене. Zoom, attribution and sources for both selections. 169 objects have a single documented century. Leave 52 unclassified rather than guess.

46. Керування додатковими матеріялами в браузері. Перевірка обсягу та цілісности в Android. Browser removal protects the core cache and preserves the prior copy on failed refresh. Android checks packaged data, without deleting bundled files.

47. До семи подій у житіях додано 14 окремих історичних дат із джерелами. Search the councils and Ukrainian Church chronology without assigning historical events to unrelated saints. Retain original Julian or Gregorian dates and compare both clients.

48. Пояснення уставу й місцева дата храмового свята. Shared explanations distinguish fixed dates from transfers, mark possible chapters and leave parish dates local. February 29 stays exact.

49. Синаксар розширено до 35 житій, 58 прив’язок до дат і 68 посилань на джерела. Included eight more Kyivan Cave saints, eight hierarchs and seven monastics. Verified both languages and three styles.

50. Виправлено пошкоджену транслітерацію у тлумаченні на Гал. 1 за NPNF I.13. A digest limits the correction to one verified paragraph. Device suite includes backups, reminders and sharing for the next authorised run.

51. У резервній копії v2 зберігаються також дата храмового свята й вибір харчових настанов. Missing optional fields preserve current settings. Dates are checked independently of ICS reminders.

52. Рим. 14:19–23, 16:25–27 і Йоіл 3:12–21. Parallel source text is shown with its own numbering after chapter shape, verse boundaries and text checks. Exact reference counts remain separate. See tools/build-calendar-readings.py for witnesses.

53. Уточнено вирівнювання останнього тижня у віджеті, мову підпису ікони та показ харчових настанов. Keep the parish credit with preceding text. Checked 96 Chromium PDF layouts with 2,016 readable QR links.

54. Євангеліє дня зберігає назву служби, умову й альтернативні призначення. Distinguish Matins and Liturgy in the Annunciation orders for Holy Week and Bright Week.

55. Незалежна тема та розмір тексту кожного віджета. Store the choice by launcher ID and remap or delete it with that instance. The app theme is the default.

56. Доступність вибору дати, стану пошуку й друку. Screen readers receive both dates when they differ and a localised page position. Check TalkBack on the next device run.

57. З 35 житій можна відкрити службу в кожну з 58 дат пам’яті. Nineteen individual artworks matched by catalogue ID. Opening a service or image preserves the selected profile.

58. Для 12 англійських покликань додано окрему можливість порівняння з виданням Р. Янґа 1898 року. All 233 labels checked. The main text and patristic index are unchanged. See tools/data/README.md.

59. Нагадування підставляють збережену церковну дату, але людина завжди сама вмикає її експорт. Added real browser checks for the parish date and a fresh opt-in. Localised the remaining three Android label formats.

60. Перевірка всіх режимів та фільтрів служб протягом 2027 року. All 39,420 role, office, date, style and language combinations inspected. When no selection exists show a direct return to the whole day.

61. Із підготовки та кожного режиму читача можна відкрити покажчики богослужбових книг. Seven UOC-KP indexes in Ukrainian and six separate English resources. Online only, no automatic download and no inferred appointments.

62. Огляд усіх 24 пунктів, звіти та поточний стан збережено. The reports refer to source 1ba89a1. Normal CI passed on both platforms without creating a test APK. The five-year and service-role reports matched the earlier measurements.

63. Перевірено відновлення архіву з Git. Окрему копію вихідного коду можна відтворити за SHA. See [recovery instructions](RESTORE.md) for a fresh clone, file checks and a portable source snapshot.

64. Звірено 23 прив’язки у 17 уривках Єроніма. Уточнено заголовки для 18 читань. [Boundary review](audit/JEROME-BOUNDARIES.md) covers 14 links across verse divisions and nine contextual links. All 1,397 English links retained. Checked both reader and pack rules.

65. Додати іменини тепер можна з кожної дати в житії. Ім’я людини вписують окремо. Тест у браузері охопив дві мови, три стилі та обидві дати Василія Великого. The selected saint, date and calendar carry over without changing the day on screen. Cancel returns to the expanded life. Android device test added, execution pending.

66. Дванадцять двомовних житій, 22 прив’язки, дев’ять історичних подій та два індивідуальні зображення з каталогу. У тестах окремо перевірено обох Амфілохіїв. The Synaxarion now has 47 lives, 80 fixed links, 93 source links and 21 reviewed depictions. The timeline has 30 entries, including 14 independent events.

67. Окремі тропарі й кондаки на дев’ять апостольських пам’ятей. Сім замінили загальний зразок, дві дати додано. [Texts and sources](audit/APOSTLE_HYMNS.md) document the reading translations and variant choices. Shared Android and browser logic keeps existing style restrictions.

68. Назва для встановлення вебверсії, заголовок і опис відповідають вибраній мові. Дані віджетів розділено для Android 7–11 і 12+. Ten widget providers retain their size fallbacks and layouts. Both offline web manifests share an application ID, scope and icons. Test with the launcher and a fresh installation is still needed.

69. В іконах додано керування з клавіятури, позначення масштабу й повернення до початкового розміру. Chromium checked in both languages on portrait and landscape screens. The Android viewer now routes activation through performClick. TalkBack on a device is pending.

70. Особисті записи виключено із системного резервування Android і перенесення налаштувань. Застосунок і браузер пояснюють ручне перенесення. Existing JSON v1/v2 export, selective restore and rollback tests passed. Files remain unencrypted. System behaviour still needs a device check.

71. Для наступної тестової версії зарезервовано 4.3.0-alpha.3 (43003). Стабільні 4.2.4 (42041) і підпис без змін. The preview ID is checked on both platforms. Future package labelling requires matching debug metadata and a separate application ID. No APK assembled. The checkpoint contains source files only.

72. Вилучено 23 невживані ключі ресурсів, збережено назву для стабільної версії. Перевірка 124 пар рядків і параметрів формату, обох назв та мовних налаштувань. The new cross-check runs 2,400 name day cases, 180 historical date checks and 270 hymn and calendar restriction checks against the compiled browser engine.

73. Звіт, обсяг перевірок і відновлення етапу 72. The tested source ZIP restores 883 files and the original Git tree. Documentation changes only.

74. Зібрано двомовний Октоїх із 18 джерельних файлів. У 231 розділі є 938 позицій кожною мовою, включно з повторними посиланнями. The build verifies 29 selections, all source references, two placements of a single provisional irmos and matching language structure. Both clients retain the files offline. Reader integration follows.

75. З підготовки до служби й усіх трьох режимів можна відкрити офлайн-Октоїх. Вісім гласів, воскресні, хрестовоскресні й богородичні канони, вибрані буденні тексти першого гласу. The reader labels editorial drafts and the uncertain irmos. Tone suggestions use only the existing ordinary Sunday Matins rule.

76. Перехід до кожного з 150 псалмів, Шестипсалміє та чотири звичайні часи. Порядок кафизм не змінено. [Selections and numbering](audit/PSALM-SELECTIONS.md) use the same text packs and shared Java definitions, with checks for invalid input and all six Matins psalms.

77. Звірено [17 додаткових нерухомих пам’ятей](audit/FIXED_HYMNS.md). Для 15 дат додано переклади, для двох використано наявні тексти. Both languages now give individual kontakia on 11 June and 25 August. Calendar ranks and transfer rules are unchanged by this patch.

78. [Реєстр Маркових глав](audit/MARK_CHAPTERS.md) охоплює десять груп. Для Третього знайдення глави Предтечі розрізнено пам’ять, дату служби й умовні читання. Checked pre-Lenten Sunday Matins and new January and May cases against chapter 48. No automatic Ascension transfer for 25 May.

79. Додано 15 житій апостолів, 33 прив’язки до дат і вісім перевірених зображень. Століття без установлених років не перетворюємо на точні дати. 62 lives, 113 commemoration links, 29 verified images and 151 source links across the Synaxarion. Separate tests cover the Twelve, Peter and Paul, and undated lives.

80. Додано п’ять сценаріїв для Android і перевірку 26 дат Мінеї обома мовами. Five new Android device scenarios and 26 fixed hymn dates in the compiled web audit. The emulator suite requires a separate device build.

81. Зміст служби на Android та у браузері веде до розділів у порядку вибраної ролі. Після зміни служби список формується наново. Both readers rebuild the contents for the current office and role, preserve the selected day and offer a return from the end of the text.

82. Уніфіковано застосування відступів вікна й показ нижньої панелі зі збереженням трьох гілок сумісности Android. A local comparison of the old and new callback bodies matched across 18,816 combinations. A physical keyboard and system bars still need device checks.

83. Додано [332 наголоси для читання](audit/HYMN-ACCENTS.md) у 16 українських текстах за вибором. Optional, reversible Ukrainian stress marks in Sunday troparia and kontakia of all eight tones. English text and printed or shared content stay unchanged.

84. Повні кафизми відкриваються одразу з розкладу Псалтиря. Для непевного призначення або лише одного антифону посилання на повну кафизму немає. The daily schedule and its direct links share one source. Compared 15,342 combinations and checked 35,002 direct links without a change to existing rubric text.

85. Відновлення вебверсії описано в RESTORE.md. Майбутня публікація з main використовує перевірену збірку того самого коміту після обох перевірок. Pages remains restricted to main. This branch runs validation only and cannot publish to the site.

86. Перенесені піснеспіви передсвята Благовіщення узгоджено з днем служби. За трьох травневих збігів у Неділю святих отців опущено пару післясвята Вознесіння. [Regression dates and scope](audit/MARK_CHAPTERS.md) include the two neighbouring dates as well as the transferred days.

87. Для 63 основних файлів вебверсії перевіряємо SHA-256 перед встановленням та відновленням. Випробувано підміну файлу Октоїха, відхилення хибної копії, відновлення й читання без мережі. The worker pins a consistent build. Offline storage lists both Octoechos volumes together and verifies integrity before replacing a damaged file.

88. Піснеспіви Мінеї в обох версіях враховують перенесення служби. Дата пам’яті у Синаксарі й іконографії не змінюється. The service plan shows the nominal and assigned dates, marks alternatives, and distinguishes Tuesday Matins. Fixed-date links and name days are preserved.

89. Усунуто обрізання тексту у списках вибору в браузері. Додано перевірку видимих рядків пікселів на знімках обома мовами й незалежну перевірку богослужбових добірок за 2026–2030 роки. Preserved native menus, aligned the stress checkbox and added visual assertions for the service, text size and section controls.

90. Для довгих українських заголовків Октоїха додано місця можливого перенесення в обох версіях. Вихідний текст піснеспівів залишено без змін. Both readers use discretionary breaks for Ukrainian compound labels only. Tested the reading view at 150% interface scale and 165% service text.

91. За першого відкриття браузер чекає на готовність офлайн-сховища й дає скасувати перевірку. First-run storage waits for this tab’s service worker, with cancellation, retry and a bounded timeout. Verified both languages with a deliberately delayed installation and all nine inventory groups.

92. З архіву етапу 91 відновлено 901 файл у чистій теці. Звірено дерево Git, перевірки на Android та у браузері, логіку дат, читання й друк. [Огляд 24 пунктів](STATUS-NEXT.md) · [Виміри](audit/NEXT-COVERAGE.json). Verified the source checkpoint, generated web build and Android reports for the same commit. Device testing remains pending.

93. У двох канонах восьмого гласу виправлено спільний ірмос четвертої пісні за [повними текстами](audit/OCTOECHOS-WITNESSES.md). Обидва переклади залишаються редакційними. The full Greek and Slavonic readings establish the shared irmos. Both readers and a simulated unresolved reading are covered by tests.

94. Псалтир на Вознесіння. Враховано обидві вечірні, перший антифон при збігах 8 і 21 травня та невизначеність служби 25 травня. No inferred polyeleos appointment for the Third Finding on Ascension. Both evenings checked across 1900–2200 in both languages and Eastern styles.

95. Умову парафіяльного призначення збережено біля відповідних читань для кожної ролі. Окремо враховано перенесену утреню після Дня Святого Духа. The qualification stays with the affected office when filtered or reordered. The Tuesday Matins exception is tested independently.

96. Перший глас від середи до суботи. Додано 116 пар перекладів і 13 повторів, включно з суботніми хвалітними. У Chromium після вимкнення мережі звірено весь текст обома мовами. All six weekday selections open offline, with the Saturday Praises in their own section. Editorial review continues.

97. Обидві читальні перевіряють склад кожної добірки, глас, послідовність і кількість текстів у розділах. Додано тести на пошкоджені пакети. Both readers validate the same reviewed inventory. When deliberately changing the edition, run python3 tools/build-octoechos.py --refresh-index and inspect both diffs.

98. Додано канони повечір’я на вівторок, середу й четвер та позначки славослов’я. Для повторів вказівка належить місцю в службі. Three Tone 1 Compline canons, 123 placements and 109 new bilingual texts. The edition checks preceding civil evenings and the sessional after Ode 6.

99. Додано канони повечір’я на п’ятницю й суботу. Спільний різдвяний ірмос четвертої пісні виправлено за грецьким і слов’янським текстами. All six weekday Compline canons of Tone 1 now have eight odes and the sessional hymn. The corrected Nativity irmos is reused across readers.

100. Звірено початки текстів у 519 позиціях буденних служб. Виправлено покажчики й окремі місця перекладу. The 510 direct incipits and nine repeated positions were checked separately. Automated checks cover the two kinds of repetition.

101. Октоїх можна відкрити за днем служби. Біля повечір’я зазначено попередній цивільний вечір. Вибір зберігається, коли повертаєтесь із тексту. The day filter is hidden for Sunday-only tones. Checked all 38 selections offline in each language, including returning from a different tone.

102. Відновлено 911 файлів етапу 101. Збіглися дерево Git і обидва пакети Октоїха. Звірено 10 956 поєднань дати, стилю й мови, 39 420 поєднань ролей і фільтрів, 96 PDF. The extended audit found only the expected 24 changes in Psalter shortcuts. Android 204/204. No package or deployment.

103. Повечір’я середи на четвер, глас 1. Зіставлено 41 позицію з українським виданням. Відмінності в першому ірмосі, сідальному та восьмій пісні задокументовано. Android and web link to the Ukrainian comparison after the text.

104. Глас 1 · Вівторок. Два канони утрені, 90 позицій кожною мовою. 74 new bilingual texts. See [source comparisons](audit/OCTOECHOS-WITNESSES.md).

105. Глас 1 · Середа. Два канони утрені, 81 позицій кожною мовою. 70 new bilingual texts. See [source comparisons](audit/OCTOECHOS-WITNESSES.md).

106. Глас 1 · Четвер. Два канони утрені, 80 позицій кожною мовою. 65 new bilingual texts. See [source comparisons](audit/OCTOECHOS-WITNESSES.md).

107. Глас 1 · П’ятниця. Два канони утрені, 88 позицій кожною мовою. 78 new bilingual texts. See [source comparisons](audit/OCTOECHOS-WITNESSES.md).

108. Глас 1 · Субота. Два канони утрені, 91 позицій кожною мовою. 77 new bilingual texts. See [source comparisons](audit/OCTOECHOS-WITNESSES.md).

109. Обидві читальні показують лише доступні дні й пам’ятають вибір окремо для кожного гласу. Filters use service days, including when a tone has only some weekdays.

110. Другий глас, понеділок. Сім розділів, 31 позиція. Three alternative stichera display the Menaion condition in both languages.

111. Перевірка обох мов у Chromium після вимкнення мережі, 320 px. The browser test now compares every heading, text, service day and source against each generated book.

112. Змінено три макети для Android 7 і додано монохромний шар адаптивного значка. Checked layout variants and launcher language resources. Added two device tests.

113. Під час відновлення віджетів усі початкові значення читаються до зміни номерів. Added tests for swaps, overlapping IDs and damaged input.

114. На кожному з шести повечір’їв першого гласу показано вказівки перед сідальним і після канону. All 18 weekday canons link to the corresponding Ukrainian witness.

115. Другий глас, вівторок. 28 нових текстів і три спільні. The Forerunner stichera are not marked conditional in the witness.

116. Другий глас, середа. Збережено 31 позицію й відзначено розбіжність щодо гласу трьох стихир. No automatic choice of melody.

117. Другий глас, четвер. 25 нових записів та шість покликань. The repeated sessional hymn shares the same text.

118. Другий глас, п’ятниця. 21 новий запис і десять покликань. Three distinct stichera, unlike the repeat in Tone 1.

119. Другий глас, субота. 35 позицій у семи розділах. The Praises follow the second kathisma.

120. Звірено 190 позицій першого гласу щодо вказівок Мінеї. Added independent rubric tests across the twelve weekday selections.

121. Додано 64 українські сторінки та 64 англійські PDF як зовнішні покликання за гласом. The offline reader still loads only bundled texts.

122. З чистої копії відновлено 924 файли етапу 121. Додано перевірку складу за гласом і днем, писемности обох перекладів та використання кожного запису. Both packs remain byte-identical.

123. Утреня першого гласу. За вибором дня можна читати обидва канони за піснями. Умова поминання видима до відкриття. Both readers pair eight odes on each of six weekdays, retain individual access and preserve the distinct closing directions.

124. Другий глас, повечір’я на понеділок та вівторок. Додано 82 позиції, збережено окрему назву похвального канону та припис про поклін. Both reading editions resolve nine shared positions and 73 new records.

125. Повечір’я другого гласу на середу й четвер. Сідальні збережено окремо, ірмоси збігаються у семи піснях. Both languages include the two distinct fourth odes, 67 new records and 15 shared positions.

126. Звірено приписи після дев’ятої пісні у десяти канонах повечір’я. The closing cues distinguish bows, the Trisagion and troparia. The Tone 1 Saturday variant is documented separately.

127. Усі шість повечір’їв другого гласу. На п’ятницю й суботу додано 82 позиції. У двох мовних пакетах тепер по 60 добірок, 480 розділів і 2 138 позицій. The Saturday fourth ode retains a troparion absent from one comparison edition.

128. Уточнено перший воскресний ірмос другого гласу за грецьким текстом. Shared Java and generated texts agree for the Sunday canon and three Compline selections.

129. Додано два сценарії Android для спільного читання, суботньої умови та цивільного вечора. Ten reader scenarios are ready for device testing. The damaged-pack test rejects a missing or mismatched canon partner. Device execution is pending.

130. Утреня понеділка другого гласу. 83 позиції. Два різні ряди ірмосів, чотири вказівки на повтор, окремий припис після восьмої пісні. Both languages preserve the shorter ending without adding an appointment for psalms.

131. Утреня вівторка другого гласу, 92 позиції. Останній тропар зберігає звертання до Предтечі. No extra Theotokion heading is supplied where the two base texts give none.

132. Утреня середи другого гласу. Додано 86 позицій. The two canons explicitly reuse the preceding irmos only in odes 4 and 7.

133. Четвер другого гласу, 82 позиції. Збережено по п’ять тропарів у двох останніх піснях канону святителеві Миколаю. The complete Ukrainian ninth ode is compared once. The Greek edition contains a different Nicholas canon.

134. П’ятниця другого гласу. Додано 88 позицій. Канон Хресту використовує дев’ятий ірмос Богоявлення. Friday Matins links all sixteen irmoi to the shared sources.

135. Субота другого гласу. 90 позицій. Умова заупокійного канону береться з його власного припису. Both readers now include 12 weekday Matins pairs across Tones 1 and 2, with 2,659 placements in each language across the edition.

136. Усі 72 добірки мають пряме покликання на українське видання. Вечірню окремо прив’язано до попереднього цивільного дня. Both readers check all 84 comparison destinations in each language and reject a shifted weekday.

137. Відновлено контрольну копію етапу 136. Збіглися 937 файлів дерева Git, два пакети Октоїха та 63 перевірки цілости вебзбірки. All 34 code and content stages from 103 to 136 passed both jobs. See STATUS-NEXT.md for the 24 work areas, device checks and outstanding texts.

138. Понеділок третього гласу. Від недільної вечірні до блаженних додано 31 позицію в семи розділах обома мовами. Для трьох стихир ангелам зазначено умову відсутности Мінеї. [Звірка третього гласу](audit/OCTOECHOS-TONE-3.md).

139. Вівторок третього гласу. 28 нових текстів і три спільні з понеділком. Збірка перевіряє порядок рядків, початки строф, відомі умови й безпосередні повтори в усіх буденних добірках, зокрема в обох канонах за кожною піснею.

140. Середа третього гласу. Збережено 31 позицію. Перший тропар блаженних спільний із понеділком. Для додаткових богородичних не перенесено умови попередніх днів.

141. Четвер третього гласу. Збережено повтор сідального після другої кафизми. Для трьох стихир святителю Миколаю вказано умову відсутности Мінеї. Додано 26 нових текстів, ще п’ять позицій використовують наявні.

142. П’ятниця третього гласу. До семи розділів додано 26 нових текстів і п’ять покликань на спільні. Окремо передано прохання до Розп’ятого й варіянти, відмінні від середи.

143. Субота третього гласу. 34 позиції, серед них шість на хвалітних. Звірено відмінність числа в мученичних середи, четверга та суботи. В обох читачах захищено покликання на джерело від підміни іншим гласом чи днем.

144. Повечір’я на понеділок третього гласу. Вісім пісень, окремий сідальний після шостої та завершення з поклоном і тропарями. Зіставлено дев’ятий ірмос.

145. Повечір’я на вівторок третього гласу. Для дев’ятої пісні використано спільний ірмос Стрітення, для сьомої подано окремий текст. Перевірено згадку про один тропар у кінці.

146. Повечір’я на середу третього гласу. Додано 32 тропарі. Сідальний використовує текст хрестобогородичного середи з власним заголовком. Обома мовами вказано земний поклін і один тропар.

147. На четвер третього гласу додано молебний канон Богородиці. Для п’ятої пісні використано ірмос Стрітення, для восьмої — хрестовоскресний. Дев’ятий ірмос подано окремо.

148. Повечір’я на п’ятницю третього гласу. У порядку завершення збережено виголос священника після «Отче наш» перед тропарями. Перевірено його місце в обох мовах.

149. Повечір’я на суботу третього гласу. У шостій і восьмій піснях окремі ірмоси. Після «Достойно є» немає додаткової вказівки на поклін. У шести повечір’ях разом 246 позицій.

150. До кожної добірки обома мовами додано покликання на англійський PDF відповідного дня. Вечірня та повечір’я тут належать до наступної служби. На суботу збережено п’ятничний вечір. Перевірено початки 26 документів. У розділі третього гласу подано сторінки й розбіжності.

151. Понеділок третього гласу. Два канони утрені, 85 позицій. У каноні ангелам окремо позначено повтори в шостій, сьомій та дев’ятій піснях. Після восьмої вказано пісню Богородиці.

152. Вівторок третього гласу. Додано 88 позицій покаянного канону та канону Предтечі, з них вісім уже наявних ірмосів. Після восьмої пісні немає окремої вказівки на пісню Богородиці.

153. Середа третього гласу. Звірено 82 позиції канонів Хресту й Богородиці. Після «Достойно є» подано єктенію і звичайне продовження. Додано перевірку переходу з повечір’я на утреню для Android.

154. Утреня четверга третього гласу. 80 позицій канонів апостолам та святителю Миколаю. Перевірено вісім позначок повтору й поклони після восьмої пісні. Збірка виявляє повторне зайняття того самого рядка джерела у різних файлах дня.

155. Утреня п’ятниці третього гласу. 48 і 40 позицій, спільний ірмос п’ятої пісні, після восьмої пісня Богородиці. Прикінцеві вказівки завершує світильний.

156. Субота третього гласу. 90 позицій, два приспіви у першій пісні заупокійного канону та умова відсутности Мінеї. Перевірено 14 явних повторів за тиждень, усунуто дві розбіжності перекладу спільних текстів і збережено відмінне звертання понеділка. Перші три гласи разом з недільними канонами інших гласів містять по 96 добірок, 768 розділів та 3 607 позицій.

157. Відновлено 956 файлів етапу 156. Перевірено дерево Git та ідентичність мовних пакетів. Понеділок четвертого гласу містить 31 позицію із трьома умовними стихирами ангелам. [Джерела четвертого гласу](audit/OCTOECHOS-TONE-4.md).

158. Вівторок четвертого гласу. У семи розділах 28 власних текстів і три спільні з понеділком. Стихири Предтечі подано без перенесення умови з попередньої служби.

159. Середа четвертого гласу. До семи розділів додано 31 позицію. Враховано умову для богородичних стихир і розбіжність нумерації у відтвореннях джерела.

160. Четвер четвертого гласу. У семи розділах 29 власних текстів і дві спільні позиції. Для першої стихири на стиховні збережено відмінність між вечірнею й утренею.

161. П’ятниця четвертого гласу. Усі три місця, включно з повтором стихири, мають ту саму умову щодо Мінеї. Додано тести на втрату цієї умови та на помилкову заміну повтору.

162. Субота четвертого гласу. 35 позицій, окремі «Слава» та «І нині» на хвалітних і повтор першої стихири вечірні. Для шести днів разом 190 позицій. Додано підсумки перевірок архіву третього гласу.

163. Повечір’я на понеділок четвертого гласу. Назву подано за власним заголовком. Перший, третій, восьмий і дев’ятий ірмоси спільні з воскресним каноном. Указано земний поклін.

164. Повечір’я на вівторок четвертого гласу. Перевірено 41 позицію, з них 36 окремих текстів. Після дев’ятої пісні подано свій порядок без зазначення поклону.

165. Повечір’я на середу четвертого гласу. 32 тропарі, окремий ірмос п’ятої пісні та перевірені покликання на сім хрестовоскресних ірмосів і сідальний.

166. Повечір’я на четвер четвертого гласу. У вісім пісень і сідальний увійшла 41 позиція. Для третьої пісні звірено й додано окремий ірмос.

167. Повечір’я на п’ятницю четвертого гласу. Додано 32 тропарі й окремий ірмос. Для сідального й семи ірмосів використано звірені покликання. Перед відпустом зазначено один тропар.

168. Встановлення залежностей браузера винесено в окремий крок. Повільне отримання пакетів Ubuntu на етапі 141 забрало майже весь попередній час перевірки. Набір команд, перелік браузерів, права й перевірки Android залишилися без змін.

169. Повечір’я на суботу четвертого гласу. Усі шість повечір’їв звірено. В обох читачах покажчик тепер окремо позначає відсутність закінчення в джерелі. Звичайні записи й далі вимагають його наявности.

170. На утрені понеділка четвертого гласу 81 позиція. У двох канонах спільні сім ірмосів. Перевірено шість вказівок на повтор і поклін після «Достойно є».

171. На утрені вівторка четвертого гласу збережено 90 позицій. У каноні Предтечі восьма й дев’ята пісні мають по додатковому тропарю.

172. Утреня середи четвертого гласу. 85 позицій, три вказівки на повтор і земний поклін у завершенні. За джерелом після восьмої пісні додаткової вказівки немає.

173. Четвер, утреня четвертого гласу. 83 позиції, вісім повторів. Після дев’ятої пісні джерела переходять до стиховні. У браузері й на Android додано тести проти зайвого закінчення.

174. П’ятниця, утреня четвертого гласу. 88 позицій у шістнадцятьох піснях двох канонів. Зіставлено ірмоси й чотири спільні тропарі з попередніми добірками.

175. Завершено буденні добірки четвертого гласу. На суботній утрені 48 позицій канону святим і 42 умовного канону за спочилих. Підтверджено дев’ять позначок «І нині» за українським виданням. Звірено спільний ірмос і додано контроль меж багаторядкових піснеспівів. Разом по 4 560 позицій і 120 добірок у кожній мові.

176. Перевірено наявність Пісні Богородиці після восьмої пісні у відповідних службах. Android і браузер відхиляють підміну порожніми знаками, пропуск та перенесення на інший день. Додано негативні тести для обох мов.

177. Понеділок п’ятого гласу. Сім розділів від вечірні до Літургії, 30 позицій. У третій групі сідальних збережено два піснеспіви.

178. Вівторок п’ятого гласу. 31 позиція в сімох розділах, сім спільних текстів із понеділком. Перевірено обидві мови.

179. Середа п’ятого гласу. 31 позиція, спільний перший тропар блаженних із понеділком. Перевірено прив’язку вечірні до вівторка.

180. Четвер п’ятого гласу. 32 позиції. Другий сідальний містить повтор за вказівкою першоджерела в рядку 170. В обох мовах використано той самий переклад.

181. П’ятниця п’ятого гласу. Перевірено 31 позицію в сімох розділах. Одинадцять текстів використано повторно зі збереженням власних позначок славослів’я.

182. Відновлено копії 156 і 175. Перевірено 38 запусків GitHub Actions для етапів 138–175. Для 175 збігаються всі 975 файлів дерева Git і обидва пакети Октоїха. У браузері звірено 9 120 позицій офлайн. Окремо перевірено 10 956 поєднань дати, стилю та мови. Дані огляду зафіксовано на етапі 175.

183. Субота п’ятого гласу. 34 позиції. Перевірено повтор стихири мученикам та сідального в четвер, число позицій в усіх 42 розділах буденних піснеспівів.

184. Повечір’я на понеділок п’ятого гласу. Вісім пісень і сідальний після шостої. 41 позиція, далі звичайне закінчення.

185. Повечір’я на вівторок п’ятого гласу. У першій пісні між ірмосом і тропарями є окремий приспів. Збережено всі 42 позиції. Перевірка в обох мовах розрізняє приспів, чотири тропарі та прикінцеве славослів’я.

186. Повечір’я на середу п’ятого гласу. 41 позиція, по чотири тропарі в кожній пісні. Після «Отче наш» вказано тропар в однині.

187. Повечір’я на четвер п’ятого гласу. 42 позиції. Приспів першої пісні має спільний переклад із повечір’ям на вівторок. Збережено окремі посилання на обидва місця.

188. Змінено обсяг за вибором власника. Апостол та Євангеліє залишаються доступними повністю. Октоїх і розгорнуті служби вилучаємо з обох застосунків. Етап 187 зберігає попередній стан.

189. З обох меню та вечірнього перегляду прибрано розгорнуті служби, добір за роллю й доступ до Октоїха. Залишено Апостол, Євангеліє, устав, вибір храмового свята й окремий Псалтир. Перевірено синтаксис модулів і показ обох читань до та після вечірнього переходу на тестових даних.

190. Зі складу офлайн-даних вилучено обидва томи Октоїха. Тест відновлення кешу перевіряє англійське Писання. Замість переходів до вилучених книг перевіряємо доступність Апостола й Євангелія та відсутність старих пунктів.

191. Вихідний код старих читанок винесено до archive/services. Перевірено, що попередній кеш не повертає їх до меню. Архівне складання окремо від застосунку відтворює по 130 добірок і 4 915 позицій обома мовами. Відновлене дерево етапу 190 збігається з GitHub.

192. Вечірній перегляд використовує скорочений план без обчислення піснеспівів. Псалтир отримує власний розклад без завантаження решти служб. Додано порівняння з попереднім складом читань для трьох стилів обома мовами. На етапі 190 обидві перевірки GitHub Actions успішні.

193. Перевірено [тестову збірку alpha.3](TESTING-ALPHA3.md). 209 модульних і 26 емуляторних тестів пройшли. 997 спільних файлів збігаються. У 10 956 поєднаннях дат, стилів і мов немає розбіжностей у щоденних читаннях. Сертифікати alpha.2 і alpha.3 різні.

194. Додано окремі звіти емулятора для трьох груп перевірок. Перевіряємо доставлення нагадувань, зміну доби у віджетах, доступність елементів керування та друк. Код застосунку не змінено.

195. Додано незалежний розбір тестових файлів ICS з Android і браузера. Обидві мови, три стилі, чотири строки нагадування, 29 лютого та обмеження для приватних дат. Використано лише штучні приклади.

196. Перенесено тестові набори з 0, 1, 5 та 500 записів між фактичними вебзбірками. Перевірено збереження вибраного, повторний імпорт без дублів, перехід на формат 2, відмову сховища та обірваний файл. Усі сценарії пройшли.

197. Звичайний вигляд дня має одну пряму кнопку читань. Псалтир і пом’яник об’єднано в розгортний блок. Особисті події на вибрану дату показуються відразу. Користувацький порядок і приховані розділи збережено. Наступна версія 4.3.0-alpha.4.

198. Шість згортних розділів налаштувань, збереження розгорнутих груп у межах сеансу та перевірки обох мов і переходів. Актуалізовано назву кнопки в перевірці читань.

199. Назву «Читання дня» узгоджено на кнопках, у налаштуваннях та заголовках. Посилання на завтра відкриває читання одразу. Додано перевірку зміни мови, ширини 320 пікселів та шрифту 150 %.

200. Виправлено порядок завантаження модуля для знімків браузера. Код календаря збігається з етапом 199. Для APK перевірити запуск етапу 199, для браузера запуск етапу 200.

201. Тест перемикача дати відкриває «Календар і мова» перед перевіркою розміру й доступности. Вилучено застарілі заголовки обома мовами.

202. [Підсумок перевірок alpha.4](https://github.com/famous37/kalendar-upckp-android/commit/eda11bb7b511c817f29af1b78b9b53475d64de30).

203. [Прив’язки Синаксаря до вибраної дати](https://github.com/famous37/kalendar-upckp-android/commit/52122fea164ae8759cca18f29678883ddfcbcc7a).

204. [Храмове свято й Псалтир](https://github.com/famous37/kalendar-upckp-android/commit/a990aeb8cce172e9dd970e6a6b74c39a61f4acc4).

205. [Спільний заголовок дати в alpha.5](https://github.com/famous37/kalendar-upckp-android/commit/a99426935d12f72bb9b5b06822bf585bbb99dfb5).

206. [Звірка посилань за п’ять років](https://github.com/famous37/kalendar-upckp-android/commit/ee2e46a2826a6b672a5d9dfab12e5c64eb148ef0).

207. Прибрано дубльований підпис стану перемикача. Збережено системне озвучення, позначку й рух повзунка. Відновлено відсутній фраґмент журналу за попередніми комітами.

208. Кнопка «Читання дня» об’єднує Писання, Псалтир і докладні настанови. Пом’яник перенесено до піктограм біля поширення. Збережено особисті дати й попередні налаштування.

209. Нижня панель браузерної версії має шість місць для шести дій. Перевірка охоплює нову піктограму пом’яника й іменин.

210. Імена прив’язано до церковної дати й дослівного запису в обох мовах. Додано чотири двомовні житія офлайн та індекс прямих посилань на українські й окремі англійські тексти. Спільні житія й описи свят не є окремими біографіями. Перевірка покриття кожної дати, ключів і меж імен.

211. На Android дотик до імені відкриває вбудоване житіє або безпосередньо сторінку видання. Для частини груп імена мають окремі дії. Прибрано повторні посилання на іменини, загальний перехід до житій і підпис під основною іконою. В історії Церкви залишено події відповідної дати.

212. Браузер відкриває житіє з імені без проміжного меню. Посилання на зовнішні видання відкриваються лише за дією користувача. Перевірка охоплює однойменних святих, перехід між роками, обидві мови та відповідність індексу в APK і вебверсії. Тестова версія 4.3.0-alpha.6.

213. Розділено додаткові групи святих, зокрема дванадцятьох апостолів і двох Мартиріїв Печерських. Доповнено спільні покликання. Перевірки враховують назву «Житія офлайн», відсутність зайвого напису біля перемикача та повторне використання рядків Android.

214. Пом’яник показує кожен запис один раз. Іменини й роковини обчислюються від вибраної дати. Дані користувача й формат резервних копій збережено. Додано посилання для новомучеників, неділь святих отців та праотців і пам’ятей церковного року.

215. Оновлено 481 адресу з перенаправленням та один недоступний запис святителя Інокентія. 1 579 адрес Благовіста звірено з мапою видання, 15 зовнішніх сторінок інших джерел перевірено окремо. Спільні житія, свята та повторні дні пам’яті не зараховано як окремих святих. Перевірка днів на 2026–2030 роки тепер виконується під час складання.

216. Уніфіковано піктограми Android і вебверсії. Перехід між датами враховує напрямок, а читання — системний масштаб і зменшення руху. Два заголовки святителя Миколая відображено без суцільних великих літер. Ключі календаря збережено.

217. Замість зовнішніх адрес 15 записів використовують місцеві ключі. Додано 30 оповідей зокрема на 1 та 8 січня й 26 грудня церковного календаря. Читач показує обидві дати та українські абзаци без меню. Окремо зберігаються 66 ранніх довідок. Підготовку матеріалів Android та вебверсії узгоджено.

218. Натискання на ім’я в Android не відкриває браузер. Додано збереження на телефон наявних статей «Благовіста» за власним вибором, із паузою та продовженням. Каталог охоплює 1 660 ключів, з них для 1 641 унікальної адреси передбачено окреме збереження. Це не кількість вбудованих житій. Додано перевірки вибраної дати й очищення текстів.

219. Копію збережених житій можна перенести з Android на інший пристрій або до браузера. У копії немає особистих даних. Вебчитач не відкриває зовнішніх сторінок. Відновлення перевіряє ключі й цілісність до запису та не виконує розмітки. Виправлено подвійне масштабування тексту в Android.

220. Розширені оповіді про Миколая, Василія, Петра Могилу, Григорія Печерського, Євареста, Константина та Єфимія. 96 унікальних вбудованих записів. Перевіряємо окремо 1 та 8 січня, 6 та 26 грудня церковного календаря. Тестова версія 4.3.0-alpha.7.

221. На 4 січня, 28 і 30 серпня розмежовано імена в довгих переліках обома мовами. Перевіряється однакова послідовність посилань у двох версіях. Перевірено розміщення джерел і збереження абзаців житія, що починаються словами «Інші святі». Річна збірка посилається на 1 667 різних сторінок для особистого читання.

222. Перевірено пакет етапу 221. Пройшли 213 модульних тестів та 62 перевірки Android без мережі. Звірено 1 000 спільних ресурсів. Додано перевірку реального покриття вбудованими текстами та кроки перенесення збірки. Повне збереження річного комплекту на фізичному телефоні залишається неперевіреним.

223. Додано пакування особистої збірки перед встановленням та побайтову перевірку APK. Відсутні статті, невідомі ключі, подвійні записи, пошкоджені абзаци та пропущені дні блокують складання. Усі три контрольні випробування пройшли, включно з вилученням житія на 29 лютого.

224. У тестовому Android 4.3.0-alpha.8 вилучено дозвіл INTERNET, механізм завантаження, меню та імпорт житій. Читач відкриває безпосередньо ресурс відповідного імені. Публічна перевірка працює з власними статтями проєкту. Параметр personalLives додає весь рік до приватного APK під час складання.

225. Додано п’ять нових українських текстів, зокрема про Закхея й нікейських отців. Доповнено переходи з рухомих свят, стояння Марії Єгипетської та перенесених служб. Збіг заголовка зі сталою пам’яттю не повторює ту саму особу нижче. Зіставлено 5 478 пар календарних днів за трьома стилями, 10 956 відображень двома мовами. У покажчику 1 691 ключ.

226. У покажчику Синаксаря доступні всі назви вбудованої збірки. Пошук за українським та англійським іменем показує розгорнуту статтю зі спільного джерела. Дати обчислюються за поточним календарним стилем. Додано випробування рухомої Неділі про Закхея та 8 січня за цивільним календарем.

227. Виправлено розпізнавання початку житія. Додано вісім українських редакцій за матеріалами Православної Церкви в Америці. Перевірено повне відновлення особистої збірки з APK без звернення до мережі. Скорочений контрольний APK відхиляється перевіркою річного видання.

228. У перевірці 1 березня 2028 року замість вимоги відображати Феодора Тирона двічі звіряємо конкретний ключ житія, наявність заголовка на екрані, одну відповідну пам’ять у джерелі і точне число решти рядків. Для решти одинадцяти днів збережено попередню перевірку.

229. Додано перевірку підпису, дозволів, незмінности програмного коду та всіх ресурсів поза збіркою житій. Окремі заголовки для двох пророків Михеїв. Упорядковано повторні пам’яті, вилучено сторонні номери виносок, довгі абзаци розділено на межах речень. Чотири контрольні перевірки пройшли.

230. Ще десять статей опрацьовано за церковними джерелами. Виправлено вибір українського тексту про Власія Кесарійського, збережено докладнішу місцеву розповідь для коротких згадок. Об’єднано повторну статтю про мученицю Агнію зі збереженням двох дат. Додано порядок відновлення особистого видання.

231. Особистий APK 4.3.0-alpha.8. Перевірено всі 366 дат, 1 691 ключ, 1 675 різних українських текстів і 3 939 переходів. Перевірено підпис, відсутність дозволу INTERNET та збіг коду з випробуваною версією. Зазначено 11 коротких пам’ятей і межі перевірки на емуляторі. Контрольні суми наведено в STATUS-NEXT.md.

232. На ресурсах підписаного особистого APK за 2024–2030 і 2099–2101 роки перевірено 21 912 відображень, 117 765 відповідностей імен і всі 366 дат. Усі 1 691 ключ і 1 675 статей досяжні з календаря. Додано відтворювану перевірку. Сам установний файл не змінювався.

234. 42 житія українською та англійською, 127 пар абзаців. Для особистого видання переклади прив’язано до змісту оригіналу. Перевірено також відновлення обох мов з APK.

235. 4.3.0-alpha.9. Читач і покажчик житій вибирають мову календаря, пошук враховує обидві назви. Окремі локальні збірки, перевірка кожної пари на пристрої та вебсторінки трьох календарних стилів.

236. Перевірки англійських і українських заголовків, мови абзаців, ключів і вмісту на 19 грудня та 14 і 21 січня. Англійський екран більше не перевіряється за українським заголовком.

### Повторна перевірка · Reproduce

Use the extracted web preview as `preview`. The final comparisons also need previews from stage 190 and alpha.2.

```sh
python3 tools/test-calendar-version.py
node tools/test-calendar-offline-packs.mjs
node tools/audit-liturgical-readers.mjs preview 2026 2030
python3 tools/test-calendar-launchers.py
python3 tools/test-calendar-languages.py
python3 -B tools/test-patristic-boundaries.py preview/data
node tools/test-calendar-backup-privacy.mjs
node tools/audit-commemorations.mjs preview
node tools/audit-offline-lives.mjs preview
python3 tools/check-bilingual-packs.py preview/data
python3 tools/check-ylt.py
node tools/test-scripture-reader.mjs preview/data
node tools/test-calendar-psalter.mjs preview/data
ART_DIR=preview/data/art node tools/test-calendar-saint-library.mjs
node tools/audit-calendar-preview.mjs preview 2026 2030
node tools/audit-day-coverage.mjs preview 2027
node tools/audit-daily-plan.mjs preview preview190 2026 2030
node tools/interop/verify-upgrade.mjs preview-alpha2 preview
```

Do not compare the new preview with a historical APK. Check files against an APK from the same source revision when packaging resumes.

## План · Scope
- 24, 16. Спільна логіка і пошук · Parity, rank coverage, reading and service filters.
- 10, 11, 22. Пом’яник, іменини та дні пам’яті · Private prayer lists, name days, commemorations, backup.
- 14, 15, 12. Рік, тиждень, порівняння стилів, пости · Year, week, calendar comparison and fasting.
- 5, 13, 17, 18, 23. Вечірній перегляд, сповіщення, віджети, вигляд дня, ICS · Evening preview, alerts, widgets, day layouts and ICS.
- 1, 7. Святе Письмо й тлумачення · Lectionary readings and authenticated patristic commentary tied to verses.
- 6, 8, 9. Синаксар, іконографія, історія · Synaxarion, icon gallery, historical dates and verified sources.
- 19, 20, 21. Друк, листівки, автономні пакети · Parish printing, shareable cards and offline packs.
- 2, 3, 4. Короткі відомості дня без розгорнутих служб · Daily references and brief rubrics only.
