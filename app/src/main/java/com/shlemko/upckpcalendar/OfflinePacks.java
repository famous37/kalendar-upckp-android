package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.AssetManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.json.JSONArray;
import org.json.JSONObject;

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
        ui.above(body,ui.body(en?"These files are bundled with the app. They cannot be removed or downloaded separately. This check runs offline.":
                "Файли входять до застосунку. Окремо вилучати чи завантажувати їх неможливо. Перевірка відбувається без інтернету.",ui.ink),8);
        status=ui.sectionLabel("");
        status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.above(body,status,12);
        results=ui.column();body.addView(results);
        ui.above(body,ui.metadata(en?
                "Sizes show uncompressed file contents. The check compares each file’s size and CRC-32 checksum with the installed package. If a check fails again, update the app. Back up personal entries before reinstalling.":
                "Наведено обсяг вмісту без стиснення. Розмір і контрольну суму CRC-32 кожного файлу звіряємо з пакетом застосунку. Якщо повторна перевірка виявить помилку, оновіть застосунок. Перед перевстановленням створіть резервну копію особистих записів.",ui.muted),16);
        recheck=dialog.action(en?"Check again":"Перевірити ще раз",this::audit);
        dialog.dialog.setOnDismissListener(d->{if(work!=null)work.cancel(true);});
    }
    static void show(MainActivity a){
        OfflinePacks p=new OfflinePacks(a);p.dialog.show();p.audit();
    }
    // Read package metadata once per audit, including APK splits if present.
    // Missing metadata is reported separately from damaged or unreadable assets.
    private static Map<String,ZipEntry> metadata(Context context,List<Pack> packs)throws InterruptedException{
        Map<String,ZipEntry> result=new HashMap<>();
        ApplicationInfo app=context.getApplicationInfo();
        List<String> archives=new ArrayList<>();
        archives.add(app.sourceDir);
        if(app.splitSourceDirs!=null)archives.addAll(Arrays.asList(app.splitSourceDirs));
        for(String archive:archives){
            try(ZipFile apk=new ZipFile(archive)){
                for(Pack pack:packs)for(String path:pack.paths){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                    ZipEntry entry=apk.getEntry("assets/"+path);
                    if(entry!=null&&entry.getCrc()>=0&&entry.getSize()>=0)result.put(path,entry);
                }
            }catch(IOException|RuntimeException inaccessible){/* Still test AssetManager readability. */}
        }
        return result;
    }
    private static final class Pack {
        final String label;
        final Set<String> paths=new LinkedHashSet<>();
        final int expected;
        long bytes;
        int count,verified;
        String firstProblem="";
        boolean valid=true;
        Pack(String label,int expected,String... files){
            this.label=label;this.expected=expected;
            paths.addAll(Arrays.asList(files));
        }
        boolean ready(){return valid&&count==expected&&paths.size()==expected;}
        void inspect(AssetManager assets,byte[] block,Map<String,ZipEntry> expected)throws InterruptedException{
            for(String path:paths){
                if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                try(InputStream in=assets.open(path,AssetManager.ACCESS_STREAMING)){
                    ZipEntry entry=expected.get(path);
                    bytes+=OfflineIntegrity.check(in,block,entry);
                    count++;
                    if(entry!=null)verified++;
                }catch(IOException|RuntimeException ex){
                    valid=false;
                    if(firstProblem.isEmpty())firstProblem=path;
                }
            }
        }
    }
    // The public edition has a built-in sample; the personal edition
    // supplies its own indexed bilingual corpus. Verify every original and
    // translated file referenced by that index, even aliases of a single life.
    private Pack lifeShelf(Context context){
        boolean personal=context.getPackageName().endsWith(".personaltest");
        String title=en?"Extended offline lives":"Розширені житія офлайн";
        try{
            String[] installed=context.getAssets().list("lives-uk");
            if(installed==null||installed.length==0){
                if(!personal)return null;
                throw new IOException("Missing shelf");
            }
            JSONObject index=new JSONObject(Artwork.assetText(context,"lives-uk/index.json"));
            if(index.length()!=42&&index.length()!=1691)throw new IOException("Invalid life index");
            Set<String> paths=new LinkedHashSet<>();paths.add("lives-uk/index.json");
            for(java.util.Iterator<String> keys=index.keys();keys.hasNext();){
                JSONArray row=index.getJSONArray(keys.next());
                if(row.length()!=4||!row.getString(0).matches("[0-9]{4}")
                        ||row.getString(1).trim().isEmpty()||row.getString(3).trim().isEmpty()
                        ||row.getJSONArray(2).length()==0)throw new IOException("Invalid life entry");
                String code=row.getString(0);
                paths.add("lives-uk/"+code+".json");
                paths.add("lives-uk/en-"+code+".json");
            }
            // Fixed corpus: 1,691 index keys alias 1,675 complete pairs.
            // A damaged index must not hide missing works by reusing codes.
            if(index.length()==1691&&paths.size()!=3351)throw new IOException("Incomplete life corpus");
            if(index.length()==42&&paths.size()!=85)throw new IOException("Incomplete life sample");
            if(index.length()==42)title=en?"Sample of extended offline lives":"Зразок розширеної збірки житій";
            return new Pack(title,paths.size(),paths.toArray(new String[0]));
        }catch(Exception invalid){
            Pack missing=new Pack(title,1,"lives-uk/index.json");
            missing.valid=false;
            missing.firstProblem="lives-uk/index.json";
            return missing;
        }
    }
    static String[] prayerbookFiles(){
        return new String[]{PrayerBookCorpus.ASSET,"prayerbook-rights.md",PrayerBookTranslit.ASSET,PrayerBookPresentation.ASSET,PrayerBookSections.ASSET};
    }
    private List<Pack> inventory(Context context){
        List<Pack> list=new ArrayList<>();
        list.add(new Pack(en?"Calendar and rubrics":"Календар та устав",14,"widget-thoughts.json","church-history.json",
                "calendar.json","calendar_en_2027.json","lectionary_cycle.json","source_calendar_2018.json",
                "articles/calendar-uk.json","articles/calendar-en.json","art/credits.json",
                "source-register.json","print-art-attribution.md","qr-license.txt","daily-thoughts.json","daily-thoughts-rights.md"));
        list.add(new Pack(en?"Built-in lives and links":"Вбудовані житія та покликання",7,
                "saints-starter.json","saint-links.json","saint-lives-uk.json","saint-lives-en.json","saint-editions.json",
                "saint-periods.json","saint-life-errata.json"));
        Pack shelf=lifeShelf(context);
        if(shelf!=null)list.add(shelf);
        list.add(new Pack(en?"Readings in Ukrainian":"Читання українською",2,"readings-uk.json","psalter-uk.json"));
        list.add(new Pack(en?"Readings in English":"Читання англійською",2,"readings-en.json","psalter-en.json"));
        list.add(new Pack(en?"Orthodox prayer book":"Православний молитовник",prayerbookFiles().length,prayerbookFiles()));
        list.add(new Pack(en?"Typefaces":"Шрифти",3,"fonts/NotoSerif-Regular.ttf","fonts/NotoSerif-Bold.ttf","fonts/LICENSE.txt"));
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
                Map<String,ZipEntry> expected=metadata(context,packs);
                for(int i=0;i<packs.size();i++){
                    Pack pack=packs.get(i);
                    String label=pack.label+" · "+(i+1)+" / "+packs.size();
                    a.runOnUiThread(()->{
                        if(dialog.dialog.isShowing()&&!a.isFinishing()&&!a.isDestroyed())status.setText(label);
                    });
                    pack.inspect(context.getAssets(),block,expected);
                }
                a.runOnUiThread(()->finish(packs));
            }catch(InterruptedException stopped){Thread.currentThread().interrupt();}
            catch(RuntimeException unavailable){a.runOnUiThread(()->finish(null));}
        });
    }
    private void finish(List<Pack> packs){
        if(!dialog.dialog.isShowing()||a.isFinishing()||a.isDestroyed())return;
        recheck.setEnabled(true);recheck.setAlpha(1);
        if(packs==null){status.setText(en?"Check unavailable. Try again.":"Не вдалося перевірити файли. Спробуйте ще раз.");return;}
        long total=0;boolean ready=true,complete=true;
        for(Pack item:packs){
            total+=item.bytes;ready&=item.ready();
            ui.heading(results,item.label);
            boolean checked=item.verified==item.count;
            complete&=checked;
            String note=!item.ready()?(en?"Missing or damaged":"Бракує файлів або їх пошкоджено"):
                    checked?(en?"Verified":"Перевірено"):(en?"Readable":"Доступно для читання");
            ui.above(results,ui.body(note+" · "+item.count+" / "+item.expected+" · "+size(item.bytes),item.ready()?ui.muted:ui.accent),4);
            if(!checked)ui.above(results,ui.metadata((en?"CRC-32 verified":"Звірено CRC-32")+" · "+item.verified+" / "+item.count,ui.muted),4);
            if(!item.ready())ui.above(results,ui.metadata(item.firstProblem.isEmpty()?
                    (en?"Check the collection index.":"Перевірте перелік файлів збірки."):
                    (en?"First failed file · ":"Перший проблемний файл · ")+item.firstProblem,ui.accent),4);
        }
        status.setText(a.getString(R.string.pack_result,!ready?(en?"Check failed. Try again.":"Виявлено помилки. Перевірте ще раз."):
                complete?(en?"Verified offline":"Перевірено офлайн"):
                (en?"Readable files · some checksums unavailable":"Файли читаються · не всі контрольні суми доступні"),size(total)));
    }
}
