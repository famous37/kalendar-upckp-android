package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static com.shlemko.upckpcalendar.PersonalEntry.*;

/** Private to this install. Never included in the public calendar's share, PDF or widget data. */
final class PersonalCalendar {
    private static final String[] STYLES={"julian","revised","gregorian"};
    private static final String[] TYPES={NAME_DAY,HEALTH,REPOSE};
    private final MainActivity a;
    private final CalendarUi ui;
    private final boolean en;
    private final List<PersonalEntry> entries;
    private String snapshot;
    private CalendarDialog panel;
    private LinearLayout body;
    private ScrollView scroll;

    private PersonalCalendar(MainActivity a,List<PersonalEntry> entries){
        this.a=a; this.ui=a.ui; this.entries=entries;
        snapshot=prefs(a).getString("entries_v1","[]");
        en="en".equals(a.date.locale.getLanguage());
    }
    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("calendar_personal",Context.MODE_PRIVATE);
    }
    private static List<PersonalEntry> read(Context c){
        List<PersonalEntry> list=new ArrayList<>();
        try{
            JSONArray data=new JSONArray(prefs(c).getString("entries_v1","[]"));
            if(data.length()>LIMIT)return null;
            HashSet<String> ids=new HashSet<>();
            for(int i=0;i<data.length();i++){
                JSONObject o=data.getJSONObject(i);
                int style=java.util.Arrays.asList(STYLES).indexOf(o.getString("style"));
                if(style<0||!ids.add(o.getString("id")))return null;
                list.add(new PersonalEntry(o.getString("id"),o.getString("type"),o.getString("name"),
                        o.getString("saint"),o.getInt("jdn"),CalendarStyle.of(style)));
            }
            return list;
        }catch(JSONException|RuntimeException invalid){return null;}
    }
    private boolean write(PersonalEntry old,PersonalEntry replacement){
        List<PersonalEntry> copy=new ArrayList<>(entries);
        if(old==null)copy.add(replacement);
        else if(replacement==null)copy.remove(old);
        else copy.set(copy.indexOf(old),replacement);
        if(copy.size()>LIMIT){
            Toast.makeText(a,en?"The list already contains 500 names.":"У списку вже є 500 імен.",Toast.LENGTH_LONG).show();
            return false;
        }
        try{
            JSONArray data=new JSONArray();
            for(PersonalEntry e:copy)data.put(new JSONObject().put("id",e.id).put("type",e.type)
                .put("name",e.name).put("saint",e.saint).put("jdn",e.jdn).put("style",STYLES[e.style.ordinal()]));
            if(!snapshot.equals(prefs(a).getString("entries_v1","[]"))){
                Toast.makeText(a,en?"The list changed. Please reopen it.":"Список змінився. Відкрийте його знову.",Toast.LENGTH_LONG).show();
                return false;
            }
            String raw=data.toString();
            prefs(a).edit().putString("entries_v1",raw).apply();
            snapshot=raw;
        }catch(JSONException|RuntimeException error){
            Toast.makeText(a,en?"Could not save the list.":"Не вдалося зберегти список.",Toast.LENGTH_LONG).show();
            return false;
        }
        entries.clear();entries.addAll(copy);
        if(panel!=null)render();
        a.refreshSettings();
        return true;
    }
    private static PersonalCalendar load(MainActivity a){
        List<PersonalEntry> entries=read(a);
        if(entries!=null)return new PersonalCalendar(a,entries);
        boolean en="en".equals(a.date.locale.getLanguage());
        CalendarDialog.message(a,en?"Prayer list":"Пом’яник",en?"The list could not be read. Your data was left intact.":
                "Не вдалося прочитати список. Дані залишено без змін.");
        return null;
    }
    static void show(MainActivity a){
        PersonalCalendar p=load(a);
        if(p!=null)p.open();
    }
    static void addSaint(MainActivity a,ChurchDate date,String saint){
        PersonalCalendar p=load(a);
        if(p!=null)p.edit(null,NAME_DAY,date,saint);
    }
    static List<String> onDay(Context context,ChurchDate date){
        List<PersonalEntry> entries=read(context);
        if(entries==null||entries.isEmpty())return Collections.emptyList();
        boolean en="en".equals(date.locale.getLanguage());
        List<String> rows=new ArrayList<>();
        for(PersonalEntry entry:entries){
            int kind=entry.event(date.jdn);
            if(kind!=0)rows.add(eventLabel(kind,en)+" · "+entry.name);
        }
        return new ArrayList<>(new java.util.LinkedHashSet<>(rows));
    }
    private static String eventLabel(int kind,boolean en){
        switch(kind){
            case 1:return en?"Name day":"Іменини";
            case 3:return en?"3rd day":"3-й день";
            case 9:return en?"9th day":"9-й день";
            case 40:return en?"40th day":"40-й день";
            default:return en?"Anniversary of repose":"Роковини упокоєння";
        }
    }
    private String category(String type){
        if(type.equals(NAME_DAY))return en?"Name days and commemorations":"Іменини та дні пам’яті";
        return type.equals(HEALTH)?(en?"For health":"За здоров’я"):(en?"For repose":"За упокій");
    }
    private void display(CalendarDialog d){
        d.dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.show();
    }
    private void open(){
        body=ui.page();scroll=ui.scroll(body);
        panel=new CalendarDialog(a,en?"Prayer list and name days":"Пом’яник та іменини",scroll,CalendarDialog.canPinControls(a.getResources().getConfiguration()));
        panel.action(en?"Add a name":"Додати ім’я",()->CalendarDialog.choose(a,en?"Add to":"Додати до списку",
                new String[]{category(NAME_DAY),category(HEALTH),category(REPOSE)},-1,
                i->edit(null,TYPES[i],a.date,"")));
        render();display(panel);
    }
    private void render(){
        int offset=scroll.getScrollY();
        body.removeAllViews();
        CalendarUi.dayHeader(a,body,a.date);
        ui.above(body,ui.metadata(en?"Saved only on this device. Names are not included when sharing a calendar day.":
            "Імена зберігаються лише на цьому пристрої. Коли ви ділитеся днем календаря, імена не поширюються.",ui.muted),8);
        if(entries.isEmpty()){
            ui.above(body,ui.body(en?"Save names for prayer for the living or the departed. Choose a saint’s day to remember a name day.":
                "Тут можна записати імена для молитви за здоров’я та за упокій. Щоб пам’ятати про іменини, виберіть день пам’яті святого.",ui.ink),16);
            return;
        }
        int anchor=a.date.jdn;
        boolean printable=false;
        for(String type:TYPES){
            boolean first=true;
            List<PersonalEntry> group=new ArrayList<>();
            for(PersonalEntry item:entries)if(item.type.equals(type))group.add(item);
            if(type.equals(NAME_DAY))group.sort(java.util.Comparator.comparingInt(item->{
                int date=item.nextAnnual(anchor);
                return date==0?Integer.MAX_VALUE:date;
            }));
            for(PersonalEntry e:group){
                if(first){ui.heading(body,category(type));first=false;}
                if(!type.equals(NAME_DAY))printable=true;
                String detail=e.saint;
                if(type.equals(NAME_DAY))detail+=" · "+a.getResources().getStringArray(R.array.calendar_styles)[e.style.ordinal()]
                        +" · "+ChurchDate.format(e.style.date(e.jdn),a.date.locale);
                if(type.equals(REPOSE)&&e.jdn!=0)detail=(en?"Date of repose":"Дата упокоєння")+" · "+civil(e.jdn);
                int kind=e.event(anchor);
                int next=kind!=0?anchor:e.nextAnnual(anchor);
                if(next!=0)detail+=(detail.isEmpty()?"":"\n")+eventLabel(e.event(next),en)+" · "+civil(next);
                body.addView(ui.link(0,e.name,detail,()->edit(e,e.type,a.date,e.saint)));
                ui.rule(body);
            }
        }
        if(printable)ui.above(body,ui.button(en?"Print prayer slips · PDF":"Друк записок · PDF",
                ()->PrayerSlips.print(a,entries,en)),16);
        scroll.post(()->scroll.scrollTo(0,offset));
    }
    private String civil(int j){return ChurchDate.full(CalendarMath.fromJulianDayGregorian(j),a.date.locale);}
    private EditText field(LinearLayout form,String label,String initial,int max){
        EditText edit=ui.field();
        edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        edit.setContentDescription(label);edit.setText(initial);
        edit.setSaveEnabled(false);
        ui.above(form,ui.body(label,ui.muted),12);
        ui.above(form,edit,4);
        return edit;
    }
    private void link(LinearLayout form,CalendarDialog dialog,PersonalEntry e,int day){
        if(!CalendarMath.supported(day))return;
        form.addView(ui.link(R.drawable.ic_date_jump,eventLabel(e.event(day),en),civil(day),()->{
            dialog.dismiss();
            if(panel!=null)panel.dismiss();
            a.selectDay(day);
        }));
    }
    private void edit(PersonalEntry old,String type,ChurchDate date,String description){
        boolean named=type.equals(NAME_DAY),repose=type.equals(REPOSE);
        LinearLayout form=ui.page();
        CalendarDialog sheet=new CalendarDialog(a,category(type),ui.scroll(form),CalendarDialog.canPinControls(a.getResources().getConfiguration()));
        EditText name=field(form,en?"Name":"Ім’я",old==null?"":old.name,NAME_LIMIT);
        if(!named)ui.above(form,ui.metadata(en?"Enter the name as it should appear on a prayer slip.":
                "Запишіть ім’я в родовому відмінку, як для церковної записки.",ui.muted),6);
        EditText saint=named?field(form,en?"Saint or commemoration":"Святий або день пам’яті",description,SAINT_LIMIT):null;
        int anchor=old!=null?old.jdn:named?date.jdn:0;
        EditText when=named||repose?field(form,named?(en?"Civil date of the name day":"Цивільна дата іменин"):
                (en?"Date of repose (optional)":"Дата упокоєння (за бажанням)"),iso(anchor),10):null;
        if(when!=null){
            when.setHint(en?"YYYY-MM-DD":"РРРР-ММ-ДД");
            when.setSelectAllOnFocus(true);
            ui.above(form,ui.metadata(en?"Use the civil date in YYYY-MM-DD format. In common years 29 February falls on 28 February.":
                    "Цивільну дату подайте у форматі РРРР-ММ-ДД. У невисокосні роки день пам’яті з 29 лютого припадає на 28 лютого.",ui.muted),6);
        }
        CalendarStyle style=old!=null?old.style:date.calendarStyle;
        String label=en?"Repeat annually in":"Щороку за вибраним стилем";
        Spinner selector=named?ui.selector(a.getResources().getStringArray(R.array.calendar_styles),style.ordinal(),label):null;
        if(named){
            ui.above(form,ui.body(label,ui.muted),10);ui.above(form,selector,6);
            ui.above(form,ui.button(en?"Choose a saint for this date":"Вибрати святого на цю дату",()->{
                int j=parseDate(when,false);
                if(j<=0)return;
                ChurchDate chosen=new ChurchDate(j,CalendarStyle.of(selector.getSelectedItemPosition()),date.locale);
                List<String> saints=chosen.record(a.data).saints;
                if(saints.isEmpty()){
                    Toast.makeText(a,en?"No saints listed for this date.":"На цю дату немає переліку святих.",Toast.LENGTH_LONG).show();
                }else CalendarDialog.choose(a,en?"Saints of the day":"Святі дня",saints.toArray(new String[0]),-1,
                        i->saint.setText(saints.get(i)));
            }),8);
        }else if(repose)ui.above(form,ui.metadata(en?"The day of repose counts as the first day.":
                "День упокоєння рахуємо за перший день.",ui.muted),8);
        if(old!=null){
            if(old.jdn>0){
                ui.heading(form,en?"Saved dates":"Збережені дати");
                if(repose)for(int day:new int[]{3,9,40})link(form,sheet,old,old.jdn+day-1);
                link(form,sheet,old,old.nextAnnual(a.date.jdn));
            }
            ui.above(form,ui.button(en?"Remove entry":"Вилучити запис",()->confirm(old,sheet)),18);
        }
        sheet.action(en?"Save":"Зберегти",()->{
            String who=name.getText().toString().trim();
            if(who.isEmpty()){name.setError(en?"Enter a name.":"Введіть ім’я.");name.requestFocus();return;}
            if(named&&saint.getText().toString().trim().isEmpty()){
                saint.setError(en?"Choose a saint or enter a name.":"Оберіть святого або впишіть його ім’я.");
                saint.requestFocus();return;
            }
            int j=when==null?0:parseDate(when,repose);
            if(j<0)return;
            if(repose&&j>ChurchDate.today()){
                when.setError(en?"Please choose today or an earlier date.":"Виберіть сьогоднішню або ранішу дату.");
                when.requestFocus();return;
            }
            PersonalEntry entry=new PersonalEntry(old==null?UUID.randomUUID().toString():old.id,type,who,
                    named?saint.getText().toString():"",j,named?CalendarStyle.of(selector.getSelectedItemPosition()):CalendarStyle.GREGORIAN);
            if(write(old,entry)){
                sheet.dismiss();
                if(panel==null)open();
            }
        });
        display(sheet);
    }
    private int parseDate(EditText field,boolean optional){
        String value=field.getText().toString().trim();
        if(optional&&value.isEmpty())return 0;
        try{return parse(value);}
        catch(IllegalArgumentException e){
            field.setError(en?"Enter a valid date, e.g. 2026-12-30.":"Введіть правильну дату, наприклад 2026-12-30.");
            field.requestFocus();return -1;
        }
    }
    private void confirm(PersonalEntry e,CalendarDialog editor){
        LinearLayout box=ui.page();
        box.addView(ui.body(e.name+" · "+category(e.type),ui.ink));
        CalendarDialog check=new CalendarDialog(a,en?"Remove this entry?":"Вилучити цей запис?",ui.scroll(box),true);
        check.action(en?"Remove":"Вилучити",()->{if(write(e,null)){check.dismiss();editor.dismiss();}});
        check.secondaryAction(en?"Cancel":"Скасувати",check::dismiss);
        display(check);
    }
}
