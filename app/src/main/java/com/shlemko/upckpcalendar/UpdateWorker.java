package com.shlemko.upckpcalendar;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import androidx.work.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public final class UpdateWorker extends Worker {
    static final String DAILY="calendar-release-daily", FIRST="calendar-release-initial";
    static final String PAGE="https://github.com/famous37/kalendar-upckp-android/releases";
    private static final String API="https://api.github.com/repos/famous37/kalendar-upckp-android/releases?per_page=30";
    private static final String CHANNEL="calendar-updates";
    static final long DAY=86400000L;
    public UpdateWorker(Context context,WorkerParameters params){super(context,params);}
    static SharedPreferences state(Context c){return c.getSharedPreferences("release_update_state",Context.MODE_PRIVATE);}
    static boolean enabled(Context c){return !BuildConfig.PLAY_DISTRIBUTION && CalendarPreferences.readBoolean(CalendarPreferences.prefs(c),"auto_updates",true);}
    static void schedule(Context c){
        WorkManager wm=WorkManager.getInstance(c.getApplicationContext());
        if(!enabled(c)){
            wm.cancelUniqueWork(DAILY);wm.cancelUniqueWork(FIRST);
            if(BuildConfig.PLAY_DISTRIBUTION){
                state(c).edit().clear().apply();
                NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
                if(nm!=null)nm.cancel(321);
                // Release-specific PendingIntents have distinct data URIs; removing the
                // notification removes their user-facing entry point.
            }
            return;
        }
        Constraints constraints=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        wm.enqueueUniquePeriodicWork(DAILY,ExistingPeriodicWorkPolicy.KEEP,
            new PeriodicWorkRequest.Builder(UpdateWorker.class,24,TimeUnit.HOURS)
                .setInitialDelay(24,TimeUnit.HOURS).setConstraints(constraints).build());
        if(System.currentTimeMillis()-state(c).getLong("last_attempt",0)>=DAY){
            wm.enqueueUniqueWork(FIRST,ExistingWorkPolicy.KEEP,new OneTimeWorkRequest.Builder(UpdateWorker.class)
                .setConstraints(constraints).build());
        }
    }
    @Override public Result doWork(){
        if(!enabled(getApplicationContext()))return Result.success();
        try{check(getApplicationContext(),true,false);return Result.success();}
        catch(Exception e){return getRunAttemptCount()<2?Result.retry():Result.success();}
    }
    static String latest(Context c){
        if(BuildConfig.PLAY_DISTRIBUTION)return "";
        String v=state(c).getString("tag","");
        ReleaseVersion found=ReleaseVersion.parse(v),current=ReleaseVersion.parse(BuildConfig.VERSION_NAME);
        return found!=null&&current!=null&&found.compareTo(current)>0?v:"";
    }
    static synchronized String check(Context c,boolean automatic,boolean force)throws Exception{
        if(BuildConfig.PLAY_DISTRIBUTION)return "";
        SharedPreferences prefs=state(c);
        long now=System.currentTimeMillis();
        if(automatic&&!enabled(c))return latest(c);
        if(!force&&now-prefs.getLong("last_success",0)<DAY){
            String cached=latest(c);
            if(automatic&&enabled(c)&&!cached.isEmpty()&&!cached.equals(prefs.getString("notified",""))&&notifyUpdate(c,cached,releaseUrl(c)))
                prefs.edit().putString("notified",cached).apply();
            return cached;
        }
        prefs.edit().putLong("last_attempt",now).apply();
        HttpURLConnection connection=(HttpURLConnection)new URL(API).openConnection();
        connection.setConnectTimeout(12000);connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept","application/vnd.github+json");
        connection.setRequestProperty("User-Agent","Orthodox-Church-Calendar/"+BuildConfig.VERSION_NAME);
        connection.setInstanceFollowRedirects(false);
        try{
            if(connection.getResponseCode()!=200)throw new IOException("Release check failed");
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            try(InputStream in=connection.getInputStream()){
                byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1){out.write(bytes,0,n);if(out.size()>3000000)throw new IOException("Response too large");}
            }
            JSONArray releases=new JSONArray(out.toString(StandardCharsets.UTF_8.name()));
            ReleaseVersion current=ReleaseVersion.parse(BuildConfig.VERSION_NAME),best=current;
            String tag="",url="";
            for(int i=0;i<releases.length();i++){
                JSONObject r=releases.optJSONObject(i);if(r==null||r.optBoolean("draft"))continue;
                if(current.stage==3&&r.optBoolean("prerelease"))continue;
                String t=r.optString("tag_name");
                ReleaseVersion v=ReleaseVersion.parse(t);
                if(v==null||v.compareTo(best)<=0)continue;
                JSONArray assets=r.optJSONArray("assets");boolean apk=false;
                if(assets!=null)for(int k=0;k<assets.length();k++){JSONObject asset=assets.optJSONObject(k);if(asset!=null&&asset.optString("name").toLowerCase(java.util.Locale.ROOT).endsWith("-signed.apk"))apk=true;}
                if(!apk)continue;
                String candidate=r.optString("html_url");
                if(!candidate.startsWith(PAGE+"/tag/"))continue;
                best=v;tag=t;url=candidate;
            }
            prefs.edit().putLong("last_success",System.currentTimeMillis()).putString("tag",tag).putString("url",url).apply();
            if(automatic&&enabled(c)&&!tag.isEmpty()&&!tag.equals(prefs.getString("notified",""))&&notifyUpdate(c,tag,url))
                prefs.edit().putString("notified",tag).apply();
            return tag;
        }finally{connection.disconnect();}
    }
    static String releaseUrl(Context c){
        if(BuildConfig.PLAY_DISTRIBUTION)return ExternalLinks.PLAY_LISTING;
        String url=state(c).getString("url","");
        return url.startsWith(PAGE+"/tag/")?url:PAGE;
    }
    private static boolean notifyUpdate(Context context,String tag,String url){
        if(!enabled(context))return false;
        if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;
        Context c=CalendarPreferences.localized(context);
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm==null||!nm.areNotificationsEnabled())return false;
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(CHANNEL,c.getString(R.string.update_channel),NotificationManager.IMPORTANCE_DEFAULT));
        Intent open=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
        PendingIntent intent=PendingIntent.getActivity(c,321,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c);
        nm.notify(321,builder.setSmallIcon(R.drawable.ic_notification).setContentTitle(c.getString(R.string.update_available))
            .setContentText(c.getString(R.string.update_notification,tag)).setContentIntent(intent).setAutoCancel(true).build());
        return true;
    }
}
