package com.shlemko.upckpcalendar;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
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
    private static void open(MainActivity a,String title,List<String> refs,boolean en) {
        LinearLayout body=a.ui.page();
        TextView loading=a.ui.metadata(en?"Opening reading…":"Відкриваємо читання…",a.ui.muted);
        body.addView(loading);
        CalendarDialog reader=new CalendarDialog(a,en?"Holy Scripture":"Святе Письмо",a.ui.scroll(body));
        reader.show();
        Context context=a.getApplicationContext();
        IO.execute(()->{
            List<String[]> blocks=new ArrayList<>();
            try {
                JSONObject pack=load(context,en?"readings-en.json":"readings-uk.json");
                for(String key:refs){
                    JSONArray section=pack.getJSONArray(key), verses=section.getJSONArray(1);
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
                    "Біблія в перекладі Патріарха Філарета · УПЦ Київського Патріархату",a.ui.muted),18);
                PatristicReader.append(a,body,refs,blocks,en);
            });
        });
    }
}
