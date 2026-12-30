package com.shlemko.upckpcalendar;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** A voluntary bookshelf. Never assign draft texts to a service or assume tone 1. */
final class OctoechosReader {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private OctoechosReader(){}
    // Typography only. Source and selectable hymn texts retain their original spelling.
    static String bookLabel(String title){
        return title.replace("Хрестовоскресний","Хресто\u00adвоскресний")
                .replace("Хрестобогородичний","Хресто\u00adбого\u00adродичний")
                .replace("Богородичний","Бого\u00adродичний");
    }
    private static String tone(boolean en,int value){return (en?"Tone ":"Глас ")+value;}
    private static String hint(boolean en){
        return en?"Reading translations under editorial review. Selected texts are given without prescribed repetitions.":
                "Переклади для читання, що проходять редакційну перевірку. Подано окремі тексти без уставних повторів.";
    }
    static void show(MainActivity a,ChurchDate date){
        boolean en="en".equals(date.locale.getLanguage());
        CalendarUi ui=a.ui;
        LinearLayout page=ui.page();
        CalendarDialog dialog=new CalendarDialog(a,en?"Octoechos":"Октоїх",ui.scroll(page));
        int suggested=ServiceBooks.suggestedTone(date.jdn,date.calendarStyle);
        page.addView(ui.metadata(hint(en),ui.muted));
        String lead=suggested==0?(en?"Choose a tone to browse.":"Виберіть глас для перегляду."):
                (en?"Tone of ordinary Sunday Matins · ":"Глас рядової недільної утрені · ")+suggested;
        ui.above(page,ui.body(lead,ui.ink),10);
        TextView loading=ui.metadata(en?"Loading…":"Завантаження…",ui.muted);
        page.addView(loading);
        Context context=a.getApplicationContext();
        dialog.show();
        IO.execute(()->{
            try{
                JSONArray data=new JSONArray(Artwork.assetText(context,en?"octoechos-en.json":"octoechos-uk.json"));
                int[] counts=new int[9];
                if(data.length()!=33)throw new IllegalArgumentException();
                for(int i=0;i<data.length();i++){
                    JSONObject b=data.getJSONObject(i);
                    int n=b.getInt("tone");
                    if(n<1||n>8||b.getString("title").trim().isEmpty())throw new IllegalArgumentException();
                    counts[n]++;
                    JSONArray groups=b.getJSONArray("groups");
                    if(groups.length()==0)throw new IllegalArgumentException();
                    for(int g=0;g<groups.length();g++){
                        JSONArray group=groups.getJSONArray(g),rows=group.getJSONArray(1);
                        if(group.getString(0).trim().isEmpty()||rows.length()==0)throw new IllegalArgumentException();
                        for(int r=0;r<rows.length();r++){
                            JSONArray v=rows.getJSONArray(r);
                            if(v.getString(0).trim().isEmpty()||v.getString(1).trim().isEmpty())throw new IllegalArgumentException();
                            v.getBoolean(2);
                        }
                    }
                }
                for(int i=1;i<=8;i++)if(counts[i]!=(i==1?12:3))throw new IllegalArgumentException();
                a.runOnUiThread(()->{
                    if(a.isFinishing()||a.isDestroyed()||!dialog.dialog.isShowing())return;
                    page.removeView(loading);
                    LinearLayout entries=ui.column();
                    String[] labels=new String[8];
                    for(int i=0;i<8;i++)labels[i]=tone(en,i+1);
                    android.widget.Spinner selector=ui.selector(labels,Math.max(0,suggested-1),en?"Tone":"Глас");
                    ui.above(page,selector,10);
                    page.addView(entries);
                    selector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
                        public void onNothingSelected(android.widget.AdapterView<?> p){}
                        public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int index,long id){
                            entries.removeAllViews();
                            for(int i=0;i<data.length();i++){
                                JSONObject book=data.optJSONObject(i);
                                if(book.optInt("tone")==index+1)
                                    entries.addView(ui.link(0,bookLabel(book.optString("title")),"",()->read(a,book,en)));
                            }
                        }
                    });
                });
            }catch(Exception error){
                a.runOnUiThread(()->{
                    if(dialog.dialog.isShowing())loading.setText(en?"Octoechos unavailable. Check the offline packs.":
                            "Октоїх недоступний. Перевірте офлайн-пакети.");
                });
            }
        });
    }
    private static void read(MainActivity a,JSONObject book,boolean en){
        CalendarUi ui=a.ui;
        LinearLayout page=ui.page();
        String title=bookLabel(book.optString("title"));
        page.addView(ui.sectionLabel(tone(en,book.optInt("tone"))));
        ui.above(page,ui.metadata(hint(en),ui.muted),8);
        JSONArray groups=book.optJSONArray("groups");
        for(int g=0;g<groups.length();g++){
            JSONArray group=groups.optJSONArray(g);
            String label=group.optString(0);
            page.addView(ui.link(0,label,"",()->{
                LinearLayout text=ui.page();
                text.setKeepScreenOn(true);
                text.addView(ui.metadata(title+" · "+tone(en,book.optInt("tone")),ui.muted));
                JSONArray rows=group.optJSONArray(1);
                for(int i=0;i<rows.length();i++){
                    JSONArray v=rows.optJSONArray(i);
                    ui.heading(text,bookLabel(v.optString(0)));
                    if(v.optBoolean(2))text.addView(ui.metadata(en?"This variant of the irmos awaits verification.":
                            "Варіянт ірмосу потребує звірення.",ui.muted));
                    TextView line=ui.reading(v.optString(1),CalendarUi.READING_SP,ui.ink);
                    line.setTextIsSelectable(true);
                    ui.above(text,line,8);
                }
                CalendarDialog.read(a,label,ui.scroll(text));
            }));
        }
        String source=book.optString("source");
        if(ExternalLinks.valid(source))page.addView(ui.link(R.drawable.ic_book,en?"Source":"Джерело","",()->ExternalLinks.open(a,source)));
        CalendarDialog.read(a,title,ui.scroll(page));
    }
}
