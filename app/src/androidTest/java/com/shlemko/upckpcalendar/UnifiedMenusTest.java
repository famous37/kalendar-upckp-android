package com.shlemko.upckpcalendar;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Map;
import org.junit.Test;

import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.*;

/** Exercise the same paths in dark Ukrainian and enlarged light English. */
public final class UnifiedMenusTest {
    private static void snapshot(String name)throws Exception{
        if(!"true".equals(InstrumentationRegistry.getArguments().getString("offlineAudit")))return;
        android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();
        test.waitForIdleSync();android.os.SystemClock.sleep(350);test.waitForIdleSync();
        Bitmap shot=test.getUiAutomation().takeScreenshot();
        assertNotNull(shot);
        File path=new File(test.getTargetContext().getFilesDir(),"menu-"+name+".png");
        try(FileOutputStream out=new FileOutputStream(path)){
            assertTrue(shot.compress(Bitmap.CompressFormat.PNG,100,out));
        }finally{shot.recycle();}
    }
    private static void tap(String tag){
        onView(withTagValue(is((Object)tag))).perform(ReaderTestActions.safeScrollTo(),click());
    }
    private static void visible(String label){
        onView(withText(label)).inRoot(isDialog()).check(matches(isDisplayed()));
    }
    @Test public void sameMenusInBothLanguages()throws Exception{
        android.content.Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=CalendarPreferences.prefs(ctx);
        Map<String,?> prior=prefs.getAll();
        try{
            for(String lang:new String[]{"uk","en"}){
                boolean en="en".equals(lang);
                assertTrue(prefs.edit().putString("language",lang).putInt("theme",en?1:2)
                    .putInt("fontSize",en?28:18).putInt("calendar_style",0)
                    .putString(PrayerBookState.LANGUAGE_KEY,lang).putInt("parish_date",0).commit());
                try(ActivityScenario<MainActivity> test=ActivityScenario.launch(MainActivity.class)){
                    test.onActivity(a->a.selectDay(ReaderTestActions.civilJdn(2027,1,3)));
                    String daily=en?"Daily readings and fasting":"Читання дня і піст";
                    onView(withText(daily)).perform(ReaderTestActions.safeScrollTo(),click());
                    visible(daily);
                    visible(en?"Daily readings":"Читання дня");
                    visible(en?"Fasting":"Піст");
                    snapshot(lang+"-daily");pressBack();
                    test.onActivity(a->a.navigate(MainActivity.Screen.SETTINGS));
                    tap("settings_group_2");tap("settings_parish_feast");
                    visible(en?"Parish feast":"Храмове свято");
                    visible(en?"Save":"Зберегти");snapshot(lang+"-feast");pressBack();
                    tap("settings_group_2");tap("settings_group_4");
                    onView(withTagValue(is((Object)"settings_prayer_print"))).perform(ReaderTestActions.safeScrollTo());
                    snapshot(lang+"-settings");tap("settings_prayer_print");
                    visible(en?"Prayer book PDF":"Молитовник у PDF");
                    visible(en?"PDF preview":"Перегляд PDF");
                    visible(en?"Create PDF":"Створити PDF");
                    snapshot(lang+"-pdf");pressBack();
                    test.onActivity(a->{
                        a.navigate(MainActivity.Screen.PRAYERBOOK);
                        a.openPrayerCategory("daily");a.openPrayer("daily-creed");
                    });
                    onView(withTagValue(is((Object)"prayer_center"))).perform(ReaderTestActions.safeScrollTo());
                    snapshot(lang+"-turns");
                    tap("prayer_previous");
                    test.onActivity(a->assertEquals("daily-simeon",a.prayerBook.selected));
                    tap("prayer_next");
                    test.onActivity(a->assertEquals("daily-creed",a.prayerBook.selected));
                    tap("prayer_center");
                    test.onActivity(a->{
                        assertFalse(a.prayerBook.entryOpen());
                        assertEquals("daily",a.prayerBook.category);
                        assertEquals(ReaderTestActions.civilJdn(2027,1,3),a.date.jdn);
                    });
                }
            }
        }finally{
            SharedPreferences.Editor reset=prefs.edit();
            for(String key:new String[]{"language","theme","fontSize","calendar_style",
                    PrayerBookState.LANGUAGE_KEY,"parish_date","civil_jdn","seen_today","last_scroll","day_first"}){
                Object v=prior.get(key);
                if(v==null)reset.remove(key);
                else if(v instanceof String)reset.putString(key,(String)v);
                else if(v instanceof Integer)reset.putInt(key,(Integer)v);
            }
            assertTrue(reset.commit());
            ChurchDate.language=CalendarPreferences.language(ctx);
            ChurchDate.style=CalendarPreferences.style(ctx);
        }
    }
}
