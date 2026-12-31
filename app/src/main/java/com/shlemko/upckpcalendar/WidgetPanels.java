package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.LinkedHashSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Public calendar only. A launcher instance stores just its own display switch. */
final class WidgetPanels {
    static final String TOGGLE="com.shlemko.upckpcalendar.WIDGET_PANEL_TOGGLE";
    private static SharedPreferences prefs(Context c){return WidgetStyle.prefs(c);}
    static String key(int id){return "alternate_"+id;}
    static void remove(Context c,int id){prefs(c).edit().remove(key(id)).apply();}
    private static boolean alternate(SharedPreferences p,int id){
        try{return p.getBoolean(key(id),false);}
        catch(ClassCastException invalid){return false;}
    }
    static boolean panelAlternate(Context c,int id){return alternate(prefs(c),id);}
    static String[] thoughtSelection(Context c,ChurchDate day,boolean en){return lookup(c,day,en);}
    static void toggle(Context c,int id){
        SharedPreferences p=prefs(c);
        p.edit().putBoolean(key(id),!alternate(p,id)).apply();
    }

    static int firstColumn(int firstJdn,boolean sundayFirst){
        return Math.floorMod(firstJdn+(sundayFirst?1:0),7);
    }
    static int monthCells(int offset,int days){
        return ((offset+days+6)/7)*7;
    }
    static String fastingRow(String row,boolean hide){
        int split=row.indexOf(" · ");
        if(!hide||split<0)return row;
        return row.substring(0,split+3)+FastingPeriod.display(row.substring(split+3),true);
    }
    // The bibliography is indexed by the exact, disjoint reading key. A verified
    // quotation belongs to a work, never to an inferred verse or a nearby date.
    private static JSONObject index,quotes;
    private static String cachedLang;
    private static synchronized String[] lookup(Context c,ChurchDate day,boolean en){
        String lang=en?"en":"uk";
        try{
            if(!lang.equals(cachedLang)){
                JSONObject loaded=new JSONObject(Artwork.assetText(c,"patristic-"+lang+".json"));
                if(loaded.optInt("version")!=1)return null;
                index=loaded;cachedLang=lang;
            }
            if(quotes==null){
                try{quotes=new JSONObject(Artwork.assetText(c,"widget-thoughts.json"));}
                catch(org.json.JSONException absent){quotes=new JSONObject();}
            }
            JSONObject readings=index.getJSONObject("readings");
            JSONArray works=index.getJSONArray("works");
            LinkedHashSet<String> keys=new LinkedHashSet<>();
            LiturgicalDetails.collect(c,day,new LiturgicalDetails.Sink(){
                public void heading(String label){}
                public void add(String line){keys.addAll(ScriptureReader.readingKeys(line));}
            });
            String[] fallback=null;
            for(String key:keys){
                JSONArray rows=readings.optJSONArray(key);
                if(rows==null)continue;
                for(int i=0;i<rows.length();i++){
                    JSONArray row=rows.optJSONArray(i);
                    if(row==null||row.length()!=3||row.optString(1).trim().isEmpty())continue;
                    JSONObject w=works.optJSONObject(row.optInt(0,-1));
                    if(w==null)continue;
                    String author=w.optString("author"),title=w.optString("title"),source=w.optString("source");
                    if(author.isEmpty()||title.isEmpty()||source.isEmpty())continue;
                    String quote=quotes.optString(w.optString("asset"),"");
                    String[] candidate={key,author,title,source,quote};
                    if(!quote.isEmpty())return candidate;
                    if(fallback==null)fallback=candidate;
                }
            }
            return fallback;
        }catch(Exception missing){return null;}
    }
    static String reference(String key,boolean en){
        return key.replaceFirst("([a-zA-Zа-яА-ЯіІїЇєЄґҐ])([0-9])",en?"$1 $2":"$1. $2").replace('-','–');
    }

    private WidgetPanels(){}
}
