package com.shlemko.upckpcalendar;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class MenaionHymnsTest {
    @Test public void corpusIntegrity(){
        Set<String> ids=new HashSet<>();
        for(MenaionHymns.Entry e:MenaionHymns.ENTRIES){
            assertTrue(ids.add(e.hymn.id));
            assertFalse(e.uk.trim().isEmpty());assertFalse(e.en.trim().isEmpty());
            assertTrue(e.hymn.troparionTone>=1&&e.hymn.troparionTone<=8);
            assertTrue(e.hymn.kontakionTone>=1&&e.hymn.kontakionTone<=8);
            assertFalse(e.hymn.troparionUk.trim().isEmpty());
            assertFalse(e.hymn.troparionEn.trim().isEmpty());
            assertFalse(e.hymn.kontakionUk.trim().isEmpty());
            assertFalse(e.hymn.kontakionEn.trim().isEmpty());
            assertTrue(MenaionHymns.matches(e,e.key));
        }
    }
    @Test public void fixedCommemorationsAcrossYears(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                for(MenaionHymns.Entry e:MenaionHymns.ENTRIES){
                    int j=s.jdn(y,e.key/100,e.key%100);
                    if(!CalendarMath.supported(j))continue;
                    List<String> uk=MenaionHymns.notes(j,s,false),en=MenaionHymns.notes(j,s,true);
                    assertEquals(uk.size(),en.size());
                    assertTrue(uk.contains(e.uk));assertTrue(en.contains(e.en));
                    assertTrue(uk.contains(e.hymn.troparionUk));assertTrue(en.contains(e.hymn.kontakionEn));
                }
            }
            int j=s.jdn(2026,1,1);
            assertEquals(10,MenaionHymns.notes(j,s,false).size());
            assertEquals(5,MenaionHymns.notes(s.jdn(2026,9,26),s,false).size());
            assertEquals(5,MenaionHymns.notes(s.jdn(2026,1,27),s,true).size());
            assertEquals(5,MenaionHymns.notes(s.jdn(2026,7,19),s,false).size());
            assertTrue(MenaionHymns.notes(s.jdn(2026,7,19),s,false).get(0).startsWith("Знайдення мощей"));
            assertEquals(5,MenaionHymns.notes(s.jdn(2026,8,29),s,true).size());
            assertEquals(5,MenaionHymns.notes(s.jdn(2026,1,7),s,true).size());
            assertTrue(MenaionHymns.notes(s.jdn(2026,1,3),s,false).isEmpty());
            assertTrue(MenaionHymns.notes(j,CalendarStyle.GREGORIAN,false).isEmpty());
        }
    }
}
