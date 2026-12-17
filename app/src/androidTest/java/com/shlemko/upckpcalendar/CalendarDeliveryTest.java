package com.shlemko.upckpcalendar;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.TimeZone;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class CalendarDeliveryTest {
    @Test public void widgetMidnightAcrossShortAndLongDays() {
        TimeZone zone = TimeZone.getTimeZone("Europe/Berlin");
        // Local midnight on the 2026 spring and autumn clock change dates.
        long[] starts = {1774738800000L, 1792879200000L};
        int[] hours = {23, 25};
        for (int i = 0; i < starts.length; i++) {
            long next = DailyReminder.nextAlarmMillis(starts[i], zone, 0);
            assertEquals(starts[i] + hours[i] * 3600000L, next);
            int today = ChurchDate.fromMillis(starts[i], zone);
            assertEquals(today, ChurchDate.fromMillis(next - 1, zone));
            assertEquals(today + 1, ChurchDate.fromMillis(next, zone));
        }
    }

    @Test public void pickerAndSchedulerShareValidMinutes() {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p = c.getSharedPreferences("picker_limits_test", 0);
        try {
            for (int value : new int[]{-1, 0, 1439, 1440, Integer.MAX_VALUE}) {
                int expected = value < 0 || value >= 1440 ? 480 : value;
                p.edit().putInt("reminder_minutes", value).apply();
                assertEquals(expected, DailyReminder.minutes(p));
                p.edit().putString("reminder_minutes", Integer.toString(value)).apply();
                assertEquals(expected, DailyReminder.minutes(p));
            }
        } finally {
            p.edit().clear().apply();
        }
    }

    private static Notification posted(NotificationManager manager) {
        for (StatusBarNotification item : manager.getActiveNotifications())
            if (item.getId() == 673) return item.getNotification();
        return null;
    }

    @Test public void emulatorPostsOnlyWhenEnabled() {
        assumeTrue(Build.VERSION.SDK_INT >= 33 && BuildConfig.DEBUG &&
                ("ranchu".equals(Build.HARDWARE) || "goldfish".equals(Build.HARDWARE)
                || Build.MODEL.contains("sdk_gphone")));
        android.app.Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context c = instrumentation.getTargetContext();
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        SharedPreferences prefs = CalendarPreferences.prefs(c);
        boolean hadKey = prefs.contains("daily_reminder");
        boolean hadLast = prefs.contains(DailyReminder.LAST_DAY);
        int last = prefs.getInt(DailyReminder.LAST_DAY,0);
        boolean previous = DailyReminder.enabled(prefs);
        boolean hadChurchFirst=prefs.contains("church_first");
        boolean oldChurchFirst=CalendarPreferences.churchFirst(c);
        boolean hadStyle=prefs.contains("calendar_style");
        int oldStyle=CalendarPreferences.style(c).ordinal();
        instrumentation.getUiAutomation().grantRuntimePermission(c.getPackageName(),
                Manifest.permission.POST_NOTIFICATIONS);
        DailyReminder receiver = new DailyReminder();
        Intent fire = new Intent(c, DailyReminder.class).setAction("com.shlemko.upckpcalendar.DAILY");
        try {
            assertTrue(DailyReminder.allowed(c));
            assertNull(posted(manager));
            prefs.edit().remove(DailyReminder.LAST_DAY).putBoolean("daily_reminder", false).commit();
            receiver.onReceive(c, fire);
            SystemClock.sleep(500);
            assertNull(posted(manager));
            prefs.edit().putBoolean("daily_reminder",true).putBoolean("church_first",false)
                .putInt("calendar_style",CalendarStyle.JULIAN.ordinal()).commit();
            c.sendBroadcast(fire);
            long deadline = SystemClock.elapsedRealtime() + 10000;
            Notification result;
            while ((result = posted(manager)) == null && SystemClock.elapsedRealtime() < deadline)
                SystemClock.sleep(100);
            assertNotNull("No reminder in Android NotificationManager", result);
            assertEquals("church_day", result.getChannelId());
            assertEquals(Notification.CATEGORY_REMINDER, result.category);
            assertNotNull(result.contentIntent);
            ChurchDate today=CalendarPreferences.date(c,ChurchDate.today());
            String civil=ChurchDate.full(today.civil,today.locale);
            String church=ChurchDate.full(today.old,today.locale);
            assertNotEquals(civil,church);
            String civilTitle=result.extras.getCharSequence(Notification.EXTRA_TITLE).toString();
            assertTrue(civilTitle,civilTitle.contains(civil)&&!civilTitle.contains(church));
            assertTrue(civilTitle,civilTitle.contains(CalendarPreferences.localized(c).getString(R.string.civil_date)));
            assertNotNull(result.extras.getCharSequence(Notification.EXTRA_TEXT));
            assertTrue(DailyReminder.alreadyPosted(prefs,ChurchDate.today()));
            manager.cancel(673);
            long end = SystemClock.elapsedRealtime() + 5000;
            while (posted(manager) != null && SystemClock.elapsedRealtime() < end)
                SystemClock.sleep(50);
            assertNull(posted(manager));
            receiver.onReceive(c,fire);
            SystemClock.sleep(500);
            assertNull("A retry must not restore a dismissed reminder on the same day",posted(manager));
            prefs.edit().putBoolean("daily_reminder",false).commit();
            DailyReminder.schedule(c);
            int existing=android.app.PendingIntent.FLAG_IMMUTABLE|android.app.PendingIntent.FLAG_NO_CREATE;
            assertNull(android.app.PendingIntent.getBroadcast(c,672,fire,existing));
            prefs.edit().putBoolean("daily_reminder",true).commit();
            DailyReminder.recoverOnResume(c);
            android.app.PendingIntent recovered=android.app.PendingIntent.getBroadcast(c,672,fire,existing);
            assertNotNull(recovered);
            DailyReminder.recoverOnResume(c);
            assertEquals(recovered,android.app.PendingIntent.getBroadcast(c,672,fire,existing));
            // Start a new delivery in the test only, without altering the
            // app's same-day deduplication policy for a preference change.
            prefs.edit().remove(DailyReminder.LAST_DAY).putBoolean("church_first",true).commit();
            c.sendBroadcast(fire);
            long newDelivery=SystemClock.elapsedRealtime()+10000;
            while((result=posted(manager))==null&&SystemClock.elapsedRealtime()<newDelivery)SystemClock.sleep(100);
            assertNotNull(result);
            String churchTitle=result.extras.getCharSequence(Notification.EXTRA_TITLE).toString();
            assertTrue(churchTitle,churchTitle.contains(church)&&!churchTitle.contains(civil));
        } finally {
            manager.cancel(673);
            SharedPreferences.Editor edit = prefs.edit();
            if (hadLast) edit.putInt(DailyReminder.LAST_DAY,last);
            else edit.remove(DailyReminder.LAST_DAY);
            if (hadKey) edit.putBoolean("daily_reminder", previous);
            else edit.remove("daily_reminder");
            if(hadChurchFirst)edit.putBoolean("church_first",oldChurchFirst);else edit.remove("church_first");
            if(hadStyle)edit.putInt("calendar_style",oldStyle);else edit.remove("calendar_style");
            edit.commit();
            DailyReminder.schedule(c);
        }
    }

    @Test public void lateReminderOpensItsOwnDayButWidgetOpensToday() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        int yesterday=ChurchDate.today()-1;
        Intent launch=DailyReminder.openIntent(c,yesterday).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try (ActivityScenario<MainActivity> activity=ActivityScenario.launch(launch)) {
            activity.onActivity(a->{
                assertEquals(yesterday,a.date.jdn);
                a.navigate(MainActivity.Screen.MONTH);
                a.onNewIntent(DailyReminder.openIntent(c,yesterday-1));
                assertEquals(MainActivity.Screen.DAY,a.screen);
                assertEquals(yesterday-1,a.date.jdn);
            });
            activity.recreate();
            activity.onActivity(a->{
                assertEquals(yesterday-1,a.date.jdn);
                a.onNewIntent(DailyReminder.openIntent(c,Integer.MAX_VALUE));
                assertEquals(yesterday-1,a.date.jdn);
                // ActivityScenario tracks the original launch action when closing.
                // Restore that action after exercising the distinct widget intent.
                try {
                    a.onNewIntent(new Intent(c,MainActivity.class).putExtra("open_today",true));
                    assertEquals(ChurchDate.today(),a.date.jdn);
                } finally {
                    a.setIntent(launch);
                }
            });
        }
    }

    @Test public void reminderDeduplicationUsesCivilDayNotElapsedHours() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=c.getSharedPreferences("reminder_day_test",0);
        try {
            int j=CalendarMath.gregorianToJdn(2028,2,29);
            p.edit().putInt(DailyReminder.LAST_DAY,j).apply();
            assertTrue(DailyReminder.alreadyPosted(p,j));
            assertFalse(DailyReminder.alreadyPosted(p,j+1));
            p.edit().putString(DailyReminder.LAST_DAY,"invalid").apply();
            assertFalse(DailyReminder.alreadyPosted(p,j));
            assertEquals(0,DailyReminder.targetDay(DailyReminder.openIntent(c,-1)));
            assertEquals(0,DailyReminder.targetDay(DailyReminder.openIntent(c,j).setAction(null)));
        } finally {
            p.edit().clear().apply();
        }
    }
}
