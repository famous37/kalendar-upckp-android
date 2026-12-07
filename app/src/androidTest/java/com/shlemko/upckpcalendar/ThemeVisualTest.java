package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.Build;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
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
        awaitImage();
        capture(tag+"-home");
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
    private void awaitImage() throws Exception {
        for(int i=0;i<80;i++) {
            java.util.concurrent.atomic.AtomicBoolean ready=new java.util.concurrent.atomic.AtomicBoolean();
            rule.getScenario().onActivity(a->{
                android.widget.ImageView art=a.getWindow().getDecorView().findViewWithTag("nativity-page");
                ready.set(art!=null && art.getDrawable()!=null);
            });
            if(ready.get())return;
            android.os.SystemClock.sleep(50);
        }
        fail("The Nativity plate did not decode");
    }
    private void capture(String name) throws Exception{
        Bitmap bitmap=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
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
