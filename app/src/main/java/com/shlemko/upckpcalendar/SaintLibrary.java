package com.shlemko.upckpcalendar;

import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Short lives with fixed commemorations and independently dated historical events. */
final class SaintLibrary {
    private final MainActivity a;
    private final CalendarUi ui;
    private final ChurchDate day;
    private final boolean en;
    private final List<Saint> saints=new ArrayList<>();
    private final List<Event> events=new ArrayList<>();
    private final LinearLayout results;
    private final CalendarDialog dialog;
    private EditText query;
    private Spinner mode;

    static void show(MainActivity a){ new SaintLibrary(a).dialog.show(); }

    private SaintLibrary(MainActivity a){
        this.a=a;
        ui=a.ui;
        day=a.date;
        en=day.locale.getLanguage().equals("en");
        LinearLayout page=ui.page();
        results=ui.column();
        String title=tr("Синаксар","Synaxarion");
        dialog=new CalendarDialog(a,title,ui.scroll(page));
        try{
            JSONArray data=new JSONArray(Artwork.assetText(a,"saints-starter.json"));
            for(int i=0;i<data.length();i++)saints.add(new Saint(data.getJSONObject(i)));
            Collator order=Collator.getInstance(day.locale);
            saints.sort((s,t)->order.compare(s.name,t.name));
            events.sort((s,t)->Integer.compare(s.target,t.target));
        }catch(JSONException|IllegalArgumentException e){
            page.addView(ui.metadata(tr("Не вдалося відкрити Синаксар.","Could not open the Synaxarion."),ui.muted));
            return;
        }
        boolean hasDay=false;
        for(Saint saint:saints)hasDay|=saint.today;
        for(Event event:events)hasDay|=event.today;
        page.addView(ui.sectionLabel(label(day.old,day.calendarStyle)));
        if(!hasDay)ui.above(page,ui.metadata(tr("У добірці немає записів на цей день.",
                "No entries for this day in this selection."),ui.muted),8);
        mode=ui.selector(new String[]{tr("На вибраний день","Selected day"),tr("Покажчик святих","Index of saints"),
                tr("Історія Церкви","Church history")},hasDay?0:1,title);
        ui.above(page,mode,12);
        query=ui.field();
        query.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
        ui.above(page,query,8);
        ui.above(page,results,8);
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){render();}
        });
        mode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View view,int position,long id){render();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        render();
    }

    private String tr(String uk,String english){return en?english:uk;}
    private String label(int[] date,CalendarStyle style){
        return ChurchDate.full(date,day.locale)+" · "+a.getResources().getStringArray(R.array.calendar_styles)[style.ordinal()];
    }
    private static int[] parse(String date){
        String[] fields=date.split("-");
        if(fields.length!=3)throw new IllegalArgumentException("date");
        return new int[]{Integer.parseInt(fields[0]),Integer.parseInt(fields[1]),Integer.parseInt(fields[2])};
    }
    static int target(int[] date,CalendarStyle style){
        if(date[0]<1||date[0]>9999)return -1;
        try{
            int j=style.jdn(date[0],date[1],date[2]);
            return CalendarMath.supported(j)&&Arrays.equals(date,style.date(j))?j:-1;
        }catch(IllegalArgumentException e){return -1;}
    }
    private final class Event {
        final Saint saint;
        final String text,dateLabel,search;
        final int target;
        final boolean today;
        Event(Saint saint,JSONObject event,String names)throws JSONException{
            this.saint=saint;
            search=CalendarIndex.fold(names+" "+event.getString("date")+" "+event.getString("uk")+" "+event.getString("en"));
            String calendar=event.getString("calendar");
            if(!"julian".equals(calendar)&&!"gregorian".equals(calendar))throw new JSONException("calendar");
            CalendarStyle style="julian".equals(calendar)?CalendarStyle.JULIAN:CalendarStyle.GREGORIAN;
            int[] date=parse(event.getString("date"));
            target=SaintLibrary.target(date,style);
            int[] current=style.date(day.jdn);
            today=target>=0&&day.jdn>=target&&current[1]==date[1]&&current[2]==date[2];
            text=event.getString(en?"en":"uk");
            dateLabel=target<0?"":label(date,style);
        }
    }
    private final class Saint {
        final String name,years,life,works,search;
        final List<int[]> dates=new ArrayList<>();
        final List<String[]> sources=new ArrayList<>();
        boolean today;
        Saint(JSONObject item)throws JSONException{
            JSONObject local=item.getJSONObject(en?"en":"uk");
            name=local.getString("name");
            years=item.getString("years");
            life=local.getString("life");
            works=local.getString("works");
            StringBuilder full=new StringBuilder(years);
            for(String lang:new String[]{"uk","en"}){
                JSONObject t=item.getJSONObject(lang);
                full.append(' ').append(t.getString("name")).append(' ').append(t.getString("life")).append(' ').append(t.getString("works"));
            }
            JSONArray fixed=item.getJSONArray("dates");
            for(int i=0;i<fixed.length();i++){
                String mmdd=fixed.getString(i);
                int[] date=parse(day.old[0]+"-"+mmdd);
                if(date[1]<1||date[1]>12||date[2]<1||date[2]>31)throw new JSONException("date");
                dates.add(date);
                today|=Arrays.equals(day.old,date);
                full.append(' ').append(mmdd);
            }
            String names=item.getJSONObject("uk").getString("name")+" "+item.getJSONObject("en").getString("name");
            JSONArray history=item.optJSONArray("history");
            if(history!=null)for(int i=0;i<history.length();i++){
                JSONObject event=history.getJSONObject(i);
                Event e=new Event(this,event,names);
                if(e.target>=0)events.add(e);
                full.append(' ').append(event.getString("date")).append(' ').append(event.getString("uk")).append(' ').append(event.getString("en"));
            }
            search=CalendarIndex.fold(full.toString());
            JSONArray refs=item.getJSONArray("sources");
            for(int i=0;i<refs.length();i++){
                JSONObject ref=refs.getJSONObject(i);
                sources.add(new String[]{ref.getString("title"),ref.getString("url")});
            }
        }
    }

    private void render(){
        int selected=mode.getSelectedItemPosition();
        boolean byDay=selected==0;
        query.setVisibility(byDay?View.GONE:View.VISIBLE);
        query.setHint(selected==2?tr("Пошук за подією, роком або іменем","Search by event, year or name"):
                tr("Пошук у житіях і творах","Search lives and works"));
        String[] terms=byDay?new String[0]:CalendarIndex.fold(query.getText().toString()).split("\\s+");
        results.removeAllViews();
        boolean people=false,history=false;
        if(selected!=2)for(Saint s:saints){
            if(byDay?!s.today:!CalendarIndex.containsAll(s.search,terms))continue;
            if(byDay&&!people)ui.heading(results,tr("Дні пам’яті","Commemorations"));
            people=true;
            results.addView(ui.link(0,s.name,s.years,()->profile(s)));
        }
        if(selected!=1)for(Event e:events){
            if(byDay?!e.today:!CalendarIndex.containsAll(e.search,terms))continue;
            if(byDay&&!history)ui.heading(results,tr("Історія Церкви","Church history"));
            history=true;
            results.addView(ui.link(0,e.dateLabel,e.text,()->profile(e.saint)));
        }
        if(!byDay&&!people&&!history)results.addView(ui.metadata(tr("Нічого не знайдено.","No matches."),ui.muted));
    }

    private void link(LinearLayout page,CalendarDialog reader,String text,int j){
        if(j<0){page.addView(ui.metadata(text,ui.muted));return;}
        String civil=ChurchDate.full(CalendarMath.fromJulianDayGregorian(j),day.locale);
        page.addView(ui.link(0,text,tr("Цивільна дата","Civil date")+" · "+civil,()->{
            reader.dismiss();
            dialog.dismiss();
            a.selectDay(j);
        }));
    }
    private void profile(Saint s){
        LinearLayout page=ui.page();
        CalendarDialog reader=new CalendarDialog(a,tr("Житіє","Life of the saint"),ui.scroll(page));
        page.addView(ui.sectionLabel(s.name));
        ui.above(page,ui.metadata(s.years,ui.muted),6);
        ui.above(page,ui.reading(s.life,CalendarUi.READING_SP,ui.ink),12);
        ui.heading(page,tr("Твори та спадщина","Works and legacy"));
        ui.above(page,ui.reading(s.works,CalendarUi.READING_SP,ui.ink),6);
        ui.heading(page,tr("Дні пам’яті","Commemorations"));
        for(int[] date:s.dates)link(page,reader,label(date,day.calendarStyle),target(date,day.calendarStyle));
        boolean first=true;
        for(Event e:events)if(e.saint==s){
            if(first)ui.heading(page,tr("Історія Церкви","Church history"));
            first=false;
            link(page,reader,e.dateLabel,e.target);
            ui.above(page,ui.reading(e.text,CalendarUi.READING_SP,ui.ink),4);
        }
        ui.heading(page,tr("Джерела","Sources"));
        for(String[] ref:s.sources){
            if(ExternalLinks.valid(ref[1]))page.addView(ui.link(0,ref[0],"",()->ExternalLinks.open(a,ref[1])));
            else page.addView(ui.metadata(ref[0],ui.muted));
        }
        reader.show();
    }
}
