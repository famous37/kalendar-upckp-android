package com.shlemko.upckpcalendar;

import android.widget.LinearLayout;

final class ServicePage {
    static void show(MainActivity a,ChurchDate date){
        CalendarUi ui=a.ui;
        boolean en=date.locale.getLanguage().equals("en");
        LinearLayout body=ui.page();
        CalendarDialog panel=new CalendarDialog(a,en?"Psalter and parish feast":"Псалтир і храмове свято",ui.scroll(body));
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
        body.addView(ui.link(R.drawable.ic_book,en?"Daily readings":"Читання дня","",()->LiturgicalDetails.show(a,date)));
        body.addView(ui.link(R.drawable.ic_book,en?"Psalter":"Псалтир",en?"20 kathismas":"20 кафизм",()->PsalterReader.show(a,date)));
        if(CalendarMath.supported(date.jdn+1)){
            ChurchDate next=new ChurchDate(date.jdn+1,date.calendarStyle,date.locale);
            panel.action((en?"Next day · ":"Наступний день · ")+ChurchDate.format(next.civil,next.locale),
                    ()->{panel.dismiss();show(a,next);});
        }
        panel.show();
    }
    private ServicePage(){}
}
