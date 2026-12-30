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
        JSONArray full=LifeBooks.article(a,id);
        if(full!=null)return full;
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
    static void open(MainActivity a,ChurchDate date,String id){
        JSONArray article=local(a,id);
        if(article==null)return;
        CalendarUi ui=a.ui;
        LinearLayout page=ui.page();
        boolean en="en".equals(a.date.locale.getLanguage());
        CalendarDialog reader=new CalendarDialog(a,en?"Life of the saint":"Житіє",ui.scroll(page));
        paint(a,date,page,article);
        reader.show();
    }
    private static void paint(MainActivity a,ChurchDate date,LinearLayout page,JSONArray article){
        CalendarUi ui=a.ui;
        int size=CalendarUi.READING_SP; // activityContext already applies the reader’s font scale
        if(date==null){
            page.addView(ui.editorialTitle(article.optString(0),size+3,ui.ink));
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
        paragraphs(a,page,article);
    }
    static void paragraphs(MainActivity a,LinearLayout page,JSONArray article){
        CalendarUi ui=a.ui;
        int size=CalendarUi.READING_SP;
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
