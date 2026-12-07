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
    static String text(Cycle c,int ode,boolean en){
        String[][] rows=c==Cycle.COMMON?COMMON_TEXT:c==Cycle.PASCHA?PASCHA_TEXT:c==Cycle.CROSS?CROSS_TEXT:c==Cycle.NATIVITY?NATIVITY_TEXT:null;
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
