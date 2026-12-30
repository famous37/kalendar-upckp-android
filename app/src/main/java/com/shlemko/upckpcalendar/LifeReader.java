package com.shlemko.upckpcalendar;

import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** One date, one title, and plain Ukrainian paragraphs. No web views or embedded HTML. */
final class LifeReader {
    private LifeReader(){}
    private static JSONObject entries;
    static synchronized JSONArray local(MainActivity a,String id){
        try{
            if(entries==null){
                JSONObject result=new JSONObject(Artwork.assetText(a,"saint-lives-uk.json"));
                JSONArray existing=new JSONArray(Artwork.assetText(a,"saints-starter.json"));
                for(int i=0;i<existing.length();i++){
                    JSONObject entry=existing.getJSONObject(i),uk=entry.getJSONObject("uk");
                    String key="@"+entry.getString("key");
                    if(!result.has(key))result.put(key,new JSONArray().put(uk.getString("name"))
                            .put(uk.getString("life")).put(uk.getString("works")));
                }
                entries=result;
            }
            return entries.optJSONArray(id);
        }catch(JSONException|IllegalArgumentException missing){return null;}
    }
    private static final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newFixedThreadPool(2);
    private static boolean english(MainActivity a){
        return "en".equals(CalendarPreferences.language(a).getLanguage());
    }
    static void open(MainActivity a,ChurchDate date,String id){
        CalendarUi ui=a.ui;
        LinearLayout page=ui.page();
        boolean en=english(a);
        CalendarDialog reader=new CalendarDialog(a,en?"Life of the saint":"Житіє",ui.scroll(page));
        reader.show();
        JSONArray bundled=local(a,id);
        if(bundled!=null&&!LifeBooks.folder(a).exists()){
            paint(a,date,page,bundled);
            return;
        }
        page.addView(ui.body(en?"Opening…":"Відкриваю…",ui.muted));
        java.util.concurrent.Future<?> task=io.submit(()->{
            JSONArray saved=null;
            try{
                String slug=LifeBooks.editions(a).get(id);
                if(slug!=null){
                    saved=LifeBooks.stored(a,slug);
                    if(saved==null&&bundled==null)saved=LifeBooks.save(a,slug);
                }
            }catch(java.io.IOException|JSONException|IllegalArgumentException ignored){ /* Use the local entry if present. */ }
            JSONArray article=bundled!=null&&(saved==null||saved.toString().length()<=bundled.toString().length())?bundled:saved;
            a.runOnUiThread(()->{
                if(!reader.dialog.isShowing()||a.isFinishing()||a.isDestroyed())return;
                page.removeAllViews();
                if(article!=null)paint(a,date,page,article);
                else{
                    page.addView(ui.body(en?"This life is not on your phone yet. Connect to the internet to save it.":
                            "Цього житія ще немає на телефоні. Під’єднайтеся до інтернету, щоб його зберегти.",ui.ink));
                    page.addView(ui.link(R.drawable.ic_book,en?"Try again":"Спробувати знову","",()->{
                        reader.dialog.dismiss();open(a,date,id);
                    }));
                }
            });
        });
        reader.dialog.setOnDismissListener(d->task.cancel(true));
    }
    static void collection(MainActivity a){
        boolean en=english(a);
        CalendarUi ui=a.ui;
        LinearLayout page=ui.page();
        CalendarDialog dialog=new CalendarDialog(a,en?"Offline lives":"Житія офлайн",ui.scroll(page),true);
        TextView status=ui.sectionLabel("");
        page.addView(status);
        ui.above(page,ui.body(en?"Save the Ukrainian texts from Blahovist over unmetered Wi-Fi. Reading then works offline.":
                "Збережіть українські тексти «Благовіста» через безлімітний Wi-Fi. Потім їх можна читати без інтернету.",ui.ink),8);
        android.content.SharedPreferences prefs=LifeDownloadWorker.state(a);
        android.widget.LinearLayout exportCopy=ui.link(R.drawable.ic_bookmark,en?"Save a copy":"Зберегти копію","",()->{
            dialog.dialog.dismiss();LifeArchive.choose(a,true);
        });
        exportCopy.setVisibility(android.view.View.GONE);
        page.addView(exportCopy);
        page.addView(ui.link(R.drawable.ic_book,en?"Restore a copy":"Відновити з копії","",()->{
            dialog.dialog.dismiss();LifeArchive.choose(a,false);
        }));
        TextView action=dialog.action(en?"Save all":"Зберегти на весь рік",()->{
            if(prefs.getBoolean("running",false))LifeDownloadWorker.stop(a);
            else LifeDownloadWorker.start(a);
            dialog.dialog.dismiss();
            collection(a);
        });
        action.setEnabled(false);
        dialog.show();
        Runnable update=new Runnable(){
            @Override public void run(){
                io.execute(()->{
                    int count=0,total=0;
                    try{
                        java.util.ArrayList<String> books=LifeDownloadWorker.books(a);
                        total=books.size();
                        for(String title:books)if(LifeBooks.file(a,title).isFile())count++;
                    }catch(JSONException ignored){ /* Catalogue unavailable. */ }
                    final int present=count,all=total;
                    a.runOnUiThread(()->{
                        if(!dialog.dialog.isShowing())return;
                        exportCopy.setVisibility(present>0?android.view.View.VISIBLE:android.view.View.GONE);
                        boolean running=prefs.getBoolean("running",false);
                        status.setText((en?"Saved on this phone · ":"Збережено на телефоні · ")+present+" / "+all);
                        if(present==all&&all>0){
                            action.setText(en?"Done":"Готово");
                            action.setOnClickListener(v->dialog.dialog.dismiss());
                        }else if(running)action.setText(en?"Pause":"Призупинити");
                        else if(present>0)action.setText(en?"Save remaining lives":"Зберегти решту");
                        else action.setText(en?"Save all":"Зберегти на весь рік");
                        action.setEnabled(all>0);
                        if(running&&present<all)status.postDelayed(this,3500);
                    });
                });
            }
        };
        dialog.dialog.setOnDismissListener(d->status.removeCallbacks(update));
        update.run();
    }
    private static void paint(MainActivity a,ChurchDate date,LinearLayout page,JSONArray article){
        CalendarUi ui=a.ui;
        int size=CalendarUi.READING_SP; // activityContext already applies the reader’s font scale
        boolean church=CalendarPreferences.churchFirst(a);
        TextView when=ui.sectionLabel(date.weekday()+" · "+ChurchDate.full(date.primaryDate(church),date.locale)+
                (church?" · "+CalendarPreferences.dateLabel(a,date,true):""));
        page.addView(when);
        if(!java.util.Arrays.equals(date.civil,date.old)){
            ui.above(page,ui.metadata(CalendarPreferences.dateLabel(a,date,!church)+" · "+
                    ChurchDate.full(date.secondaryDate(church),date.locale),ui.muted),3);
        }
        ui.above(page,ui.editorialTitle(article.optString(0),size+3,ui.ink),16);
        for(int i=1;i<article.length();i++){
            String text=article.optString(i).trim();
            if(text.isEmpty())continue;
            TextView paragraph=ui.reading(text,size,ui.ink);
            paragraph.setTextLocale(java.util.Locale.forLanguageTag("uk"));
            paragraph.setTextIsSelectable(true);
            ui.above(page,paragraph,12);
        }
    }
}
