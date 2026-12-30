# Церковний календар · Orthodox Church Calendar
Робоча гілка dev/calendar-next. Збірка Android має суфікс .personaltest. Стабільні APK, Google Play і Pages не оновлюються.
Development starts at Android 98f801e and web 0d3d553. Check both jobs for each exact SHA in Calendar · Android and web validation. Use one commit per stage, both languages and both clients. Never use the July KP-215 crop.

[Як перевірити · How to test](TESTING-NEXT.md)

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

## План · Scope
- 24, 16. Спільна логіка і пошук · Parity, rank coverage, reading and service filters.
- 10, 11, 22. Пом’яник, іменини та дні пам’яті · Private prayer lists, name days, commemorations, backup.
- 14, 15, 12. Рік, тиждень, порівняння стилів, пости · Year, week, calendar comparison and fasting.
- 5, 13, 17, 18, 23. Вечірній перегляд, сповіщення, віджети, вигляд дня, ICS · Evening preview, alerts, widgets, day layouts and ICS.
- 1, 7. Святе Письмо й тлумачення · Lectionary readings and authenticated patristic commentary tied to verses.
- 6, 8, 9. Синаксар, іконографія, історія · Synaxarion, icon gallery, historical dates and verified sources.
- 19, 20, 21. Друк, листівки, автономні пакети · Parish printing, shareable cards and offline packs.
- 2, 3, 4. Піснеспіви й богослужіння · Verified liturgical texts, service order and rubrics.
