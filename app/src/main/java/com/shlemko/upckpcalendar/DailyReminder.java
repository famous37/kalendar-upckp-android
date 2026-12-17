package com.shlemko.upckpcalendar;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.Calendar;

public final class DailyReminder extends BroadcastReceiver {
    private static final String FIRE="com.shlemko.upckpcalendar.DAILY", CHANNEL="church_day";
    private static final String OPEN_DAY="com.shlemko.upckpcalendar.OPEN_REMINDER";
    private static final String EXTRA_DAY="reminder_civil_jdn";
    static final String LAST_DAY="last_posted_reminder_jdn";

    static Intent openIntent(Context c,int jdn) {
        return new Intent(c,MainActivity.class).setAction(OPEN_DAY).putExtra(EXTRA_DAY,jdn)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }
    // MainActivity is exported. Treat the extra only as a bounded date, never an instruction.
    static int targetDay(Intent intent) {
        if (!OPEN_DAY.equals(intent.getAction())) return 0;
        int jdn=intent.getIntExtra(EXTRA_DAY,0);
        return CalendarMath.supported(jdn)?jdn:0;
    }
    static boolean alreadyPosted(SharedPreferences p,int jdn) {
        try { return p.getInt(LAST_DAY,0)==jdn; }
        catch (ClassCastException invalid) { return false; }
    }
    private static PendingIntent alarm(Context c,int flags) {
        return PendingIntent.getBroadcast(c,672,new Intent(c,DailyReminder.class).setAction(FIRE),
                PendingIntent.FLAG_IMMUTABLE|flags);
    }
    // Do not reschedule a live inexact alarm on every resume: a deferred delivery
    // just after its requested minute would otherwise get moved to tomorrow.
    static void recoverOnResume(Context c) {
        if (!enabled(CalendarPreferences.prefs(c))) return;
        if (!allowed(c) || alarm(c,PendingIntent.FLAG_NO_CREATE)==null) schedule(c);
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
        PendingIntent intent=alarm(c,PendingIntent.FLAG_UPDATE_CURRENT);
        manager.cancel(intent);
        if(!enabled(p) || !allowed(c)) {
            intent.cancel();
            return;
        }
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
    static String title(Context c,ChurchDate date){
        boolean churchFirst=CalendarPreferences.churchFirst(c);
        return date.weekday()+" · "+ChurchDate.full(date.primaryDate(churchFirst),date.locale)
            +" · "+CalendarPreferences.dateLabel(c,date,churchFirst);
    }
    @Override public void onReceive(Context c,Intent intent) {
        c=CalendarPreferences.localized(c);
        SharedPreferences prefs=CalendarPreferences.prefs(c);
        int today=ChurchDate.today();
        if(FIRE.equals(intent.getAction()) && enabled(prefs) && allowed(c) && !alreadyPosted(prefs,today)) {
            ChurchDate d=CalendarPreferences.date(c,today);
            try {
                CalendarData.Day record=d.record(CalendarData.load(c));
                String label=String.join(" · ",CommemorationUi.titles(d,record));
                if(label.isEmpty())label=c.getString(R.string.open_calendar);
                NotificationManager manager=c.getSystemService(NotificationManager.class);
                Notification.Builder notification;
                if(Build.VERSION.SDK_INT>=26) {
                    manager.createNotificationChannel(new NotificationChannel(CHANNEL,c.getString(R.string.notification_channel),NotificationManager.IMPORTANCE_DEFAULT));
                    notification=new Notification.Builder(c,CHANNEL);
                } else notification=new Notification.Builder(c);
                Intent open=openIntent(c,d.jdn);
                notification.setSmallIcon(R.drawable.ic_notification).setColor(CalendarUi.WINE)
                    .setContentTitle(title(c,d))
                    .setContentText(label).setStyle(new Notification.BigTextStyle().bigText(label))
                    .setContentIntent(PendingIntent.getActivity(c,673,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT))
                    .setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER);
                manager.notify(673,notification.build());
                // A clock change or delivery retry must not re-alert on this local day.
                prefs.edit().putInt(LAST_DAY,d.jdn).apply();
            } catch (Exception error) {android.util.Log.e("CalendarReminder","Daily entry",error);}
        }
        schedule(c);
    }
}
