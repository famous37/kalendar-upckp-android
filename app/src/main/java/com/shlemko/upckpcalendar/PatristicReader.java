package com.shlemko.upckpcalendar;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** Optional work-level commentary links. Scripture remains readable without the pack. */
final class PatristicReader {
    private PatristicReader(){}
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    // Only IO accesses these caches. Keep one language and one recently read work.
    private static String indexFile="",bodyFile="";
    private static JSONObject index;
    private static List<String> cachedPages;

    private static String read(Context app,String path,int maxBytes)throws IOException{
        try(InputStream in=app.getAssets().open(path);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[16384];
            for(int n;(n=in.read(buffer))!=-1;){
                if(out.size()+n>maxBytes)throw new IOException("Invalid commentary size");
                out.write(buffer,0,n);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }
    private static JSONObject pack(Context app,String lang)throws Exception{
        String file="patristic-"+lang+".json";
        if(!file.equals(indexFile)){
            indexFile=file;index=null;
            JSONObject candidate=new JSONObject(read(app,file,8*1024*1024));
            if(candidate.optInt("version")==1)index=candidate;
        }
        return index;
    }
    private static String link(String url,boolean bible){
        if(!ExternalLinks.allowed(url,true))return "";
        if(bible)return url.matches("https://famous37[.]github[.]io/bibliia-upckp-android/#read/[0-9]+/[0-9]+/[0-9]+[?]lang=(?:uk|en)")?url:"";
        URI uri=URI.create(url);
        switch(uri.getHost()){
            case "parafia.org.ua":case "www.parafia.org.ua":
            case "blagovist.info":case "www.blagovist.info":case "sophiascriptura.com":return url;
            case "github.com":
                return uri.getPath().startsWith("/HistoricalChristianFaith/Writings-Database/")||
                        uri.getPath().startsWith("/famous37/tertullian-ua/")?url:"";
            default:return "";
        }
    }
    private static final class Work {
        final String author,title,edition,credit,url,asset;
        String displayTitle;
        final LinkedHashMap<String,String> citations=new LinkedHashMap<>();
        Work(JSONObject e,String lang){
            author=e.optString("author").trim();title=e.optString("title").trim();
            displayTitle=title;
            edition=e.optString("edition").trim();
            Set<String> lines=new LinkedHashSet<>();
            lines.add(edition);lines.add(e.optString("source").trim());lines.add(e.optString("license").trim());
            lines.remove("");
            credit=String.join("\n",lines);
            url=link(e.optString("url"),false);
            String path=e.optString("asset");
            asset=path.matches("patristic-"+lang+"/[a-f0-9]{24}[.]json")?path:"";
        }
    }

    /** Work-specific provenance, opened exclusively inside Sources & Licences. */
    static void showSources(MainActivity a){
        final boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        String lang=en?"en":"uk";
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog dialog=new CalendarDialog(a,en?"Patristic commentary sources":"Джерела святоотцівських тлумачень",ui.scroll(body));
        TextView loading=ui.metadata(en?"Loading…":"Завантаження…",ui.muted);
        body.addView(loading);dialog.show();
        Context context=a.getApplicationContext();
        IO.execute(()->{
            LinkedHashMap<String,List<Work>> authors=new LinkedHashMap<>();
            try{
                JSONObject data=pack(context,lang);
                if(data!=null){
                    JSONArray rows=data.getJSONArray("works");
                    for(int i=0;i<rows.length();i++){
                        Work w=new Work(rows.getJSONObject(i),lang);
                        if(w.author.isEmpty()||w.title.isEmpty()||w.edition.isEmpty())throw new IOException();
                        authors.computeIfAbsent(w.author,key->new ArrayList<>()).add(w);
                    }
                }
            }catch(Exception absent){authors.clear();}
            a.runOnUiThread(()->{
                if(a.isFinishing()||a.isDestroyed()||!dialog.dialog.isShowing())return;
                body.removeAllViews();
                if(authors.isEmpty()){
                    body.addView(ui.metadata(en?"Commentary sources unavailable.":"Джерела тлумачень недоступні.",ui.muted));
                    return;
                }
                List<String> names=new ArrayList<>(authors.keySet());
                names.sort(java.text.Collator.getInstance(CalendarPreferences.language(a)));
                for(String author:names)body.addView(ui.link(0,author,String.valueOf(authors.get(author).size()),()->{
                    LinearLayout panel=ui.page();
                    for(Work w:authors.get(author)){
                        ui.heading(panel,w.title);
                        TextView credit=ui.body(w.credit,ui.ink);credit.setTextIsSelectable(true);
                        ui.above(panel,credit,6);
                        if(!w.url.isEmpty())panel.addView(ui.link(0,en?"Open source online":"Відкрити джерело онлайн","",()->ExternalLinks.open(a,w.url)));
                    }
                    CalendarDialog.read(a,author,ui.scroll(panel));
                }));
            });
        });
    }

    /** Call once after the complete, aligned Scripture passage has been rendered. */
    static void append(MainActivity a,LinearLayout body,List<String> keys,List<String[]> scripture,boolean en){
        if(keys.isEmpty()||keys.size()!=scripture.size())return;
        Context app=a.getApplicationContext();
        String lang=en?"en":"uk";
        IO.execute(()->{
            LinkedHashMap<Integer,Work> found=new LinkedHashMap<>();
            try{
                JSONObject data=pack(app,lang);
                if(data==null)return;
                JSONObject readings=data.getJSONObject("readings");
                JSONArray works=data.getJSONArray("works");
                for(int i=0;i<keys.size();i++){
                    JSONArray rows=readings.optJSONArray(keys.get(i));
                    if(rows==null)continue;
                    for(int n=0;n<rows.length();n++){
                        JSONArray row=rows.optJSONArray(n);
                        if(row==null||row.length()!=3)continue;
                        int id=row.optInt(0,-1);
                        String range=row.optString(1).trim();
                        if(id<0||id>=works.length()||range.isEmpty())continue;
                        Work work=found.get(id);
                        if(work==null){
                            JSONObject entry=works.optJSONObject(id);
                            if(entry==null)continue;
                            work=new Work(entry,lang);
                            if(work.title.isEmpty()||work.author.isEmpty()||work.edition.isEmpty())continue;
                            found.put(id,work);
                        }
                        work.citations.put(scripture.get(i)[0]+" "+range,link(row.optString(2),true));
                    }
                }
            }catch(Exception absent){return;}
            if(found.isEmpty())return;
            LinkedHashMap<String,List<Work>> groups=new LinkedHashMap<>();
            for(Work w:found.values()){
                String key=w.author+"\n"+w.title;
                groups.computeIfAbsent(key,k->new ArrayList<>()).add(w);
            }
            for(List<Work> group:groups.values()){
                if(group.size()<2)continue;
                for(int i=0;i<group.size();i++){
                    Work w=group.get(i);
                    w.displayTitle=w.title+" · "+(en?"Excerpt "+(i+1)+" of ":"Уривок "+(i+1)+" із ")+group.size();
                }
            }
            a.runOnUiThread(()->{
                if(a.isFinishing()||a.isDestroyed()||!body.isAttachedToWindow())return;
                a.ui.heading(body,en?"Patristic commentaries":"Святоотцівські тлумачення");
                for(Work w:found.values()){
                    body.addView(a.ui.link(0,w.author+" · "+w.displayTitle,String.join("\n",w.citations.keySet()),()->open(a,w,en)));
                    a.ui.rule(body);
                }
            });
        });
    }

    private static List<String> pages(Context app,String name)throws Exception{
        if(name.equals(bodyFile)&&cachedPages!=null)return cachedPages;
        JSONArray text=new JSONArray(read(app,name,4*1024*1024));
        if(text.length()==0)throw new IOException();
        List<String> sections=new ArrayList<>();
        StringBuilder block=new StringBuilder();
        for(int i=0;i<text.length();i++){
            Object row=text.get(i);
            if(!(row instanceof String)||row.toString().trim().isEmpty())throw new IOException();
            if(block.length()>0&&block.length()+row.toString().length()>8000){
                sections.add(block.toString());block.setLength(0);
            }
            if(block.length()>0)block.append("\n\n");
            block.append(row);
        }
        if(block.length()>0)sections.add(block.toString());
        bodyFile=name;cachedPages=sections;
        return sections;
    }
    private static void more(MainActivity a,LinearLayout content,List<String> pages,int i,boolean en){
        TextView part=a.ui.reading(pages.get(i),CalendarUi.READING_SP,a.ui.ink);
        part.setTextIsSelectable(true);a.ui.above(content,part,12);
        if(i+1<pages.size()){
            TextView button=a.ui.button(en?"Continue reading":"Читати далі",()->{});
            button.setOnClickListener(v->{
                v.setEnabled(false);content.removeView(v);
                more(a,content,pages,i+1,en);
            });
            a.ui.above(content,button,12);
        }
    }
    private static void open(MainActivity a,Work w,boolean en){
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog reader=new CalendarDialog(a,w.author,ui.scroll(body));
        ui.heading(body,w.displayTitle);
        for(String key:w.citations.keySet()){
            String uri=w.citations.get(key);
            if(uri==null||uri.isEmpty())ui.above(body,ui.body(key,ui.accent),8);
            else body.addView(ui.link(0,key,en?"Open verse in Bible online":"Відкрити вірш у Біблії онлайн",()->ExternalLinks.open(a,uri)));
        }
        ui.rule(body);
        LinearLayout content=ui.column();body.addView(content);
        reader.action(en?"Back to Scripture":"До Святого Письма",reader::dismiss);
        reader.show();
        String unavailable=en?"The text is unavailable offline.":
                "Текст недоступний офлайн.";
        if(w.asset.isEmpty()){ui.above(content,ui.metadata(unavailable,ui.muted),12);return;}
        ui.above(content,ui.metadata(en?"Opening text…":"Відкриваємо текст…",ui.muted),12);
        Context app=a.getApplicationContext();
        IO.execute(()->{
            List<String> parts=null;
            try{parts=pages(app,w.asset);}catch(Exception absent){}
            List<String> display=parts;
            a.runOnUiThread(()->{
                if(a.isFinishing()||a.isDestroyed()||!reader.dialog.isShowing())return;
                content.removeAllViews();
                if(display==null||display.isEmpty())ui.above(content,ui.metadata(unavailable,ui.muted),12);
                else {body.setKeepScreenOn(true);more(a,content,display,0,en);}
            });
        });
    }
}
