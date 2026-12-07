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
        NATIVITY_BOTH(1,"Ірмоси обох різдвяних канонів","Irmoses of both Nativity canons");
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
    static String text(Cycle c,int ode,boolean en){
        String[][] rows=c==Cycle.COMMON?COMMON_TEXT:c==Cycle.PASCHA?PASCHA_TEXT:null;
        if(rows==null)return null;
        for(int i=0;i<ODES.length;i++)if(ODES[i]==ode)return rows[i][en?1:0];
        return null;
    }
    static boolean fullFestalMatins(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return false;
        int e=LectionaryCycle.elapsed(j,s),d=LectionaryCycle.deltaToUpcoming(j,s);
        if(e<=6||e==24||e==31||e==38||e==39||e==47||e==49||e==55||d>=-8)return true;
        ServiceRank.Rank r=ServiceRank.fixedRank(LectionaryCycle.fixedKey(j,s));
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
        if(d==-56||d==-49||d==-42||d==-28)return Cycle.TRIODION;
        int y=s.date(j)[0],p=s.pascha(y),f=MeetingCycle.feastDelta(j,s);
        int end=p+MeetingCycle.endDelta(f);
        if(k>=101&&k<=114)return Cycle.THEOPHANY;
        if(k>=115&&k<=209&&f<=-48&&j<=end)return Cycle.MEETING;
        if(d==-63)return Cycle.TRIODION;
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
