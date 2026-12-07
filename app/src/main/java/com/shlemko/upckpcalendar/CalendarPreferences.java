package com.shlemko.upckpcalendar;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import java.util.Locale;
final class CalendarPreferences {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("calendar_settings",0); }
    static CalendarStyle style(Context c) { return CalendarStyle.of(prefs(c).getInt("calendar_style",0)); }
    static Locale languageForSystem(Locale system) {
        String code=system.getLanguage();
        return ("uk".equals(code)||"ru".equals(code))?Locale.forLanguageTag("uk-UA"):Locale.ENGLISH;
    }
    static Locale systemLanguage() {
        android.os.LocaleList locales=android.content.res.Resources.getSystem().getConfiguration().getLocales();
        return languageForSystem(locales.isEmpty()?Locale.ENGLISH:locales.get(0));
    }
    static Locale language(Context c) {
        String saved=prefs(c).getString("language","system");
        if("uk".equals(saved))return Locale.forLanguageTag("uk-UA");
        if("en".equals(saved))return Locale.ENGLISH;
        return systemLanguage();
    }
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
