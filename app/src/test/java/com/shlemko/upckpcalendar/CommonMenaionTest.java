package com.shlemko.upckpcalendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class CommonMenaionTest {
    @Test public void templatesAndNames(){
        Set<String> ids=new HashSet<>();
        for(CommonMenaion.Kind kind:CommonMenaion.Kind.values()){
            HymnCycle.Pair p=kind.template;
            assertTrue(ids.add(p.id));
            assertTrue(p.troparionTone>=1&&p.troparionTone<=8);
            assertTrue(p.kontakionTone>=1&&p.kontakionTone<=8);
            for(String text:new String[]{p.troparionUk,p.troparionEn,p.kontakionUk,p.kontakionEn})
                assertFalse(text.trim().isEmpty());
        }
        Set<Integer> keys=new HashSet<>();
        for(CommonMenaion.Entry e:CommonMenaion.ENTRIES){
            assertTrue(keys.add(e.key));
            HymnCycle.Pair p=e.hymn();
            assertTrue(ids.add(p.id));
            for(String text:new String[]{p.troparionUk,p.troparionEn,p.kontakionUk,p.kontakionEn}){
                assertFalse(text.trim().isEmpty());
                assertFalse(text.contains("{"));assertFalse(text.contains("}"));
            }
            for(MenaionHymns.Entry proper:MenaionHymns.ENTRIES)
                assertFalse("Common and proper on same key require explicit reconciliation",MenaionHymns.matches(proper,e.key));
        }
    }
    @Test public void dateCoverageAllYears(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                for(CommonMenaion.Entry e:CommonMenaion.ENTRIES){
                    int j=s.jdn(y,e.key/100,e.key%100);
                    if(!CalendarMath.supported(j))continue;
                    List<String> uk=CommonMenaion.notes(j,s,false),en=CommonMenaion.notes(j,s,true);
                    assertEquals(5,uk.size());assertEquals(5,en.size());
                    assertEquals(e.uk,uk.get(0));assertEquals(e.en,en.get(0));
                    assertEquals(e.hymn().troparionUk,uk.get(2));
                    assertEquals(e.hymn().kontakionEn,en.get(4));
                }
            }
            assertTrue(CommonMenaion.notes(s.jdn(2026,1,1),s,false).isEmpty());
            assertTrue(CommonMenaion.notes(s.jdn(2026,1,2),CalendarStyle.GREGORIAN,true).isEmpty());
        }
    }
}
