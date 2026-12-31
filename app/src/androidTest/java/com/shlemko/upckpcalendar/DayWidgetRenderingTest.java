package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class DayWidgetRenderingTest {
    @Test public void actualRemoteViewsUseRealWidgetGeometry(){
        android.app.Instrumentation instrumentation=InstrumentationRegistry.getInstrumentation();
        Context base=instrumentation.getTargetContext();
        instrumentation.runOnMainSync(()->{
            int[][] sizes={{130,62},{180,82},{260,120},{320,210},{130,210},{320,62}};
            int[] dates={CalendarMath.gregorianToJdn(2027,1,7),CalendarMath.gregorianToJdn(2027,4,25),
                CalendarMath.gregorianToJdn(2027,8,19)};
            for(float fontScale:new float[]{1f,1.3f,1.5f,2f}){
                Configuration config=new Configuration(base.getResources().getConfiguration());
                config.fontScale=fontScale;
                Context context=base.createConfigurationContext(config);
                float density=context.getResources().getDisplayMetrics().density;
                for(Locale locale:new Locale[]{Locale.ENGLISH,Locale.forLanguageTag("uk-UA")})
                    for(int j:dates)for(int[] size:sizes){
                        ChurchDate day=new ChurchDate(j,CalendarStyle.JULIAN,locale);
                        FrameLayout parent=new FrameLayout(context);
                        View card=CalendarWidget.dayViewsFor(context,197311,size[0],size[1],day).apply(context,parent);
                        int w=Math.round(size[0]*density),h=Math.round(size[1]*density);
                        card.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                        card.layout(0,0,w,h);
                        TextView date=card.findViewById(R.id.widget_date),body=card.findViewById(R.id.widget_saints);
                        assertNotNull(date.getContentDescription());
                        assertFalse(date.getText().toString().isEmpty());
                        assertVisibleTextFits(date);
                        if(body.getVisibility()==View.VISIBLE){
                            assertFalse(body.getText().toString().isEmpty());
                            assertVisibleTextFits(body);
                        }
                        if(size[0]==320&&size[1]==210&&fontScale==1){
                            assertEquals(View.VISIBLE,body.getVisibility());
                            assertEquals(w-card.getPaddingLeft()-card.getPaddingRight(),body.getWidth());
                        }
                    }
            }
        });
    }
    private static void assertVisibleTextFits(TextView text){
        assertNotNull(text.getLayout());
        assertTrue(text.getLayout().getHeight()<=text.getHeight());
        for(int i=0;i<text.getLayout().getLineCount();i++)assertEquals(0,text.getLayout().getEllipsisCount(i));
    }
}
