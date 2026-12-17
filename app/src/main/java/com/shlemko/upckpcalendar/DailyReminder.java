package com.shlemko.upckpcalendar;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.Calendar;

public final class DailyReminder extends BroadcastReceiver {
    private static final String FIRE="com.shlemko.upckpcalendar.DAILY", CHANNEL="church_day";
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
    static boolean enabled(SharedPreferences p) {
        // Only an explicit boolean opt-in may enable notifications.
        try { return p.getBoolean("daily_reminder",false); }
        catch (ClassCastException invalid) { return false; }
    }
    static int minutes(SharedPreferences p) {
        int value;
        try { value = p.getInt("reminder_minutes",480); }
        catch (ClassCastException legacy) {
            try { value = Integer.parseInt(p.getString("reminder_minutes","")); }
            catch (ClassCastException | NumberFormatException invalid) { return 480; }
        }
        return value >= 0 && value < 1440 ? value : 480;
    }
    static void schedule(Context c) {
        SharedPreferences p=c.getSharedPreferences("calendar_settings",Context.MODE_PRIVATE);
        AlarmManager manager=c.getSystemService(AlarmManager.class);
        PendingIntent intent=alarm(c);
        manager.cancel(intent);
        if(!enabled(p) || !allowed(c)) return;
        long next=nextAlarmMillis(System.currentTimeMillis(),java.util.TimeZone.getDefault(),minutes(p));
        // An inexact local alarm follows Doze and requires no exact-alarm permission.
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,intent);
    }
    // Reapply the requested wall time on each civil date, even after a DST gap.
    static long nextAlarmMillis(long now,java.util.TimeZone zone,int minutes) {
        if(minutes<0 || minutes>=1440)minutes=480;
        Calendar date=Calendar.getInstance(zone);
        date.setTimeInMillis(now);
        for(int offset=0;offset<3;offset++) {
            Calendar candidate=(Calendar)date.clone();
            candidate.set(Calendar.HOUR_OF_DAY,minutes/60);
            candidate.set(Calendar.MINUTE,minutes%60);
            candidate.set(Calendar.SECOND,0);
            candidate.set(Calendar.MILLISECOND,0);
            long instant=candidate.getTimeInMillis();
            if(instant>now)return instant;
            date.add(Calendar.DAY_OF_MONTH,1);
        }
        throw new IllegalStateException("Unable to schedule daily reminder");
    }
    @Override public void onReceive(Context c,Intent intent) {
        c=CalendarPreferences.localized(c);
        if(FIRE.equals(intent.getAction()) && enabled(CalendarPreferences.prefs(c)) && allowed(c)) {
            ChurchDate d=CalendarPreferences.date(c,ChurchDate.today());
            try {
                CalendarData.Day record=d.record(CalendarData.load(c));
                String label=DayAppearance.title(d.movable().isEmpty()?record.headline():d.movable(),d.locale);
                NotificationManager manager=c.getSystemService(NotificationManager.class);
                Notification.Builder notification;
                if(Build.VERSION.SDK_INT>=26) {
                    manager.createNotificationChannel(new NotificationChannel(CHANNEL,c.getString(R.string.notification_channel),NotificationManager.IMPORTANCE_DEFAULT));
                    notification=new Notification.Builder(c,CHANNEL);
                } else notification=new Notification.Builder(c);
                Intent open=new Intent(c,MainActivity.class).putExtra("open_today",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
                notification.setSmallIcon(R.drawable.ic_notification).setColor(CalendarUi.WINE)
                    .setContentTitle(d.weekday()+" · "+ChurchDate.format(d.old,d.locale)+" "+CalendarPreferences.label(c))
                    .setContentText(label).setStyle(new Notification.BigTextStyle().bigText(label))
                    .setContentIntent(PendingIntent.getActivity(c,673,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT))
                    .setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER);
                manager.notify(673,notification.build());
            } catch (Exception error) {android.util.Log.e("CalendarReminder","Daily entry",error);}
        }
        schedule(c);
    }
}
