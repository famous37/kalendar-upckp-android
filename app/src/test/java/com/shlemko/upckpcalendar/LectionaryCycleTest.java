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
        assertTrue(LectionaryCycle.validOrdinary(224));
        assertTrue(LectionaryCycle.validOrdinary(229));
        assertFalse(LectionaryCycle.validOrdinary(230));
        assertFalse(LectionaryCycle.validOrdinary(-1));
        assertEquals("1 Кор. 1:1–9",LectionaryCycle.localize("1Cor 1:1-9",false));
        assertEquals("1 Cor 1:1–9",LectionaryCycle.localize("1Cor 1:1-9",true));
    }
    @Test public void weekendRulesAcrossYearBoundaries(){
        CalendarStyle s=CalendarStyle.JULIAN;
        for(int y=1900;y<=2200;y++){
            int nat=s.jdn(y,12,25),cross=s.jdn(y,9,14),theo=s.jdn(y,1,6);
            assertTrue(LectionaryCycle.festalWeekends(LectionaryCycle.before(nat,6)-7,s).stream().anyMatch(x->x[3].equals("Lk 14:16-24")));
            assertTrue(LectionaryCycle.festalWeekends(LectionaryCycle.after(cross,5),s).stream().anyMatch(x->x[3].equals("Jn 8:21-30")));
            assertTrue(LectionaryCycle.festalWeekends(LectionaryCycle.before(theo,6),s).stream().anyMatch(x->x[3].equals("Mk 1:1-8")));
        }
        assertEquals(12,LectionaryCycle.passionGospels().length);
        assertEquals("Rom 13:12-14:4",LectionaryCycle.fixedFeast(s.jdn(2027,6,24),s)[0]);
    }
    @Test public void preTriodionAndWeekdayAlignment(){
        int repeats=0,autumnRepeats=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y),publican=p-70;
                assertEquals(-77,LectionaryCycle.triodionDelta(p-77,s));
                assertEquals(229,LectionaryCycle.apostleIndex(publican-1,s));
                assertEquals(229,LectionaryCycle.gospelIndex(publican-1,s));
                for(int j=publican-42;j<publican;j++){
                    for(boolean gospel:new boolean[]{false,true}){
                        if(LectionaryCycle.winterWeekdayRepeat(j,s,gospel)){
                            int index=gospel?LectionaryCycle.gospelIndex(j,s):LectionaryCycle.apostleIndex(j,s);
                            assertTrue(LectionaryCycle.validOrdinary(index));
                            assertEquals(Math.floorMod(j,7),Math.floorMod(index,7));
                            repeats++;
                        }
                    }
                }
                int start=LectionaryCycle.lukeStart(p,s);
                for(int j=p+50+119;j<start;j++){
                    int index=LectionaryCycle.gospelIndex(j,s);
                    if(Math.floorMod(j,7)<5){assertTrue(index>=0&&index<77);assertEquals(Math.floorMod(j,7),index%7);autumnRepeats++;}
                    else assertEquals(-1,index);
                }
            }
        }
        assertTrue(repeats>0);
        assertTrue(autumnRepeats>0);
    }
    @Test public void previousYearCycleInJanuary(){
        CalendarStyle s=CalendarStyle.JULIAN;
        int j=CalendarMath.gregorianToJdn(2027,1,4);
        assertEquals(j-s.pascha(2026),LectionaryCycle.elapsed(j,s));
        assertTrue(LectionaryCycle.winterAdjustment(j,s));
    }
}
