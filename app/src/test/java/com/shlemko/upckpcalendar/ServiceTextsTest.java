package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class ServiceTextsTest {
    @Test public void noUnsupportedGregorianRubrics(){
        assertTrue(ServiceTexts.forDay(CalendarMath.gregorianToJdn(2027,1,7),CalendarStyle.GREGORIAN,true).stream()
            .allMatch(part->part.title.equals("Psalter · ordinary rule")));
    }
    @Test public void bothLanguagesAndPrecedingEvening(){
        for (CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN})
            for(boolean en:new boolean[]{false,true}){
                int j=s.pascha(2027);
                boolean found=false;
                for(ServiceTexts.Section part:ServiceTexts.forDay(j,s,en)){
                    assertFalse(part.rows.isEmpty());
                    if(part.title.equals(en?"Hymns of the day":"Піснеспіви дня")){
                        found=true;
                        assertTrue(part.rows.stream().anyMatch(t->t.contains(en?"Troparion":"Тропар")));
                    }
                }
                assertTrue(found);
                j=s.jdn(2027,9,22);
                for(ServiceTexts.Section part:ServiceTexts.forDay(j,s,en))
                    if(part.title.equals(en?"Vespers on the preceding evening":"Вечірня напередодні"))
                        assertEquals(LiturgyChants.eveningNotes(j-1,s,en),part.rows);
            }
    }
}
