package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SundaySticheraTest {
    @Test public void completeCorpus(){
        for(boolean en:new boolean[]{false,true}){
            Set<String> seen=new HashSet<>();
            int resurrection=0,anatolian=0;
            for(int t=1;t<=8;t++){
                for(int n=1;n<=7;n++){
                    String h=SundayStichera.lordICall(t,n,en);
                    assertNotNull(h);assertFalse(h.trim().isEmpty());assertTrue(seen.add(h));
                    if(SundayStichera.anatolian(n))anatolian++;else resurrection++;
                }
                assertNull(SundayStichera.lordICall(t,0,en));
                assertNull(SundayStichera.lordICall(t,8,en));
            }
            assertEquals(24,resurrection);assertEquals(32,anatolian);assertEquals(56,seen.size());
            assertNull(SundayStichera.lordICall(0,1,en));assertNull(SundayStichera.lordICall(9,1,en));
        }
    }
    @Test public void calendarAndIntegration(){
        for(boolean en:new boolean[]{false,true}){
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                Set<Integer> seen=new HashSet<>();
                for(int y=1900;y<=2200;y++){
                    for(int j=s.pascha(y);j<s.pascha(y+1);j+=7){
                        List<String> a=new ArrayList<>();
                        SundayStichera.appendLordICall(a,j,s,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,s);
                        assertEquals(ordinary?2:0,a.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,s);seen.add(t);
                            int last=-1;
                            for(int n=1;n<=7;n++){
                                int at=a.get(1).indexOf(SundayStichera.lordICall(t,n,en));
                                assertTrue(at>last);last=at;
                            }
                            assertTrue(HymnCycle.notes(j,s,en).containsAll(a));
                        }
                        List<String> weekday=new ArrayList<>();
                        SundayStichera.appendLordICall(weekday,j+1,s,en);assertTrue(weekday.isEmpty());
                    }
                }
                assertEquals(8,seen.size());
            }
        }
    }
}
