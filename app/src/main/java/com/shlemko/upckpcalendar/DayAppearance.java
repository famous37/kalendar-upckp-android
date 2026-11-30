package com.shlemko.upckpcalendar;

/** Editorial presentation derived from the Sluzhebnyk, "Колір риз".
 * Darker inks on parchment and lighter inks on graphite retain text contrast.
 * This affects presentation only, never the dates or the fasting calculation. */
final class DayAppearance {
    private DayAppearance() {}
    static boolean great(ChurchDate d) {
        int offset = d.jdn - d.calendarStyle.pascha(d.civil[0]);
        if (offset == -7 || offset == 0 || offset == 39 || offset == 49) return true;
        switch (d.old[1]*100 + d.old[2]) {
            case 106: case 202: case 325: case 806: case 815: case 908:
            case 914: case 1121: case 1225: return true;
            default: return false;
        }
    }
    static int accent(ChurchDate d, boolean dark, int normal) {
        int delta = d.jdn - d.calendarStyle.pascha(d.civil[0]);
        if (delta == 0) return dark ? 0xffeee7da : 0xff5d5952;
        if (delta == -7 || delta == 49) return dark ? 0xffb8d3a6 : 0xff3b5c3c;
        int md = d.old[1]*100 + d.old[2];
        if (md == 325 || md == 815 || md == 908 || md == 1121)
            return dark ? 0xffafcde7 : 0xff305c78;
        if (great(d)) return dark ? 0xffe0c296 : 0xff785522;
        int weekday = Math.floorMod(d.jdn,7);
        if (delta >= -48 && delta < 0) {
            if (weekday == 6) return dark ? 0xffdbbbdc : 0xff71466d;
            if (weekday < 5 && delta != -3) return dark ? 0xffc8bdc8 : 0xff564852;
        }
        if (weekday == 6) return dark ? 0xffe0c296 : 0xff785522;
        return normal;
    }
    static String title(String s) {
        if(ChurchDate.language.getLanguage().equals("en")) return FeastNames.english(s);
        // Keep canonical proper names and the full wording of the printed calendar.
        return s.replace("СВЯТЕ БОГОЯВЛЕННЯ. ХРЕЩЕННЯ", "Святе Богоявлення. Хрещення")
            .replace("РІЗДВО", "Різдво").replace("СТРІТЕННЯ", "Стрітення").replace("ПРЕОБРАЖЕННЯ", "Преображення")
            .replace("ГОСПОДА БОГА І СПАСА НАШОГО ІСУСА ХРИСТА", "Господа Бога і Спаса нашого Ісуса Христа")
            .replace("ГОСПОДА НАШОГО ІСУСА ХРИСТА", "Господа нашого Ісуса Христа")
            .replace("УСПІННЯ", "Успіння").replace("ВВЕДЕННЯ В ХРАМ", "Введення в храм")
            .replace("ПРЕСВЯТОЇ ВЛАДИЧИЦІ НАШОЇ БОГОРОДИЦІ І ПРИСНОДІВИ МАРІЇ", "Пресвятої Владичиці нашої Богородиці і Приснодіви Марії")
            .replace("ВОЗДВИЖЕННЯ ЧЕСНОГО І ЖИВОТВОРЧОГО ХРЕСТА ГОСПОДНЬОГО", "Воздвиження Чесного і Животворчого Хреста Господнього")
            .replace("СВІТЛЕ ХРИСТОВЕ ВОСКРЕСІННЯ · ПАСХА", "Світле Христове Воскресіння · Пасха")
            .replace("ВОЗНЕСІННЯ ГОСПОДНЄ", "Вознесіння Господнє").replace("ДЕНЬ СВЯТОЇ ТРОЙЦІ · П’ЯТИДЕСЯТНИЦЯ", "День Святої Тройці · П’ятидесятниця");
    }
}
