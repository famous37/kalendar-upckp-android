package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class CalendarIcsTest {
    private final int j=CalendarMath.gregorianToJdn(2028,2,28);
    private String export(boolean feasts,boolean fasts){
        return CalendarIcs.build(Arrays.asList(new CalendarIcs.Day(j,"","Lent"),
                new CalendarIcs.Day(j+1,"Свято","Lent"),new CalendarIcs.Day(j+2,"","Lent"),
                new CalendarIcs.Day(j+4,"","Lent")),CalendarStyle.REVISED_JULIAN,false,feasts,fasts,0);
    }
    @Test public void categoriesAreIndependent(){
        assertTrue(export(true,false).contains("CATEGORIES:Свята"));
        assertTrue(export(false,true).contains("CATEGORIES:Пости"));
        assertFalse(export(true,false).contains("UID:fast-"));
        assertFalse(export(false,true).contains("UID:feast-"));
        assertThrows(IllegalArgumentException.class,()->export(false,false));
    }
    @Test public void leapDayAndFastIntervals(){
        String all=export(true,true).replace("\r\n ","");
        assertTrue(all.contains("DTSTART;VALUE=DATE:20280228\r\nDTEND;VALUE=DATE:20280302"));
        assertTrue(all.contains("DTSTART;VALUE=DATE:20280229\r\nDTEND;VALUE=DATE:20280301"));
        assertTrue(all.contains("DTSTART;VALUE=DATE:20280303\r\nDTEND;VALUE=DATE:20280304"));
        assertTrue(all.contains("UID:feast-revised-"+(j+1)+"@kalendar-upckp-android.famous37.github.io"));
        assertTrue(all.contains("#date=2028-02-29&style=revised"));
        assertEquals(3,all.split("BEGIN:VEVENT",-1).length-1);
    }
    @Test public void utf8FoldingAndEscaping(){
        String title="Особливий день, пам’ять; \\ свято\r\nBEGIN:VEVENT "+String.join("",Collections.nCopies(20,"📖Свято"));
        String ics=CalendarIcs.build(Collections.singletonList(new CalendarIcs.Day(j,title,"")),CalendarStyle.JULIAN,true,true,false,0);
        for(String line:ics.split("\r\n"))assertTrue(line.getBytes(StandardCharsets.UTF_8).length<=75);
        String unfolded=ics.replace("\r\n ","");
        assertTrue(unfolded.contains("день\\, пам’ять\\; \\\\ свято\\nBEGIN:VEVENT"));
        assertTrue(unfolded.endsWith("END:VEVENT\r\nEND:VCALENDAR\r\n"));
        assertEquals(1,unfolded.split("\r\nBEGIN:VEVENT",-1).length-1);
    }
    @Test public void endOfSupportedRange(){
        int last=CalendarMath.gregorianToJdn(9999,12,31);
        String ics=CalendarIcs.build(Collections.singletonList(new CalendarIcs.Day(last,"X","")),CalendarStyle.GREGORIAN,true,true,false,0);
        assertTrue(ics.contains("DURATION:P1D"));
        assertFalse(ics.contains("DTEND;VALUE=DATE:10000"));
    }
}
