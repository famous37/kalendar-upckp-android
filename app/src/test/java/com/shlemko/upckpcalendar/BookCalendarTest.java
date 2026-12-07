package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class BookCalendarTest {
    @Test public void bothDatesStraddleNewYearAndCenturyLeapDays() {
        ChurchDate christmas=new ChurchDate(CalendarMath.gregorianToJdn(2027,1,7));
        assertArrayEquals(new int[]{2026,12,25},christmas.old);
        assertEquals("nativity",FeastIcon.forDate(christmas));
        assertEquals("Четвер",christmas.weekday());
        assertArrayEquals(new int[]{2100,3,14},CalendarMath.julianToGregorian(2100,2,29));
        assertArrayEquals(new int[]{2100,3,15},CalendarMath.julianToGregorian(2100,3,1));
        java.util.Locale uk=java.util.Locale.forLanguageTag("uk-UA");
        CalendarStyle style=CalendarStyle.JULIAN;
        ChurchDate common=new ChurchDate(style.jdn(2099,2,28),style,uk);
        ChurchDate leap=new ChurchDate(style.jdn(2100,2,29),style,uk);
        assertEquals(common.jdn,ChurchDate.favoriteInYear("02-29",common));
        assertEquals(leap.jdn,ChurchDate.favoriteInYear("02-29",leap));
        assertTrue(common.matchesFavorite("02-29"));
        assertTrue(leap.matchesFavorite("02-29"));
        assertEquals(0,ChurchDate.favoriteInYear("02-30",common));
        for(CalendarStyle other:new CalendarStyle[]{CalendarStyle.REVISED_JULIAN,CalendarStyle.GREGORIAN}){
            ChurchDate century=new ChurchDate(other.jdn(2100,2,28),other,uk);
            assertEquals(century.jdn,ChurchDate.favoriteInYear("02-29",century));
        }
    }
    @Test public void feastClassAndFastingMarkersRemainIndependent() {
        int pascha=CalendarMath.orthodoxPaschaJdn(2027);
        for(int offset:new int[]{-7,0,39,49})assertTrue(DayAppearance.great(new ChurchDate(pascha+offset)));
        assertFalse(DayAppearance.great(new ChurchDate(pascha+1)));
        assertTrue(LiturgicalCalendar.isFastFree(2027,1,7));
        assertFalse(LiturgicalCalendar.isFastFree(2027,1,18));
        for(int i=0;i<=6;i++) {
            int[] d=CalendarMath.fromJulianDayGregorian(pascha+i);
            assertTrue(LiturgicalCalendar.isFastFree(d[0],d[1],d[2]));
        }
        assertEquals("palm",FeastIcon.forDate(new ChurchDate(pascha-7)));
        assertEquals("pentecost",FeastIcon.forDate(new ChurchDate(pascha+49)));
    }
    @Test public void seasonalInksMeetNormalTextContrast() {
        int easter=CalendarMath.orthodoxPaschaJdn(2027);
        for(boolean dark:new boolean[]{true,false}) {
            String bg=ThemeTokens.background(dark);
            for(int i=-100;i<285;i++) {
                int ink=DayAppearance.accent(new ChurchDate(easter+i),dark,dark?0xffddc39d:0xff602b3a);
                String hex=String.format(java.util.Locale.ROOT,"#%06x",ink&0xffffff);
                assertTrue(hex+" on "+bg,ThemeTokens.contrastRatio(bg,hex)>=4.5);
            }
        }
    }
}
