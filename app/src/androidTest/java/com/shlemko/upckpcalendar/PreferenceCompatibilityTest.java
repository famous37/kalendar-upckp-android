package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;

public class PreferenceCompatibilityTest {
    @Test public void legacyAndMalformedValuesRemainReadable() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=CalendarPreferences.prefs(c);
        java.util.Map<String,?> before=p.getAll();
        try {
            assertTrue(p.edit().putString("calendar_style","1").putString("fontSize","24").putString("language","uk").commit());
            assertEquals(CalendarStyle.REVISED_JULIAN,CalendarPreferences.style(c));
            assertEquals(24,CalendarPreferences.fontSize(c));
            assertEquals("uk",CalendarPreferences.language(c).getLanguage());
            assertTrue(p.edit().putBoolean("calendar_style",true).putString("fontSize","invalid").putInt("language",123).commit());
            assertEquals(CalendarStyle.JULIAN,CalendarPreferences.style(c));
            assertEquals(18,CalendarPreferences.fontSize(c));
            assertEquals(CalendarPreferences.systemLanguage(),CalendarPreferences.language(c));
            assertTrue(p.edit().putInt("calendar_style",2).putInt("fontSize",28).putString("language","en").commit());
            assertEquals(CalendarStyle.GREGORIAN,CalendarPreferences.style(c));
            assertEquals(28,CalendarPreferences.fontSize(c));
            assertEquals("en",CalendarPreferences.language(c).getLanguage());
        } finally {
            SharedPreferences.Editor e=p.edit();
            for(String key:new String[]{"calendar_style","fontSize","language"}) {
                Object value=before.get(key);
                e.remove(key);
                if(value instanceof String)e.putString(key,(String)value);
                else if(value instanceof Integer)e.putInt(key,(Integer)value);
                else if(value instanceof Boolean)e.putBoolean(key,(Boolean)value);
                else if(value instanceof Long)e.putLong(key,(Long)value);
                else if(value instanceof Float)e.putFloat(key,(Float)value);
                else if(value instanceof java.util.Set)e.putStringSet(key,(java.util.Set<String>)value);
            }
            assertTrue(e.commit());
        }
    }
    @Test public void invalidThemeAndLastDayAreSafelyRecovered(){
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=CalendarPreferences.prefs(c);
        String[] keys={"theme","civil_jdn","last_selected_day"};
        java.util.Map<String,?> before=p.getAll();
        int today=ChurchDate.today();
        int past=CalendarMath.gregorianToJdn(2024,2,29);
        try{
            assertTrue(p.edit().putString("theme","3").putString("civil_jdn",String.valueOf(past)).commit());
            assertEquals(3,CalendarPreferences.theme(c));
            assertTrue(UiTheme.isDark(c));
            assertEquals(past,CalendarPreferences.selectedDay(p,today));
            assertTrue(p.edit().putBoolean("theme",true).putInt("civil_jdn",Integer.MIN_VALUE).commit());
            assertEquals(0,CalendarPreferences.theme(c));
            assertEquals(today,CalendarPreferences.selectedDay(p,today));
            assertTrue(p.edit().putInt("theme",77).putBoolean("civil_jdn",true).commit());
            assertEquals(0,CalendarPreferences.theme(c));
            assertEquals(today,CalendarPreferences.selectedDay(p,today));
            assertTrue(p.edit().remove("civil_jdn").putString("last_selected_day","bad").commit());
            assertEquals(today,CalendarPreferences.selectedDay(p,today));
        }finally{
            SharedPreferences.Editor e=p.edit();
            for(String key:keys){
                Object value=before.get(key);
                e.remove(key);
                if(value instanceof String)e.putString(key,(String)value);
                else if(value instanceof Integer)e.putInt(key,(Integer)value);
                else if(value instanceof Boolean)e.putBoolean(key,(Boolean)value);
                else if(value instanceof Long)e.putLong(key,(Long)value);
                else if(value instanceof Float)e.putFloat(key,(Float)value);
                else if(value instanceof java.util.Set)e.putStringSet(key,(java.util.Set<String>)value);
            }
            assertTrue(e.commit());
        }
    }
}
