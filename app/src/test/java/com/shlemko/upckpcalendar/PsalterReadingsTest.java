package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class PsalterReadingsTest {
    private static PsalterCycle.Schedule day(int month,int day){
        return PsalterCycle.schedule(CalendarMath.gregorianToJdn(2027,month,day),CalendarStyle.JULIAN,true);
    }
    private static void check(PsalterCycle.Schedule table,int index,String office,int... numbers){
        PsalterCycle.Reading row=table.readings.get(index);
        assertEquals(office,row.office);
        assertArrayEquals(numbers,row.kathismas);
    }

    @Test public void wholeKathismasOnly(){
        PsalterCycle.Schedule eve=day(7,11); // Sunday before Peter and Paul
        assertTrue(eve.notes.stream().anyMatch(s->s.contains("first antiphon")));
        assertTrue(eve.notes.stream().anyMatch(s->s.contains("when no polyeleos")));
        assertEquals(1,eve.readings.size());
        check(eve,0,"Matins",2,3);
        PsalterCycle.Schedule feast=day(7,12);
        assertFalse(feast.notes.isEmpty());
        assertTrue(feast.readings.isEmpty());
        PsalterCycle.Schedule nativityEve=day(1,6);
        assertEquals(2,nativityEve.readings.size());
        check(nativityEve,0,"Midnight Office",17);
        check(nativityEve,1,"Matins",10,11);
    }

    @Test public void holyWeekAndBrightWeekBoundaries(){
        PsalterCycle.Schedule wednesday=day(4,28);
        assertEquals(4,wednesday.readings.size());
        check(wednesday,0,"Matins",14,15,16);
        check(wednesday,1,"Third Hour",19);
        check(wednesday,2,"Sixth Hour",20);
        check(wednesday,3,"Vespers that evening",18);
        assertTrue(day(4,29).readings.isEmpty());
        assertTrue(day(4,30).readings.isEmpty());
        check(day(5,1),0,"Matins",17);
        for(int i=2;i<=7;i++)assertTrue(day(5,i).readings.isEmpty());
        check(day(5,8),0,"Vespers that evening",1);
    }

    @Test public void bothLanguagesAndIndependentCalendars(){
        int j=CalendarMath.gregorianToJdn(2027,3,15);
        for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            PsalterCycle.Schedule uk=PsalterCycle.schedule(j,style,false);
            PsalterCycle.Schedule en=PsalterCycle.schedule(j,style,true);
            check(uk,1,"Утреня",4,5,6);
            check(en,1,"Matins",4,5,6);
            assertEquals(uk.readings.size(),en.readings.size());
            for(int i=0;i<uk.readings.size();i++)
                assertArrayEquals(uk.readings.get(i).kathismas,en.readings.get(i).kathismas);
            uk.readings.get(1).kathismas[0]=99;
            check(PsalterCycle.schedule(j,style,false),1,"Утреня",4,5,6);
        }
        assertTrue(PsalterCycle.schedule(j,CalendarStyle.GREGORIAN,true).readings.isEmpty());
        assertTrue(PsalterCycle.schedule(0,CalendarStyle.JULIAN,false).readings.isEmpty());
    }

    @Test public void ascensionVespersAndMenaionExceptions(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            int feast=s.pascha(2027)+39;
            int collision=s.pascha(s==CalendarStyle.JULIAN?2035:2028)+39;
            assertEquals(525,LectionaryCycle.fixedKey(collision,s));
            assertNull(ServiceRank.serviceRank(collision,s));
            assertEquals(ServiceRank.Rank.POLYELEOS,ServiceRank.fixedRank(525));
            for(boolean en:new boolean[]{false,true}){
                PsalterCycle.Schedule eve=PsalterCycle.schedule(feast-1,s,en);
                assertTrue(eve.notes.stream().anyMatch(line->line.contains("103")));
                assertEquals(2,eve.readings.size());
                check(eve,1,en?"Matins":"Утреня",10,11);
                PsalterCycle.Schedule evening=PsalterCycle.schedule(feast,s,en);
                assertTrue(evening.notes.stream().anyMatch(line->line.contains(en?"no vigil":"бдіння не було")));
                assertTrue(evening.readings.stream().noneMatch(r->r.office.startsWith(en?"Vespers":"Вечірня")));
                String first=en?"first antiphon":"перший антифон";
                assertTrue(PsalterCycle.notes(s.pascha(2026)+38,s,en).stream().anyMatch(line->line.contains(first)));
                String before=String.join(" ",PsalterCycle.notes(collision-1,s,en));
                assertFalse(before.contains(first));
                assertTrue(before.contains("103")&&before.contains(en?"locally":"в парафії"));
            }
        }
    }

    @Test public void vigilAndDoxologyAreNotTheSameRank(){
        // Fixed feast of Peter and Paul, civil Monday in 2027, summer cycle.
        int summer=CalendarStyle.JULIAN.jdn(2027,6,29);
        // Friday vigil-ranked St Anthony the Great in the winter cycle.
        int winter=CalendarStyle.JULIAN.jdn(2026,1,17);
        // Doxology-ranked Deposition of the Belt, Sunday in summer 2026.
        int doxology=CalendarStyle.JULIAN.jdn(2026,8,31);
        assertEquals(ServiceRank.Rank.DOXOLOGY,ServiceRank.serviceRank(doxology,CalendarStyle.JULIAN));
        assertEquals(ServiceRank.Rank.VIGIL,ServiceRank.serviceRank(winter,CalendarStyle.JULIAN));
        assertEquals(PsalterCycle.Period.WINTER,PsalterCycle.period(winter,CalendarStyle.JULIAN));
        for(boolean en:new boolean[]{false,true}){
            String conditional=en?"after an all-night vigil":"після всенічного бдіння";
            for(int j:new int[]{summer,winter}){
                PsalterCycle.Schedule schedule=PsalterCycle.schedule(j,CalendarStyle.JULIAN,en);
                assertEquals(2,schedule.notes.stream().filter(s->s.contains(conditional)).count());
                assertTrue(schedule.readings.isEmpty());
            }
            String sunday=String.join(" ",PsalterCycle.notes(doxology,CalendarStyle.JULIAN,en));
            assertTrue(sunday.contains(en?"kathisma 17 when no polyeleos":"17-та кафизма, якщо не призначено полієлею"));
            for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                int pentecost=style.pascha(2027)+49;
                assertTrue(PsalterCycle.notes(pentecost,style,en).contains(en?"Matins: polyeleos.":"Утреня: полієлей."));
            }
        }
    }
}
