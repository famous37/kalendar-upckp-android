package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.SaintCoincidences.Saint.*;

public class SaintCoincidencesTest {
    @Test public void thirdFindingTransfersFollowTheServiceNotTheFixedMemorial(){
        // Independent civil dates, including the Monday rubric for Tuesday Matins.
        int[][] examples={{2025,48,5},{2020,49,4},{1993,50,8},{2026,56,5}};
        CalendarStyle s=CalendarStyle.JULIAN;
        for(int[] example:examples){
            int y=example[0],fixed=CalendarMath.gregorianToJdn(y,6,7);
            int service=CalendarMath.gregorianToJdn(y,6,example[2]);
            assertEquals(fixed,s.jdn(y,5,25));
            assertEquals(example[1],fixed-s.pascha(y));
            assertFalse(FixedLectionary.readings(fixed,s).stream().anyMatch(e->e.key==525));
            assertTrue(FixedLectionary.readings(service,s).stream().anyMatch(e->e.key==525
                &&e.matins.equals("Lk 7:17-30")&&e.apostle.equals("2Cor 4:6-15")&&e.gospel.equals("Mt 11:2-15")
                &&FixedLectionary.conditional(e,service,s)==(example[1]==50)));
            assertNull(ServiceRank.serviceRank(fixed,s));
            assertEquals(ServiceRank.Rank.POLYELEOS,ServiceRank.serviceRank(service,s));
            for(int j:new int[]{fixed,service}){
                for(boolean en:new boolean[]{true,false}){
                    String notes=String.join(" ",SaintCoincidences.notes(j,s,en));
                    assertTrue(notes.contains(SaintCoincidences.date(service,en)));
                    assertTrue(notes.contains(SaintCoincidences.date(fixed,en)));
                    assertTrue(notes.contains(en?"Forerunner":"Предтечі"));
                }
            }
        }
    }
    @Test public void thirdFindingBothStylesAndExceptionalCases(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int fixed=s.jdn(y,5,25),p=s.pascha(y),f=fixed-p;
                int service=f==48||f==49?p+46:f==50?p+51:f==56?p+54:fixed;
                assertArrayEquals(new int[]{service-p},SaintCoincidences.serviceDays(THIRD_FINDING,f));
                if(!CalendarMath.supported(service))continue;
                assertTrue(FixedLectionary.readings(service,s).stream().anyMatch(e->e.key==525
                    &&FixedLectionary.conditional(e,service,s)==(f==39||f==50)
                    &&LectionaryCycle.omitSaintMatins(e,service,s)==(f==42)));
                if(service!=fixed)assertFalse(FixedLectionary.readings(fixed,s).stream().anyMatch(e->e.key==525));
            }
        }
        assertTrue(SaintCoincidences.rubrics(THIRD_FINDING,39,true).get(0).contains("locally"));
        assertTrue(SaintCoincidences.rubrics(THIRD_FINDING,47,false).get(0).contains("Вознесіння"));
        assertTrue(SaintCoincidences.rubrics(THIRD_FINDING,55,true).get(0).contains("Pentecost"));
        assertTrue(SaintCoincidences.rubrics(CONSTANTINE_HELEN,39,false).get(1).contains("Вознесіння"));
        assertTrue(SaintCoincidences.rubrics(CONSTANTINE_HELEN,42,true).get(1).contains("Sunday Gospel"));
        assertTrue(SaintCoincidences.rubrics(CONSTANTINE_HELEN,49,false).isEmpty());
    }
    @Test public void theophanySundayOrderUsesTriodionOnlyWhenItHasBegun(){
        boolean before=false,opening=false;
        for(int year=1900;year<=2200;year++){
            CalendarStyle s=CalendarStyle.JULIAN;
            int j=s.jdn(year,1,14),d=j-s.pascha(year);
            String uk=String.join(" ",SaintCoincidences.notes(j,s,false));
            String en=String.join(" ",SaintCoincidences.notes(j,s,true));
            assertEquals(d<=-70&&d%7==0,uk.contains("Віддання Богоявлення"));
            assertEquals(d==-70,en.contains("Publican and the Pharisee"));
            before|=d<-70&&d%7==0;
            opening|=d==-70;
        }
        assertTrue(before&&opening);
    }
    @Test public void historicalLeaveTakingExamplesRemainLabelledAndDoNotDisplaceSundays(){
        CalendarStyle s=CalendarStyle.JULIAN;
        for(int key:new int[]{114,921}){
            int j=s.jdn(2018,key/100,key%100);
            assertTrue(String.join(" ",SaintCoincidences.notes(j,s,false)).contains("Календар УПЦ КП на 2018 рік"));
            assertTrue(String.join(" ",SaintCoincidences.notes(j,s,true)).contains("UOC-KP calendar, 2018"));
            assertTrue(SaintCoincidences.notes(j,CalendarStyle.GREGORIAN,true).isEmpty());
        }
        assertFalse(String.join(" ",SaintCoincidences.notes(s.jdn(2019,1,14),s,true)).contains("UOC-KP calendar, 2018"));
    }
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
                    boolean annunciation=(d==-29||d==-22)&&(j==style.jdn(year,3,25)||j==style.jdn(year,3,26));
                    SaintCoincidences.MemorialAppointment expected=meeting||martyrs||forerunner||annunciation?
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
