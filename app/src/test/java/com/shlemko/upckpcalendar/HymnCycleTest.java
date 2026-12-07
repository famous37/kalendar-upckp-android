package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class HymnCycleTest {
    private static void valid(HymnCycle.Pair p){
        assertNotNull(p);
        assertEquals(p.troparionUk.isEmpty(),p.troparionEn.isEmpty());
        assertEquals(p.kontakionUk.isEmpty(),p.kontakionEn.isEmpty());
        assertTrue(p.troparionUk.isEmpty()?p.troparionTone==0:p.troparionTone>=1&&p.troparionTone<=8);
        assertTrue(p.kontakionUk.isEmpty()?p.kontakionTone==0:p.kontakionTone>=1&&p.kontakionTone<=8);
    }
    @Test public void baseTables(){
        for(int t=1;t<=8;t++){
            HymnCycle.Pair p=HymnCycle.resurrection(t);valid(p);
            assertEquals(t,p.troparionTone);assertEquals(t,p.kontakionTone);
        }
        for(int w=0;w<6;w++)for(HymnCycle.Pair p:HymnCycle.weekday(w))valid(p);
        assertEquals(0,HymnCycle.weekday(6).length);
        assertNull(HymnCycle.resurrection(0));assertNull(HymnCycle.resurrection(9));
    }
    @Test public void allYearAssignments(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y);
                if(!CalendarMath.supported(p-70)||!CalendarMath.supported(p+56))continue;
                for(int d=-70;d<=-14;d+=7)valid(HymnCycle.movable(p+d,s));
                for(int d:new int[]{14,21,24,28,31,35,42,56})valid(HymnCycle.movable(p+d,s));
                for(int k:new int[]{106,325,806,815,908,914,1121,1225})valid(HymnCycle.fixed(s.jdn(y,k/100,k%100),s));
                assertFalse(HymnCycle.notes(p,s,false).isEmpty());
                assertFalse(HymnCycle.notes(p,s,true).isEmpty());
                assertFalse(HymnCycle.resurrectionTroparion(p+7,s));
                assertFalse(HymnCycle.resurrectionTroparion(p+49,s));
                assertFalse(HymnCycle.resurrectionTroparion(p-7,s));
                assertTrue(HymnCycle.notes(p,CalendarStyle.GREGORIAN,false).isEmpty());
            }
        }
    }
}
