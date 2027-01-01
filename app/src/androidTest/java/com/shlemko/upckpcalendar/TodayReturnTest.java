package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

/** Returning to the calendar is distinct from rotating it or resuming an editor. */
public final class TodayReturnTest {
    private static void backgroundAndReturn(ActivityScenario<MainActivity> task){
        task.moveToState(Lifecycle.State.CREATED);
        task.moveToState(Lifecycle.State.RESUMED);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }
    private static void assertToday(MainActivity a){
        assertEquals(MainActivity.Screen.DAY,a.screen);
        assertEquals(ChurchDate.today(),a.date.jdn);
        assertEquals(a.date.jdn,a.monthAnchor);
        assertEquals(0,a.dayScroll);
        DayList list=a.findViewById(android.R.id.content).findViewWithTag("day_list");
        assertNotNull(list);
        assertEquals(0,list.firstRow());
    }
    @Test public void coldStartIgnoresOldDayAndScrollButRecreationKeepsTheSelectedDay(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=CalendarPreferences.prefs(context);
        Map<String,?> old=prefs.getAll();
        int selected=ChurchDate.today()-40;
        try{
            assertTrue(prefs.edit().putInt("civil_jdn",selected).putInt("seen_today",ChurchDate.today())
                .putInt("day_first",4).putInt("last_scroll",-55).commit());
            try(ActivityScenario<MainActivity> task=ActivityScenario.launch(MainActivity.class)){
                task.onActivity(TodayReturnTest::assertToday);
                task.onActivity(a->a.selectDay(selected));
                task.recreate();
                task.onActivity(a->assertEquals(selected,a.date.jdn));
            }
            try(ActivityScenario<MainActivity> reopened=ActivityScenario.launch(MainActivity.class)){
                reopened.onActivity(TodayReturnTest::assertToday);
            }
        }finally{
            SharedPreferences.Editor restore=prefs.edit();
            for(String key:new String[]{"civil_jdn","seen_today","day_first","last_scroll"}){
                Object value=old.get(key);
                if(value instanceof Integer)restore.putInt(key,(Integer)value);
                else if(value instanceof String)restore.putString(key,(String)value);
                else restore.remove(key);
            }
            assertTrue(restore.commit());
        }
    }
    @Test public void reopeningPlainDayAndMonthStartsAtTodayWithoutAStaleMonthAnchor(){
        try(ActivityScenario<MainActivity> task=ActivityScenario.launch(MainActivity.class)){
            task.onActivity(a->{
                a.selectDay(ChurchDate.today()+35);
                a.openRelatedDay(ChurchDate.today()+40);
            });
            backgroundAndReturn(task);
            task.onActivity(TodayReturnTest::assertToday);
            task.onActivity(a->{
                a.navigate(MainActivity.Screen.MONTH);
                a.turnMonth(-2);
                assertNotEquals(ChurchDate.today(),a.monthAnchor);
            });
            backgroundAndReturn(task);
            task.onActivity(TodayReturnTest::assertToday);
        }
    }
    @Test public void anOpenReaderOrDatePickerKeepsItsDayUntilDismissed(){
        int selected=ChurchDate.today()+17;
        try(ActivityScenario<MainActivity> task=ActivityScenario.launch(MainActivity.class)){
            CalendarDialog[] picker={null};
            task.onActivity(a->{
                a.selectDay(selected);
                picker[0]=DateNavigation.show(a,selected,false);
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            backgroundAndReturn(task);
            // The resumed activity window is deliberately unfocused while
            // its floating picker owns input. Address Back to the dialog.
            task.onActivity(a->{
                assertEquals(selected,a.date.jdn);
                android.app.Dialog window=picker[0].dialog;
                assertTrue(window.isShowing());
                assertTrue(window.getWindow().getDecorView().isAttachedToWindow());
                window.onBackPressed();
                assertFalse(window.isShowing());
                assertEquals(selected,a.date.jdn);
                a.navigate(MainActivity.Screen.PRAYERBOOK);
                a.openPrayerCategory("daily");
                a.openPrayer("daily-creed");
                assertTrue(a.prayerBook.reading());
            });
            backgroundAndReturn(task);
            task.onActivity(a->{
                assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);
                assertEquals("daily-creed",a.prayerBook.selected);
                assertTrue(a.prayerBook.reading());
                assertEquals(selected,a.date.jdn);
            });
        }
    }

    @Test public void quickHomeAndLauncherResumesShowTodayEvenWithoutAStop(){
        try(ActivityScenario<MainActivity> task=ActivityScenario.launch(MainActivity.class)){
            // Two forward taps reproduce the reported 1 January → 3 January case.
            for(int n=0;n<2;n++)androidx.test.espresso.Espresso.onView(
                androidx.test.espresso.matcher.ViewMatchers.withTagValue(org.hamcrest.Matchers.is((Object)"day_next")))
                .perform(androidx.test.espresso.action.ViewActions.click());
            task.onActivity(a->{
                assertEquals(ChurchDate.today()+2,a.date.jdn);
                a.onUserLeaveHint();
            });
            task.moveToState(Lifecycle.State.STARTED);
            task.moveToState(Lifecycle.State.RESUMED);
            task.onActivity(TodayReturnTest::assertToday);
            task.onActivity(a->a.selectDay(ChurchDate.today()-17));
            task.moveToState(Lifecycle.State.STARTED);
            task.onActivity(a->{
                Intent original=a.getIntent();
                try{
                    a.onNewIntent(new Intent(a,MainActivity.class).setAction(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER));
                }finally{a.setIntent(original);}
            });
            task.moveToState(Lifecycle.State.RESUMED);
            task.onActivity(TodayReturnTest::assertToday);
        }
    }

    @Test public void resumedTabsKeepTheirWorkButDoNotReopenOldCalendarDates(){
        try(ActivityScenario<MainActivity> task=ActivityScenario.launch(MainActivity.class)){
            task.onActivity(a->{
                a.selectDay(ChurchDate.today()+40);
                a.navigate(MainActivity.Screen.SETTINGS);
            });
            backgroundAndReturn(task);
            task.onActivity(a->{
                assertEquals(MainActivity.Screen.SETTINGS,a.screen);
                a.navigate(MainActivity.Screen.DAY);
                assertToday(a);
                a.selectDay(ChurchDate.today()-50);
                a.navigate(MainActivity.Screen.FAVORITES);
            });
            backgroundAndReturn(task);
            task.onActivity(a->{
                assertEquals(MainActivity.Screen.FAVORITES,a.screen);
                int selected=ChurchDate.today()+90;
                a.selectDay(selected);
                assertEquals("An explicit favourite overrides the reset",selected,a.date.jdn);
                a.navigate(MainActivity.Screen.PRAYERBOOK);
                a.openPrayerCategory("daily");a.openPrayer("daily-creed");
            });
            backgroundAndReturn(task);
            task.onActivity(a->{
                assertTrue(a.prayerBook.reading());
                a.navigate(MainActivity.Screen.MONTH);
                assertEquals(ChurchDate.today(),a.monthAnchor);
                assertEquals(ChurchDate.today(),a.date.jdn);
            });
        }
    }

    @Test public void aReminderOpensItsDayOnceAndIsNotReplayedFromHistory(){
        try(ActivityScenario<MainActivity> task=ActivityScenario.launch(MainActivity.class)){
            int target=ChurchDate.today()-2;
            task.onActivity(a->{
                a.onUserLeaveHint();
                Intent original=a.getIntent();
                try{a.onNewIntent(DailyReminder.openIntent(a,target));}
                finally{a.setIntent(original);}
                assertEquals(target,a.date.jdn);
                assertEquals(target,a.monthAnchor);
            });
            task.recreate();
            task.onActivity(a->assertEquals(target,a.date.jdn));
            task.moveToState(Lifecycle.State.CREATED);
            task.onActivity(a->{
                Intent original=a.getIntent();
                try{
                    a.onNewIntent(DailyReminder.openIntent(a,target)
                        .addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY));
                }finally{a.setIntent(original);}
            });
            task.moveToState(Lifecycle.State.RESUMED);
            task.onActivity(TodayReturnTest::assertToday);
        }
    }
}
