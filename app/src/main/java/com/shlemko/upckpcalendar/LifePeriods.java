package com.shlemko.upckpcalendar;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

/** Reviewed bilingual chronology, stored independently of the original paired
 * life texts so their title, paragraph hashes and private offline shelf stay intact. */
final class LifePeriods {
    private LifePeriods(){}
    private static JSONObject periods,editions,errata;
    private static synchronized void init(Context c){
        if(periods!=null)return;
        try{
            periods=new JSONObject(Artwork.assetText(c,"saint-periods.json"));
            editions=new JSONObject(Artwork.assetText(c,"saint-editions.json"));
        }catch(JSONException|IllegalArgumentException e){
            periods=new JSONObject();editions=new JSONObject();
        }
        try{errata=new JSONObject(Artwork.assetText(c,"saint-life-errata.json"));}
        catch(JSONException|IllegalArgumentException e){errata=new JSONObject();}
    }
    private static String key(String id){
        String slug=editions.optString(id,id);
        return slug.isEmpty()?id:slug;
    }
    /** Corrections are separate from archival source text and applied only when
     * the underlying article exists. They cannot conceal a damaged shelf. */
    static JSONArray correct(Context c,String id,boolean en,JSONArray original){
        if(original==null)return null;
        init(c);
        JSONObject correction=errata.optJSONObject(key(id));
        JSONArray lines=correction==null?null:correction.optJSONArray(en?"en":"uk");
        return lines==null||lines.length()<2?original:lines;
    }
    static String identity(Context c,String id,String original){
        init(c);
        return errata.has(key(id))?"correction:"+key(id):original;
    }
    static String label(Context c,String id,boolean en){
        init(c);
        JSONArray row=periods.optJSONArray(key(id));
        return row==null?"":row.optString(en?1:0).trim();
    }
}
