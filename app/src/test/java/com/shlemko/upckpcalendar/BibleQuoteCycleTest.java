package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.HashSet;
import static org.junit.Assert.*;

public class BibleQuoteCycleTest {
    @Test public void allSourceEntriesAreUniqueAndFullyAttributed(){
        assertEquals(496,BibleQuoteTexts.ROWS.length);
        assertEquals(366,BibleQuoteTexts.ORDINARY_COUNT);
        assertEquals(110,BibleQuoteTexts.PASCHAL.length);
        assertEquals(20,BibleQuoteTexts.FIXED.length);
        HashSet<String> ids=new HashSet<>(),uk=new HashSet<>(),en=new HashSet<>();
        int excerpts=0,ot=0;
        for(String[] row:BibleQuoteTexts.ROWS){
            assertEquals(8,row.length);
            assertTrue(ids.add(row[0]));assertTrue(uk.add(row[3]));assertTrue(en.add(row[4]));
            for(String s:row)assertFalse(s.isEmpty());
            assertTrue(row[1].matches(".+ \\d+:\\d+(?:–\\d+)?"));
            assertTrue(row[2].matches(".+ \\d+:\\d+(?:–\\d+)?"));
            if(row[6].equals("ot"))ot++;
            if(row[7].equals("excerpt"))excerpts++;
        }
        assertEquals(118,ot);assertEquals(7,excerpts);
    }
    @Test public void sharingKeepsExactTextAndVerseButNoTechnicalMetadata(){
        for(String[] row:BibleQuoteTexts.ROWS)for(boolean en:new boolean[]{false,true}){
            BibleQuoteCycle.Quote q=new BibleQuoteCycle.Quote(row,en);
            assertEquals(q.text+"\n\n"+q.citation(en),q.shareText(en));
            assertFalse(q.shareText(en).contains(q.edition));
            assertFalse(q.shareText(en).contains("http://"));
            assertFalse(q.shareText(en).contains("https://"));
        }
    }
    @Test public void everyDateEveryStyleHasSameBilingualIdentityAndNoRepeat(){
        int count=0;
        for(CalendarStyle s:CalendarStyle.values()){
            String previous="";
            for(int y=2027;y<=2040;y++){
                int first=CalendarMath.gregorianToJdn(y,1,1),last=CalendarMath.gregorianToJdn(y+1,1,1);
                HashSet<String> year=new HashSet<>();
                for(int j=first;j<last;j++){
                    BibleQuoteCycle.Quote a=BibleQuoteCycle.select(j,s,false),b=BibleQuoteCycle.select(j,s,true);
                    assertEquals(a.id,b.id);
                    assertFalse(a.text.isEmpty());assertFalse(b.text.isEmpty());
                    assertFalse(a.theme.isEmpty());assertFalse(b.theme.isEmpty());
                    assertEquals(a.excerpt,b.excerpt);
                    assertNotEquals(previous,a.id);
                    assertTrue("Repeated "+s+" "+y+" "+a.id,year.add(a.id));previous=a.id;
                    count+=2;
                }
            }
        }
        assertEquals(30684,count);
    }
    @Test public void principalFeastsAndDocumentedCollisionChooseRelevantExactQuotes(){
        for(CalendarStyle s:CalendarStyle.values()){
            int p=s.pascha(2027);
            assertEquals("Mt28:6",BibleQuoteCycle.select(p,s,true).id);
            assertEquals("Jn12:13",BibleQuoteCycle.select(p-7,s,true).id);
            assertEquals("Lk23:34",BibleQuoteCycle.select(p-2,s,true).id);
            assertTrue(BibleQuoteCycle.select(p-2,s,false).excerpt);
            assertEquals("Acts1:9",BibleQuoteCycle.select(p+39,s,true).id);
            assertEquals("Acts2:4",BibleQuoteCycle.select(p+49,s,true).id);
            assertEquals("Lk2:11",BibleQuoteCycle.select(s.jdn(2027,12,25),s,true).id);
            assertEquals("Mt3:17",BibleQuoteCycle.select(s.jdn(2027,1,6),s,true).id);
            assertEquals("Mt17:5",BibleQuoteCycle.select(s.jdn(2027,8,6),s,true).id);
        }
        // Actual Gregorian 2027 Annunciation is Holy Thursday; actual
        // Julian 2026 Annunciation is Holy Tuesday.
        assertEquals("Lk1:38",BibleQuoteCycle.select(CalendarMath.gregorianToJdn(2027,3,25),CalendarStyle.GREGORIAN,true).id);
        assertEquals("Lk1:38",BibleQuoteCycle.select(CalendarMath.gregorianToJdn(2026,4,7),CalendarStyle.JULIAN,true).id);
        for(CalendarStyle s:CalendarStyle.values()){
            int leap=CalendarMath.gregorianToJdn(2028,2,29);
            assertFalse(BibleQuoteCycle.select(leap,s,true).text.isEmpty());
            assertNotEquals(BibleQuoteCycle.select(leap-1,s,true).id,BibleQuoteCycle.select(leap,s,true).id);
            int a=s.jdn(2027,7,12),b=s.jdn(2028,7,12);
            assertNotEquals(BibleQuoteCycle.select(a,s,true).id,BibleQuoteCycle.select(b,s,true).id);
            assertEquals(BibleQuoteCycle.select(a,s,true).theme,BibleQuoteCycle.select(b,s,true).theme);
        }
    }
}
