package com.shlemko.upckpcalendar;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import static com.shlemko.upckpcalendar.CalendarUi.*;

/** Bundled, native article reader. No PDF, WebView, network or script required. */
final class CalendarArticle {
    static String title(MainActivity a) {
        return CalendarPreferences.language(a).getLanguage().equals("en") ? "Church calendars" : "Про церковні календарі";
    }
    static void show(MainActivity a) { a.openArticle(); }
    private final MainActivity a;
    private final CalendarUi ui;
    private final boolean en;
    private final LinearLayout page;
    private final ScrollView scroll;
    CalendarArticle(MainActivity a) {
        this.a=a;ui=a.ui;en=CalendarPreferences.language(a).getLanguage().equals("en");
        page=ui.page();scroll=ui.scroll(page);
        scroll.setTag("calendar_article");
    }
    View build() {
        try {
            JSONObject article=new JSONObject(Artwork.assetText(a,"articles/calendar-"+(en?"en":"uk")+".json"));
            JSONArray sections=article.getJSONArray("sections");
            page.addView(ui.small(article.getString("edition"),ui.muted));
            heading(article.getString("title"),26);
            paragraph(article.getString("subtitle"),ui.ink);
            ui.above(page,ui.text((en?"Author: ":"Автор: ")+article.getString("author"),16,ui.muted),8);
            if(en)ui.above(page,ui.text("English translation of the Ukrainian survey.",14,ui.muted),4);
            ui.rule(page);
            heading(en?"Contents":"Зміст",20);
            View[] anchors=new View[sections.length()];
            for(int i=0;i<sections.length();i++){
                final int index=i;
                JSONObject section=sections.getJSONObject(i);
                page.addView(ui.link(0,section.getString("toc"),"",()->{
                    View anchor=anchors[index];if(anchor!=null)scroll.smoothScrollTo(0,anchor.getTop());
                }));
            }
            ui.above(page,ui.button(CalendarComparison.title(a),()->CalendarComparison.show(a,a.date.civil[0])),8);
            for(int i=0;i<sections.length();i++){
                JSONObject section=sections.getJSONObject(i);
                ui.rule(page);
                anchors[i]=heading(section.getString("title"),22);
                JSONArray blocks=section.getJSONArray("blocks");
                for(int j=0;j<blocks.length();j++)block(blocks.getJSONObject(j));
                ui.above(page,ui.button(en?"Back to contents":"До змісту",()->scroll.smoothScrollTo(0,0)),10);
            }
        }catch(JSONException ex){
            page.removeAllViews();
            paragraph(en?"The article could not be loaded.":"Не вдалося завантажити статтю.",ui.ink);
        }
        return scroll;
    }
    private View heading(String value,int size){
        TextView v=ui.serif(value,Math.max(size,a.fontSize()+2),ui.accent);
        if(Build.VERSION.SDK_INT>=28)v.setAccessibilityHeading(true);
        ui.above(page,v,14);return v;
    }
    private void paragraph(String value,int color){
        TextView v=ui.serif(value,a.fontSize(),color);
        v.setTextIsSelectable(true);v.setLineSpacing(ui.dp(3),1.12f);
        ui.above(page,v,8);
    }
    private void block(JSONObject b)throws JSONException{
        switch(b.getString("kind")){
            case "h3":heading(b.getString("text"),20);break;
            case "p":paragraph(b.getString("text"),ui.ink);break;
            case "aside":{
                TextView v=ui.serif(b.getString("text"),a.fontSize(),ui.ink);
                v.setTextIsSelectable(true);v.setLineSpacing(ui.dp(3),1.12f);
                ui.pad(v,12,10,12,10);v.setBackground(ui.shape(ui.surface,10,ui.border));
                ui.above(page,v,10);break;
            }
            case "table":table(b.getJSONArray("headers"),b.getJSONArray("rows"));break;
            case "sources":{
                JSONArray links=b.getJSONArray("links");
                for(int i=0;i<links.length();i++){
                    JSONObject item=links.getJSONObject(i);
                    String url=item.getString("url");
                    String label=String.format(java.util.Locale.ROOT,"[%02d] %s",i+1,item.getString("text"));
                    TextView link=ui.text(label,Math.max(15,a.fontSize()-1),ui.accent);
                    ui.pad(link,0,8,0,8);link.setMinHeight(ui.dp(48));link.setFocusable(true);
                    link.setBackground(ui.pressed(0,8,0));link.setOnClickListener(v->open(url));
                    page.addView(link);ui.rule(page);
                }break;
            }
            default:throw new JSONException("Unknown article block");
        }
    }
    private void table(JSONArray headers,JSONArray rows)throws JSONException{
        // A vertically reflowed table retains every cell and its column heading;
        // no horizontal scroll, clipping or tiny table fonts at high font scale.
        for(int i=0;i<rows.length();i++){
            JSONArray row=rows.getJSONArray(i);
            if(row.length()!=headers.length())throw new JSONException("Table width");
            LinearLayout card=ui.column();ui.pad(card,12,10,12,10);
            card.setBackground(ui.shape(ui.surface,10,ui.border));
            TextView name=ui.serif(row.getString(0),Math.max(18,a.fontSize()),ui.accent);
            name.setTextIsSelectable(true);if(Build.VERSION.SDK_INT>=28)name.setAccessibilityHeading(true);
            card.addView(name);
            for(int c=1;c<row.length();c++){
                ui.above(card,ui.small(headers.getString(c),ui.muted),8);
                TextView v=ui.text(row.getString(c),a.fontSize(),ui.ink);v.setTextIsSelectable(true);
                ui.above(card,v,2);
            }
            ui.above(page,card,8);
        }
    }
    private void open(String url){
        Uri uri=Uri.parse(url);
        if(!"https".equals(uri.getScheme()))return;
        try{a.startActivity(new Intent(Intent.ACTION_VIEW,uri));}
        catch(android.content.ActivityNotFoundException ex){Toast.makeText(a,en?"No browser available":"Немає доступного браузера",Toast.LENGTH_SHORT).show();}
    }
}
