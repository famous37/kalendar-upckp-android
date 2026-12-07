# Комплексний аудит календарної системи

Перевірено взаємодію CalendarMath, CalendarStyle, SundayCycle, LiturgicalCalendar, TypikonRules, LectionaryCycle, FixedLectionary, ChurchDate, DateNavigation, MonthGrid, MonthPage, CalendarIndex, FeastCalculator, CalendarComparison, FeastNames, DayAppearance та LiturgicalDetails. Це аудит програмних формул, а не твердження про повну філологічну або уставну звірку.

Виправлено: валідацію днів місяця для всіх стилів; пролептичний міст java.util.GregorianCalendar (у тому числі 1582-10-10); єдині межі навігації та захист від відновлення недопустимої дати; пошук без додавання 29 лютого іншого року; калькулятор і порівняння показують усі фактичні збіги нерухомої дати в цивільному році, а не припускають один; пропуск клітинок місяця поза межами; локалізацію перенесеного Великого канону; єдине правило великого свята для позначення і уставних обмежень; повідомлення про прогалини базового лекціонарія.

Незалежний тест UniversalCalendarAudit: кожна цивільна дата 1–9999, три календарні стилі, порівняння григоріанської дати і дня тижня з java.time.LocalDate, зворотне перетворення, інваріанти Пасхалії, воскресних гласів, Євангелій і Тріоді, усі сітки місяців, пошук нерухомих дат (у т.ч. 29 лютого) для кожного року. Число перевірок і статус публікує CI, не заявляються наперед.

Залишки: повне джерельне зіставлення кожного зачала та ієрархії свят, храмові глави, осінні/зимові недільні відступки, синхронізація веб-версії. Історичний пролептичний календар не є реєстром реально відзначених свят до появи відповідної пам'яті. Григоріанська пасхалія підтримується математично; слов'янські богослужбові правила для неї не верифіковані. Android UI і емулювання потребують завершення CI; тест не замінює їх. Старі джерела збережено окремо.

## Різдвяний цикл: додаткова звірка

- Типікон, 26 грудня, друге «зри»: якщо Різдво припадає на неділю, пам’ять праведних Йосифа Обручника, Давида царя і Якова, брата Господнього, переноситься на понеділок 26 грудня. Гал. 1:11–19; Мф. 2:13–23. Контроль: 8 січня 2024 (юліанський стиль) та 26 грудня 2022 (новий стиль).
- Якщо 24 грудня припадає на суботу, Гал. 3:8–12 і Лк. 13:18–29 суботи перед Різдвом віднесено до 17 грудня. На літургії 24 грудня — Гал. 3:15–22 і Мф. 13:31–36.
- За звіреними слов’янськими богослужбовими вказівками, Євр. 1:1–12 і Лк. 2:1–20 належать вечірні навечір’я, з літургією Василія Великого в будні або окремо від літургії Іоана Золотоустого у суботу/неділю. Інші юрисдикції можуть мати відмінні приписи. Це джерельні пари, а не повна автоматична ієрархія служб.
- Регресійний тест перебирає 1–9999 рр. для юліанського і новоюліанського стилів; перевіряє всі сім днів тижня Різдва, відсутність дублювання перенесеної пам’яті та читань передсвяткової суботи. Результат тесту публікується CI; до завершення не вважається підтвердженим.

Джерела:
- https://www.oca.org/readings/daily/2022/12/26
- https://liturgikon.com/bu/2024-01-08
- https://posledovania.ru/bogosluzhebnye-ukazaniya/2024-01-06 (зокрема примітки 4, 5, 12)
- https://posledovania.ru/bogosluzhebnye-ukazaniya/2019-01-06
- https://www.myrrh-bearers.org/english/december/M12-26-Sunday.html

Потрібна окрема звірка з офіційним виданням УПЦ КП для кожної нетипової комбінації, зокрема відмінностей юрисдикцій. Браузерна версія цими змінами не оновлена.


## Ступінь посту та пастирські настанови

Додано універсальну за роками класифікацію харчового посту: без обмежень, сиропусний, риба, олія і вино, особливість Лазаревої суботи, суворий піст, Велика субота, невирішений особливий збіг. Це загальна модель на основі слов’янського Типікону (глави 32–33) і Постової Тріоді, а не однаково обов’язковий припис усіх помісних Церков. Місцеві дозволи для свят, храмові служби та окремі Маркові глави можуть змінювати ступінь; не всі такі випадки реалізовані. Для збігів Благовіщення з Пасхою і Страсною седмицею застосовуються наявні спеціальні модулі. Григоріанська пасхалія не має повної уставної верифікації.

Настанови українською й англійською: молитва, покаяння, Писання, милостиня, примирення; пастирська ікономія за віком, станом здоров’я, вагітністю, годуванням, умовами праці, доступністю їжі. Не рекомендується відмовлятися від необхідних ліків або пиття. Євхаристійний піст — окрема тема.

Джерела:
- https://www.oca.org/liturgics/outlines/fasting-fast-free-seasons-of-the-church (Типікон 32–33; The Lenten Triodion, Kallistos Ware та Mother Mary, 1978, с. 35–37)
- https://www.holycouncil.org/fasting (Критський собор 2016 р., § 8; пастирська ікономія)
- https://www.goarch.org/-/healthy-fasting-a-practice-for-all-ages
- https://www.goarch.org/-/not-by-bread-alone-fasting-today-in-the-orthodox-christian-way
- https://www.oca.org/orthodoxy/the-orthodox-faith/spirituality/prayer-fasting-and-almsgiving/fasting

## Богоявленський цикл

Велика вечірня 5 січня за слов’янським уставом: якщо з літургією Василія Великого — 1 Кор. 9:19–27; якщо окремо у суботу або неділю — 1 Кор. 10:1–4. Євангеліє Лк. 3:1–18 в обох випадках. Чин освячення води показаний окремо. Коли Різдво чи Богоявлення припадає на неділю, не виводиться рядове воскресне Євангеліє утрені як читання дня; натомість показано правило заміни святковою службою.

Джерело: А. Кашкін, «Літургіка», глава 6, § 3.3, https://azbyka.ru/otechnik/Aleksej_Kashkin/liturgika-chast-1-dvunadesjatye-nepodvizhnye-prazdniki/7_7 ; пор. https://azbyka.ru/bogosluzhenie/svyatoe-bogoyavlenie/ . У різних редакціях і юрисдикціях читання можуть відрізнятися (пор. OCA, 5 січня 2025). Новий тест охоплює 1–9999 рр. у двох православних календарних стилях. Результати CI перевіряються окремо.

Браузерна версія не синхронізована. Повна звірка всіх зачал, ступенів за днями пам’яті святих та храмових глав саме за виданнями УПЦ КП залишається незавершеною.


## Читання та устав: пріоритет служб і структуровані паремії

- Різдво, Богоявлення, Преображення, Воздвиження: святкові читання замінюють рядові; при збігу з неділею не показується рядова воскресна утреня. Стрітення і Благовіщення мають окремі правила, не прирівнюються до цих чотирьох свят.
- Для великих Богородичних свят і пам’ятей великих святих із наявними читаннями реалізовано загальне правило заміни рядових читань у будні й поєднання в неділю; повне перенесення рядових зачал на сусідні дні ще не реалізовано.
- Якщо Великі часи Різдва або Богоявлення перенесено на п’ятницю, не показуються рядові літургійні читання. Вид літургії на самі ці свята залежить від дня тижня.
- Замість розрізнених технічних повідомлень показуються читання, назва богослужіння, ступінь посту й вінчання. Якщо порядок не визначений повністю, залишається коротке застереження про богослужбовий календар парафії. Настанови щодо посту доступні окремо.
- seasonalOffice: 38 днів, 125 структурованих біблійних посилань (30 буднів Чотиридесятниці, два дні Сирного тижня, шість днів Страсної седмиці). Відновлено Іс. 48:17–49:4 і 49:6–10; додано паремії Страсної седмиці. Збережено стару транскрипцію; окремі межі зачал різняться між джерелами та системами нумерації.
- Види літургії: Василія Великого, Іоана Золотоустого, Передосвячених Дарів, часи й вечірня без повної літургії, алітургійні дні. Особливі правила Благовіщення мають пріоритет; місцеві святкові призначення не повністю автоматизовані.
- Тести для 1–9999 років обох православних календарних стилів. Нова збірка має пройти CI; браузерна версія не змінювалася.

Джерела:
- https://lib.pravmir.ru/library/readbook/2762 (Аверкій, Літургіка, порядок зачал і глава про великі свята)
- https://azbyka.org/otechnik/Aleksej_Kashkin/liturgika-chast-1-dvunadesjatye-nepodvizhnye-prazdniki/2_2
- https://www.oca.org/readings/daily/2026/01/06
- https://goarchdiocese.ca/lectionary/
- https://www.oca.org/readings/monthly/2026/02
- https://www.oca.org/readings/monthly/2026/03
- https://www.oca.org/readings/monthly/2026/04
- https://www.oca.org/liturgics/outlines/vespers-presanctified
- https://www.antiochpatriarchate.org/en/page/the-liturgy-of-the-presanctified-gifts/1019/

Не є підтвердженням повного Типікону УПЦ КП: залишаються зимові/осінні відступки, повний розв'язок Маркових і храмових глав, перенесення рядових зачал, звірка кожного місцевого святого.

## Наступна редакція без збірки (7 грудня 2026)

- Стрітення у середу або п'ятницю Сирної седмиці: загальний алгоритм виду літургії тепер повертає літургію Іоана Золотоустого, а не алітургійний день (Типікон, глава 48, 2 лютого, Маркова глава). Виправлено регресійний тест, який раніше безумовно вимагав алітургійності в ці дні.
- Неділі святих праотців і святих отців перед Різдвом: рядові читання не дублюються зі спеціальними. Перенесення вилучених рядових зачал на зимові неділі ще не реалізовано.
- Початок зимового вирівнювання буденних зачал: якщо Богоявлення в неділю або понеділок, відлік починається наступного дня; в інші дні — з понеділка після Неділі по Богоявленні. Умову наявності відступки залишено без змін. Повна недільна і суботня відступка та перевірка усіх пар зачал залишаються відкритими.
- Додано регресійні перевірки для 1–9999 рр. у двох православних календарних стилях; це охоплення тестів, а не заявлений результат виконання. Розширена до крайніх історичних років модель не є історичним богослужбовим календарем.
- Усі коміти цього етапу містять [skip ci]. Не запускалися збірка, реліз, розгортання сайту або CI-тести. Версію і підпис не змінено.

Джерела:
- https://predanie.ru/book/101747-tipikon/?chapter=chapter_54 (Типікон, 2 лютого)
- https://azbyka.ru/otechnik/Averkij_Taushev/liturgika/3_2_11 (порядок рядових та особливих зачал)
- https://azbyka.ru/otechnik/Aleksej_Kashkin/ustav-pravoslavnogo-bogosluzhenija/1_54 (зимова відступка, Типікон 7 січня, шосте «зри»)

## Лекціонарій — зимові та осінні уточнення, праотці (без збірки)

1. Зимова буденна відступка: спільний початок після Богоявлення та єдиний зворотний відлік від Неділі митаря і фарисея для Апостола й Євангелія. Попередні незалежні перевірки довжини циклів могли давати різні седмиці для двох читань. Межі індексів контролюються; окремі суботи та неділі не прирівняно до буденного повторення. Джерело: Типікон, 7 січня, 6-те «зри»; Кашкін, § 1.7.
2. Осіння відступка: додаткові суботи/неділі, де ряд Матфея вже вичерпано до початку Луки і є спеціальна воздвиженська пара, тепер не виводять окремий рядовий Апостол без рядового Євангелія. Залишається повна задача перенесення невикористаних зачал, зокрема при пізній Пасці. Для буденних повторів збережено існуючу модель, оскільки конкретний вибір повторюваних седмиць у джерелах відрізняється.
3. Неділя праотців: реалізовано взаємну перестановку рядових недільних позицій (Апостол 29-ї, Євангеліє 28-ї неділі) за Типіконом, 11 грудня, з урахуванням незалежного воздвиженського зсуву Євангелія. Фактичне відображення спеціальної пари вже реалізовано в festalWeekends. Якщо переставлена позиція збігається з іншим святом, загальні правила пріоритету діють як раніше; повний подальший перенос не завершено.
4. Додано JUnit-перевірки синхронізації індексів, додаткових воздвиженських вихідних та обміну зачал для років 1–9999 в обох православних стилях. Не виконувалися. Для пролептичних дат, особливо віддаленого новоюліанського календаря з юліанською Пасхалією, традиційна уставна застосовність залишається предметом окремої перевірки.

Джерела:
- https://azbyka.ru/otechnik/Aleksej_Kashkin/ustav-pravoslavnogo-bogosluzhenija/1_54 — § 1.7, прим. 95–101.
- https://lib.pravmir.ru/library/readbook/2762 — Аверкій, «Літургіка», порядок рядових зачал та перестановка в Неділю праотців.
- https://azbyka.ru/otechnik/Pravoslavnoe_Bogosluzhenie/o-porjadke-chtenija-evangelija-za-bozhestvennoj-liturgiej-v-svete-rekomendatsij-pomestnogo-sobora-1917-1918-gg/ — А. Андреєв, розділи 5–6, наукова реконструкція (не офіційний календар УПЦ КП).

Збірка та CI не запускалися; коміти з [skip ci]. Залишаються повна розстановка зимових суботніх і недільних зачал, перенесення на сусідні дні, джерельне зіставлення з УПЦ КП та синхронізація веб-версії.

## Перенесення рядових зачал і уточнення воздвиженської відступки (без збірки)

- Реалізовано перенесення пари Апостол/Євангеліє для восьми вже наявних у модулі replacesOrdinaryLiturgy нерухомих великих свят (1 січня, 24 та 29 червня, 15 та 29 серпня, 8 вересня, 1 жовтня, 21 листопада). Понеділок — на вівторок; вівторок–субота — на попередній день. Джерело: Кашкін, § 1.6 та § 2.3, Типікон, 1 жовтня, прим. 89, 113. Для понеділка використано практичне правило, не дослівний припис Типікону. Обмежено звичайним післяп'ятидесятницьким циклом, валідними індексами обох зачал, підтримуваними датами та сусіднім днем, у який рядові читання не скасовані. Не реалізовано каскадні перенесення, перенесення в пасхальному й тріодному циклах, повний порядок під зачало та окремі Господські свята. Український і англійський інтерфейс показують дату походження й обидва зачала в хронологічній послідовності.
- Уточнено осінні повтори за Кашкіним, § 1.7, прим. 95: замість формули 77-(start-j) застосовано індекси останніх двох седмиць (105–118); поза підтвердженим діапазоном не підставляється інше читання. У роки осінньої відступки спеціальні суботи та неділі до і після Воздвиження мають пріоритет. Це обрана слов'янська практична схема, не твердження про однаковість усіх помісних традицій.
- Розширено JUnit-перевірки перенесень на роки 1–9999 для двох православних стилів, додано два конкретні випадки (Різдво Предтечі 2008, Успіння 2025) і виправлено очікування осінніх індексів. Тести не виконано, Android і CI не запускалися.
- Зимові воскресні читання мають перерозподілятися із пропущених, не повторюватися механічно; повний розподіл для субот та неділь ще не реалізовано. Наступна задача — перевірка таблиць Андреєва та правил 26 грудня й 7 січня, включно з колізіями і віддаленими новоюліанськими датами.

Джерело: https://azbyka.ru/otechnik/Aleksej_Kashkin/ustav-pravoslavnogo-bogosluzhenija/1_58 — §§ 1.6–1.7, 2.3, примітки 88–89, 95, 100–101, 112–113.


## Псалтир і подальше уточнення лекціонарія — 2026-12-07

- Додано `PsalterCycle.java`: сім таблиць рядового читання Псалтиря (літня, зимова, великопісна, п'ята седмиця, два варіанти перенесення Великого канону, Страсна седмиця) та окремий порядок Світлої седмиці. Вечірня належить до вечора показаної цивільної дати. Порядок інтегровано в `LiturgicalDetails.java` українською та англійською. Полунощниця, полієлей, 136-й псалом та 17-та кафизма Великої суботи мають окремі приписи. Зимове закінчення розраховується за рухомим циклом, а не обмежується довільною датою березня.
- Джерело таблиць: [Типікон, гл. 17](https://azbyka.org/otechnik/Pravoslavnoe_Bogosluzhenie/tipikon/17). Варіант Благовіщення в середу п'ятої седмиці є реконструкцією за [О. Кашкіним, Постова і Цвітна Тріоді, § 6.5](https://azbyka.ru/otechnik/Aleksej_Kashkin/liturgika-chast-2-postnaja-i-tsvetnaja-triodi/4), а не прямою таблицею Типікону. Повна система храмових, місцевих і рангових святкових винятків ще не реалізована; модуль відображає рядовий устав із відомими поправками. Григоріанська пасхалія окремо не верифікована.
- Лекціонарій: додано незалежну перестановку Апостола 26-ї та Євангелія 29-ї суботи на суботу перед Різдвом; враховано перенесення цієї суботи, якщо Різдво припадає на неділю. Розширено перенесення рядової пари на чотири Господські свята (Різдво, Богоявлення, Преображення, Воздвиження), лише за наявності допустимого сусіднього дня. Складні колізії та рухомі цикли потребують окремих правил. Джерельна основа: О. Кашкін, §§ 1.7, 2.5; А. Андреєв, DOI 10.24411/2224-5391-2018-10403, § 5.2.
- Зимові вихідні: таблиці Андреєва для юліанського 532-річного циклу показують, що розподіл пропущених зачал залежить від двох послідовних Пасх; необхідна окрема перевірена модель субот і неділь, а не екстраполяція буденної відступки. Перенесення на новоюліанський нерухомий календар потребує незалежної перевірки.
- Незалежна перевірка JavaScript: прочитані з репозиторію сім таблиць Псалтиря мають по 7 рядків і 6 богослужбових позицій; усі 222 числові входження кафизм належать діапазону 1–20. Незалежний календарний розрахунок охопив 19 998 комбінацій року й двох стилів (1–9999), 99 990 перевірок зміщення дня тижня, 398 випадків Благовіщення в середу та 456 у четвер п'ятої седмиці. Це перевірка структури й календарних формул, не виконання Java/JUnit і не повна верифікація літургійного змісту.
- Додано `PsalterCycleTest.java` та розширено `LectionaryCycleTest.java`. JUnit і Android не запускалися. Усі зміни збережено з [skip ci]; реліз, підпис і браузерна версія не змінювалися.


## Прокимни, алилуарії, причасні та вечірня — 2026-12-07

- Додано `LiturgyChants.java` з 8 воскресними та 6 седмичними рядами, окремими призначеннями Пасхи й Світлої седмиці, неділь Цвітної Тріоді, Вознесіння, П'ятидесятниці, Святого Духа, Лазаревої суботи, Входу Господнього, Хрестопоклонної неділі, вибраних поминальних субот, Феодора Тирона, Акафіста, Різдва, Богоявлення, Преображення та Воздвиження. Для звичайної Передосвяченої — причасний Пс. 33:9.
- Додано основний седмичний ряд вечірніх прокимнів, великі прокимни Світлої седмиці та окремих свят і чергування недільних вечірніх великих прокимнів у Великому пості. Вечірня стосується вечора показаної цивільної дати. Змінні прокимни паремій, особливі вечірні служби Страсної седмиці та Благовіщення не замінено звичайними.
- Виведення українською й англійською в `LiturgicalDetails.java`; гласи, посилання на стихи та причасні. Нумерація Псалтиря за LXX з надписаннями. Це посилання, не повний текст співів. Джерельна основа: богослужбовий Апостол, Часослов, Постова й Цвітна Тріоді; контроль за матеріалами OCA (https://www.oca.org/liturgics та https://www.oca.org/readings).
- Обмеження: не повний набір співів Мінеї, храмових і місцевих служб; не всі комбіновані призначення, утренні прокимни та рядові дні до/після великих свят покрито. Застосовність до всіх крайніх пролептичних дат і точність кожного біблійного стиха ще потребують окремої звірки. Григоріанська пасхалія не верифікована.
- Структурна перевірка JavaScript прочитаного з GitHub коду: 39 літургійних і 14 вечірніх явно записаних рядків, допустимі гласи 1–8, синтаксис біблійних посилань. Незалежна формула спільної юліанської пасхалії: 19 998 комбінацій року та двох календарних стилів, 239 976 перевірок днів тижня для 6 вечорів Світлої седмиці та 6 великопісних неділь; без помилок. Це не запуск Java і не підтвердження всіх уставних призначень.
- Додано `LiturgyChantsTest.java`; JUnit не запускався. Збірка, реліз, підпис, веб-версія не змінювалися. Коміти [skip ci].


## Тропарі й кондаки — 2026-12-07

- Додано `HymnCycle.java`: 47 унікальних записів, 39 тропарів та 45 кондаків (84 тексти, 168 українських і англійських текстових полів). Незалежні робочі переклади давніх церковнослов'янських текстів, не офіційно затверджена редакція УПЦ КП, не повна філологічна звірка і не повний порядок співів на конкретному богослужінні.
- Охоплено вісім гласів, Пасху й усі дванадесяті свята, Лазареву суботу, підготовчі та п'ять великопісних неділь, основні неділі Цвітної Тріоді, Переполовення та його віддання, седмичні співи, поминальні суботи. У Вербну неділю обидва тропарі, у неділю мироносиць три тропарі й кондак; окремий день перенесеної служби Стрітення. Григоріанська пасхалія виключена з автоматичних призначень. Не охоплено весь місяцеслов, усю Страсну седмицю, передсвята та післясвята і всі Маркові та храмові комбінації. На складних збігах тексти є добіркою для читання, не повним приписом порядку виконання.
- Інтегровано в `LiturgicalDetails.java` двома мовами. Окремо виправлено глас алилуарія Світлої середи (3), видалено непідтверджений додатковий прокимен Світлої п'ятниці в основному слов'янському порядку; додано пасхальний причасний у відповідні неділі та призначення Переполовення, отців I Собору та Всіх святих. Виправлено прокимен і причасний Преображення. Ще потрібна звірка кожного посилання з нумерацією Псалтиря й усіх місцевих винятків.
- Структурний JavaScript-аудит фактичного збереженого коду: 47 унікальних ідентифікаторів, 39 пар перекладів тропарів, 45 пар перекладів кондаків; обидві мовні версії наявні, допустимі гласи 1–8, нуль лише для відсутнього виду співу. Додано `HymnCycleTest.java` із перевірками років 1–9999 для двох православних календарних стилів; Java/JUnit і Android не запускалися.
- Джерела: давні тексти Октоїха та Мінеї в https://azbyka.ru/otechnik/Pravoslavnoe_Bogosluzhenie/polnyj-troparion-tom-2/5 ; Загальна Мінея, глава 31, https://azbyka.ru/otechnik/Pravoslavnoe_Bogosluzhenie/mineja-obshaja/31 ; Служебник, додатки до місяцеслова, https://azbyka.ru/otechnik/Pravoslavnoe_Bogosluzhenie/sluzhebnik-skan-2003g-is/15 ; К. Нікольський, Цвітна Тріодь, https://azbyka.ru/otechnik/Konstantin_Nikolskij/rukovodstvo-k-izucheniyu-bogosluzhenija-pravoslavnoj-tserkvi/14 ; контроль структури https://www.oca.org/liturgics/outlines/definitions-and-sources .
- Збірки, реліз, підпис і браузерна версія не змінювалися; усі коміти з [skip ci].

## Great Week and festal hymn expansion (2026-12-07)

- Great Week: six dates at Paschal offsets −6 through −1, nine new bilingual records. Bridegroom troparion and individual kontakia for Monday–Wednesday; Thursday and Friday propers; three Saturday troparia and Saturday kontakion. The shared resurrectional tone 2 text is reused rather than copied. On Annunciation coincidence, both sets are presented as reading material, not as a prescribed liturgical sequence.
- Standard afterfeast windows: Theophany Jan 7–14, Transfiguration Aug 7–13, Dormition Aug 16–23, Nativity of the Theotokos Sep 9–12, Cross Sep 15–21, Entrance Nov 22–25, Nativity Dec 26–31; Ascension Pascha+40 through +47 and Pentecost +51 through +55. Meeting derives its service window from MeetingCycle; the memorial Saturday exclusion is preserved.
- Selected forefeast propers: Jan 2–4, Aug 5 and 14, Sep 7, Dec 20, and Meeting's calculated forefeast. Do not extend these texts to other dates without checking the Menaion. Separate Nativity/ Theophany eve variants, other forefeasts, Annunciation complex combinations and complete service ordering remain open.
- Structural source scan: 62 unique Pair IDs, 50 troparion fields, 57 kontakion fields, 214 non-empty localized text fields, no duplicate IDs or invalid tone/translation field combinations. Counts are records, not distinct hymn strings.
- Added JUnit coverage for the six Great Week dates, standard festal windows and selected forefeasts. The existing year loop (1–9999, both Orthodox styles) now checks bilingual Great Week output. These tests have not been executed; no Android build or release was made in this pass.
- Source texts: traditional Slavonic Lenten Triodion and Menaion, independently translated into Ukrainian and English; not a promulgated service edition. Cross-reference: [Triodion propers](https://azbyka.ru/bogosluzhenie/tropari-i-kondaki-iz-triodi-postnoj/), [Great Week in the Ukrainian prayer book](https://parafia.org.ua/biblioteka/molytvy/pravoslavnyj-molytoslov/tropari-kondaky-molytvy-i-styhy-z-triodi-postnoji-i-tsvitnoji/), [Menaion propers](https://azbyka.ru/bogosluzhenie/tropari-i-kondaki-prazdnikov/), [Shimansky, Liturgics, festal cycles](https://azbyka.ru/otechnik/Germogen_Shimanskij/liturgika/1), [OCA parish afterfeast list](https://churchmotherofgod.org/terminologies/afterfeast/).

## Menaion reading corpus and additional forefeasts (2026-12-07)

- Added MenaionHymns.java: 17 named fixed-commemoration records across 18 distinct month/day keys, including Circumcision and Basil on the same day, and explicit labels for the additional commemorations of John the Theologian and John Chrysostom.
- Includes the Kyivan saints Theodosius, Volodymyr and Borys/Hlib. Historical Rus terminology is retained in the reading translations. Independent translations from traditional Slavonic originals; not a promulgated UOC-KP edition. Full philological collation remains open.
- LiturgicalDetails.java displays these fixed-date devotional hymns separately from the selected hymns of the service cycle. This separation avoids representing the fixed commemoration as an automatically scheduled service on a conditional transfer date.
- Added distinct eves for Nativity and Theophany, forefeasts of Annunciation, Entrance and Cross. Cross forefeast currently contains only the attested troparion; no invented kontakion. Annunciation forefeast is suppressed during the existing Great Week/Bright Week guard; complex coincidence remains for a dedicated Mark chapter implementation.
- Corrected the Three Hierarchs invocation grammar, the attested Orthodox variant for George, Basil's precepts, Andrew's invocation and closing petitions in Volodymyr's hymns.
- Structural scan of both persisted files: 84 unique Pair IDs, 72 troparion fields, 78 kontakion fields, 300 nonempty localized text fields; no duplicated IDs, missing language counterparts or invalid tones. Counts denote records/fields, not unique hymn strings.
- Added MenaionHymnsTest and extended HymnCycleTest. The all-year fixed date loop targets years 1–9999 and both Orthodox calendar styles. JUnit and Android compilation have not been run. No stable release or signing changes.
- Sources consulted: [traditional festal Menaion texts](https://azbyka.ru/bogosluzhenie/tropari-i-kondaki-prazdnikov/), [historical collection of saint hymns](https://azbyka.ru/otechnik/Feofan_Adamenko/sbornik-sutochnykh-tserkovnykh-sluzhb/5), [Three Hierarchs](https://azbyka.ru/otechnik/Nikolaj_Zajonchkovskij/molitvy-i-pesnopenija-pravoslavnogo-molitvoslova-dlja-mirjan-s-perevodom-na-russkij-jazyk-ob-jasnenijami-i-primechanijami/6), [Entrance forefeast](https://azbyka.ru/otechnik/Mihail_Skaballanovich/vvedenie-vo-hram-presvjatye-bogoroditsy/3), [Cross forefeast](https://azbyka.ru/kliros/posledovanie-tekst-sluzhby-26-sentyabrya-2026-subbota-predprazdnstvo-vozdvizheniya-kresta-gospodnya-pamyat-obnovleniya-hrama-voskreseniya-hristova/), [Ukrainian Hours](https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/chasoslov/tropari-kondaky-velykyh-svyatyh/), [Theodosius](https://azbyka.ru/worships/?action=download&date=2025-05-16), [Volodymyr](https://azbyka.ru/days/sv-vel-kn-vladimir-v-kreshchenii-vasilij), [Borys and Hlib](https://azbyka.ru/otechnik/Dmitrij_Rostovskij/zhitija-svjatykh/388). Source consultation is selective, not an independent review of every line.

## Common Menaion and individual propers (2026-12-07)

- CommonMenaion.java provides 12 independent bilingual templates based on the traditional Slavonic Common Menaion, with explicit nominative, genitive and vocative Ukrainian name forms and English name substitutions. No inference from calendar title substrings. Separate UI section for general reference hymns, not prescribed daily liturgical ordering.
- Initially 21 explicit date mappings; three replaced by individual propers for Seraphim (January 2 and July 19) and Demetrius (October 26). Also added individual hymns for the Synaxis (January 7) and Beheading (August 29) of John the Baptist, preserving their distinct kontakion tones 6 and 5. Final common mappings: 18; individual records: 21 (23 distinct fixed dates); combined: 41 distinct fixed dates.
- Structural scan of persisted HymnCycle, MenaionHymns and CommonMenaion: 100 unique record/template IDs, 88 troparion fields, 94 kontakion fields, 364 localized nonempty text fields; no invalid tone/translation combinations, duplicate IDs, common/individual date overlap or missing required name forms. Counts are fields, not unique hymn strings.
- CommonMenaionTest checks template integrity, name substitution, exact fixed-date assignments in both Orthodox styles over years 1–9999, and disjointness from individual propers. MenaionHymnsTest extended for new commemorations. JUnit and Android compilation not run. No stable release/signing/browser changes.
- Primary traditional texts: [Common Menaion](https://azbyka.ru/otechnik/Pravoslavnoe_Bogosluzhenie/mineja-obshaja/), [common troparia and kontakia, Slavonic column](https://azbyka.ru/bogosluzhenie/tropari-i-kondaki-obshhie/), [Seraphim](https://azbyka.ru/days/sv-serafim-sarovskij), [Demetrius](https://azbyka.ru/days/prazdnik-vmch-dimitrija-solunskogo-fessalonikijskogo-ok-306), [Beheading](https://azbyka.ru/days/prazdnik-useknovenie-glavy-proroka-predtechi-i-krestitelja-gospodnja-ioanna), [Synaxis](https://azbyka.ru/days/prazdnik-sobor-proroka-predtechi-i-krestitelja-gospodnja-ioanna). Independent reading translations, not a promulgated service edition; full philological collation remains open.
