package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.SaintCoincidences.Saint.*;

public class SaintCoincidencesTest {
    @Test public void determinateAndAlternativeTransfers(){
        for(SaintCoincidences.Saint s:new SaintCoincidences.Saint[]{HIERARCHS,FORERUNNER}){
            for(int d:new int[]{-57,-53,-51})assertArrayEquals(new int[]{d-1},SaintCoincidences.serviceDays(s,d));
        }
        assertArrayEquals(new int[]{-49},SaintCoincidences.serviceDays(FORERUNNER,-48));
        for(int d=-47;d<=-44;d++)assertArrayEquals(new int[]{-49,-43},SaintCoincidences.serviceDays(FORERUNNER,d));
        assertArrayEquals(new int[]{-35,-36},SaintCoincidences.serviceDays(FORERUNNER,-35));
        assertArrayEquals(new int[]{-26},SaintCoincidences.serviceDays(MARTYRS,-25));
        assertArrayEquals(new int[]{-19},SaintCoincidences.serviceDays(MARTYRS,-17));
        assertArrayEquals(new int[]{-14},SaintCoincidences.serviceDays(MARTYRS,-15));
        for(int d=-2;d<=0;d++)assertArrayEquals(new int[]{1},SaintCoincidences.serviceDays(GEORGE,d));
        assertArrayEquals(new int[]{2},SaintCoincidences.serviceDays(GEORGE,2));
    }
    @Test public void specialRubricsAndBoundaries(){
        assertTrue(SaintCoincidences.rubrics(GEORGE,1,false).get(0).contains("без литії"));
        assertTrue(SaintCoincidences.rubrics(JOHN,42,false).get(0).contains("отців"));
        assertTrue(SaintCoincidences.rubrics(MARTYRS,-29,false).get(0).contains("заупокійну"));
        assertTrue(SaintCoincidences.rubrics(FORERUNNER,-28,false).get(1).contains("Хресту"));
        assertFalse(SaintCoincidences.lentenWeekday(-42));
        assertFalse(SaintCoincidences.lentenWeekday(-36));
        assertTrue(SaintCoincidences.lentenWeekday(-41));
        assertTrue(SaintCoincidences.lentenWeekday(-10));
        assertFalse(SaintCoincidences.lentenWeekday(-8));
    }
    @Test public void memorialReadingPrecedenceForEverySupportedYear(){
        for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            int omitted=0,conditional=0;
            for(int year=1;year<=9999;year++){
                int p=style.pascha(year);
                for(int d:new int[]{-57,-36,-29,-22,48}){
                    int j=p+d;
                    if(!CalendarMath.supported(j))continue;
                    boolean meeting=d==-57&&j==style.jdn(year,2,2);
                    boolean martyrs=(d==-36||d==-29||d==-22)&&j==style.jdn(year,3,9);
                    boolean forerunner=(d==-36||d==-29)&&j==style.jdn(year,2,24);
                    boolean alternative=d==-36&&j+1==style.jdn(year,2,24);
                    SaintCoincidences.MemorialAppointment expected=meeting||martyrs||forerunner?
                        SaintCoincidences.MemorialAppointment.OMITTED:alternative?
                        SaintCoincidences.MemorialAppointment.CONDITIONAL:SaintCoincidences.MemorialAppointment.ORDINARY;
                    assertEquals(style+" "+year+" "+d,expected,SaintCoincidences.memorialAppointment(j,style));
                    if(expected==SaintCoincidences.MemorialAppointment.OMITTED)omitted++;
                    if(expected==SaintCoincidences.MemorialAppointment.CONDITIONAL)conditional++;
                    assertEquals(SaintCoincidences.MemorialAppointment.ORDINARY,SaintCoincidences.memorialAppointment(j,CalendarStyle.GREGORIAN));
                }
            }
            assertTrue(omitted>0);
            // Proleptic styles need not encounter every possible coincidence.
            if(style==CalendarStyle.JULIAN)assertTrue(conditional>0);
        }
    }
    @Test public void realCalendarAndNoUnrelatedDates(){
        for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=style.pascha(y);
                for(SaintCoincidences.Saint s:SaintCoincidences.Saint.values()){
                    int f=style.jdn(y,s.month,s.day)-p;
                    int[] ds=SaintCoincidences.serviceDays(s,f);
                    if(ds.length>1||ds[0]!=f){
                        assertFalse(SaintCoincidences.notes(p+f,style,false).isEmpty());
                        for(int d:ds)assertFalse(SaintCoincidences.notes(p+d,style,true).isEmpty());
                    }
                }
                assertTrue(SaintCoincidences.notes(style.jdn(y,7,15),style,false).isEmpty());
            }
        }
        // In 1983 Pascha was May 8; the fixed feast fell on Holy Friday, May 6.
        int j=CalendarMath.gregorianToJdn(1983,5,9);
        assertEquals(CalendarMath.gregorianToJdn(1983,5,8),CalendarStyle.JULIAN.pascha(1983));
        assertTrue(String.join(" ",SaintCoincidences.notes(j,CalendarStyle.JULIAN,false)).contains("перенесено з"));
        assertTrue(SaintCoincidences.notes(j,CalendarStyle.GREGORIAN,false).isEmpty());
    }
}
