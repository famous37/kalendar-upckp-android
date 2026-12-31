package com.shlemko.upckpcalendar;

import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.*;

public class CommemorationUiTest {
    @Test public void pairedMemorialUsesChurchYear(){
        for(CalendarStyle style:CalendarStyle.values()){
            // In the far-future Julian calendar, 14 November is in the next civil year.
            // The Lenten counterpart nevertheless belongs to the same church year.
            int fixed=style.jdn(9000,11,14);
            int moving=style.pascha(9000)-35;
            for(Locale locale:new Locale[]{Locale.forLanguageTag("uk-UA"),Locale.ENGLISH}){
                ChurchDate first=new ChurchDate(fixed,style,locale);
                if(style==CalendarStyle.JULIAN)assertEquals(9001,first.civil[0]);
                assertEquals(moving,CommemorationUi.counterpart(first));
                assertEquals(fixed,CommemorationUi.counterpart(new ChurchDate(moving,style,locale)));
            }
        }
    }
}
