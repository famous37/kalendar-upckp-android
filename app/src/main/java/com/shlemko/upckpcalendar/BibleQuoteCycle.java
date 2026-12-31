package com.shlemko.upckpcalendar;

import java.util.Arrays;
import java.util.List;

/** Editorial daily selection, not a claim to be an additional appointed lection. */
final class BibleQuoteCycle {
    private static final int[] MONTH_START={0,31,60,91,121,152,182,213,244,274,305,335};
    private static final int[] MONTH_LENGTH={31,29,31,30,31,30,31,31,30,31,30,31};
    static final class Quote {
        final String id,reference,text,theme,edition;
        final boolean excerpt;
        Quote(String[] row,boolean en){
            id=row[0];reference=row[en?2:1];text=row[en?4:3];theme=theme(row[5],en);
            edition=en?("ot".equals(row[6])?"Updated Brenton English Septuagint":"American Standard Version Byzantine Text"):
                "Біблія в перекладі Патріярха Філарета · УПЦ Київського Патріярхату";
            excerpt="excerpt".equals(row[7]);
        }
        String citation(boolean en){return reference+(excerpt?(en?" · excerpt":" · уривок"):"");}
        String shareText(boolean en){return text+"\n\n"+citation(en);}
        List<String> rows(){return Arrays.asList(reference,text,theme,edition,excerpt?"excerpt":"verse");}
    }
    private static String tr(boolean en,String uk,String english){return en?english:uk;}
    private static String theme(String code,boolean en){
        switch(code){
            case "faith":return tr(en,"Віра й життя у Христі","Faith and life in Christ");
            case "prayer":return tr(en,"Молитва й уповання","Prayer and trust");
            case "repentance":return tr(en,"Покаяння й милосердя","Repentance and mercy");
            case "hope":return tr(en,"Надія й оновлення життя","Hope and renewal");
            case "love":return tr(en,"Любов до ближнього","Love of neighbour");
            case "church":return tr(en,"Святий Дух і Церква","The Holy Spirit and the Church");
            case "wisdom":return tr(en,"Мудрість і праведність","Wisdom and righteousness");
            case "light":return tr(en,"Боже світло","Divine light");
            case "praise":return tr(en,"Хвала й подяка Богові","Praise and thanksgiving");
            case "service":return tr(en,"Служіння й добрі діла","Service and good works");
            case "steadfast":return tr(en,"Терпіння й твердість у вірі","Endurance and steadfast faith");
            case "prophecy":return tr(en,"Обітниці Божі й пильність","God’s promises and watchfulness");
            case "publican":return tr(en,"Смирення митаря","The publican’s humility");
            case "prodigal":return tr(en,"Повернення блудного сина","Return of the prodigal son");
            case "judgment":return tr(en,"Милосердя й Страшний суд","Mercy and the Last Judgement");
            case "forgiveness":return tr(en,"Прощення","Forgiveness");
            case "lent":return tr(en,"Великий піст · покаяння","Great Lent · repentance");
            case "orthodoxy":return tr(en,"Торжество Православ’я","Triumph of Orthodoxy");
            case "grace":return tr(en,"Благодать Божа","Divine grace");
            case "cross":return tr(en,"Хрест Господній","The Cross of the Lord");
            case "theotokos":return tr(en,"Пошанування Пресвятої Богородиці","Honouring the Most Holy Theotokos");
            case "lazarus":return tr(en,"Воскресіння Лазаря","Raising of Lazarus");
            case "palm":return tr(en,"Вхід Господній у Єрусалим","Entry of the Lord into Jerusalem");
            case "holy":return tr(en,"Страсний тиждень","Holy Week");
            case "pascha":return tr(en,"Світле Христове Воскресіння","Christ’s bright Resurrection");
            case "paschal":return tr(en,"Пасхальна радість і надія","Paschal joy and hope");
            case "thomas":return tr(en,"Фомина неділя · віра","Thomas Sunday · faith");
            case "memorial":return tr(en,"Уповання на воскресіння","Hope of the resurrection");
            case "myrrh":return tr(en,"Жінки-мироносиці","The Myrrh-bearing Women");
            case "paralytic":return tr(en,"Зцілення розслабленого","Healing of the paralytic");
            case "midpentecost":return tr(en,"Переполовення · вода жива","Mid-Pentecost · living water");
            case "samaritan":return tr(en,"Самарянка · вода життя","Samaritan woman · water of life");
            case "blind":return tr(en,"Неділя сліпого · світло","Sunday of the blind man · light");
            case "ascension":return tr(en,"Вознесіння Господнє","Ascension of the Lord");
            case "fathers":return tr(en,"Єдність віри","Unity of faith");
            case "pentecost":return tr(en,"П’ятидесятниця","Pentecost");
            case "spirit":return tr(en,"Життя у Святому Духові","Life in the Holy Spirit");
            case "saints":return tr(en,"Свідчення святих","Witness of the saints");
            case "circumcision":return tr(en,"Обрізання Господнє","Circumcision of the Lord");
            case "theophany":return tr(en,"Святе Богоявлення","Holy Theophany");
            case "meeting":return tr(en,"Стрітення Господнє","Meeting of the Lord");
            case "annunciation":return tr(en,"Благовіщення","Annunciation");
            case "forerunner":return tr(en,"Іоан Предтеча","John the Forerunner");
            case "apostles":return tr(en,"Апостольське свідчення","Apostolic witness");
            case "transfiguration":return tr(en,"Преображення Господнє","Transfiguration of the Lord");
            case "indiction":return tr(en,"Початок церковного року","Beginning of the church year");
            case "word":return tr(en,"Слухання слова Божого","Hearing the word of God");
            case "nativity":return tr(en,"Різдво Христове","Nativity of Christ");
            case "martyr":return tr(en,"Свідчення мученика","Witness of the martyr");
            default:throw new IllegalStateException("Unrecognised devotional theme "+code);
        }
    }

    /** Principal moving days retain their own theme when a second fixed
     * commemoration shares that date. Annunciation on Holy Monday–Thursday
     * retains its special festal theme. Neither rule modifies appointed readings. */
    private static boolean principal(int delta){
        return delta>=-8&&delta<=7||delta==-70||delta==-63||delta==-56||delta==-49||delta==-48
            ||delta==-42||delta==-35||delta==-28||delta==-21||delta==-15||delta==-14||delta==9
            ||delta==14||delta==21||delta==24||delta==28||delta==35||delta==39||delta==42
            ||delta==48||delta==49||delta==50||delta==56||delta==63;
    }
    static Quote select(int j,CalendarStyle style,boolean en){
        if(!CalendarMath.supported(j))throw new IllegalArgumentException("Unsupported date");
        int[] civil=CalendarMath.fromJulianDayGregorian(j),old=style.date(j);
        int delta=j-style.pascha(civil[0]),md=old[1]*100+old[2];
        int moving=Arrays.binarySearch(BibleQuoteTexts.PASCHAL,delta);
        int fixed=Arrays.binarySearch(BibleQuoteTexts.FIXED,md);
        int row;
        if(fixed>=0&&(moving<0||!principal(delta)||(md==325&&delta>=-6&&delta<=-3)))
            row=BibleQuoteTexts.ORDINARY_COUNT+BibleQuoteTexts.PASCHAL.length+fixed;
        else if(moving>=0)row=BibleQuoteTexts.ORDINARY_COUNT+moving;
        else {
            // Rotate within the same meaningful church-month theme each civil
            // year, with seven steps (coprime to 29, 30 and 31). The church
            // month/day still determines the position, leap day is covered,
            // and the split Julian December at the civil-year edges uses
            // one consistent rotation throughout that civil year.
            int m=old[1]-1,offset=Math.floorMod((civil[0]-2027)*7,MONTH_LENGTH[m]);
            row=MONTH_START[m]+Math.floorMod(old[2]-1+offset,MONTH_LENGTH[m]);
        }
        return new Quote(BibleQuoteTexts.ROWS[row],en);
    }
    private BibleQuoteCycle(){}
}
