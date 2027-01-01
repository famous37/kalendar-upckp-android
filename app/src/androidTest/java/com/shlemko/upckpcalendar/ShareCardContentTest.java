package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ShareCardContentTest {
    @Test public void personalTextRequiresAnActiveModeAndSource(){
        for(boolean en:new boolean[]{false,true}){
            Bundle data=new Bundle();
            data.putBoolean("en",en);
            data.putString("title","Public");
            List<String[]> none=Collections.emptyList();
            assertEquals("",ShareCard.message(data,0,"text","source","name",none));
            assertEquals("Public",data.getString("title"));
            assertFalse(data.containsKey("caption"));
            assertFalse(ShareCard.message(data,1,"text","  ","name",none).isEmpty());
            assertFalse(ShareCard.message(data,1,"","source","name",none).isEmpty());
            assertFalse(ShareCard.message(data,1,new String(new char[241]).replace('\0','a'),"source","",none).isEmpty());
            assertFalse(ShareCard.message(data,2,"text","source","",none).isEmpty());
            assertFalse(ShareCard.message(data,3,"text","source","name",none).isEmpty());
            assertEquals("",ShareCard.message(data,1,"text","source","name",none));
            assertEquals("— source",data.getString("caption"));
            assertFalse(data.getString("title").contains("name"));
            assertEquals("",ShareCard.message(data,2,"text","source","name",none));
            assertTrue(data.getString("title").contains("name"));
            assertFalse(data.getString("caption").contains("source"));
        }
    }

    @Test public void bothDailySourcesUseSelectedDayAndLanguageAndRenderWithoutTruncation()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        int jdn=CalendarMath.gregorianToJdn(2027,1,3);
        for(boolean en:new boolean[]{false,true})for(CalendarStyle style:CalendarStyle.values()){
            ChurchDate day=new ChurchDate(jdn,style,en?java.util.Locale.ENGLISH:java.util.Locale.forLanguageTag("uk"));
            BibleQuoteCycle.Quote scripture=BibleQuoteCycle.select(day.jdn,style,en);
            PatristicThought.Quote fathers=PatristicThought.forDate(app,day);
            assertNotNull(fathers);
            Bundle data=new Bundle();
            data.putString("date",day.weekday()+" · "+ChurchDate.full(day.civil,day.locale));
            data.putString("church",ChurchDate.full(day.old,day.locale));
            for(boolean patristic:new boolean[]{true,false}){
                assertTrue(ShareCard.dailyQuotation(app,day,patristic,data));
                assertEquals(patristic?fathers.text(en):scripture.text,data.getString("title"));
                assertEquals(patristic?fathers.citation(en):scripture.citation(en),data.getString("caption"));
                assertEquals(patristic&&fathers.shareAttribution!=null,data.containsKey("quoteCredit"));
                if(data.containsKey("quoteCredit"))assertTrue(fathers.shareText(en).contains(data.getString("quoteCredit")));
                data.putInt("size",style.ordinal());
                Bitmap b=ShareCard.render(app,data,false);
                try{
                    assertEquals(1080,b.getWidth());
                    assertEquals(new int[]{1080,1350,1920}[style.ordinal()],b.getHeight());
                    assertEquals(255,android.graphics.Color.alpha(b.getPixel(0,0)));
                }finally{b.recycle();}
            }
        }
    }

    @Test public void fullTroparionFitsEveryPngSize()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        int[][] dimensions={{1080,1080},{1080,1350},{1080,1920},{3840,2160}};
        int j=CalendarMath.gregorianToJdn(2027,7,15);
        for(boolean en:new boolean[]{false,true}){
            assertTrue(ShareCard.troparia(ServiceTexts.forDay(j,CalendarStyle.GREGORIAN,en),en).isEmpty());
            List<String[]> hymns=ShareCard.troparia(ServiceTexts.forDay(j,CalendarStyle.REVISED_JULIAN,en),en);
            assertFalse(hymns.isEmpty());
            int longest=0;
            for(int i=1;i<hymns.size();i++)if(hymns.get(i)[1].length()>hymns.get(longest)[1].length())longest=i;
            Bundle data=new Bundle();
            data.putBoolean("en",en);
            data.putString("brand",en?"ORTHODOX CHURCH CALENDAR":"ЦЕРКОВНИЙ КАЛЕНДАР");
            data.putString("date",en?"Thursday · 15 July 2027":"Четвер · 15 липня 2027");
            data.putString("church",en?"Revised Julian":"Новоюліянський");
            assertEquals("",ShareCard.message(data,3+longest,"","","",hymns));
            assertEquals(hymns.get(longest)[1],data.getString("title"));
            for(int i=0;i<dimensions.length;i++){
                data.putInt("size",i);
                Bitmap image=ShareCard.render(app,data,false);
                try{
                    assertEquals(dimensions[i][0],image.getWidth());
                    assertEquals(dimensions[i][1],image.getHeight());
                }finally{image.recycle();}
            }
        }
    }
}
