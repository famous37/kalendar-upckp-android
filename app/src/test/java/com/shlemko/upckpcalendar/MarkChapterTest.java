package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.MarkChapter.*;

public class MarkChapterTest {
    @Test public void windowsIncludeBothBoundaries() {
        int[][] cases={{130,-70,-51},{202,-70,-48},{224,-56,-28},{309,-43,-15},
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
            for(int key:new int[]{130,201,202,209,224,309,324,325,326,423,508})
                assertNull(TypikonRules.markChapter(CalendarStyle.GREGORIAN.jdn(year,key/100,key%100),CalendarStyle.GREGORIAN));
    }
    @Test public void ordinaryDateNotSpecial(){
        assertNull(TypikonRules.markChapter(101,-90));
        assertNull(TypikonRules.markChapter(325,-40));
        assertNull(TypikonRules.markChapter(423,40));
    }
}
