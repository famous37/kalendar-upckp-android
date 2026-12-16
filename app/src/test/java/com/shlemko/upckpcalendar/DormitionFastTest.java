package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.FastDegree.*;
public class DormitionFastTest {
    @Test public void ordinaryWeekAndTransfiguration(){
        TypikonRules.FastDegree[] expected={DRY,COOKED_NO_OIL,DRY,COOKED_NO_OIL,DRY,OIL,OIL};
        for(int w=0;w<7;w++){
            assertEquals(expected[w],TypikonRules.dormitionBaseline(802,w));
            assertEquals(FISH,TypikonRules.dormitionBaseline(806,w));
        }
    }
    @Test public void actualDatesInAllStyles(){
        for(CalendarStyle s:CalendarStyle.values())for(int y=2000;y<=2100;y++){
            int j=s.jdn(y,8,6);
            assertEquals(FISH,TypikonRules.fastingDegree(j,s));
        }
    }
}
