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
    private static boolean metadataReadable;
    private static synchronized void init(Context c){
        if(periods!=null)return;
        try{
            periods=new JSONObject(Artwork.assetText(c,"saint-periods.json"));
            editions=new JSONObject(Artwork.assetText(c,"saint-editions.json"));
        }catch(JSONException|IllegalArgumentException e){
            periods=new JSONObject();editions=new JSONObject();
        }
        try{
            errata=new JSONObject(Artwork.assetText(c,"saint-life-errata.json"));
            // Counts are the audited stage-400 chronology/errata manifest.
            // Update together with the corresponding reviewed asset editions.
            metadataReadable=periods.length()==1687&&editions.length()>0&&errata.length()==12;
        }catch(JSONException|IllegalArgumentException e){errata=new JSONObject();}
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
    /** Read only corrected metadata for a directory title; do not decode the
     * entire offline shelf merely to populate the title list. */
    static String title(Context c,String id,boolean en,String fallback){
        init(c);
        JSONObject correction=errata.optJSONObject(key(id));
        JSONArray lines=correction==null?null:correction.optJSONArray(en?"en":"uk");
        String title=lines==null?"":lines.optString(0).trim();
        return title.isEmpty()?fallback:title;
    }
    /** Complete print must never silently omit reviewed chronology or revert
     * to a wrongly identified archival text if these auxiliary assets failed. */
    static boolean valid(Context c,String id){
        init(c);
        if(!metadataReadable)return false;
        JSONArray row=periods.optJSONArray(key(id));
        if(row==null||row.length()!=3||!(row.opt(0) instanceof String)||!(row.opt(1) instanceof String)
                ||row.optString(0).trim().isEmpty()||row.optString(1).trim().isEmpty()
                ||!java.util.Arrays.asList("range","century","death","event","unknown").contains(row.optString(2)))return false;
        Object value=errata.opt(key(id));
        if(value==null)return true;
        if(!(value instanceof JSONObject))return false;
        JSONObject correction=(JSONObject)value;
        JSONArray uk=correction.optJSONArray("uk"),en=correction.optJSONArray("en");
        if(uk==null||en==null||uk.length()<2||uk.length()!=en.length())return false;
        for(int i=0;i<uk.length();i++)if(!(uk.opt(i) instanceof String)||!(en.opt(i) instanceof String)
                ||uk.optString(i).trim().isEmpty()||en.optString(i).trim().isEmpty())return false;
        return true;
    }
    static String label(Context c,String id,boolean en){
        init(c);
        JSONArray row=periods.optJSONArray(key(id));
        return row==null?"":row.optString(en?1:0).trim();
    }
}
