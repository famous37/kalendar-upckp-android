package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class FastingPeriodTest {
    private static int j(int year,int month,int day){return CalendarMath.gregorianToJdn(year,month,day);}
    @Test public void includesTheSelectedDayAndHolyWeek(){
        FastingPeriod start=FastingPeriod.at(j(2027,3,15),CalendarStyle.JULIAN);
        assertTrue(start.active);
        assertEquals(48,start.days);
        assertEquals(j(2027,5,1),start.boundary);
        assertEquals(1,FastingPeriod.at(start.boundary,CalendarStyle.JULIAN).days);
        assertFalse(FastingPeriod.at(start.boundary+1,CalendarStyle.JULIAN).active);
    }
    @Test public void respectsStyleAndCivilYearBoundaries(){
        assertEquals(j(2028,1,6),FastingPeriod.at(j(2027,11,28),CalendarStyle.JULIAN).boundary);
        assertEquals(8,FastingPeriod.at(j(2027,12,30),CalendarStyle.JULIAN).days);
        assertEquals(73,FastingPeriod.at(j(2027,1,1),CalendarStyle.REVISED_JULIAN).days);
        assertEquals(38,FastingPeriod.at(j(2027,1,1),CalendarStyle.GREGORIAN).days);
        assertEquals(j(2024,8,1),FastingPeriod.at(j(2024,5,5),CalendarStyle.REVISED_JULIAN).boundary);
        assertNull(FastingPeriod.at(CalendarMath.MAX_SUPPORTED,CalendarStyle.JULIAN));
    }
    @Test public void keepsThePeriodNameWhenFoodDetailsAreHidden(){
        assertEquals("Сирний тиждень",FastingPeriod.display("Сирний тиждень · без м’яса",true));
        assertEquals("Cheesefare",FastingPeriod.display("Cheesefare · no meat",true));
        assertEquals("Cheesefare · no meat",FastingPeriod.display("Cheesefare · no meat",false));
    }
}
