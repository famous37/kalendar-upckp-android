package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;

public class BibleQuoteWidgetRenderingTest {
    @Test public void exactReferenceAndFullAccessibilityAtRealLauncherSizes(){
        Context raw=InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            for(java.util.Locale locale:new java.util.Locale[]{new java.util.Locale("uk"),java.util.Locale.ENGLISH}){
                android.content.res.Configuration cfg=new android.content.res.Configuration(raw.getResources().getConfiguration());
                cfg.setLocale(locale);
                Context c=raw.createConfigurationContext(cfg);
                boolean en="en".equals(locale.getLanguage());
                for(CalendarStyle style:CalendarStyle.values()){
                    for(int j:new int[]{style.pascha(2027)-2,style.pascha(2027),style.pascha(2027)+49,
                            style.jdn(2027,12,25),CalendarMath.gregorianToJdn(2028,2,29)}){
                        ChurchDate day=new ChurchDate(j,style,locale);
                        BibleQuoteCycle.Quote q=BibleQuoteCycle.select(j,style,en);
                        for(int[] bounds:new int[][]{{130,62},{152,104},{180,82},{210,142},{320,230},{340,120},{480,360}}){
                            RemoteViews views=WidgetHighlights.bibleForDate(c,6178,bounds[0],bounds[1],day);
                            View root=views.apply(c,new FrameLayout(c));
                            float d=c.getResources().getDisplayMetrics().density;
                            int w=Math.round(bounds[0]*d),h=Math.round(bounds[1]*d);
                            root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                            root.layout(0,0,w,h);
                            TextView body=root.findViewById(R.id.widget_highlight_body),ref=root.findViewById(R.id.widget_highlight_footer);
                            assertEquals(q.citation(en),ref.getText().toString());
                            assertTrue(ref.getVisibility()==View.VISIBLE&&ref.getLayout().getHeight()<=ref.getHeight());
                            String shown=body.getText().toString();
                            assertFalse(shown.isEmpty());
                            assertTrue(shown.equals(q.text)||shown.endsWith("…")&&q.text.startsWith(shown.substring(0,shown.length()-1)));
                            assertTrue(body.getLayout().getHeight()<=body.getHeight());
                            // TalkBack receives the complete quotation and its
                            // exact verse/excerpt label, not the edition notice.
                            // The latter is retained centrally in Sources.
                            String spoken=body.getContentDescription().toString();
                            assertEquals(q.text+" · "+q.citation(en),spoken);
                            assertEquals(q.citation(en),ref.getContentDescription().toString());
                            assertFalse(spoken.contains(q.edition));
                            assertFalse(spoken.contains("https://")||spoken.contains("http://"));
                            assertEquals(View.GONE,root.findViewById(R.id.widget_highlight_title).getVisibility());
                            assertGrouped(root,body,ref,d);
                            assertTrue(root.hasOnClickListeners());
                            assertTrue(root.isClickable());
                        }
                    }
                }
            }
        });
    }

    static void assertGrouped(View root,TextView quote,TextView source,float density){
        assertTrue(quote.getVisibility()==View.VISIBLE&&source.getVisibility()==View.VISIBLE);
        assertEquals("Adjacent quotation and source",Math.round(3*density),source.getTop()-quote.getBottom(),1);
        assertTrue("Source typography smaller than quote",source.getTextSize()<quote.getTextSize());
        assertFalse("Source is not bold",source.getTypeface().isBold());
        View title=root.findViewById(R.id.widget_highlight_title);
        int top=title!=null&&title.getVisibility()==View.VISIBLE?title.getTop():quote.getTop();
        assertEquals("Outer space is balanced, not between quote/source",
            top-root.getPaddingTop(),root.getHeight()-root.getPaddingBottom()-source.getBottom(),2);
    }

    @Test public void quoteWidgetRestoresStyleWithoutMovingOtherPanelState(){
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=WidgetStyle.prefs(c);
        // Disposable IDs and full cleanup; do not touch installed host instances.
        int old=1_923_041_801,next=1_923_041_802;
        String x="style_"+old,y="style_"+next,a=WidgetPanels.key(old),b=WidgetPanels.key(next);
        assumeMissing(p,x,y,a,b);
        try{
            p.edit().putInt(x,12).putBoolean(a,true).putBoolean(b,false).commit();
            new BibleQuoteWidget().onRestored(c,new int[]{old},new int[]{next});
            assertFalse(p.contains(x));assertEquals(12,p.getInt(y,0));
            assertTrue(p.getBoolean(a,false));assertFalse(p.getBoolean(b,true));
            new BibleQuoteWidget().onDeleted(c,new int[]{next});
            assertFalse(p.contains(y));assertTrue(p.contains(a));assertTrue(p.contains(b));
        }finally{p.edit().remove(x).remove(y).remove(a).remove(b).commit();}
    }
    private static void assumeMissing(SharedPreferences p,String... keys){
        for(String key:keys)org.junit.Assume.assumeFalse(p.contains(key));
    }
}
