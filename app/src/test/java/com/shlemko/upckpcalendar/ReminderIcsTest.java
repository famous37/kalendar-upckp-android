package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

public class ReminderIcsTest {
    @Test public void oneGenericReminderPerDate(){
        int first=CalendarMath.gregorianToJdn(2028,2,28);
        String[] labels={ReminderIcs.label("","",true,true,true),"",ReminderIcs.label("Feast","",true,false,true)};
        String text=ReminderIcs.build(first,labels,new boolean[]{true,false,false},CalendarStyle.JULIAN,22*60+17,3,0);
        assertEquals(2,text.split("BEGIN:VALARM",-1).length-1);
        assertEquals(2,text.split("TRIGGER:-P3D",-1).length-1);
        assertTrue(text.contains("DTSTART:20280228T221700"));
        assertTrue(text.contains("DTSTART:20280301T221700"));
        assertEquals(1,text.split("CLASS:PRIVATE",-1).length-1);
        assertEquals(1,text.split("URL:",-1).length-1);
        assertTrue(text.contains("Personal commemoration"));
        assertTrue(text.contains("SUMMARY:Feast\r\n"));
    }
    @Test public void onlyStartOfMultiDayFasts(){
        assertEquals("",ReminderIcs.fastStart("Великий піст","Великий піст",true));
        assertEquals("",ReminderIcs.fastStart("Середа · піст за загальним правилом","",false));
        assertEquals("Apostles’ Fast begins",ReminderIcs.fastStart("Петрів піст","",true));
        assertEquals("Початок Успенського посту",ReminderIcs.fastStart("Успенський піст","",false));
    }
    @Test public void safeCalendarText(){
        int j=CalendarMath.gregorianToJdn(2028,2,29);
        String text=ReminderIcs.build(j,new String[]{"Воскресіння Христове, свято; ☦\nBEGIN:VEVENT"},
                new boolean[1],CalendarStyle.REVISED_JULIAN,0,0,0);
        assertTrue(text.contains("TRIGGER:PT0M"));
        assertEquals(1,text.split("\r\nBEGIN:VEVENT",-1).length-1);
        for(String line:text.split("\r\n"))assertTrue(line.getBytes(StandardCharsets.UTF_8).length<=75);
        assertThrows(IllegalArgumentException.class,()->ReminderIcs.build(j,new String[]{"x"},new boolean[1],CalendarStyle.JULIAN,1440,0,0));
        assertThrows(IllegalArgumentException.class,()->ReminderIcs.build(j,new String[]{"x"},new boolean[1],CalendarStyle.JULIAN,0,-1,0));
    }
}
