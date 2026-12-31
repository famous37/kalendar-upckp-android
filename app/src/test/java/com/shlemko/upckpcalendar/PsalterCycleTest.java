package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class PsalterCycleTest {
    @Test public void fixedAndMovableSchedules(){
        int count=0,wed=0,thu=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y);
                if(!CalendarMath.supported(p-70)||!CalendarMath.supported(p+8))continue;
                assertEquals(PsalterCycle.Period.PASCHAL,PsalterCycle.period(p,s));
                assertArrayEquals(new int[]{},PsalterCycle.ordinary(p,s)[0]);
                assertArrayEquals(new int[]{1},PsalterCycle.ordinary(p+6,s)[5]);
                assertArrayEquals(new int[]{2,3},PsalterCycle.ordinary(p+7,s)[0]);
                assertArrayEquals(new int[]{17},PsalterCycle.ordinary(p-1,s)[0]);
                assertArrayEquals(new int[]{},PsalterCycle.ordinary(p-2,s)[0]);
                assertArrayEquals(new int[]{4,5,6},PsalterCycle.ordinary(p-6,s)[0]);
                // Great Wednesday: kathisma 19 at the Third Hour, 20 at the Sixth.
                // https://www.diak.ortox.ru/bogosluzhebnye_ukazanija/view/id/1213373
                assertArrayEquals(new int[]{19},PsalterCycle.ordinary(p-4,s)[2]);
                assertArrayEquals(new int[]{20},PsalterCycle.ordinary(p-4,s)[3]);
                assertArrayEquals(new int[]{},PsalterCycle.ordinary(p-4,s)[4]);
                assertArrayEquals(new int[]{4,5,6},PsalterCycle.ordinary(p-48,s)[0]);
                assertArrayEquals(new int[]{},PsalterCycle.ordinary(p-48,s)[1]);
                int ann=s.jdn(s.date(p)[0],3,25)-p;
                int[][] tues=PsalterCycle.ordinary(p-19,s);
                int[][] thurs=PsalterCycle.ordinary(p-17,s);
                if(ann==-18){
                    assertEquals(PsalterCycle.Period.FIFTH_WEDNESDAY,PsalterCycle.period(p-19,s));
                    assertArrayEquals(new int[]{12},tues[0]);
                    assertArrayEquals(new int[]{},tues[5]);
                    assertArrayEquals(new int[]{16,19,20},PsalterCycle.ordinary(p-18,s)[0]);
                    assertArrayEquals(new int[]{12},thurs[5]);wed++;
                }else if(ann==-17){
                    assertEquals(PsalterCycle.Period.FIFTH_TRANSFER,PsalterCycle.period(p-19,s));
                    assertArrayEquals(new int[]{12},tues[0]);
                    assertArrayEquals(new int[]{16},tues[5]);
                    assertArrayEquals(new int[]{},thurs[5]);thu++;
                }else{
                    assertEquals(PsalterCycle.Period.FIFTH_WEEK,PsalterCycle.period(p-17,s));
                    assertArrayEquals(new int[]{8},thurs[0]);
                }
                for(int j=p-70;j<=p+8;j++){
                    int[][] row=PsalterCycle.ordinary(j,s);
                    assertEquals(6,row.length);
                    for(int[] service:row)for(int n:service)assertTrue(n>=1&&n<=20);
                }
                count++;
            }
        }
        assertTrue(count>19000);assertTrue(wed>0);assertTrue(thu>0);
    }
    @Test public void ordinarySeasonAndBilingualOutput(){
        CalendarStyle s=CalendarStyle.JULIAN;
        int monday=CalendarMath.gregorianToJdn(2026,11,9);
        assertEquals(PsalterCycle.Period.WINTER,PsalterCycle.period(monday,s));
        assertArrayEquals(new int[]{4,5,6},PsalterCycle.ordinary(monday,s)[0]);
        assertArrayEquals(new int[]{18},PsalterCycle.ordinary(monday,s)[5]);
        assertTrue(PsalterCycle.notes(monday,s,false).stream().anyMatch(x->x.startsWith("Утреня:")));
        assertTrue(PsalterCycle.notes(monday,s,true).stream().anyMatch(x->x.startsWith("Matins:")));
        assertFalse(PsalterCycle.notes(monday,CalendarStyle.GREGORIAN,true).isEmpty());
        int p=s.pascha(2026);
        int[][] copy=PsalterCycle.ordinary(p-48,s);
        copy[0][0]=99;
        assertEquals(4,PsalterCycle.ordinary(p-48,s)[0][0]);
    }
}
