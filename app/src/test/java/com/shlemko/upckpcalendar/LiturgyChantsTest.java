package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class LiturgyChantsTest {
    @Test public void ordinaryTablesHaveValidTones(){
        for(int t=1;t<=8;t++){
            LiturgyChants.Entry e=LiturgyChants.sunday(t);
            assertNotNull(e);assertEquals(t,e.pTone);assertEquals(t,e.aTone);
            assertEquals("Ps 148:1",e.communion);
            assertFalse(e.verse.isEmpty());assertFalse(e.a.isEmpty());
        }
        for(int w=0;w<6;w++){
            LiturgyChants.Entry e=LiturgyChants.weekday(w);
            assertNotNull(e);assertTrue(e.pTone>=1&&e.pTone<=8);
            assertTrue(e.aTone>=1&&e.aTone<=8);
        }
        assertNull(LiturgyChants.sunday(0));assertNull(LiturgyChants.sunday(9));
        assertNull(LiturgyChants.weekday(6));
    }
    @Test public void movableEveningsAllSupportedYears(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y);
                if(!CalendarMath.supported(p-70)||!CalendarMath.supported(p+56))continue;
                for(int i=0;i<6;i++){
                    int j=p+i;
                    if(LectionaryCycle.fixedKey(j,s)==325||LectionaryCycle.fixedKey(j+1,s)==325)continue;
                    LiturgyChants.Evening e=LiturgyChants.evening(j,s);
                    assertNotNull(e);assertTrue(e.great);assertTrue(e.tone>=1&&e.tone<=8);
                }
                for(int d=-49;d<=-14;d+=7){
                    int j=p+d,k=LectionaryCycle.fixedKey(j,s);
                    if(k==325||LectionaryCycle.fixedKey(j+1,s)==325||
                        k==1225||k==106||k==806||k==914)continue;
                    LiturgyChants.Evening e=LiturgyChants.evening(j,s);
                    assertNotNull(e);assertTrue(e.great);
                    assertEquals(((d+49)/7)%2==0?"Ps 68:18-19":"Ps 60:6",e.p);
                }
                assertTrue(LiturgyChants.notes(p,CalendarStyle.GREGORIAN,false).isEmpty());
                assertTrue(LiturgyChants.eveningNotes(p,CalendarStyle.GREGORIAN,false).isEmpty());
            }
        }
    }
}
