package com.shlemko.upckpcalendar;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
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
        page.addView(ui.link(R.drawable.ic_sun,a.getString(R.string.theme),themes[mode],()->CalendarDialog.choose(a,a.getString(R.string.theme),themes,mode,which->{
                a.prefs.edit().putInt("theme",which).apply();CalendarWidget.refreshAll(a);a.recreate();
            })));
        group(page,R.string.dates);
        String[] styles=a.getResources().getStringArray(R.array.calendar_styles);
        int style=CalendarPreferences.style(a).ordinal();
        page.addView(ui.link(R.drawable.ic_month,a.getString(R.string.calendar_style),styles[style],()->CalendarDialog.choose(a,a.getString(R.string.calendar_style),styles,style,which->{
                a.prefs.edit().putInt("calendar_style",which).apply();CalendarWidget.refreshAll(a);a.recreate();
            })));
        toggle(page,R.string.church_first,0,"church_first",true);
        page.addView(ui.link(R.drawable.ic_calculator,a.getString(R.string.feast_calculator),"",()->FeastCalculator.show(a,a.date.civil[0])));
        page.addView(ui.link(R.drawable.ic_compare,CalendarComparison.title(a),"",()->CalendarComparison.show(a,a.date.civil[0])));
        group(page,R.string.readability);
        page.addView(ui.link(R.drawable.ic_text_size,a.getString(R.string.font_size),sizes[size],()->CalendarDialog.choose(a,a.getString(R.string.font_size),sizes,size,which->{
                a.setFontSize(SP[which]);
            })));
        group(page,R.string.colors);toggle(page,R.string.seasonal,0,"seasonal",false);
        group(page,R.string.artwork);toggle(page,R.string.feast_icons,0,"show_icons",true);
        toggle(page,R.string.ornaments,0,"decor",true);
        group(page,R.string.notifications);
        boolean reminder=a.prefs.getBoolean("daily_reminder",false)&&DailyReminder.allowed(a);
        switchRow(page,R.string.daily_reminder,0,reminder,()->a.setReminder(!reminder));
        if(reminder) {
            int minutes=a.prefs.getInt("reminder_minutes",480);
            page.addView(ui.link(R.drawable.ic_bell,a.getString(R.string.reminder_time),String.format(MainActivity.UK,"%02d:%02d",minutes/60,minutes%60),()->
                CalendarDialog.time(a,minutes,value->{
                    a.prefs.edit().putInt("reminder_minutes",value).apply();DailyReminder.schedule(a);a.refreshSettings();
                })));
        }
        group(page,R.string.language);
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        String[] languages={en?"System default":"За мовою системи","Українська","English"};
        String selectedLanguage=a.prefs.getString("language","system");
        int lang="uk".equals(selectedLanguage)?1:"en".equals(selectedLanguage)?2:0;
        page.addView(ui.link(R.drawable.ic_settings,a.getString(R.string.language),languages[lang],()->CalendarDialog.choose(a,a.getString(R.string.language),languages,lang,which->{
                if(which==0)a.prefs.edit().remove("language").apply();
                else a.prefs.edit().putString("language",which==1?"uk":"en").apply();
                CalendarWidget.refreshAll(a);a.recreate();
            })));

        group(page,R.string.updates);
        page.addView(ui.link(R.drawable.ic_update,a.getString(R.string.updates),BuildConfig.VERSION_NAME,()->UpdateSettings.show(a)));
        ui.rule(page);
        page.addView(ui.link(R.drawable.ic_info,a.getString(R.string.about),"",a::about));
        return ui.scroll(page);
    }
    private void group(LinearLayout page,int title) {
        if(page.getChildCount()>0) ui.rule(page);
        TextView label=ui.sectionLabel(a.getString(title));
        if(android.os.Build.VERSION.SDK_INT>=28)label.setAccessibilityHeading(true);
        ui.above(page,label,page.getChildCount()==0?1:12);
    }
    private void toggle(LinearLayout page,int title,int hint,String key,boolean defaultValue) {
        boolean value=a.prefs.getBoolean(key,defaultValue);
        switchRow(page,title,hint,value,()->{
            a.prefs.edit().putBoolean(key,!value).apply();CalendarWidget.refreshAll(a);a.refreshSettings();
        });
    }
    private void switchRow(LinearLayout page,int title,int hint,boolean checked,Runnable change) {
        LinearLayout row=ui.row();ui.rowMetrics(row);
        LinearLayout words=ui.column();
        words.addView(ui.text(a.getString(title),CONTROL_SP,ui.ink));
        if(hint!=0)ui.above(words,ui.text(a.getString(hint),BODY_SP,ui.muted),2);
        ui.pad(words,0,0,8,0);row.addView(words,ui.flex());
        Switch control=new Switch(a);ui.styleSwitch(control);control.setChecked(checked);
        control.setMinHeight(ui.dp(48));control.setMinWidth(ui.dp(48));
        control.setContentDescription(a.getString(title)+(hint==0?"":". "+a.getString(hint)));
        control.setOnClickListener(v->change.run());
        words.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        row.addView(control);
        row.setBackground(ui.pressed(0,RADIUS_SM,0));
        row.setOnClickListener(v->control.performClick());
        row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        page.addView(row);
    }
    View about() {
        LinearLayout page=ui.page();
        LinearLayout header=ui.row();ui.pad(header,14,14,14,14);
        ui.card(header);
        header.addView(ui.image(R.drawable.launcher_selected,0),ui.box(56,56));
        LinearLayout identity=ui.column();ui.pad(identity,12,0,0,0);
        TextView name=ui.text(a.getString(R.string.app_name),SECTION_SP,ui.ink);
        name.setTypeface(CalendarUi.MEDIUM);identity.addView(name);
        ui.above(identity,ui.text(a.getString(R.string.about_version,BuildConfig.VERSION_NAME),SMALL_SP,ui.muted),2);
        header.addView(identity,ui.flex());page.addView(header);
        aboutText(page,R.string.about_summary,12);
        aboutSection(page,R.string.about_content_heading,R.string.about_features);
        aboutSection(page,R.string.about_calendar_heading,R.string.about_traditions);
        aboutSection(page,R.string.about_dedication_heading,R.string.dedication);
        ui.above(page,ui.text(a.getString(R.string.developer_credit),BODY_SP,ui.muted),12);
        ui.above(page,ui.sectionLabel(a.getString(R.string.about_sources_heading)),16);
        ui.rule(page);
        page.addView(ui.link(R.drawable.ic_book,a.getString(R.string.licenses),"",this::credits));
        page.addView(ui.link(R.drawable.ic_info,a.getString(R.string.about_privacy),"",()->ExternalLinks.open(a,ExternalLinks.PRIVACY)));
        return ui.scroll(page);
    }
    private void aboutSection(LinearLayout page,int title,int value){
        ui.heading(page,a.getString(title));aboutText(page,value,3);
    }
    private void aboutText(LinearLayout page,int resource,int spacing){
        TextView body=ui.text(a.getString(resource),CONTROL_SP,ui.ink);
        body.setLineSpacing(ui.dp(2),1.10f);body.setTextIsSelectable(true);
        ui.above(page,body,spacing);
    }
    private void credits() {
        LinearLayout body=ui.page();ui.pad(body,18,8,18,14);
        TextView introduction=ui.text(a.getString(R.string.adaptations),CONTROL_SP,ui.ink);
        introduction.setLineSpacing(ui.dp(2),1.10f);body.addView(introduction);ui.rule(body);
        java.util.ArrayList<Artwork.Work> works=new java.util.ArrayList<>(Artwork.catalogue(a));
        java.text.Collator order=java.text.Collator.getInstance(CalendarPreferences.language(a));
        works.sort((left,right)->order.compare(Artwork.title(left),Artwork.title(right)));
        for(Artwork.Work work:works)
            body.addView(ui.link(R.drawable.ic_info,Artwork.title(work),Artwork.credit(work),()->IconViewer.showDetails(a,work)));
        ui.rule(body);
        body.addView(ui.link(0,a.getString(R.string.font_credit),"SIL Open Font License 1.1",()->CalendarDialog.message(a,a.getString(R.string.font_credit),Artwork.assetText(a,"fonts/LICENSE.txt"))));
        body.addView(ui.link(0,a.getString(R.string.liturgical_source),"parafia.org.ua",()->ExternalLinks.open(a,"https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/sluzhebnyk/navchalni-vidomosti/")));
        CalendarDialog.read(a,a.getString(R.string.licenses),ui.scroll(body));
    }
    static void pascha(MainActivity a,int year) { FeastCalculator.show(a,year); }
}
