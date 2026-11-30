package com.shlemko.upckpcalendar;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class InfoPages {
    private static final int[] SP={16,18,20,24,28};
    private final MainActivity a;
    private final CalendarUi ui;
    InfoPages(MainActivity a){this.a=a;ui=a.ui;}
    View settings() {
        LinearLayout page=ui.page();
        String[] themes=a.getResources().getStringArray(R.array.themes),sizes=a.getResources().getStringArray(R.array.font_sizes);
        int mode=Math.max(0,Math.min(3,a.prefs.getInt("theme",0))),index=1;
        for(int i=0;i<SP.length;i++)if(a.fontSize()==SP[i])index=i;
        final int size=index;
        group(page,R.string.appearance);
        page.addView(ui.link(R.drawable.ic_sun,a.getString(R.string.theme),themes[mode],()->new AlertDialog.Builder(a)
            .setTitle(R.string.theme).setSingleChoiceItems(themes,mode,(dialog,which)->{
                a.prefs.edit().putInt("theme",which).apply();dialog.dismiss();CalendarWidget.refreshAll(a);a.recreate();
            }).setNegativeButton(R.string.cancel,null).show()));
        group(page,R.string.dates);
        page.addView(ui.link(R.drawable.ic_month,a.getString(R.string.calendar_style),a.calendarLabel(),a::chooseStyle));
        page.addView(ui.link(R.drawable.ic_month,a.getString(R.string.paschalion),a.getResources().getStringArray(R.array.paschalions)[a.prefs.getString("paschalion","orthodox").equals("western")?1:0],a::choosePascha));
        toggle(page,R.string.church_first,R.string.church_first_hint,"church_first",true);
        group(page,R.string.readability);
        page.addView(ui.link(R.drawable.ic_text_size,a.getString(R.string.font_size),sizes[size],()->new AlertDialog.Builder(a)
            .setTitle(R.string.font_size).setSingleChoiceItems(sizes,size,(dialog,which)->{
                a.prefs.edit().putInt("fontSize",SP[which]).apply();dialog.dismiss();a.refreshSettings();
            }).setNegativeButton(R.string.cancel,null).show()));
        group(page,R.string.colors);toggle(page,R.string.seasonal,R.string.seasonal_hint,"seasonal",false);
        group(page,R.string.artwork);toggle(page,R.string.feast_icons,R.string.feast_icons_hint,"show_icons",true);
        toggle(page,R.string.ornaments,0,"decor",true);
        group(page,R.string.notifications);
        boolean reminder=a.prefs.getBoolean("daily_reminder",false)&&DailyReminder.allowed(a);
        switchRow(page,R.string.daily_reminder,R.string.reminder_hint,reminder,()->a.setReminder(!reminder));
        if(reminder) {
            toggle(page,R.string.reminder_tomorrow,0,"reminder_tomorrow",false);
            page.addView(ui.link(R.drawable.ic_bell,(a.english()?"Reminder content":"Зміст нагадування"),"",this::reminderTypes));
            int minutes=a.prefs.getInt("reminder_minutes",480);
            page.addView(ui.link(R.drawable.ic_bell,a.getString(R.string.reminder_time),String.format(MainActivity.UK,"%02d:%02d",minutes/60,minutes%60),()->
                new TimePickerDialog(a,(picker,h,m)->{
                    a.prefs.edit().putInt("reminder_minutes",h*60+m).apply();DailyReminder.schedule(a);a.refreshSettings();
                },minutes/60,minutes%60,true).show()));
        }
        group(page,R.string.language);
        page.addView(ui.link(0,a.getString(R.string.language),a.english()?"English":"Українська",a::chooseLanguage));
        group(page,R.string.updates);
        toggle(page,R.string.daily_update,R.string.daily_update_hint,"daily_updates",true);
        page.addView(ui.link(0,a.getString(R.string.check_updates),BuildConfig.VERSION_NAME,()->UpdateCheck.manual(a)));
        ui.rule(page);
        page.addView(ui.link(R.drawable.ic_info,a.getString(R.string.about),"",a::about));
        return ui.scroll(page);
    }
    private void reminderTypes() {
        java.util.Set<String> choice=new java.util.HashSet<>(a.prefs.getStringSet("reminder_types",DailyReminder.DEFAULT));
        boolean[] enabled=new boolean[DailyReminder.KEYS.length];
        for(int i=0;i<enabled.length;i++) enabled[i]=choice.contains(DailyReminder.KEYS[i]);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle((a.english()?"Reminder content":"Зміст нагадування"))
            .setMultiChoiceItems((a.english()?new String[]{"Commemoration","Great feasts","Beginning of a fast","Memorial days","Name days","Quote of the day"}:DailyReminder.LABELS),enabled,(d,i,on)->{
                if(on)choice.add(DailyReminder.KEYS[i]);else choice.remove(DailyReminder.KEYS[i]);
                ((AlertDialog)d).getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!choice.isEmpty());
            }).setPositiveButton(R.string.choose,(d,w)->a.prefs.edit().putStringSet("reminder_types",choice).apply())
              .setNegativeButton(R.string.cancel,null).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!choice.isEmpty());
    }
    private void group(LinearLayout page,int title) {
        if(page.getChildCount()>0) ui.rule(page);
        TextView label=ui.serif(a.getString(title),20,ui.accent);
        if(android.os.Build.VERSION.SDK_INT>=28)label.setAccessibilityHeading(true);
        ui.above(page,label,page.getChildCount()==0?1:11);
    }
    private void toggle(LinearLayout page,int title,int hint,String key,boolean defaultValue) {
        boolean value=a.prefs.getBoolean(key,defaultValue);
        switchRow(page,title,hint,value,()->{
            a.prefs.edit().putBoolean(key,!value).apply();CalendarWidget.refreshAll(a);UpdateCheck.schedule(a);a.refreshSettings();
        });
    }
    private void switchRow(LinearLayout page,int title,int hint,boolean checked,Runnable change) {
        LinearLayout row=ui.row();ui.pad(row,0,9,0,9);row.setMinimumHeight(ui.dp(52));
        LinearLayout words=ui.column();
        words.addView(ui.text(a.getString(title),16,ui.ink));
        if(hint!=0)ui.above(words,ui.text(a.getString(hint),14,ui.muted),2);
        row.addView(words,ui.flex());
        Switch control=new Switch(a);control.setChecked(checked);
        control.setMinHeight(ui.dp(48));control.setMinWidth(ui.dp(48));
        control.setContentDescription(a.getString(title));control.setOnClickListener(v->change.run());
        row.addView(control);row.setOnClickListener(v->change.run());page.addView(row);
    }
    View about() {
        LinearLayout page=ui.page();
        LinearLayout header=ui.column();ui.pad(header,16,18,16,18);header.setGravity(Gravity.CENTER);
        header.setBackground(ui.shape(ui.black?0xff22131a:WINE,14,0));
        header.addView(ui.image(R.drawable.ic_cross_book,GOLD),ui.box(38,38));
        TextView name=ui.serif(a.getString(R.string.app_name),25,PAPER);name.setGravity(Gravity.CENTER);ui.above(header,name,9);
        TextView version=ui.text(BuildConfig.VERSION_NAME.replace("-beta."," · Бета "),14,GOLD);version.setGravity(Gravity.CENTER);ui.above(header,version,6);
        page.addView(header);
        TextView dedication=ui.serif(a.getString(R.string.dedication),a.fontSize()+2,ui.ink);
        dedication.setTextIsSelectable(true);ui.pad(dedication,0,16,0,14);page.addView(dedication);
        TextView author=ui.text(a.getString(R.string.developer_credit),16,ui.muted);page.addView(author);
        ui.above(page,ui.link(R.drawable.ic_book,a.getString(R.string.licenses),"",this::credits),12);
        return ui.scroll(page);
    }
    private void credits() {
        LinearLayout body=ui.page();ui.pad(body,18,8,18,14);
        body.addView(ui.text(a.getString(R.string.adaptations),14,ui.muted));
        try {
            org.json.JSONObject src=new org.json.JSONObject(Artwork.assetText(a,"edition/sources.json"));
            java.util.Iterator<String> keys=src.keys();
            while(keys.hasNext()) {
                org.json.JSONArray row=src.getJSONArray(keys.next());
                body.addView(ui.link(0,row.getString(0),"",()->open(row.optString(1))));
            }
        } catch(org.json.JSONException e){android.util.Log.e("CalendarEdition","Source index",e);}
        for(Artwork.Work work:Artwork.catalogue(a))
            body.addView(ui.link(0,work.title,work.credit,()->open(work.source)));
        ui.rule(body);
        body.addView(ui.link(0,a.getString(R.string.font_credit),"SIL Open Font License 1.1",()->new AlertDialog.Builder(a)
            .setTitle(R.string.font_credit).setMessage(Artwork.assetText(a,"fonts/LICENSE.txt")).setPositiveButton(R.string.close,null).show()));
        body.addView(ui.link(0,a.getString(R.string.liturgical_source),"parafia.org.ua",()->open("https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/sluzhebnyk/navchalni-vidomosti/")));
        new AlertDialog.Builder(a).setTitle(R.string.licenses).setView(ui.scroll(body)).setPositiveButton(R.string.close,null).show();
    }
    private void open(String url) {
        Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
        try{a.startActivity(i);}catch(android.content.ActivityNotFoundException noBrowser){
            new AlertDialog.Builder(a).setMessage(url).setPositiveButton(R.string.close,null).show();
        }
    }
    static void pascha(MainActivity a,int year) {
        int start=new ChurchDate(ChurchDate.today()).civil[0];
        int first=Math.min(year,start),last=Math.max(year,start+99);
        String[] years=new String[last-first+1];
        for(int i=0;i<years.length;i++) years[i]=String.valueOf(first+i);
        LinearLayout body=a.ui.page();
        Spinner chooser=new Spinner(a);chooser.setContentDescription((a.english()?"Paschalion year":"Рік пасхалії"));
        chooser.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,years));
        chooser.setSelection(year-first);body.addView(chooser);
        LinearLayout dates=a.ui.column();body.addView(dates);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle((a.english()?"Paschalion":"Пасхалія")).setView(a.ui.scroll(body)).setNegativeButton(R.string.close,null).create();
        chooser.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> parent){}
            public void onItemSelected(AdapterView<?> parent,View v,int i,long id){
                org.json.JSONObject table=a.edition.year(first+i);
                dates.removeAllViews();
                for(String[] row:new String[][]{{"lent","Великий піст"},{"palm","Вербна неділя"},{"pascha","Пасха"},
                    {"ascension","Вознесіння Господнє"},{"pentecost","П’ятидесятниця"},{"apostles","Початок Петрового посту"}}){
                    if(row[0].equals("apostles") && table.optInt("days")==0) continue;
                    ChurchDate d=new ChurchDate(table.optInt(row[0]));
                    dates.addView(a.ui.link(0,row[1],a.formatDate(d.civil)+" · "+a.formatShortDate(a.fixedDate(d.jdn))+" · "+a.calendarLabel(),()->{dialog.dismiss();a.selectDay(d.jdn);}));
                }
                dates.addView(a.ui.text("Тривалість Петрового посту (днів) · "+table.optInt("days"),14,a.ui.muted));
            }
        });
        dialog.show();
    }
}
