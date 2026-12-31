package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Source-bound liturgical subpages. Ranges are raw block indexes and not
 * arbitrary paragraph counts. Different language editions may have distinct
 * sections; the CU Ukrainian-letter rendering shares precisely the CU ranges. */
final class PrayerBookSections {
    static final String ASSET="prayerbook-sections.json";
    private static PrayerBookSections cache;
    private final String sourceSha256,translitSha256,presentationSha256;
    private final Map<String,List<Section>> sections;

    static final class Section {
        final String id,title;
        final int start,end,titleBlock;
        final List<PrayerBookCorpus.Block> blocks;
        final PrayerBookPresentation.Reading reading;
        Section(String id,String title,int start,int end,int titleBlock,PrayerBookPresentation.Reading reading){
            this.id=id;this.title=title;this.start=start;this.end=end;this.titleBlock=titleBlock;this.reading=reading;
            blocks=reading.blocks;
        }
    }
    private PrayerBookSections(String source,String translit,String presentation,Map<String,List<Section>> sections){
        sourceSha256=source;translitSha256=translit;presentationSha256=presentation;
        this.sections=Collections.unmodifiableMap(sections);
    }
    private static String key(String prayerId,String language){return prayerId+"|"+language;}
    List<Section> sections(String prayerId,String language){
        List<Section> list=sections.get(key(prayerId,language));
        return list==null?Collections.emptyList():list;
    }
    Section section(String prayerId,String language,String sectionId){
        for(Section section:sections(prayerId,language))if(section.id.equals(sectionId))return section;
        return null;
    }
    static synchronized PrayerBookSections load(Context context,PrayerBookCorpus source,PrayerBookTranslit letters,
                                                 PrayerBookPresentation presentation)throws Exception{
        String trans=letters==null?"":letters.assetSha256;
        if(cache==null||!cache.sourceSha256.equals(source.sourceSha256)||!cache.translitSha256.equals(trans)
                ||!cache.presentationSha256.equals(presentation.assetSha256))
            try(InputStream in=context.getApplicationContext().getAssets().open(ASSET);
                    ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];
                for(int n;(n=in.read(buffer))!=-1;)out.write(buffer,0,n);
                cache=parse(out.toString(StandardCharsets.UTF_8.name()),source,letters,presentation);
            }
        return cache;
    }
    static PrayerBookSections parse(String json,PrayerBookCorpus source,PrayerBookTranslit letters,
                                    PrayerBookPresentation presentation)throws JSONException{
        JSONObject root=new JSONObject(json);
        if(root.getInt("version")!=1||!source.sourceSha256.equals(root.getString("sourceSha256"))
                ||!presentation.assetSha256.equals(root.getString("presentationSha256")))
            throw new JSONException("Prayer sections source mismatch");
        String transHash=root.getString("translitSha256");
        if(!transHash.matches("[a-f0-9]{64}")||letters!=null&&!letters.assetSha256.equals(transHash))
            throw new JSONException("Prayer sections lettering mismatch");
        JSONObject prayers=root.getJSONObject("prayers");
        Map<String,List<Section>> all=new LinkedHashMap<>();
        for(PrayerBookCorpus.Prayer prayer:source.prayers){
            JSONObject modes=prayers.getJSONObject(prayer.id);
            for(String language:PrayerBookCorpus.LANGUAGES){
                PrayerBookCorpus.Variant variant=prayer.in(language);
                if(variant!=null)
                    all.put(key(prayer.id,language),parseMode(modes.getJSONArray(language),variant.blocks.size(),
                        presentation.reading(prayer.id,language)));
                else if(modes.has(language))throw new JSONException("Unexpected prayer section language");
            }
            PrayerBookTranslit.Entry entry=letters==null?null:letters.entry(prayer.id);
            if(entry!=null){
                List<Section> derived=parseMode(modes.getJSONArray(PrayerBookPresentation.LETTERING),entry.blocks.size(),
                    presentation.reading(prayer.id,PrayerBookPresentation.LETTERING));
                List<Section> cu=all.get(key(prayer.id,"cu"));
                if(cu==null||cu.size()!=derived.size())throw new JSONException("Prayer section script mismatch");
                for(int i=0;i<cu.size();i++){
                    Section a=cu.get(i),b=derived.get(i);
                    if(!a.id.equals(b.id)||a.start!=b.start||a.end!=b.end)
                        throw new JSONException("Prayer section script boundaries");
                }
                all.put(key(prayer.id,PrayerBookPresentation.LETTERING),derived);
            }else if(letters!=null&&modes.has(PrayerBookPresentation.LETTERING))
                throw new JSONException("Unexpected prayer section lettering");
            for(Iterator<String> it=modes.keys();it.hasNext();){
                String code=it.next();
                if(!PrayerBookCorpus.language(code)&&!PrayerBookPresentation.LETTERING.equals(code))
                    throw new JSONException("Unexpected prayer section representation");
            }
        }
        for(Iterator<String> it=prayers.keys();it.hasNext();)
            if(source.prayer(it.next())==null)throw new JSONException("Unknown prayer sections ID");
        return new PrayerBookSections(source.sourceSha256,letters==null?"":letters.assetSha256,presentation.assetSha256,all);
    }
    private static List<Section> parseMode(JSONArray rows,int blockCount,PrayerBookPresentation.Reading parent)throws JSONException{
        if(rows.length()==0||parent==null)throw new JSONException("Empty prayer sections");
        List<Section> result=new ArrayList<>();
        Set<String> ids=new HashSet<>(),titles=new HashSet<>();
        int next=0;
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);
            if(row.length()!=5||!(row.opt("id") instanceof String)||!(row.opt("title") instanceof String))
                throw new JSONException("Invalid prayer section");
            String id=row.getString("id"),title=row.getString("title");
            int start=integer(row,"start"),end=integer(row,"end"),titleBlock=integer(row,"titleBlock");
            if(!id.matches("[a-z0-9][a-z0-9-]{0,63}")||!ids.add(id)||title.trim().isEmpty()||!titles.add(title)
                ||start!=next||end<=start||end>blockCount
                ||titleBlock!=-1&&(titleBlock<start||titleBlock>=end))
                throw new JSONException("Prayer section bounds, title or identity");
            PrayerBookCorpus.Block heading=titleBlock<0?null:parent.rawBlock(titleBlock);
            String witness=titleBlock<0?parent.title:heading==null?"":heading.text;
            if(!witness.contains(title))throw new JSONException("Prayer section title is not source-derived");
            if("whole".equals(id)&&(rows.length()!=1||titleBlock!=-1||!title.equals(parent.title)))
                throw new JSONException("Invalid whole prayer section");
            PrayerBookPresentation.Reading reading=parent.section(title,start,end);
            if(reading.blocks.isEmpty())throw new JSONException("Empty displayed prayer section");
            result.add(new Section(id,title,start,end,titleBlock,reading));next=end;
        }
        if(next!=blockCount||rows.length()==1&&!ids.contains("whole"))
            throw new JSONException("Incomplete prayer section coverage");
        return Collections.unmodifiableList(result);
    }
    private static int integer(JSONObject row,String key)throws JSONException{
        Object value=row.opt(key);
        if(!(value instanceof Number))throw new JSONException("Invalid prayer section number");
        double real=((Number)value).doubleValue();int integer=((Number)value).intValue();
        if(real!=integer)throw new JSONException("Invalid prayer section number");
        return integer;
    }
}
