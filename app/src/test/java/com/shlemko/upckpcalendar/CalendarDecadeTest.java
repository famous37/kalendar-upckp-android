package com.shlemko.upckpcalendar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.Test;
import static org.junit.Assert.*;

/** Independent civil-date and season anchors for the 2027–2036 Android edition.
 * These checks do not infer pericope assignments or local dietary dispensations. */
public final class CalendarDecadeTest {
    private static final LocalDate START=LocalDate.of(2027,1,1),END=LocalDate.of(2037,1,1);
    private static final int DAYS=3653;
    // Civil month/day. The last entry is needed to look ahead from December 2036.
    // https://goarchdiocese.ca/wp-content/uploads/2025/12/2026-Archdiocesan-Calendar.pdf#page=90
    // https://www.orthodoxchristian.info/pages/Pascha_dates.htm
    // https://www.census.gov/data/software/x13as/genhol/easter-dates.html
    private static final int[] EASTERN={502,416,408,428,413,502,424,409,429,420,405};
    private static final int[] WESTERN={328,416,401,421,413,328,417,409,325,413,405};
    private static LocalDate pascha(int year,CalendarStyle style){
        int date=(style==CalendarStyle.GREGORIAN?WESTERN:EASTERN)[year-2027];
        return LocalDate.of(year,date/100,date%100);
    }
    private static int j(LocalDate civil){return Math.toIntExact(2440588L+civil.toEpochDay());}
    private static int[] ymd(LocalDate d){return new int[]{d.getYear(),d.getMonthValue(),d.getDayOfMonth()};}
    // Only valid in this test interval. The production engine must handle other centuries.
    private static int offset(CalendarStyle style){return style==CalendarStyle.JULIAN?13:0;}

    @Test public void everyCivilDayAppearsInTheCorrectWeekAndChurchMonth(){
        int days=0,months=0,leaps=0;
        for(YearMonth m=YearMonth.from(START);m.isBefore(YearMonth.from(END));m=m.plusMonths(1)){
            int[] cells=MonthGrid.days(m.getYear(),m.getMonthValue());
            int first=m.atDay(1).getDayOfWeek().getValue()-1;
            assertEquals(42,cells.length);
            assertEquals(m.lengthOfMonth(),MonthGrid.daysInMonth(m.getYear(),m.getMonthValue()));
            for(int i=0;i<cells.length;i++){
                int n=i-first+1;
                if(n<1||n>m.lengthOfMonth()){assertEquals(0,cells[i]);continue;}
                LocalDate d=m.atDay(n);
                assertEquals(d.toString(),n,cells[i]);
                if(m.getMonthValue()==2&&n==29)leaps++;
                for(CalendarStyle style:CalendarStyle.values()){
                    String at=d+" "+style;
                    ChurchDate value=new ChurchDate(j(d),style,Locale.ENGLISH);
                    LocalDate fixed=d.minusDays(offset(style));
                    assertArrayEquals(at,ymd(d),value.civil);
                    assertArrayEquals(at,ymd(fixed),value.old);
                    assertEquals(at,d.getDayOfWeek().getDisplayName(TextStyle.FULL,Locale.ENGLISH),value.weekday());
                    assertEquals(at,j(d),style.jdn(fixed.getYear(),fixed.getMonthValue(),fixed.getDayOfMonth()));
                    assertArrayEquals(at,new int[]{j(d)},CalendarMath.fixedDatesInCivilYear(style,d.getYear(),
                            fixed.getMonthValue(),fixed.getDayOfMonth()));
                    assertArrayEquals(at,new int[]{j(d)},ChurchDate.favoritesInCivilYear(value.favoriteKey(),value));
                }
                days++;
            }
            months++;
        }
        assertEquals(DAYS,days);assertEquals(120,months);assertEquals(3,leaps);
    }

    @Test public void todayChangesAtLocalMidnightEvenAcrossDaylightSavingTransitions(){
        for(String place:new String[]{"Europe/Kyiv","Africa/Addis_Ababa","Pacific/Palau","America/New_York"}){
            ZoneId zone=ZoneId.of(place);
            TimeZone tz=TimeZone.getTimeZone(zone);
            for(LocalDate d=START;d.isBefore(END);d=d.plusDays(1)){
                long midnight=d.atStartOfDay(zone).toInstant().toEpochMilli();
                assertEquals(place+" before "+d,j(d)-1,ChurchDate.fromMillis(midnight-1,tz));
                assertEquals(place+" on "+d,j(d),ChurchDate.fromMillis(midnight,tz));
            }
        }
    }

    @Test public void publishedPaschalDatesAnchorMovableFeastsAndLeapCommemorations(){
        int[] distances={-48,-8,-7,-2,0,7,39,49,50,56};
        String[] labels={"Початок Великого посту","Лазарева субота","Вхід Господній","Велика п’ятниця",
            "СВІТЛЕ ХРИСТОВЕ ВОСКРЕСІННЯ","Антипасха","ВОЗНЕСІННЯ ГОСПОДНЄ","ДЕНЬ СВЯТОЇ ТРОЙЦІ",
            "День Святого Духа","Неділя всіх святих"};
        for(int year=2027;year<=2036;year++)for(CalendarStyle style:CalendarStyle.values()){
            LocalDate p=pascha(year,style);
            assertEquals(DayOfWeek.SUNDAY,p.getDayOfWeek());
            assertEquals(style+" "+year,j(p),style.pascha(year));
            for(int k=0;k<distances.length;k++){
                LocalDate day=p.plusDays(distances[k]);
                String actual=LiturgicalCalendar.movableFeast(year,day.getMonthValue(),day.getDayOfMonth(),style);
                assertTrue(style+" "+day+" "+actual,actual.startsWith(labels[k]));
            }
            LocalDate feb=YearMonth.of(year,2).atEndOfMonth().plusDays(offset(style));
            int[] leap=CalendarMath.fixedDatesInCivilYear(style,year,2,29);
            assertArrayEquals(feb.isLeapYear()?new int[]{j(feb)}:new int[0],leap);
            ChurchDate anchor=new ChurchDate(j(p),style,Locale.ENGLISH);
            assertArrayEquals(new int[]{j(feb)},ChurchDate.favoritesInCivilYear("02-29",anchor));
        }
    }

    /** Half-open intervals. The end of a fast is the eve before its feast. */
    private static String season(LocalDate d,CalendarStyle style){
        LocalDate fixed=d.minusDays(offset(style));
        int key=fixed.getMonthValue()*100+fixed.getDayOfMonth();
        if(key>=1115&&key<1225)return "Різдвяний піст";
        if(key>=801&&key<815)return "Успенський піст";
        LocalDate p=pascha(d.getYear(),style);
        if(!d.isBefore(p.minusDays(48))&&d.isBefore(p))return "Великий піст";
        if(!d.isBefore(p.plusWeeks(8).plusDays(1))&&key<629)return "Петрів піст";
        return "";
    }

    @Test public void fastingCountdownMatchesEveryBoundaryIncludingCrossYearAndShortApostlesFast(){
        int checked=0;
        for(CalendarStyle style:CalendarStyle.values()){
            LocalDate change=START;
            for(LocalDate d=START;d.isBefore(END);d=d.plusDays(1)){
                String name=season(d,style),at=d+" "+style;
                if(d.equals(change)){
                    do{change=change.plusDays(1);}while(name.equals(season(change,style)));
                }
                FastingPeriod period=FastingPeriod.at(j(d),style);
                assertNotNull(at,period);
                assertEquals(at,!name.isEmpty(),period.active);
                assertEquals(at,name.isEmpty()?season(change,style):name,period.name);
                assertEquals(at,j(change)-j(d),period.days);
                assertEquals(at,j(change)-(name.isEmpty()?0:1),period.boundary);
                LiturgicalCalendar.FastContext fast=new LiturgicalCalendar.FastContext(j(d),style);
                LocalDate fixed=d.minusDays(offset(style));
                int key=fixed.getMonthValue()*100+fixed.getDayOfMonth();
                assertEquals(at,key==105||key==829||key==914,fast.single);
                assertEquals(at,key>=1225||key<=104,fast.christmastide);
                assertFalse(at,fast.conflict());
                checked++;
            }
        }
        assertEquals(10959,checked);
    }
}
