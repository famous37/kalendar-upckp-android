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
        LinearLayout root=ui.page(),page;
        String[] themes=a.getResources().getStringArray(R.array.themes),sizes=a.getResources().getStringArray(R.array.font_sizes);
        int mode=CalendarPreferences.theme(a),index=1;
        for(int i=0;i<SP.length;i++)if(a.fontSize()==SP[i])index=i;
        final int size=index;
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        page=section(root,0,R.drawable.ic_month,en?"Calendar and language":"Календар і мова",en);
        String[] styles=a.getResources().getStringArray(R.array.calendar_styles).clone();
        styles[CalendarStyle.GREGORIAN.ordinal()]=en?"Gregorian (Finnish Paschalion)":"Григоріанський (фінська пасхалія)";
        int style=CalendarPreferences.style(a).ordinal();
        page.addView(ui.link(R.drawable.ic_month,a.getString(R.string.calendar_style),styles[style],()->CalendarDialog.choose(a,a.getString(R.string.calendar_style),styles,style,which->{
                a.prefs.edit().putInt("calendar_style",which).apply();CalendarWidget.refreshAll(a);a.recreate();
            })));
        toggle(page,R.drawable.ic_date_jump,R.string.church_first,0,"church_first",true);
        String[] languages={en?"System default":"За мовою системи","Українська","English"};
        String selectedLanguage=a.prefs.getString("language","system");
        int lang="uk".equals(selectedLanguage)?1:"en".equals(selectedLanguage)?2:0;
        page.addView(ui.link(R.drawable.ic_settings,a.getString(R.string.language),languages[lang],()->CalendarDialog.choose(a,a.getString(R.string.language),languages,lang,which->{
                if(which==0)a.prefs.edit().remove("language").apply();
                else a.prefs.edit().putString("language",which==1?"uk":"en").apply();
                CalendarWidget.refreshAll(a);a.recreate();
            })));
        page=section(root,1,R.drawable.ic_preview,en?"Appearance and widgets":"Вигляд і віджети",en);
        page.addView(ui.link(R.drawable.ic_preview,en?"Day layout":"Вигляд дня",
                en?"Sections and evening preparation":"Розділи й вечірня підготовка",()->DayLayout.show(a)));
        page.addView(ui.link(R.drawable.ic_sun,a.getString(R.string.theme),themes[mode],()->CalendarDialog.choose(a,a.getString(R.string.theme),themes,mode,which->{
                a.prefs.edit().putInt("theme",which).apply();CalendarWidget.refreshAll(a);a.recreate();
            })));
        page.addView(ui.link(R.drawable.ic_text_size,a.getString(R.string.font_size),sizes[size],()->CalendarDialog.choose(a,a.getString(R.string.font_size),sizes,size,which->{
                a.setFontSize(SP[which]);
            })));
        toggle(page,R.drawable.ic_leaf,R.string.seasonal,0,"seasonal",false);
        toggle(page,R.drawable.ic_preview,R.string.feast_icons,0,"show_icons",true);
        toggle(page,R.drawable.ic_day_cross,R.string.ornaments,0,"decor",true);
        page.addView(ui.link(R.drawable.ic_preview,en?"Home screen widgets":"Віджети головного екрана",
                en?"Theme and text size for each widget":"Тема й розмір тексту кожного віджета",()->WidgetStyle.show(a)));
        page=section(root,2,R.drawable.ic_bell,en?"Reminders and parish feast":"Нагадування і храмове свято",en);
        boolean reminder=DailyReminder.enabled(a.prefs)&&DailyReminder.allowed(a);
        switchRow(page,R.drawable.ic_bell,R.string.daily_reminder,0,reminder,()->a.setReminder(!reminder));
        if(reminder) {
            int minutes=DailyReminder.minutes(a.prefs);
            page.addView(ui.link(R.drawable.ic_bell,a.getString(R.string.reminder_time),String.format(MainActivity.UK,"%02d:%02d",minutes/60,minutes%60),()->
                CalendarDialog.time(a,minutes,value->{
                    a.prefs.edit().putInt("reminder_minutes",value).apply();DailyReminder.schedule(a);a.refreshSettings();
                })));
        }
        page.addView(ui.link(R.drawable.ic_bell,en?"Selected reminders":"Вибрані нагадування","",()->ReminderExport.show(a)));
        ChurchDate day=a.date;
        int parish=CalendarPreferences.readInt(a.prefs,"parish_date",0),key=RubricGuide.key(day.old);
        String parishName=en?"Parish feast":"Храмове свято";
        String churchLabel=CalendarPreferences.dateLabel(a,day,true);
        String current=parish==0?(en?"Not set":"Не вибрано"):
                ChurchDate.format(new int[]{2000,parish/100,parish%100},day.locale)+" · "+churchLabel;
        page.addView(ui.link(R.drawable.ic_month,parishName,current,()->{
            String option=(en?"Use the selected day":"Вибрати цей день")+"\n"+
                    CalendarPreferences.datePair(a,day,true);
            String clear=en?"Clear date":"Скасувати вибір";
            CalendarDialog.choose(a,parishName,parish==0?new String[]{option}:new String[]{option,clear},
                parish==key?0:-1,choice->{
                    a.prefs.edit().putInt("parish_date",choice==0?key:0).apply();
                    a.refreshSettings();
                });
        }));
        page=section(root,3,R.drawable.ic_calculator,en?"Overviews and dates":"Огляди й обчислення",en);
        page.addView(ui.link(R.drawable.ic_month,en?"Year overview":"Огляд року",en?"Feasts, fasts and ICS":"Свята, пости та ICS",()->YearOverview.show(a)));
        page.addView(ui.link(R.drawable.ic_calculator,a.getString(R.string.feast_calculator),"",()->FeastCalculator.show(a,a.date.civil[0])));
        page.addView(ui.link(R.drawable.ic_compare,CalendarComparison.title(a),"",()->CalendarComparison.show(a,a.date.civil[0])));
        page.addView(ui.link(R.drawable.ic_compare,en?"Compare the selected day":"Порівняти вибраний день",ChurchDate.full(a.date.civil,a.date.locale),()->YearOverview.compare(a)));
        page=section(root,4,R.drawable.ic_book,en?"Saints, icons and printing":"Житія, ікони та друк",en);
        page.addView(ui.link(R.drawable.ic_book,en?"Synaxarion":"Синаксар","",()->SaintLibrary.show(a)));
        page.addView(ui.link(R.drawable.ic_preview,en?"Icon gallery":"Галерея ікон","",()->IconGallery.show(a)));
        page.addView(ui.link(R.drawable.ic_share,en?"Create a card":"Створити листівку",ChurchDate.full(a.date.civil,a.date.locale),()->ShareCard.show(a)));
        page.addView(ui.link(R.drawable.ic_month,en?"Parish bulletin":"Парафіяльний вісник","",()->ParishBulletin.show(a)));
        page.addView(ui.link(R.drawable.ic_print,en?"Printable calendar · PDF":"Календар для друку · PDF","",()->CalendarPrint.show(a,a.date.jdn)));
        page=section(root,5,R.drawable.ic_bookmark,en?"Data and updates":"Дані й оновлення",en);
        page.addView(ui.link(R.drawable.ic_bookmark,en?"Local backup":"Резервна копія",en?"Prayer list, name days and favourites":"Пом’яник, іменини та вибране",()->LocalBackup.show(a)));
        page.addView(ui.link(R.drawable.ic_book,en?"Offline content":"Матеріяли офлайн","",()->OfflinePacks.show(a)));
        page.addView(ui.link(R.drawable.ic_update,a.getString(R.string.updates),BuildConfig.VERSION_NAME,()->UpdateSettings.show(a)));
        ui.rule(page);
        page.addView(ui.link(R.drawable.ic_info,a.getString(R.string.about),"",a::about));
        return ui.scroll(root);
    }
    private LinearLayout section(LinearLayout root,int id,int icon,String label,boolean en){
        if(root.getChildCount()>0)ui.rule(root);
        LinearLayout content=ui.column();
        ui.pad(content,12,0,0,8);
        LinearLayout header=ui.link(icon,label,"",()->{});
        int mask=1<<id;
        Runnable update=()->{
            boolean expanded=(a.settingsGroups&mask)!=0;
            content.setVisibility(expanded?View.VISIBLE:View.GONE);
            header.getChildAt(header.getChildCount()-1).setRotation(expanded?90f:0f);
            header.setContentDescription(label+", "+(expanded?(en?"expanded":"розгорнуто"):(en?"collapsed":"згорнуто")));
        };
        header.setTag("settings_group_"+id);
        if(android.os.Build.VERSION.SDK_INT>=28)header.setAccessibilityHeading(true);
        header.setOnClickListener(v->{a.settingsGroups^=mask;update.run();});
        update.run();
        root.addView(header);
        root.addView(content);
        return content;
    }
    private void toggle(LinearLayout page,int symbol,int title,int hint,String key,boolean defaultValue) {
        boolean value=CalendarPreferences.readBoolean(a.prefs,key,defaultValue);
        switchRow(page,symbol,title,hint,value,()->{
            a.prefs.edit().putBoolean(key,!value).apply();CalendarWidget.refreshAll(a);a.refreshSettings();
        });
    }
    private void switchRow(LinearLayout page,int symbol,int title,int hint,boolean checked,Runnable change) {
        CalendarToggle control=ui.toggle(symbol,a.getString(title),hint==0?"":a.getString(hint),checked);
        control.setOnCheckedChangeListener((button,value)->change.run());
        page.addView(control,ui.box(MATCH,WRAP));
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
        ui.above(page,ui.body(CalendarPreferences.language(a).getLanguage().equals("en")?
                "Lives of the saints · Blahovist, Nasha Parafiia, Orthodox Church in America, Kharkiv Theological Seminary, Kyiv-Pechersk Patericon, Orthodox Encyclopaedia, Athos Guide, Kyiv-Mohyla Academy Museum.\nEnglish edition · Translated from Ukrainian with HPLT and OPUS. Editorial review is ongoing.":
                "Житія святих · «Благовіст», «Наша Парафія», Православна Церква в Америці, Харківська духовна семінарія, Києво-Печерський патерик, «Православна енциклопедія», Athos Guide, Музей Києво-Могилянської академії.\nАнглійське видання · Переклад з української за допомогою HPLT та OPUS. Триває редакційна перевірка.",ui.ink),10);
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        page.addView(ui.link(R.drawable.ic_book,en?"Calendar sources":"Джерела календаря","",()->{
            a.openArticle();a.showArticleSection(4);
        }));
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
