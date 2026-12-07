package com.shlemko.upckpcalendar;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import java.util.Locale;
final class CalendarPreferences {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("calendar_settings",0); }
    static CalendarStyle style(Context c) { return CalendarStyle.of(prefs(c).getInt("calendar_style",0)); }
    static Locale language(Context c) { return Locale.forLanguageTag(prefs(c).getString("language","uk").equals("en")?"en":"uk-UA"); }
    static ChurchDate date(Context c,int jdn) { return new ChurchDate(jdn,style(c),language(c)); }
    static Context localized(Context c) {
        Configuration cfg=new Configuration(c.getResources().getConfiguration());
        cfg.setLocale(language(c));
        return c.createConfigurationContext(cfg);
    }
    static String label(Context c) { return c.getResources().getStringArray(R.array.calendar_styles)[style(c).ordinal()]; }
}
