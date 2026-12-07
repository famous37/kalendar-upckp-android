package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class MeetingCycleTest {
    @Test public void allShorteningCases(){
        int[] expected={-58,-58,-58,-58,-54,-54,-54,-54,-52,-52,-50,-50,-49,-49,-49,-49,-49};
        for(int f=-64;f<=-48;f++)assertEquals("offset "+f,expected[f+64],MeetingCycle.endDelta(f));
        for(int f=-100;f<=-65;f++)assertEquals(f+7,MeetingCycle.endDelta(f));
    }
    @Test public void transfersAndLiturgy(){
        assertEquals(-49,MeetingCycle.serviceDelta(-48));
        assertEquals(-49,MeetingCycle.serviceDelta(-49));
        assertEquals(-58,MeetingCycle.forefeastDelta(-56));
        assertEquals(-56,MeetingCycle.forefeastDelta(-55));
        for(int f=-64;f<=-48;f++)assertEquals(f==-53||f==-51,MeetingCycle.cheeseLiturgyException(f));
    }
    @Test public void realCalendarInvariant(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int j=s.jdn(y,2,2),f=MeetingCycle.feastDelta(j,s);
                assertEquals(j-s.pascha(y),f);
                if(f>-48)continue;
                int end=MeetingCycle.endDelta(f),service=MeetingCycle.serviceDelta(f);
                assertTrue(end>=service);
                assertTrue(end-service<=7);
                assertFalse(end==-57||end==-56||end==-53||end==-51);
                assertFalse(MeetingCycle.notes(s.pascha(y)+service,s,false).isEmpty());
            }
        }
        assertTrue(MeetingCycle.notes(CalendarStyle.GREGORIAN.jdn(2026,2,2),CalendarStyle.GREGORIAN,false).isEmpty());
    }
}
