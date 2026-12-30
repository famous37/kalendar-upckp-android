# Єронім Стридонський · Межі уривків / Jerome of Stridon · Excerpt boundaries

Звірено 23 прив’язки до 18 англійських читань у 17 уривках. У 12 уривках біблійна цитата охоплює частини сусідніх віршів (14 прив’язок). У решті п’яти Єронім пояснює ширший контекст або окремо розглядає інше місце того самого послання (9 прив’язок). Усі прив’язки збережено. Межі цитати в перекладі Єроніма можуть відрізнятися від поділу на вірші в читанні календаря.

All 23 links across 18 English readings were checked against the exported paragraphs and the calendar’s verse labels. Twelve excerpts quote words across verse boundaries (14 links). Five discuss a broader passage or an earlier passage of the same epistle (9 links). These are links to excerpts. They do not promise a separate explanation of every verse.

## Джерела / Sources

Біблія 3.2.0 · English translation, Historical Christian Faith · Public domain. The local pack supplies the reviewed text. Its credits identify this revision of [Galatians](https://github.com/HistoricalChristianFaith/Writings-Database/blob/5f4e75335fa5068c76a62834afbf91bd329166a4/Jerome/Commentary%20on%20Galatians.html), [Ephesians](https://github.com/HistoricalChristianFaith/Writings-Database/blob/5f4e75335fa5068c76a62834afbf91bd329166a4/Jerome/Commentary%20on%20Ephesians.html) and [Titus](https://github.com/HistoricalChristianFaith/Writings-Database/blob/5f4e75335fa5068c76a62834afbf91bd329166a4/Jerome/Commentary%20on%20Titus.html).

| Заголовок / Heading | Абзац / Paragraph | Зіставлення / Evidence |
|---|---|---|
| Gal 2:15 | 2 | Єронім стисло переказує думку Павла до 2:21. Jerome follows Paul’s argument through 2:21, ending with the meaning of Christ’s death. |
| Gal 3:14 | 1 | Прокляття й благословення. The quotation begins with the curse in 3:13 and continues into 3:14. |
| Gal 4:13 | 1 | Прохання до братів із 4:12. The appeal in 4:12 precedes the reference to illness in 4:13. |
| Gal 5:13 | 1–2 | Єронім наводить тлумачення Орігена. Jerome quotes Origen on freedom, the works of the flesh and the fruit of the Spirit through 5:23. |
| Gal 5:14 | 1 | Служіння любов’ю. The quotation starts with service through love in 5:13. |
| Gal 5:17 | 1–2 | Свобода і Закон. The discussion connects freedom in 5:13 with being led by the Spirit in 5:18. |
| Gal 5:18 | 2 | Окреме посилання на Гал. 4:4–5. Jerome quotes and interprets 4:4–5 on Christ’s birth under the Law. The title still identifies the main passage as 5:18. |
| Eph 1:8 | 1 | Багатство благодаті. The opening words conclude 1:7. |
| Eph 1:9 | 1, 3 | Мудрість і повнота часів. The quotations run from wisdom in 1:8 to the fullness of time in 1:10. |
| Eph 1:15–17 | 1 | Просвітлення очей серця. The opening quotation extends into 1:18. |
| Eph 1:21 | 1 | Праворуч Отця. The first clause belongs to 1:20. |
| Eph 2:15–18 | 1 | Зруйнована перегородка. The quoted passage begins in 2:14. |
| Eph 4:20 | 1 | Почути Христа. The second clause comes from 4:21. |
| Eph 6:18–19 | 1 | Меч духовний. The quotation starts with the sword of the Spirit in 6:17. |
| Eph 6:20 | 1 | Прохання про дар слова. The opening request comes from 6:19. |
| Tit 1:2–4 | 1 | Віра обраних. The introductory words come from 1:1. |
| Tit 1:5 | 2 | Вимоги до пресвітера та єпископа. Jerome quotes 1:6–7 when discussing appointments. |

## Перевірка / Verification

Покажчик зберігає первісний заголовок у `sourceTitle`. Видимий заголовок містить пояснення в дужках. Текст, авторство, видання, URL та нумерація віршів залишаються незмінними.

The [review file](../tools/data/jerome-boundaries.json) records one-based paragraph numbers and full SHA-256 digests of the encoded paragraph arrays. Each link pairs the verse label with the Bible reader’s book, chapter and zero-based row. The builder checks the exact link set after matching the APK’s book, verse label and text. A change to a reviewed source or disputed target stops the build for review. No extra links are generated.

Run `python3 -B tools/test-patristic-boundaries.py docs/data` after generating the offline texts. The same command accepts the path to a previous preview’s data folder for an in-memory comparison.
