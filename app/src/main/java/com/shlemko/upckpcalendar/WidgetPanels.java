package com.shlemko.upckpcalendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.util.LinkedHashSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Public calendar only. A launcher instance stores just its own display switch. */
final class WidgetPanels {
    static final String TOGGLE="com.shlemko.upckpcalendar.WIDGET_PANEL_TOGGLE";
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget_panels",0);}
    private static String key(int id){return "alternate_"+id;}
    static void remove(Context c,int id){prefs(c).edit().remove(key(id)).apply();}
    static void restore(Context c,int oldId,int newId){
        if(oldId==newId)return;
        SharedPreferences p=prefs(c);
        p.edit().putBoolean(key(newId),p.getBoolean(key(oldId),false)).remove(key(oldId)).apply();
    }
    static void toggle(Context c,int id){
        SharedPreferences p=prefs(c);
        p.edit().putBoolean(key(id),!p.getBoolean(key(id),false)).apply();
    }

    static int firstColumn(int firstJdn,boolean sundayFirst){
        return Math.floorMod(firstJdn+(sundayFirst?1:0),7);
    }
    static int monthCells(int offset,int days){
        return ((offset+days+6)/7)*7;
    }
    static String fastingRow(String row,boolean hide){
        int split=row.indexOf(" · ");
        if(!hide||split<0)return row;
        return row.substring(0,split+3)+FastingPeriod.display(row.substring(split+3),true);
    }
    private static void span(SpannableStringBuilder text,Object style,int from){
        text.setSpan(style,from,text.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    private static CharSequence grid(ChurchDate day,boolean en,boolean sundayFirst,int accent){
        int year=day.civil[0],month=day.civil[1];
        int first=CalendarMath.gregorianToJdn(year,month,1);
        int offset=firstColumn(first,sundayFirst);
        String[] week=en?new String[]{"Mo","Tu","We","Th","Fr","Sa","Su"}:
                new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
        SpannableStringBuilder text=new SpannableStringBuilder();
        for(int i=0;i<7;i++){
            if(i>0)text.append(' ');
            text.append(week[(i+(sundayFirst?6:0))%7]);
        }
        span(text,new ForegroundColorSpan(accent),0);
        int length=CalendarStyle.GREGORIAN.daysInMonth(year,month);
        int cells=monthCells(offset,length);
        for(int cell=0;cell<cells;cell++){
            text.append(cell%7==0?'\n':' ');
            // Keep a centred last row aligned even when the launcher trims ordinary spaces.
            if(cell<offset||cell>=offset+length){text.append("\u00a0\u00a0");continue;}
            int n=cell-offset+1,j=first+n-1;
            if(n<10)text.append(' ');
            int start=text.length();
            text.append(Integer.toString(n));
            if(j==day.jdn){
                span(text,new StyleSpan(Typeface.BOLD),start);
                span(text,new UnderlineSpan(),start);
            }
            if(CalendarMath.supported(j)&&DayAppearance.great(new ChurchDate(j,day.calendarStyle,day.locale)))
                span(text,new ForegroundColorSpan(accent),start);
        }
        return text;
    }

    // The bibliography is indexed by the exact, disjoint reading key. A verified
    // quotation belongs to a work, never to an inferred verse or a nearby date.
    private static JSONObject index,quotes;
    private static String cachedLang;
    private static synchronized String[] lookup(Context c,ChurchDate day,boolean en){
        String lang=en?"en":"uk";
        try{
            if(!lang.equals(cachedLang)){
                JSONObject loaded=new JSONObject(Artwork.assetText(c,"patristic-"+lang+".json"));
                if(loaded.optInt("version")!=1)return null;
                index=loaded;cachedLang=lang;
            }
            if(quotes==null){
                try{quotes=new JSONObject(Artwork.assetText(c,"widget-thoughts.json"));}
                catch(org.json.JSONException absent){quotes=new JSONObject();}
            }
            JSONObject readings=index.getJSONObject("readings");
            JSONArray works=index.getJSONArray("works");
            LinkedHashSet<String> keys=new LinkedHashSet<>();
            LiturgicalDetails.collect(c,day,new LiturgicalDetails.Sink(){
                public void heading(String label){}
                public void add(String line){keys.addAll(ScriptureReader.readingKeys(line));}
            });
            String[] fallback=null;
            for(String key:keys){
                JSONArray rows=readings.optJSONArray(key);
                if(rows==null)continue;
                for(int i=0;i<rows.length();i++){
                    JSONArray row=rows.optJSONArray(i);
                    if(row==null||row.length()!=3||row.optString(1).trim().isEmpty())continue;
                    JSONObject w=works.optJSONObject(row.optInt(0,-1));
                    if(w==null)continue;
                    String author=w.optString("author"),title=w.optString("title"),source=w.optString("source");
                    if(author.isEmpty()||title.isEmpty()||source.isEmpty())continue;
                    String quote=quotes.optString(w.optString("asset"),"");
                    String[] candidate={key,author,title,source,quote};
                    if(!quote.isEmpty())return candidate;
                    if(fallback==null)fallback=candidate;
                }
            }
            return fallback;
        }catch(Exception missing){return null;}
    }
    static String reference(String key,boolean en){
        return key.replaceFirst("([a-zA-Zа-яА-ЯіІїЇєЄґҐ])([0-9])",en?"$1 $2":"$1. $2").replace('-','–');
    }

    static void render(Context c,AppWidgetManager manager,int id,int width,int height,boolean month){
        ChurchDate day=CalendarPreferences.date(c,ChurchDate.today());
        boolean en="en".equals(day.locale.getLanguage()),alternate=prefs(c).getBoolean(key(id),false);
        boolean dark=UiTheme.isDark(c);
        int ink=Color.parseColor(ThemeTokens.ink(dark)),accent=Color.parseColor(ThemeTokens.accent(dark));
        RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.widget_panel);
        views.setInt(R.id.widget_card,"setBackgroundResource",CalendarPreferences.prefs(c).getInt("theme",0)==3?
                R.drawable.widget_background_black:dark?R.drawable.widget_background:R.drawable.widget_background_light);
        String title,control="",description="",accessibility;
        CharSequence text;
        if(month){
            title=day.weekday()+" · "+ChurchDate.full(day.civil,day.locale);
            control=alternate?(en?"Su":"Нд"):(en?"Mo":"Пн");
            description=alternate?(en?"Start week on Monday":"Починати тиждень із понеділка"):
                    (en?"Start week on Sunday":"Починати тиждень із неділі");
            text=grid(day,en,alternate,accent);
            accessibility=ChurchDate.full(day.civil,day.locale)+" · "+day.weekday()+" · "+c.getString(R.string.open_calendar);
        }else{
            String[] selected=lookup(c,day,en);
            title=ChurchDate.full(day.civil,day.locale);
            String value;
            if(selected==null){
                value=en?"No commentary is available for today’s readings.":"До сьогоднішніх читань у збірці немає тлумачення.";
            }else{
                String ref=reference(selected[0],en);
                title+=" · "+ref;
                value=selected[1]+"\n"+selected[2]+" · "+selected[3];
                if(!selected[4].isEmpty()){
                    control=alternate?(en?"Quote":"Уривок"):(en?"Title":"Назва");
                    description=alternate?(en?"Show excerpt":"Показати уривок"):(en?"Show title only":"Показати лише назву");
                    if(!alternate)value=selected[1]+" · "+selected[3]+"\n"+selected[4]+"\n"+selected[2];
                }
            }
            SpannableStringBuilder body=new SpannableStringBuilder(value);
            span(body,new TypefaceSpan("sans-serif"),0);
            text=body;
            accessibility=title+"\n"+value;
        }
        views.setTextViewText(R.id.widget_panel_title,title);
        views.setTextColor(R.id.widget_panel_title,accent);
        views.setViewVisibility(R.id.widget_panel_toggle,control.isEmpty()?View.GONE:View.VISIBLE);
        views.setTextViewText(R.id.widget_panel_toggle,control);
        views.setTextColor(R.id.widget_panel_toggle,accent);
        views.setContentDescription(R.id.widget_panel_toggle,description);
        views.setTextViewText(R.id.widget_panel_content,text);
        views.setContentDescription(R.id.widget_panel_content,accessibility);
        views.setTextColor(R.id.widget_panel_content,ink);
        float density=c.getResources().getDisplayMetrics().density;
        int pixels=Math.max(1,Math.round(((width>0?width:260)-20)*density));
        int available=Math.max(1,Math.round(((height>0?height:210)-66)*density));
        TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.MONOSPACE);
        int size=Math.max(10,Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                (month?18:16)*CalendarPreferences.fontMultiplier(c),c.getResources().getDisplayMetrics())));
        final int floor=Math.max(9,Math.round((month?8:11)*density));
        while(size>floor){
            paint.setTextSize(size);
            StaticLayout layout=StaticLayout.Builder.obtain(text,0,text.length(),paint,pixels).setIncludePad(false).build();
            if(layout.getHeight()<=available&&(!month||paint.measureText("00 00 00 00 00 00 00")<=pixels))break;
            size--;
        }
        views.setTextViewTextSize(R.id.widget_panel_content,TypedValue.COMPLEX_UNIT_PX,size);
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        Intent open=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("open_today",true);
        views.setOnClickPendingIntent(R.id.widget_card,PendingIntent.getActivity(c,id,open,flags));
        Intent option=new Intent(c,month?MonthWidget.class:PatristicWidget.class).setAction(TOGGLE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        views.setOnClickPendingIntent(R.id.widget_panel_toggle,PendingIntent.getBroadcast(c,id,option,flags));
        manager.updateAppWidget(id,views);
    }
    private WidgetPanels(){}
}
