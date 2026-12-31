package com.shlemko.upckpcalendar;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Local reader. A missing verse invalidates the entire composite passage. */
final class ScriptureReader {
    private ScriptureReader() {}
    private static final Pattern REFERENCE = Pattern.compile(
        "(?:[1-4]\\s*)?[A-Za-zА-Яа-яІіЄєЇїҐґ]{1,6}\\.?\\s+(?:\\d+:\\d+(?:[-–](?:\\d+:)?\\d+)?"
        + "(?:[,;]\\s*(?:\\d+:)?\\d+(?:[-–](?:\\d+:)?\\d+)?(?!\\d|\\s*[A-Za-zА-Яа-яІіЄєЇїҐґ]))*|1[-–]4(?!\\d))");
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    // Access only on the single worker. Retain at most the active edition.
    private static String lastFile;
    private static JSONObject cached;

    static List<String> readingKeys(String text) {
        List<String> keys = new ArrayList<>();
        Matcher matcher = REFERENCE.matcher(text);
        while (matcher.find()) keys.add(matcher.group().replaceAll("[.\\s]","").replace('–','-'));
        return keys;
    }
    static void bind(MainActivity a, TextView view, String text, boolean en) {
        List<String> refs=readingKeys(text);
        if(refs.isEmpty())return;
        // On touch screens a selectable label consumes the first tap to focus.
        // The complete passage is selectable inside the reader.
        view.setTextIsSelectable(false);
        view.setFocusableInTouchMode(false);
        view.setTextColor(a.ui.accent);
        view.setPaintFlags(view.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        view.setMinHeight(a.ui.dp(48));
        view.setGravity(android.view.Gravity.CENTER_VERTICAL);
        view.setOnClickListener(v -> open(a,text,refs,en));
    }
    private static JSONObject load(Context app,String file) throws Exception {
        if(file.equals(lastFile) && cached!=null)return cached;
        try(InputStream in=app.getAssets().open(file); ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[16384];
            int count;
            while((count=in.read(buf))!=-1)out.write(buf,0,count);
            JSONObject data=new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
            lastFile=file; cached=data;
            return data;
        }
    }
    /** Source chapter navigation is independent of exact passage extraction. */
    private static final class Chapters {
        final LinkedHashMap<String,String> links=new LinkedHashMap<>();
        final LinkedHashMap<String,String> local=new LinkedHashMap<>();
        final LinkedHashMap<String,String> parallels=new LinkedHashMap<>();
        final LinkedHashMap<String,String> comparisons=new LinkedHashMap<>();
        final LinkedHashSet<String> issues=new LinkedHashSet<>();
        void load(JSONObject pack,List<String> refs,boolean en){
            JSONObject index=pack.optJSONObject("$chapters");
            if(index==null)return;
            for(String key:refs){
                JSONArray entry=index.optJSONArray(key);
                if(entry==null)continue;
                int book=entry.optInt(0,-1);
                String title=entry.optString(1,"").trim();
                JSONArray numbers=entry.optJSONArray(2),gaps=entry.optJSONArray(3);
                if(book<0||book>999||title.isEmpty()||numbers==null||gaps==null)continue;
                for(int i=0;i<numbers.length();i++){
                    int n=numbers.optInt(i,-1);
                    if(n<1||n>999)continue;
                    String url="https://famous37.github.io/bibliia-upckp-android/#read/"+book+"/"+n+"?lang="+(en?"en":"uk");
                    links.put(url,title+" "+n);
                    JSONArray context=entry.optJSONArray(5);
                    if(!pack.has(key)&&context!=null){
                        String chapter=chapterText(context.optJSONArray(i),en);
                        if(!chapter.isEmpty())local.put(url,chapter);
                    }
                }
                if(pack.has(key)||gaps.length()==0)continue;
                JSONArray alternate=entry.optJSONArray(6);
                JSONArray comparison=entry.optJSONArray(7);
                if(en&&alternate==null&&comparison!=null&&"YLT".equals(comparison.optString(0))){
                    String text=chapterText(comparison.optJSONArray(1),true);
                    if(!text.isEmpty())comparisons.put(title+" "+key.replaceFirst("^[A-Za-z]+","").replace('-','–'),text);
                }
                if(alternate!=null){
                    String label=alternate.optString(0,"");
                    boolean romans=book==73&&entry.optBoolean(4,false)&&"14:19–26".equals(label);
                    boolean joel=en&&book==46&&"4:12–21".equals(label);
                    JSONArray rows=alternate.optJSONArray(1);
                    boolean valid=(romans||joel)&&rows!=null&&rows.length()==(romans?8:10);
                    for(int i=0;valid&&i<rows.length();i++){
                        JSONArray row=rows.optJSONArray(i);
                        String expected=romans?"14:"+(19+i):"4:"+(12+i);
                        valid=row!=null&&expected.equals(row.optString(0))&&!row.optString(1,"").trim().isEmpty();
                    }
                    if(valid)parallels.put(title+" "+label,chapterText(rows,en));
                }
                List<String> missing=new ArrayList<>();
                for(int i=0;i<gaps.length();i++){
                    String gap=gaps.optString(i,"");
                    if(gap.matches("[0-9]+:[0-9]+(?:–[0-9]+)?"))missing.add(gap);
                }
                if(missing.size()!=gaps.length())continue;
                issues.add((en?"Verse numbers absent from this edition · ":"У цьому виданні немає віршів із номерами · ")+
                        title+" "+String.join(", ",missing));
                if(book==73&&entry.optBoolean(4,false))issues.add(en?"In this edition the doxology is at Romans 14:24–26.":
                        "У цьому виданні славослов’я вміщено в Рим. 14:24–26.");
            }
        }
        String chapterText(JSONArray rows,boolean en){
            if(rows==null)return "";
            StringBuilder text=new StringBuilder();
            for(int i=0;i<rows.length();i++){
                JSONArray row=rows.optJSONArray(i);
                if(row==null||!(row.opt(1) instanceof String))return "";
                if(i>0)text.append('\n');
                String number=row.optString(0,"");
                if("-1".equals(number))text.append(en?"Note · ":"Примітка · ");
                else if(!"0".equals(number))text.append(number).append("  ");
                text.append(row.optString(1));
            }
            return text.toString();
        }
        void append(MainActivity a,LinearLayout body,boolean en){
            for(String issue:issues)a.ui.above(body,a.ui.metadata(issue,a.ui.muted),8);
            for(String heading:parallels.keySet()){
                body.setKeepScreenOn(true);
                a.ui.heading(body,(en?"Numbering in this edition · ":"За нумерацією цього видання · ")+heading);
                TextView shown=a.ui.reading(parallels.get(heading),CalendarUi.READING_SP,a.ui.ink);
                shown.setTextIsSelectable(true);
                a.ui.above(body,shown,6);
            }
            for(String heading:comparisons.keySet()){
                String edition="Young’s Literal Translation (1898)";
                body.addView(a.ui.link(0,"Compare · "+heading,edition,()->{
                    LinearLayout page=a.ui.page();
                    page.addView(a.ui.metadata(edition+" · This separate translation follows its own text and verse numbering.",a.ui.muted));
                    TextView text=a.ui.reading(comparisons.get(heading),CalendarUi.READING_SP,a.ui.ink);
                    text.setTextIsSelectable(true);page.setKeepScreenOn(true);a.ui.above(page,text,8);
                    CalendarDialog.read(a,heading,a.ui.scroll(page));
                }));
            }
            for(String url:links.keySet()){
                String label=links.get(url);
                String chapter=local.get(url);
                if(chapter!=null){
                    body.addView(a.ui.link(0,label,en?"Full chapter for context":"Повна глава для довідки",()->{
                        LinearLayout page=a.ui.page();
                        TextView text=a.ui.reading(chapter,CalendarUi.READING_SP,a.ui.ink);
                        text.setTextIsSelectable(true);page.addView(text);
                        CalendarDialog.read(a,label,a.ui.scroll(page));
                    }));
                }
                body.addView(a.ui.link(0,label,en?"Open chapter in the Bible online":"Відкрити главу в Біблії онлайн",
                        ()->ExternalLinks.open(a,url)));
            }
        }
    }
    private static void open(MainActivity a,String title,List<String> refs,boolean en) {
        LinearLayout body=a.ui.page();
        TextView loading=a.ui.metadata(en?"Opening reading…":"Відкриваємо читання…",a.ui.muted);
        body.addView(loading);
        CalendarDialog reader=new CalendarDialog(a,en?"Holy Scripture":"Святе Письмо",a.ui.scroll(body));
        reader.show();
        Context context=a.getApplicationContext();
        IO.execute(()->{
            List<String[]> blocks=new ArrayList<>();
            Chapters chapters=new Chapters();
            try {
                JSONObject pack=load(context,en?"readings-en.json":"readings-uk.json");
                chapters.load(pack,refs,en);
                for(String key:refs){
                    JSONArray section=pack.optJSONArray(key);
                    if(section==null){blocks.clear();break;}
                    JSONArray verses=section.getJSONArray(1);
                    if(verses.length()==0){blocks.clear();break;}
                    StringBuilder passage=new StringBuilder();
                    for(int i=0;i<verses.length();i++){
                        JSONArray row=verses.getJSONArray(i);
                        if(i>0)passage.append("\n");
                        passage.append(row.getString(0)).append("  ").append(row.getString(1));
                    }
                    blocks.add(new String[]{section.getString(0),passage.toString()});
                }
            }catch(Exception unavailable){blocks.clear();}
            a.runOnUiThread(()->{
                if(a.isFinishing() || a.isDestroyed() || !reader.dialog.isShowing())return;
                body.removeAllViews();
                a.ui.above(body,a.ui.sectionLabel(title),6);
                if(blocks.isEmpty()) {
                    a.ui.above(body,a.ui.metadata(en?"This reading could not be matched exactly in the selected edition. The original reference is shown above.":
                        "Це читання не вдалося точно зіставити з вибраним виданням. Вище подано первісне покликання.",a.ui.muted),12);
                    chapters.append(a,body,en);
                    return;
                }
                body.setKeepScreenOn(true);
                for(String[] section:blocks){
                    a.ui.heading(body,section[0]);
                    TextView text=a.ui.reading(section[1],CalendarUi.READING_SP,a.ui.ink);
                    text.setTextIsSelectable(true);
                    a.ui.above(body,text,6);
                }
                a.ui.above(body,a.ui.metadata(en?"Updated Brenton English Septuagint · American Standard Version Byzantine Text":
                    "Біблія в перекладі Патріярха Філарета · УПЦ Київського Патріярхату",a.ui.muted),18);
                chapters.append(a,body,en);
                PatristicReader.append(a,body,refs,blocks,en);
            });
        });
    }
}
