package com.shlemko.upckpcalendar;

/**
 * Computed movable commemorations and overview of fasting periods in the
 * traditional Julian Orthodox calendar. Not a replacement for the Typikon or
 * the yearly approved liturgical calendar of a particular jurisdiction.
 * No Android dependencies, so formulas are independently testable on the JVM.
 */
public final class LiturgicalCalendar {
    static final String NO_FAST_MARK = "Пісний період не позначено";
    private LiturgicalCalendar() { }

    /** Ordinary fixed festal periods, not a decision about precedence of services.
     * Meeting and Annunciation have separate Paschal-dependent rules. */
    private static final int[][] FESTAL_PERIODS={
        {1,2,6,14},{8,5,6,13},{8,14,15,23},{9,7,8,12},
        {9,13,14,21},{11,20,21,25},{12,20,25,31}
    };
    private static final String[][] FESTAL_NAMES={
        {"Богоявлення","Theophany"},
        {"Преображення Господнього","the Transfiguration of the Lord"},
        {"Успіння Пресвятої Богородиці","the Dormition of the Theotokos"},
        {"Різдва Пресвятої Богородиці","the Nativity of the Theotokos"},
        {"Воздвиження Хреста Господнього","the Exaltation of the Cross"},
        {"Введення в храм Пресвятої Богородиці","the Entry of the Theotokos into the Temple"},
        {"Різдва Христового","the Nativity of Christ"}
    };
    static String ordinaryFestalPeriod(int month,int day,boolean en){
        for(int i=0;i<FESTAL_PERIODS.length;i++){
            int[] f=FESTAL_PERIODS[i];
            if(month!=f[0]||day<f[1]||day>f[3]||day==f[2])continue;
            // The eve has its own heading; do not repeat it as a forefeast.
            if(month==1&&day==5||month==12&&day==24)return "";
            String label=day<f[2]?(en?"Forefeast of ":"Передсвято "):
                day==f[3]?(en?"Leavetaking of ":"Віддання "):(en?"Afterfeast of ":"Післясвято ");
            return label+FESTAL_NAMES[i][en?1:0];
        }
        return "";
    }


    /** A name for major movable days. Empty string for ordinary days. */
    public static String movableFeast(int year, int month, int day) {
        return movableFeast(year,month,day,CalendarStyle.JULIAN);
    }
    static String movableFeast(int year,int month,int day,CalendarStyle style) {
        int jdn = CalendarMath.gregorianToJdn(year, month, day);
        int p = style.pascha(year);
        int delta = jdn - p;
        int ann=style.jdn(year,3,25)-style.pascha(year);
        boolean canonTransferred=style!=CalendarStyle.GREGORIAN&&(ann==-18||ann==-17);
        if(canonTransferred&&delta==-19)return "Стояння преподобної Марії Єгипетської · перенесено";
        if(canonTransferred&&delta==-17)return "";
        switch (delta) {
            case -77: return "Неділя про Закхея";
            case -70: return "Неділя про митаря і фарисея";
            case -63: return "Неділя про блудного сина";
            case -56: return "Неділя м’ясопусна";
            case -49: return "Неділя сиропусна · Прощена неділя";
            case -57: return "Вселенська м’ясопусна поминальна субота";
            case -50: return "Собор усіх преподобних отців";
            case -43: return "Пам’ять великомученика Феодора Тирона";
            case -42: return "Торжество Православ’я";
            case -36: return "Поминальна субота другого тижня";
            case -35: return "Святителя Григорія Палами";
            case -29: return "Поминальна субота третього тижня";
            case -28: return "Хрестопоклонна неділя";
            case -22: return "Поминальна субота четвертого тижня";
            case -21: return "Преподобного Іоана Ліствичника";
            case -17: return "Стояння преподобної Марії Єгипетської";
            case -15: return "Похвала Пресвятої Богородиці";
            case -14: return "Преподобної Марії Єгипетської";
            case -6: return "Великий понеділок";
            case -5: return "Великий вівторок";
            case -4: return "Велика середа";
            case 9: return "Радониця";
            case 14: return "Неділя святих жінок-мироносиць";
            case 21: return "Неділя про розслабленого";
            case 28: return "Неділя про самарянку";
            case 35: return "Неділя про сліпого";
            case 38: return "Віддання Пасхи";
            case 47: return "Віддання свята Вознесіння Господнього";
            case 31: return "Віддання Переполовення П’ятидесятниці";
            case 42: return "Неділя святих отців Першого Вселенського Собору";
            case 48: return "Троїцька поминальна субота";
            case 55: return "Віддання П’ятидесятниці";
            case -48: return "Початок Великого посту";
            case -8: return "Лазарева субота";
            case -7: return "Вхід Господній у Єрусалим · Вербна неділя";
            case -3: return "Великий четвер";
            case -2: return "Велика п’ятниця";
            case -1: return "Велика субота";
            case 0: return "СВІТЛЕ ХРИСТОВЕ ВОСКРЕСІННЯ · ПАСХА";
            case 7: return "Антипасха · Фомина неділя";
            case 24: return "Переполовення П’ятидесятниці";
            case 39: return "ВОЗНЕСІННЯ ГОСПОДНЄ";
            case 49: return "ДЕНЬ СВЯТОЇ ТРОЙЦІ · П’ЯТИДЕСЯТНИЦЯ";
            case 50: return "День Святого Духа";
            case 56: return "Неділя всіх святих";
            case 63: return "Неділя всіх святих землі Української";
            default: return (delta >= 1 && delta <= 6) ? "Світлий тиждень" : "";
        }
    }

    /** Shared calendar intervals, independent of translation and food dispensations. */
    static final class FastContext {
        final int key,weekday,delta;
        final boolean lent,holyWeek,apostles,dormition,nativity,single,christmastide,free,cheese;
        FastContext(int jdn,CalendarStyle style){
            int[] civil=CalendarMath.fromJulianDayGregorian(jdn),old=style.date(jdn);
            key=old[1]*100+old[2];weekday=Math.floorMod(jdn,7);
            int p=style.pascha(civil[0]);
            delta=jdn-p;
            lent=delta>=-48&&delta<0;
            holyWeek=delta>=-6&&delta<0;
            apostles=delta>=57&&jdn<=style.jdn(old[0],6,28);
            dormition=key>=801&&key<=814;
            nativity=key>=1115&&key<=1224;
            single=key==105||key==829||key==914;
            christmastide=key>=1225||key<=104;
            free=christmastide||(delta>=-70&&delta<=-64)||(delta>=0&&delta<=6)||(delta>=49&&delta<=55);
            cheese=delta>=-55&&delta<=-49;
        }
        boolean multi(){return lent||apostles||dormition||nativity;}
        boolean conflict(){
            return (multi()||single)&&free
                ||lent&&(apostles||dormition||nativity||single)
                ||cheese&&(apostles||dormition||nativity||single)
                ||key==106&&(multi()||single);
        }
    }
    static boolean isFastFree(int year,int month,int day){
        return new FastContext(CalendarMath.gregorianToJdn(year,month,day),CalendarStyle.JULIAN).free;
    }

    /** An informational summary, not precise food permissions. */
    public static String fastSummary(int year, int month, int day) {
        return fastSummary(year,month,day,CalendarStyle.JULIAN);
    }
    static String fastSummary(int year,int month,int day,CalendarStyle style) {
        FastContext f=new FastContext(CalendarMath.gregorianToJdn(year,month,day),style);
        if(f.holyWeek)return "Страсний тиждень";
        if(f.lent)return "Великий піст";
        if(f.dormition)return "Успенський піст";
        if(f.nativity)return "Різдвяний піст";
        if(f.apostles)return "Петрів піст";
        if(f.single)return "Одноденний піст";
        if(f.christmastide)return "Святки · суцільний період";
        if(f.free)return "Суцільний тиждень";
        if(f.cheese)return "Сирний тиждень · без м’яса";
        if(f.key==106||f.key==1225)return NO_FAST_MARK;
        if(f.weekday==2)return "Середа · піст за загальним правилом";
        if(f.weekday==4)return "П’ятниця · піст за загальним правилом";
        return NO_FAST_MARK;
    }
}
