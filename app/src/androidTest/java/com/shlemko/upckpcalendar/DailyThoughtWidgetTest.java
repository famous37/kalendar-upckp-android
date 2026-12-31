package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.*;

/** Native launcher layout: quote above its exact work attribution, with a
 * full accessible transcription even at the smallest advertised host size. */
public class DailyThoughtWidgetTest {
    @Test public void realQuotesKeepSourceAndAccessibleFullText(){
        Context raw=InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            for(Locale locale:new Locale[]{new Locale("uk"),Locale.ENGLISH}){
                Configuration cfg=new Configuration(raw.getResources().getConfiguration());cfg.setLocale(locale);
                Context c=raw.createConfigurationContext(cfg);boolean en="en".equals(locale.getLanguage());
                for(CalendarStyle style:CalendarStyle.values()){
                    int p=style.pascha(2027);
                    for(int j:new int[]{p-2,p,p+49,style.jdn(2027,3,25),style.jdn(2027,8,15)}){
                        ChurchDate d=new ChurchDate(j,style,locale);
                        PatristicThought.Quote q=PatristicThought.forDate(c,d);
                        assertNotNull(q);
                        assertFalse(q.citation(en).contains("http"));
                        for(int[] size:new int[][]{{152,92},{180,104},{180,132},{236,176},{320,230},{480,360}}){
                            View view=WidgetHighlights.thoughtForDate(c,6140,size[0],size[1],d).apply(c,new FrameLayout(c));
                            float scale=c.getResources().getDisplayMetrics().density;
                            int width=Math.round(scale*size[0]),height=Math.round(scale*size[1]);
                            view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
                            view.layout(0,0,width,height);
                            TextView quote=view.findViewById(R.id.widget_thought_excerpt),source=view.findViewById(R.id.widget_thought_source);
                            assertEquals(View.VISIBLE,quote.getVisibility());assertEquals(View.VISIBLE,source.getVisibility());
                            assertEquals(q.text(en),quote.getContentDescription().toString());
                            assertEquals(q.citation(en),source.getContentDescription().toString());
                            BibleQuoteWidgetRenderingTest.assertGrouped(view,quote,source,scale);
                            assertTrue(quote.getHeight()>=quote.getLayout().getHeight());
                            assertTrue(source.getHeight()>=source.getLayout().getHeight());
                            assertEquals(View.GONE,view.findViewById(R.id.widget_thought_toggle).getVisibility());
                            assertTrue(view.hasOnClickListeners());
                        }
                    }
                }
            }
        });
    }
}
