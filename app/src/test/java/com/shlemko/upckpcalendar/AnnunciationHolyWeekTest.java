package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class AnnunciationHolyWeekTest {
    @Test public void threeDaysAndBoundaries(){
        assertNull(AnnunciationHolyWeek.ofDelta(-7));
        assertNull(AnnunciationHolyWeek.ofDelta(-3));
        for(int delta=-6;delta<=-4;delta++){
            AnnunciationHolyWeek a=AnnunciationHolyWeek.ofDelta(delta);
            assertNotNull(a);
            assertEquals(delta!=-6,a.greatCompline());
            assertEquals(delta==-4,a.forgiveness());
            assertEquals(4,a.readings(false).size());
            assertEquals(4,a.readings(true).size());
            assertTrue(a.readings(false).get(0).contains("1:39–49, 56"));
            assertTrue(a.readings(false).get(1).contains("2:11–18"));
            assertTrue(a.readings(false).get(2).contains("1:24–38"));
            assertTrue(a.food(false).contains("без риби"));
        }
    }
    @Test public void gospelSequence(){
        assertTrue(AnnunciationHolyWeek.ofDelta(-6).dayGospel(false).contains("24:3–35"));
        assertTrue(AnnunciationHolyWeek.ofDelta(-5).dayGospel(false).contains("24:36–26:2"));
        assertTrue(AnnunciationHolyWeek.ofDelta(-4).dayGospel(false).contains("26:6–16"));
    }
    @Test public void actualDatesAndStyles(){
        int j=CalendarMath.gregorianToJdn(2026,4,7);
        AnnunciationHolyWeek a=AnnunciationHolyWeek.of(j,CalendarStyle.JULIAN);
        assertNotNull(a);
        assertEquals(-5,a.delta);
        assertNull(AnnunciationHolyWeek.of(j-1,CalendarStyle.JULIAN));
        assertNull(AnnunciationHolyWeek.of(j+1,CalendarStyle.JULIAN));
        assertNull(AnnunciationHolyWeek.of(j,CalendarStyle.REVISED_JULIAN));
        assertNull(AnnunciationHolyWeek.of(j,CalendarStyle.GREGORIAN));
    }
}
