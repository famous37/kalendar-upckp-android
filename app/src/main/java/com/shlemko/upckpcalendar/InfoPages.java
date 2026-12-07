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
        String[] styles=a.getResources().getStringArray(R.array.calendar_styles);
        int style=CalendarPreferences.style(a).ordinal();
        page.addView(ui.link(R.drawable.ic_month,a.getString(R.string.calendar_style),styles[style],()->new AlertDialog.Builder(a)
            .setTitle(R.string.calendar_style).setSingleChoiceItems(styles,style,(dialog,which)->{
                a.prefs.edit().putInt("calendar_style",which).apply();dialog.dismiss();CalendarWidget.refreshAll(a);a.recreate();
            }).setNegativeButton(R.string.cancel,null).show()));
        toggle(page,R.string.church_first,0,"church_first",true);
        page.addView(ui.link(R.drawable.ic_calculator,a.getString(R.string.feast_calculator),"",()->FeastCalculator.show(a,a.date.civil[0])));
        page.addView(ui.link(R.drawable.ic_calculator,CalendarComparison.title(a),"",()->CalendarComparison.show(a,a.date.civil[0])));
        page.addView(ui.link(R.drawable.ic_book,CalendarArticle.title(a),"",()->CalendarArticle.show(a)));
        group(page,R.string.readability);
        page.addView(ui.link(R.drawable.ic_text_size,a.getString(R.string.font_size),sizes[size],()->new AlertDialog.Builder(a)
            .setTitle(R.string.font_size).setSingleChoiceItems(sizes,size,(dialog,which)->{
                a.prefs.edit().putInt("fontSize",SP[which]).apply();dialog.dismiss();a.refreshSettings();
            }).setNegativeButton(R.string.cancel,null).show()));
        group(page,R.string.colors);toggle(page,R.string.seasonal,0,"seasonal",false);
        group(page,R.string.artwork);toggle(page,R.string.feast_icons,0,"show_icons",true);
        toggle(page,R.string.ornaments,0,"decor",true);
        group(page,R.string.notifications);
        boolean reminder=a.prefs.getBoolean("daily_reminder",false)&&DailyReminder.allowed(a);
        switchRow(page,R.string.daily_reminder,0,reminder,()->a.setReminder(!reminder));
        if(reminder) {
            int minutes=a.prefs.getInt("reminder_minutes",480);
            page.addView(ui.link(R.drawable.ic_bell,a.getString(R.string.reminder_time),String.format(MainActivity.UK,"%02d:%02d",minutes/60,minutes%60),()->
                new TimePickerDialog(a,(picker,h,m)->{
                    a.prefs.edit().putInt("reminder_minutes",h*60+m).apply();DailyReminder.schedule(a);a.refreshSettings();
                },minutes/60,minutes%60,true).show()));
        }
        group(page,R.string.language);
        String[] languages={"Українська","English"};
        int lang=CalendarPreferences.language(a).getLanguage().equals("en")?1:0;
        page.addView(ui.link(R.drawable.ic_settings,a.getString(R.string.language),languages[lang],()->new AlertDialog.Builder(a)
            .setTitle(R.string.language).setSingleChoiceItems(languages,lang,(dialog,which)->{
                a.prefs.edit().putString("language",which==0?"uk":"en").apply();dialog.dismiss();CalendarWidget.refreshAll(a);a.recreate();
            }).setNegativeButton(R.string.cancel,null).show()));

        group(page,R.string.updates);
        page.addView(ui.link(R.drawable.ic_update,a.getString(R.string.updates),BuildConfig.VERSION_NAME,()->UpdateSettings.show(a)));
        ui.rule(page);
        page.addView(ui.link(R.drawable.ic_info,a.getString(R.string.about),"",a::about));
        return ui.scroll(page);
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
            a.prefs.edit().putBoolean(key,!value).apply();CalendarWidget.refreshAll(a);a.refreshSettings();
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
        LinearLayout header=ui.column();ui.pad(header,12,12,12,12);header.setGravity(Gravity.CENTER);
        header.setBackground(ui.shape(ui.black?0xff22131a:WINE,14,0));
        header.addView(ui.image(R.drawable.launcher_selected,0),ui.box(68,68));
        TextView name=ui.serif(a.getString(R.string.app_name),23,PAPER);name.setGravity(Gravity.CENTER);ui.above(header,name,7);
        TextView version=ui.text(BuildConfig.VERSION_NAME,14,GOLD);version.setGravity(Gravity.CENTER);ui.above(header,version,3);
        page.addView(header);
        TextView dedication=ui.serif(a.getString(R.string.dedication),a.fontSize(),ui.ink);
        dedication.setTextIsSelectable(true);ui.pad(dedication,0,16,0,12);page.addView(dedication);
        TextView author=ui.text(a.getString(R.string.developer_credit),16,ui.muted);page.addView(author);
        page.addView(ui.link(R.drawable.ic_book,CalendarArticle.title(a),"",()->CalendarArticle.show(a)));
        page.addView(ui.link(0,a.getString(R.string.licenses),"",this::credits));
        page.addView(ui.link(0,ChurchDate.language.getLanguage().equals("en")?"Privacy Policy":"Політика конфіденційності","",()->open("https://famous37.github.io/kalendar-upckp-android/privacy-calendar.html")));
        return ui.scroll(page);
    }
    private void credits() {
        LinearLayout body=ui.page();ui.pad(body,18,8,18,14);
        body.addView(ui.text(a.getString(R.string.adaptations),14,ui.muted));
        for(Artwork.Work work:Artwork.catalogue(a))
            body.addView(ui.link(0,Artwork.title(work),Artwork.credit(work),()->open(work.source)));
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
    static void pascha(MainActivity a,int year) { FeastCalculator.show(a,year); }
}
