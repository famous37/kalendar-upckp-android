package com.shlemko.upckpcalendar;

import android.content.Context;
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
        JSONArray full=LifeBooks.article(context,id,english);
        return full!=null?full:builtIn(context,id,english);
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
        JSONArray article=local(a,id);
        boolean en="en".equals(a.date.locale.getLanguage());
        article=LifePeriods.correct(a,id,en,article);
        if(article==null){
            CalendarDialog.message(a,en?"Life of the saint":"Житіє",
                en?"This life is not available in the installed offline collection.":
                    "Цього житія немає у встановленій офлайн-збірці.");
            return;
        }
        CalendarUi ui=a.ui;
        LinearLayout page=ui.page();
        CalendarDialog reader=new CalendarDialog(a,en?"Life of the saint":"Житіє",ui.scroll(page));
        paint(a,date,page,article,LifePeriods.label(a,id,en));
        reader.show();
    }
    private static void paint(MainActivity a,ChurchDate date,LinearLayout page,JSONArray article,String period){
        CalendarUi ui=a.ui;
        int size=CalendarUi.READING_SP; // activityContext already applies the reader’s font scale
        if(date==null){
            page.addView(ui.editorialTitle(article.optString(0),size+3,ui.ink));
            if(!period.isEmpty())ui.above(page,ui.metadata(period,ui.muted),4);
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
        ui.above(page,ui.editorialTitle(article.optString(0),size+3,ui.ink),16);
        if(!period.isEmpty())ui.above(page,ui.metadata(period,ui.muted),4);
        paragraphs(a,page,article);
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
