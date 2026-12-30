package com.shlemko.upckpcalendar;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/** Witnesses and variant choices are recorded in audit/APOSTLE_HYMNS.md. */
public class ApostleHymnsTest {
    private static final int[][] TONES={
        {425,3,2},{430,3,2},{619,1,2},{630,4,2},{1006,2,4},
        {1009,3,2},{1018,5,2},{1114,3,8},{1116,3,4}
    };

    @Test public void datedPropersReplaceOnlyTheirOwnCommons(){
        for(int[] row:TONES){
            int key=row[0];
            FixedLectionary.Entry reading=null;
            for(FixedLectionary.Entry e:FixedLectionary.ENTRIES)if(e.key==key)reading=e;
            assertNotNull(reading);
            for(CalendarStyle style:CalendarStyle.values()){
                for(int y:new int[]{1900,2024,2026,2027,2100,2800}){
                    int j=style.jdn(y,key/100,key%100);
                    for(boolean en:new boolean[]{false,true}){
                        List<String> lines=MenaionHymns.notes(j,style,en);
                        assertTrue(CommonMenaion.notes(j,style,en).isEmpty());
                        if(style==CalendarStyle.GREGORIAN){
                            assertTrue(lines.isEmpty());
                            continue;
                        }
                        assertEquals(5,lines.size());
                        assertEquals(reading.title(en),lines.get(0));
                        assertEquals((en?"Troparion · tone ":"Тропар · глас ")+row[1],lines.get(1));
                        assertEquals((en?"Kontakion · tone ":"Кондак · глас ")+row[2],lines.get(3));
                        for(int i:new int[]{2,4}){
                            assertFalse(lines.get(i).contains("{"));
                            assertEquals(!en,lines.get(i).matches(".*[А-Яа-яІіЇїЄєҐґ].*"));
                        }
                    }
                }
            }
        }
    }

    @Test public void oneProperSectionInSharedServiceReader(){
        for(int[] row:TONES)for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            int j=style.jdn(2027,row[0]/100,row[0]%100);
            for(boolean en:new boolean[]{false,true}){
                int count=0;
                for(ServiceTexts.Section section:ServiceTexts.forDay(j,style,en)){
                    assertNotEquals(en?"Common Menaion":"Загальна Мінея",section.title);
                    if(section.title.equals(en?"Menaion · proper hymns":"Мінея · окремі піснеспіви")){
                        assertEquals(MenaionHymns.notes(j,style,en),section.rows);
                        count++;
                    }
                }
                assertEquals(1,count);
            }
        }
    }

    @Test public void distinctCommemorationsAndReadings(){
        for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(boolean en:new boolean[]{false,true}){
                List<String> peter=MenaionHymns.notes(style.jdn(2027,6,29),style,en);
                List<String> twelve=MenaionHymns.notes(style.jdn(2027,6,30),style,en);
                assertEquals(peter.get(2),twelve.get(2));
                assertNotEquals(peter.get(4),twelve.get(4));
                // Further dated offices now replace the remaining apostolic templates.
                assertTrue(CommonMenaion.notes(style.jdn(2027,6,11),style,en).isEmpty());
                assertTrue(CommonMenaion.notes(style.jdn(2027,10,23),style,en).isEmpty());
                List<String> james=MenaionHymns.notes(style.jdn(2027,10,23),style,en);
                assertTrue(james.get(4).contains(en?"Jerusalem":"єрусалимлян"));
                for(int key:new int[]{430,1009}){
                    List<String> other=MenaionHymns.notes(style.jdn(2027,key/100,key%100),style,en);
                    assertNotEquals(james.get(2),other.get(2));
                    assertNotEquals(james.get(4),other.get(4));
                }
                int mark=style.jdn(2027,4,25);
                assertTrue(MenaionHymns.notes(mark,style,en).get(2).contains(en?"Alexandria":"Александрії"));
                assertFalse(MenaionHymns.notes(mark+1,style,en).contains(en?"Apostle and Evangelist Mark":"Апостол і євангеліст Марко"));
            }
        }
    }
}
