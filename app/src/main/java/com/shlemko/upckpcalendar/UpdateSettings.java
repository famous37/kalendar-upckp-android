package com.shlemko.upckpcalendar;
import android.app.AlertDialog;
import android.widget.*;
import android.view.View;
import java.text.DateFormat;
import java.util.Date;
final class UpdateSettings {
    static void show(MainActivity a){
        if(BuildConfig.PLAY_DISTRIBUTION){
            ExternalLinks.open(a,ExternalLinks.PLAY_LISTING);
            return;
        }
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        Switch automatic=new Switch(a);automatic.setText(R.string.auto_updates);
        ui.styleSwitch(automatic);automatic.setChecked(UpdateWorker.enabled(a));automatic.setMinHeight(ui.dp(48));
        automatic.setOnCheckedChangeListener((v,checked)->{
            CalendarPreferences.prefs(a).edit().putBoolean("auto_updates",checked).apply();UpdateWorker.schedule(a);
        });body.addView(automatic);
        ui.above(body,ui.text(a.getString(R.string.update_frequency),CalendarUi.META_SP,ui.muted),2);
        ui.above(body,ui.text(a.getString(R.string.current_version,BuildConfig.VERSION_NAME),CalendarUi.CONTROL_SP,ui.ink),16);
        TextView last=ui.text("",CalendarUi.META_SP,ui.muted);ui.above(body,last,5);
        TextView result=ui.text("",CalendarUi.CONTROL_SP,ui.ink);ui.above(body,result,8);
        TextView open=ui.button(a.getString(R.string.open_release),()->{
            ExternalLinks.open(a,UpdateWorker.releaseUrl(a));
        });ui.above(body,open,6);
        Runnable refresh=()->{
            long stamp=UpdateWorker.state(a).getLong("last_success",0);
            last.setText(stamp==0?a.getString(R.string.never_checked):a.getString(R.string.last_check,
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT,CalendarPreferences.language(a)).format(new Date(stamp))));
            String tag=UpdateWorker.latest(a);
            result.setText(tag.isEmpty()?(stamp==0?"":a.getString(R.string.up_to_date)):a.getString(R.string.available_version,tag));
            open.setVisibility(tag.isEmpty()?View.GONE:View.VISIBLE);
        };
        final TextView[] check=new TextView[1];
        check[0]=ui.button(a.getString(R.string.check_now),()->{
            check[0].setEnabled(false);result.setText(R.string.checking_updates);
            new Thread(()->{
                boolean ok=true;try{UpdateWorker.check(a.getApplicationContext(),false,true);}catch(Exception e){ok=false;}
                final boolean success=ok;
                a.runOnUiThread(()->{if(a.isFinishing()||a.isDestroyed())return;refresh.run();
                    if(!success)result.setText(R.string.update_error);check[0].setEnabled(true);});
            },"manual-release-check").start();
        });ui.above(body,check[0],8);
        ui.above(body,ui.text(a.getString(R.string.update_policy),CalendarUi.SMALL_SP,ui.muted),8);
        refresh.run();
        ScrollView scroll=ui.scroll(body);scroll.setFillViewport(false);
        CalendarDialog.read(a,a.getString(R.string.updates),scroll);
    }
}
