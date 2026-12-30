# Церковний календар · Orthodox Church Calendar
Робоча гілка dev/calendar-next. Збірка Android має суфікс .personaltest. Стабільні APK, Google Play і Pages не оновлюються.
Development starts at Android 98f801e and web 0d3d553. Check both jobs for each exact SHA in Calendar · Android and web validation. Use one commit per stage, both languages and both clients. Never use the July KP-215 crop.

## Звідки продовжити · Resume here

- Останній перевірений код [131ed964b7bb](https://github.com/famous37/kalendar-upckp-android/commit/131ed964b7bb92d448e37bc4012f3295121d1cc3). [Результати перевірок та пакети](https://github.com/famous37/kalendar-upckp-android/actions/runs/52693851578). Збірки GitHub Actions зберігаються 14 днів. Починайте нові зміни з вершини гілки `dev/calendar-next`, щоб зберегти також останні записи перевірки.
- Start from the current branch tip, including the audit and this log. Build with the pinned Bible input and workflow from the verified commit. Include `[device]` in the commit title for Android emulator checks. Changes to the APK or site require validation on both platforms. Release signing, main and live Pages were left unchanged.
- [Перевірка · How to test](TESTING-NEXT.md). Імена та дні пам’яті вибирає користувач. Календар не призначає святим професій чи життєвих ролей.

- [Аудит усіх 24 пунктів · Full scope review](AUDIT-4.3.0-alpha.2.md). Остання тестова версія 4.3.0-alpha.2 має часткове покриття. Перед новим етапом перевірити перелік прогалин. The audit separates implementation status from successful tests.

### Наступний блок · Next work

1. Додати окремі режими священника, дяка й реґента для звірених служб та оновити формат резервної копії зі зворотною сумісністю. Build the missing service views and migrate preferences and reminders safely.
2. Звірити нумерацію віршів за виданнями. У пакеті з 901 біблійного покликання залишилося 1 українське й 14 англійських без точної відповідности. Повний список міститься в аудиті. Only introduce a verse mapping with documented edition evidence and boundary tests.
3. Розширювати синаксар і святоотцівські тлумачення. Зберігати окремі джерела кожною мовою. Distinguish a whole work linked to a reading from a direct verse commentary.
4. Доповнювати ранґи, поєднання й перенесення служб за звіреним уставом. Зберегти пояснення для варіянтів, що залежать від парафії. A complete Typikon and a full service book remain outside this alpha’s coverage.
5. Перевірити на фізичному телефоні віджети після опівночі, друк A4, сповіщення та відновлення після оновлення. Емулятор перевірено на Android 15, API 35. Test a physical Android 17 device before promoting the build. Review the 61 Android lint warnings, including localisation and accessibility.

### Пакети · SHA-256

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

### Повторна перевірка · Reproduce

Run with the extracted web preview as the first directory and the APK as the last argument to the Python checker.

```sh
node tools/audit-calendar-preview.mjs docs 2026 2030
node tools/audit-day-coverage.mjs docs 2027
python3 tools/check-bilingual-packs.py docs/data Kalendar-UPCKP-4.3.0-alpha.2.apk
```

For 2026–2030, each language has 5,478 date/style combinations and 12,636 rows with recognised Scripture references. Exact matches account for 12,626 Ukrainian and 12,496 English rows. These are occurrences, not distinct verses. Same date, fixed calendar, feast flag, artwork key, service rank and fasting degree across languages. This is a software comparison, not a liturgical peer review. The 995 shared files are the Synaxarion, Psalter, Scripture and linked commentary assets. Combined digest `4a99e50db1655340f7632d5b3302514a0acd5ac4bd67fe5ebbe490f2bcba9478`.

## План · Scope
- 24, 16. Спільна логіка і пошук · Parity, rank coverage, reading and service filters.
- 10, 11, 22. Пом’яник, іменини та дні пам’яті · Private prayer lists, name days, commemorations, backup.
- 14, 15, 12. Рік, тиждень, порівняння стилів, пости · Year, week, calendar comparison and fasting.
- 5, 13, 17, 18, 23. Вечірній перегляд, сповіщення, віджети, вигляд дня, ICS · Evening preview, alerts, widgets, day layouts and ICS.
- 1, 7. Святе Письмо й тлумачення · Lectionary readings and authenticated patristic commentary tied to verses.
- 6, 8, 9. Синаксар, іконографія, історія · Synaxarion, icon gallery, historical dates and verified sources.
- 19, 20, 21. Друк, листівки, автономні пакети · Parish printing, shareable cards and offline packs.
- 2, 3, 4. Піснеспіви й богослужіння · Verified liturgical texts, service order and rubrics.
