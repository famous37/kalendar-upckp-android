package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.FastDegree.*;

public class FinnishRulesTest {
    private static int j(int y,int m,int d){return CalendarMath.gregorianToJdn(y,m,d);}
    @Test public void sourceBacked2027FastingAndOrdinaryPaschalWeekdays(){
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,1,5)));
        assertEquals(FREE,FinnishRules.fastingDegree(j(2027,1,6)));
        assertEquals(SPECIAL,FinnishRules.fastingDegree(j(2027,1,27)));
        assertTrue(FinnishRules.fastingLabel(j(2027,1,27),true).contains("does not specify"));
        assertEquals(CHEESE,FinnishRules.fastingDegree(j(2027,2,3)));
        assertEquals(STRICT,FinnishRules.fastingDegree(j(2027,2,8)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,2,14)));
        assertEquals(ROE,FinnishRules.fastingDegree(j(2027,3,20)));
        assertEquals(FISH,FinnishRules.fastingDegree(j(2027,3,21)));
        assertEquals(STRICT,FinnishRules.fastingDegree(j(2027,3,24)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,3,25)));
        assertEquals(STRICT,FinnishRules.fastingDegree(j(2027,3,26)));
        assertEquals(HOLY_SATURDAY,FinnishRules.fastingDegree(j(2027,3,27)));
        assertEquals(FREE,FinnishRules.fastingDegree(j(2027,3,28)));
        assertEquals(FREE,FinnishRules.fastingDegree(j(2027,4,2)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,4,9)));
        assertEquals(FISH,FinnishRules.fastingDegree(j(2027,4,21)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,4,28)));
        assertEquals(FREE,FinnishRules.fastingDegree(j(2027,5,19)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,5,24)));
        assertEquals(STRICT,FinnishRules.fastingDegree(j(2027,5,26)));
        assertEquals(FISH,FinnishRules.fastingDegree(j(2027,6,24)));
        assertEquals(FISH,FinnishRules.fastingDegree(j(2027,6,28)));
        assertEquals(FREE,FinnishRules.fastingDegree(j(2027,6,29)));
        assertEquals(FISH,FinnishRules.fastingDegree(j(2027,8,6)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,8,29)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2027,9,14)));
        assertEquals(FISH,FinnishRules.fastingDegree(j(2027,11,21)));
        assertEquals(STRICT,FinnishRules.fastingDegree(j(2027,12,24)));
        assertEquals(FREE,FinnishRules.fastingDegree(j(2027,12,25)));
        assertTrue(FinnishRules.fastingLabel(j(2027,3,20),true).contains("fish roe"));
        assertFalse(FinnishRules.fastingLabel(j(2027,3,27),true).contains("wine"));
    }
    @Test public void anniversaryAndPaschaCollision(){
        assertEquals(OIL,FinnishRules.fastingDegree(j(2024,3,25)));
        assertTrue(FinnishRules.fastingLabel(j(2024,3,25),true).contains("not specified"));
        assertEquals(FISH,FinnishRules.fastingDegree(j(2026,3,25)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2023,12,24)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2024,12,24)));
        assertEquals(STRICT,FinnishRules.fastingDegree(j(2026,12,24)));
        assertEquals(SPECIAL,FinnishRules.fastingDegree(j(2030,12,24)));
        assertEquals(OIL,FinnishRules.fastingDegree(j(2032,3,25)));
        assertEquals(FREE,FinnishRules.fastingDegree(j(2035,3,25)));
    }
    @Test public void weddingFinnishLocalGuidanceWithoutUnwrittenBans(){
        assertFalse(FinnishRules.weddingReasons(j(2027,1,6),true).isEmpty());
        assertFalse(FinnishRules.weddingReasons(j(2027,2,8),true).isEmpty());
        assertFalse(FinnishRules.weddingReasons(j(2027,4,2),true).isEmpty());
        assertFalse(FinnishRules.weddingReasons(j(2027,8,14),true).isEmpty());
        assertFalse(FinnishRules.weddingReasons(j(2027,12,24),true).isEmpty());
        assertTrue(FinnishRules.weddingReasons(j(2027,5,26),true).isEmpty());
        assertTrue(FinnishRules.weddingReasons(j(2027,2,3),true).isEmpty());
        assertTrue(FinnishRules.weddingAdvisory(j(2027,12,15),true).contains("does not specify"));
        assertTrue(FinnishRules.weddingAdvisory(j(2027,6,1),true).contains("No prohibition identified"));
    }
    @Test public void seasonalServicesAndPsalter(){
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,1,5),true).contains("Basil"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,12,24),true).contains("Basil"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,12,25),true).contains("Chrysostom"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,2,3),true).contains("No Divine Liturgy"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,2,10),true).contains("Presanctified"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,2,13),true).contains("Chrysostom"));
        for(int d:new int[]{-42,-35,-28,-21,-14})
            assertTrue(FinnishRules.seasonalLiturgy(CalendarStyle.GREGORIAN.pascha(2027)+d,true).contains("Basil"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,3,8),true).contains("Presanctified"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,3,11),true).contains("Presanctified"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,3,25),true).contains("Basil"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,3,26),true).contains("No Divine Liturgy"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,3,27),true).contains("Basil"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2027,4,2),true).contains("Chrysostom"));
        assertTrue(FinnishRules.seasonalLiturgy(j(2035,3,25),true).contains("annual"));
        assertTrue(FinnishRules.psalter(j(2027,3,25),true).readings.isEmpty());
        assertArrayEquals(new int[]{17},FinnishRules.psalter(j(2027,3,27),true).readings.get(0).kathismas);
        assertTrue(FinnishRules.psalter(j(2027,4,2),true).readings.isEmpty());
        assertTrue(FinnishRules.psalter(j(2027,3,11),true).notes.get(0).contains("twice"));
        assertFalse(FinnishRules.psalter(j(2027,9,20),true).notes.isEmpty());
    }
}
