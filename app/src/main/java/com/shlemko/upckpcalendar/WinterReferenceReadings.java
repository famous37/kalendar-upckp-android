package com.shlemko.upckpcalendar;

/** Explicit, sourced reference readings for gaps found in the 2027–2040 audit.
 * These never replace a local appointment or extrapolate outside this window.
 * See audit/calendar-403-winter-reference-readings.md for every source/date. */
final class WinterReferenceReadings {
    private WinterReferenceReadings(){}
    static final class Entry {
        final int date;
        final CalendarStyle style;
        final String source; // OCA, historical local calendar, or Andreev table identifier
        final boolean conditional;
        final String[] refs;
        Entry(int date,CalendarStyle style,String source,boolean conditional,String... refs){
            this.date=date;this.style=style;this.source=source;this.conditional=conditional;this.refs=refs;
        }
        String label(boolean en){
            String name=source.equals("OCA")?(en?"Orthodox Church in America":"Православна Церква в Америці"):
                    source.equals("UPCKP2019")?(en?"UOC-KP calendar 2019 · analogous Paschal year":"Календар УПЦ КП за 2019 р. · зіставний пасхальний рік"):
                    (en?"Andreev, 2018, table ":"А. Андреєв, 2018, табл. ")+source;
            return (en?"Reference only · ":"Лише довідково · ")+name+
                (conditional?(en?" · if no saint reading is appointed":" · якщо немає призначених читань святому"):"")+
                (en?" · not a UOC-KP appointment":" · не уставне призначення УПЦ КП")+
                (source.equals("UPCKP2019")?(en?" for this year":" на цей рік"):"");
        }
    }
    static final Entry[] ENTRIES={
        new Entry(20270121, CalendarStyle.JULIAN, "9", true, "Heb 7:1-6", "Mk 12:38-44"),
        new Entry(20270122, CalendarStyle.JULIAN, "9", true, "Heb 7:18-25", "Mk 13:1-8"),
        new Entry(20270123, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 2:11-13", "Lk 13:18-29"),
        new Entry(20270206, CalendarStyle.JULIAN, "9", false, "1Cor 15:39-45", "Mt 25:1-13"),
        new Entry(20270206, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 16:10-15"),
        new Entry(20270213, CalendarStyle.JULIAN, "9", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20270213, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20280122, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 16:10-15"),
        new Entry(20280129, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20300116, CalendarStyle.JULIAN, "UPCKP2019", false, "1Pet 4:1-11", "Mk 12:28-37"),
        new Entry(20300119, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 2:11-13", "Lk 13:18-29"),
        new Entry(20300126, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 5:1-8", "Lk 14:1-11"),
        new Entry(20300209, CalendarStyle.REVISED_JULIAN, "OCA", false, "Heb 7:7-17", "Lk 2:22-40", "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20310118, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 16:10-15"),
        new Entry(20320124, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 2:11-13", "Lk 13:18-29"),
        new Entry(20320131, CalendarStyle.JULIAN, "10b", false, "1Cor 10:23-28", "Mt 24:34-44"),
        new Entry(20320131, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 5:1-8", "Lk 14:1-11"),
        new Entry(20320207, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 16:10-15"),
        new Entry(20320214, CalendarStyle.JULIAN, "10b", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20320214, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20330122, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 14:1-11"),
        new Entry(20330129, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 16:10-15"),
        new Entry(20330205, CalendarStyle.JULIAN, "29b", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20340121, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20350116, CalendarStyle.JULIAN, "6", true, "Heb 4:1-13", "Mk 12:18-27"),
        new Entry(20350203, CalendarStyle.JULIAN, "6", false, "1Cor 15:39-45", "Mt 25:1-13"),
        new Entry(20350203, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 16:10-15"),
        new Entry(20350210, CalendarStyle.JULIAN, "6", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20350210, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20360119, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 14:1-11"),
        new Entry(20360126, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 16:10-15"),
        new Entry(20380112, CalendarStyle.JULIAN, "2", true, "Heb 4:1-13", "Mk 11:11-23"),
        new Entry(20380113, CalendarStyle.JULIAN, "2", true, "Heb 5:11-6:8", "Mk 11:23-26"),
        new Entry(20380121, CalendarStyle.JULIAN, "2", true, "Heb 10:35-11:7", "Mk 12:38-44"),
        new Entry(20380122, CalendarStyle.JULIAN, "2", true, "Heb 11:8,11-16", "Mk 13:1-8"),
        new Entry(20380123, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 5:1-8", "Lk 14:1-11"),
        new Entry(20380206, CalendarStyle.JULIAN, "2", false, "1Cor 15:58-16:3", "Lk 17:3-10"),
        new Entry(20380206, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20390122, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 16:10-15"),
        new Entry(20390129, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
        new Entry(20400121, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 1:16-23", "Lk 12:32-40"),
        new Entry(20400128, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 2:11-13", "Lk 13:18-29"),
        new Entry(20400204, CalendarStyle.JULIAN, "14b", false, "1Cor 10:23-28", "Mt 24:34-44"),
        new Entry(20400204, CalendarStyle.REVISED_JULIAN, "OCA", false, "Eph 5:1-8", "Lk 14:1-11"),
        new Entry(20400211, CalendarStyle.JULIAN, "14b", false, "1Cor 14:20-25", "Mt 25:1-13"),
        new Entry(20400211, CalendarStyle.REVISED_JULIAN, "OCA", false, "Col 1:3-6", "Lk 16:10-15"),
        new Entry(20400218, CalendarStyle.REVISED_JULIAN, "OCA", false, "1Thess 5:14-23", "Lk 17:3-10"),
    };
    static Entry at(int j,CalendarStyle style){
        if(style==CalendarStyle.GREGORIAN||!CalendarMath.supported(j))return null;
        int[] civil=CalendarMath.fromJulianDayGregorian(j);
        if(civil[0]<2027||civil[0]>2040)return null;
        int day=civil[0]*10000+civil[1]*100+civil[2];
        for(Entry row:ENTRIES)if(row.date==day&&row.style==style)return row;
        return null;
    }
}
