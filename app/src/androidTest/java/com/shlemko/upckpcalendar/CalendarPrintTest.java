package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class CalendarPrintTest {
    private static final Locale UK=Locale.forLanguageTag("uk-UA");
    private Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    private void render(CalendarPrintPdf.Options o,int minPages,int maxPages)throws Exception{
        Context ctx=context();
        File f=File.createTempFile("calendar-print-test-",".pdf",ctx.getCacheDir());
        try{
            try(OutputStream out=new FileOutputStream(f)){CalendarPrintPdf.write(ctx,CalendarData.load(ctx),o,out);}
            assertTrue("Nonempty PDF",f.length()>1000);
            try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
                PdfRenderer pdf=new PdfRenderer(fd)){
                assertTrue(pdf.getPageCount()>=minPages&&pdf.getPageCount()<=maxPages);
                int[] size=o.size();
                for(int i=0;i<pdf.getPageCount();i++){
                    try(PdfRenderer.Page page=pdf.openPage(i)){
                        assertEquals(size[0],page.getWidth());assertEquals(size[1],page.getHeight());
                        android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(Math.max(1,size[0]/2),Math.max(1,size[1]/2),android.graphics.Bitmap.Config.ARGB_8888);
                        try{page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);}
                        finally{bitmap.recycle();}
                    }
                }
            }
        }finally{f.delete();}
    }
    @Test public void providerDocumentIsTheOnlyPrintDestination() {
        assertTrue(CalendarPrint.documentDestination(android.net.Uri.parse("content://documents/document/2027.pdf")));
        assertFalse(CalendarPrint.documentDestination(null));
        for (String other:new String[]{"file:///calendar.pdf","https://example.org/2027.pdf","content://","content://documents"})
            assertFalse(CalendarPrint.documentDestination(android.net.Uri.parse(other)));
    }
    @Test public void printMonthAndYearFormats()throws Exception{
        render(new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.WALL,CalendarPrintPdf.A3,CalendarStyle.JULIAN,UK,false,true),1,1);
        render(new CalendarPrintPdf.Options(2027,4,CalendarPrintPdf.WALL,CalendarPrintPdf.A3,CalendarStyle.JULIAN,UK,true,true),1,1);
        render(new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.FLIP,CalendarPrintPdf.A5,CalendarStyle.JULIAN,UK,true,true),14,14);
        render(new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A1,CalendarStyle.JULIAN,UK,true,true),1,1);
        render(new CalendarPrintPdf.Options(2027,1,CalendarPrintPdf.FLIP,CalendarPrintPdf.A5,CalendarStyle.JULIAN,UK,true,true),2,2);
        render(new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.FLIP,CalendarPrintPdf.TWO_UP,CalendarStyle.JULIAN,Locale.ENGLISH,false,false),7,7);
        render(new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A2,CalendarStyle.JULIAN,UK,false,true),1,1);
        render(new CalendarPrintPdf.Options(2028,2,CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A2,CalendarStyle.JULIAN,Locale.ENGLISH,false,false),1,1);
        render(new CalendarPrintPdf.Options(2028,2,CalendarPrintPdf.FULL,CalendarPrintPdf.A5,CalendarStyle.JULIAN,UK,false,false),2,100);
    }
    @Test public void selectedYearAndStyleResolveFromInternalDatabase()throws Exception{
        CalendarData data=CalendarData.load(context());
        for(int year:new int[]{2026,2027,2028,2100}){
            for(CalendarStyle style:CalendarStyle.values()){
                for(Locale language:new Locale[]{UK,Locale.ENGLISH}){
                    CalendarPrintPdf.Options o=new CalendarPrintPdf.Options(year,0,CalendarPrintPdf.FULL,CalendarPrintPdf.A5,style,language,false,true);
                    int total=0;
                    for(int m=1;m<=12;m++){
                        for(int d=1;d<=CalendarStyle.GREGORIAN.daysInMonth(year,m);d++){
                            CalendarPrintPdf.PrintDay p=CalendarPrintPdf.resolve(data,o,m,d);
                            int j=CalendarMath.gregorianToJdn(year,m,d);
                            assertEquals(j,p.date.jdn);
                            assertArrayEquals(new int[]{year,m,d},p.date.civil);
                            assertArrayEquals(style.date(j),p.date.old);
                            assertEquals(language,p.date.locale);
                            assertEquals(TypikonRules.fastingDegree(j,style),p.fast);
                            assertFalse(p.commemorations.isEmpty());
                            assertTrue(p.commemorations.containsAll(p.record.saints));
                            assertEquals(CommemorationUi.titles(p.date,p.date.record(data)),p.titles);
                            total++;
                        }
                    }
                    assertEquals(CalendarStyle.GREGORIAN.leap(year)?366:365,total);
                    int[] easter=CalendarMath.fromJulianDayGregorian(style.pascha(year));
                    CalendarPrintPdf.PrintDay p=CalendarPrintPdf.resolve(data,o,easter[1],easter[2]);
                    assertTrue(p.great);
                }
            }
        }
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsDayOutsideSelectedMonth()throws Exception{
        CalendarPrintPdf.Options o=new CalendarPrintPdf.Options(2028,2,CalendarPrintPdf.FULL,CalendarPrintPdf.A5,CalendarStyle.JULIAN,UK,false,true);
        CalendarPrintPdf.resolve(CalendarData.load(context()),o,3,1);
    }
    @Test public void renderOtherYearsAndStyles()throws Exception{
        render(new CalendarPrintPdf.Options(2026,0,CalendarPrintPdf.WALL,CalendarPrintPdf.A3,CalendarStyle.REVISED_JULIAN,UK,false,true),1,1);
        render(new CalendarPrintPdf.Options(2028,0,CalendarPrintPdf.FLIP,CalendarPrintPdf.A5,CalendarStyle.GREGORIAN,Locale.ENGLISH,false,false),14,14);
        render(new CalendarPrintPdf.Options(2100,2,CalendarPrintPdf.FULL,CalendarPrintPdf.A5,CalendarStyle.JULIAN,UK,false,true),3,100);
    }
    @Test public void printArtworkMatchesActualFeastDates(){
        for(int year:new int[]{2026,2027,2028,2100}){
            for(CalendarStyle style:CalendarStyle.values()){
                ChurchDate p=new ChurchDate(style.pascha(year),style,UK);
                assertEquals("pascha",PrintArtwork.movableSubject(p));
                assertEquals("ascension",PrintArtwork.movableSubject(new ChurchDate(p.jdn+39,style,UK)));
                assertEquals("pentecost",PrintArtwork.movableSubject(new ChurchDate(p.jdn+49,style,UK)));
                assertEquals("palm",PrintArtwork.movableSubject(new ChurchDate(p.jdn-7,style,UK)));
                for(int j:CalendarMath.fixedDatesInCivilYear(style,year,6,24)){
                    assertEquals("nativity_john_baptist",PrintArtwork.fixedSubject(new ChurchDate(j,style,UK)));
                }
                for(int j:CalendarMath.fixedDatesInCivilYear(style,year,12,25)){
                    assertEquals("nativity",PrintArtwork.fixedSubject(new ChurchDate(j,style,UK)));
                }
            }
        }
        assertTrue(PrintArtwork.priority("pascha")>PrintArtwork.priority("nativity"));
        assertTrue(PrintArtwork.priority("nativity")>PrintArtwork.priority("nicholas"));
        assertEquals(0,PrintArtwork.priority(null));
    }
    @Test public void everyMonthHasEligiblePrintSubjectInRepresentativeYears(){
        for(int year:new int[]{2024,2026,2027,2028,2030,2100}){
            for(CalendarStyle style:CalendarStyle.values()){
                for(int month=1;month<=12;month++){
                    boolean found=false;
                    for(int day=1;day<=CalendarStyle.GREGORIAN.daysInMonth(year,month);day++){
                        ChurchDate d=new ChurchDate(CalendarMath.gregorianToJdn(year,month,day),style,UK);
                        String fixed=PrintArtwork.fixedSubject(d),movable=PrintArtwork.movableSubject(d);
                        if(fixed!=null||movable!=null){
                            if(fixed!=null)assertFalse(PrintArtwork.title(fixed,false).isEmpty());
                            if(movable!=null)assertFalse(PrintArtwork.title(movable,true).isEmpty());
                            found=true;
                        }
                    }
                    assertTrue("Missing eligible subject: "+year+"/"+month+" "+style,found);
                }
            }
        }
    }
    @Test public void sharedLiturgicalSourceHasBothLanguages(){
        for(Locale locale:new Locale[]{UK,Locale.ENGLISH}){
            ChurchDate d=new ChurchDate(CalendarMath.gregorianToJdn(2027,1,7),CalendarStyle.JULIAN,locale);
            List<String> lines=new ArrayList<>();
            LiturgicalDetails.collect(context(),d,new LiturgicalDetails.Sink(){
                public void heading(String s){lines.add(s);}
                public void add(String s){lines.add(s);}
            });
            assertFalse(lines.isEmpty());
            assertTrue(lines.stream().anyMatch(s->s.contains(locale==UK?"Апостол":"Apostle")));
        }
        assertEquals(CalendarMath.gregorianToJdn(2027,5,2),CalendarStyle.JULIAN.pascha(2027));
        assertEquals(29,CalendarStyle.GREGORIAN.daysInMonth(2028,2));
    }
    @Test public void liturgicalEditionNeverUsesArtwork(){
        CalendarPrintPdf.Options o=new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.FULL,CalendarPrintPdf.A5,CalendarStyle.JULIAN,UK,true,true);
        assertFalse(o.art);
        assertArrayEquals(new int[]{420,595},o.size());
    }
    @Test public void posterFormatsMatchPaperSize(){
        assertArrayEquals(new int[]{1191,842},new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.WALL,CalendarPrintPdf.A3,CalendarStyle.JULIAN,UK,true,true).size());
        assertArrayEquals(new int[]{1684,1191},new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A2,CalendarStyle.JULIAN,UK,true,true).size());
        assertArrayEquals(new int[]{2384,1684},new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A1,CalendarStyle.JULIAN,UK,true,true).size());
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsSmallAnnualMenologion(){
        new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A3,CalendarStyle.JULIAN,UK,true,true);
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsSmallAnnualWall(){
        new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.WALL,CalendarPrintPdf.A4,CalendarStyle.JULIAN,UK,true,true);
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsTwoUpBook(){
        new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.FULL,CalendarPrintPdf.TWO_UP,CalendarStyle.JULIAN,UK,false,true);
    }
}
