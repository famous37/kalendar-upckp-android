package com.shlemko.upckpcalendar;

import android.app.Instrumentation;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.IOException;
import java.util.Calendar;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class IdleReminderTest {
    private final Instrumentation runner = InstrumentationRegistry.getInstrumentation();

    private void shell(String command) throws IOException {
        try (ParcelFileDescriptor.AutoCloseInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(
                runner.getUiAutomation().executeShellCommand(command))) {
            byte[] buffer = new byte[512];
            while (in.read(buffer) != -1) { /* drain to completion */ }
        }
    }

    private boolean active(NotificationManager manager) {
        for (StatusBarNotification item : manager.getActiveNotifications())
            if (item.getId() == 673 && "church_day".equals(item.getNotification().getChannelId())) return true;
        return false;
    }

    @Test public void alarmPostsDuringForcedIdle() throws Exception {
        Context c = runner.getTargetContext();
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("offlineAudit"))
                && c.getPackageName().endsWith(".personaltest") && Build.VERSION.SDK_INT == 35
                && ("ranchu".equals(Build.HARDWARE) || Build.MODEL.contains("sdk_gphone")));
        PowerManager power = c.getSystemService(PowerManager.class);
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        SharedPreferences p = CalendarPreferences.prefs(c);
        SharedPreferences.Editor restore = p.edit();
        if (p.contains(DailyReminder.LAST_DAY)) restore.putInt(DailyReminder.LAST_DAY,p.getInt(DailyReminder.LAST_DAY,0));
        else restore.remove(DailyReminder.LAST_DAY);
        if (p.contains("daily_reminder")) restore.putBoolean("daily_reminder",DailyReminder.enabled(p));
        else restore.remove("daily_reminder");
        if (p.contains("reminder_minutes")) restore.putInt("reminder_minutes",DailyReminder.minutes(p));
        else restore.remove("reminder_minutes");
        runner.getUiAutomation().grantRuntimePermission(c.getPackageName(),
                android.Manifest.permission.POST_NOTIFICATIONS);
        assertTrue(DailyReminder.allowed(c));
        assertFalse(active(manager));
        try {
            shell("dumpsys battery unplug");
            shell("input keyevent 223"); // KEYCODE_SLEEP
            long sleepDeadline=SystemClock.elapsedRealtime()+10000;
            while (power.isInteractive() && SystemClock.elapsedRealtime()<sleepDeadline)
                SystemClock.sleep(100);
            assertFalse("Display did not enter sleep",power.isInteractive());
            shell("dumpsys deviceidle force-idle");
            long enterDeadline=SystemClock.elapsedRealtime()+15000;
            while (!power.isDeviceIdleMode() && SystemClock.elapsedRealtime()<enterDeadline)
                SystemClock.sleep(100);
            assertTrue("Emulator did not enter deep idle", power.isDeviceIdleMode());
            Calendar target = Calendar.getInstance();
            target.add(Calendar.SECOND, 70);
            target.set(Calendar.SECOND, 0);
            target.set(Calendar.MILLISECOND, 0);
            int minutes = target.get(Calendar.HOUR_OF_DAY)*60 + target.get(Calendar.MINUTE);
            p.edit().remove(DailyReminder.LAST_DAY).putBoolean("daily_reminder",true).putInt("reminder_minutes",minutes).commit();
            DailyReminder.schedule(c);
            long deadline = SystemClock.elapsedRealtime() + 180000;
            while (!active(manager) && SystemClock.elapsedRealtime() < deadline) {
                assertTrue("Left deep idle before alarm",power.isDeviceIdleMode());
                SystemClock.sleep(500);
            }
            assertTrue("Reminder absent after 180 seconds",active(manager));
            assertTrue("Alarm arrived before requested minute",System.currentTimeMillis() >= target.getTimeInMillis());
            assertTrue("Notification observed outside idle",power.isDeviceIdleMode());
        } finally {
            try {
                shell("dumpsys deviceidle unforce");
                shell("dumpsys battery reset");
                shell("input keyevent 224"); // KEYCODE_WAKEUP
                shell("wm dismiss-keyguard");
            } finally {
                manager.cancel(673);
                restore.commit();
                DailyReminder.schedule(c);
            }
        }
    }
}
