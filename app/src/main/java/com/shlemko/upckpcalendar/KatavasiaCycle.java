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
        TRIODION(0,"Катавасія Тріоді","Katavasia from the Triodion"),
        NATIVITY_BOTH(1,"Ірмоси обох різдвяних канонів","Irmoses of both Nativity canons"),
        THEOPHANY_BOTH(0,"Ірмоси обох канонів Богоявлення","Irmoses of both Theophany canons");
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
        {"Жезл від кореня Єссеєвого і квітка від нього, Христе, від Діви зросла Ти; з гори похвальної, осіненої, прийшов Ти, воплотившись від Тієї, що не пізнала мужа, Нематеріальний і Боже. Слава силі Твоїй, Господи.","A rod from the root of Jesse and a flower from it, Christ, you sprang from the Virgin; from the praised, overshadowed mountain you came, incarnate of her who knew no man, immaterial God. Glory to your power, Lord."},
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
    static String text(Cycle c,int ode,boolean en){
        String[][] rows=c==Cycle.COMMON?COMMON_TEXT:c==Cycle.PASCHA?PASCHA_TEXT:c==Cycle.CROSS?CROSS_TEXT:c==Cycle.NATIVITY?NATIVITY_TEXT:c==Cycle.THEOPHANY?THEOPHANY_TEXT:c==Cycle.MEETING?MEETING_TEXT:c==Cycle.TRANSFIGURATION?TRANSFIGURATION_TEXT:c==Cycle.DORMITION?DORMITION_TEXT:null;
        if(rows==null)return null;
        for(int i=0;i<ODES.length;i++)if(ODES[i]==ode)return rows[i][en?1:0];
        return null;
    }
    static boolean fullFestalMatins(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return false;
        int e=LectionaryCycle.elapsed(j,s),d=LectionaryCycle.deltaToUpcoming(j,s);
        if(e<=6||e==24||e==31||e==38||e==39||e==47||e==48||e==49||e==55||d>=-8)return true;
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
        if(d>=-8)return Cycle.TRIODION;
        // The extreme proleptic calendar can overlap otherwise disjoint feasts.
        if(e<=55&&HymnCycle.fixed(j,s)!=null)return null;
        if(e==24||e==31)return Cycle.MIDPENTECOST;
        if(e==42||e==39||e==47||e>=49&&e<=55)return Cycle.ASCENSION_PENTECOST;
        if(e==48)return Cycle.TRIODION;
        if(e==35||e==38||e>=40&&e<=46)return Cycle.BLIND_ASCENSION;
        if(e>=0&&e<=37)return Cycle.PASCHA;
        int y=s.date(j)[0],p=s.pascha(y),f=MeetingCycle.feastDelta(j,s);
        int end=p+MeetingCycle.endDelta(f);
        // Meatfare Sunday retains its Triodion canon during the fore-/afterfeast,
        // but on the Meeting itself the festal canon takes precedence.
        boolean meetingService=f<=-48&&j==p+MeetingCycle.serviceDelta(f);
        if(d==-56&&!meetingService)return Cycle.TRIODION;
        if(d==-42||d==-28)return Cycle.TRIODION;
        if(k==101||k==106)return Cycle.THEOPHANY_BOTH;
        if(k>=101&&k<=114)return Cycle.THEOPHANY;
        if(k>=115&&k<=209&&f<=-48&&j<=end)return Cycle.MEETING;
        if(d==-63||d==-49)return Cycle.TRIODION;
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
        if(text(c,1,en)==null){out.add(label);return out;}
        out.add(label);
        StringBuilder b=new StringBuilder();
        for(int ode:ODES){
            if(b.length()>0)b.append("\n\n");
            b.append(en?"Ode ":"Пісня ").append(ode).append(". ").append(text(c,ode,en));
        }
        out.add(b.toString());
        return out;
    }
}
