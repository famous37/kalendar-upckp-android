package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.app.Fragment;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** User-initiated export independent of the application's existing daily alarm. */
@SuppressWarnings("deprecation")
public final class ReminderExport extends Fragment {
    private static final String TAG="calendar-reminder-destination";
    private static final int REQUEST=753;
    private static final int[] LEADS={0,1,3,7};
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    public ReminderExport(){}
    static void show(MainActivity a){new Form(a).show();}

    private static final class Form {
        final MainActivity a;
        final CalendarUi ui;
        final CalendarDialog dialog;
        final boolean en;
        final CalendarStyle style;
        final Locale locale;
        final EditText year;
        final TextView time,save;
        final Spinner lead;
        final CalendarToggle great,fasts,bookmarks,personal;
        int minutes;

        Form(MainActivity a){
            this.a=a;ui=a.ui;style=a.date.calendarStyle;locale=a.date.locale;en=locale.getLanguage().equals("en");
            LinearLayout body=ui.page();
            String title=(en?"Selected reminders":"Вибрані нагадування")+" · "+
                    a.getResources().getStringArray(R.array.calendar_styles)[style.ordinal()];
            dialog=new CalendarDialog(a,title,ui.scroll(body));
            String civil=en?"Civil year":"Цивільний рік";
            ui.heading(body,civil);
            year=ui.field();year.setInputType(InputType.TYPE_CLASS_NUMBER);
            year.setTypeface(ui.controlFont());
            year.setContentDescription(civil);
            year.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
            year.setText(String.valueOf(a.date.civil[0]));year.setSelectAllOnFocus(true);body.addView(year);
            BackupOptions last=BackupPreferences.read(a);
            minutes=last.alertTime;
            time=ui.button("",()->CalendarDialog.time(a,minutes,m->{minutes=m;refreshTime();}));
            refreshTime();ui.above(body,time,8);
            String when=en?"When to notify":"Коли нагадувати";
            ui.heading(body,when);
            lead=ui.selector(en?new String[]{"Same day","One day before","Three days before","One week before"}:
                    new String[]{"Того ж дня","Напередодні","За три дні","За тиждень"},BackupOptions.LEADS.indexOf(last.lead),when);
            body.addView(lead);
            great=ui.toggle(en?"Great feasts":"Великі свята","",(last.mask&1)!=0);
            fasts=ui.toggle(en?"Start of multi-day fasts":"Початок багатоденних постів","",(last.mask&2)!=0);
            bookmarks=ui.toggle(en?"Saved dates":"Дати з вибраного","",false);
            personal=ui.toggle(en?"Name days and commemorations without names":"Іменини та дні пам’яті без імен",
                    en?"A synced calendar may store these dates in the cloud.":"Синхронізований календар може зберігати ці дати у хмарі.",false);
            for(CalendarToggle t:new CalendarToggle[]{great,fasts,bookmarks,personal}){body.addView(t);ui.rule(body);}
            if((last.mask&12)!=0){
                String saved=(last.mask&4)!=0?(en?"Saved dates":"Вибране"):"";
                if((last.mask&8)!=0)saved+=(saved.isEmpty()?"":" · ")+(en?"Name days and commemorations":"Іменини та дні пам’яті");
                ui.above(body,ui.metadata((en?"Select again for this file · ":"Виберіть знову для цього файлу · ")+saved,ui.muted),8);
            }
            ui.above(body,ui.metadata(en?"Import the file into your calendar once. Check your notifications after import. Some calendars ignore imported alarms.":
                    "Імпортуйте файл один раз у свій календар. Перевірте сповіщення після імпорту. Деякі календарі ігнорують нагадування з файлу.",ui.muted),10);
            save=dialog.action(en?"Save reminders · ICS":"Зберегти нагадування · ICS",this::prepare);
        }
        void show(){dialog.show();}
        void refreshTime(){time.setText(String.format(Locale.ROOT,(en?"Local time":"Місцевий час")+" · %02d:%02d",minutes/60,minutes%60));}
        void note(String text){Toast.makeText(a,text,Toast.LENGTH_LONG).show();}
        int mask(){return (great.isChecked()?1:0)|(fasts.isChecked()?2:0)|(bookmarks.isChecked()?4:0)|(personal.isChecked()?8:0);}
        void prepare(){
            int y;
            try{y=Integer.parseInt(year.getText().toString());}
            catch(NumberFormatException e){y=0;}
            if(y<1||y>9999){year.setError(en?"Enter a year from 1 to 9999.":"Введіть рік від 1 до 9999.");return;}
            int selected=mask();
            if(selected==0){note(en?"Choose at least one category.":"Виберіть принаймні одну категорію.");return;}
            int targetYear=y,wallTime=minutes,leadIndex=lead.getSelectedItemPosition();
            if(leadIndex<0||leadIndex>=LEADS.length)return;
            final String entered=year.getText().toString();
            Set<String> keys=bookmarks.isChecked()?new HashSet<>(a.favorites()):new HashSet<>();
            save.setEnabled(false);save.setText(en?"Preparing reminders…":"Готуємо нагадування…");
            Context app=a.getApplicationContext();
            IO.execute(()->{
                Bundle result=null;
                try{result=collect(app,a.data,targetYear,style,locale,wallTime,LEADS[leadIndex],selected,keys);}
                catch(Exception ignored){}
                Bundle export=result;
                MAIN.post(()->{
                    if(a.isFinishing()||a.isDestroyed()||!dialog.dialog.isShowing())return;
                    save.setText(en?"Save reminders · ICS":"Зберегти нагадування · ICS");save.setEnabled(true);
                    if(selected!=mask()||minutes!=wallTime||leadIndex!=lead.getSelectedItemPosition()||
                       !year.getText().toString().equals(entered)){
                        note(en?"Options changed. Save again.":"Ви змінили параметри. Збережіть ще раз.");return;
                    }
                    if(export==null){note(en?"Check selected dates and entries.":"Перевірте вибрані дати й записи.");return;}
                    if(export.isEmpty()){note(en?"No events in the selected categories.":"Для вибраних категорій немає подій.");return;}
                    if(a.getFragmentManager().findFragmentByTag(TAG)!=null)return;
                    ReminderExport picker=new ReminderExport();
                    picker.setArguments(export);
                    try{
                        a.getFragmentManager().beginTransaction().add(picker,TAG).commitNow();
                        String filename="reminders-"+targetYear+"-"+CalendarIcs.style(style)+(en?"-en.ics":"-uk.ics");
                        picker.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                            .setType("text/calendar").putExtra(Intent.EXTRA_TITLE,filename),REQUEST);
                    }catch(RuntimeException ex){picker.detachPicker();note(en?"No file picker available.":"Не вдалося відкрити вибір файлу.");}
                });
            });
        }
    }

    private static void mark(boolean[] days,int first,int j){
        int i=j-first;
        if(i>=0&&i<days.length)days[i]=true;
    }
    private static void markPersonal(Context app,int first,boolean[] days)throws Exception{
        String raw=app.getSharedPreferences("calendar_personal",Context.MODE_PRIVATE).getString("entries_v1","[]");
        if(raw==null||raw.length()>2097152)throw new IOException();
        JSONArray list=new JSONArray(raw);
        if(list.length()>PersonalEntry.LIMIT)throw new IOException();
        for(int i=0;i<list.length();i++){
            JSONObject row=list.getJSONObject(i);
            CalendarStyle saved;
            switch(row.getString("style")){
                case "julian":saved=CalendarStyle.JULIAN;break;
                case "revised":saved=CalendarStyle.REVISED_JULIAN;break;
                case "gregorian":saved=CalendarStyle.GREGORIAN;break;
                default:throw new IOException();
            }
            PersonalEntry entry=new PersonalEntry(row.getString("id"),row.getString("type"),row.getString("name"),
                    row.getString("saint"),row.getInt("jdn"),saved);
            if(entry.jdn==0)continue;
            if(PersonalEntry.REPOSE.equals(entry.type)){
                for(int n:new int[]{3,9,40})mark(days,first,entry.jdn+n-1);
            }
            int from=first;
            while(from<first+days.length){
                int next=entry.nextAnnual(from);
                if(next<from||next>=first+days.length)break;
                mark(days,first,next);from=next+1;
            }
        }
    }
    private static Bundle collect(Context app,CalendarData data,int year,CalendarStyle style,Locale locale,
                                  int minutes,int lead,int mask,Set<String> keys)throws Exception{
        int first=Math.max(CalendarMath.MIN_SUPPORTED,CalendarMath.gregorianToJdn(year,1,1));
        int last=Math.min(CalendarMath.MAX_SUPPORTED,CalendarMath.gregorianToJdn(year,12,31));
        String[] labels=new String[last-first+1];
        boolean[] bookmarked=new boolean[labels.length],priv=new boolean[labels.length];
        boolean en=locale.getLanguage().equals("en");
        ChurchDate anchor=new ChurchDate(first,style,locale);
        for(String key:keys)for(int j:ChurchDate.favoritesInCivilYear(key,anchor))mark(bookmarked,first,j);
        if((mask&8)!=0)markPersonal(app,first,priv);
        int count=0;
        String previous=((mask&2)!=0&&CalendarMath.supported(first-1))?new ChurchDate(first-1,style,locale).fasting():"";
        for(int i=0;i<labels.length;i++){
            int j=first+i;
            ChurchDate date=new ChurchDate(j,style,locale);
            String feast="",fast="";
            if((mask&1)!=0&&DayAppearance.great(date)){
                feast=String.join(" · ",CommemorationUi.titles(date,date.record(data)));
                if(feast.isEmpty())feast=en?"Great feast":"Велике свято";
            }
            if((mask&2)!=0){
                String current=date.fasting();
                if(j>CalendarMath.MIN_SUPPORTED)fast=ReminderIcs.fastStart(current,previous,en);
                previous=current;
            }
            labels[i]=ReminderIcs.label(feast,fast,bookmarked[i],priv[i],en);
            if(!labels[i].isEmpty()){
                if(!CalendarMath.supported(j-lead))throw new IOException();
                count++;
            }
        }
        Bundle output=new Bundle();
        if(count>0){
            // Carry only public titles and anonymous day flags across the system picker.
            output.putStringArray("labels",labels);output.putBooleanArray("privateDays",priv);
            output.putInt("mask",mask);output.putInt("first",first);output.putInt("minutes",minutes);output.putInt("lead",lead);
            output.putInt("style",style.ordinal());output.putBoolean("en",en);output.putInt("count",count);
        }
        return output;
    }
    private void detachPicker(){
        if(isAdded())getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
    }
    @Override public void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if(request!=REQUEST)return;
        Activity a=getActivity();
        Bundle data=getArguments();
        detachPicker();
        if(a==null||data==null||result!=Activity.RESULT_OK||intent==null||intent.getData()==null)return;
        Context app=a.getApplicationContext();
        Uri target=intent.getData();
        boolean en=data.getBoolean("en");
        IO.execute(()->{
            boolean saved=false;
            try{
                if(!"content".equals(target.getScheme()))throw new IOException();
                String text=ReminderIcs.build(data.getInt("first"),data.getStringArray("labels"),
                    data.getBooleanArray("privateDays"),CalendarStyle.of(data.getInt("style")),
                    data.getInt("minutes"),data.getInt("lead"),System.currentTimeMillis());
                try(OutputStream stream=app.getContentResolver().openOutputStream(target,"wt")){
                    if(stream==null)throw new IOException();
                    stream.write(text.getBytes(StandardCharsets.UTF_8));stream.flush();
                }
                android.content.SharedPreferences.Editor edit=CalendarPreferences.prefs(app).edit();
                BackupPreferences.saveAlerts(edit,data.getInt("minutes"),data.getInt("lead"),data.getInt("mask",3));
                edit.apply();
                saved=true;
            }catch(IOException|RuntimeException ignored){}
            String message=saved?(en?"Reminders in the file · ":"Нагадувань у файлі · ")+data.getInt("count"):
                    (en?"Could not save reminders.":"Не вдалося зберегти нагадування.");
            MAIN.post(()->Toast.makeText(app,message,Toast.LENGTH_LONG).show());
        });
    }
}
