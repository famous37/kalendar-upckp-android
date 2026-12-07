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
    @Test public void actualServiceDayAndReadingPriorityAcrossAllYears(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            int transfers=0,asceticCollisions=0;
            for(int year=1;year<=9999;year++){
                int p=s.pascha(year),fixed=s.jdn(year,2,2),delta=fixed-p;
                int service=delta==-48?fixed-1:fixed;
                if(!CalendarMath.supported(service))continue;
                assertTrue(MeetingCycle.serviceDay(service,s));
                assertTrue(MeetingCycle.festalMatins(service,s));
                assertFalse(MeetingCycle.serviceDay(service-1,s));
                assertFalse(MeetingCycle.serviceDay(service+1,s));
                assertFalse(MeetingCycle.serviceDay(service,CalendarStyle.GREGORIAN));
                assertTrue(FixedLectionary.readings(service,s).stream().anyMatch(e->e.key==202&&e.matins.equals("Lk 2:25-32")));
                if(delta==-48){
                    transfers++;
                    assertFalse(MeetingCycle.festalMatins(fixed,s));
                    assertFalse(FixedLectionary.readings(fixed,s).stream().anyMatch(e->e.key==202));
                    assertFalse(LectionaryCycle.replacesOrdinaryLiturgy(service,s));
                }
                assertEquals(delta==-50,MeetingCycle.feastWithAsceticFathers(service,s));
                if(delta==-50){
                    asceticCollisions++;
                    assertTrue(LectionaryCycle.replacesOrdinaryLiturgy(service,s));
                    assertTrue(FixedLectionary.supplementary(service,s).stream().anyMatch(e->e.apostle.equals("Gal 5:22-6:2")&&e.gospel.equals("Mt 11:27-30")));
                }
            }
            assertTrue(asceticCollisions>0);
            if(s==CalendarStyle.REVISED_JULIAN)assertTrue(transfers>0);
        }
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
