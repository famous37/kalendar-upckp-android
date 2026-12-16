package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import java.util.Calendar;
import java.util.TimeZone;

public class WidgetRolloverTest {
    private static long at(String zone,int y,int m,int d,int h,int min) {
        Calendar c=Calendar.getInstance(TimeZone.getTimeZone(zone));
        c.clear();
        c.set(y,m-1,d,h,min,0);
        return c.getTimeInMillis();
    }
    private static long next(long now,String zone) {
        return DailyReminder.nextAlarmMillis(now,TimeZone.getTimeZone(zone),0);
    }
    @Test public void ordinaryMidnight() {
        assertEquals(at("UTC",2027,1,1,0,0),next(at("UTC",2026,12,31,23,59),"UTC"));
    }
    @Test public void exactMidnightSchedulesTomorrow() {
        assertEquals(at("UTC",2027,1,2,0,0),next(at("UTC",2027,1,1,0,0),"UTC"));
    }
    @Test public void springDayHas23Hours() {
        long now=at("America/New_York",2027,3,14,0,0);
        assertEquals(23L*3600000,next(now,"America/New_York")-now);
    }
    @Test public void autumnDayHas25Hours() {
        long now=at("America/New_York",2027,11,7,0,0);
        assertEquals(25L*3600000,next(now,"America/New_York")-now);
    }
    @Test public void timezoneChangeRecomputesCivilDate() {
        long now=at("UTC",2027,1,1,22,0);
        assertEquals(at("Pacific/Palau",2027,1,3,0,0),next(now,"Pacific/Palau"));
        assertEquals(at("America/New_York",2027,1,2,0,0),next(now,"America/New_York"));
    }
    @Test public void leapDay() {
        assertEquals(at("UTC",2028,2,29,0,0),next(at("UTC",2028,2,28,23,59),"UTC"));
    }
}
