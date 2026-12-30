package com.shlemko.upckpcalendar;

import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

final class ServicePage {
    static void show(MainActivity a,ChurchDate date){
        CalendarUi ui=a.ui;
        boolean en=date.locale.getLanguage().equals("en");
        LinearLayout body=ui.page();
        CalendarDialog panel=new CalendarDialog(a,en?"Service preparation":"До богослужіння",ui.scroll(body));
        body.addView(ui.sectionLabel(date.weekday()+" · "+ChurchDate.full(date.civil,date.locale)));
        for(String title:CommemorationUi.titles(date,date.record(a.data)))ui.above(body,ui.body(title,ui.ink),6);
        String why=en?"Why this order?":"Чому саме так?";
        int parish=a.prefs.getInt("parish_date",0);
        int key=RubricGuide.key(date.old);
        String name=en?"Parish feast":"Храмове свято";
        String current=parish==0?(en?"Not set":"Не вибрано"):
                ChurchDate.format(new int[]{2000,parish/100,parish%100},date.locale);
        body.addView(ui.link(R.drawable.ic_book,why,"",()->CalendarDialog.message(a,why,
                android.text.TextUtils.join("\n\n",RubricGuide.explain(date.jdn,date.calendarStyle,en,parish)))));
        body.addView(ui.link(0,name,current+(en?" · Church date":" · церковна дата"),
                ()->CalendarDialog.choose(a,name,new String[]{
                        (en?"Use the church date · ":"Вибрати церковну дату · ")+ChurchDate.format(date.old,date.locale),
                        en?"Clear date":"Скасувати вибір"},parish==key?0:parish==0?1:-1,choice->{
                    a.prefs.edit().putInt("parish_date",choice==0?key:0).apply();
                    panel.dismiss();show(a,date);
                })));
        body.addView(ui.link(R.drawable.ic_book,en?"Readings and rubrics":"Читання та устав","",()->LiturgicalDetails.show(a,date)));
        body.addView(ui.link(R.drawable.ic_book,en?"Psalter":"Псалтир",en?"20 kathismas":"20 кафизм",()->PsalterReader.show(a,date)));
        bookLink(a,body,date,en);
        ui.heading(body,en?"Service reader":"Читання за службами");
        String[] labels=ServicePlan.roles(en);
        String[] descriptions=en?new String[]{"Rubrics and special orders","Readings and kathismas","Tones and chants"}:
                new String[]{"Устав і особливості служби","Читання й кафизми","Гласи та піснеспіви"};
        for(int i=0;i<labels.length;i++){
            int role=i;
            body.addView(ui.link(0,labels[i],descriptions[i],()->OfficeReader.show(a,date,role)));
        }
        List<ServiceTexts.Section> sections=ServiceTexts.forDay(date.jdn,date.calendarStyle,en);
        if(!sections.isEmpty()){
            ui.heading(body,en?"For the reader and choir":"Для читця й хору");
            for(ServiceTexts.Section section:sections){
                body.addView(ui.link(0,section.title,"",()->read(a,date,section)));
                ui.rule(body);
            }
            ui.above(body,ui.metadata(en?
                "Reading translations of the Slavonic texts. For combined feasts and transfers, follow the order appointed in your parish.":
                "Переклади зі слов’янських богослужбових книг для читання. У разі збігу свят і перенесення служб звірте порядок із приписом своєї парафії.",ui.muted),14);
        }else ui.above(body,ui.metadata(en?"No verified hymn selection for this day and style.":
                "Для цього дня й стилю немає звіреної добірки піснеспівів.",ui.muted),10);
        if(CalendarMath.supported(date.jdn+1)){
            ChurchDate next=new ChurchDate(date.jdn+1,date.calendarStyle,date.locale);
            panel.action((en?"Next day · ":"Наступний день · ")+ChurchDate.format(next.civil,next.locale),
                    ()->{panel.dismiss();show(a,next);});
        }
        panel.show();
    }
    private static void read(MainActivity a,ChurchDate d,ServiceTexts.Section s){
        LinearLayout text=a.ui.page();
        text.setKeepScreenOn(true);
        text.addView(a.ui.metadata(d.weekday()+" · "+ChurchDate.full(d.civil,d.locale),a.ui.muted));
        for(String line:s.rows){
            TextView t=a.ui.reading(line,CalendarUi.READING_SP,a.ui.ink);
            t.setTextIsSelectable(true);
            a.ui.above(text,t,12);
        }
        CalendarDialog.read(a,s.title,a.ui.scroll(text));
    }
    static void bookLink(MainActivity a,LinearLayout parent,ChurchDate date,boolean en){
        parent.addView(a.ui.link(R.drawable.ic_book,en?"Octoechos":"Октоїх",
                en?"Eight tones · offline":"Вісім гласів · офлайн",()->OctoechosReader.show(a,date)));
        parent.addView(a.ui.link(R.drawable.ic_book,ServiceBooks.title(en),"",()->{
            LinearLayout body=a.ui.page();
            body.addView(a.ui.metadata(ServiceBooks.note(en),a.ui.muted));
            for(ServiceBooks.Book book:ServiceBooks.list(date.jdn,date.calendarStyle,en)){
                a.ui.above(body,a.ui.link(0,book.name,android.net.Uri.parse(book.url).getHost(),
                        ()->ExternalLinks.open(a,book.url)),6);
            }
            CalendarDialog.read(a,ServiceBooks.title(en),a.ui.scroll(body));
        }));
    }
    private ServicePage(){}
}
