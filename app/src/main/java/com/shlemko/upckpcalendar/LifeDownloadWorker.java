package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import androidx.work.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.concurrent.TimeUnit;
import org.json.JSONException;

/** A requested personal collection, fetched one article at a time over unmetered access.
 * Use bounded work, atomic entries and a durable cursor. A missing title cannot block later days. */
public final class LifeDownloadWorker extends Worker {
    private static final String TASK="save-lives-v1";
    static SharedPreferences state(Context c){return c.getSharedPreferences(TASK,Context.MODE_PRIVATE);}
    public LifeDownloadWorker(Context c,WorkerParameters params){super(c,params);}
    static void start(Context c){
        state(c).edit().putBoolean("running",true).apply();
        WorkManager.getInstance(c).enqueueUniqueWork(TASK,ExistingWorkPolicy.KEEP,job());
    }
    static void stop(Context c){
        state(c).edit().putBoolean("running",false).apply();
        WorkManager.getInstance(c).cancelUniqueWork(TASK);
    }
    private static OneTimeWorkRequest job(){
        return new OneTimeWorkRequest.Builder(LifeDownloadWorker.class)
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED)
                        .setRequiresStorageNotLow(true).build())
                .setBackoffCriteria(BackoffPolicy.LINEAR,2,TimeUnit.MINUTES).build();
    }
    static ArrayList<String> books(Context c)throws JSONException{
        return new ArrayList<>(new LinkedHashSet<>(LifeBooks.editions(c).values()));
    }
    private Result finish(boolean done){
        state(getApplicationContext()).edit().putBoolean("running",false)
                .putBoolean("done",done).putInt("cursor",0).putInt("pass",0).apply();
        return Result.success();
    }
    @Override public Result doWork(){
        Context c=getApplicationContext();
        SharedPreferences prefs=state(c);
        try{
            ArrayList<String> titles=books(c);
            int cursor=prefs.getInt("cursor",0),pass=prefs.getInt("pass",0);
            long end=SystemClock.elapsedRealtime()+240000;
            int consecutive=0;
            while(cursor<titles.size()){
                if(isStopped()||!prefs.getBoolean("running",false))return Result.success();
                if(SystemClock.elapsedRealtime()>=end){
                    WorkManager.getInstance(c).enqueueUniqueWork(TASK,ExistingWorkPolicy.APPEND_OR_REPLACE,job());
                    return Result.success();
                }
                String slug=titles.get(cursor);
                if(LifeBooks.stored(c,slug)==null){
                    try{
                        LifeBooks.save(c,slug);
                        consecutive=0;
                    }catch(IOException failure){
                        if(failure instanceof LifeBooks.SlowDown||++consecutive>=4){
                            if(getRunAttemptCount()<4)return Result.retry();
                            return finish(false);
                        }
                    }
                    Thread.sleep(1250);
                }
                prefs.edit().putInt("cursor",++cursor).apply();
            }
            for(String title:titles){
                if(LifeBooks.stored(c,title)!=null)continue;
                if(pass>=2)return finish(false);
                prefs.edit().putInt("cursor",0).putInt("pass",pass+1).apply();
                return Result.retry();
            }
            return finish(true);
        }catch(InterruptedException interrupted){
            Thread.currentThread().interrupt();
            return Result.retry();
        }catch(JSONException|IllegalArgumentException ex){
            return finish(false);
        }
    }
}
