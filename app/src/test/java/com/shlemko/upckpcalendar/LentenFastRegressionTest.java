package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.FastDegree.*;
public class LentenFastRegressionTest {
    @Test public void specialDaysAcrossStyles(){
        int[] offsets={-8,-7,-6,-5,-4,-3,-2,-1};
        TypikonRules.FastDegree[] expected={ROE,FISH,STRICT,STRICT,STRICT,OIL,STRICT,HOLY_SATURDAY};
        int checked=0;
        for(CalendarStyle s:CalendarStyle.values())for(int y=2000;y<=2100;y++){
            for(int i=0;i<offsets.length;i++){
                int j=s.pascha(y)+offsets[i];
                LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,s);
                if(f.conflict()||f.key==325)continue;
                assertEquals(s+" "+y+" "+offsets[i],expected[i],TypikonRules.fastingDegree(j,s));
                checked++;
            }
        }
        assertTrue(checked>2000);
    }
}
