package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Matched Ukrainian-letter reading of the Church Slavonic edition.
 * It is an independent display asset, never a replacement or translation. */
final class PrayerBookTranslit {
    static final String ASSET="prayerbook-translit-uk.json";
    static final class Entry {
        final String id,title,search;
        final List<PrayerBookCorpus.Block> blocks;
        Entry(String id,String title,List<PrayerBookCorpus.Block> blocks){
            this.id=id;this.title=title;this.blocks=Collections.unmodifiableList(blocks);
            StringBuilder index=new StringBuilder(title);
            for(PrayerBookCorpus.Block block:blocks)index.append(' ').append(block.text);
            search=PrayerBookCorpus.normalize(index.toString());
        }
    }
    final String sourceSha256;
    private final String methodUk,methodEn,rightsUk,rightsEn;
    private final Map<String,Entry> entries;
    private static PrayerBookTranslit cache;
    private PrayerBookTranslit(String sha,String methodUk,String methodEn,String rightsUk,String rightsEn,Map<String,Entry> entries){
        sourceSha256=sha;this.methodUk=methodUk;this.methodEn=methodEn;this.rightsUk=rightsUk;this.rightsEn=rightsEn;
        this.entries=Collections.unmodifiableMap(entries);
    }
    Entry entry(String id){return entries.get(id);}
    int size(){return entries.size();}
    String method(boolean en){return en?methodEn:methodUk;}
    String rights(boolean en){return en?rightsEn:rightsUk;}
    static String label(boolean en){
        return en?"Church Slavonic in Ukrainian lettering · transliteration, not translation":
            "Церковнослов’янський текст українськими літерами · транслітерація, не переклад";
    }
    String note(boolean en){return label(en)+"\n"+method(en)+"\n"+rights(en);}
    static synchronized PrayerBookTranslit load(Context c,PrayerBookCorpus source)throws Exception{
        if(cache==null||!cache.sourceSha256.equals(source.sourceSha256))
            try(InputStream in=c.getApplicationContext().getAssets().open(ASSET);
                ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[16384];int n;
                while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                cache=parse(out.toString(StandardCharsets.UTF_8.name()),source);
            }
        return cache;
    }
    static PrayerBookTranslit parse(String json,PrayerBookCorpus source)throws JSONException{
        JSONObject root=new JSONObject(json);
        if(root.getInt("version")!=1)throw new JSONException("Prayer transliteration version");
        String sha=required(root,"sourceSha256");
        if(!sha.matches("[a-f0-9]{64}")||!sha.equals(source.sourceSha256))
            throw new JSONException("Prayer transliteration source mismatch");
        JSONObject method=root.getJSONObject("method"),rights=root.getJSONObject("rights");
        String methodUk=required(method,"uk"),methodEn=required(method,"en"),rightsUk=required(rights,"uk"),rightsEn=required(rights,"en");
        Map<String,Entry> entries=new LinkedHashMap<>();
        JSONArray rows=root.getJSONArray("prayers");
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);String id=required(row,"id");
            PrayerBookCorpus.Prayer prayer=source.prayer(id);
            PrayerBookCorpus.Variant original=prayer==null?null:prayer.in("cu");
            if(original==null||entries.containsKey(id))throw new JSONException("Invalid transliteration prayer ID");
            JSONArray blocks=row.getJSONArray("blocks");
            if(blocks.length()!=original.blocks.size())throw new JSONException("Prayer transliteration block count");
            List<PrayerBookCorpus.Block> content=new ArrayList<>();
            for(int j=0;j<blocks.length();j++){
                JSONObject block=blocks.getJSONObject(j);
                String type=required(block,"type"),text=required(block,"text");
                if(!type.equals(original.blocks.get(j).type))throw new JSONException("Prayer transliteration block order");
                content.add(new PrayerBookCorpus.Block(type,text));
            }
            entries.put(id,new Entry(id,required(row,"title"),content));
        }
        for(PrayerBookCorpus.Prayer p:source.prayers)
            if(p.in("cu")!=null&&!entries.containsKey(p.id))throw new JSONException("Incomplete Church Slavonic transliteration");
        if(entries.isEmpty())throw new JSONException("Empty Church Slavonic transliteration");
        return new PrayerBookTranslit(sha,methodUk,methodEn,rightsUk,rightsEn,entries);
    }
    String shareText(Entry entry,PrayerBookCorpus.Variant original,boolean en,boolean includeText){
        StringBuilder out=new StringBuilder(entry.title).append("\n\n").append(label(en));
        if(includeText&&original.source.shareable)
            for(PrayerBookCorpus.Block b:entry.blocks)out.append("\n\n").append(b.text);
        return out.append("\n\n").append(method(en)).append("\n").append(rights(en))
            .append("\n\n").append(original.source.citation()).toString();
    }
    private static String required(JSONObject object,String key)throws JSONException{
        Object value=object.opt(key);
        if(!(value instanceof String)||((String)value).trim().isEmpty())throw new JSONException("Missing transliteration field: "+key);
        return (String)value;
    }
}
