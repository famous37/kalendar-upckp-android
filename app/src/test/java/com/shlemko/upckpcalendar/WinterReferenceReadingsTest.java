package com.shlemko.upckpcalendar;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class WinterReferenceReadingsTest {
    @Test public void exactWindowAndKeys(){
        Set<String> found=new HashSet<>();
        int start=CalendarMath.gregorianToJdn(2027,1,1),end=CalendarMath.gregorianToJdn(2041,1,1);
        int old=0,revised=0,references=0;
        for(int j=start-366;j<end+366;j++)for(CalendarStyle style:CalendarStyle.values()){
            WinterReferenceReadings.Entry row=WinterReferenceReadings.at(j,style);
            if(row==null)continue;
            assertTrue(j>=start&&j<end);
            assertTrue(style!=CalendarStyle.GREGORIAN);
            assertEquals(style,row.style);
            assertTrue(found.add(style+"/"+row.date));
            assertEquals(0,LectionaryCycle.triodionDelta(j,style));
            assertFalse(LectionaryCycle.replacesOrdinaryLiturgy(j,style));
            assertTrue(row.refs.length==2||row.refs.length==4);
            assertTrue(row.label(true).contains("not a UOC-KP appointment"));
            assertTrue(row.label(false).contains("не уставне призначення УПЦ КП"));
            if(style==CalendarStyle.JULIAN)old++;else revised++;
            references+=row.refs.length;
        }
        assertEquals(47,found.size());assertEquals(18,old);assertEquals(29,revised);assertEquals(96,references);
    }
}
