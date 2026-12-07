package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.AnnunciationLiturgy.*;
public class AnnunciationLiturgyTest {
    @Test public void allLentenSundaysAndPalmSunday(){
        for(int d=-42;d<=-14;d+=7)assertEquals(BASIL,TypikonRules.annunciationLiturgy(d));
        assertEquals(CHRYSOSTOM,TypikonRules.annunciationLiturgy(-7));
    }
    @Test public void holyWeekAndPascha(){
        for(int d=-6;d<=-4;d++)assertEquals(CHRYSOSTOM_VESPERS,TypikonRules.annunciationLiturgy(d));
        assertEquals(BASIL_VESPERS,TypikonRules.annunciationLiturgy(-3));
        assertEquals(CHRYSOSTOM_VESPERS,TypikonRules.annunciationLiturgy(-2));
        assertEquals(BASIL_VESPERS,TypikonRules.annunciationLiturgy(-1));
        for(int d=0;d<=6;d++)assertEquals(CHRYSOSTOM,TypikonRules.annunciationLiturgy(d));
    }
    @Test public void lentenWeekdaysAndSaturdays(){
        for(int d=-48;d<=-8;d++){
            int w=Math.floorMod(d,7);
            assertEquals(w==0?BASIL:w==6?CHRYSOSTOM:CHRYSOSTOM_VESPERS,
                TypikonRules.annunciationLiturgy(d));
        }
    }
    @Test public void actualCivilDatesAndStyles(){
        CalendarStyle s=CalendarStyle.JULIAN;
        assertEquals(CHRYSOSTOM_VESPERS,TypikonRules.annunciationLiturgy(CalendarMath.gregorianToJdn(2026,4,7),s));
        assertEquals(BASIL,TypikonRules.annunciationLiturgy(CalendarMath.gregorianToJdn(2024,4,7),s));
        assertNull(TypikonRules.annunciationLiturgy(CalendarMath.gregorianToJdn(2026,4,6),s));
        assertNull(TypikonRules.annunciationLiturgy(CalendarMath.gregorianToJdn(2026,3,25),CalendarStyle.GREGORIAN));
        assertNotNull(TypikonRules.annunciationLiturgy(CalendarMath.gregorianToJdn(2026,3,25),CalendarStyle.REVISED_JULIAN));
    }
}
