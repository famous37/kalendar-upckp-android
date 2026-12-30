package com.shlemko.upckpcalendar;

import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/** Tones and variant selections are documented in audit/FIXED_HYMNS.md. */
public class FixedHymnsTest {
    private static final int[][] DATES={
        {104,3,2},{116,4,2},{117,4,2},{120,4,8},{125,1,3},{224,4,2},{509,4,3},{525,4,6},
        {611,3,3,4},{711,1,4},{722,1,3},{809,3,4},{825,3,2,4},
        {1023,4,4},{1108,4,2},{1206,4,3},{1212,1,2}
    };
    private static final CalendarStyle[] STYLES={CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN};
    private static List<String> lines(int key,CalendarStyle style,boolean en){
        return MenaionHymns.notes(style.jdn(2027,key/100,key%100),style,en);
    }

    @Test public void transferredOfficeAndFixedReadingEditionStayDistinct(){
        CalendarStyle s=CalendarStyle.JULIAN;
        for(int[] d:new int[][]{{2026,6,7,5},{2025,6,7,5},{2020,6,7,4},{1983,5,6,9}}){
            int fixed=CalendarMath.gregorianToJdn(d[0],d[1],d[2]);
            int actual=CalendarMath.gregorianToJdn(d[0],d[1],d[3]);
            for(boolean en:new boolean[]{true,false}){
                List<String> original=MenaionHymns.notes(fixed,s,en);
                assertEquals(5,original.size());
                for(int day:new int[]{fixed,actual}){
                    List<String> rows=MenaionHymns.serviceNotes(day,s,en);
                    assertTrue(rows.contains(original.get(0)));
                    String reference=String.join(" ",rows);
                    assertTrue(reference.contains(SaintCoincidences.date(fixed,en)));
                    assertTrue(reference.contains(SaintCoincidences.date(actual,en)));
                    assertTrue(reference.contains(en?"Typikon, ch. 48":"Типікон, гл. 48"));
                    for(int i:new int[]{2,4})
                        assertEquals(day==actual?1:0,Collections.frequency(rows,original.get(i)));
                    int count=0;
                    for(ServiceTexts.Section part:ServiceTexts.forDay(day,s,en))
                        if(part.title.equals(en?"Menaion · proper hymns":"Мінея · окремі піснеспіви")){
                            assertEquals(rows,part.rows);
                            count++;
                        }
                    assertEquals(1,count);
                }
                assertTrue(MenaionHymns.serviceNotes(actual,CalendarStyle.GREGORIAN,en).isEmpty());
            }
        }
        for(int key:new int[]{127,719,926,611,825}){
            int j=s.jdn(2026,key/100,key%100);
            assertEquals(MenaionHymns.notes(j,s,true),MenaionHymns.serviceNotes(j,s,true));
        }
    }
    @Test public void dateTitleAndToneAgreement(){
        for(int[] expected:DATES){
            int key=expected[0];
            for(CalendarStyle style:CalendarStyle.values()){
                for(boolean en:new boolean[]{false,true}){
                    int j=style.jdn(2027,key/100,key%100);
                    List<String> rows=lines(key,style,en);
                    assertTrue(CommonMenaion.notes(j,style,en).isEmpty());
                    if(style==CalendarStyle.GREGORIAN){
                        assertTrue(rows.isEmpty());
                        continue;
                    }
                    boolean joint=expected.length==4;
                    assertEquals(joint?9:5,rows.size());
                    boolean match=false;
                    for(FixedLectionary.Entry e:FixedLectionary.ENTRIES)
                        if(e.key==key&&e.title(en).equals(rows.get(0)))match=true;
                    assertTrue("Fixed reading missing for "+key,match);
                    assertEquals((en?"Troparion · tone ":"Тропар · глас ")+expected[1],rows.get(1));
                    assertEquals((en?"Kontakion · tone ":"Кондак · глас ")+expected[2],rows.get(joint?4:3));
                    if(joint)assertEquals((en?"Kontakion · tone ":"Кондак · глас ")+expected[3],rows.get(7));
                    for(String text:rows){
                        assertFalse(text.trim().isEmpty());
                        assertFalse(text.contains("{"));
                        assertEquals(!en,text.matches(".*[А-Яа-яІіЇїЄєҐґ].*"));
                    }
                    int sections=0;
                    for(ServiceTexts.Section section:ServiceTexts.forDay(j,style,en)){
                        if(section.title.equals(en?"Menaion · proper hymns":"Мінея · окремі піснеспіви")){
                            assertEquals(rows,section.rows);
                            sections++;
                        }
                    }
                    assertEquals(1,sections);
                }
            }
        }
    }

    @Test public void oneJointTroparionAndTwoNamedKontakia(){
        for(CalendarStyle style:STYLES)for(boolean en:new boolean[]{false,true}){
            List<String> june=lines(611,style,en),august=lines(825,style,en);
            assertEquals(en?"Apostle Barnabas":"Апостол Варнава",june.get(3));
            assertEquals(en?"Apostle Titus":"Апостол Тит",august.get(3));
            assertTrue(june.get(5).contains(en?"Barnabas":"Варнаво"));
            assertTrue(august.get(5).contains(en?"Titus":"Тите"));
            assertEquals(en?"Apostle Bartholomew":"Апостол Варфоломій",june.get(6));
            assertEquals(june.get(6),august.get(6));
            assertTrue(june.get(8).contains(en?"world":"уселенною"));
            assertTrue(august.get(8).contains(en?"Church":"Церкви"));
            assertNotEquals(june.get(8),august.get(8));
            assertEquals(lines(104,style,en).get(2),august.get(2));
            assertNotEquals(june.get(2),august.get(2));
            assertNotEquals(lines(509,style,en).get(2),lines(1206,style,en).get(2));
            assertNotEquals(lines(224,style,en).get(4),lines(525,style,en).get(4));
        }
    }

    @Test public void twentyFixedApostolicKeysHaveDatedHymns(){
        // The separate category of saints equal to the apostles is outside this list.
        int[] keys={104,116,425,430,508,611,619,629,630,809,825,926,1006,1009,1018,1023,1114,1116,1130,1227};
        for(CalendarStyle style:STYLES)for(boolean en:new boolean[]{false,true}){
            for(int key:keys){
                assertFalse(lines(key,style,en).isEmpty());
                assertTrue(CommonMenaion.notes(style.jdn(2027,key/100,key%100),style,en).isEmpty());
            }
            assertTrue(lines(809,style,en).get(2).contains(en?"Matthias":"Матфію"));
            assertTrue(lines(1116,style,en).get(2).contains(en?"Matthew":"Матфею"));
        }
    }

    @Test public void weekdayHymnsArePresentOnlyOnceOnTheirFixedDates(){
        for(CalendarStyle style:STYLES)for(boolean en:new boolean[]{false,true}){
            for(int key:new int[]{1108,1206}){
                HymnCycle.Pair pair=key==1108?HymnCycle.ANGELS:HymnCycle.NICHOLAS;
                int weekday=key==1108?0:3;
                int checked=0;
                for(int y=1900;y<2300;y++){
                    int j=style.jdn(y,key/100,key%100);
                    if(Math.floorMod(j,7)!=weekday)continue;
                    int troparia=0,kontakia=0;
                    for(ServiceTexts.Section section:ServiceTexts.forDay(j,style,en)){
                        troparia+=Collections.frequency(section.rows,en?pair.troparionEn:pair.troparionUk);
                        kontakia+=Collections.frequency(section.rows,en?pair.kontakionEn:pair.kontakionUk);
                    }
                    assertEquals(1,troparia);
                    assertEquals(1,kontakia);
                    checked++;
                }
                assertTrue(checked>50);
            }
        }
    }
}
