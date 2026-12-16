package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Calendar;
import java.util.TimeZone;

public class DailyReminderTimeTest {
    private static final TimeZone ZONE=TimeZone.getTimeZone("Europe/Kyiv");
    private static long at(int month,int day,int hour,int minute) {
        Calendar c=Calendar.getInstance(ZONE);
        c.clear();
        c.set(2026,month-1,day,hour,minute,0);
        return c.getTimeInMillis();
    }
    @Test public void sameDay() {
        assertEquals(at(3,28,8,0),DailyReminder.nextAlarmMillis(at(3,28,7,0),ZONE,480));
    }
    @Test public void nextDay() {
        assertEquals(at(3,29,8,0),DailyReminder.nextAlarmMillis(at(3,28,8,0),ZONE,480));
    }
    @Test public void afterSpringGapRestoresWallTime() {
        assertEquals(at(3,30,3,30),DailyReminder.nextAlarmMillis(at(3,29,12,0),ZONE,210));
    }
    @Test public void invalidMinutesUseDefault() {
        assertEquals(at(3,28,8,0),DailyReminder.nextAlarmMillis(at(3,28,7,0),ZONE,-1));
        assertEquals(at(3,28,8,0),DailyReminder.nextAlarmMillis(at(3,28,7,0),ZONE,1440));
    }
    @Test public void autumnTransition() {
        assertEquals(at(10,25,8,0),DailyReminder.nextAlarmMillis(at(10,24,12,0),ZONE,480));
    }
}
