package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.FastDegree.*;
public class LentenCollisionTest {
    @Test public void annunciationAndExplicitConflicts(){
        int checked=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN})for(int y=1900;y<=2200;y++){
            int j=s.jdn(y,3,25);
            LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,s);
            if(f.conflict()){assertEquals(SPECIAL,TypikonRules.fastingDegree(j,s));checked++;}
            else if(f.lent){
                assertEquals(f.delta>=-6?SPECIAL:FISH,TypikonRules.fastingDegree(j,s));
                checked++;
            }
        }
        assertTrue(checked>400);
    }
}
