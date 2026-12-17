package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.TimeZone;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReminderRecoveryTest {
    @Test public void legacyAndCorruptSettings() {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p = c.getSharedPreferences("reminder_recovery_test", 0);
        try {
            p.edit().clear().putString("daily_reminder", "true")
                    .putString("reminder_minutes", "555").apply();
            assertFalse(DailyReminder.enabled(p));
            assertEquals(555, DailyReminder.minutes(p));
            p.edit().putBoolean("daily_reminder", true).putLong("reminder_minutes", 1L).apply();
            assertTrue(DailyReminder.enabled(p));
            assertEquals(480, DailyReminder.minutes(p));
            p.edit().putString("reminder_minutes", "bad").apply();
            assertEquals(480, DailyReminder.minutes(p));
            p.edit().putInt("reminder_minutes", 600).apply();
            assertEquals(600, DailyReminder.minutes(p));
        } finally {
            p.edit().clear().apply();
        }
    }

    @Test public void sameInstantDifferentCivilDates() {
        // 2026-01-01 00:00 UTC. Addis 03:00, Palau 09:00, Honolulu Dec 31 14:00.
        long now = 1767225600000L;
        String[] zones = {"Africa/Addis_Ababa", "Pacific/Palau", "Pacific/Honolulu"};
        int[] hours = {5, 23, 18};
        for (int i = 0; i < zones.length; i++) {
            TimeZone zone = TimeZone.getTimeZone(zones[i]);
            assertEquals(zones[i], now + hours[i] * 3600000L,
                    DailyReminder.nextAlarmMillis(now, zone, 480));
        }
    }
}
