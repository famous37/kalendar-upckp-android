package com.shlemko.upckpcalendar;

/** No Android/JUnit deps. Run: java -ea ...CalendarFormulaTest */
public final class CalendarFormulaTest {
    private static void eq(int[] actual, int y, int m, int d) {
        if (actual[0]!=y || actual[1]!=m || actual[2]!=d) {
            throw new AssertionError("Expected "+y+"-"+m+"-"+d+", got "+java.util.Arrays.toString(actual));
        }
    }
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        eq(CalendarMath.gregorianToJulian(2026, 11, 8), 2026, 10, 26);
        eq(CalendarMath.julianToGregorian(2026, 12, 25), 2027, 1, 7);
        eq(CalendarMath.gregorianToJulian(2024, 3, 13), 2024, 2, 29);
        eq(CalendarMath.gregorianToJulian(2100, 3, 14), 2100, 2, 29); // century offset change (Julian leap)
        eq(CalendarMath.fromJulianDayGregorian(CalendarMath.orthodoxPaschaJdn(2024)), 2024, 5, 5);
        eq(CalendarMath.fromJulianDayGregorian(CalendarMath.orthodoxPaschaJdn(2025)), 2025, 4, 20);
        eq(CalendarMath.fromJulianDayGregorian(CalendarMath.orthodoxPaschaJdn(2026)), 2026, 4, 12);
        eq(CalendarMath.fromJulianDayGregorian(CalendarMath.orthodoxPaschaJdn(2027)), 2027, 5, 2);
        check(LiturgicalCalendar.movableFeast(2026,4,12).contains("ПАСХА"), "Pascha");
        check(LiturgicalCalendar.movableFeast(2026,4,5).contains("Вербна"), "Palm Sunday");
        check(LiturgicalCalendar.movableFeast(2026,5,21).contains("ВОЗНЕСІННЯ"), "Ascension");
        check(LiturgicalCalendar.movableFeast(2026,5,31).contains("П’ЯТИДЕСЯТНИЦЯ"), "Pentecost");
        check(LiturgicalCalendar.fastSummary(2026,3,1).contains("Великий"), "Lent");
        check(LiturgicalCalendar.fastSummary(2026,8,20).contains("Успенський"), "Dormition");
        check(LiturgicalCalendar.fastSummary(2026,12,20).contains("Різдвяний"), "Nativity fast");
        for(int year=1900; year<=2100; year+=5) {
            for(int mon=1; mon<=12; mon++) {
                for(int d=1; d<=28; d++) {
                    int jdn=CalendarMath.gregorianToJdn(year,mon,d);
                    int[] j=CalendarMath.gregorianToJulian(year,mon,d);
                    check(jdn==CalendarMath.julianToJdn(j[0],j[1],j[2]),"JDN round-trip "+year+"/"+mon+"/"+d);
                }
            }
        }
        eq(CalendarMath.julianToGregorian(1582,10,4),1582,10,14);
        eq(CalendarMath.julianToGregorian(1900,2,29),1900,3,13);
        eq(CalendarMath.fromJulianDayGregorian(CalendarMath.revisedToJdn(2800,3,1)),2800,2,29);
        check(MonthGrid.daysInMonth(1500,2)==28,"Proleptic Gregorian century");
        check(MonthGrid.firstMondayOffset(1582,10)==Math.floorMod(CalendarMath.gregorianToJdn(1582,10,1),7),"Proleptic month alignment");
        for(CalendarStyle style:CalendarStyle.values())for(int year:new int[]{1,325,1000,1582,1700,1800,1900,2000,2100,2800,9000,9998}){
            int[] days={31,style.leap(year)?29:28,31,30,31,30,31,31,30,31,30,31};
            for(int month=1;month<=12;month++)for(int day=1;day<=days[month-1];day++)eq(style.date(style.jdn(year,month,day)),year,month,day);
        }
        eq(CalendarMath.fromJulianDayGregorian(CalendarMath.orthodoxPaschaJdn(2019)),2019,4,28);
        check(LiturgicalCalendar.movableFeast(2019,2,10).contains("Закхея"),"Zacchaeus 2019");
        check(LiturgicalCalendar.movableFeast(2019,6,30).contains("Української"),"All Saints of Ukraine 2019");
        check(LiturgicalCalendar.fastSummary(2019,3,10).contains("Сирний"),"Forgiveness Sunday, source civil date typo");
        check(LiturgicalCalendar.fastSummary(2019,3,11).contains("Великий"),"Lent starts Monday");
        check(LiturgicalCalendar.fastSummary(2019,6,24).contains("Петрів"),"Apostles fast starts");
        check(LiturgicalCalendar.fastSummary(2019,7,11).contains("Петрів"),"Apostles fast ends");
        check(LiturgicalCalendar.fastSummary(2026,8,5,CalendarStyle.REVISED_JULIAN).contains("Успенський"),"Revised Julian fasting style");
        check(!LiturgicalCalendar.fastSummary(2026,8,20,CalendarStyle.REVISED_JULIAN).contains("Успенський"),"Revised Julian fast ended");
        check(LiturgicalCalendar.fastSummary(2026,3,1,CalendarStyle.GREGORIAN).contains("Великий"),"Western Paschalion lent");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,1,26),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("Пахомія Кенського")),"Pachomius moves to Saturday after Theophany");
        check(!Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,1,25),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("Пахомія Кенського")),"No fixed Pachomius on 12 January old style");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,3,24),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("Києво-Печерських")),"Kyiv Caves synaxis");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,5,12),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("Львівської")),"Lviv icon");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,6,30),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("Оскольда")),"Askold movable memory");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,7,28),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("шістьох")),"Six Councils");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,10,27),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("VII Вселенського")),"Seventh Council");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,11,2),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("Димитрівська")),"Demetrius Saturday");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,11,23),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("голодом")),"Holodomor fourth Saturday");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2020,1,12),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("Йосифа Обручника")),"Sunday after Nativity");
        check(Menologion2019.memorials(CalendarMath.gregorianToJdn(2019,12,29),CalendarStyle.JULIAN,false).stream().anyMatch(x->x.contains("праотців")),"Forefathers Sunday");
        int p2019=CalendarStyle.JULIAN.pascha(2019);
        check(TypikonRules.multiFast(p2019-48,CalendarStyle.JULIAN),"Lent starts");
        check(!TypikonRules.multiFast(p2019-49,CalendarStyle.JULIAN),"Cheesefare not Great Lent");
        check(TypikonRules.multiFast(p2019+57,CalendarStyle.JULIAN),"Apostles fast starts");
        check(!TypikonRules.wedding(p2019,CalendarStyle.JULIAN,false).isEmpty(),"No wedding on Pascha");
        check(!TypikonRules.wedding(CalendarStyle.JULIAN.jdn(2019,12,25),CalendarStyle.JULIAN,false).isEmpty(),"Nativity restrictions");
        check(TypikonRules.food(CalendarStyle.JULIAN.jdn(2019,8,29),CalendarStyle.JULIAN,false).contains("олiєю".replace('i','і')),"Beheading oil");
        check(LiturgicalCalendar.movableFeast(2019,5,29).contains("Віддання"),"Mid-Pentecost leavetaking");
        check(LiturgicalCalendar.movableFeast(2019,6,14).contains("Віддання"),"Ascension leavetaking");
        System.out.println("All Julian/Pascha/fast informational tests passed.");
    }
}
