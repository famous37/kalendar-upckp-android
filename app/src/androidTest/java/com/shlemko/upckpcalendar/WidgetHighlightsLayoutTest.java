package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RemoteViews;
import android.widget.TextView;
import org.junit.Test;
import static org.junit.Assert.*;
import androidx.test.platform.app.InstrumentationRegistry;

/** Run later on an authorized personal test APK, not a build requirement.
 * Apply actual RemoteViews at representative launcher sizes, both locales. */
public class WidgetHighlightsLayoutTest {
    @Test public void specializedLayoutsApplyAtAdvertisedSizes(){
        Context raw=InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            for(java.util.Locale locale:new java.util.Locale[]{new java.util.Locale("uk"),java.util.Locale.ENGLISH}){
                android.content.res.Configuration cfg=new android.content.res.Configuration(raw.getResources().getConfiguration());
                cfg.setLocale(locale);
                Context c=raw.createConfigurationContext(cfg);
                for(CalendarStyle style:CalendarStyle.values()){
                    ChurchDate day=new ChurchDate(style.pascha(2027)-2,style,locale);
                for(int[] bounds:new int[][]{{112,54},{130,72},{132,64},{210,120},{260,210},{340,120},{132,132},{180,132},{320,230}}){
                    for(int kind=1;kind<=7;kind++){
                        if(kind==6||kind==1&&bounds[0]<112)continue;
                        if(kind>=2&&kind<=4&&(bounds[1]<72||bounds[0]<130)||kind==5&&(bounds[1]<92||bounds[0]<100)||kind==7&&(bounds[0]<152||bounds[1]<92))continue;
                        RemoteViews views=kind==7?WidgetHighlights.thoughtForDate(c,6151,bounds[0],bounds[1],day):
                            WidgetHighlights.viewsForDate(c,6151,bounds[0],bounds[1],kind,day);
                        View root=views.apply(c,new FrameLayout(c));
                        float d=c.getResources().getDisplayMetrics().density;
                        int w=Math.round(bounds[0]*d),h=Math.round(bounds[1]*d);
                        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                        root.layout(0,0,w,h);
                        int body=kind==7?R.id.widget_thought_source:R.id.widget_highlight_body;
                        TextView text=root.findViewById(body);
                        assertNotNull(text);
                        assertTrue("kind "+kind+" bounds "+bounds[0]+"x"+bounds[1],text.getText().length()>0);
                        assertTrue(text.getVisibility()==View.VISIBLE);
                        assertTrue(text.getHeight()>0);
                        assertTrue(text.getLayout().getHeight()<=text.getHeight());
                        assertTrue(text.getTextSize()>0);
                        assertTrue(root.hasOnClickListeners());
                        assertTrue(root.getBackground()!=null);
                        if(kind==1&&text.getLayout().getLineCount()==1){
                            String displayed=text.getText().toString();Rect ink=new Rect();
                            text.getPaint().getTextBounds(displayed,0,displayed.length(),ink);
                            float x=text.getTotalPaddingLeft()+text.getLayout().getLineLeft(0)+(ink.left+ink.right)/2f;
                            float y=text.getBaseline()+(ink.top+ink.bottom)/2f;
                            String label=locale+" "+style+" Pascha "+bounds[0]+"×"+bounds[1]
                                +" text '"+displayed+"' at "+text.getTextSize()+"px";
                            assertTrue(label+" padding leaves the complete line visible",
                                text.getLayout().getHeight()+text.getPaddingTop()+text.getPaddingBottom()<=text.getHeight());
                            assertTrue(label+" visible ink is inside the body",
                                text.getBaseline()+ink.top>=0&&text.getBaseline()+ink.bottom<=text.getHeight());
                            assertEquals(label+" horizontal ink centroid",text.getWidth()/2f,x,Math.max(2.5f,d));
                            assertEquals(label+" vertical ink centroid",text.getHeight()/2f,y,Math.max(2.5f,d));
                        }
                        if(kind==5){
                            ImageView icon=root.findViewById(R.id.widget_highlight_icon);
                            assertNotNull(icon.getDrawable());
                            assertTrue(icon.getHeight()>0&&icon.getWidth()>0);
                            assertEquals(ImageView.ScaleType.FIT_CENTER,icon.getScaleType());
                        }
                    }
                }
                }
            }
        });
    }

    @Test public void provenanceAndQuotationRemainExplicit(){
        Context raw=InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            for(java.util.Locale locale:new java.util.Locale[]{new java.util.Locale("uk"),java.util.Locale.ENGLISH}){
                android.content.res.Configuration cfg=new android.content.res.Configuration(raw.getResources().getConfiguration());
                cfg.setLocale(locale);
                Context c=raw.createConfigurationContext(cfg);
                boolean en="en".equals(locale.getLanguage());
                ChurchDate gap=new ChurchDate(CalendarMath.gregorianToJdn(2030,1,16),CalendarStyle.JULIAN,locale);
                View gospel=WidgetHighlights.viewsForDate(c,6152,130,72,4,gap).apply(c,new FrameLayout(c));
                TextView title=gospel.findViewById(R.id.widget_highlight_title);
                assertTrue(title.getText().toString().startsWith(en?"Reference":"Довідка"));
                for(CalendarStyle style:CalendarStyle.values()){
                    for(int j:new int[]{style.pascha(2027),style.pascha(2027)+49,style.jdn(2027,12,25),
                            CalendarMath.gregorianToJdn(2028,2,29)}){
                        ChurchDate day=new ChurchDate(j,style,locale);
                        java.util.List<String> rawRows;
                        try{rawRows=Highlights.rows(c,CalendarData.load(c),new ChurchDate(j,style,java.util.Locale.ENGLISH),4);}
                        catch(Exception failure){throw new AssertionError(failure);}
                        String key=WidgetGospelQuote.firstKey(rawRows);
                        if(key.isEmpty())continue;
                        WidgetGospelQuote.Quote wanted=WidgetGospelQuote.forKey(c,key,en);assertNotNull(wanted);
                        for(int[] size:new int[][]{{130,72},{180,82},{320,230}}){
                            View view=WidgetHighlights.viewsForDate(c,6152,size[0],size[1],4,day).apply(c,new FrameLayout(c));
                            float scale=c.getResources().getDisplayMetrics().density;
                            int width=Math.round(scale*size[0]),height=Math.round(scale*size[1]);
                            view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));view.layout(0,0,width,height);
                            TextView quote=view.findViewById(R.id.widget_highlight_body),ref=view.findViewById(R.id.widget_highlight_footer);
                            assertEquals(wanted.reference,ref.getContentDescription().toString());
                            assertEquals(wanted.text+" · "+wanted.reference,quote.getContentDescription().toString());
                            assertFalse(quote.getText().toString().isEmpty());
                            assertTrue(quote.getLayout().getHeight()<=quote.getHeight());
                            assertEquals(wanted.reference,ref.getText().toString());
                            assertTrue(ref.getLayout().getHeight()<=ref.getHeight());
                            BibleQuoteWidgetRenderingTest.assertGrouped(view,quote,ref,scale);
                            assertTrue(view.hasOnClickListeners()&&view.isClickable());
                        }
                    }
                }

                ChurchDate noGospel=new ChurchDate(CalendarMath.gregorianToJdn(2027,2,3),CalendarStyle.GREGORIAN,locale);
                View missing=WidgetHighlights.viewsForDate(c,6152,180,82,4,noGospel).apply(c,new FrameLayout(c));
                TextView missingText=missing.findViewById(R.id.widget_highlight_body);
                assertEquals(en?"No separate Gospel reading is listed for this day.":
                    "На цей день окремого євангельського читання не зазначено.",
                    missingText.getContentDescription().toString());
                assertEquals(View.GONE,missing.findViewById(R.id.widget_highlight_footer).getVisibility());
                // Explicit per-widget palettes: no change to the launcher-wide
                // theme or an existing user's widget instance preferences.
                android.content.SharedPreferences prefs=WidgetStyle.prefs(c);
                final int paletteId=1923041868;String paletteKey="style_"+paletteId;
                boolean had=prefs.contains(paletteKey);int previous=prefs.getInt(paletteKey,0);
                try{
                    for(int theme=1;theme<=3;theme++){
                        prefs.edit().putInt(paletteKey,theme*10).commit();
                        ChurchDate real=new ChurchDate(CalendarStyle.JULIAN.pascha(2027),CalendarStyle.JULIAN,locale);
                        for(int[] b:new int[][]{{180,104},{360,260}}){
                            View bible=WidgetHighlights.bibleForDate(c,paletteId,b[0],b[1],real).apply(c,new FrameLayout(c));
                            View fathers=WidgetHighlights.thoughtForDate(c,paletteId,b[0],b[1],real).apply(c,new FrameLayout(c));
                            View gos=WidgetHighlights.viewsForDate(c,paletteId,b[0],b[1],4,real).apply(c,new FrameLayout(c));
                            int ink=android.graphics.Color.parseColor(ThemeTokens.ink(theme!=1));
                            assertEquals(ink,((TextView)bible.findViewById(R.id.widget_highlight_body)).getCurrentTextColor());
                            assertEquals(ink,((TextView)fathers.findViewById(R.id.widget_thought_excerpt)).getCurrentTextColor());
                            assertEquals(ink,((TextView)gos.findViewById(R.id.widget_highlight_body)).getCurrentTextColor());
                            assertNotNull(bible.getBackground());assertNotNull(fathers.getBackground());assertNotNull(gos.getBackground());
                        }
                    }
                }finally{
                    if(had)prefs.edit().putInt(paletteKey,previous).commit();else prefs.edit().remove(paletteKey).commit();
                }
                // Synthetic deterministic sample tests layout; never enters real corpus.
                String[] selected={en?"Mt5:1-12":"Мф5:1-12",en?"Test author":"Автор для перевірки",
                    en?"Test title of a cited work":"Назва цитованого твору",en?"vol. 1, p. 12":"т. 1, с. 12",
                    en?"A sample excerpt solely for the widget layout test.":"Зразок уривка лише для перевірки верстки віджета."};
                View quote=WidgetHighlights.thoughtForSelection(c,6153,320,230,gap,selected,false).apply(c,new FrameLayout(c));
                TextView source=quote.findViewById(R.id.widget_thought_source);
                TextView excerpt=quote.findViewById(R.id.widget_thought_excerpt);
                assertTrue(source.getText().toString().contains(selected[1]));
                assertTrue(source.getText().toString().contains(selected[3]));
                assertEquals(View.VISIBLE,excerpt.getVisibility());
                assertEquals(selected[4],excerpt.getText().toString());
            }
        });
    }
}
