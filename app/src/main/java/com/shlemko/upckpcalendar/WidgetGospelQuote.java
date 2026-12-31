package com.shlemko.upckpcalendar;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Iterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** An exact verse from the first actual appointed Gospel, not a generic
 * daily Bible quote. Liturgy/other service ordering comes from Highlights.
 * A context-only source may supply the explicitly requested first verse,
 * never arbitrary text from the rest of a chapter. */
final class WidgetGospelQuote {
    private static final Pattern KEY=Pattern.compile("^(Mt|Mk|Lk|Jn)([0-9]+):([0-9]+).*$");
    private static final Pattern VERSE=Pattern.compile("[0-9]+:[0-9]+");
    // Cache only selected bilingual verses, never two multi-megabyte
    // Scripture packs. One verified map serves all responsive host sizes.
    private static Map<String,Quote[]> cached;

    static final class Quote {
        final String key,reference,text;
        Quote(String key,String reference,String text){this.key=key;this.reference=reference;this.text=text;}
    }
    static String localKey(String key,boolean en){
        if(en)return key;
        for(String[] book:new String[][]{{"Mt","Мф"},{"Mk","Мк"},{"Lk","Лк"},{"Jn","Ін"}})
            if(key.startsWith(book[0]))return book[1]+key.substring(book[0].length());
        return key;
    }
    static boolean gospelKey(String key){return KEY.matcher(key).matches();}
    static String firstKey(List<String> canonicalRows){
        return rowKey(firstRow(canonicalRows));
    }
    static String firstRow(List<String> canonicalRows){
        for(String row:canonicalRows)if(!rowKey(row).isEmpty())return row;
        return "";
    }
    private static String rowKey(String row){
        for(String key:ScriptureReader.readingKeys(row))if(gospelKey(key))return key;
        return "";
    }
    static String reference(String key,String verse,boolean en){
        return localKey(key.substring(0,2),en)+(en?" ":". ")+verse;
    }
    private static synchronized Map<String,Quote[]> load(Context c)throws Exception{
        if(cached!=null)return cached;
        Context app=c.getApplicationContext();
        JSONObject uk=pack(app,"readings-uk.json");
        JSONObject en=pack(app,"readings-en.json");
        JSONObject index=en.optJSONObject("$chapters");
        Map<String,Quote[]> selected=new HashMap<>();
        if(index!=null)for(Iterator<String> it=index.keys();it.hasNext();){
            String key=it.next();if(!gospelKey(key))continue;
            Quote[] pair=fromPacks(key,uk,en);
            if(pair!=null)selected.put(key,pair);
        }
        cached=selected;return cached;
    }
    private static JSONObject pack(Context app,String file)throws Exception{
        try(java.io.InputStream in=app.getAssets().open(file);
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
            byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
            return new JSONObject(out.toString(java.nio.charset.StandardCharsets.UTF_8.name()));
        }
    }
    static Quote forKey(Context c,String canonicalKey,boolean en){
        try{
            Quote[] pair=load(c).get(canonicalKey);return pair==null?null:pair[en?1:0];
        }catch(Exception unavailable){return null;}
    }
    /** Prefer a short self-contained whole verse among the opening six
     * appointed verses when the first is a connective fragment. The same
     * coordinate must occur in both exact source arrays; no computed verse
     * numbers or clipped sentences are substituted. */
    static Quote[] fromPacks(String canonicalKey,JSONObject uk,JSONObject en){
        Quote u=fromPack(canonicalKey,false,uk),e=fromPack(canonicalKey,true,en);
        if(u==null||e==null)return null;
        Quote[] first={u,e};
        JSONArray ua=packRows(uk,localKey(canonicalKey,false)),eng=packRows(en,canonicalKey);
        if(ua==null||eng==null)return first; // only first coordinate verified in context-only ranges
        if(wholeSentence(u.text)&&wholeSentence(e.text))return first;
        for(int i=1;i<Math.min(6,eng.length());i++){
            JSONArray er=eng.optJSONArray(i);
            if(er==null||!VERSE.matcher(er.optString(0)).matches())continue;
            String label=er.optString(0),english=er.optString(1).trim();
            if(!wholeSentence(english))continue;
            for(int n=1;n<ua.length();n++){
                JSONArray ur=ua.optJSONArray(n);
                if(ur!=null&&label.equals(ur.optString(0))&&wholeSentence(ur.optString(1).trim()))
                    return new Quote[]{new Quote(canonicalKey,reference(canonicalKey,label,false),ur.optString(1).trim()),
                        new Quote(canonicalKey,reference(canonicalKey,label,true),english)};
            }
        }
        return first;
    }
    private static JSONArray packRows(JSONObject pack,String key){
        JSONArray passage=pack.optJSONArray(key);return passage==null?null:passage.optJSONArray(1);
    }
    private static boolean wholeSentence(String text){
        if(text.isEmpty())return false;
        String v=text.trim();
        // Ignore enclosing quotation marks; a whole verse still remains
        // exact source text, including punctuation, on display and export.
        while(!v.isEmpty()&&"«„“\"‘".indexOf(v.charAt(0))>=0)v=v.substring(1);
        while(!v.isEmpty()&&"»”\"’".indexOf(v.charAt(v.length()-1))>=0)v=v.substring(0,v.length()-1);
        return !v.isEmpty()&&Character.isUpperCase(v.codePointAt(0))
            &&".!?".indexOf(v.charAt(v.length()-1))>=0;
    }
    static Quote fromPack(String canonicalKey,boolean en,JSONObject pack){
        Matcher match=KEY.matcher(canonicalKey);
        if(!match.matches())return null;
        String localKey=localKey(canonicalKey,en);
        String expected=match.group(2)+":"+match.group(3);
        JSONArray passage=pack.optJSONArray(localKey),rows=passage==null?null:passage.optJSONArray(1);
        if(rows!=null&&rows.length()>0){
            JSONArray first=rows.optJSONArray(0);
            if(first!=null&&expected.equals(first.optString(0))&&VERSE.matcher(first.optString(0)).matches()){
                String text=first.optString(1,"").trim();
                if(!text.isEmpty())return new Quote(canonicalKey,reference(canonicalKey,expected,en),text);
            }
            // Do not fall back to an unrelated row on malformed data.
            return null;
        }
        JSONObject index=pack.optJSONObject("$chapters");
        JSONArray context=index==null?null:index.optJSONArray(localKey);
        if(context==null)return null;
        // The exact composite may be absent because of another later verse
        // number, e.g. Luke 17:36 in the pinned English edition. Only use
        // the requested first coordinate from the verified local context.
        JSONArray chapters=context.optJSONArray(2),chapterRows=context.optJSONArray(5);
        if(chapters==null||chapterRows==null||chapters.length()!=chapterRows.length())return null;
        int ch,verse;
        try{ch=Integer.parseInt(match.group(2));verse=Integer.parseInt(match.group(3));}
        catch(NumberFormatException invalid){return null;}
        for(int i=0;i<chapters.length();i++){
            if(chapters.optInt(i,-1)!=ch)continue;
            JSONArray chapter=chapterRows.optJSONArray(i);
            if(chapter==null)continue;
            for(int n=0;n<chapter.length();n++){
                JSONArray row=chapter.optJSONArray(n);
                if(row!=null&&row.optInt(0,-1)==verse){
                    String text=row.optString(1,"").trim();
                    if(!text.isEmpty())return new Quote(canonicalKey,reference(canonicalKey,expected,en),text);
                }
            }
        }
        return null;
    }
    private WidgetGospelQuote(){}
}
