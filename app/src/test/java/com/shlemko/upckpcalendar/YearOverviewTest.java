package com.shlemko.upckpcalendar;

import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.*;

public class YearOverviewTest {
    @Test public void usesMovableAndLocalMemorialsAndExplicitFreePeriods(){
        for(CalendarStyle style:CalendarStyle.values())for(boolean en:new boolean[]{true,false}){
            int total=0,free=0;
            int start=CalendarMath.gregorianToJdn(2027,1,1),end=CalendarMath.gregorianToJdn(2028,1,1);
            for(int j=start;j<end;j++){
                ChurchDate day=new ChurchDate(j,style,en?Locale.ENGLISH:Locale.forLanguageTag("uk"));
                YearOverview.Marks mark=new YearOverview.Marks(day,Menologion2019.memorials(j,style,en));
                if(!mark.memorial.isEmpty()){
                    assertEquals(5,j%7);
                    assertTrue(mark.memorial.toLowerCase(Locale.ROOT).contains(en?"memorial saturday":"поминальна субота"));
                    total++;
                }
                if(mark.free)free++;
                if(j==style.pascha(2027)-8||j==style.pascha(2027)-1)assertTrue(mark.memorial.isEmpty());
                if(j==style.pascha(2027))assertTrue(mark.free);
                if(j==style.jdn(2027,1,6))assertFalse(mark.free);
            }
            assertEquals(6,total);
            assertEquals(32,free);
        }
    }
}
