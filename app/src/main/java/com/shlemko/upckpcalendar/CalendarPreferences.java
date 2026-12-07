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
    // The saved reading size is the scale anchor for the entire interface.
    static int fontSize(Context c) {
        int size=prefs(c).getInt("fontSize",18);
        return size==16||size==18||size==20||size==24||size==28?size:18;
    }
    static float fontMultiplier(Context c) { return fontSize(c)/18f; }
    static Context activityContext(Context c) {
        Configuration cfg=new Configuration(c.getResources().getConfiguration());
        cfg.setLocale(language(c));
        // Compose with Android accessibility settings rather than replacing them.
        cfg.fontScale *= fontMultiplier(c);
        return c.createConfigurationContext(cfg);
    }
    static Context localized(Context c) {
        Configuration cfg=new Configuration(c.getResources().getConfiguration());
        cfg.setLocale(language(c));
        return c.createConfigurationContext(cfg);
    }
    static String label(Context c) { return c.getResources().getStringArray(R.array.calendar_styles)[style(c).ordinal()]; }
}
