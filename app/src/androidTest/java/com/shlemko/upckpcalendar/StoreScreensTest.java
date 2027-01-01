package com.shlemko.upckpcalendar;

import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static androidx.test.espresso.Espresso.pressBack;
import static org.junit.Assert.assertTrue;

/** Run on a clean emulator. Only capture real application windows. */
public final class StoreScreensTest {
    @Test public void phoneScreens() throws Exception {
        if(!"true".equals(InstrumentationRegistry.getArguments().getString("storeScreens")))return;
        android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        for(String lang:new String[]{"uk","en"}){
            for(int theme:new int[]{2,1}){
                assertTrue(CalendarPreferences.prefs(context).edit().clear()
                    .putString("language",lang).putInt("theme",theme).putInt("fontSize",18)
                    .putString(PrayerBookState.LANGUAGE_KEY,lang).putInt("calendar_style",0).commit());
                try(ActivityScenario<MainActivity> task=ActivityScenario.launch(MainActivity.class)){
                    task.onActivity(a->a.selectDay(ReaderTestActions.civilJdn(2027,1,7)));
                    String p=lang+"-"+theme+"-";
                    android.os.SystemClock.sleep(950);
                    UnifiedMenusTest.snapshot(p+"1-day");
                    task.onActivity(a->DailyBibleQuote.open(a,a.date));
                    UnifiedMenusTest.snapshot(p+"2-quotes");pressBack();
                    task.onActivity(a->DailyReadingsUi.show(a,a.date));
                    UnifiedMenusTest.snapshot(p+"3-readings");pressBack();
                    task.onActivity(a->a.navigate(MainActivity.Screen.MONTH));
                    UnifiedMenusTest.snapshot(p+"4-month");
                    task.onActivity(a->CalendarPrint.show(a,a.date.jdn));
                    UnifiedMenusTest.snapshot(p+"5-print");pressBack();
                    task.onActivity(a->a.navigate(MainActivity.Screen.PRAYERBOOK));
                    UnifiedMenusTest.snapshot(p+"6-prayerbook");
                    task.onActivity(a->PrayerPrint.show(a));
                    UnifiedMenusTest.snapshot(p+"7-book");pressBack();
                    task.onActivity(a->a.navigate(MainActivity.Screen.SETTINGS));
                    UnifiedMenusTest.snapshot(p+"8-settings");
                }
            }
        }
    }
}
