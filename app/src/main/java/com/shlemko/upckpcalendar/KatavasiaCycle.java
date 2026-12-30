package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Festal katavasia cycle (Slavonic Typikon ch. 19; Kashkin, appendix 4).
 * Distinct from the final canon's covering irmoi at daily Matins.
 * Unknown combined-service rubrics are deliberately not assigned a text.
 * Sources: https://azbyka.ru/otechnik/Pravoslavnoe_Bogosluzhenie/tipikon/19
 * https://azbyka.ru/otechnik/Aleksej_Kashkin/ustav-pravoslavnogo-bogosluzhenija/4
 */
final class KatavasiaCycle {
    private KatavasiaCycle(){}
    enum Cycle {
        COMMON(4,"Відкрию уста мої","I shall open my mouth"),
        CROSS(8,"Хрест накресливши, Мойсей","Tracing the Cross, Moses"),
        NATIVITY(1,"Христос народжується, славте","Christ is born, glorify him"),
        NATIVITY_SECOND(1,"Спас народ","The Savior saved the people"),
        THEOPHANY(2,"Дно глибини відкрив","He uncovered the depths"),
        MEETING(3,"Суху плодоносну землю","The dry, fruitful earth"),
        TRANSFIGURATION(4,"Сонми Ізраїлеві","The companies of Israel"),
        DORMITION(1,"Прикрашена божественною славою","Adorned with divine glory"),
        PASCHA(1,"Воскресіння день","The day of resurrection"),
        MIDPENTECOST(8,"Море згустив Ти","You made the sea solid"),
        BLIND_ASCENSION(5,"Спасителю Богу","To God the Savior"),
        ASCENSION_PENTECOST(4,"Божественним покровом","With divine protection"),
        PRODIGAL(2,"Прийнявши Мойсеєву пісню","Taking up the song of Moses"),
        MEATFARE(6,"Помічник і Покровитель","Helper and Protector"),
        CHEESEFARE(6,"Як по сухому пройшов Ізраїль","Israel passed as on dry land"),
        PALM_SUNDAY(4,"Явилися джерела безодні","The springs of the deep appeared"),
        HOLY_SATURDAY(6,"Морською хвилею","With a wave of the sea"),
        LENT_CROSS(1,"Божественний Хрест Твій прообразував","Moses prefigured your divine Cross"),
        HOLY_MONDAY(2,"Непрохідне бурхливе море","The impassable surging sea"),
        HOLY_TUESDAY(2,"Не скорившись велінню мучителя","Not obeying the tyrant"),
        HOLY_WEDNESDAY(2,"На камені віри","Upon the rock of faith"),
        HOLY_THURSDAY(6,"Розсікається Червоне море","The Red Sea is parted"),
        HOLY_FRIDAY(6,"До Тебе від ранку прямую","At dawn I seek you"),
        ORTHODOXY(4,"Глибину Червоного моря","The depths of the Red Sea"),
        LAZARUS(8,"Пройшовши воду, немов сушу","Having passed through the water as dry land"),
        MEMORIAL(8,"Пісню вознесімо, люди","Let us raise a song, O people"),
        TRIODION(0,"Катавасія Тріоді","Katavasia from the Triodion"),
        NATIVITY_BOTH(1,"Ірмоси обох різдвяних канонів","Irmoses of both Nativity canons"),
        THEOPHANY_SECOND(2,"Проходить Ізраїль морську бурю","Israel passes through the stormy sea"),
        THEOPHANY_BOTH(2,"Ірмоси обох канонів Богоявлення","Irmoses of both Theophany canons");
        final int tone; final String uk,en;
        Cycle(int tone,String uk,String en){this.tone=tone;this.uk=uk;this.en=en;}
        String label(boolean english){return english?en:uk;}
    }
    static final int[] ODES={1,3,4,5,6,7,8,9};
    // Reading translations directly from the traditional Slavonic Horologion:
    // https://azbyka.org/bogosluzhenie/katavasiya-vo-vse-dni-goda/
    private static final String[][] COMMON_TEXT={
        {"Відкрию уста мої, і сповняться вони Духа, і виголошу слово Цариці-Матері, і явлюся, світло торжествуючи, і радісно оспіваю Її чудеса.","I shall open my mouth, and it will be filled with the Spirit; I shall utter a word to the Queen Mother, appear in radiant celebration and joyfully sing of her wonders."},
        {"Твоїх пісноспівців, Богородице, живе й невичерпне Джерело, що склали духовний хор, утверди і сподоби вінців слави у Твоїй божественній славі.","Mother of God, living and unstinting Fountain, establish spiritually your singers who have gathered into a choir, and grant them crowns of glory in your divine glory."},
        {"Той, Хто сидить у славі на престолі Божества, пребожественний Ісус, прийшов на легкій хмарі, несений нетлінною рукою, і спас тих, хто взиває: слава, Христе, силі Твоїй.","Jesus, most divine, who sits in glory upon the throne of the Godhead, came upon a light cloud, borne by an incorrupt hand, and saved those who cry: glory, Christ, to your power."},
        {"Усе творіння здивувалося Твоїй божественній славі: бо Ти, Діво, що не пізнала шлюбу, мала в лоні Бога над усіма й народила Безлітнього Сина, подаючи мир усім, хто оспівує Тебе.","All things marveled at your divine glory, for you, Virgin who knew no marriage, held in your womb God over all and bore the timeless Son, granting peace to all who sing of you."},
        {"Звершуючи це божественне й всечесне свято Божої Матері, прийдіть, богомудрі, заплещімо руками, прославляючи Бога, народженого від Неї.","Celebrating this divine and all-honored feast of the Mother of God, come, you who are wise in God, let us clap our hands, glorifying God who was born of her."},
        {"Не служили богомудрі творінню більше, ніж Творцеві, але, мужньо подолавши вогненну погрозу, раділи, співаючи: прехвальний Господи і Боже отців, благословенний Ти.","The godly wise did not serve creation rather than the Creator, but manfully trampling the threat of fire, they rejoiced, singing: most praised Lord and God of the fathers, blessed are you."},
        {"Благочестивих отроків у печі спас Народжений від Богородиці; тоді прообразований, нині ж діючий, Він спонукає всю вселенну співати Тобі: діла Господні, оспівуйте Господа і превозносьте Його повіки.","He who was born of the Mother of God saved the pious youths in the furnace; prefigured then, now active, he moves the whole world to sing to you: works of the Lord, sing to the Lord and exalt him throughout all ages."},
        {"Нехай кожен земнородний ликує, просвічуваний Духом; нехай торжествує природа безплотних умів, шануючи священне торжество Божої Матері, і нехай взиває: радій, Всеблаженна Богородице, Чиста Приснодіво.","Let every earthborn person exult, enlightened by the Spirit; let the nature of the bodiless minds celebrate, honoring the sacred feast of the Mother of God, and cry: rejoice, all-blessed Mother of God, pure Ever-Virgin."}
    };
    // Paschal canon of John of Damascus; traditional Slavonic text:
    // https://orthedu.ru/books/canon_p.htm
    private static final String[][] PASCHA_TEXT={
        {"Воскресіння день, просвітімося, люди: Пасха, Господня Пасха! Бо від смерті до життя і від землі до неба Христос Бог перевів нас, що співаємо переможну пісню.","The day of resurrection, let us be illumined, O peoples: Pascha, the Lord's Pascha! For Christ God has brought us from death to life and from earth to heaven as we sing the song of victory."},
        {"Прийдіть, пиймо нове питво, не з неплідного каменя чудесно виточене, але джерело нетління від Христа, що виточив його з гробу, у Ньому утверджуємося.","Come, let us drink a new drink, not miraculously brought forth from a barren rock, but the fountain of incorruption which Christ poured forth from the tomb, in whom we are established."},
        {"На божественній сторожі нехай стане з нами богомовний Аввакум і покаже світлоносного ангела, що ясно говорить: нині спасіння світові, бо воскрес Христос як всесильний.","Let the divinely speaking Habakkuk stand with us on the divine watch and show us the light-bearing angel, saying clearly: today salvation has come to the world, for Christ is risen as almighty."},
        {"Встаньмо на утреню глибокого ранку і замість мира принесімо пісню Владиці, і побачимо Христа, Сонце правди, що всім життя осяює.","Let us rise at early dawn and offer a hymn to the Master instead of myrrh, and we shall behold Christ, the Sun of righteousness, shining life upon all."},
        {"Зійшов Ти в найглибші місця землі й сокрушив вічні засуви, що тримали зв’язаних, Христе, і на третій день, як Іона з кита, воскрес із гробу.","You descended into the deepest parts of the earth and shattered the everlasting bars that held the bound, Christ, and on the third day, like Jonah from the sea creature, you rose from the tomb."},
        {"Той, Хто визволив отроків із печі, ставши людиною, страждає як смертний і стражданням зодягає смертне в красу нетління, єдиний благословенний і преславний Бог отців.","He who delivered the youths from the furnace, becoming man, suffers as a mortal, and by his suffering clothes mortality in the beauty of incorruption, the only blessed and glorified God of the fathers."},
        {"Цей наречений і святий день, єдиний із субот, Цар і Господь, свято свят і торжество торжеств, у який благословляємо Христа повіки.","This is the chosen and holy day, the one Sabbath, King and Lord, feast of feasts and celebration of celebrations, on which we bless Christ forever."},
        {"Світися, світися, новий Єрусалиме, бо слава Господня над тобою засяяла. Ликуй нині й веселися, Сіоне. Ти ж, Чиста, красуйся, Богородице, воскресінням Народженого від Тебе.","Shine, shine, new Jerusalem, for the glory of the Lord has shone upon you. Dance now and be glad, Zion. And you, pure Mother of God, rejoice in the resurrection of him born of you."}
    };
    // Cross: https://saint-elisabeth.ru/service/parish-singing/7216-катавасия-канона-крестовоздвижения,-глас-8.html
    // Nativity: first canon of Cosmas of Maiuma, traditional Menaion text.
    private static final String[][] CROSS_TEXT={
        {"Хрест накресливши, Мойсей прямо жезлом розсік Червоне море для Ізраїлю, що йшов пішки; потім, ударивши ним у зворотному напрямку, з’єднав води над колісницями фараона, поперек накресливши непереможну зброю. Тому співаємо Христу, Богові нашому, бо Він прославився.","Tracing the Cross, Moses cleft the Red Sea straightway with his rod for Israel walking on foot; then, striking in the opposite direction, he reunited the waters over Pharaoh's chariots, tracing the invincible weapon crosswise. Therefore we sing to Christ our God, for he is glorified."},
        {"Жезл приймається як образ таїнства, бо своїм проростанням наперед визначає священника; для колись неплідної Церкви нині розквітло Древо Хреста на силу й утвердження.","The rod is received as a figure of the mystery, for by its budding it designated the priest beforehand; for the Church once barren, the Tree of the Cross has now blossomed as strength and foundation."},
        {"Почув я, Господи, таїнство Твого промислу, зрозумів діла Твої і прославив Твоє Божество.","I heard, Lord, the mystery of your dispensation, understood your works and glorified your Godhead."},
        {"О треблаженне Древо, на якому розіп’ятий Христос, Цар і Господь, яким упав той, хто деревом спокусив, сам тобою обманутий, коли Бог був прибитий плоттю, подаючи мир душам нашим.","O thrice-blessed Tree, upon which Christ the King and Lord was crucified, by which fell the one who deceived by a tree, himself deceived by you when God was nailed in the flesh, granting peace to our souls."},
        {"У череві морського звіра Іона, хрестоподібно простягнувши долоні, явно прообразував спасительне страждання; вийшовши на третій день, він накреслив надсвітнє воскресіння Христа Бога, прибитого плоттю, Який триденним воскресінням просвітив світ.","In the belly of the sea creature Jonah, stretching out his hands in the form of a cross, clearly prefigured the saving Passion; coming forth on the third day, he portrayed the resurrection beyond this world of Christ God, nailed in the flesh, who enlightened the world by his resurrection on the third day."},
        {"Безумне веління нечестивого мучителя похитнуло народи, дихаючи погрозою й богомерзенною хулою; проте трьох отроків не налякали ні звіряча лють, ні вогонь пожираючий, але, коли росоносний Дух віяв супроти вогню, вони співали: прехвальний Боже отців і наш, благословенний Ти.","The mad command of the impious tyrant shook the peoples, breathing threats and abominable blasphemy; yet neither the beastly rage nor the devouring fire frightened the three youths, but as the dew-bearing Spirit breathed against the flame, they sang: most praised God of our fathers and of us, blessed are you."},
        {"Благословляйте, отроки, числом рівні Тройці, Бога Отця, Творця; оспівуйте Слово, що зійшло й перетворило вогонь на росу, і превозносьте Всесвятого Духа, що всім подає життя, повіки.","Bless, O youths, equal in number to the Trinity, God the Father, the Creator; sing to the Word who descended and changed fire into dew, and exalt the all-holy Spirit who gives life to all, throughout all ages."},
        {"Ти є таємничий рай, Богородице, що без обробітку виростив Христа, Яким на землі насаджено животворче Древо Хреста. Тому, поклоняючись йому, нині воздвиженому, Тебе величаємо.","You are a mystical paradise, Mother of God, who without cultivation brought forth Christ, by whom the life-bearing tree of the Cross was planted on earth. Therefore, venerating it now lifted up, we magnify you."}
    };
    private static final String[][] NATIVITY_TEXT={
        {"Христос народжується — славте! Христос із небес — зустрічайте! Христос на землі — підносьтеся! Співайте Господеві, вся земле, і з веселістю оспівуйте, люди, бо Він прославився.","Christ is born, glorify him! Christ comes from heaven, meet him! Christ is on earth, be exalted! Sing to the Lord, all the earth, and sing with gladness, O peoples, for he is glorified."},
        {"Перед віками від Отця нетлінно народженому Синові й в останні часи від Діви безсіменно воплоченому Христу Богові взиваймо: Ти, що підніс ріг наш, святий Ти, Господи.","To the Son incorruptibly begotten of the Father before the ages and in the latter times incarnate of the Virgin without seed, to Christ God let us cry: you who have raised our horn, holy are you, Lord."},
        {"Жезле з кореня Єссеєвого і Квіте від нього, Христе, Ти проріс від Діви. З гори, осіненої густим лісом, Ти прийшов, Всехвальний, воплотившись від Тієї, що не знала мужа, Ти, нематеріяльний Боже. Слава силі Твоїй, Господи!","O Christ, rod from the root of Jesse and flower of that root, you sprang from the Virgin. From the mountain shaded by thick woods you came, O Praised One, taking flesh from her who knew no man, O immaterial God. Glory to your power, O Lord!"},
        {"Будучи Богом миру, Отцем щедрот, Ти послав нам Ангела Великої Ради Твоєї, що подає мир; тому, наставлені до світла богопізнання, від ночі до Тебе прямуємо й славословимо Тебе, Чоловіколюбче.","Being God of peace and Father of compassions, you sent us the Angel of your Great Counsel, who grants peace; therefore, guided to the light of knowledge of God, we rise to you from the night and glorify you, Lover of mankind."},
        {"З утроби морський звір викинув Іону, немов немовля, таким, яким прийняв; а Слово, що вселилося в Діву й прийняло плоть, вийшло, зберігаючи Її нетлінною: бо Той, Хто Сам не зазнав тління, зберіг непошкодженою Ту, що народила.","The sea creature cast Jonah from its belly like an infant, just as it had received him; but the Word, dwelling in the Virgin and taking flesh, came forth preserving her incorrupt, for he who suffered no corruption preserved her who bore him inviolate."},
        {"Отроки, виховані в благочесті, знехтувавши нечестивим велінням, не злякалися погрози вогню, але, стоячи посеред полум’я, співали: Боже отців, благословенний Ти.","The youths raised in piety, despising the impious command, did not fear the threat of fire, but standing amid the flame sang: God of our fathers, blessed are you."},
        {"Понадприродного чуда образ явила росоносна піч: бо не спалює отроків, яких прийняла, як і вогонь Божества не спалив лона Діви, в яке увійшов. Тому в піснях оспіваймо: нехай усе творіння благословляє Господа і превозносить Його повіки.","The dew-bearing furnace depicted the wonder beyond nature, for it did not burn the youths it received, as neither did the fire of the Godhead burn the Virgin's womb into which it entered. Therefore let us sing: let all creation bless the Lord and exalt him throughout all ages."},
        {"Таїнство дивне бачу і преславне: небо — вертеп, престол херувимський — Діва, ясла — вмістилище, в якому возліг Невмістимий — Христос Бог, Якого, оспівуючи, величаємо.","I behold a strange and glorious mystery: the cave is heaven, the Virgin a cherubic throne, the manger a receptacle in which the Uncontainable, Christ God, reclines; singing to him, we magnify him."}
    };
    // First canons, traditional Slavonic Menaion: https://azbyka.ru/bogosluzhenie/svyatoe-bogoyavlenie/ ; https://azbyka.ru/bogosluzhenie/sretenie-gospodne/ ; https://azbyka.ru/bogosluzhenie/preobrazhenie-gospodne/ ; https://saint-elisabeth.ru/service/parish-singing/7166-dormition-hirmoi.html
    private static final String[][] THEOPHANY_TEXT={
        {"Відкрив дно безодні й веде Своїх суходолом, покривши в ній супротивників, Господь, міцний у битвах, бо Він прославився.","The Lord, mighty in battle, uncovered the bottom of the deep and leads his own over dry land, having covered the adversaries therein, for he is glorified."},
        {"Господь, що дає силу царям нашим і підносить ріг помазаників Своїх, народжується від Діви й приходить до хрещення. Йому, вірні, взиваймо: немає святого, як Бог наш.","The Lord who grants strength to our kings and raises the horn of his anointed is born of the Virgin and comes to baptism. To him, O faithful, let us cry: none is holy like our God."},
        {"Почув я, Господи, голос Твій, про який Ти сказав: голос того, хто взиває в пустелі. Коли Ти загримів над багатьма водами, свідчачи про Сина Твого, він, увесь сповнений Духа, що зійшов, виголосив: Ти є Христос, Божа премудрість і сила.","I heard, Lord, your voice, of which you spoke: the voice of one crying in the wilderness. When you thundered over many waters, bearing witness to your Son, he, wholly filled with the Spirit who descended, cried: you are Christ, the wisdom and power of God."},
        {"Ісус, Начальник життя, приходить скасувати осудження первозданного Адама; Сам як Бог не потребуючи очищення, очищає падшого в Йордані, у ньому ж, умертвивши ворожнечу, дарує мир, що перевищує всякий розум.","Jesus, the Author of life, comes to undo the condemnation of Adam, the first-created; needing no cleansing himself as God, he cleanses the fallen one in the Jordan, in which, having slain enmity, he grants peace surpassing all understanding."},
        {"Голос Слова, світильник Світла, зоря Сонця, Предтеча в пустелі всім людям взиває: покайтеся і очистіться наперед, бо ось стоїть Христос, що визволяє світ від тління.","The voice of the Word, lamp of the Light, morning star of the Sun, the Forerunner in the wilderness cries to all peoples: repent and cleanse yourselves beforehand, for behold, Christ stands here, delivering the world from corruption."},
        {"Благочестивих юнаків, що перебували у вогненній печі, невредимими зберегли шумний росоносний вітер і сходження Божого ангела. Тому, зрошувані серед полум’я, вони з подякою співали: прехвальний Господи і Боже отців, благословенний Ти.","The roaring wind bearing dew and the descent of God's angel preserved unharmed the pious youths in the fiery furnace. Therefore, refreshed with dew amidst the flame, they sang with thanksgiving: most praised Lord and God of the fathers, blessed are you."},
        {"Преславне таїнство показала вавилонська піч, що виточила росу: Йордан мав прийняти у свої струмені нематеріальний Вогонь і обійняти Творця, що хрестився тілом. Його благословляють люди й превозносять повіки.","The Babylonian furnace which poured forth dew revealed a glorious mystery: the Jordan was to receive the immaterial Fire in its streams and encompass the Creator baptized in the flesh, whom the peoples bless and exalt forever."},
        {"Недоуміває кожен язик, як гідно прославити Тебе, і навіть надсвітній розум дивується, як оспівати Тебе, Богородице. Але Ти, як Блага, прийми віру, бо знаєш нашу божественну любов; Ти є Заступниця християн, Тебе величаємо.","Every tongue is at a loss to praise you worthily, and even the mind beyond the world marvels how to sing of you, Mother of God. Yet as you are good, receive our faith, for you know our divine love; you are the protectress of Christians, whom we magnify."}
    };
    private static final String[][] MEETING_TEXT={
        {"Сонце колись пройшло над сушею, народженою з глибини: бо вода, немов стіна, застигла з обох боків для народу, що переходив море пішки й боговгодно співав: співаймо Господеві, бо Він славно прославився.","The sun once passed over dry land brought forth from the deep, for the water congealed like a wall on either side for the people crossing the sea on foot and singing in a manner pleasing to God: let us sing to the Lord, for he is gloriously glorified."},
        {"Утвердження тих, хто на Тебе уповає, утверди, Господи, Церкву, яку Ти придбав чесною Твоєю Кров’ю.","Foundation of those who hope in you, establish, Lord, the Church which you acquired with your precious Blood."},
        {"Покрила небеса доблесть Твоя, Христе: бо, вийшовши з кивота святині — Твоєї нетлінної Матері, Ти явився у храмі слави Твоєї як Немовля, носиме на руках, і все сповнилося хвали Твоєї.","Your virtue covered the heavens, Christ: for coming forth from the ark of holiness, your incorrupt Mother, you appeared in the temple of your glory as an infant carried in arms, and all things were filled with your praise."},
        {"Коли Ісая прообразно побачив Бога, превознесеного на престолі й оточеного ангелами слави, він взивав: о, нещасний я! Бо передбачив я Бога, що воплочується, Світло Незахідне й Володаря миру.","When Isaiah saw in figure God exalted upon the throne and escorted by angels of glory, he cried: O wretched me! For I foresaw God becoming incarnate, the Light that never sets and the ruler of peace."},
        {"Взивав до Тебе старець, побачивши своїми очима спасіння, що прийшло до народів від Бога: Христе, Ти Бог мій.","The elder cried to you, seeing with his eyes the salvation that came to the peoples from God: Christ, you are my God."},
        {"Тебе, що зросив у вогні отроків, які богословили, і вселився в нетлінну Діву, Бога Слово, оспівуємо, благочестиво співаючи: благословенний Бог отців наших.","We sing to you, God the Word, who refreshed with dew in the fire the youths who confessed God and dwelt in the incorrupt Virgin, singing with piety: blessed is the God of our fathers."},
        {"Серед нестерпного вогню юнаки, поборники благочестя, неушкоджені полум’ям, співали божественну пісню: благословіть, усі діла Господні, Господа і превозносьте Його повіки.","Amid unbearable fire the youths, champions of piety, unharmed by the flame, sang the divine hymn: bless the Lord, all works of the Lord, and exalt him forever."},
        {"У тіні закону й Писань бачимо ми, вірні, образ: кожен чоловічої статі, що розкриває материнське лоно, святий Богові. Тому величаємо первородне Слово безначального Отця, Сина, первородженого Матір’ю, що не пізнала мужа.","In the shadow of the law and the Scriptures we faithful behold the figure: every male opening the womb is holy to God. Therefore we magnify the firstborn Word of the Father without beginning, the Son firstborn of a Mother who knew no man."}
    };
    private static final String[][] TRANSFIGURATION_TEXT={
        {"Сонми ізраїльські, пройшовши сухими ногами Червоне море й водну глибину та побачивши в ній потоплених ворожих колісничих, із веселістю співали: співаймо Богові нашому, бо Він прославився.","The companies of Israel, having traversed the Red Sea and watery deep with dry feet, seeing the hostile charioteers submerged therein, sang with gladness: let us sing to our God, for he is glorified."},
        {"Лук сильних ослаб, а немічні підперезалися силою; тому утвердилося в Господі серце моє.","The bow of the mighty grew weak and the feeble were girded with strength; therefore my heart was established in the Lord."},
        {"Почув я про славний промисел Твій, Христе Боже, що Ти народився від Діви, щоб визволити від омани тих, хто взиває: слава силі Твоїй, Господи.","I heard of your glorious dispensation, Christ God, that you were born of a Virgin to deliver from delusion those who cry: glory to your power, Lord."},
        {"Ти, що відокремив первозданну темряву від світла, щоб у світлі діла оспівували Тебе, Христе Творче, у світлі Твоєму спрямуй шляхи наші.","You who separated the primordial darkness from light, that in light your works might sing to you, Christ the Creator, guide our paths in your light."},
        {"Коли скорбів я, взивав до Господа, і почув мене Бог спасіння мого.","When I was in distress I cried to the Lord, and the God of my salvation heard me."},
        {"Авраамові отроки у Вавилоні колись подолали полум’я печі, у піснях взиваючи: Боже отців наших, благословенний Ти.","The children of Abraham in Babylon once trampled the furnace flame, crying in hymns: God of our fathers, blessed are you."},
        {"Отроки у Вавилоні, палаючи божественною ревністю, мужньо подолали погрозу мучителя й полум’я і, кинуті посеред вогню та зрошувані, співали: благословіть, усі діла Господні, Господа.","The youths in Babylon, aflame with divine zeal, courageously trampled the tyrant's threat and the flame; cast into the midst of the fire and refreshed with dew, they sang: bless the Lord, all works of the Lord."},
        {"Народження від Тебе явилося нетлінним: Бог вийшов із Твого лона, явився на землі як Той, Хто носить плоть, і жив із людьми. Тому Тебе, Богородице, всі величаємо.","Your birthgiving was revealed incorrupt: God came forth from your womb, appeared on earth bearing flesh, and dwelt among men. Therefore we all magnify you, Mother of God."}
    };
    private static final String[][] DORMITION_TEXT={
        {"Прикрашена божественною славою, Діво, священна й славна пам’ять Твоя зібрала всіх вірних до веселості: з Маріам, що починає пісню з хорами й тимпанами, вони співають Твоєму Єдинородному: славно бо прославився.","Adorned with divine glory, Virgin, your sacred and glorious memorial has gathered all the faithful to gladness: with Miriam leading the song with choirs and timbrels they sing to your only-begotten Son: for he is gloriously glorified."},
        {"Божа Премудросте й Сило, що твориш і утримуєш усе, утверди, Христе, непохитну й нерухому Церкву, бо Ти єдиний Святий, що спочиваєш у святих.","Wisdom and Power of God, creating and sustaining all things, establish your Church unshaken and immovable, Christ, for you alone are holy, resting in the saints."},
        {"Слова пророків і прообрази провістили Твоє воплочення від Діви, Христе: сяйво блиску Твого вийде на світло народам, і безодня з веселістю виголосить Тобі: слава силі Твоїй, Чоловіколюбче.","The words of the prophets and their figures foretold your incarnation from the Virgin, Christ: the radiance of your brightness shall go forth as light to the nations, and the deep shall cry to you with gladness: glory to your power, Lover of mankind."},
        {"Божественну й невимовну красу чеснот Твоїх, Христе, сповідую: бо Ти, Сяйво співвічне й іпостасне, що засяяло від Присносущної Слави, воплотившись із дівочого лона, засяяв Сонцем для тих, хто перебував у темряві й тіні.","I confess the divine and ineffable beauty of your virtues, Christ: for you, the coeternal and hypostatic Radiance shining forth from everlasting Glory, incarnate from the virginal womb, shone as the Sun upon those in darkness and shadow."},
        {"Внутрішній вогонь морського звіра, породженого безоднею, — прообраз Твого триденного погребіння, який явив пророк Іона. Бо спасенний неушкодженим, як і був посланий, він взивав: принесу Тобі жертву з голосом хвали, Господи.","The inward fire of the sea creature born of the deep prefigured your three-day burial, as the prophet Jonah showed. For saved unharmed just as he was sent, he cried: I will offer you sacrifice with a voice of praise, Lord."},
        {"Божественне бажання, протистоячи безсоромній люті й вогню, зрошувало вогонь і глузувало з люті, тризвучною богонатхненною словесною сопілкою преподобних відповідаючи музичним знаряддям посеред полум’я: препрославлений Боже отців і наш, благословенний Ти.","Divine longing, opposing shameless fury and fire, made the fire dew-bearing and mocked the fury, answering the musical instruments amid the flame with the threefold, divinely inspired song of the holy ones: most glorified God of our fathers and of us, blessed are you."},
        {"Полум’я, що зрошувало преподобних і спалювало нечестивих, всемогутній ангел Божий явив отрокам, а Богородицю зробив життєначальним джерелом, що нищить тління смерті й виточує життя тим, хто співає: визволені, оспівуємо єдиного Творця і превозносимо Його повіки.","The almighty angel of God showed the youths a flame refreshing the holy and consuming the impious, and made the Mother of God a life-giving fountain, destroying death's corruption and pouring forth life to those who sing: delivered, we sing to the one Creator and exalt him throughout all ages."},
        {"Перемагаються закони природи в Тобі, Діво Чиста: бо народження зберігає дівство, а смерть заручається з життям. Після народження Діва і після смерті жива, повсякчас спасаєш, Богородице, спадщину Твою.","The laws of nature are overcome in you, pure Virgin: for birthgiving preserves virginity and death is betrothed to life. Virgin after birthgiving and alive after death, you ever save your inheritance, Mother of God."}
    };
    // Second canons: https://azbyka.ru/molitvoslov/kanon-rozhdestvu-hristovu-2-j.html
    // https://azbyka.ru/molitvoslov/kanon-kreshheniju-gospodnju-2-j.html
    // Ascension and Pentecost: https://www.pravmir.ru/sluzhba-vozneseniya-gospodnya/
    private static final String[][] NATIVITY_SECOND_TEXT={
        {"Спас народ чудотворний Владика, перетворивши колись вологу морську хвилю на сушу; добровільно ж народившись від Діви, прокладає нам прохідну стежку до неба. Його, рівного за сутністю Отцю і людині, прославляємо.","The wonder-working Master saved the people, once turning the watery sea into dry land; by willingly being born of the Virgin he makes a passable path to heaven for us. We glorify him, equal in essence to the Father and to mankind."},
        {"Зглянься на співи рабів, Благодійнику, смиряючи піднесену гординю ворога; Всевидющий, піднеси понад гріх, Благий, співців, непохитно утверджених основою віри.","Look upon the songs of your servants, Benefactor, humbling the exalted pride of the enemy; O All-seeing and Good One, lift above sin the singers firmly established upon the foundation of faith."},
        {"Оновлення людського роду колись провістив у пісні пророк Аввакум, сподобившись невимовно бачити образ: бо мале Немовля, Слово, вийшло з гори-Діви на оновлення людей.","Of old the prophet Habakkuk foretold in song the renewal of the human race, being granted to behold an ineffable figure: for a little infant, the Word, came forth from the mountain, the Virgin, to renew humanity."},
        {"До нас, що нині пильно співаємо Тобі, Христе, як Благодійнику, прийди, очищаючи від ночі діл затьмареної омани, подаючи зручну стежку, якою, підносячись, знайдемо славу.","Christ, come to us who now vigilantly sing to you as Benefactor, cleansing us from the night of works of dark delusion, and providing a passable path by which we may ascend and find glory."},
        {"Перебуваючи в морській безодні, Іона молився, щоб Ти прийшов і втихомирив бурю; а я, уражений стрілою мучителя, оспівую Христа, Згубника зла: прийди швидко до мене, лінивого.","Dwelling in the depths of the sea, Jonah prayed that you would come and still the storm; and I, pierced by the tormentor's arrow, sing to Christ, the Destroyer of evils: come swiftly to me in my sloth."},
        {"Полонені любов’ю Всецаря, отроки докорили безбожному лихослів’ю безмірно лютого мучителя; їм підкорився великий вогонь, коли вони говорили Владиці: повіки благословенний Ти.","Captivated by love of the King of all, the youths rebuked the godless blasphemy of the endlessly raging tyrant; the mighty fire obeyed them as they said to the Master: blessed are you forever."},
        {"Юнаки, яких опалювали у Вавилоні, зображають неопалиме лоно Отроковиці, що понад природу народжує, залишаючись запечатаною. В обох звершуючи єдине чудо, благодать підносить людей до співу.","The youths subjected to fire in Babylon portray the unburned womb of the Maiden, who gives birth beyond nature while remaining sealed. Working one wonder in both, grace raises the people to sing."},
        {"Любити нам мовчання, як безпечне від страху, легше; любов’ю ж, Діво, ткати струнко складені пісні нелегко. Але й, Мати, подай силу відповідно до нашої ревності.","It is easier for us to love silence, safe through awe; but out of love, Virgin, to weave harmoniously composed hymns is not easy. Yet, Mother, grant strength according to our zeal."}
    };
    private static final String[][] THEOPHANY_SECOND_TEXT={
        {"Ізраїль проходить бурхливе морське хвилювання, що раптом явило сушу; Червоне ж море разом покрило єгипетських воєначальників, ставши водяним гробом, міцною силою правиці Владики.","Israel passes through the stormy sea, which suddenly revealed dry land; the Red Sea covered the Egyptian commanders together, becoming a watery grave by the mighty power of the Master's right hand."},
        {"Ми, що визволилися з давніх сітей і від пащ розтерзаних левів, радіймо й широко відкриймо уста, сплітаючи слово із солодкоспівних слів, якими до нас приходить насолода дарів.","We who have been freed from ancient snares and the jaws of torn lions rejoice and open wide our mouths, weaving discourse from words of sweet song, through which the delight of gifts comes to us."},
        {"Очищений вогнем таємничого видіння, пророк, оспівуючи оновлення людей, виголошує голос, радіючи Духом, що являє невимовне воплочення Слова, яким сокрушено владу сильних.","Purified by the fire of mystical vision, the prophet, singing of humanity's renewal, raises his voice, rejoicing in the Spirit, revealing the ineffable incarnation of the Word, by whom the dominions of the mighty were crushed."},
        {"Омившись очищенням Духа від темної й оскверненої отрути ворога, ми ступили на нову, неоманливу стежку, що веде до неприступної радості, доступної тим, з ким примирився Бог.","Washed by the cleansing of the Spirit from the enemy's dark and defiling poison, we have entered a new, unerring path leading to inaccessible joy, accessible to those with whom God has reconciled himself."},
        {"Отець преславним голосом явив Улюбленого, Якого з лона породив: воістину, говорить Він, це Син Моєї природи, Світлосяйний, що проріс із людського роду, Моє живе Слово і Людина за промислом.","The Father revealed the beloved One with an all-blessed voice, whom he brought forth from his bosom: truly, he says, this is my Son of the same nature, radiant with light, sprung from the human race, my living Word and man by dispensation."},
        {"Високе полум’я печі струменем обпалило голови зміїв, несучи благочестивих юнаків; Той же, Хто втихомирив нестримний морок гріха, омиває його весь росою Духа.","The lofty flame of the furnace burned the heads of the serpents with its stream while bearing the pious youths; he who calmed the uncontrollable darkness of sin washes it all away with the dew of the Spirit."},
        {"Творіння пізнається вільним, і колись затьмарені стають синами Світла; єдиний володар темряви стогне. Нині нехай ревно благословить Винуватця цього вся колись нещасна спадщина народів.","Creation is known to be free, and those once darkened are sons of Light; the ruler of darkness alone groans. Now let the whole inheritance of the nations, once wretched, fervently bless the Author of this."},
        {"О чудеса Твого народження, що перевищують розум, Невісто Всечиста, Мати Благословенна! Через Тебе здобувши довершене спасіння, достойно хвалимо Благодійника, приносячи дар — пісню подяки.","O wonders of your birthgiving beyond understanding, all-pure Bride, blessed Mother! Having obtained perfect salvation through you, we worthily praise the Benefactor, bearing as a gift a hymn of thanksgiving."}
    };
    private static final String[][] BLIND_ASCENSION_TEXT={
        {"Спасителеві Богові, що в морі провів народ сухими ногами й потопив фараона з усім військом, Йому Єдиному співаємо, бо Він прославився.","To God the Savior who led the people through the sea dryshod and drowned Pharaoh with all his army, to him alone we sing, for he is glorified."},
        {"Силою Хреста Твого, Христе, утверди помисел мій, щоб оспівувати й славити спасительне Твоє вознесіння.","By the power of your Cross, Christ, establish my mind to sing and glorify your saving ascension."},
        {"Почув я про силу Хреста, що ним відкрився рай, і взивав: слава силі Твоїй, Господи.","I heard of the power of the Cross, by which paradise was opened, and cried: glory to your power, Lord."},
        {"Від ранку взиваємо до Тебе: Господи, спаси нас, бо Ти є Бог наш, крім Тебе іншого не знаємо.","At dawn we cry to you: Lord, save us, for you are our God; apart from you we know no other."},
        {"Оточила мене безодня, морський звір став мені гробом, я ж взивав до Тебе, Чоловіколюбця, і спасла мене правиця Твоя, Господи.","The abyss surrounded me, the sea creature became my tomb, but I cried to you, Lover of mankind, and your right hand saved me, Lord."},
        {"Ти, що у вогненній печі спас отроків, які оспівували Тебе, благословенний Боже отців наших.","You who saved the youths singing hymns in the fiery furnace, blessed are you, God of our fathers."},
        {"Сина і Бога, від Отця перед віками народженого й в останні часи воплоченого від Діви-Матері, священники, оспівуйте, люди, превозносьте повіки.","The Son and God, begotten of the Father before the ages and in the latter times incarnate of the Virgin Mother, sing, O priests; exalt him forever, O peoples."},
        {"Тебе, понад розум і слово Матір Божу, що в часі Безчасного невимовно народила, вірні однодумно величаємо.","You, Mother of God beyond mind and speech, who in time ineffably bore the Timeless One, we faithful magnify with one accord."}
    };
    private static final String[][] ASCENSION_PENTECOST_TEXT={
        {"Покритий божественним мороком, недорікуватий Мойсей красномовно виклав Богом написаний закон: бо, струсивши твань з розумового ока, бачить Сущого і навчається розуміння Духа, прославляючи божественними піснями.","Covered by divine darkness, Moses, slow of speech, eloquently expounded the law written by God; shaking the mire from his spiritual eye, he sees Him Who Is and learns the understanding of the Spirit, praising with divine hymns."},
        {"Розірвала пута неплідної утроби й усунула нестерпну образу від багатодітної єдина молитва давньої пророчиці Анни, що носила дух сокрушений, до Могутнього Бога знань.","The single prayer of the prophetess Hannah of old to the mighty God of knowledge, offered with a contrite spirit, broke the bonds of her barren womb and removed the unbearable reproach of the mother of children."},
        {"Царю царів, єдине Слове, що вийшло від подібного до Себе безпричинного Отця, Ти істинно послав рівномогутнього Твого Духа апостолам, які оспівують Тебе як Благодійника: слава могутності Твоїй, Господи.","King of kings, sole Word who came forth from the like Father without cause, you truly sent your equally mighty Spirit to the apostles who sing to you as Benefactor: glory to your might, Lord."},
        {"Прийміть очищення, що розрішає гріхи, вогненатхненну росу Духа, о світлообразні діти Церкви: бо нині від Сіону вийшов закон — благодать Духа у вигляді вогненних язиків.","Receive the cleansing that looses sins, the fire-inspired dew of the Spirit, O light-bearing children of the Church: for today the law has gone forth from Zion, the grace of the Spirit in the form of fiery tongues."},
        {"Очищенням нашим, Христе, і спасінням, Владико, засяяв Ти від Діви, щоб, як пророка Іону з грудей морського звіра, визволити від тління всього Адама, що впав з усім родом.","As our purification, Christ, and salvation, Master, you shone forth from the Virgin, that as Jonah the prophet from the breast of the sea creature, you might rescue from corruption the whole Adam fallen with all his race."},
        {"Злагоджена музика інструментів загула, щоб вшанувати золотого бездушного ідола; світлоносна ж благодать Утішителя спонукає взивати: Тройце Єдина, рівносильна, безначальна, благословенна Ти.","The harmonious music of instruments resounded to honor a lifeless golden idol; but the light-bearing grace of the Comforter moves us to cry: Trinity one, equal in power and without beginning, blessed are you."},
        {"Розрішає пута й зрошує полум’я трисвітлий образ Божества; отроки співають, а все створене творіння благословляє єдиного Спаса й Вседержителя як Благодійника.","The threefold radiant image of the Godhead loosens bonds and refreshes the flame with dew; the youths sing, and all created things bless the one Savior and Maker of all as Benefactor."},
        {"Радій, Царице, славо Матері-Діви: жодні вправні красномовні уста не можуть промовляти так, щоб достойно оспівати Тебе, і кожен розум дивується, намагаючись збагнути Твоє народження. Тому Тебе одностайно славимо.","Rejoice, Queen, glory of the Virgin Mother: no fluent and eloquent lips can speak so as to sing to you worthily, and every mind is amazed in seeking to comprehend your birthgiving. Therefore we glorify you with one accord."}
    };
    // Mid-Pentecost, second canon: https://azbyka.ru/bogosluzhenie/prepolovenie-pyatidesyatniczy/
    private static final String[][] MIDPENTECOST_TEXT={
        {"Море згустив Ти, потопивши з усією зброєю гордого фараона, і народ спас, не намочивши йому ніг, Господи, і ввів його на гору святині, де він взивав: співаємо Тобі, Богові нашому, переможну пісню, бо Ти прославився.","You made the sea solid, drowning proud Pharaoh with his armaments; you saved the people dryshod, Lord, and brought them to the mountain of holiness, where they cried: we sing a victory hymn to you, our God, for you are glorified."},
        {"Утвердилося серце моє в Господі, піднісся ріг мій у Бозі моєму, широко розкрилися уста мої проти ворогів моїх, зрадів я спасінню Твоєму.","My heart is established in the Lord, my horn is exalted in my God, my mouth is opened wide against my enemies; I rejoice in your salvation."},
        {"Пророк Аввакум очима розуму передбачив, Господи, пришестя Твоє, тому й взивав: від півдня прийде Бог. Слава силі Твоїй, слава сходженню Твоєму до нас.","The prophet Habakkuk foresaw your coming with the eyes of his mind, Lord, and therefore cried: God shall come from the south. Glory to your power, glory to your condescension."},
        {"Господи Боже наш, мир подай нам; Господи Боже наш, прийми нас до Себе; Господи, крім Тебе іншого не знаємо, ім’я Твоє призиваємо.","Lord our God, grant us peace; Lord our God, make us your own; Lord, apart from you we know no other; we call upon your name."},
        {"Немов морські води, Чоловіколюбче, хвилі житейські збурюють мене; тому, як Іона, так взиваю до Тебе: піднеси від тління життя моє, Милосердний Господи.","As by the waters of the sea, Lover of mankind, I am tossed by the waves of life; therefore like Jonah I cry to you: raise my life from corruption, compassionate Lord."},
        {"Халдейська піч, вогнем розпалена, зрошувалася Духом за Божою присутністю; отроки співали: благословенний Ти, Боже отців наших.","The Chaldean furnace, kindled with fire, was refreshed by the Spirit at the presence of God; the youths sang: blessed are you, God of our fathers."},
        {"Ангели й небеса, Того, Хто сидить на престолі слави і як Бог невпинно прославляється, благословляйте, оспівуйте й превозносьте повіки.","Angels and heavens, bless, sing to and exalt forever him who sits on the throne of glory and is unceasingly glorified as God."},
        {"Чуже матерям дівство і дивне для дів дітонародження; у Тобі ж, Богородице, і те й інше звершилося. Тому Тебе всі племена земні невпинно величаємо.","Virginity is foreign to mothers and childbearing strange to virgins; yet in you, Mother of God, both were accomplished. Therefore all the tribes of the earth unceasingly magnify you."}
    };
    // Lenten Triodion: https://azbyka.ru/bogosluzhenie/nedelya-myasopustnaya/ ; https://hramnevskogo.ru/pravoslavnoe-bogosluzhenie/1270-verbnoe-voskresene-vsenoschnoe-bdenie.html ; https://foma.ru/utrenja-velikoj-subboty.html
    private static final String[][] MEATFARE_TEXT={
        {"Помічник і Покровитель став мені спасінням; Він Бог мій, і прославлю Його, Бог отця мого, і вознесу Його, бо Він славно прославився.","He became my helper and protector for salvation; he is my God, and I shall glorify him, my father's God, and I shall exalt him, for he is gloriously glorified."},
        {"На непохитному камені заповідей Твоїх, Христе, утверди помисел мій.","On the immovable rock of your commandments, Christ, establish my mind."},
        {"Почув пророк про пришестя Твоє, Господи, і злякався, що Ти хочеш від Діви народитися й людям явитися, і промовляв: почув я звістку про Тебе й злякався; слава силі Твоїй, Господи.","The prophet heard of your coming, Lord, and was afraid that you willed to be born of a Virgin and appear to mankind, and said: I heard the report of you and was afraid; glory to your power, Lord."},
        {"Від ночі пильно шукаючи Тебе, Чоловіколюбче, молюся: просвіти мене, молюся, і настав мене на заповіді Твої, і навчи мене, Спасе, чинити волю Твою.","Seeking you diligently from the night, Lover of mankind, I pray: enlighten me, I pray, and guide me to your commandments, and teach me, Savior, to do your will."},
        {"Взивав я всім серцем моїм до Щедрого Бога, і Він почув мене з пекла найглибшого й підніс від тління життя моє.","With all my heart I cried to the compassionate God, and he heard me from the depths of Hades and raised my life from corruption."},
        {"Згрішили ми, вчинили беззаконня, неправедно жили перед Тобою, не зберегли й не вчинили так, як Ти заповідав нам; але не віддай нас до кінця, Боже отців.","We have sinned, acted lawlessly and done wrong before you; we have neither kept nor fulfilled what you commanded us; but do not give us up utterly, God of our fathers."},
        {"Того, Кого небесні воїнства славлять і перед Ким тремтять херувими й серафими, всяке дихання і творіння, оспівуйте, благословляйте й превозносьте повіки.","Him whom the heavenly hosts glorify and before whom the cherubim and seraphim tremble, let every breath and creature sing, bless and exalt forever."},
        {"Безсіменного зачаття народження невимовне, Матері, що не пізнала мужа, плід нетлінний, бо Боже народження оновлює природу. Тому Тебе всі роди як Богоневісну Матір православно величаємо.","Ineffable is the birth from seedless conception, incorrupt the fruit of a Mother who knew no man; for God's birthgiving renews nature. Therefore all generations rightly magnify you as the Mother and Bride of God."}
    };
    private static final String[][] PALM_SUNDAY_TEXT={
        {"Явилися джерела безодні, вологи непричетні, і відкрилися основи моря, збуреного бурею, бо помахом звелів Ти йому, а вибраний народ спас, що співає Тобі переможну пісню, Господи.","The springs of the deep appeared free from moisture, and the foundations of the storm-tossed sea were revealed; for you rebuked it by a sign and saved the chosen people who sing you a song of victory, Lord."},
        {"Твердий камінь, що виточував воду, за велінням Твоїм розсічений, напоїв народ ізраїльський. Ти ж, Христе, є Камінь і Життя, на Якому утвердилася Церква, взиваючи: осанна, благословенний Ти, що йдеш.","The people of Israel drank from the hard rock that poured forth water, cleft at your command. But you, Christ, are the Rock and Life upon whom the Church is established, crying: hosanna, blessed are you who come."},
        {"Христос, що йде, — воістину Бог наш, прийде й не забариться, з гори, осіненої гущавиною, від Отроковиці, що народжує, не пізнавши мужа, — пророк колись говорить. Тому всі взиваємо: слава силі Твоїй, Господи.","Christ who comes is manifestly our God; he shall come and not delay, from the mountain overshadowed by the thicket, from the Maiden who bears without knowing man, says the prophet of old. Therefore we all cry: glory to your power, Lord."},
        {"На гору Сіон зійди, благовіснику, і, проповідуючи Єрусалиму, з силою піднеси голос: преславне сказано про Тебе, місто Боже. Мир Ізраїлеві й спасіння народам.","Go up to Mount Zion, O herald of good tidings, and preaching to Jerusalem lift up your voice with strength: glorious things are spoken of you, city of God. Peace upon Israel and salvation to the nations."},
        {"З веселістю взивали духи праведних: нині світові заповідається Новий Завіт, і нехай оновляться люди окропленням Божою Кров’ю.","With gladness the spirits of the righteous cried: today a New Covenant is established for the world, and let the people be renewed by the sprinkling of God's Blood."},
        {"Ти, що спас у вогні Авраамових отроків і погубив халдеїв, яких праведно спіткало правосуддя, прехвальний Господи, Боже отців наших, благословенний Ти.","You who saved Abraham's youths in the fire and slew the Chaldeans whom justice rightly overtook, most praised Lord, God of our fathers, blessed are you."},
        {"Веселися, Єрусалиме, торжествуйте, ті, що люблять Сіон: бо прийшов Господь сил, що царює повіки. Нехай уся земля благоговіє перед лицем Його і взиває: благословіть, усі діла Господні, Господа.","Rejoice, Jerusalem; celebrate, you who love Zion, for the Lord of hosts who reigns forever has come. Let all the earth stand in awe before him and cry: bless the Lord, all works of the Lord."},
        {"Бог Господь і явився нам. Влаштуйте свято і, веселячись, прийдіть; величаймо Христа з пальмовим віттям і гілками, у піснях взиваючи: благословенний Той, Хто йде в ім’я Господа, Спаса нашого.","God is the Lord and has appeared to us. Celebrate the feast and come rejoicing; let us magnify Christ with palms and branches, crying in hymns: blessed is he who comes in the name of the Lord, our Savior."}
    };
    private static final String[][] HOLY_SATURDAY_TEXT={
        {"Того, Хто колись морською хвилею покрив переслідувача-мучителя, під землею сховали діти спасенних; ми ж, немов отроковиці, співаємо Господеві, бо Він славно прославився.","Him who once covered the persecuting tyrant with a wave of the sea, the children of those saved hid beneath the earth; but we, like maidens, sing to the Lord, for he is gloriously glorified."},
        {"Тебе, що на водах підвісив усю землю без опори, творіння, побачивши повішеним на Голгофі, здригалося від великого жаху, взиваючи: немає святого, крім Тебе, Господи.","Creation, seeing you who suspended the whole earth unsupported upon the waters hanging on Golgotha, shuddered with great terror, crying: none is holy but you, Lord."},
        {"Передбачивши божественне самоприниження Твоє на хресті, Аввакум із жахом взивав: Ти знищив владу сильних, Благий, долучаючись до тих, хто в пеклі, як Всесильний.","Foreseeing your divine self-emptying on the Cross, Habakkuk cried in awe: you have cut down the dominion of the mighty, O Good One, joining those in Hades as almighty."},
        {"Побачивши незахідне світло Твого милостивого богоявлення нам, Христе, Ісая, вставши вночі на утреню, взивав: воскреснуть мертві, встануть ті, хто в гробах, і всі земнородні зрадіють.","Seeing the light that never sets of your merciful manifestation to us, Christ, Isaiah rose from the night at dawn and cried: the dead shall rise, those in the tombs shall arise, and all the earthborn shall rejoice."},
        {"Був схоплений, але не втриманий у нутрощах кита Іона: бо, носячи образ Тебе, що страждав і був відданий погребінню, він вийшов зі звіра, немов із чертога, і взивав до вартових: ті, хто стереже марне й оманливе, залишили ви цю милість.","Jonah was seized but not held in the belly of the sea creature; bearing your image, you who suffered and were given over to burial, he came forth from the creature as from a chamber and cried to the guards: you who guard vain and false things have forsaken this mercy."},
        {"Невимовне чудо: Той, Хто визволив преподобних отроків у печі з полум’я, покладається у гріб мертвим, бездиханним, на спасіння нас, що оспівуємо: Визволителю Боже, благословенний Ти.","Ineffable wonder: he who delivered the holy youths from the flame in the furnace is laid dead and breathless in a tomb, for the salvation of us who sing: God our Deliverer, blessed are you."},
        {"Жахнися, тремтяче небо, і нехай похитнуться основи землі: бо ось до мертвих зараховується Живий у вишніх і в малому гробі приймається як подорожній. Його, отроки, благословляйте, священники, оспівуйте, люди, превозносьте повіки.","Be awestruck, trembling heaven, and let the foundations of the earth be shaken: for behold, he who lives on high is reckoned among the dead and received as a stranger in a small tomb. Bless him, youths; sing to him, priests; exalt him forever, peoples."},
        {"Не ридай наді Мною, Мати, бачачи у гробі Сина, Якого без сімені зачала в лоні: бо воскресну і прославлюся, і вознесу зі славою невпинно як Бог тих, хто з вірою й любов’ю величає Тебе.","Weep not for me, Mother, seeing in the tomb the Son whom you conceived in your womb without seed: for I shall rise and be glorified, and as God I shall exalt in glory unceasingly those who magnify you with faith and love."}
    };
    // https://pravoslavnyi.narod.ru/Triodion/ProdigalSon/prodigalson_2.htm
    private static final String[][] PRODIGAL_TEXT={
        {"Прийнявши Мойсеєву пісню, взивай, душе: Помічник і Покровитель став мені спасінням; Він Бог мій, і прославлю Його.","Taking up the song of Moses, cry, my soul: my Helper and Protector became my salvation; he is my God, and I shall glorify him."},
        {"Неплідний мій розум зроби плідним, Боже, Творче доброго, Насадителю благ, з Твого милосердя.","Make my barren mind fruitful, God, Worker of good and Planter of blessings, through your compassion."},
        {"Передбачивши Твоє народження від Діви, пророк провістив, взиваючи: почув я звістку про Тебе й злякався, бо від півдня і зі святої осіненої гори прийшов Ти, Христе.","Foreseeing your birth from the Virgin, the prophet proclaimed, crying: I heard the report of you and was afraid, for you came from the south and from the holy overshadowed mountain, Christ."},
        {"Коли минула ніч, наблизився день, і світло засяяло світові; тому хвалять Тебе ангельські чини й славословить Тебе все суще.","When night had passed, the day drew near and light shone upon the world; therefore the ranks of angels praise you and all things glorify you."},
        {"У глибині гріховній утримуваний я, Спасе, і в безодні житейській збурений; але, як Іону від звіра, так і мене від пристрастей піднеси й спаси мене.","I am held in the depths of sin, Savior, and tossed in the abyss of life; but as Jonah from the sea creature, raise me from the passions and save me."},
        {"Наслідуючи херувимів, отроки в печі ликували, взиваючи: благословенний Ти, Боже, бо істиною й судом навів Ти все це заради гріхів наших, прехвальний і препрославлений повіки.","Imitating the cherubim, the youths rejoiced in the furnace, crying: blessed are you, God, for in truth and judgment you brought all these things upon us for our sins, most praised and glorified forever."},
        {"Того, Хто колись у купині на Синайській горі прообразував Мойсеєві чудо Діви, оспівуйте, благословляйте й превозносьте повіки.","Him who of old in the bush on Mount Sinai prefigured to Moses the wonder of the Virgin, sing, bless and exalt forever."},
        {"Хто із земнородних чув таке? Або хто коли бачив, щоб Діва зачала в лоні й безболісно народила Немовля? Таке Твоє чудо і Тебе, Чиста Богородице, величаємо.","Who among the earthborn has heard such a thing? Or who has ever seen a Virgin conceive in her womb and bear an infant without pain? We magnify this wonder of yours, and you, pure Mother of God."}
    };
    // Holy Week: Slavonic Triodion, Matins (not Compline); see
    // https://azbyka.ru/bogosluzhenie/strastnaja-sedmica-velikij-ponedelnik/
    // https://pravoslavnyi.narod.ru/Triodion/PassionWeek/g_tuesday_2.htm
    // https://azbyka.ru/bogosluzhenie/strastnaya-sedmicza-velikaya-sreda/
    // https://prav-molitva.ru/post/text/kanon_vel_chetverg.html
    // https://azbyka.ru/bogosluzhenie/strastnaya-sedmicza-velikaya-pyatnicza/
    // https://azbyka.ru/otechnik/Pravoslavnoe_Bogosluzhenie/sluzhby-tretej-sedmitsy-velikogo-posta/7
    private static final String[][] HOLY_MONDAY_ODES={
        {"1","Господеві, Який Своїм Божим велінням осушив непрохідне бурхливе море й наставив народ ізраїльський пройти ним пішки, співаємо, бо Він славно прославився.","We sing to the Lord who by his divine command dried up the impassable, surging sea and guided the people of Israel through it on foot, for he is gloriously glorified."},
        {"8","Вогонь невтомний, живлений безмірною кількістю палива, злякався непорочного тіла благочестивих отроків, відповідного їхній душі, і відступив. Коли ж згасло невгасиме полум’я, лунала вічна пісня: усі діла, співайте Господеві й превозносьте Його повіки.","The untiring fire, fed by immeasurable fuel, feared the undefiled bodies of the pious youths, in harmony with their souls, and withdrew. As the ever-living flame withered, the everlasting song was sung: all works, sing to the Lord and exalt him forever."},
        {"9","Возвеличив Ти, Христе, Богородицю, що народила Тебе; від Неї, Творче наш, Ти зодягнувся в тіло, подібне до нашого за стражданнями, що визволяє від прогрішень наших. Її ублажаючи, усі роди Тебе величаємо.","You magnified, Christ, the Mother of God who bore you, from whom you, our Creator, clothed yourself in a body subject to suffering like ours, releasing us from our transgressions. Calling her blessed, all generations magnify you."}
    };
    private static final String[][] HOLY_TUESDAY_ODES={
        {"8","Не скорившись велінню мучителя, троє преподобних отроків, у піч укинуті, сповідували Бога, співаючи: благословіть, діла Господні, Господа.","Not obeying the tyrant's command, the three holy youths, cast into the furnace, confessed God in song: bless the Lord, works of the Lord."},
        {"9","Тебе, що вмістила в лоні Невмістимого Бога й народила світові Радість, оспівуємо, Богородице Діво.","We sing to you, Virgin Mother of God, who contained the Uncontainable God in your womb and bore Joy to the world."}
    };
    private static final String[][] HOLY_WEDNESDAY_ODES={
        {"3","Утвердивши мене на камені віри, Ти широко відкрив уста мої проти ворогів моїх, бо зрадів дух мій, співаючи: немає святого, як Бог наш, і немає праведного понад Тебе, Господи.","Having established me upon the rock of faith, you opened wide my mouth against my enemies, for my spirit rejoiced in singing: none is holy like our God, and none is righteous beyond you, Lord."},
        {"8","Коли слово мучителя взяло гору, усемеро розпалено було колись піч, у якій отроки не опалилися, знехтувавши царським велінням, але взивали: усі діла Господні, співайте Господеві й превозносьте Його повіки.","When the tyrant's word prevailed, the furnace was once heated sevenfold; in it the youths were not burned, having trampled the king's command, but cried: all works of the Lord, sing to the Lord and exalt him forever."},
        {"9","З чистими душами й неоскверненими устами прийдіть, возвеличимо Непорочну й Пречисту Матір Еммануїла, через Неї приносячи молитву до Народженого від Неї: пощади душі наші, Христе Боже, і спаси нас.","With pure souls and undefiled lips, come, let us magnify the immaculate and all-pure Mother of Emmanuel, through her offering prayer to him born of her: spare our souls, Christ God, and save us."}
    };
    private static final String[][] HOLY_THURSDAY_ODES={
        {"1","Розсіченим жезлом розсікається Червоне море, й осушується глибина, що живить хвилі, ставши водночас проходом для беззбройних і гробом для озброєних. Лунала ж боголіпна пісня: славно прославився Христос, Бог наш.","By the cleft rod the Red Sea is parted and the wave-feeding deep is dried, becoming a passage for the unarmed and a grave for the armed. A song befitting God was sung: Christ our God is gloriously glorified."},
        {"3","Будучи Господом усіх і Творцем, Бог, Безстрасний, применшивши Себе, з’єднав із Собою створене; Сам будучи Пасхою за тих, за кого мав померти, наперед приніс Себе в жертву, взиваючи: їжте Тіло Моє й утверджуйтеся вірою.","Being Lord of all and Creator, God, the impassible One, emptied himself and united creation to himself; himself the Passover for those for whom he was to die, he offered himself beforehand, crying: eat my Body and be established in faith."},
        {"4","Передбачивши невимовне таїнство Твоє, Христе, пророк провістив: явив Ти міцну любов сили Твоєї, Отче Щедрий, бо Єдинородного Сина, Благий, послав у світ як очищення.","Foreseeing your ineffable mystery, Christ, the prophet proclaimed: you have shown the steadfast love of your power, compassionate Father, for you, Good One, sent your only-begotten Son into the world as an atonement."},
        {"5","Апостоли, зв’язані союзом любові, віддавши себе Христові, що владарює над усіма, очищали прекрасні ноги, щоб благовістити всім мир.","The apostles, bound by the bond of love, having committed themselves to Christ who rules over all, cleansed their beautiful feet to proclaim peace to all."},
        {"6","Найглибша безодня гріхів оточила мене, і, вже не терплячи хвилювання, як Іона до Владики, взиваю до Тебе: від тління піднеси мене.","The uttermost abyss of sins surrounded me, and no longer enduring the turmoil, like Jonah to the Master I cry to you: raise me from corruption."},
        {"7","Отроки у Вавилоні не злякалися полум’я печі, але, кинуті посеред полум’я й зрошувані, співали: благословенний Ти, Господи, Боже отців наших.","The youths in Babylon feared not the flame of the furnace, but cast into the midst of the flame and refreshed with dew, sang: blessed are you, Lord, God of our fathers."},
        {"8","Блаженні юнаки у Вавилоні, наражаючись на небезпеку заради законів отців, знехтували безумним велінням царя і, з’єднавшись із Тим, через Кого не були спалені вогнем, оспівували Владиці достойну пісню: діла, співайте Господеві й превозносьте Його повіки.","The blessed youths in Babylon, facing danger for the laws of their fathers, despised the king's foolish command; united with him through whom they were not consumed by fire, they sang a worthy hymn to the Sovereign: works, sing to the Lord and exalt him forever."},
        {"9","Гостинністю Владики й безсмертною трапезою на горньому місці, вірні, прийдіть насолодімося з піднесеними умами, від Слова навчившись високого слова, Якого величаємо.","Come, faithful, with minds lifted up let us enjoy the Master's hospitality and immortal table in the upper room, learning the lofty word from the Word, whom we magnify."}
    };
    private static final String[][] HOLY_FRIDAY_ODES={
        {"5","До Тебе від ранку прямую, Слове Боже, що заради милосердя незмінно применшив Себе й безстрасно прихилився до страждань; мир подай мені, падшому, Чоловіколюбче.","At dawn I seek you, Word of God, who for mercy's sake emptied yourself without change and impassibly inclined toward suffering; grant peace to me, fallen as I am, Lover of mankind."},
        {"8","Стовп богопротивної злоби викрили божественні отроки; зборище ж беззаконних, що лютує проти Христа, замишляє марне, силкується вбити Того, Хто тримає життя у Своїй долоні, Якого все творіння благословляє, прославляючи повіки.","The divine youths exposed the pillar of wickedness opposed to God; the assembly of the lawless raging against Christ devises vain things, seeking to kill him who holds life in his hand, whom all creation blesses and glorifies forever."},
        {"9","Чеснішу за херувимів і незрівнянно славнішу за серафимів, що без тління Бога Слово народила, істинну Богородицю, Тебе величаємо.","More honorable than the cherubim and incomparably more glorious than the seraphim, who without corruption bore God the Word, truly Mother of God, we magnify you."}
    };
    private static final String[][] LENT_CROSS_ODES={
        {"1","Божественний Хрест Твій прообразував колись Мойсей, провівши Ізраїля через Червоне море, жезлом розсікши воду й оспівуючи Тобі пісню виходу, Христе Боже.","Moses once prefigured your most divine Cross, leading Israel through the Red Sea, cleaving the water with his rod and singing you the hymn of exodus, Christ God."},
        {"3","Утверди, Владико Христе, Хрестом мене на камені віри, щоб не похитнули мого розуму напади злого ворога, бо Ти єдиний Святий.","Establish me by your Cross, Master Christ, upon the rock of faith, lest my mind be shaken by the assaults of the evil enemy, for you alone are holy."},
        {"4","Велике світило, побачивши Тебе на Хресті, Сильний, затремтіло й сховало свої промені; усе ж творіння зі страхом оспівало Твоє довготерпіння, бо сповнилася земля хвали Твоєї.","The great luminary, seeing you upon the Cross, Mighty One, trembled and hid its rays; all creation sang with awe of your long-suffering, for the earth was filled with your praise."},
        {"5","Від ранку оспівуємо Тебе, щедрий Спасе, здобувши мир Хрестом Твоїм, яким Ти оновив людський рід, вводячи нас до незахідного світла.","At dawn we sing to you, compassionate Savior, having found peace through your Cross, by which you renewed the human race, leading us into the light that never sets."},
        {"6","Образ божественного Хреста Іона в череві кита наперед накреслив простягнутими руками і був спасенний від звіра силою Твоєю, Слове.","Jonah in the belly of the sea creature traced beforehand the image of the divine Cross with outstretched hands, and was seen saved from the creature by your power, O Word."},
        {"7","Ти, що визволив отроків із полум’я, прийнявши плоть, прийшов на землю і, прибитий до Хреста, дарував нам спасіння, Христе, єдиний благословенний і препрославлений Боже отців.","You who delivered the youths from the flame came to earth taking flesh, and nailed to the Cross granted us salvation, Christ, the only blessed and glorified God of the fathers."},
        {"8","Кинутий у рів левів, великий серед пророків Даниїл колись хрестоподібно простягнув руки і спасся неушкодженим від їхніх зубів, благословляючи Христа Бога повіки.","Cast into the lions' den, Daniel, great among the prophets, once stretched his hands in the form of a cross and escaped unharmed from their jaws, blessing Christ God forever."},
        {"9","О Мати Діво й істинна Богородице, що безсіменно народила Христа Бога нашого, Який тілом зійшов на Хрест, Тебе всі вірні достойно з Ним нині величаємо.","O Virgin Mother and true Mother of God, who bore without seed Christ our God, lifted upon the Cross in the flesh, all we faithful now worthily magnify you with him."}
    };
    // Last canon of Lazarus Saturday: https://azbyka.org/otechnik/Pravoslavnoe_Bogosluzhenie/sluzhby-shestoj-sedmitsy-velikogo-posta/6
    // Universal memorial Saturdays: https://azbyka.org/bogosluzhenie/troiczkaya-roditelskaya-subbota/
    private static final String[][] LAZARUS_ODES={
        {"1","Пройшовши воду, немов сушу, і єгипетського лиха уникнувши, ізраїльтянин взивав: Визволителеві й Богові нашому співаймо.","Having passed through the water as dry land and escaped the evil of Egypt, the Israelite cried: let us sing to our Deliverer and God."},
        {"3","Творче небесного зводу, Господи, і Будівничий Церкви, утверди мене у Твоїй любові, Вершино прагнень, Утвердження вірних, єдиний Чоловіколюбче.","Maker of the heavenly vault, Lord, and Builder of the Church, establish me in your love, summit of desires, foundation of the faithful, only Lover of mankind."},
        {"7","Прийшовши з Юдеї, отроки у Вавилоні колись вірою в Тройцю подолали полум’я печі, співаючи: Боже отців, благословенний Ти.","The youths who came from Judea to Babylon once overcame the furnace flame by faith in the Trinity, singing: God of our fathers, blessed are you."},
        {"8","Царя Небесного, Якого оспівують ангельські воїнства, хваліть і превозносьте повіки.","Praise and exalt forever the heavenly King whom the angelic hosts hymn."},
        {"9","Воістину Богородицею Тебе сповідуємо ми, Тобою спасенні, Діво Чиста, з безплотними хорами Тебе величаючи.","We who have been saved through you confess you truly as Mother of God, pure Virgin, magnifying you with the bodiless choirs."}
    };
    private static final String[][] MEMORIAL_ODES={
        {"1","Пісню вознесімо, люди, дивному Богові нашому, Який визволив Ізраїля від рабства, співаючи переможну пісню й взиваючи: Тобі Єдиному, Владико, співаємо.","Let us raise a song, O people, to our wondrous God who freed Israel from bondage, singing the song of victory and crying: to you alone, Master, we sing."},
        {"2","Дивіться, дивіться, що Я — Бог ваш, перед віками народжений від Отця і в останні часи без мужа зачатий від Діви, Який зруйнував гріх праотця Адама як Чоловіколюбець.","See, see that I am your God, begotten of the Father before the ages and in the latter days conceived of the Virgin without a man, who destroyed the sin of our forefather Adam as the Lover of mankind."},
        {"3","Ти, що рукою Твоєю утвердив небеса, Слове Божий, просвіченням істинного пізнання Тебе утверди й серця нас, що на Тебе уповаємо.","You who established the heavens by your hand, Word of God, establish also the hearts of us who hope in you by the illumination of true knowledge of you."},
        {"4","Тебе, Слове, що з осіненої гори, єдиної Богородиці, зволив воплотитися, пророк боговидно споглядав і зі страхом славословив силу Твою.","The prophet beheld in a divine vision you, O Word, who willed to become incarnate from the overshadowed mountain, the sole Mother of God, and with awe glorified your power."},
        {"5","Від ранку прямує дух мій до Тебе, Боже, бо світло — веління Твого пришестя; ними осяй розум наш, Владико, і настав на стежку життя.","At dawn my spirit seeks you, O God, for the commands of your coming are light; illumine our mind by them, Master, and guide us on the path of life."},
        {"6","Прийми мене, Чоловіколюбче, охопленого багатьма гріхами, що припадаю до Твоїх щедрот, як пророка, Господи, і спаси мене.","Receive me, Lover of mankind, held fast by many sins and falling before your compassions, as you received the prophet, Lord, and save me."},
        {"7","Ти, що на початку заснував землю і Словом утвердив небеса, благословенний Ти повіки, Господи Боже отців наших.","You who founded the earth in the beginning and established the heavens by the Word, blessed are you forever, Lord God of our fathers."},
        {"8","Того, Хто прославився на святій горі й у вогненній купині явив Мойсеєві таїнство Приснодіви, Господа, оспівуйте й превозносьте повіки.","Sing to the Lord who was glorified on the holy mountain and revealed to Moses in the burning bush the mystery of the Ever-Virgin, and exalt him forever."},
        {"9","Різдво від Приснодіви, наперед явлене законодавцеві на горі у вогні й купині на спасіння нас, вірних, невмовкними піснями величаємо.","With unceasing hymns we magnify the birth from the Ever-Virgin, revealed beforehand to the lawgiver on the mountain in fire and the bush for the salvation of us, the faithful."}
    };
    static String[][] specialOdes(Cycle c){
        switch(c){
            case HOLY_MONDAY:return HOLY_MONDAY_ODES;
            case HOLY_TUESDAY:return HOLY_TUESDAY_ODES;
            case HOLY_WEDNESDAY:return HOLY_WEDNESDAY_ODES;
            case HOLY_THURSDAY:return HOLY_THURSDAY_ODES;
            case HOLY_FRIDAY:return HOLY_FRIDAY_ODES;
            case LENT_CROSS:return LENT_CROSS_ODES;
            case LAZARUS:return LAZARUS_ODES;
            case MEMORIAL:return MEMORIAL_ODES;
            default:return null;
        }
    }
    static String text(Cycle c,int ode,boolean en){
        if(c==null)return null;
        if(c==Cycle.ORTHODOXY)return HymnCycle.resurrectionIrmos(4,ode,en);
        // Lazarus: odes 4, 5 and 6 are shared with the eighth-tone irmologion.
        if(c==Cycle.LAZARUS&&(ode==4||ode==5||ode==6))return HymnCycle.resurrectionIrmos(8,ode,en);
        String[][] special=specialOdes(c);
        if(special!=null){
            for(String[] row:special)if(Integer.parseInt(row[0])==ode)return row[en?2:1];
            return null;
        }
        if(c==Cycle.CHEESEFARE)return HymnCycle.resurrectionIrmos(6,ode,en);
        if(c==Cycle.NATIVITY_BOTH||c==Cycle.THEOPHANY_BOTH){
            Cycle first=c==Cycle.NATIVITY_BOTH?Cycle.NATIVITY:Cycle.THEOPHANY;
            Cycle second=c==Cycle.NATIVITY_BOTH?Cycle.NATIVITY_SECOND:Cycle.THEOPHANY_SECOND;
            String a=text(first,ode,en),b=text(second,ode,en);
            return a==null||b==null?null:a+"\n\n"+b;
        }
        String[][] rows=c==Cycle.COMMON?COMMON_TEXT:c==Cycle.PASCHA?PASCHA_TEXT:c==Cycle.CROSS?CROSS_TEXT:c==Cycle.NATIVITY?NATIVITY_TEXT:c==Cycle.THEOPHANY?THEOPHANY_TEXT:c==Cycle.MEETING?MEETING_TEXT:c==Cycle.TRANSFIGURATION?TRANSFIGURATION_TEXT:c==Cycle.DORMITION?DORMITION_TEXT:c==Cycle.NATIVITY_SECOND?NATIVITY_SECOND_TEXT:c==Cycle.THEOPHANY_SECOND?THEOPHANY_SECOND_TEXT:c==Cycle.BLIND_ASCENSION?BLIND_ASCENSION_TEXT:c==Cycle.ASCENSION_PENTECOST?ASCENSION_PENTECOST_TEXT:c==Cycle.MIDPENTECOST?MIDPENTECOST_TEXT:c==Cycle.MEATFARE?MEATFARE_TEXT:c==Cycle.PALM_SUNDAY?PALM_SUNDAY_TEXT:c==Cycle.HOLY_SATURDAY?HOLY_SATURDAY_TEXT:c==Cycle.PRODIGAL?PRODIGAL_TEXT:null;
        if(rows==null)return null;
        for(int i=0;i<ODES.length;i++)if(ODES[i]==ode)return rows[i][en?1:0];
        return null;
    }
    static boolean fullFestalMatins(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return false;
        int e=LectionaryCycle.elapsed(j,s),d=LectionaryCycle.deltaToUpcoming(j,s);
        if(e<=6||e==24||e==31||e==38||e==39||e==47||e==48||e==49||e==55||d>=-8||d==-57)return true;
        int k=LectionaryCycle.fixedKey(j,s);
        if(k==1205||k==1231||k==114||k==813||k==823||k==921)return true;
        int y=s.date(j)[0],f=MeetingCycle.feastDelta(j,s);
        if(f<=-48&&j==s.pascha(y)+MeetingCycle.endDelta(f))return true;
        ServiceRank.Rank r=ServiceRank.fixedRank(k);
        return Math.floorMod(j,7)==6||(r!=null&&r.doxology);
    }
    static Cycle cycle(int j,CalendarStyle s){
        if(!fullFestalMatins(j,s))return null;
        int k=LectionaryCycle.fixedKey(j,s),e=LectionaryCycle.elapsed(j,s),d=LectionaryCycle.deltaToUpcoming(j,s);
        // Combined Annunciation services need Mark chapters rather than a generic cycle.
        if(k==325)return null;
        if(d==-8)return Cycle.LAZARUS;
        if(d==-7)return Cycle.PALM_SUNDAY;
        if(d==-6)return Cycle.HOLY_MONDAY;
        if(d==-5)return Cycle.HOLY_TUESDAY;
        if(d==-4)return Cycle.HOLY_WEDNESDAY;
        if(d==-3)return Cycle.HOLY_THURSDAY;
        if(d==-2)return Cycle.HOLY_FRIDAY;
        if(d==-1)return Cycle.HOLY_SATURDAY;
        if(d>=-8)return Cycle.TRIODION;
        // The extreme proleptic calendar can overlap otherwise disjoint feasts.
        if(e<=55&&HymnCycle.fixed(j,s)!=null)return null;
        if(e==24||e==31)return Cycle.MIDPENTECOST;
        if(e==42||e==39||e==47||e>=49&&e<=55)return Cycle.ASCENSION_PENTECOST;
        if(e==48)return Cycle.MEMORIAL;
        if(e==35||e==38||e>=40&&e<=46)return Cycle.BLIND_ASCENSION;
        if(e>=0&&e<=37)return Cycle.PASCHA;
        int y=s.date(j)[0],p=s.pascha(y),f=MeetingCycle.feastDelta(j,s);
        int end=p+MeetingCycle.endDelta(f);
        // Meatfare Sunday retains its Triodion canon during the fore-/afterfeast,
        // but on the Meeting itself the festal canon takes precedence.
        boolean meetingService=f<=-48&&j==p+MeetingCycle.serviceDelta(f);
        if(d==-56&&!meetingService)return Cycle.MEATFARE;
        if(d==-28)return Cycle.LENT_CROSS;
        if(d==-42)return Cycle.ORTHODOXY;
        // The universal memorial service on Meatfare Saturday is displaced by the Meeting itself.
        if(d==-57&&!meetingService)return Cycle.MEMORIAL;
        if(k==101||k==106)return Cycle.THEOPHANY_BOTH;
        if(k>=101&&k<=114)return Cycle.THEOPHANY;
        if(k>=115&&k<=209&&f<=-48&&j<=end)return Cycle.MEETING;
        if(d==-49)return Cycle.CHEESEFARE;
        if(d==-63)return Cycle.PRODIGAL;
        if(k==1205)return Cycle.NATIVITY_SECOND;
        if(k==1225)return Cycle.NATIVITY_BOTH;
        if(k>=1121)return Cycle.NATIVITY;
        if(k>=801&&k<=806||k==813||k>=824&&k<=921)return Cycle.CROSS;
        if(k>=807&&k<=812)return Cycle.TRANSFIGURATION;
        if(k>=814&&k<=823)return Cycle.DORMITION;
        return Cycle.COMMON;
    }
    static List<String> notes(int j,CalendarStyle s,boolean en){
        List<String> out=new ArrayList<>();
        Cycle c=cycle(j,s);
        if(c==null)return out;
        // The incipit is a standard liturgical identifier even for a cycle
        // whose complete bilingual text is not yet included.
        String label=(en?"Matins · katavasia: ":"Утреня · катавасія: ")+c.label(en);
        if(c.tone!=0)label+=(en?" · tone ":" · глас ")+c.tone;
        out.add(label);
        StringBuilder b=new StringBuilder();
        for(int ode=1;ode<=9;ode++){
            String hymn=text(c,ode,en);
            if(hymn==null)continue;
            if(b.length()>0)b.append("\n\n");
            b.append(en?"Ode ":"Пісня ").append(ode).append(". ").append(hymn);
        }
        if(b.length()>0)out.add(b.toString());
        return out;
    }
}
