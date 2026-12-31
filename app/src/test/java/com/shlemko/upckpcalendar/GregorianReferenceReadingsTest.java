package com.shlemko.upckpcalendar;

import org.json.JSONObject;
import org.junit.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class GregorianReferenceReadingsTest {
    private static int j(int y,int m,int d){return CalendarMath.gregorianToJdn(y,m,d);}
    private static JSONObject data()throws Exception{
        Path p=Paths.get("src/main/assets/lectionary_cycle.json");
        if(!Files.isRegularFile(p))p=Paths.get("app/src/main/assets/lectionary_cycle.json");
        return new JSONObject(new String(Files.readAllBytes(p),java.nio.charset.StandardCharsets.UTF_8));
    }
    private static String[] pair(JSONObject data,int y,int m,int d)throws Exception{
        return GregorianReferenceReadings.pair(data,GregorianReferenceReadings.base(j(y,m,d)));
    }
    /** ort.fi/kirkkokalenteri/20270104/, /20270111/, /20270116/, /20270117/. */
    @Test public void winterRecurrenceUsesKnownFinnishAnchors()throws Exception{
        JSONObject source=data();
        assertArrayEquals(new String[]{"1Pet 2:21-3:9","Mk 12:13-17"},pair(source,2027,1,4));
        assertArrayEquals(pair(source,2027,1,4),pair(source,2027,1,11));
        assertArrayEquals(new String[]{"2Tim 2:11-19","Lk 18:2-8"},pair(source,2027,1,16));
        assertArrayEquals(new String[]{"2Tim 3:10-15","Lk 18:10-14"},pair(source,2027,1,17));
    }
    /** ort.fi/kirkkokalenteri/20270915/, /20270916/, /20270917/,
     * /20270918/, /20270919/, /20270920/. */
    @Test public void longerMatthewSequenceAndIndependentLukeJump()throws Exception{
        JSONObject source=data();
        assertArrayEquals(new String[]{"Eph 5:25-33","Mt 23:29-39"},pair(source,2027,9,15));
        assertArrayEquals(new String[]{"Eph 5:33-6:9","Mt 24:13-28"},pair(source,2027,9,16));
        assertArrayEquals(new String[]{"Eph 6:18-24","Mt 24:27-33,42-51"},pair(source,2027,9,17));
        assertArrayEquals(new String[]{"Phil 1:1-7","Lk 3:19-22"},pair(source,2027,9,20));
        List<String[]> weekends=GregorianReferenceReadings.weekendReferences(j(2027,9,19));
        assertEquals("Mk 8:34-9:1",weekends.get(0)[3]);
        assertEquals("Mt 3:1-6",GregorianReferenceReadings.weekendReferences(j(2027,1,2)).get(0)[3]);
    }
    private static class Rows implements LiturgicalDetails.Sink {
        final List<String> rows=new ArrayList<>();
        public void heading(String s){rows.add(s);}public void add(String s){rows.add(s);}
        String all(){return String.join("\n",rows);}
        boolean gospel(boolean en){
            return rows.stream().anyMatch(s->s.matches(en?".*\\b(?:Jn|Mt|Mk|Lk) [0-9].*":".*(?:Ін\\.|Мф\\.|Мк\\.|Лк\\.) [0-9].*"));
        }
    }
    @Test public void actualGregorianPaschaAndAnnunciationAreSeparateReferences()throws Exception{
        JSONObject source=data();
        assertArrayEquals(new String[]{"Acts 1:1-8","Jn 1:1-17"},pair(source,2035,3,25));
        Rows rows=new Rows();
        GregorianReferenceReadings.collect(source,new ChurchDate(j(2035,3,25),CalendarStyle.GREGORIAN,Locale.ENGLISH),rows);
        assertTrue(rows.all().contains("Acts 1:1–8"));
        assertTrue(rows.all().contains("Lk 1:24–38"));
        assertTrue(rows.all().contains("requires an annual liturgical direction"));
        assertFalse(rows.all().contains("Slavonic"));
    }
    @Test public void completeFourteenYearBilingualReferenceCoverage()throws Exception{
        JSONObject source=data();
        int count=0,withoutGospel=0,ordinary=0,repeat=0;
        for(int day=j(2027,1,1);day<j(2041,1,1);day++){
            GregorianReferenceReadings.Base b=GregorianReferenceReadings.base(day);
            String[] pair=GregorianReferenceReadings.pair(source,b);
            if(b.cycle==GregorianReferenceReadings.Cycle.ORDINARY){
                ordinary++;
                if(b.repeated)repeat++;
                assertFalse("missing ordinary Apostle "+Arrays.toString(CalendarMath.fromJulianDayGregorian(day)),pair[0].isEmpty());
                assertFalse("missing ordinary Gospel "+Arrays.toString(CalendarMath.fromJulianDayGregorian(day)),pair[1].isEmpty());
            }
            for(Locale locale:new Locale[]{Locale.ENGLISH,Locale.forLanguageTag("uk-UA")}){
                boolean en=locale.getLanguage().equals("en");
                Rows rows=new Rows();
                GregorianReferenceReadings.collect(source,new ChurchDate(day,CalendarStyle.GREGORIAN,locale),rows);
                count++;
                assertTrue(rows.all().contains(GregorianReferenceReadings.label(en)));
                if(!rows.gospel(en)){
                    withoutGospel++;
                    int delta=LectionaryCycle.triodionDelta(day,CalendarStyle.GREGORIAN),weekday=Math.floorMod(day,7);
                    assertTrue("unexpected missing Gospel on "+Arrays.toString(CalendarMath.fromJulianDayGregorian(day))+" "+rows.all(),
                        delta==-53||delta==-51||delta>=-48&&delta<=-9&&weekday<5);
                }
            }
        }
        assertEquals(10228,count);
        System.out.println("Gregorian reference: "+count+" bilingual day records, "+ordinary+
            " complete ordinary pairs, "+repeat+" computed repetitions, "+withoutGospel+" aliturgical language-day records without Gospel");
    }
}
