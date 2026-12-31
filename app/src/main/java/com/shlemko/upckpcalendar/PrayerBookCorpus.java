package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

/** Bilingual navigation metadata, three independently verified text editions.
 * Missing language variants are never substituted in the reading screen. */
final class PrayerBookCorpus {
    static final String ASSET="prayerbook.json";
    static final String[] LANGUAGES={"uk","cu","en"};
    static boolean language(String s){return "uk".equals(s)||"cu".equals(s)||"en".equals(s);}
    static String name(String code,boolean en){
        if("cu".equals(code))return en?"Church Slavonic":"Церковнослов’янська";
        if("en".equals(code))return en?"English":"Англійська";
        return en?"Ukrainian":"Українська";
    }
    static final class Category {
        final String id,uk,en;
        Category(String id,String uk,String en){this.id=id;this.uk=uk;this.en=en;}
        String title(boolean english){return english?en:uk;}
    }
    static final class Block {
        final String type,text;
        Block(String type,String text){this.type=type;this.text=text;}
    }
    static final class Source {
        final String title,edition,locator,url,rights,method,license,author,licenseUrl,sourceBlob;
        final List<String> editorialSources,additionalSources;
        final boolean shareable;
        Source(JSONObject o)throws JSONException{
            title=required(o,"title");edition=required(o,"edition");locator=required(o,"locator");
            url=required(o,"url");rights=required(o,"rights");method=required(o,"method");
            license=optional(o,"license");author=optional(o,"author");
            licenseUrl=optional(o,"licenseUrl");sourceBlob=optional(o,"sourceBlob");
            editorialSources=sourceLinks(o,"editorialSources");additionalSources=sourceLinks(o,"additionalSources");
            if(!validSourceUrl(url)||!licenseUrl.isEmpty()&&!validSourceUrl(licenseUrl)||o.has("shareable")&&!(o.opt("shareable") instanceof Boolean))
                throw new JSONException("Invalid prayer provenance");
            shareable=Boolean.TRUE.equals(o.opt("shareable"));
        }
        private static List<String> sourceLinks(JSONObject o,String field)throws JSONException{
            if(!o.has(field))return Collections.emptyList();
            JSONArray links=o.getJSONArray(field);
            List<String> values=new ArrayList<>();
            for(int i=0;i<links.length();i++){
                String value=links.getString(i);
                if(!validSourceUrl(value))throw new JSONException("Invalid supplementary prayer source");
                values.add(value);
            }
            return Collections.unmodifiableList(values);
        }
        String citation(){
            return (author.isEmpty()?"":author+"\n")+title+"\n"+edition+"\n"+locator+"\n"+url+"\n"+rights+
                (license.isEmpty()?"":"\n"+license)+"\n"+method;
        }
    }
    static final class Variant {
        final String title,search;
        final List<Block> blocks;
        final Source source;
        Variant(String title,List<Block> blocks,Source source){
            this.title=title;this.blocks=Collections.unmodifiableList(blocks);this.source=source;
            StringBuilder text=new StringBuilder(title);
            for(Block b:blocks)text.append(' ').append(b.text);
            search=normalize(text.toString());
        }
    }
    static final class Prayer {
        final String id,category,titleSearch;
        final Map<String,Variant> variants;
        Prayer(String id,String category,Map<String,Variant> variants){
            this.id=id;this.category=category;this.variants=Collections.unmodifiableMap(variants);
            StringBuilder titles=new StringBuilder();
            for(Variant v:variants.values())titles.append(' ').append(v.title);
            titleSearch=normalize(titles.toString());
        }
        Variant in(String lang){return variants.get(lang);}
        String availableLanguage(){
            for(String lang:LANGUAGES)if(variants.containsKey(lang))return lang;
            throw new IllegalStateException("Prayer without verified variant");
        }
        String displayLanguage(String selected,String interfaceLanguage){
            if(in(selected)!=null)return selected;
            if(in(interfaceLanguage)!=null)return interfaceLanguage;
            return availableLanguage();
        }
    }
    final List<Category> categories;
    final List<Prayer> prayers;
    final String sourceSha256;
    private final Map<String,Prayer> byId;
    private final Map<String,Category> byCategory;
    private static PrayerBookCorpus cache;
    private PrayerBookCorpus(Map<String,Category> categories,Map<String,Prayer> prayers,String sha){
        sourceSha256=sha;
        byId=Collections.unmodifiableMap(prayers);byCategory=Collections.unmodifiableMap(categories);
        this.categories=Collections.unmodifiableList(new ArrayList<>(categories.values()));
        this.prayers=Collections.unmodifiableList(new ArrayList<>(prayers.values()));
    }
    Prayer prayer(String id){return byId.get(id);}
    Category category(String id){return byCategory.get(id);}
    static synchronized PrayerBookCorpus load(Context c)throws Exception{
        if(cache==null)try(InputStream in=c.getApplicationContext().getAssets().open(ASSET);
                           ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[16384];int n;
            while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            byte[] raw=out.toByteArray();
            cache=parse(new String(raw,StandardCharsets.UTF_8),sha256(raw));
        }
        return cache;
    }
    static PrayerBookCorpus parse(String text)throws JSONException{
        return parse(text,sha256(text.getBytes(StandardCharsets.UTF_8)));
    }
    private static PrayerBookCorpus parse(String text,String sha)throws JSONException{
        JSONObject root=new JSONObject(text);
        if(root.getInt("version")!=1)throw new JSONException("Prayerbook version");
        Map<String,Category> cats=new LinkedHashMap<>();
        JSONArray categories=root.getJSONArray("categories");
        for(int i=0;i<categories.length();i++){
            JSONObject c=categories.getJSONObject(i);String id=id(c,"id");
            if("all".equals(id)||cats.containsKey(id))throw new JSONException("Duplicate or reserved prayer category");
            cats.put(id,new Category(id,required(c,"uk"),required(c,"en")));
        }
        Map<String,Prayer> prayers=new LinkedHashMap<>();
        JSONArray entries=root.getJSONArray("prayers");
        for(int i=0;i<entries.length();i++){
            JSONObject item=entries.getJSONObject(i);String id=id(item,"id"),cat=id(item,"category");
            if(prayers.containsKey(id)||!cats.containsKey(cat))throw new JSONException("Invalid prayer registry");
            JSONObject languages=item.getJSONObject("languages");
            for(Iterator<String> keys=languages.keys();keys.hasNext();)
                if(!language(keys.next()))throw new JSONException("Unsupported prayer language");
            Map<String,Variant> variants=new LinkedHashMap<>();
            for(String lang:LANGUAGES){
                if(!languages.has(lang))continue;
                JSONObject v=languages.getJSONObject(lang);
                JSONArray rows=v.getJSONArray("blocks");List<Block> blocks=new ArrayList<>();boolean hasText=false;
                for(int k=0;k<rows.length();k++){
                    JSONObject b=rows.getJSONObject(k);String type=required(b,"type");
                    if(!"text".equals(type)&&!"heading".equals(type)&&!"rubric".equals(type))throw new JSONException("Invalid prayer block");
                    if("text".equals(type))hasText=true;
                    blocks.add(new Block(type,required(b,"text")));
                }
                if(!hasText)throw new JSONException("Empty prayer text");
                variants.put(lang,new Variant(required(v,"title"),blocks,new Source(v.getJSONObject("source"))));
            }
            if(variants.isEmpty())throw new JSONException("Prayer missing verified language");
            prayers.put(id,new Prayer(id,cat,variants));
        }
        if(prayers.isEmpty()||cats.isEmpty())throw new JSONException("Empty prayerbook");
        return new PrayerBookCorpus(cats,prayers,sha);
    }
    static String sha256(byte[] raw){
        try{
            byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(raw);
            char[] hex="0123456789abcdef".toCharArray(),out=new char[digest.length*2];
            for(int i=0;i<digest.length;i++){
                int n=digest[i]&255;out[i*2]=hex[n>>>4];out[i*2+1]=hex[n&15];
            }
            return new String(out);
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    /** Search all attested titles and only the selected language's body.
     * Alternative prayer bodies are never searched/displayed as the selected edition. */
    List<Prayer> search(String lang,String cat,String query){return search(lang,cat,query,null);}
    List<Prayer> search(String lang,String cat,String query,PrayerBookTranslit lettering){
        return search(lang,cat,query,lettering,null);
    }
    List<Prayer> search(String lang,String cat,String query,PrayerBookTranslit lettering,PrayerBookPresentation presentation){
        String words=normalize(query);String[] wanted=words.split(" ");List<Prayer> result=new ArrayList<>();
        for(Prayer p:prayers){
            if(!cat.isEmpty()&&!p.category.equals(cat))continue;
            if(words.isEmpty()){result.add(p);continue;}
            Variant v=p.in(lang);boolean matched=true;
            PrayerBookTranslit.Entry letters="cu".equals(lang)&&lettering!=null?lettering.entry(p.id):null;
            PrayerBookPresentation.Reading reading=presentation==null?null:presentation.reading(p.id,lang);
            PrayerBookPresentation.Reading letterReading=presentation==null?null:presentation.reading(p.id,PrayerBookPresentation.LETTERING);
            String titleSearch=p.titleSearch;
            // Keep historic aliases discoverable, and also search the clean
            // navigation label, without indexing hidden editorial notes.
            if(presentation!=null)for(String code:LANGUAGES){
                PrayerBookPresentation.Reading other=presentation.reading(p.id,code);
                if(other!=null)titleSearch+=" "+normalize(other.title);
            }
            String body=reading!=null?reading.search:v==null?"":v.search;
            String lettersBody=letters==null?"":letterReading!=null?letterReading.search:letters.search;
            for(String word:wanted)
                if(!titleSearch.contains(word)&&!body.contains(word)&&!lettersBody.contains(word)){matched=false;break;}
            if(matched)result.add(p);
        }
        return result;
    }
    private static boolean validSourceUrl(String value){
        try{
            java.net.URI uri=new java.net.URI(value);
            return "https".equalsIgnoreCase(uri.getScheme())&&uri.getHost()!=null
                &&uri.getRawUserInfo()==null&&(uri.getPort()==-1||uri.getPort()==443);
        }catch(java.net.URISyntaxException e){return false;}
    }
    // Normalize search input only. Reading, source and sharing preserve every
    // historical Unicode character, combining sign, punctuation and line break.
    static String normalize(String s){
        return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFKD).toLowerCase(Locale.ROOT)
            .replaceAll("\\p{M}+","").replaceAll("['’ʼ‘]","")
            .replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
    }
    private static String required(JSONObject o,String key)throws JSONException{
        Object v=o.opt(key);
        if(!(v instanceof String)||((String)v).trim().isEmpty())throw new JSONException("Missing prayer field: "+key);
        return (String)v;
    }
    private static String optional(JSONObject o,String key){
        Object v=o.opt(key);return v instanceof String?(String)v:"";
    }
    private static String id(JSONObject o,String key)throws JSONException{
        String value=required(o,key);
        if(!value.matches("[a-z0-9][a-z0-9_-]{0,95}"))throw new JSONException("Invalid prayer ID");
        return value;
    }
}
