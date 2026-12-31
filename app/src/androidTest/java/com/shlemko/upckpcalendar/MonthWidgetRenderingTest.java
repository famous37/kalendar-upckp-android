package com.shlemko.upckpcalendar;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Actual RemoteViews inflation and measurement in a disposable test build.
 * Host/device execution is intentionally separate from the source-only audit. */
public class MonthWidgetRenderingTest {
    private final Instrumentation runner=InstrumentationRegistry.getInstrumentation();
    private final Context context=runner.getTargetContext();
    private static final int TEST_WIDGET=90821;

    @Test public void nativeGridFillsResizeAndKeepsDatesVisible(){
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("offlineAudit"))&&context.getPackageName().endsWith(".personaltest"));
        SharedPreferences app=CalendarPreferences.prefs(context),wp=WidgetStyle.prefs(context);
        String language=app.getString("language",null);
        String alt=WidgetPanels.key(TEST_WIDGET),styleKey="style_"+TEST_WIDGET;
        boolean hadAlt=wp.contains(alt),oldAlt=wp.getBoolean(alt,false),hadStyle=wp.contains(styleKey);
        int oldStyle=wp.getInt(styleKey,0);
        try{
            for(String lang:new String[]{"uk","en"})for(int theme:new int[]{1,2,3})for(boolean sunday:new boolean[]{false,true}){
                app.edit().putString("language",lang).commit();
                wp.edit().putBoolean(alt,sunday).putInt(styleKey,new WidgetStyle(theme,2).encode()).commit();
                for(float fontScale:new float[]{1f,1.3f,2f})for(int[] size:new int[][]{{160,140},{212,152},{260,210},{360,260},{460,180}}){
                    Configuration cfg=new Configuration(CalendarPreferences.localized(context).getResources().getConfiguration());
                    cfg.fontScale=fontScale;
                    Context c=CalendarPreferences.localized(context).createConfigurationContext(cfg);
                    runner.runOnMainSync(()->{
                        View root=MonthWidget.buildMonth(c,TEST_WIDGET,size[0],size[1]).apply(c,new FrameLayout(c));
                        float density=c.getResources().getDisplayMetrics().density;
                        int w=Math.round(size[0]*density),h=Math.round(size[1]*density);
                        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                                     View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                        root.layout(0,0,w,h);
                        assertEquals(w,root.getWidth());assertEquals(h,root.getHeight());
                        assertNotNull(root.getBackground());
                        ChurchDate today=CalendarPreferences.date(c,ChurchDate.today());
                        int count=0,selected=0;
                        for(int cell=0;cell<42;cell++){
                            String name="widget_month_date_"+String.format(java.util.Locale.ROOT,"%02d",cell);
                            int id=c.getResources().getIdentifier(name,"id",c.getPackageName());
                            TextView date=root.findViewById(id);
                            assertNotNull(name,date);
                            if(!date.isShown()&&date.getVisibility()!=View.VISIBLE)continue;
                            if(date.getVisibility()!=View.VISIBLE||date.getParent() instanceof View&&((View)date.getParent()).getVisibility()!=View.VISIBLE)continue;
                            String text=date.getText().toString();
                            assertTrue(text.matches("[0-9]{1,2}"));
                            assertTrue(date.getWidth()>0&&date.getHeight()>0);
                            Layout layout=date.getLayout();
                            assertNotNull(layout);
                            assertEquals(1,layout.getLineCount());
                            assertEquals(0,layout.getEllipsisCount(0));
                            assertTrue(layout.getHeight()<=date.getHeight());
                            assertNotNull(date.getContentDescription());
                            assertInkCentered(date,layout,density);
                            if(Integer.parseInt(text)==today.civil[2]){
                                assertNotNull(date.getBackground());selected++;
                            }
                            count++;
                        }
                        assertEquals(CalendarStyle.GREGORIAN.daysInMonth(today.civil[0],today.civil[1]),count);
                        assertEquals(1,selected);
                        TextView title=root.findViewById(R.id.widget_month_title);
                        TextView toggle=root.findViewById(R.id.widget_month_toggle);
                        assertFalse(title.getText().toString().isEmpty());
                        assertNotNull(toggle.getContentDescription());
                    });
                }
            }
        }finally{
            if(language==null)app.edit().remove("language").commit();else app.edit().putString("language",language).commit();
            SharedPreferences.Editor edit=wp.edit();
            if(hadAlt)edit.putBoolean(alt,oldAlt);else edit.remove(alt);
            if(hadStyle)edit.putInt(styleKey,oldStyle);else edit.remove(styleKey);
            edit.commit();
        }
    }
    /** Native layout center plus actual numeral ink; allow device rounding. */
    private static void assertInkCentered(TextView view,Layout layout,float density){
        Paint paint=new Paint(view.getPaint());
        CharSequence displayed=view.getText();
        if(displayed instanceof Spanned&&((Spanned)displayed).getSpans(0,displayed.length(),StyleSpan.class).length>0)
            paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
        String text=displayed.toString();Rect bounds=new Rect();
        paint.getTextBounds(text,0,text.length(),bounds);
        float inkX=view.getTotalPaddingLeft()+layout.getLineLeft(0)+(bounds.left+bounds.right)/2f;
        float inkY=view.getBaseline()+(bounds.top+bounds.bottom)/2f;
        float tolerance=Math.max(2.5f,density);
        assertEquals("horizontal center of "+text,view.getWidth()/2f,inkX,tolerance);
        assertEquals("vertical center of "+text,view.getHeight()/2f,inkY,tolerance);
    }
}
