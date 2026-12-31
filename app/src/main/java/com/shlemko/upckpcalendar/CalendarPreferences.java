package com.shlemko.upckpcalendar;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import java.util.Locale;
final class CalendarPreferences {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("calendar_settings",0); }
    // Older or malformed preference types must not prevent app/widget startup.
    static int readInt(SharedPreferences p,String key,int fallback) {
        try { return p.getInt(key,fallback); }
        catch(ClassCastException e) {
            try { return Integer.parseInt(p.getString(key,"")); }
            catch(ClassCastException|NumberFormatException invalid) { return fallback; }
        }
    }
    static boolean readBoolean(SharedPreferences p,String key,boolean fallback) {
        try { return p.getBoolean(key,fallback); }
        catch(ClassCastException invalid) { return fallback; }
    }
    static int theme(Context c) {
        int value=readInt(prefs(c),"theme",0);
        return value>=0&&value<=3?value:0;
    }
    // A stale or corrupt date must not enter the calendar formula or day/month
    // arrays. Keep the legacy milliseconds migration only for a valid date.
    static int selectedDay(SharedPreferences p,int today) {
        int value=today;
        if(p.contains("civil_jdn"))value=readInt(p,"civil_jdn",today);
        else {
            try{value=ChurchDate.fromMillis(p.getLong("last_selected_day",System.currentTimeMillis()));}
            catch(ClassCastException invalid){value=today;}
        }
        return CalendarMath.supported(value)?value:today;
    }
    private static String readString(SharedPreferences p,String key,String fallback) {
        try { return p.getString(key,fallback); }
        catch(ClassCastException e) { return fallback; }
    }
    static boolean hideDiet(Context c){
        try{return prefs(c).getBoolean("hide_diet",false);}
        catch(ClassCastException e){return false;}
    }
    static boolean showDietaryDetails(Context c,ChurchDate day){
        return !hideDiet(c)&&day.calendarStyle!=CalendarStyle.GREGORIAN;
    }
    static boolean churchFirst(Context c) {
        try{return prefs(c).getBoolean("church_first",true);}
        catch(ClassCastException ignored){return true;}
    }
    static String dateLabel(Context c,ChurchDate date,boolean churchFirst){
        return churchFirst?c.getResources().getStringArray(R.array.calendar_styles)[date.calendarStyle.ordinal()]
            :c.getString(R.string.civil_date);
    }
    // Compact summary for month previews, search, saved and related days.
    // Always print the second year when the two calendars cross New Year.
    static String datePair(Context c,ChurchDate date,boolean named){
        boolean churchFirst=churchFirst(c);
        int[] first=date.primaryDate(churchFirst),second=date.secondaryDate(churchFirst);
        String primary=ChurchDate.full(first,date.locale);
        if(java.util.Arrays.equals(first,second))return primary;
        String secondary=first[0]==second[0]&&!named?ChurchDate.format(second,date.locale)
            :ChurchDate.full(second,date.locale);
        if(!named)return primary+" · "+secondary;
        return dateLabel(c,date,churchFirst)+": "+primary+" · "+dateLabel(c,date,!churchFirst)+": "+secondary;
    }
    static CalendarStyle style(Context c) { return CalendarStyle.of(readInt(prefs(c),"calendar_style",0)); }
    static Locale languageForSystem(Locale system) {
        String code=system.getLanguage();
        return ("uk".equals(code)||"ru".equals(code))?Locale.forLanguageTag("uk-UA"):Locale.ENGLISH;
    }
    static Locale systemLanguage() {
        android.os.LocaleList locales=android.content.res.Resources.getSystem().getConfiguration().getLocales();
        return languageForSystem(locales.isEmpty()?Locale.ENGLISH:locales.get(0));
    }
    static Locale language(Context c) {
        String saved=readString(prefs(c),"language","system");
        if("uk".equals(saved))return Locale.forLanguageTag("uk-UA");
        if("en".equals(saved))return Locale.ENGLISH;
        return systemLanguage();
    }
    static ChurchDate date(Context c,int jdn) { return new ChurchDate(jdn,style(c),language(c)); }
    // The saved reading size is the scale anchor for the entire interface.
    static int fontSize(Context c) {
        int size=readInt(prefs(c),"fontSize",18);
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
