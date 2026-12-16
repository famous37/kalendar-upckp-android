package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class AnnunciationPaschalTest {
    @Test public void fourCasesAndBoundaries(){
        assertNull(AnnunciationPaschal.ofDelta(-4));
        assertNull(AnnunciationPaschal.ofDelta(1));
        for(int d=-3;d<=0;d++){
            AnnunciationPaschal a=AnnunciationPaschal.ofDelta(d);
            assertNotNull(a);
            assertEquals(d==-2,a.feastFirst());
            assertEquals(d==-2?12:0,a.passionGospels());
            assertEquals(d==-2?8:0,a.festalGospelBeforePassion());
            assertEquals(d==0?6:0,a.festalGospelAfterOde());
            assertEquals(5,a.readings(false).size());
            assertEquals(5,a.readings(true).size());
            assertTrue(a.readings(false).get(a.feastFirst()?1:2).contains("2:11–18"));
            assertTrue(a.readings(false).get(a.feastFirst()?3:4).contains("1:24–38"));
        }
    }
    @Test public void readingsAndFasting(){
        int[] eve={6,6,8,20},day={5,5,15,0};
        for(int d=-3;d<=0;d++){
            AnnunciationPaschal a=AnnunciationPaschal.ofDelta(d);
            assertEquals(eve[d+3],a.eveParoemias());
            assertEquals(day[d+3],a.liturgyParoemias());
        }
        assertTrue(AnnunciationPaschal.ofDelta(-2).food(false).contains("Сухоїдіння"));
        assertTrue(AnnunciationPaschal.ofDelta(-3).food(false).contains("без риби"));
        assertTrue(AnnunciationPaschal.ofDelta(0).food(false).contains("посту немає"));
    }
    @Test public void fullPassionAndRoyalHoursInBothLanguages(){
        AnnunciationPaschal friday=AnnunciationPaschal.ofDelta(-2);
        for(boolean en:new boolean[]{false,true}){
            java.util.List<String> matins=friday.matinsReadings(en);
            assertEquals(13,matins.size());
            assertTrue(matins.get(6).startsWith("7. "));
            assertTrue(matins.get(7).contains("1:39–49, 56"));
            assertTrue(matins.get(8).startsWith("8. "));
            assertTrue(matins.get(12).startsWith("12. "));
            assertTrue(friday.dayGospel(en).contains("27:55–61"));
            assertTrue(AnnunciationPaschal.ofDelta(-3).dayGospel(en).contains("26:40–27:2"));
            assertEquals(4,AnnunciationPaschal.ofDelta(-1).matinsReadings(en).size());
            assertEquals(1,AnnunciationPaschal.ofDelta(0).matinsReadings(en).size());
        }
        String[][] hours=LectionaryCycle.holyFridayHours();
        assertEquals(4,hours.length);
        for(String[] hour:hours)assertEquals(3,hour.length);
        assertEquals("Zech 11:10-13",hours[0][0]);
        assertEquals("Jer 11:18-23; 12:1-5,9-11,14-15",hours[3][0]);
    }
    @Test public void palmSundayMatinsTakesPrecedence(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int year=1;year<=9999;year++){
                int feast=s.jdn(year,3,25);
                if(!CalendarMath.supported(feast))continue;
                FixedLectionary.Entry ann=FixedLectionary.readings(feast,s).stream().filter(e->e.key==325).findFirst().get();
                assertEquals(feast==s.pascha(year)-7,LectionaryCycle.omitSaintMatins(ann,feast,s));
            }
        }
    }
    @Test public void historicalAndFutureDates(){
        int[] years={2061,2034,2029,2075};
        for(int i=0;i<years.length;i++){
            int j=CalendarMath.gregorianToJdn(years[i],4,7);
            AnnunciationPaschal a=AnnunciationPaschal.of(j,CalendarStyle.JULIAN);
            assertNotNull(a);
            assertEquals(i-3,a.delta);
            assertNull(AnnunciationPaschal.of(j-1,CalendarStyle.JULIAN));
            assertNull(AnnunciationPaschal.of(j+1,CalendarStyle.JULIAN));
            assertNull(AnnunciationPaschal.of(j,CalendarStyle.GREGORIAN));
        }
    }
}
