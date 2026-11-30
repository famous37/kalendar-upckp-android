package com.shlemko.upckpcalendar;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class UpdateCheck extends JobService {
    private static final int ID=41002;
    private static final String RELEASES="https://github.com/famous37/kalendar-upckp-android/releases";
    private static final String API="https://api.github.com/repos/famous37/kalendar-upckp-android/releases?per_page=20";
    private static final String CHANNEL="calendar_updates";
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    private volatile java.util.concurrent.Future<?> task;
    static void schedule(Context c){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(!c.getSharedPreferences("calendar_settings",0).getBoolean("daily_updates",true)){js.cancel(ID);return;}
        if(js.getPendingJob(ID)==null)js.schedule(new JobInfo.Builder(ID,new ComponentName(c,UpdateCheck.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(24L*60*60*1000).setPersisted(true).build());
    }
    private static int[] version(String tag){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-.]beta[.-](\\d+))?$").matcher(tag);
        if(!m.matches())throw new IllegalArgumentException("version");
        return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),m.group(4)==null?Integer.MAX_VALUE:Integer.parseInt(m.group(4))};
    }
    static boolean newer(String tag,String installed){int[] a=version(tag),b=version(installed);for(int i=0;i<a.length;i++)if(a[i]!=b[i])return a[i]>b[i];return false;}
    private static String fetch() throws Exception{
        HttpURLConnection conn=(HttpURLConnection)new URL(API).openConnection();
        conn.setConnectTimeout(12000);conn.setReadTimeout(12000);conn.setRequestProperty("Accept","application/vnd.github+json");conn.setRequestProperty("User-Agent","Orthodox-Church-Calendar");
        try{if(conn.getResponseCode()!=200)throw new java.io.IOException("HTTP "+conn.getResponseCode());
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>2_000_000)throw new java.io.IOException("too large");}
                JSONArray releases=new JSONArray(new String(out.toByteArray(),StandardCharsets.UTF_8));String best=BuildConfig.VERSION_NAME;
                for(int i=0;i<releases.length();i++){JSONObject row=releases.getJSONObject(i);if(row.optBoolean("draft"))continue;
                    String tag=row.optString("tag_name");boolean apk=false;JSONArray assets=row.optJSONArray("assets");
                    for(int k=0;assets!=null&&k<assets.length();k++)if(assets.getJSONObject(k).optString("name").endsWith(".apk"))apk=true;
                    try{if(apk&&newer(tag,best))best=tag;}catch(IllegalArgumentException ignored){}
                }return best;
            }
        }finally{conn.disconnect();}
    }
    static void manual(MainActivity a){
        WORK.execute(()->{try{String tag=fetch();boolean update=newer(tag,BuildConfig.VERSION_NAME);
            a.runOnUiThread(()->{if(a.isFinishing()||a.isDestroyed())return;
                AlertDialog.Builder dialog=new AlertDialog.Builder(a).setMessage(update?a.getString(R.string.update_available,tag):a.getString(R.string.update_none)).setNegativeButton(R.string.close,null);
                if(update)dialog.setPositiveButton(R.string.update_open,(d,w)->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(RELEASES))));
                dialog.show();});
        }catch(Exception e){a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed())new AlertDialog.Builder(a).setMessage(R.string.update_error).setPositiveButton(R.string.close,null).show();});}});
    }
    @Override public boolean onStartJob(JobParameters params){
        task=WORK.submit(()->{boolean retry=false;try{String tag=fetch();
            if(!Thread.currentThread().isInterrupted()&&newer(tag,BuildConfig.VERSION_NAME)){
                android.content.SharedPreferences prefs=getSharedPreferences("calendar_settings",0);
                if(!prefs.getBoolean("daily_updates",true)||tag.equals(prefs.getString("notified_update","")))return;
                if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
                NotificationManager nm=getSystemService(NotificationManager.class);if(!nm.areNotificationsEnabled())return;
                Notification.Builder nb;
                if(Build.VERSION.SDK_INT>=26){nm.createNotificationChannel(new NotificationChannel(CHANNEL,getString(R.string.update_channel),NotificationManager.IMPORTANCE_DEFAULT));nb=new Notification.Builder(this,CHANNEL);}else nb=new Notification.Builder(this);
                PendingIntent open=PendingIntent.getActivity(this,ID,new Intent(Intent.ACTION_VIEW,Uri.parse(RELEASES)),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                nm.notify(ID,nb.setSmallIcon(R.drawable.ic_notification).setContentTitle(getString(R.string.update_available,tag)).setContentText(getString(R.string.update_open)).setContentIntent(open).setAutoCancel(true).build());
                prefs.edit().putString("notified_update",tag).apply();
            }
        }catch(Exception e){retry=true;}finally{if(!Thread.currentThread().isInterrupted())jobFinished(params,retry);}});
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){if(task!=null)task.cancel(true);return true;}
}