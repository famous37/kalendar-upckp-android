package com.shlemko.upckpcalendar;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bridge portable settings to known Android keys. Excludes permissions, history and widget IDs. */
final class BackupPreferences {
    private BackupPreferences(){}
    private static final String ALERT_TIME="ics_minutes_v2",ALERT_LEAD="ics_lead_v2",ALERT_MASK="ics_mask_v2",ALERT_PARISH="ics_parish_v2";
    static void saveAlerts(SharedPreferences.Editor edit,int minutes,int lead,int mask,String parish){
        edit.putInt(ALERT_TIME,minutes).putInt(ALERT_LEAD,lead).putInt(ALERT_MASK,mask).putString(ALERT_PARISH,parish);
    }
    static BackupOptions read(MainActivity a){
        SharedPreferences p=a.prefs;
        Map<String,?> existing=p.getAll();
        Map<String,Object> s=new LinkedHashMap<>(),d=new LinkedHashMap<>(),alerts=new LinkedHashMap<>();
        Object lang=existing.get("language"),theme=existing.get("theme");
        s.put("language",Arrays.asList("uk","en").contains(lang)?lang:"system");
        s.put("theme",BackupOptions.THEMES.get(theme instanceof Integer&&(int)theme>=0&&(int)theme<4?(int)theme:0));
        s.put("style",BackupData.STYLES[CalendarPreferences.style(a).ordinal()]);
        s.put("scale",BackupOptions.scale(CalendarPreferences.fontSize(a)));
        s.put("church",CalendarPreferences.churchFirst(a));
        s.put("seasonal",Boolean.TRUE.equals(existing.get("seasonal")));
        s.put("decor",!Boolean.FALSE.equals(existing.get("decor")));
        Object diet=existing.get("hide_diet"),feast=existing.get("parish_date");
        if(diet instanceof Boolean)s.put("hideDiet",diet);
        if(feast instanceof Integer&&BackupOptions.validParishDate((int)feast))s.put("parish_date",feast);
        DaySections layout=DayLayout.read(a);
        s.put("order",new ArrayList<>(layout.order));
        ArrayList<String> hidden=new ArrayList<>(DaySections.KEYS);hidden.retainAll(layout.hidden);
        s.put("hidden",hidden);s.put("evening",layout.evening);s.put("minutes",layout.minutes);
        int daily=DailyReminder.minutes(p);
        d.put("minutes",daily);d.put("enabled",DailyReminder.enabled(p));
        Object time=existing.get(ALERT_TIME),lead=existing.get(ALERT_LEAD),choice=existing.get(ALERT_MASK);
        int mask=choice instanceof Integer&&(int)choice>0&&(int)choice<=255?(int)choice:3;
        if(!existing.containsKey(ALERT_PARISH)&&(mask&ReminderIcs.REPOSE)!=0)mask|=ReminderIcs.NAMES;
        String parish=existing.get(ALERT_PARISH) instanceof String?(String)existing.get(ALERT_PARISH):"";
        if(!ReminderIcs.validParish(parish))mask&=~ReminderIcs.PARISH;
        if(mask==0)mask=3;
        alerts.put("minutes",time instanceof Integer&&(int)time>=0&&(int)time<1440?(int)time:daily);
        alerts.put("lead",BackupOptions.LEADS.contains(lead)?lead:0);
        alerts.put("great",(mask&1)!=0);alerts.put("fasts",(mask&2)!=0);
        alerts.put("bookmarks",(mask&4)!=0);alerts.put("personal",(mask&8)!=0);
        alerts.put("namedays",(mask&ReminderIcs.NAMES)!=0);alerts.put("memorial",(mask&ReminderIcs.MEMORIAL)!=0);
        alerts.put("gospel",(mask&ReminderIcs.GOSPEL)!=0);alerts.put("parish",(mask&ReminderIcs.PARISH)!=0?parish:"");
        return new BackupOptions(s,d,alerts);
    }
    static void writeSettings(SharedPreferences.Editor edit,BackupOptions o){
        edit.putInt("theme",o.theme).putInt("calendar_style",o.style).putBoolean("church_first",o.church)
            .putInt("fontSize",BackupOptions.font(o.scale)).putString("language",o.language)
            .putString("day_order_v1",android.text.TextUtils.join(",",o.order))
            .putStringSet("day_hidden_v1",new HashSet<>(o.hidden)).putBoolean("show_icons",!o.hidden.contains("icons"))
            .putBoolean("day_evening",o.evening).putInt("day_evening_minutes",o.eveningTime);
        if(o.hideDiet!=null)edit.putBoolean("hide_diet",o.hideDiet);
        if(o.parishDate!=null)edit.putInt("parish_date",o.parishDate);
        if(o.settings.containsKey("decor"))
            edit.putBoolean("decor",(Boolean)o.settings.get("decor")).putBoolean("seasonal",(Boolean)o.settings.get("seasonal"));
    }
}
