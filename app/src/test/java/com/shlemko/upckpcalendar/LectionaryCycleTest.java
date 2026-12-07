package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class LectionaryCycleTest {
    @Test public void allYearsAndCalendarStyles(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y),start=LectionaryCycle.lukeStart(p,s);
                assertEquals(0,LectionaryCycle.elapsed(p,s));
                assertEquals(7,LectionaryCycle.elapsed(p+7,s));
                assertEquals(-70,LectionaryCycle.triodionDelta(p-70,s));
                assertEquals(-1,LectionaryCycle.triodionDelta(p-1,s));
                assertEquals(0,LectionaryCycle.apostleIndex(p+50,s));
                assertEquals(119,LectionaryCycle.gospelIndex(start,s));
                assertEquals(0,Math.floorMod(start,7));
                assertTrue(start>s.jdn(y,9,14));
                assertTrue(start<=s.jdn(y,9,14)+8);
                assertNotNull(LectionaryCycle.fixedFeast(s.jdn(y,12,25),s));
            }
        }
    }
    @Test public void boundsAndTranslation(){
        assertTrue(LectionaryCycle.validOrdinary(223));
        assertFalse(LectionaryCycle.validOrdinary(224));
        assertFalse(LectionaryCycle.validOrdinary(-1));
        assertEquals("1 Кор. 1:1–9",LectionaryCycle.localize("1Cor 1:1-9",false));
        assertEquals("1 Cor 1:1–9",LectionaryCycle.localize("1Cor 1:1-9",true));
    }
    @Test public void previousYearCycleInJanuary(){
        CalendarStyle s=CalendarStyle.JULIAN;
        int j=CalendarMath.gregorianToJdn(2027,1,4);
        assertEquals(j-s.pascha(2026),LectionaryCycle.elapsed(j,s));
        assertTrue(LectionaryCycle.winterAdjustment(j,s));
    }
}
