package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

/** Reading-only editorial labels and rubrics. The verified prayerbook and
 * aligned Church Slavonic asset remain byte-for-byte intact. Only exact
 * source-matched non-prayer blocks can be simplified or hidden. */
final class PrayerBookPresentation {
    static final String ASSET="prayerbook-reading-overrides.json";
    static final String LETTERING="cu-uk";
    private static final int SHARE_LIMIT=50_000;
    private static PrayerBookPresentation cache;
    private final String sourceSha256,translitSha256;
    final String assetSha256;
    private final Map<String,Reading> readings;
    private final Map<String,List<String>> notes;

    static final class Reading {
        final String title,search;
        final List<PrayerBookCorpus.Block> blocks;
        final List<Integer> rawIndexes;
        Reading(String title,List<PrayerBookCorpus.Block> blocks){
            this(title,blocks,sequential(blocks.size()));
        }
        Reading(String title,List<PrayerBookCorpus.Block> blocks,List<Integer> rawIndexes){
            this.title=title;
            this.blocks=Collections.unmodifiableList(blocks);
            this.rawIndexes=Collections.unmodifiableList(rawIndexes);
            if(blocks.size()!=rawIndexes.size())throw new IllegalArgumentException("Prayer block index mismatch");
            StringBuilder text=new StringBuilder(title);
            for(PrayerBookCorpus.Block block:blocks)text.append(' ').append(block.text);
            search=PrayerBookCorpus.normalize(text.toString());
        }
        private static List<Integer> sequential(int size){
            List<Integer> result=new ArrayList<>();
            for(int i=0;i<size;i++)result.add(i);
            return result;
        }
        PrayerBookCorpus.Block rawBlock(int index){
            int found=Collections.binarySearch(rawIndexes,index);
            return found<0?null:blocks.get(found);
        }
        Reading section(String name,int start,int end){
            List<Integer> indexes=new ArrayList<>();
            List<PrayerBookCorpus.Block> visible=new ArrayList<>();
            for(int i=0;i<blocks.size();i++){
                int index=rawIndexes.get(i);
                if(index>=start&&index<end){indexes.add(index);visible.add(blocks.get(i));}
            }
            return new Reading(name,visible,indexes);
        }
        String shareText(PrayerBookCorpus.Source source,String language,boolean en){
            // Never offer a citation in lieu of a prayer. Honor sharing
            // permission, and keep the chooser's payload safely bounded.
            if(!source.shareable)return null;
            StringBuilder out=new StringBuilder(title);
            for(PrayerBookCorpus.Block block:blocks)out.append("\n\n").append(block.text);
            // The ancient prayer text and new Ukrainian/English translations
            // are not the copyrighted digital transcription. For the direct
            // Church Slavonic transcription and its Ukrainian-letter derivative,
            // retain ONLY the required MIT or CC BY-SA attribution, not extra
            // bibliography, editorial notes or translation methodology.
            if(("cu".equals(language)||LETTERING.equals(language))&&!source.license.isEmpty()){
                out.append("\n\n");
                if(LETTERING.equals(language)&&source.license.contains("CC BY-SA"))
                    out.append(en?"Ukrainian-letter rendering of the Church Slavonic text.\n":
                            "Церковнослов’янський текст передано українськими літерами.\n");
                out.append(source.license);
            }
            return out.length()<=SHARE_LIMIT?out.toString():null;
        }
    }
    private PrayerBookPresentation(String source,String translit,String asset,Map<String,Reading> readings,Map<String,List<String>> notes){
        sourceSha256=source;translitSha256=translit;assetSha256=asset;
        this.readings=Collections.unmodifiableMap(readings);
        this.notes=Collections.unmodifiableMap(notes);
    }
    private static String key(String id,String language){return id+"|"+language;}
    Reading reading(String id,String language){return readings.get(key(id,language));}
    List<String> sourceNotes(String id,String language){
        List<String> found=notes.get(key(id,language));
        return found==null?Collections.emptyList():found;
    }
    static synchronized PrayerBookPresentation load(Context c,PrayerBookCorpus source,PrayerBookTranslit trans)throws Exception{
        String translit=trans==null?"":trans.assetSha256;
        if(cache==null||!cache.sourceSha256.equals(source.sourceSha256)||!cache.translitSha256.equals(translit))
            try(InputStream in=c.getApplicationContext().getAssets().open(ASSET);
                    ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];
                for(int n;(n=in.read(buffer))!=-1;)out.write(buffer,0,n);
                cache=parse(out.toString(StandardCharsets.UTF_8.name()),source,trans);
            }
        return cache;
    }
    static PrayerBookPresentation parse(String json,PrayerBookCorpus corpus,PrayerBookTranslit trans)throws JSONException{
        JSONObject root=new JSONObject(json);
        if(root.getInt("version")!=1||!corpus.sourceSha256.equals(root.getString("sourceSha256")))
            throw new JSONException("Prayer presentation source mismatch");
        String transHash=root.getString("translitSha256");
        if(!transHash.matches("[a-f0-9]{64}")||trans!=null&&!trans.assetSha256.equals(transHash))
            throw new JSONException("Prayer presentation lettering mismatch");
        JSONObject overrides=root.getJSONObject("prayers");
        Map<String,Reading> all=new LinkedHashMap<>();
        Map<String,List<String>> notes=new LinkedHashMap<>();
        for(PrayerBookCorpus.Prayer prayer:corpus.prayers){
            JSONObject row=overrides.optJSONObject(prayer.id);
            if(overrides.has(prayer.id)&&(row==null||row.length()==0))throw new JSONException("Invalid prayer presentation ID");
            for(String language:PrayerBookCorpus.LANGUAGES){
                PrayerBookCorpus.Variant v=prayer.in(language);
                if(v!=null)put(all,notes,prayer.id,language,v.title,v.blocks,row);
                else if(row!=null&&row.has(language))throw new JSONException("Unknown prayer language");
            }
            PrayerBookTranslit.Entry e=trans==null?null:trans.entry(prayer.id);
            if(e!=null)put(all,notes,prayer.id,LETTERING,e.title,e.blocks,row);
            else if(trans!=null&&row!=null&&row.has(LETTERING))throw new JSONException("Unknown lettering prayer");
            if(row!=null)for(Iterator<String> it=row.keys();it.hasNext();){
                String code=it.next();
                if(!PrayerBookCorpus.language(code)&&!LETTERING.equals(code))throw new JSONException("Unknown prayer presentation language");
            }
        }
        for(Iterator<String> it=overrides.keys();it.hasNext();)
            if(corpus.prayer(it.next())==null)throw new JSONException("Unknown prayer presentation ID");
        return new PrayerBookPresentation(corpus.sourceSha256,trans==null?"":trans.assetSha256,PrayerBookCorpus.sha256(json.getBytes(StandardCharsets.UTF_8)),all,notes);
    }
    private static void put(Map<String,Reading> all,Map<String,List<String>> notes,String id,String language,
                            String title,List<PrayerBookCorpus.Block> blocks,JSONObject row)throws JSONException{
        String key=key(id,language);
        JSONObject override=row==null?null:row.optJSONObject(language);
        if(override==null){
            if(row!=null&&row.has(language))throw new JSONException("Invalid prayer presentation row");
            all.put(key,new Reading(title,blocks));return;
        }
        if(override.length()==0)throw new JSONException("Empty prayer presentation row");
        for(Iterator<String> it=override.keys();it.hasNext();){
            String field=it.next();
            if(!"title".equals(field)&&!"blocks".equals(field))throw new JSONException("Unknown prayer presentation field");
        }
        List<String> sourceNotes=new ArrayList<>();
        if(override.has("title")){
            JSONObject entry=override.getJSONObject("title");
            String changed=replace(entry,title);
            if(changed.trim().isEmpty())throw new JSONException("Empty prayer presentation title");
            sourceNotes.add(title);
            title=changed;
        }
        JSONObject changes=override.optJSONObject("blocks");
        if(changes==null&&override.has("blocks"))throw new JSONException("Invalid prayer presentation blocks");
        List<PrayerBookCorpus.Block> visible=new ArrayList<>();
        List<Integer> rawIndexes=new ArrayList<>();
        for(int n=0;n<blocks.size();n++){
            PrayerBookCorpus.Block block=blocks.get(n);
            String index=String.valueOf(n);
            if(changes!=null&&changes.has(index)){
                if(!"heading".equals(block.type)&&!"rubric".equals(block.type))
                    throw new JSONException("Prayer text cannot be changed by presentation");
                String displayed=replace(changes.getJSONObject(index),block.text);
                sourceNotes.add(block.text);
                if(!displayed.isEmpty()){visible.add(new PrayerBookCorpus.Block(block.type,displayed));rawIndexes.add(n);}
            }else{visible.add(block);rawIndexes.add(n);}
        }
        if(changes!=null)for(Iterator<String> it=changes.keys();it.hasNext();){
            String index=it.next();
            if(!index.matches("0|[1-9][0-9]*"))throw new JSONException("Invalid prayer block index");
            try{if(Integer.parseInt(index)>=blocks.size())throw new JSONException("Unknown prayer block index");}
            catch(NumberFormatException ex){throw new JSONException("Invalid prayer block index");}
        }
        all.put(key,new Reading(title,visible,rawIndexes));
        notes.put(key,Collections.unmodifiableList(sourceNotes));
    }
    private static String replace(JSONObject entry,String source)throws JSONException{
        if(entry.length()!=2||!(entry.opt("source") instanceof String)||!(entry.opt("text") instanceof String)
                ||!source.equals(entry.getString("source"))||source.equals(entry.getString("text")))
            throw new JSONException("Prayer presentation text mismatch");
        return entry.getString("text");
    }
}
