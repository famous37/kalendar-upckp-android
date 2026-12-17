package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class CalendarStyleTest {
    @Test public void christmas2027() {
        assertArrayEquals(new int[]{2027,1,7},CalendarMath.fromJulianDayGregorian(CalendarStyle.JULIAN.jdn(2026,12,25)));
        assertArrayEquals(new int[]{2027,12,25},CalendarStyle.REVISED_JULIAN.date(CalendarMath.gregorianToJdn(2027,12,25)));
    }
    @Test public void easter2027() {
        assertArrayEquals(new int[]{2027,5,2},CalendarMath.fromJulianDayGregorian(CalendarStyle.JULIAN.pascha(2027)));
        assertEquals(CalendarStyle.JULIAN.pascha(2027),CalendarStyle.REVISED_JULIAN.pascha(2027));
        assertArrayEquals(new int[]{2027,3,28},CalendarMath.fromJulianDayGregorian(CalendarStyle.GREGORIAN.pascha(2027)));
    }
    @Test public void revisedCenturyRules() {
        assertTrue(CalendarMath.revisedLeap(2000));
        assertFalse(CalendarMath.revisedLeap(2100));
        assertTrue(CalendarMath.revisedLeap(2400));
        assertFalse(CalendarMath.revisedLeap(2800));
        for(int y=1900;y<3000;y++) {
            int j=CalendarMath.revisedToJdn(y,12,25);
            assertArrayEquals(new int[]{y,12,25},CalendarMath.fromRevisedJdn(j));
        }
    }

    @Test public void independentPaschaDatesFor2026Through2035() {
        // Civil MMDD fixtures generated independently using python-dateutil.easter
        // methods EASTER_ORTHODOX and EASTER_WESTERN, not the app's formulas.
        int[] eastern={412,502,416,408,428,413,502,424,409,429};
        int[] western={405,328,416,401,421,413,328,417,409,325};
        for (int year=2026;year<=2035;year++) {
            for (CalendarStyle style:CalendarStyle.values()) {
                int md=(style==CalendarStyle.GREGORIAN?western:eastern)[year-2026];
                assertArrayEquals(style+" "+year,new int[]{year,md/100,md%100},
                        CalendarMath.fromJulianDayGregorian(style.pascha(year)));
            }
        }
    }
}
