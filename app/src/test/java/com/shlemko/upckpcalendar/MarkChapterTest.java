package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.MarkChapter.*;

public class MarkChapterTest {
    @Test public void windowsIncludeBothBoundaries() {
        int[][] cases={{130,-70,-51},{202,-70,-48},{224,-60,-26},{309,-43,-15},
            {325,-29,3},{423,-2,32},{508,13,42}};
        TypikonRules.MarkChapter[] expected={THREE_HIERARCHS,MEETING,FORERUNNER,
            FORTY_MARTYRS,ANNUNCIATION,GEORGE,JOHN};
        for(int i=0;i<cases.length;i++){
            int k=cases[i][0],lo=cases[i][1],hi=cases[i][2];
            for(int d=lo;d<=hi;d++)assertEquals(expected[i],TypikonRules.markChapter(k,d));
            assertNull(TypikonRules.markChapter(k,lo-1));
            assertNull(TypikonRules.markChapter(k,hi+1));
        }
    }
    @Test public void annunciationUsesChurchDateAndActualPascha(){
        CalendarStyle s=CalendarStyle.JULIAN;
        assertEquals(ANNUNCIATION,TypikonRules.markChapter(CalendarMath.gregorianToJdn(2026,4,7),s));
        assertEquals(ANNUNCIATION,TypikonRules.markChapter(CalendarMath.gregorianToJdn(2026,4,6),s));
        assertEquals(ANNUNCIATION,TypikonRules.markChapter(CalendarMath.gregorianToJdn(2026,4,8),s));
        assertNull(TypikonRules.markChapter(CalendarMath.gregorianToJdn(2026,4,9),s));
    }
    @Test public void westernPaschalionDoesNotClaimSlavonicMarkChapters(){
        for(int year=1900;year<=2200;year++)
            for(int key:new int[]{114,130,201,202,209,224,309,324,325,326,423,508,521,525})
                assertNull(TypikonRules.markChapter(CalendarStyle.GREGORIAN.jdn(year,key/100,key%100),CalendarStyle.GREGORIAN));
    }
    @Test public void namedCoincidencesAreNotBroadWindows(){
        for(int d=-180;d<=100;d++){
            assertEquals(d<=-70&&d%7==0?THEOPHANY_LEAVETAKING:null,TypikonRules.markChapter(114,d));
            assertEquals(d==39||d==42?CONSTANTINE_HELEN:null,TypikonRules.markChapter(521,d));
            assertEquals(d==42||d==47||d==48||d==49||d==50||d==55||d==56?THIRD_FINDING:null,
                    TypikonRules.markChapter(525,d));
        }
        assertNull(TypikonRules.markChapter(525,39));
        assertEquals(THIRD_FINDING,TypikonRules.markChapter(CalendarMath.gregorianToJdn(2026,6,7),CalendarStyle.JULIAN));
        assertNull(TypikonRules.markChapter(CalendarMath.gregorianToJdn(2026,6,7),CalendarStyle.REVISED_JULIAN));
    }
    // Source: Shimansky, Liturgics, section 4; Typikon Annunciation rubrics.
    @Test public void annunciationLiturgySourceMatrix(){
        for(int delta=-34;delta<=3;delta++){
            TypikonRules.AnnunciationLiturgy expected;
            switch(delta){
                case -28: case -21: case -14: expected=TypikonRules.AnnunciationLiturgy.BASIL;break;
                case -3: case -1: expected=TypikonRules.AnnunciationLiturgy.BASIL_VESPERS;break;
                case -34: case -33: case -32: case -31: case -30:
                case -27: case -26: case -25: case -24: case -23:
                case -20: case -19: case -18: case -17: case -16:
                case -13: case -12: case -11: case -10: case -9:
                case -6: case -5: case -4: case -2:
                    expected=TypikonRules.AnnunciationLiturgy.CHRYSOSTOM_VESPERS;break;
                default: expected=TypikonRules.AnnunciationLiturgy.CHRYSOSTOM;
            }
            assertEquals("Paschal offset "+delta,expected,TypikonRules.annunciationLiturgy(delta));
        }
        assertEquals(TypikonRules.AnnunciationLiturgy.CHRYSOSTOM_VESPERS,
            TypikonRules.annunciationLiturgy(CalendarMath.gregorianToJdn(2026,4,7),CalendarStyle.JULIAN));
        assertNull(TypikonRules.annunciationLiturgy(CalendarStyle.GREGORIAN.jdn(2026,3,25),CalendarStyle.GREGORIAN));
    }
    @Test public void ordinaryDateNotSpecial(){
        assertNull(TypikonRules.markChapter(101,-90));
        assertNull(TypikonRules.markChapter(325,-40));
        assertNull(TypikonRules.markChapter(423,40));
    }
}
