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
        int p = paschaForJdn(jdn,style);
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

    private static int paschaForJdn(int jdn,CalendarStyle style) {
        int[] civil = CalendarMath.fromJulianDayGregorian(jdn);
        int year = civil[0];
        int current = style.pascha(year);
        // Computed day may be in January/February: pick nearest applicable
        // Easter-year context for movable observances near year boundaries.
        if (jdn < current - 77) return style.pascha(year - 1);
        if (jdn > current + 300) return style.pascha(year + 1);
        return current;
    }

    /** Fasting dispensation throughout a full week or at Christmastide. */
    static boolean isFastFree(int year, int month, int day) {
        int jdn = CalendarMath.gregorianToJdn(year, month, day);
        int[] old = CalendarMath.gregorianToJulian(year,month,day);
        return fastFreePeriod(jdn - CalendarMath.orthodoxPaschaJdn(year),old[1],old[2]);
    }
    private static boolean fastFreePeriod(int delta, int m, int d) {
        return (m == 12 && d >= 25) || (m == 1 && d <= 4)
                || (delta >= -70 && delta <= -64) || (delta >= 0 && delta <= 6)
                || (delta >= 49 && delta <= 55);
    }

    /** An informational summary, not precise food permissions. */
    public static String fastSummary(int year, int month, int day) {
        return fastSummary(year,month,day,CalendarStyle.JULIAN);
    }
    static String fastSummary(int year,int month,int day,CalendarStyle style) {
        int jdn = CalendarMath.gregorianToJdn(year, month, day);
        int[] old = style.date(jdn);
        int m = old[1], d = old[2];
        int p = style.pascha(year);
        if (jdn >= p - 6 && jdn < p) return "Страсний тиждень";
        if (jdn >= p - 48 && jdn < p - 6) return "Великий піст";
        if (m == 8 && d <= 14) return "Успенський піст";
        if ((m == 11 && d >= 15) || (m == 12 && d <= 24)) return "Різдвяний піст";
        int apostlesStart = p + 57;
        int apostlesEnd = style.jdn(old[0], 6, 28);
        if (apostlesStart <= apostlesEnd && jdn >= apostlesStart && jdn <= apostlesEnd) return "Петрів піст";
        if ((m == 1 && d == 5) || (m == 8 && d == 29) || (m == 9 && d == 14))
            return "Одноденний піст";
        // Fast-free periods; the above fast checks take priority.
        if ((m == 12 && d >= 25) || (m == 1 && d <= 4)) return "Святки · суцільний період";
        if (fastFreePeriod(jdn - p,m,d)) return "Суцільний тиждень";
        if (jdn >= p - 55 && jdn <= p - 49) return "Сирний тиждень · без м’яса";
        // ISO independent weekday: JDN % 7 = 0 Monday, 2 Wednesday, 4 Friday.
        int weekday = Math.floorMod(jdn, 7);
        if ((m == 1 && d == 6) || (m == 12 && d == 25)) return NO_FAST_MARK;
        if (weekday == 2) return "Середа · піст за загальним правилом";
        if (weekday == 4) return "П’ятниця · піст за загальним правилом";
        return NO_FAST_MARK;
    }
}
