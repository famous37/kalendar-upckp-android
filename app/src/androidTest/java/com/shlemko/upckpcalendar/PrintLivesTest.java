package com.shlemko.upckpcalendar;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.*;
import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class PrintLivesTest {
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private static final Locale UK=Locale.forLanguageTag("uk-UA");
    private static CalendarPrintPdf.Options options(int month,CalendarStyle style,Locale locale){
        return new CalendarPrintPdf.Options(2027,month,CalendarPrintPdf.LIVES,CalendarPrintPdf.A5,style,locale,true,true);
    }
    @Test public void lifeEditionUsesExistingBookSizesOnly(){
        assertArrayEquals(new int[]{420,595},options(0,CalendarStyle.JULIAN,UK).size());
        assertFalse(options(0,CalendarStyle.JULIAN,UK).art);
        assertArrayEquals(new int[]{595,842},new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.LIVES,
            CalendarPrintPdf.A4,CalendarStyle.JULIAN,UK,false,true).size());
        for(int paper:new int[]{CalendarPrintPdf.A3,CalendarPrintPdf.A2,CalendarPrintPdf.A1,CalendarPrintPdf.TWO_UP}){
            try {
                new CalendarPrintPdf.Options(2027,0,CalendarPrintPdf.LIVES,paper,CalendarStyle.JULIAN,UK,false,true);
                fail("Non-book size accepted");
            }catch(IllegalArgumentException expected){}
        }
    }
    @Test public void completeEditionOrExplicitRefusalForBothLanguages()throws Exception{
        CalendarData data=CalendarData.load(context);
        assertTrue("Calendar link index must be complete",LifeLinks.completeIndex(context));
        boolean full=LifeBooks.index(context).length()==1691;
        for(Locale locale:new Locale[]{UK,Locale.ENGLISH}){
            CalendarPrintPdf.Options o=options(0,CalendarStyle.JULIAN,locale);
            // Civil 1 January 2027 (Julian 19 December 2026): the six
            // actual displayed lives are absent from the 42-life control
            // sample, but each must resolve in the full installed edition.
            ChurchDate first=new ChurchDate(CalendarMath.gregorianToJdn(2027,1,1),o.style,locale);
            Set<String> firstIds=LifeLinks.forPrintDay(context,data,first);
            assertEquals(new LinkedHashSet<>(Arrays.asList(
                "muchenyk-vonifatiy","prepodobnyy-illia-muromets-pecherskyy-v-blyzhnikh-pecherakh",
                "muchenyky-illia-prov-ta-arys-iehyptiany","muchenyk-poliievkt-i-sviashchennomuchenyk-tymofiy-dyiakon",
                "sviatyy-vonifatiy-mylostyvyy-iepyskop-ferentiyskyy","sviatytel-hryhoriy-iepyskop-omirytskyy")),firstIds);
            for(String id:firstIds){
                JSONArray article=LifeReader.local(context,id,o.en());
                if(full){assertNotNull(id,article);assertTrue(article.length()>1);}
                else if(LifeBooks.controlSample(context))assertNull(id,article);
            }
            if(!full){
                try{PrintLives.load(context,data,o);fail("Partial collection accepted");}
                catch(PrintLives.Incomplete expected){
                    assertTrue(expected.getMessage().contains(o.en()?"First gap:":"Перша прогалина:"));
                    if(LifeBooks.controlSample(context)){
                        assertTrue(expected.getMessage().contains(o.en()?"control sample (42 lives)":"тестову збірку (42 житія)"));
                        assertTrue(expected.getMessage().contains("1648"));
                        assertTrue(expected.getMessage().contains(o.en()?"Martyr Boniface":"Мч. Вонифатія (290)"));
                    }
                }
                continue;
            }
            PrintLives lives=PrintLives.load(context,data,o);
            int occurrences=0,paragraphs=0,days=0;
            Set<String> distinct=new HashSet<>();
            for(int m=1;m<=12;m++)for(int d=1;d<=CalendarStyle.GREGORIAN.daysInMonth(2027,m);d++){
                ChurchDate date=new ChurchDate(CalendarMath.gregorianToJdn(2027,m,d),o.style,o.locale);
                List<List<String>> articles=lives.articles(date,date.record(data));
                List<List<String>> expected=new ArrayList<>();
                Set<String> codes=new HashSet<>();
                for(String id:LifeLinks.forPrintDay(context,data,date)){
                    JSONArray index=LifeBooks.index(context).getJSONArray(id);
                    String identity=LifePeriods.identity(context,id,"#"+index.getString(0));
                    if(!codes.add(identity))continue;
                    JSONArray article=LifePeriods.correct(context,id,o.en(),LifeBooks.article(context,id,o.en()));
                    assertNotNull(article);
                    assertTrue(LifePeriods.valid(context,id));
                    List<String> text=new ArrayList<>();
                    text.add(article.getString(0)+" · "+LifePeriods.label(context,id,o.en()));
                    for(int p=1;p<article.length();p++)text.add(article.getString(p));
                    expected.add(text);
                }
                assertFalse(articles.isEmpty());
                assertEquals(expected,articles);
                occurrences+=articles.size();
                for(List<String> a:articles)paragraphs+=a.size()-1;
                distinct.addAll(codes);days++;
            }
            assertEquals(365,days);assertEquals(1930,occurrences);assertEquals(1676,distinct.size());
            assertEquals(11009,paragraphs);
        }
    }
    @Test public void cancelledPreflightIsNotConvertedToAPartialCollection()throws Exception{
        CalendarData data=CalendarData.load(context);
        // Avoid interrupting framework instrumentation threads other than this
        // current test; load itself checks the interruption before reading lives.
        Thread.currentThread().interrupt();
        try{PrintLives.load(context,data,options(1,CalendarStyle.JULIAN,UK));fail("Cancellation ignored");}
        catch(java.util.concurrent.CancellationException expected){}
        finally{Thread.interrupted();}
    }
}
