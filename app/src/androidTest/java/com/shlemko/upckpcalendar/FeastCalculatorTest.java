package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class FeastCalculatorTest {
    @Test public void civilYearAndPascha() {
        assertEquals(CalendarMath.gregorianToJdn(2027,1,7),FeastCalculator.fixed(CalendarStyle.JULIAN,2027,12,25));
        assertEquals(CalendarMath.gregorianToJdn(2027,12,25),FeastCalculator.fixed(CalendarStyle.REVISED_JULIAN,2027,12,25));
        assertEquals(22,FeastCalculator.events(CalendarStyle.JULIAN,2027).size());
        for(CalendarStyle mode:CalendarStyle.values())
            for(FeastCalculator.Event event:FeastCalculator.events(mode,2028))
                assertEquals(2028,CalendarMath.fromJulianDayGregorian(event.jdn)[0]);
    }
    @Test public void widgetDatesAndShortMemorial() {
        assertEquals("07.01.2027",CalendarWidget.shortDate(new int[]{2027,1,7}));
        assertEquals("St Basil the Great",CalendarWidget.shortMemorial("St Basil the Great, Archbishop of Caesarea (379).",true));
    }
}
