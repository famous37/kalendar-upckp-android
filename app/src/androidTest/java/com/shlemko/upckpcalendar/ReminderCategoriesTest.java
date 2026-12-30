package com.shlemko.upckpcalendar;

import android.content.Context;
import android.os.Bundle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Collections;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Uses installed liturgical assets only, without reading private lists or opening a document picker. */
@RunWith(AndroidJUnit4.class)
public final class ReminderCategoriesTest {
    @Test public void churchDatesAndMemorialSaturdays()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        CalendarData data=CalendarData.load(app);
        int mask=ReminderIcs.MEMORIAL|ReminderIcs.PARISH;
        for(CalendarStyle style:CalendarStyle.values())for(Locale locale:new Locale[]{Locale.ENGLISH,Locale.forLanguageTag("uk-UA")}){
            Bundle result=ReminderExport.collect(app,data,2027,style,locale,480,1,mask,Collections.emptySet(),"12-25");
            int first=result.getInt("first");
            boolean[] privateDays=result.getBooleanArray("privateDays");
            String[] labels=result.getStringArray("labels");
            int memorials=0,parish=0;
            for(int i=0;i<labels.length;i++){
                if(labels[i].isEmpty())continue;
                if(privateDays[i]){
                    parish++;
                    assertEquals(style==CalendarStyle.JULIAN?CalendarMath.gregorianToJdn(2027,1,7):
                        CalendarMath.gregorianToJdn(2027,12,25),first+i);
                }else{
                    memorials++;
                    assertEquals(5,(first+i)%7);
                }
            }
            assertEquals(6,memorials);assertEquals(1,parish);
        }
    }
    @Test public void gospelReadingAndFallback()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        CalendarData data=CalendarData.load(app);
        ChurchDate reading=new ChurchDate(CalendarMath.gregorianToJdn(2027,1,1),CalendarStyle.JULIAN,Locale.ENGLISH);
        assertTrue(ReminderIcs.gospelLabel(Highlights.rows(app,data,reading,4),true).contains("Mk 9:33"));
        ChurchDate fallback=new ChurchDate(CalendarMath.gregorianToJdn(2027,3,15),CalendarStyle.JULIAN,Locale.ENGLISH);
        assertEquals("",ReminderIcs.gospelLabel(Highlights.rows(app,data,fallback,4),true));
    }
}
