package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.res.AssetManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.json.JSONArray;

/** Read-only audit of the installed application's bundled assets. No network or private files. */
final class OfflinePacks {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    // The release inventory is also checked in the Pages build workflow.
    private static final int ICON_COUNT=221,PRINT_COUNT=35;
    private final MainActivity a;
    private final CalendarUi ui;
    private final boolean en;
    private final LinearLayout results;
    private final TextView status,recheck;
    private final CalendarDialog dialog;
    private Future<?> work;
    private OfflinePacks(MainActivity a){
        this.a=a;
        ui=a.ui;
        en="en".equals(a.date.locale.getLanguage());
        LinearLayout body=ui.page();
        dialog=new CalendarDialog(a,en?"Offline content":"Матеріяли офлайн",ui.scroll(body));
        ui.above(body,ui.body(en?"These files come with the app. The check reads the installed files without using the internet.":
                "Файли входять до застосунку. Перевірка відбувається на пристрої без з’єднання з інтернетом.",ui.ink),8);
        status=ui.sectionLabel("");
        status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.above(body,status,12);
        results=ui.column();body.addView(results);
        ui.above(body,ui.metadata(en?
                "The count covers readable, non-empty files. Sizes refer to their contents, not the installed app. If files are missing, check for an update.":
                "Підраховано непорожні файли, які вдалося прочитати. Зазначено обсяг їхнього вмісту. Якщо бракує файлів, перевірте наявність оновлення.",ui.muted),16);
        recheck=dialog.action(en?"Check again":"Перевірити ще раз",this::audit);
        dialog.dialog.setOnDismissListener(d->{if(work!=null)work.cancel(true);});
    }
    static void show(MainActivity a){
        OfflinePacks p=new OfflinePacks(a);p.dialog.show();p.audit();
    }
    private static final class Pack {
        final String label;
        final Set<String> paths=new LinkedHashSet<>();
        final int expected;
        long bytes;
        int count;
        boolean valid=true;
        Pack(String label,int expected,String... files){
            this.label=label;this.expected=expected;
            paths.addAll(Arrays.asList(files));
        }
        boolean ready(){return valid&&count==expected&&paths.size()==expected;}
        void inspect(AssetManager assets,byte[] block)throws InterruptedException{
            for(String path:paths){
                if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                try(InputStream in=assets.open(path,AssetManager.ACCESS_STREAMING)){
                    long size=0;int got;
                    while((got=in.read(block))!=-1){
                        if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                        size+=got;
                    }
                    if(size>0){bytes+=size;count++;}
                }catch(IOException|RuntimeException ex){valid=false;}
            }
        }
    }
    private List<Pack> inventory(Context context){
        List<Pack> list=new ArrayList<>();
        list.add(new Pack(en?"Calendar and rubrics":"Календар та устав",7,"saints-starter.json",
                "calendar.json","calendar_en_2027.json","lectionary_cycle.json",
                "articles/calendar-uk.json","articles/calendar-en.json","art/credits.json"));
        list.add(new Pack(en?"Readings in Ukrainian":"Читання українською",2,"readings-uk.json","psalter-uk.json"));
        list.add(new Pack(en?"Readings in English":"Читання англійською",2,"readings-en.json","psalter-en.json"));
        list.add(new Pack(en?"Typefaces":"Шрифти",2,"fonts/NotoSerif-Regular.ttf","fonts/NotoSerif-Bold.ttf"));
        for(String lang:new String[]{"uk","en"}){
            String title="uk".equals(lang)?(en?"Commentaries in Ukrainian":"Тлумачення українською"):
                    (en?"Commentaries in English":"Тлумачення англійською");
            String name="patristic-"+lang+".json";
            try{
                JSONArray works=new org.json.JSONObject(Artwork.assetText(context,name)).getJSONArray("works");
                Set<String> paths=new LinkedHashSet<>();
                paths.add(name);
                for(int i=0;i<works.length();i++){
                    String file=works.getJSONObject(i).getString("asset");
                    if(!file.matches("patristic-"+lang+"/[0-9a-f]{24}[.]json"))throw new IOException();
                    paths.add(file);
                }
                if(paths.size()<2)throw new IOException();
                list.add(new Pack(title,paths.size(),paths.toArray(new String[0])));
            }catch(Exception invalid){list.add(new Pack(title,1));}
        }
        Pack icons=new Pack(en?"Icon gallery":"Галерея ікон",ICON_COUNT);
        try{
            JSONArray rows=new JSONArray(Artwork.assetText(context,"art/credits.json"));
            for(int i=0;i<rows.length();i++){
                String id=rows.getJSONObject(i).getString("id");
                if(!id.matches("[a-z0-9_]+")||!icons.paths.add("art/"+id+".webp"))icons.valid=false;
            }
        }catch(Exception unavailable){icons.valid=false;}
        list.add(icons);
        Pack print=new Pack(en?"Print illustrations":"Ілюстрації для друку",PRINT_COUNT);
        try{
            String[] files=context.getAssets().list("print-art");
            if(files==null)throw new IOException();
            Set<String> ids=new LinkedHashSet<>();
            for(String filename:files){
                if(!filename.matches("[a-z0-9_]+\\.(webp|png)"))continue;
                String id=filename.substring(0,filename.lastIndexOf('.'));
                if(!PrintArtwork.title(id,en).isEmpty()&&ids.add(id))print.paths.add("print-art/"+filename);
            }
        }catch(IOException|RuntimeException unavailable){print.valid=false;}
        list.add(print);
        return list;
    }
    private String size(long n){
        return String.format(a.date.locale,"%.2f %s",n/1048576.0,en?"MiB":"МіБ");
    }
    private void audit(){
        results.removeAllViews();
        status.setText(en?"Checking files…":"Перевіряємо файли…");
        recheck.setEnabled(false);recheck.setAlpha(.5f);
        Context context=a.getApplicationContext();
        work=IO.submit(()->{
            try{
                List<Pack> packs=inventory(context);
                byte[] block=new byte[32768];
                for(Pack pack:packs)pack.inspect(context.getAssets(),block);
                a.runOnUiThread(()->finish(packs));
            }catch(InterruptedException stopped){Thread.currentThread().interrupt();}
            catch(RuntimeException unavailable){a.runOnUiThread(()->finish(null));}
        });
    }
    private void finish(List<Pack> packs){
        if(!dialog.dialog.isShowing()||a.isFinishing()||a.isDestroyed())return;
        recheck.setEnabled(true);recheck.setAlpha(1);
        if(packs==null){status.setText(en?"Check unavailable.":"Не вдалося перевірити файли.");return;}
        long total=0;boolean ready=true;
        for(Pack item:packs){
            total+=item.bytes;ready&=item.ready();
            ui.heading(results,item.label);
            String note=item.ready()?(en?"Available":"Доступно"):(en?"Incomplete":"Неповний комплект");
            ui.above(results,ui.body(note+" · "+item.count+" / "+item.expected+" · "+size(item.bytes),item.ready()?ui.muted:ui.accent),4);
        }
        status.setText((ready?(en?"Available offline":"Доступно офлайн"):(en?"Some files are missing":"Бракує частини файлів"))+" · "+size(total));
    }
}
