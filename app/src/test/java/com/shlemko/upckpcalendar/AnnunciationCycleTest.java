package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class AnnunciationCycleTest {
    @Test public void transfersAndSuppression(){
        assertEquals(-20,AnnunciationCycle.forefeastDelta(-18));
        assertEquals(-18,AnnunciationCycle.forefeastDelta(-16));
        assertEquals(-10,AnnunciationCycle.forefeastDelta(-7));
        assertEquals(-18,AnnunciationCycle.forefeastDelta(-17));
        assertEquals(-19,AnnunciationCycle.greatCanonDelta(-18));
        assertEquals(-19,AnnunciationCycle.greatCanonDelta(-17));
        assertEquals(-17,AnnunciationCycle.greatCanonDelta(-16));
        for(int f=-6;f<=3;f++)assertEquals(Integer.MIN_VALUE,AnnunciationCycle.forefeastDelta(f));
        assertTrue(AnnunciationCycle.hasLeaveTaking(-9));
        for(int f=-8;f<=3;f++)assertFalse(AnnunciationCycle.hasLeaveTaking(f));
    }
    @Test public void readingsAndBoundaries(){
        assertTrue(AnnunciationCycle.brightReadings(0,false).isEmpty());
        assertTrue(AnnunciationCycle.brightReadings(4,false).isEmpty());
        for(int d=1;d<=3;d++){
            assertEquals(5,AnnunciationCycle.brightReadings(d,false).size());
            assertEquals(5,AnnunciationCycle.brightReadings(d,true).size());
            assertTrue(AnnunciationCycle.brightReadings(d,false).get(1).contains("2:11–18"));
            assertTrue(AnnunciationCycle.brightReadings(d,false).get(3).contains("1:24–38"));
        }
        assertTrue(AnnunciationCycle.brightReadings(2,false).get(2).contains("2:14–21"));
        assertTrue(AnnunciationCycle.brightReadings(3,false).get(4).contains("1:35–51"));
    }
    @Test public void dateConversionAndTransferredCanon(){
        int j=CalendarMath.gregorianToJdn(2010,4,7);
        assertTrue(AnnunciationCycle.bright(j,CalendarStyle.JULIAN));
        assertEquals(3,AnnunciationCycle.feastDelta(j,CalendarStyle.JULIAN));
        assertFalse(AnnunciationCycle.bright(j-1,CalendarStyle.JULIAN));
        assertFalse(AnnunciationCycle.bright(j,CalendarStyle.GREGORIAN));
        int p=CalendarStyle.JULIAN.pascha(2038);
        int[] t=CalendarMath.fromJulianDayGregorian(p-19);
        int[] th=CalendarMath.fromJulianDayGregorian(p-17);
        assertTrue(LiturgicalCalendar.movableFeast(t[0],t[1],t[2]).contains("Стояння"));
        assertFalse(LiturgicalCalendar.movableFeast(th[0],th[1],th[2]).contains("Стояння"));
    }
}
