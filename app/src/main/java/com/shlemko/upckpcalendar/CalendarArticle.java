package com.shlemko.upckpcalendar;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class CalendarArticle {
    static String title(MainActivity a) {
        return CalendarPreferences.language(a).getLanguage().equals("en")?"Church calendars":"Церковні календарі";
    }
    static String contentsLabel(MainActivity a) {
        return CalendarPreferences.language(a).getLanguage().equals("en")?"Contents":"Зміст";
    }
    private final MainActivity a;
    private final CalendarUi ui;
    private final boolean en;
    private final LinearLayout page;
    private final ScrollView scroll;
    CalendarArticle(MainActivity a) {
        this.a=a;ui=a.ui;en=CalendarPreferences.language(a).getLanguage().equals("en");
        page=ui.page();scroll=ui.scroll(page);scroll.setTag("calendar_article");
    }
    View build() {
        try {
            JSONObject article=new JSONObject(Artwork.assetText(a,"articles/calendar-"+(en?"en":"uk")+".json"));
            JSONArray sections=article.getJSONArray("sections");
            if(a.articleSection<0 || a.articleSection>=sections.length()) overview(article,sections);
            else chapter(sections,a.articleSection);
        }catch(JSONException ex){
            page.removeAllViews();paragraph(en?"The article could not be loaded.":"Не вдалося завантажити статтю.",ui.ink);
        }
        return scroll;
    }
    private void overview(JSONObject article,JSONArray sections)throws JSONException{
        ui.above(page,meta(article.getString("edition"),ui.muted),4);
        heading(article.getString("title"),23);
        TextView subtitle=ui.serif(article.getString("subtitle"),CalendarUi.READING_SP,ui.muted);
        subtitle.setTextIsSelectable(true);ui.above(page,subtitle,6);
        ui.above(page,ui.serif((en?"Author: ":"Автор: ")+article.getString("author"),Math.max(14,CalendarUi.READING_SP-2),ui.muted),6);
        if(en)ui.above(page,ui.serif("English translation of the Ukrainian survey.",Math.max(13,CalendarUi.READING_SP-3),ui.muted),4);
        page.addView(new View(a),ui.box(MATCH,12));ui.rule(page);
        heading(contentsLabel(a),20);
        for(int i=0;i<sections.length();i++){
            final int index=i;JSONObject section=sections.getJSONObject(i);
            LinearLayout row=ui.row();ui.pad(row,0,7,0,7);row.setMinimumHeight(ui.dp(48));
            TextView number=meta(String.format(java.util.Locale.ROOT,"%02d",i+1),ui.accent);
            number.setGravity(Gravity.CENTER);number.setMinWidth(ui.dp(36));row.addView(number,ui.box(WRAP,WRAP));
            TextView name=ui.serif(section.getString("toc"),CalendarUi.READING_SP,ui.ink);
            ui.pad(name,4,0,8,0);row.addView(name,ui.flex());
            row.addView(ui.image(R.drawable.ic_right,ui.muted),ui.box(18,18));
            row.setBackground(ui.pressed(0,8,0));row.setFocusable(true);
            row.setTag("article_toc_"+index);
            row.setContentDescription(section.getString("toc"));
            row.setOnClickListener(v->a.showArticleSection(index));page.addView(row,ui.box(MATCH,WRAP));ui.rule(page);
        }
        if(a.lastArticleSection()>=0 && a.lastArticleSection()<sections.length()){
            JSONObject last=sections.getJSONObject(a.lastArticleSection());
            LinearLayout resume=articleLink(R.drawable.ic_book,en?"Continue reading":"Продовжити читання",last.getString("toc"),a::resumeArticle);
            resume.setTag("article_resume");
            ui.above(page,resume,8);
        }
        ui.above(page,articleLink(R.drawable.ic_calculator,CalendarComparison.title(a),"",()->CalendarComparison.show(a,a.date.civil[0])),8);
    }
    private void chapter(JSONArray sections,int index)throws JSONException{
        JSONObject section=sections.getJSONObject(index);
        ui.above(page,meta(String.format(java.util.Locale.ROOT,en?"Section %d / %d":"Розділ %d / %d",index+1,sections.length()),ui.muted),4);
        LinearLayout progress=ui.row();
        for(int i=0;i<sections.length();i++){
            View bar=new View(a);bar.setBackground(ui.shape(i==index?ui.accent:ui.border,2,0));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,ui.dp(3),1);p.rightMargin=i==sections.length()-1?0:ui.dp(4);progress.addView(bar,p);
        }
        ui.above(page,progress,6);
        View chapterHeading=heading(section.getString("title"),23);chapterHeading.setTag("article_chapter_heading");
        JSONArray blocks=section.getJSONArray("blocks");
        for(int i=0;i<blocks.length();i++)block(blocks.getJSONObject(i));
        if(index==3)ui.above(page,articleLink(R.drawable.ic_calculator,CalendarComparison.title(a),"",()->CalendarComparison.show(a,a.date.civil[0])),12);
        page.addView(new View(a),ui.box(MATCH,12));ui.rule(page);
        if(index+1<sections.length())ui.above(page,articleLink(0,en?"Next section":"Наступний розділ",sections.getJSONObject(index+1).getString("toc"),()->a.showArticleSection(index+1)),4);
        else ui.above(page,articleLink(R.drawable.ic_article_contents,contentsLabel(a),"",()->a.showArticleSection(-1)),8);
    }
    private TextView meta(String value,int color){return ui.serif(value,Math.max(12,CalendarUi.READING_SP-3),color);}
    private LinearLayout articleLink(int icon,String label,String detail,Runnable action){
        LinearLayout row=ui.link(icon,label,detail,action);
        int wordsIndex=icon==0?0:1;
        LinearLayout words=(LinearLayout)row.getChildAt(wordsIndex);
        for(int i=0;i<words.getChildCount();i++){
            View v=words.getChildAt(i);
            if(v instanceof TextView){
                TextView text=(TextView)v;
                text.setTypeface(ui.readingFont());
                text.setTextSize(i==0?CalendarUi.READING_SP:Math.max(13,CalendarUi.READING_SP-2));
            }
        }
        return row;
    }
    private View heading(String value,int size){
        TextView v=ui.serif(value,Math.max(size,CalendarUi.READING_SP+2),ui.ink);
        if(Build.VERSION.SDK_INT>=28)v.setAccessibilityHeading(true);
        ui.above(page,v,12);return v;
    }
    private void paragraph(String value,int color){
        TextView v=ui.serif(value,CalendarUi.READING_SP,color);v.setTextIsSelectable(true);
        v.setLineSpacing(ui.dp(3),1.12f);ui.above(page,v,9);
    }
    private void block(JSONObject b)throws JSONException{
        switch(b.getString("kind")){
            case "h3":heading(b.getString("text"),20);break;
            case "p":paragraph(b.getString("text"),ui.ink);break;
            case "aside":{
                TextView v=ui.serif(b.getString("text"),CalendarUi.READING_SP,ui.ink);
                v.setTextIsSelectable(true);v.setLineSpacing(ui.dp(3),1.12f);
                ui.pad(v,12,10,12,10);v.setBackground(ui.shape(ui.surface,10,ui.border));
                ui.above(page,v,12);break;
            }
            case "table":table(b.getJSONArray("headers"),b.getJSONArray("rows"));break;
            case "sources":{
                JSONArray links=b.getJSONArray("links");
                for(int i=0;i<links.length();i++){
                    JSONObject item=links.getJSONObject(i);String url=item.getString("url");
                    String label=String.format(java.util.Locale.ROOT,"[%02d] %s",i+1,item.getString("text"));
                    TextView link=ui.serif(label,Math.max(15,CalendarUi.READING_SP-1),ui.accent);
                    ui.pad(link,0,8,0,8);link.setMinHeight(ui.dp(48));link.setFocusable(true);
                    link.setBackground(ui.pressed(0,8,0));link.setOnClickListener(v->open(url));page.addView(link);ui.rule(page);
                }break;
            }
            default:throw new JSONException("Unknown article block");
        }
    }
    private void table(JSONArray headers,JSONArray rows)throws JSONException{
        // Keep all source cells, using grouped rows on phones and compact date pairs
        // rather than separate oversized cards or horizontally clipped tables.
        LinearLayout group=ui.column();ui.pad(group,12,2,12,2);group.setBackground(ui.shape(ui.surface,12,ui.border));
        for(int i=0;i<rows.length();i++){
            JSONArray row=rows.getJSONArray(i);
            if(row.length()!=headers.length())throw new JSONException("Table width");
            if(i>0)ui.rule(group);
            TextView name=ui.serif(row.getString(0),CalendarUi.READING_SP,ui.accent);
            name.setTextIsSelectable(true);if(Build.VERSION.SDK_INT>=28)name.setAccessibilityHeading(true);
            ui.above(group,name,10);
            for(int c=1;c<row.length();c++){
                String label=headers.getString(c),value=row.getString(c);
                if(headers.length()==4 && a.getResources().getConfiguration().screenWidthDp>=360 && a.getResources().getConfiguration().fontScale<=1.15f){
                    LinearLayout pair=ui.row();pair.setGravity(Gravity.TOP);
                    TextView key=meta(label,ui.muted);ui.pad(key,0,0,8,0);pair.addView(key,new LinearLayout.LayoutParams(0,WRAP,1.1f));
                    TextView val=ui.serif(value,CalendarUi.READING_SP-1,ui.ink);val.setTextIsSelectable(true);pair.addView(val,new LinearLayout.LayoutParams(0,WRAP,1f));ui.above(group,pair,4);
                }else{
                    ui.above(group,meta(label,ui.muted),6);
                    TextView val=ui.serif(value,CalendarUi.READING_SP,ui.ink);val.setTextIsSelectable(true);ui.above(group,val,1);
                }
            }
            View gap=new View(a);group.addView(gap,ui.box(MATCH,10));
        }
        ui.above(page,group,12);
    }
    private void open(String url){
        Uri uri=Uri.parse(url);if(!"https".equals(uri.getScheme()))return;
        try{a.startActivity(new Intent(Intent.ACTION_VIEW,uri));}
        catch(android.content.ActivityNotFoundException ex){Toast.makeText(a,en?"No browser available":"Немає доступного браузера",Toast.LENGTH_SHORT).show();}
    }
}
