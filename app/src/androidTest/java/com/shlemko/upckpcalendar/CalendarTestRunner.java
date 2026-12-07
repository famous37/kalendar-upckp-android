package com.shlemko.upckpcalendar;

import androidx.test.runner.AndroidJUnitRunner;

/** Keep Ukrainian text assertions deterministic, independently of the emulator locale. */
public final class CalendarTestRunner extends AndroidJUnitRunner {
    @Override public void onStart() {
        CalendarPreferences.prefs(getTargetContext()).edit().putString("language","uk").commit();
        super.onStart();
    }
}
