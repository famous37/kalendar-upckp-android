package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

/** Native renderer smoke coverage; synthetic strings test layout, never substitute for a live. */
@RunWith(AndroidJUnit4.class)
public final class CalendarPrintLivesTest {
    private static final Locale UK=Locale.forLanguageTag("uk-UA");
    private Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    private CalendarPrintPdf.Options options(int paper,CalendarStyle style,Locale lang){
        return new CalendarPrintPdf.Options(2027,2,CalendarPrintPdf.LIVES,paper,style,lang,true,true);
    }
    @Test public void fullLivesAlwaysUsePortraitBookPaper(){
        for(CalendarStyle style:CalendarStyle.values())for(Locale lang:new Locale[]{UK,Locale.ENGLISH}){
            CalendarPrintPdf.Options a5=options(CalendarPrintPdf.A5,style,lang);
            CalendarPrintPdf.Options a4=options(CalendarPrintPdf.A4,style,lang);
            assertArrayEquals(new int[]{420,595},a5.size());assertArrayEquals(new int[]{595,842},a4.size());
            assertFalse(a5.art);assertFalse(a4.art);
            for(int paper:new int[]{CalendarPrintPdf.A3,CalendarPrintPdf.TWO_UP,CalendarPrintPdf.A2,CalendarPrintPdf.A1}){
                try{options(paper,style,lang);fail("Invalid lives paper accepted");}
                catch(IllegalArgumentException expected){}
            }
        }
    }
    @Test public void missingOrInvalidLifeSourceCannotPublishPartialPdf()throws Exception{
        Context ctx=context();CalendarData data=CalendarData.load(ctx);
        CalendarPrintPdf.Options opts=options(CalendarPrintPdf.A5,CalendarStyle.JULIAN,UK);
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        try{CalendarPrintPdf.write(ctx,data,opts,output);fail("Missing full life provider accepted");}
        catch(IOException expected){assertEquals(0,output.size());}
        try{CalendarPrintPdf.write(ctx,data,opts,output,(date,record)->Collections.emptyList());fail("Empty date inventory accepted");}
        catch(IOException expected){assertEquals(0,output.size());}
        try{CalendarPrintPdf.write(ctx,data,opts,output,(date,record)->Collections.singletonList(Collections.singletonList("Лише заголовок")));fail("Incomplete life accepted");}
        catch(IOException expected){assertEquals(0,output.size());}
    }
    @Test public void monthlyBookReceivesEveryDayInOrderAndFlowsLongParagraphs()throws Exception{
        Context ctx=context();CalendarData data=CalendarData.load(ctx);
        for(int paper:new int[]{CalendarPrintPdf.A5,CalendarPrintPdf.A4}){
            Locale lang=paper==CalendarPrintPdf.A5?UK:Locale.ENGLISH;
            CalendarStyle style=paper==CalendarPrintPdf.A5?CalendarStyle.JULIAN:CalendarStyle.REVISED_JULIAN;
            CalendarPrintPdf.Options opts=options(paper,style,lang);
            List<Integer> visited=new ArrayList<>();
            String phrase=opts.en()?"A synthetic paragraph verifies the printed line and page flow. ":"Випробувальний абзац перевіряє правильність друкованих рядків і переходів між сторінками. ";
            StringBuilder longText=new StringBuilder();
            for(int i=0;i<150;i++)longText.append(phrase);
            String shortText=phrase.trim();
            File f=File.createTempFile("calendar-lives-test-",".pdf",ctx.getCacheDir());
            try{
                try(OutputStream out=new FileOutputStream(f)){
                    CalendarPrintPdf.write(ctx,data,opts,out,(date,record)->{
                        assertEquals(2027,date.civil[0]);assertEquals(2,date.civil[1]);
                        assertEquals(style,date.calendarStyle);assertEquals(lang,date.locale);
                        assertArrayEquals(style.date(date.jdn),date.old);
                        assertNotNull(record);visited.add(date.civil[2]);
                        // Force multiple splits on first two days; all other
                        // dates still exercise the selected month inventory.
                        String title=(opts.en()?"Synthetic layout fixture ":"Випробувальний заголовок ")+date.civil[2];
                        String text=date.civil[2]<=2?longText.toString().trim():shortText;
                        return Collections.singletonList(Arrays.asList(title,text,shortText));
                    });
                }
                assertEquals(28,visited.size());
                for(int d=1;d<=28;d++)assertEquals(d,visited.get(d-1).intValue());
                assertTrue(f.length()>1000);
                try(ParcelFileDescriptor input=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
                    PdfRenderer pdf=new PdfRenderer(input)){
                    assertTrue(pdf.getPageCount()>10);
                    int[] size=opts.size();
                    for(int idx:new int[]{0,1,2,Math.min(5,pdf.getPageCount()-1),pdf.getPageCount()-1}){
                        try(PdfRenderer.Page page=pdf.openPage(idx)){
                            assertEquals(size[0],page.getWidth());assertEquals(size[1],page.getHeight());
                            Bitmap bitmap=Bitmap.createBitmap(size[0]/2,size[1]/2,Bitmap.Config.ARGB_8888);
                            try{page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);}
                            finally{bitmap.recycle();}
                        }
                    }
                }
            }finally{f.delete();}
        }
    }
}
