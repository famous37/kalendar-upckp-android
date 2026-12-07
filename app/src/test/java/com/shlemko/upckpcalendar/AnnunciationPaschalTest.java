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
