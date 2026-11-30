package com.shlemko.upckpcalendar;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.Calendar;

public final class DailyReminder extends BroadcastReceiver {
    private static final String FIRE="com.shlemko.upckpcalendar.DAILY", CHANNEL="church_day";
    static final String[] KEYS={"day","great","fast","memorial","names","quote"};
    static final String[] LABELS={"Пам’ять дня","Великі свята","Початок посту","Поминальні дні","Іменини","Цитата дня"};
    static final java.util.Set<String> DEFAULT=java.util.Collections.singleton("day");
    private static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c,672,new Intent(c,DailyReminder.class).setAction(FIRE),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static boolean allowed(Context c) {
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return false;
        if (!manager.areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT>=26) {
            NotificationChannel channel=manager.getNotificationChannel(CHANNEL);
            if (channel!=null && channel.getImportance()==NotificationManager.IMPORTANCE_NONE) return false;
        }
        return true;
    }
    static void schedule(Context c) {
        SharedPreferences p=c.getSharedPreferences("calendar_settings",Context.MODE_PRIVATE);
        AlarmManager manager=c.getSystemService(AlarmManager.class);
        PendingIntent intent=alarm(c);
        manager.cancel(intent);
        if(!p.getBoolean("daily_reminder",false) || !allowed(c)) return;
        Calendar next=Calendar.getInstance();
        int minutes=p.getInt("reminder_minutes",480);
        next.set(Calendar.HOUR_OF_DAY,minutes/60);next.set(Calendar.MINUTE,minutes%60);
        next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);
        if(next.getTimeInMillis()<=System.currentTimeMillis())next.add(Calendar.DAY_OF_MONTH,1);
        // An inexact local alarm follows Doze and requires no exact-alarm permission.
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),intent);
    }
    @Override public void onReceive(Context c,Intent intent) {
        String lang=c.getSharedPreferences("calendar_settings",0).getString("language","uk");
        android.content.res.Configuration config=new android.content.res.Configuration(c.getResources().getConfiguration());
        config.setLocale(java.util.Locale.forLanguageTag(lang));c=c.createConfigurationContext(config);
        if(FIRE.equals(intent.getAction()) && c.getSharedPreferences("calendar_settings",0).getBoolean("daily_reminder",false) && allowed(c)) {
            SharedPreferences prefs=c.getSharedPreferences("calendar_settings",0);
            ChurchDate d=new ChurchDate(ChurchDate.today()+(prefs.getBoolean("reminder_tomorrow",false)?1:0));
            try {
                String label=Edition.get(c).notify(d.jdn,android.text.TextUtils.join(",",prefs.getStringSet("reminder_types",DEFAULT)));
                if(label.isEmpty()){schedule(c);return;}
                NotificationManager manager=c.getSystemService(NotificationManager.class);
                Notification.Builder notification;
                if(Build.VERSION.SDK_INT>=26) {
                    manager.createNotificationChannel(new NotificationChannel(CHANNEL,c.getString(R.string.notification_channel),NotificationManager.IMPORTANCE_DEFAULT));
                    notification=new Notification.Builder(c,CHANNEL);
                } else notification=new Notification.Builder(c);
                Intent open=new Intent(c,MainActivity.class).putExtra("reminder_jdn",d.jdn).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
                notification.setSmallIcon(R.drawable.ic_notification).setColor(CalendarUi.WINE)
                    .setContentTitle(new java.text.SimpleDateFormat("EEEE · d MMMM yyyy",java.util.Locale.forLanguageTag(lang)).format(d.asCalendar().getTime()))
                    .setContentText(label).setStyle(new Notification.BigTextStyle().bigText(label))
                    .setContentIntent(PendingIntent.getActivity(c,673,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT))
                    .setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER);
                manager.notify(673,notification.build());
            } catch (Exception error) {android.util.Log.e("CalendarReminder","Daily entry",error);}
        }
        schedule(c);
    }
}
