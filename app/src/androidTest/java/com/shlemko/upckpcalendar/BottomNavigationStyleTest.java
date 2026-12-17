package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;

@RunWith(AndroidJUnit4.class)
public class BottomNavigationStyleTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private static final int[] LABELS={R.string.day_tab,R.string.month_tab,R.string.search_tab,R.string.favorites_tab};
    private static final MainActivity.Screen[] SCREENS={MainActivity.Screen.DAY,MainActivity.Screen.MONTH,MainActivity.Screen.SEARCH,MainActivity.Screen.FAVORITES};

    private static void verify(MainActivity a,int count,int selected){
        LinearLayout bottom=a.getWindow().getDecorView().findViewWithTag("calendar_bottom");
        assertNotNull(bottom);
        assertEquals(LinearLayout.HORIZONTAL,bottom.getOrientation());
        assertEquals(count,bottom.getChildCount());
        for(int i=0;i<count;i++){
            ViewGroup tab=(ViewGroup)bottom.getChildAt(i);
            assertEquals("Exactly one visible glyph",1,tab.getChildCount());
            assertTrue(tab.getChildAt(0) instanceof ImageView);
            assertNotNull(tab.getContentDescription());
            assertTrue(tab.getWidth()>=a.ui.dp(48));
            assertTrue(tab.getHeight()>=a.ui.dp(48));
            if(count==4){
                assertEquals(a.getString(LABELS[i]),tab.getContentDescription());
                assertEquals(i==selected,tab.isSelected());
                assertTrue(tab.isClickable());
            }
        }
    }
    @Test public void iconOnlyTabsRemainUsableInBothLanguages() {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String old=CalendarPreferences.prefs(ctx).getString("language","uk");
        try{
            for(String lang:new String[]{"uk","en"}){
                rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.prefs.edit().putString("language",lang).commit();});
                rule.getScenario().recreate();
                for(int i=0;i<4;i++){
                    final int index=i;
                    String[] name={""};
                    rule.getScenario().onActivity(a->name[0]=a.getString(LABELS[index]));
                    onView(withContentDescription(name[0])).perform(click());
                    InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                    rule.getScenario().onActivity(a->{assertEquals(SCREENS[index],a.screen);verify(a,4,index);});
                }
                rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.openArticle();});
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                rule.getScenario().onActivity(a->verify(a,3,1));
            }
        }finally{
            rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.prefs.edit().putString("language",old).commit();});
            rule.getScenario().recreate();
        }
    }
    @Test public void dayScrollsUnderTranslucentPanelsWithoutLosingTopInset() throws Exception{
        rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.selectDay(CalendarMath.gregorianToJdn(2027,1,7));});
        android.os.SystemClock.sleep(300);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        rule.getScenario().onActivity(a->{
            DayList day=a.getWindow().getDecorView().findViewWithTag("day_list");
            View top=a.getWindow().getDecorView().findViewWithTag("calendar_top");
            View bottom=a.getWindow().getDecorView().findViewWithTag("calendar_bottom");
            assertEquals(0,day.firstRow());
            assertTrue(day.getChildAt(0).getTop()>=day.getPaddingTop()-1);
            assertTrue(day.getPaddingTop()>=top.getHeight());
            assertTrue(day.getPaddingBottom()>=bottom.getHeight());
            day.scrollBy(0,a.ui.dp(32));
            assertTrue(day.getChildAt(0).getTop()<day.getPaddingTop());
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        Bitmap frame=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(frame);
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        try(FileOutputStream out=new FileOutputStream(new File(ctx.getFilesDir(),"translucent-bars.png"))){
            assertTrue(frame.compress(Bitmap.CompressFormat.PNG,100,out));
        }finally{frame.recycle();}
    }
}
