package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.HorizontalScrollView;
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
    private static final int[] LABELS={R.string.day_tab,R.string.month_tab,R.string.search_tab,R.string.favorites_tab,R.string.prayerbook_tab};
    private static final MainActivity.Screen[] SCREENS={MainActivity.Screen.DAY,MainActivity.Screen.MONTH,MainActivity.Screen.SEARCH,MainActivity.Screen.FAVORITES,MainActivity.Screen.PRAYERBOOK};

    private static LinearLayout bar(MainActivity a){
        return a.getWindow().getDecorView().findViewWithTag("calendar_bottom");
    }
    private static LinearLayout strip(LinearLayout bottom){
        assertNotNull(bottom);
        if(bottom.getChildCount()==1&&bottom.getChildAt(0) instanceof HorizontalScrollView){
            HorizontalScrollView scroller=(HorizontalScrollView)bottom.getChildAt(0);
            assertEquals(1,scroller.getChildCount());
            return (LinearLayout)scroller.getChildAt(0);
        }
        return bottom;
    }
    private static void reveal(MainActivity a,int index){
        LinearLayout bottom=bar(a),row=strip(bottom);
        if(row!=bottom){
            HorizontalScrollView scroller=(HorizontalScrollView)bottom.getChildAt(0);
            View target=row.getChildAt(index);
            scroller.scrollTo(Math.max(0,target.getLeft()-(scroller.getWidth()-target.getWidth())/2),0);
        }
    }
    private static void verify(MainActivity a,int count,int selected){
        LinearLayout bottom=bar(a),row=strip(bottom);
        assertEquals(LinearLayout.HORIZONTAL,bottom.getOrientation());
        if(count==5){
            int available=Math.min(bottom.getWidth(),a.ui.dp(a.getResources().getConfiguration().screenWidthDp));
            MainNavGeometry plan=new MainNavGeometry(available,a.ui.dp(48),5,a.ui.dp(6));
            assertEquals(plan.scroll,row!=bottom);
        }else assertSame(bottom,row);
        assertEquals(count,row.getChildCount());
        for(int i=0;i<count;i++){
            ViewGroup tab=(ViewGroup)row.getChildAt(i);
            assertEquals("Exactly one visible glyph",1,tab.getChildCount());
            assertTrue(tab.getChildAt(0) instanceof ImageView);
            assertNotNull(tab.getContentDescription());
            assertTrue(tab.getWidth()>=a.ui.dp(48));
            assertTrue(tab.getHeight()>=a.ui.dp(48));
            if(count==5){
                assertEquals(a.getString(LABELS[i]),tab.getContentDescription());
                assertEquals(i==selected,tab.isSelected());
                assertTrue(tab.isClickable());
            }
        }
    }
    @Test public void iconOnlyTabsRemainUsableInBothLanguages() {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(ctx);
        String old=prefs.getString("language",null),oldPrayer=prefs.getString(PrayerBookState.LANGUAGE_KEY,null);
        try{
            for(String lang:new String[]{"uk","en"}){
                rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.prefs.edit().putString("language",lang).commit();});
                rule.getScenario().recreate();
                for(int i=0;i<SCREENS.length;i++){
                    final int index=i;
                    String[] name={""};
                    rule.getScenario().onActivity(a->{name[0]=a.getString(LABELS[index]);reveal(a,index);});
                    InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                    onView(withContentDescription(name[0])).perform(click());
                    InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                    rule.getScenario().onActivity(a->{assertEquals(SCREENS[index],a.screen);verify(a,5,index);});
                }
                rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.openArticle();});
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                rule.getScenario().onActivity(a->verify(a,3,1));
            }
        }finally{
            rule.getScenario().onActivity(a->a.navigate(MainActivity.Screen.DAY));
            android.content.SharedPreferences.Editor restore=prefs.edit();
            if(old==null)restore.remove("language");else restore.putString("language",old);
            if(oldPrayer==null)restore.remove(PrayerBookState.LANGUAGE_KEY);else restore.putString(PrayerBookState.LANGUAGE_KEY,oldPrayer);
            restore.commit();rule.getScenario().recreate();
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
