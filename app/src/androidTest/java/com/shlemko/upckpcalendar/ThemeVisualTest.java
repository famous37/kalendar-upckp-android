package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.Build;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.OutputStream;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;

/** Theme switching and visual regression snapshots on a real Android emulator. */
@RunWith(AndroidJUnit4.class)
public class ThemeVisualTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=
        new ActivityScenarioRule<>(MainActivity.class);

    @Test public void screenshotLightAndDarkHomeAndMonth() throws Exception {
        org.junit.Assume.assumeTrue(Build.VERSION.SDK_INT >= 29);
        try{
            verify(1,"light",Color.parseColor("#F7F3EB"));
            verify(2,"dark",Color.parseColor("#161416"));
            verify(3,"amoled",Color.BLACK);
            verify(0,"system",(InstrumentationRegistry.getInstrumentation().getTargetContext().getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES?Color.parseColor("#161416"):Color.parseColor("#F7F3EB"));
        } finally {
            Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
            context.getSharedPreferences("calendar_settings",Context.MODE_PRIVATE)
                .edit().putInt("theme",0).commit();
        }
    }
    @Test public void februaryPlatesOpenFromTheirDayWithoutNetwork() throws Exception {
        org.junit.Assume.assumeTrue(Build.VERSION.SDK_INT >= 29);
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        org.junit.Assume.assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("offlineAudit")));
        assertNull(c.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork());
        String[] excluded={"Мученик Маврикій Апамейський","Преподобний Тит Києво-Печерський, пресвітер","Святитель Арсеній Тверський","Мученик Кодрат Нікомидійський"};
        int index=0;
        for (int[] md:new int[][]{{2,22},{2,27},{3,2},{3,10}}) {
            rule.getScenario().onActivity(a->a.selectDay(ChurchDate.style.jdn(2027,md[0],md[1])));
            onView(withContentDescription("Відкрити ікону «"+excluded[index++]+"»"))
                .check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
        }
        checkPlate(2,"meeting","Стрітення Господнє");
        checkPlate(23,"polycarp","Священномученик Полікарп Смирнський");
        assertNull(c.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork());
    }

    private void checkPlate(int day,String id,String title) throws Exception {
        rule.getScenario().onActivity(a->a.selectDay(ChurchDate.style.jdn(2028,2,day)));
        onView(withContentDescription("Відкрити ікону «"+title+"»"))
                .perform(ReaderTestActions.safeScrollTo(),click());
        long start=android.os.SystemClock.uptimeMillis();
        do {
            Rect area=new Rect();
            onView(withContentDescription(title)).check((view,missing)->{
                if(missing!=null) throw missing;
                android.widget.ImageView art=(android.widget.ImageView)view;
                assertEquals(id+"-full",art.getTag());
                if(art.getDrawable()==null) return;
                android.graphics.RectF bounds=new android.graphics.RectF(art.getDrawable().getBounds());
                art.getImageMatrix().mapRect(bounds);
                bounds.round(area);
                int[] origin=new int[2];
                art.getLocationOnScreen(origin);
                area.offset(origin[0],origin[1]);
            });
            if(!area.isEmpty()) {
                Bitmap shot=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
                assertNotNull("Screen: "+id,shot);
                int changes=plateDetail(shot,new Rect(area));
                android.util.Log.i("PersonalCalendarQA","February plate="+id+" visibleRect="+area.toShortString()
                        +" contrasts="+changes+"/132");
                if(changes>=24) {
                    capture(id,shot);
                    onView(withContentDescription("Закрити")).perform(click());
                    return;
                }
                shot.recycle();
            }
            android.os.SystemClock.sleep(50);
        } while(android.os.SystemClock.uptimeMillis()-start<4000L);
        fail("Offline icon viewer did not display "+id);
    }

    private void verify(int mode,String tag,int expectedBarColor) throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=context.getSharedPreferences("calendar_settings",Context.MODE_PRIVATE);
        assertTrue(p.edit().putInt("theme",mode).commit());
        rule.getScenario().onActivity(activity->activity.recreate());
        onView(withText("Церковний календар")).check(matches(isDisplayed()));
        rule.getScenario().onActivity(activity->{
            assertEquals("Page background "+tag,expectedBarColor,activity.ui.bg);
            activity.selectDay(CalendarMath.gregorianToJdn(2027,1,7));
        });
        onView(withContentDescription("Відкрити ікону «Різдво Христове»")).check(matches(isDisplayed()));
        capture(tag+"-home", visibleNativity(tag));
        if(mode==1) {
            onView(withContentDescription("Відкрити ікону «Різдво Христове»")).perform(ReaderTestActions.safeScrollTo(),click());
            onView(withContentDescription("Збільшити")).perform(click());
            onView(withContentDescription("Зменшити")).perform(click());
            onView(withContentDescription("Закрити")).perform(click());
        }
        onView(withContentDescription("Місяць")).perform(click());
        onView(withContentDescription("Попередній місяць")).check(matches(isDisplayed()));
        capture(tag+"-month");
        onView(withContentDescription("Налаштування")).perform(click());
        if(mode==1) capture("light-settings");
        onView(withText("Про застосунок")).perform(androidx.test.espresso.action.ViewActions.scrollTo(),click());
        onView(withText(R.string.about_summary)).check(matches(isDisplayed()));
        capture(tag+"-about");
        onView(withText(R.string.dedication)).perform(androidx.test.espresso.action.ViewActions.scrollTo()).check(matches(isDisplayed()));
        if(mode==1) {
            onView(withContentDescription("Пошук")).perform(click());capture("light-search");
            onView(withContentDescription("Вибране")).perform(click());capture("light-favorites");
        }
        onView(withContentDescription("День")).perform(click());
    }
    // A drawable may be attached before SurfaceFlinger presents it. The first
    // light-theme capture used to contain just an empty solid-colour panel.
    // Check the actual pixels of the visible interior and save that SAME frame.
    private Bitmap visibleNativity(String tag) {
        long start=android.os.SystemClock.uptimeMillis(), deadline=start+4000L;
        int frame=0;
        do {
            Rect area=new Rect();
            rule.getScenario().onActivity(a->{
                android.widget.ImageView art=a.getWindow().getDecorView().findViewWithTag("nativity-page");
                if(art==null || art.getDrawable()==null || !art.getLocalVisibleRect(area)) {
                    area.setEmpty();
                    return;
                }
                int[] origin=new int[2];
                art.getLocationOnScreen(origin);
                area.offset(origin[0],origin[1]);
            });
            if(area.width()>=48 && area.height()>=48) {
                long readyMs=android.os.SystemClock.uptimeMillis()-start;
                Bitmap shot=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
                assertNotNull("Nativity screenshot: "+tag,shot);
                int changes=plateDetail(shot,new Rect(area));
                android.util.Log.i("PersonalCalendarQA", "Nativity theme="+tag+" frame="+(++frame)
                        +" drawableVisibleMs="+readyMs+" sampledMs="+(android.os.SystemClock.uptimeMillis()-start)
                        +" visibleRect="+area.toShortString()+" contrasts="+changes+"/132");
                if(changes>=24) return shot;
                shot.recycle();
            }
            android.os.SystemClock.sleep(50);
        } while(android.os.SystemClock.uptimeMillis()<deadline);
        throw new AssertionError("No visible offline Nativity plate on "+tag+" home within 4 s");
    }
    private static int plateDetail(Bitmap shot,Rect area) {
        area.inset(area.width()/5,area.height()/5);
        if(!new Rect(0,0,shot.getWidth(),shot.getHeight()).contains(area)) return -1;
        // UiAutomation may return a hardware-backed frame. Use a readable copy.
        Bitmap pixels=shot.copy(Bitmap.Config.ARGB_8888,false);
        assertNotNull("Readable screenshot",pixels);
        try {
            int changes=0;
            for(int row=1;row<=12;row++) {
                int previous=0;
                for(int col=1;col<=12;col++) {
                    int c=pixels.getPixel(area.left+col*area.width()/13,area.top+row*area.height()/13);
                    int value=(Color.red(c)+2*Color.green(c)+Color.blue(c))/4;
                    if(col>1 && Math.abs(value-previous)>20) changes++;
                    previous=value;
                }
            }
            return changes;
        } finally {
            pixels.recycle();
        }
    }
    private void capture(String name) throws Exception {
        capture(name,InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot());
    }
    private void capture(String name, Bitmap bitmap) throws Exception {
        assertNotNull("Screenshot of "+name,bitmap);
        assertTrue("Emulator must support MediaStore scoped storage",Build.VERSION.SDK_INT>=29);
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        ContentValues values=new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,name+".png");
        values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/KalendarThemeQA");
        Uri uri=context.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        assertNotNull("MediaStore insert",uri);
        try(OutputStream out=context.getContentResolver().openOutputStream(uri)){
            assertNotNull(out);
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
        }finally{
            bitmap.recycle();
        }
    }
}
