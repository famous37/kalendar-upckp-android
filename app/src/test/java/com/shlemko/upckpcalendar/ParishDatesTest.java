package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class ParishDatesTest {
    @Test public void weeksMonthsAndSeasonalBounds(){
        for(CalendarStyle style:CalendarStyle.values()){
            int j=CalendarMath.gregorianToJdn(2028,2,29);
            assertArrayEquals(new int[]{j-28,j},ParishDates.range(j,style,1));
            int p=style.pascha(2028);
            assertArrayEquals(new int[]{p-48,p-9},ParishDates.range(j,style,2));
            assertArrayEquals(new int[]{p-6,p-1},ParishDates.range(j,style,3));
            assertEquals(CalendarMath.MIN_SUPPORTED,ParishDates.range(CalendarMath.MIN_SUPPORTED,style,0)[0]);
            assertEquals(CalendarMath.MAX_SUPPORTED,ParishDates.range(CalendarMath.MAX_SUPPORTED,style,1)[1]);
            String code=ParishDates.qr(j,style);
            assertEquals(code.length(),(int)Math.sqrt(code.length())*(int)Math.sqrt(code.length()));
            assertTrue(code.startsWith("11111110"));
            assertNotEquals(code,ParishDates.qr(j+1,style));
        }
    }
}
