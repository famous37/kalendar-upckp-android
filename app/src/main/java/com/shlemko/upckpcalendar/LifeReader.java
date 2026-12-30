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
    static void show(MainActivity a,ChurchDate date,JSONArray article){
        CalendarUi ui=a.ui;
        boolean en="en".equals(date.locale.getLanguage());
        LinearLayout page=ui.page();
        boolean church=CalendarPreferences.churchFirst(a);
        TextView when=ui.sectionLabel(date.weekday()+" · "+ChurchDate.full(date.primaryDate(church),date.locale));
        page.addView(when);
        if(!java.util.Arrays.equals(date.civil,date.old)){
            ui.above(page,ui.metadata(CalendarPreferences.dateLabel(a,date,!church)+" · "+
                    ChurchDate.full(date.secondaryDate(church),date.locale),ui.muted),3);
        }
        ui.above(page,ui.editorialTitle(article.optString(0),CalendarUi.READING_SP+3,ui.ink),16);
        for(int i=1;i<article.length();i++){
            String text=article.optString(i).trim();
            if(text.isEmpty())continue;
            TextView paragraph=ui.reading(text,CalendarUi.READING_SP,ui.ink);
            paragraph.setTextLocale(java.util.Locale.forLanguageTag("uk"));
            paragraph.setTextIsSelectable(true);
            ui.above(page,paragraph,12);
        }
        CalendarDialog.read(a,en?"Life of the saint":"Житіє",ui.scroll(page));
    }
}
