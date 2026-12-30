package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class PersonalEntryTest {
    private static int civil(String date){return PersonalEntry.parse(date);}
    private static PersonalEntry repose(String date){
        return new PersonalEntry("1","repose","R","",civil(date),CalendarStyle.GREGORIAN);
    }
    @Test public void inclusiveDaysAcrossNewYear(){
        PersonalEntry entry=repose("2026-12-30");
        assertEquals(0,entry.event(civil("2026-12-30")));
        assertEquals(3,entry.event(civil("2027-01-01")));
        assertEquals(9,entry.event(civil("2027-01-07")));
        assertEquals(40,entry.event(civil("2027-02-07")));
        assertEquals(0,entry.event(civil("2027-02-08")));
        assertEquals(-1,entry.event(civil("2027-12-30")));
        assertEquals(civil("2027-12-30"),entry.nextAnnual(civil("2026-12-30")));
        assertEquals(civil("2028-12-30"),entry.nextAnnual(civil("2027-12-31")));
    }
    @Test public void leapDayIsPreserved(){
        PersonalEntry entry=repose("2024-02-29");
        assertEquals(0,entry.event(civil("2023-02-28")));
        assertEquals(-1,entry.event(civil("2025-02-28")));
        assertEquals(0,entry.event(civil("2028-02-28")));
        assertEquals(-1,entry.event(civil("2028-02-29")));
    }
    @Test public void nameDayUsesOriginalStyleAcrossCentury(){
        PersonalEntry entry=new PersonalEntry("2","nameday","N","S",civil("2026-12-19"),CalendarStyle.JULIAN);
        assertEquals(civil("2100-12-20"),entry.nextAnnual(civil("2100-01-01")));
        assertEquals(1,entry.event(civil("2100-12-20")));
        assertEquals(0,entry.event(civil("2100-12-19")));
        assertEquals(0,entry.nextAnnual(CalendarMath.MAX_SUPPORTED));
    }
    @Test public void undatedListsHaveNoAnnualEvent(){
        for(String type:new String[]{"health","repose"}){
            PersonalEntry entry=new PersonalEntry("3",type,"H","",0,CalendarStyle.GREGORIAN);
            assertEquals(0,entry.event(civil("2027-01-01")));
            assertEquals(0,entry.nextAnnual(civil("2027-01-01")));
        }
    }
    @Test public void rejectMissingOrMismatchedFields(){
        assertThrows(IllegalArgumentException.class,()->new PersonalEntry("1","nameday","N"," ",civil("2026-02-15"),CalendarStyle.JULIAN));
        assertThrows(IllegalArgumentException.class,()->new PersonalEntry("2","health","N","",civil("2026-02-15"),CalendarStyle.GREGORIAN));
        assertThrows(IllegalArgumentException.class,()->new PersonalEntry("3","repose","N","",civil("2026-02-15"),CalendarStyle.JULIAN));
    }
    @Test public void datesAreStrictAndRoundTrip(){
        for(String bad:new String[]{"", "2026-02-29", "2024-04-31", "2026-01-01!", "0000-01-01", "2026-00-00"})
            assertThrows(IllegalArgumentException.class,()->civil(bad));
        for(int j:new int[]{CalendarMath.MIN_SUPPORTED,civil("2000-02-29"),CalendarMath.MAX_SUPPORTED})
            assertEquals(j,civil(PersonalEntry.iso(j)));
    }
}
