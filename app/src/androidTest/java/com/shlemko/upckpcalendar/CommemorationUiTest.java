package com.shlemko.upckpcalendar;
import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;

public class CommemorationUiTest {
    @Test public void pairedCommemorationsRespectAllCalendarStylesAndLanguages(){
        int[][] pairs={{217,-43},{1114,-35},{330,-21},{401,-14}};
        for(CalendarStyle style:CalendarStyle.values())for(Locale locale:new Locale[]{Locale.ENGLISH,Locale.forLanguageTag("uk-UA")})
            for(int year=2024;year<=2035;year++)for(int[] pair:pairs){
                ChurchDate moving=new ChurchDate(style.pascha(year)+pair[1],style,locale);
                ChurchDate fixed=new ChurchDate(style.jdn(year,pair[0]/100,pair[0]%100),style,locale);
                assertTrue(CommemorationUi.pairedFixed(fixed));
                assertFalse(CommemorationUi.fixedSaint(fixed).isEmpty());
                if(moving.jdn==fixed.jdn){assertEquals(0,CommemorationUi.counterpart(moving));continue;}
                assertEquals(fixed.jdn,CommemorationUi.counterpart(moving));
                // A fixed feast may coincide with another paired Lenten commemoration.
                boolean otherMoving=false;
                for(int[] p:pairs)if(fixed.jdn-style.pascha(year)==p[1])otherMoving=true;
                if(!otherMoving)assertEquals(moving.jdn,CommemorationUi.counterpart(fixed));
                assertTrue(CommemorationUi.qualifiedMoving(moving).contains(CommemorationUi.movingTitle(moving)));
            }
    }
    @Test public void lentenSundayLabelsAreDistinct(){
        CalendarStyle style=CalendarStyle.JULIAN;
        Locale uk=Locale.forLanguageTag("uk-UA");
        for(int week=1;week<=5;week++){
            ChurchDate d=new ChurchDate(style.pascha(2027)-49+week*7,style,uk);
            assertEquals("Неділя "+week+"-та Великого посту",CommemorationUi.movingCategory(d));
        }
        ChurchDate mary=new ChurchDate(CalendarMath.gregorianToJdn(2027,4,18),style,uk);
        assertEquals(CalendarMath.gregorianToJdn(2027,4,14),CommemorationUi.counterpart(mary));
    }
}
