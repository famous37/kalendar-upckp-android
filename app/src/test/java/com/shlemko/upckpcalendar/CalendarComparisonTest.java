package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class CalendarComparisonTest {
    @Test public void comparison2027() {
        java.util.Map<String,int[]> dates=CalendarComparison.dates(2027);
        assertEquals(23,dates.size());
        assertArrayEquals(new int[]{CalendarMath.gregorianToJdn(2027,5,2),CalendarMath.gregorianToJdn(2027,5,2),CalendarMath.gregorianToJdn(2027,3,28)},dates.get("Pascha"));
        assertArrayEquals(new int[]{CalendarMath.gregorianToJdn(2027,1,7),CalendarMath.gregorianToJdn(2027,12,25),CalendarMath.gregorianToJdn(2027,12,25)},dates.get("Nativity of Christ"));
        assertArrayEquals(new int[]{CalendarMath.gregorianToJdn(2027,12,19),CalendarMath.gregorianToJdn(2027,12,6),CalendarMath.gregorianToJdn(2027,12,6)},dates.get("St Nicholas"));
        for(int[] row:dates.values())for(int j:row)assertEquals(2027,CalendarMath.fromJulianDayGregorian(j)[0]);
    }
}
