package com.shlemko.upckpcalendar;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;

final class PsalterReader {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private PsalterReader(){}
    static void show(MainActivity a,ChurchDate date){
        boolean en="en".equals(date.locale.getLanguage());
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog dialog=new CalendarDialog(a,en?"Psalter":"Псалтир",ui.scroll(body));
        body.addView(ui.sectionLabel(date.weekday()+" · "+ChurchDate.full(date.civil,date.locale)));
        for(String line:PsalterCycle.notes(date.jdn,date.calendarStyle,en))
            ui.above(body,ui.body(line,ui.ink),8);
        ui.heading(body,en?"All kathismas":"Усі кафизми");
        TextView status=ui.metadata(en?"Loading…":"Завантаження…",ui.muted);
        body.addView(status);
        dialog.show();
        Context context=a.getApplicationContext();
        IO.execute(()->{
            try{
                JSONArray pack=new JSONArray(Artwork.assetText(context,en?"psalter-en.json":"psalter-uk.json"));
                if(pack.length()!=20)throw new IllegalArgumentException();
                String[] ranges=new String[20];
                for(int i=0;i<20;i++){
                    JSONArray group=pack.getJSONArray(i);
                    int start=group.getJSONArray(0).getInt(0),end=group.getJSONArray(group.length()-1).getInt(0);
                    ranges[i]=(start==end?(en?"Psalm ":"Псалом ")+start:(en?"Psalms ":"Псалми ")+start+"–"+end);
                }
                a.runOnUiThread(()->{
                    if(a.isDestroyed()||a.isFinishing()||!dialog.dialog.isShowing())return;
                    body.removeView(status);
                    for(int i=0;i<20;i++){
                        final int which=i;
                        String title=(en?"Kathisma ":"Кафизма ")+(i+1);
                        body.addView(ui.link(0,title,ranges[i],()->read(a,pack.optJSONArray(which),title,en)));
                    }
                });
            }catch(Exception bad){
                a.runOnUiThread(()->{if(dialog.dialog.isShowing())status.setText(en?"Psalter unavailable.":"Псалтир недоступний.");});
            }
        });
    }
    private static void read(MainActivity a,JSONArray group,String title,boolean en){
        LinearLayout body=a.ui.page();
        body.setKeepScreenOn(true);
        try{
            for(int i=0;i<group.length();i++){
                JSONArray ps=group.getJSONArray(i),rows=ps.getJSONArray(1);
                a.ui.heading(body,(en?"Psalm ":"Псалом ")+ps.getInt(0));
                StringBuilder text=new StringBuilder();
                for(int k=0;k<rows.length();k++){
                    JSONArray row=rows.getJSONArray(k);
                    if(k>0)text.append('\n');
                    String number=row.optString(0,"");
                    if(!number.isEmpty()&&!"0".equals(number))text.append(number).append("  ");
                    text.append(row.getString(1));
                }
                TextView block=a.ui.reading(text.toString(),CalendarUi.READING_SP,a.ui.ink);
                block.setTextIsSelectable(true);
                a.ui.above(body,block,8);
            }
            a.ui.above(body,a.ui.metadata(en?"Updated Brenton English Septuagint":"Біблія в перекладі Патріарха Філарета · УПЦ Київського Патріархату",a.ui.muted),14);
        }catch(Exception bad){
            body.removeAllViews();
            body.addView(a.ui.body(en?"Psalter unavailable.":"Псалтир недоступний.",a.ui.ink));
        }
        CalendarDialog.read(a,title,a.ui.scroll(body));
    }
}
