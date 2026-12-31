package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** One date, one title, and plain paragraphs in the selected language. No web views or embedded HTML. */
final class LifeReader {
    private LifeReader(){}
    private static final JSONObject[] catalogues=new JSONObject[2];
    private static final JSONObject[] fullBuiltIn=new JSONObject[2];
    static JSONArray local(MainActivity a,String id){
        return local(a,id,"en".equals(a.date.locale.getLanguage()));
    }
    static JSONArray local(Context context,String id,boolean english){
        return resolve(context,id,english).article;
    }
    private static final class Resolved {
        final JSONArray article;final boolean complete;
        Resolved(JSONArray article,boolean complete){this.article=article;this.complete=complete;}
    }
    private static Resolved resolve(Context context,String id,boolean english){
        JSONArray full=LifeBooks.article(context,id,english);
        if(full==null)full=builtInComplete(context,id,english);
        if(full!=null)return new Resolved(LifePeriods.correct(context,id,english,full),true);
        return new Resolved(LifePeriods.correct(context,id,english,builtIn(context,id,english)),false);
    }
    static synchronized JSONArray builtInComplete(Context context,String id,boolean english){
        int slot=english?1:0;
        try{
            if(fullBuiltIn[slot]==null)fullBuiltIn[slot]=new JSONObject(Artwork.assetText(context,"saint-lives-"+(english?"en":"uk")+".json"));
            return fullBuiltIn[slot].optJSONArray(id);
        }catch(JSONException|IllegalArgumentException missing){return null;}
    }
    static synchronized JSONArray builtIn(Context context,String id,boolean english){
        try{
            int slot=english?1:0;
            String language=english?"en":"uk";
            if(catalogues[slot]==null){
                JSONObject result=new JSONObject(Artwork.assetText(context,"saint-lives-"+language+".json"));
                JSONArray existing=new JSONArray(Artwork.assetText(context,"saints-starter.json"));
                for(int i=0;i<existing.length();i++){
                    JSONObject entry=existing.getJSONObject(i),profile=entry.getJSONObject(language);
                    String key="@"+entry.getString("key");
                    if(!result.has(key))result.put(key,new JSONArray().put(profile.getString("name"))
                            .put(profile.getString("life")).put(profile.getString("works")));
                }
                catalogues[slot]=result;
            }
            return catalogues[slot].optJSONArray(id);
        }catch(JSONException|IllegalArgumentException missing){return null;}
    }
    static void open(MainActivity a,ChurchDate date,String id){
        boolean en="en".equals(a.date.locale.getLanguage());
        Resolved content=resolve(a,id,en);
        JSONArray article=content.article;
        if(article==null){
            String missing=LifeBooks.controlSample(a)?
                (en?"This is the control sample (42 lives). Install the complete offline edition to read this life.":
                    "Установлено тестову збірку (42 житія). Для читання цього житія встановіть повне офлайн-видання."):
                (en?"This life is not available in the installed offline collection.":
                    "Цього житія немає у встановленій офлайн-збірці.");
            CalendarDialog.message(a,en?"Life of the saint":"Житіє",missing);
            return;
        }
        CalendarUi ui=a.ui;
        LinearLayout page=ui.page();
        CalendarDialog reader=new CalendarDialog(a,en?"Life of the saint":"Житіє",ui.scroll(page));
        String period=LifePeriods.label(a,id,en);
        paint(a,date,page,article,period);
        addShare(a,reader,article,period,en,content.complete);
        reader.show();
    }
    private static void paint(MainActivity a,ChurchDate date,LinearLayout page,JSONArray article,String period){
        CalendarUi ui=a.ui;
        int size=CalendarUi.READING_SP; // activityContext already applies the reader’s font scale
        if(date==null){
            page.addView(ui.editorialTitle(LifeShareText.heading(article.optString(0),period),size+3,ui.ink));
            paragraphs(a,page,article);
            return;
        }
        boolean church=CalendarPreferences.churchFirst(a);
        TextView when=ui.sectionLabel(date.weekday()+" · "+ChurchDate.full(date.primaryDate(church),date.locale)+
                (church?" · "+CalendarPreferences.dateLabel(a,date,true):""));
        page.addView(when);
        if(!java.util.Arrays.equals(date.civil,date.old)){
            ui.above(page,ui.metadata(CalendarPreferences.dateLabel(a,date,!church)+" · "+
                    ChurchDate.full(date.secondaryDate(church),date.locale),ui.muted),3);
        }
        ui.above(page,ui.editorialTitle(LifeShareText.heading(article.optString(0),period),size+3,ui.ink),16);
        paragraphs(a,page,article);
    }
    /** Native chooser payload is the complete selected-language article, not
     * a summary, a link, or the current day's personal commemorations. */
    static Intent shareIntent(JSONArray article,String period){
        List<String> paragraphs=new ArrayList<>();
        for(int i=1;i<article.length();i++)paragraphs.add(article.optString(i));
        String title=article.optString(0);
        return new Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT,LifeShareText.heading(title,period))
            .putExtra(Intent.EXTRA_TEXT,LifeShareText.full(title,period,paragraphs));
    }
    static void addShare(MainActivity a,CalendarDialog reader,JSONArray article,String period,boolean en,boolean complete){
        String label=complete?(en?"Share life":"Поділитися житієм"):(en?"Share profile":"Поділитися нарисом");
        TextView button=reader.action(label,()->{
            Intent send=shareIntent(article,period);
            try{a.startActivity(Intent.createChooser(send,label));}
            catch(RuntimeException unavailable){
                // Never truncate the life if the device lacks a sharing target.
                // On such a device the user can paste precisely the same text.
                ClipboardManager clipboard=a.getSystemService(ClipboardManager.class);
                if(clipboard!=null){
                    clipboard.setPrimaryClip(ClipData.newPlainText(send.getStringExtra(Intent.EXTRA_SUBJECT),
                        send.getStringExtra(Intent.EXTRA_TEXT)));
                    Toast.makeText(a,en?"Text copied":"Текст скопійовано",Toast.LENGTH_SHORT).show();
                }else Toast.makeText(a,en?"Sharing is unavailable":"Поширення недоступне",Toast.LENGTH_SHORT).show();
            }
        });
        a.ui.buttonSymbol(button,R.drawable.ic_share,button.getCurrentTextColor());
    }
    static void paragraphs(MainActivity a,LinearLayout page,JSONArray article){
        CalendarUi ui=a.ui;
        int size=CalendarUi.READING_SP;
        for(int i=1;i<article.length();i++){
            String text=article.optString(i).trim();
            if(text.isEmpty())continue;
            TextView paragraph=ui.reading(text,size,ui.ink);
            paragraph.setTextLocale(a.date.locale);
            paragraph.setTextIsSelectable(true);
            ui.above(page,paragraph,12);
        }
    }
}
