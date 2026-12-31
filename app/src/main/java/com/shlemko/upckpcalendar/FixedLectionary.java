package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;

/** Fixed Menaion readings, distinct from the ordinary and Paschal cycles.
 * Source locators in audit/FIXED_LECTIONARY.md. Service transfers are candidates
 * when the governing Mark chapter provides alternatives. No automatic rank inference.
 */
final class FixedLectionary {
    static final class Entry {
        final int key; final String uk,en,matins,apostle,gospel,transfer;
        Entry(int key,String uk,String en,String matins,String apostle,String gospel,String transfer){
            this.key=key;this.uk=uk;this.en=en;this.matins=matins;this.apostle=apostle;this.gospel=gospel;this.transfer=transfer;
        }
        String title(boolean english){return english?en:uk;}
    }
    static final Entry[] ENTRIES={
        new Entry(101, "Обрізання Господнє", "Circumcision of the Lord", "", "Col 2:8-12", "Lk 2:20-21,40-52", ""),
        new Entry(101, "Святитель Василій Великий", "St Basil the Great", "Jn 10:1-9", "Heb 7:26-8:2", "Lk 6:17-23", ""),
        new Entry(106, "Богоявлення", "Theophany", "Mk 1:9-11", "Tit 2:11-14,3:4-7", "Mt 3:13-17", ""),
        new Entry(107, "Собор Іоана Предтечі", "Synaxis of St John the Baptist", "", "Acts 19:1-8", "Jn 1:29-34", ""),
        new Entry(130, "Три святителі", "Three Hierarchs", "Jn 10:9-16", "Heb 13:7-16", "Mt 5:14-19", "HIERARCHS"),
        new Entry(202, "Стрітення Господнє", "Meeting of the Lord", "Lk 2:25-32", "Heb 7:7-17", "Lk 2:22-40", "MEETING"),
        new Entry(224, "Перше і друге знайдення глави Предтечі", "First and Second Finding of the Baptist’s Head", "Lk 7:17-30", "2Cor 4:6-15", "Mt 11:2-15", "FORERUNNER"),
        new Entry(309, "Сорок Севастійських мучеників", "Forty Martyrs of Sebaste", "Lk 21:12-19", "Heb 12:1-10", "Mt 20:1-16", "MARTYRS"),
        new Entry(325, "Благовіщення Пресвятої Богородиці", "Annunciation", "Lk 1:39-49,56", "Heb 2:11-18", "Lk 1:24-38", ""),
        new Entry(423, "Великомученик Юрій", "Great Martyr George", "Lk 12:2-12", "Acts 12:1-11", "Jn 15:17-16:2", "GEORGE"),
        new Entry(508, "Апостол Іоан Богослов", "Apostle John the Theologian", "Jn 21:15-25", "1Jn 1:1-7", "Jn 19:25-27,21:24-25", "JOHN"),
        new Entry(509, "Перенесення мощей святителя Миколая", "Translation of the relics of St Nicholas", "Jn 10:1-9", "Heb 13:17-21", "Lk 6:17-23", ""),
        new Entry(525, "Третє знайдення глави Предтечі", "Third Finding of the Baptist’s Head", "Lk 7:17-30", "2Cor 4:6-15", "Mt 11:2-15", "THIRD_FINDING"),
        new Entry(624, "Різдво Іоана Предтечі", "Nativity of St John the Baptist", "Lk 1:24-25,57-68,76,80", "Rom 13:12-14:4", "Lk 1:5-25,57-68,76,80", ""),
        new Entry(629, "Апостоли Петро і Павло", "Apostles Peter and Paul", "Jn 21:15-25", "2Cor 11:21-12:9", "Mt 16:13-19", ""),
        new Entry(630, "Собор дванадцятьох апостолів", "Synaxis of the Twelve Apostles", "", "1Cor 4:9-16", "Mk 3:13-19", ""),
        new Entry(720, "Пророк Ілля", "Prophet Elijah", "", "Jas 5:10-20", "Lk 4:22-30", ""),
        new Entry(801, "Винесення чесних древ Хреста", "Procession of the Precious Cross", "", "1Cor 1:18-24", "Jn 19:6-11,13-20,25-28,30-35", ""),
        new Entry(806, "Преображення Господнє", "Transfiguration", "Lk 9:28-36", "2Pet 1:10-19", "Mt 17:1-9", ""),
        new Entry(815, "Успіння Пресвятої Богородиці", "Dormition", "Lk 1:39-49,56", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(816, "Перенесення Нерукотворного образу Спасителя", "Translation of the Image Not Made by Hands", "Lk 9:51-56,10:22-24", "Col 1:12-18", "Lk 9:51-56,10:22-24", ""),
        new Entry(829, "Усікновення глави Іоана Предтечі", "Beheading of St John the Baptist", "Mt 14:1-13", "Acts 13:25-32", "Mk 6:14-30", ""),
        new Entry(901, "Церковне новоліття", "Beginning of the Indiction", "", "1Tim 2:1-7", "Lk 4:16-22", ""),
        new Entry(908, "Різдво Пресвятої Богородиці", "Nativity of the Theotokos", "Lk 1:39-49,56", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(914, "Воздвиження Хреста Господнього", "Exaltation of the Cross", "Jn 12:28-36", "1Cor 1:18-24", "Jn 19:6-11,13-20,25-28,30-35", ""),
        new Entry(923, "Зачаття Іоана Предтечі", "Conception of St John the Baptist", "", "Gal 4:22-31", "Lk 1:5-25", ""),
        new Entry(926, "Переставлення апостола Іоана Богослова", "Repose of Apostle John the Theologian", "Jn 21:15-25", "1Jn 4:12-19", "Jn 19:25-27,21:24-25", ""),
        new Entry(1001, "Покрова Пресвятої Богородиці", "Protection of the Theotokos", "Lk 1:39-49,56", "Heb 9:1-7", "Lk 10:38-42,11:27-28", ""),
        new Entry(1108, "Собор архістратига Михаїла", "Synaxis of Archangel Michael", "", "Heb 2:2-10", "Lk 10:16-21", ""),
        new Entry(1121, "Введення в храм Пресвятої Богородиці", "Entrance of the Theotokos", "Lk 1:39-49,56", "Heb 9:1-7", "Lk 10:38-42,11:27-28", ""),
        new Entry(1206, "Святитель Миколай Чудотворець", "St Nicholas the Wonderworker", "Jn 10:9-16", "Heb 13:17-21", "Lk 6:17-23", ""),
        new Entry(1225, "Різдво Христове", "Nativity of Christ", "Mt 1:18-25", "Gal 4:4-7", "Mt 2:1-12", ""),
        new Entry(1226, "Собор Пресвятої Богородиці", "Synaxis of the Theotokos", "", "Heb 2:11-18", "Mt 2:13-23", ""),
        new Entry(102, "Преподобний Серафим Саровський", "Venerable Seraphim of Sarov", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(111, "Преподобний Феодосій Великий", "Venerable Theodosius the Great", "", "2Cor 4:6-15", "Mt 11:27-30", ""),
        new Entry(117, "Преподобний Антоній Великий", "Venerable Anthony the Great", "", "Heb 13:17-21", "Lk 6:17-23", ""),
        new Entry(120, "Преподобний Євфимій Великий", "Venerable Euthymius the Great", "", "Heb 13:17-21", "Lk 6:17-23", ""),
        new Entry(125, "Святитель Григорій Богослов", "St Gregory the Theologian", "", "1Cor 12:7-11", "Jn 10:9-16", ""),
        new Entry(127, "Перенесення мощей святителя Іоана Золотоустого", "Translation of the relics of St John Chrysostom", "", "Heb 7:26-8:2", "Jn 10:9-16", ""),
        new Entry(705, "Преподобний Афанасій Афонський", "Venerable Athanasius of Athos", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(715, "Рівноапостольний князь Володимир", "Equal-to-the-Apostles Prince Volodymyr", "Jn 10:9-16", "Gal 1:11-19", "Jn 10:1-9", ""),
        new Entry(719, "Преподобний Серафим Саровський (знайдення мощей)", "Venerable Seraphim of Sarov (uncovering of relics)", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(724, "Благовірні князі Борис і Гліб", "Right-believing Princes Borys and Hlib", "", "Rom 8:28-39", "Jn 15:17-16:2", ""),
        new Entry(725, "Успіння праведної Анни", "Dormition of Righteous Anna", "", "Gal 4:22-31", "Lk 8:16-21", ""),
        new Entry(727, "Великомученик Пантелеймон", "Great Martyr Panteleimon", "", "2Tim 2:1-10", "Jn 15:17-16:2", ""),
        new Entry(1018, "Апостол і євангеліст Лука", "Apostle and Evangelist Luke", "", "Col 4:5-9,14,18", "Lk 10:16-21", ""),
        new Entry(1023, "Апостол Яків, брат Господній", "Apostle James, the Brother of the Lord", "", "Gal 1:11-19", "Mt 13:54-58", ""),
        new Entry(1026, "Великомученик Димитрій Солунський", "Great Martyr Demetrius of Thessalonica", "", "2Tim 2:1-10", "Jn 15:17-16:2", ""),
        new Entry(425, "Апостол і євангеліст Марко", "Apostle and Evangelist Mark", "Lk 10:1-15", "1Pet 5:6-14", "Mk 6:7-13", ""),
        new Entry(430, "Апостол Яків Зеведеїв", "Apostle James son of Zebedee", "Jn 21:15-25", "Acts 12:1-11", "Lk 5:1-11", ""),
        new Entry(503, "Преподобний Феодосій Києво-Печерський", "Venerable Theodosius of the Kyiv Caves", "Lk 6:17-23", "Heb 13:7-16", "Mt 11:27-30", ""),
        new Entry(611, "Апостоли Варфоломій і Варнава", "Apostles Bartholomew and Barnabas", "Jn 21:15-25", "Acts 11:19-26,29-30", "Lk 10:16-21", ""),
        new Entry(619, "Апостол Юда, брат Господній", "Apostle Jude, brother of the Lord", "", "Jude 1:1-10", "Jn 14:21-24", ""),
        new Entry(801, "Сім мучеників Маккавеїв", "Seven Maccabean Martyrs", "", "Heb 11:33-12:2", "Mt 10:32-36,11:1", ""),
        new Entry(823, "Віддання Успіння Пресвятої Богородиці", "Leave-taking of the Dormition", "", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(901, "Преподобний Симеон Стовпник", "Venerable Simeon the Stylite", "", "Col 3:12-16", "Mt 11:27-30", ""),
        new Entry(912, "Віддання Різдва Пресвятої Богородиці", "Leave-taking of the Nativity of the Theotokos", "", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(913, "Оновлення храму Воскресіння Христового в Єрусалимі", "Dedication of the Church of the Resurrection in Jerusalem", "", "Heb 3:1-4", "Mt 16:13-18", ""),
        new Entry(925, "Преподобний Сергій Радонезький", "Venerable Sergius of Radonezh", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(1113, "Святитель Іоан Золотоустий", "St John Chrysostom", "", "Heb 7:26-8:2", "Jn 10:9-16", ""),
        new Entry(1114, "Апостол Филип", "Apostle Philip", "Mt 9:1-8", "1Cor 4:9-16", "Jn 1:43-51", ""),
        new Entry(1116, "Апостол і євангеліст Матфей", "Apostle and Evangelist Matthew", "Mt 9:1-8", "1Cor 4:9-16", "Mt 9:9-13", ""),
        new Entry(1123, "Благовірний князь Олександр Невський", "Right-believing Prince Alexander Nevsky", "Mt 11:27-30", "Gal 5:22-6:2", "Mt 11:27-30", ""),
        new Entry(1125, "Віддання Введення в храм Пресвятої Богородиці", "Leave-taking of the Entrance of the Theotokos", "", "Heb 9:1-7", "Lk 10:38-42,11:27-28", ""),
        new Entry(1130, "Апостол Андрій Первозваний", "Apostle Andrew the First-called", "Mt 4:18-23", "1Cor 4:9-16", "Jn 1:35-51", ""),
        new Entry(1205, "Преподобний Сава Освячений", "Venerable Sabbas the Sanctified", "Lk 6:17-23", "Gal 5:22-6:2", "Mt 11:27-30", ""),
        new Entry(1227, "Апостол, первомученик і архідиякон Стефан", "Apostle, Protomartyr and Archdeacon Stephen", "", "Acts 6:8-15,7:1-5,47-60", "Mt 21:33-42", ""),
        // Fixed commemorations attested in both UOC-KP 2018 and 2019 calendars.
        new Entry(112, "Святитель Сава Сербський", "St Sava of Serbia", "", "Heb 7:26-8:2", "Jn 10:9-16", ""),
        new Entry(114, "Рівноапостольна Ніна, просвітителька Грузії", "Equal-to-the-Apostles Nina, Enlightener of Georgia", "", "1Cor 4:9-16", "Mt 25:1-13", ""),
        new Entry(116, "Поклоніння оковам апостола Петра", "Veneration of the Chains of Apostle Peter", "", "Acts 12:1-11", "Jn 21:15-25", ""),
        new Entry(502, "Перенесення мощей благовірних князів Бориса і Гліба", "Translation of the relics of Princes Borys and Hlib", "Lk 21:12-19", "Rom 8:28-39", "Jn 15:17-16:2", ""),
        new Entry(708, "Великомученик Прокопій", "Great Martyr Procopius", "", "2Tim 2:1-10", "Mt 10:37-11:1", ""),
        new Entry(710, "Преподобний Антоній Києво-Печерський", "Venerable Anthony of the Kyiv Caves", "Mt 11:27-30", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(710, "Покладення чесної ризи Господа Ісуса Христа", "Deposition of the Precious Robe of our Lord Jesus Christ", "Mt 27:27-32", "1Cor 1:18-24", "Mk 15:16-32", ""),
        new Entry(711, "Рівноапостольна княгиня Ольга", "Equal-to-the-Apostles Princess Olha", "Mt 25:1-13", "2Cor 6:1-10", "Lk 7:36-50", ""),
        new Entry(722, "Рівноапостольна Марія Магдалина", "Equal-to-the-Apostles Mary Magdalene", "", "1Cor 9:2-12", "Lk 8:1-3", ""),
        new Entry(802, "Перенесення мощей первомученика Стефана", "Translation of the relics of Protomartyr Stephen", "", "Acts 6:8-7:5,47-60", "Mt 21:33-42", ""),
        new Entry(809, "Апостол Матфій", "Apostle Matthias", "Mt 9:1-8", "Acts 1:12-17,21-26", "Lk 9:1-6", ""),
        new Entry(825, "Перенесення мощей апостола Варфоломія та апостол Тит", "Translation of the relics of Apostle Bartholomew and Apostle Titus", "", "Tit 1:1-4,2:15-3:3,12-13,15", "Mt 5:14-19", ""),
        new Entry(904, "Знайдення мощей святителя Іоасафа Білгородського", "Uncovering of the relics of St Joasaph of Belgorod", "", "Heb 13:17-21", "Jn 10:9-16", ""),
        new Entry(921, "Знайдення мощей святителя Димитрія Ростовського", "Uncovering of the relics of St Demetrius of Rostov", "Jn 10:1-9", "Heb 7:26-8:2", "Jn 10:9-16", ""),
        new Entry(928, "Собор преподобних отців Києво-Печерських у Ближніх печерах", "Synaxis of the Venerable Fathers of the Kyiv Caves in the Near Caves", "", "2Cor 4:6-15", "Lk 6:17-23", ""),
        new Entry(1003, "Священномученик Діонісій Ареопагіт", "Hieromartyr Dionysius the Areopagite", "", "Acts 17:16-34", "Mt 13:44-54", ""),
        new Entry(1006, "Апостол Фома", "Apostle Thomas", "Mt 9:1-8", "1Cor 4:9-16", "Jn 20:19-31", ""),
        new Entry(1009, "Апостол Яків Алфеїв", "Apostle James son of Alphaeus", "Jn 21:15-25", "1Cor 4:9-16", "Mt 13:54-58", ""),
        new Entry(1115, "Преподобний Паїсій Величковський", "Venerable Paisius Velichkovsky", "Mt 11:27-30", "Heb 13:7-16", "Lk 6:17-23", ""),
        new Entry(1124, "Великомучениця Катерина", "Great Martyr Catherine", "", "Eph 6:10-17", "Lk 21:12-19", ""),
        new Entry(1201, "Праведний Філарет Милостивий", "Righteous Philaret the Merciful", "", "Col 3:12-16", "Lk 6:31-36", ""),
        new Entry(1210, "Святитель Іоасаф Білгородський", "St Joasaph of Belgorod", "", "Heb 7:26-8:2", "Jn 10:9-16", ""),
        new Entry(1212, "Святитель Спиридон Тримифунтський", "St Spyridon of Trimythous", "", "Heb 13:17-21", "Lk 6:17-23", ""),
        new Entry(1213, "Мученики Євстратій, Авксентій, Євгеній, Мардарій та Орест", "Martyrs Eustratius, Auxentius, Eugene, Mardarius and Orestes", "", "Eph 6:10-17", "Lk 21:12-19", ""),
        new Entry(1221, "Святитель Петро, митрополит Київський і всієї Руси", "St Peter, Metropolitan of Kyiv and All Rus’", "", "Heb 7:26-8:2", "Lk 6:17-23", ""),
        new Entry(1222, "Великомучениця Анастасія Узорішительниця", "Great Martyr Anastasia the Deliverer from Bonds", "", "Gal 3:23-29", "Lk 7:36-50", ""),
        new Entry(1228, "Мученики Нікомидійські", "Martyrs of Nicomedia", "", "Rom 8:3-9", "Lk 10:19-21", ""),
        new Entry(1229, "Вифлеємські немовлята-мученики", "Holy Innocents of Bethlehem", "", "2Cor 5:15-21", "Mt 2:13-23", ""),
        // Pairs attested in both historical UOC-KP calendars (2018 and 2019).
        new Entry(501, "Священномученик Макарій, митрополит Київський", "Hieromartyr Macarius, Metropolitan of Kyiv", "Jn 10:1-9", "Heb 13:7-16", "Lk 6:17-23", ""),
        new Entry(626, "Тихвинська ікона Божої Матері", "Tikhvin Icon of the Mother of God", "", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(702, "Покладення ризи Пресвятої Богородиці у Влахерні", "Deposition of the Robe of the Theotokos at Blachernae", "", "Heb 9:1-7", "Lk 10:38-42,11:27-28", ""),
        new Entry(723, "Почаївська ікона Божої Матері", "Pochaiv Icon of the Mother of God", "", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(728, "Смоленська ікона Божої Матері «Одигітрія»", "Smolensk Icon of the Mother of God, Hodegetria", "", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(814, "Перенесення мощей преподобного Феодосія Києво-Печерського", "Translation of the relics of Venerable Theodosius of the Kyiv Caves", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(826, "Стрітення Вишгородської (Володимирської) ікони Божої Матері", "Meeting of the Vyshhorod (Vladimir) Icon of the Mother of God", "", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(828, "Знайдення мощей преподобного Іова Почаївського", "Uncovering of the relics of Venerable Job of Pochaiv", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(831, "Покладення пояса Пресвятої Богородиці", "Deposition of the Cincture of the Theotokos", "", "Heb 9:1-7", "Lk 10:38-42,11:27-28", ""),
        new Entry(902, "Преподобні Антоній і Феодосій Києво-Печерські", "Venerable Anthony and Theodosius of the Kyiv Caves", "Mt 11:27-30", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(905, "Пророк Захарія і праведна Єлисавета", "Prophet Zechariah and Righteous Elizabeth", "", "Heb 6:13-20", "Mt 23:29-39", ""),
        new Entry(924, "Преподобний Феодосій Манявський", "Venerable Theodosius of Maniava", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
        new Entry(1005, "Собор святителів Київських та Московських", "Synaxis of the Holy Hierarchs of Kyiv and Moscow", "", "Heb 13:17-21", "Mt 5:14-19", ""),
        new Entry(1022, "Казанська ікона Божої Матері", "Kazan Icon of the Mother of God", "", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(1104, "Святитель Павло (Конюшкевич), митрополит Тобольський", "St Paul (Koniushkevych), Metropolitan of Tobolsk", "", "Heb 7:26-8:2", "Jn 10:9-16", ""),
        // Jan 4 and May 21: historical UOC-KP appointments; Feb 5 retains the
        // distinctive beginning of Hebrews in both UOC-KP 2018/2019 editions.
        // Constantine and Helen: complete Acts 26 passage in the independent OCA index.
        new Entry(104, "Собор сімдесятьох апостолів", "Synaxis of the Seventy Apostles", "", "Rom 8:2-13", "Lk 10:1-15", ""),
        new Entry(205, "Святитель Феодосій Чернігівський", "St Theodosius of Chernihiv", "Jn 10:1-9", "Heb 7:25-8:2", "Jn 10:9-16", ""),
        new Entry(521, "Вишгородська (Володимирська) ікона Божої Матері", "Vyshhorod (Vladimir) Icon of the Mother of God", "Lk 1:39-49,56", "Phil 2:5-11", "Lk 10:38-42,11:27-28", ""),
        new Entry(521, "Рівноапостольні Константин і Єлена", "Equal-to-the-Apostles Constantine and Helen", "", "Acts 26:1-5,12-20", "Jn 10:1-9", ""),
        // UOC-KP 2018/2019 and independent service directions for 3 August.
        new Entry(803, "Преподобний Антоній Римлянин, Новгородський чудотворець", "Venerable Anthony the Roman, Wonderworker of Novgorod", "", "Gal 5:22-6:2", "Lk 6:17-23", ""),
    };
    private FixedLectionary(){}
    static int[] serviceDates(Entry e,int year,CalendarStyle s){
        int fixed=s.jdn(year,e.key/100,e.key%100);
        int p=s.pascha(year),f=fixed-p;
        if(s==CalendarStyle.GREGORIAN||e.transfer.isEmpty())return new int[]{fixed};
        if(e.transfer.equals("MEETING"))return new int[]{p+MeetingCycle.serviceDelta(f)};
        int[] offsets=SaintCoincidences.serviceDays(SaintCoincidences.Saint.valueOf(e.transfer),f);
        int[] out=new int[offsets.length];
        for(int i=0;i<out.length;i++)out[i]=p+offsets[i];
        return out;
    }
    static List<Entry> readings(int j,CalendarStyle s){
        List<Entry> out=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN)return out;
        int y=s.date(j)[0];
        for(Entry e:ENTRIES){
            for(int day:serviceDates(e,y,s))if(j==day){out.add(e);break;}
        }
        return out;
    }
    static boolean conditional(Entry e,int j,CalendarStyle s){
        int y=s.date(j)[0];
        if(e.key==525&&s!=CalendarStyle.GREGORIAN){
            // No explicit Ascension Day combination. For Holy Spirit Monday
            // the 25 May note identifies Tuesday Matins, not a full lectionary.
            int f=s.jdn(y,5,25)-s.pascha(y);
            if(f==39||f==50)return true;
        }
        return e.key==710||serviceDates(e,y,s).length>1;
    }
    static List<Entry> supplementary(int j,CalendarStyle s){
        List<Entry> out=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN)return out;
        int y=s.date(j)[0],p=SundayCycle.previousPascha(j,s);
        // UOC-KP 2018/2019: distinct readings of movable commemorations.
        int tri=LectionaryCycle.triodionDelta(j,s);
        if(tri==-50)out.add(new Entry(0,"Усі преподобні отці, що в подвигу просяяли","All Holy Ascetic Fathers","","Gal 5:22-6:2","Mt 11:27-30",""));
        if(tri==-43)out.add(new Entry(0,"Великомученик Феодор Тирон","Great Martyr Theodore the Recruit","","2Tim 2:1-10","Jn 15:17-16:2",""));
        int key=LectionaryCycle.fixedKey(j,s);
        // Typikon ch. 48, March 24–26: the services of Climacus and Mary
        // move away from their fourth/fifth Lenten Sunday in this coincidence.
        boolean annCycle=key>=324&&key<=326;
        if(tri==-21&&!annCycle)out.add(new Entry(0,"Преподобний Іоан Ліствичник","Venerable John Climacus","","Eph 5:9-19","Mt 4:25-5:12",""));
        if(tri==-14&&!annCycle)out.add(new Entry(0,"Преподобна Марія Єгипетська","Venerable Mary of Egypt","","Gal 3:23-29","Lk 7:36-50",""));
        // UOC-KP 2018/2019: on the fifth Saturday, the Akathist pair is
        // additional to the ordinary Saturday. If Annunciation itself falls
        // on this day the Typikon assigns only that feast's Eucharistic pair.
        if(tri==-15&&key!=325)out.add(new Entry(0,"Похвала Пресвятої Богородиці (субота акафісту)","Praise of the Most Holy Theotokos (Saturday of the Akathist)","","Heb 9:1-7","Lk 10:38-42,11:27-28",""));
        // March 26 Mark chapters: the regular and Annunciation readings
        // combine in these weekend leave-taking cases; the Akathist Saturday
        // instead keeps the proper Akathist reading above.
        if(key==326&&(tri==-29||tri==-22||tri==-28||tri==-21||tri==-14))
            out.add(new Entry(0,"Віддання Благовіщення","Leave-taking of Annunciation","","Heb 2:11-18","Lk 1:24-38",""));
        if(tri==-35)out.add(new Entry(0,"Святитель Григорій Палама","St Gregory Palamas","","Heb 7:26-8:2","Jn 10:9-16",""));
        if(j==p+5)out.add(new Entry(0,"Пресвята Богородиця · Живоносне джерело","Most Holy Theotokos · Life-Giving Spring","","Phil 2:5-11","Lk 10:38-42,11:27-28",""));
        // The 2019 calendar assigns Prince Volodymyr's proper readings at
        // the July coincidence; the ordinary council pair is attested in 2018.
        if(j==Menologion2019.sixCouncilsSunday(y,s)&&LectionaryCycle.fixedKey(j,s)!=715)
            out.add(new Entry(0,"Святі отці шістьох Вселенських соборів","Holy Fathers of the Six Ecumenical Councils","","Heb 13:7-16","Jn 17:1-13",""));
        if(j==Menologion2019.seventhCouncilSunday(y,s))
            out.add(new Entry(0,"Святі отці VII Вселенського собору","Holy Fathers of the Seventh Ecumenical Council","","Heb 13:7-16","Jn 17:1-13",""));
        // Local UOC-KP observance: second Sunday after Pentecost.
        if(j==p+63)out.add(new Entry(0,"Усі святі землі Української","All Saints of the Ukrainian Land","","Heb 11:33-12:2","Mt 4:25-5:12",""));
        // The Demetrius memorial Saturday is strictly before 26 October.
        if(j==LectionaryCycle.before(s.jdn(y,10,26),5))
            out.add(new Entry(0,"Димитрівська поминальна субота · за упокій","Demetrius Memorial Saturday · departed","","1Thess 4:13-17","Jn 5:24-30",""));
        return out;
    }
    static boolean lesserWaterBlessing(int j,CalendarStyle s){
        return s!=CalendarStyle.GREGORIAN&&(LectionaryCycle.fixedKey(j,s)==801||LectionaryCycle.elapsed(j,s)==24);
    }
    /** Slavonic Typikon, January 5: separate Vespers uses the latter part of reading 143. */
    static String theophanyEveApostle(int eve){
        return Math.floorMod(eve,7)>=5?"1Cor 10:1-4":"1Cor 9:19-27";
    }
    static int royalHoursDay(int eve){
        int w=Math.floorMod(eve,7);
        return w==5?eve-1:w==6?eve-2:eve;
    }
    /** OT references: Ukrainian Bible index of church readings (paremias), Dec 24 / Jan 5.
     * Keep the local Slavonic verse numbering, rather than mixing Bible editions. */
    static String[][] royalHours(boolean nativity){
        return nativity?new String[][]{
            {"Mic 5:2-4","Heb 1:1-12","Mt 1:18-25"},
            {"Bar 3:36-4:4","Gal 3:23-29","Lk 2:1-20"},
            {"Isa 7:10-16,8:1-4,8-10","Heb 1:10-2:3","Mt 2:1-12"},
            {"Isa 9:6-7","Heb 2:11-18","Mt 2:13-23"}
        }:new String[][]{
            {"Isa 35:1-10","Acts 13:25-32","Mt 3:1-11"},
            {"Isa 1:16-20","Acts 19:1-8","Mk 1:1-8"},
            {"Isa 12:3-6","Rom 6:3-11","Mk 1:9-15"},
            {"Isa 49:8-15","Tit 2:11-14,3:4-7","Mt 3:13-17"}
        };
    }
    static String[][] evesVespers(boolean nativity){
        return nativity?new String[][]{
            {"Gen 1:1-13"},{"Num 24:2-3,5-9,17-18"},{"Mic 4:6-7,5:2-4"},{"Isa 11:1-10"},
            {"Bar 3:36-4:4"},{"Dan 2:31-36,44-45"},{"Isa 9:6-7"},{"Isa 7:10-16,8:1-4,8-10"}
        }:new String[][]{
            {"Gen 1:1-13"},{"Ex 14:15-18,21-23,27-29"},{"Ex 15:22-27,16:1"},{"Josh 3:7-8,15-17"},
            {"2Kgs 2:6-14"},{"2Kgs 5:9-14"},{"Isa 1:16-20"},{"Gen 32:1-10"},{"Ex 2:5-10"},
            {"Judg 6:36-40"},{"1Kgs 18:30-39"},{"2Kgs 2:19-22"},{"Isa 49:8-15"}
        };
    }
}
