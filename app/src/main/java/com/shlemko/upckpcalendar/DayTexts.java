package com.shlemko.upckpcalendar;

import android.app.AlertDialog;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;

final class DayTexts {
    final MainActivity a;
    final CalendarUi ui;
    DayTexts(MainActivity a){this.a=a;ui=a.ui;}
    static String join(JSONArray rows,String key,String separator){
        ArrayList<String> lines=new ArrayList<>();
        for(int i=0;rows!=null&&i<rows.length();i++)lines.add(key==null?rows.optString(i):rows.optJSONObject(i).optString(key));
        return android.text.TextUtils.join(separator,lines);
    }
    void text(LinearLayout page,String value,boolean small){
        if(value.isEmpty())return;
        TextView v=small?ui.text(value,14,ui.muted):ui.serif(value,a.fontSize(),ui.ink);
        v.setTextIsSelectable(true);v.setLineSpacing(ui.dp(2),1.04f);ui.above(page,v,6);
    }
    void dialog(String title,String body,String source) {
        LinearLayout box=ui.page();text(box,body,false);text(box,source,true);
        new AlertDialog.Builder(a).setTitle(title).setView(ui.scroll(box)).setPositiveButton(R.string.close,null).show();
    }
    void add(LinearLayout page,JSONObject d) {
        JSONObject plan=a.edition.readings(a.date.jdn), archive=plan.optJSONObject("archive");
        ui.heading(page,a.getString(R.string.readings));
        if(archive!=null){
            JSONArray p=archive.optJSONArray("pages");
            text(page,"Календар УПЦ КП 2018 · с. "+p.optInt(0)+(p.optInt(0)==p.optInt(1)?"":"–"+p.optInt(1)),true);
            text(page,archive.optString("text"),false);
        }
        if(plan.optBoolean("unverifiedStyle"))text(page,a.getString(R.string.unverified_readings),true);
        JSONObject ref=d.optJSONObject("reference2027");
        if(ref!=null)page.addView(ui.link(R.drawable.ic_book,a.english()?"2027 reference calendar":"Календар-зразок 2027","PDF · "+ref.optInt("page"),()->dialog(a.english()?"2027 reference calendar":"Календар-зразок 2027",ref.optString("text"),"PDF · "+ref.optInt("page"))));
        JSONArray selected=plan.optJSONArray("selected");
        if(selected!=null&&selected.length()>0){
            text(page,a.english()?"Selected feast readings · 2027 reference PDF":"Вибрані читання свят · календар-зразок 2027",true);
            for(int i=0;i<selected.length();i++){
                JSONObject item=selected.optJSONObject(i);
                text(page,item.optString("title")+" · "+item.optString("ref")+" (PDF "+item.optInt("page")+")",false);
            }
        }
        JSONArray readings=plan.optJSONArray("rows");
        if(readings.length()>0)text(page,(a.english()?"Slavonic lectionary":"Слов’янський лекціонарій"),true);
        for(int i=0;i<readings.length();i++){
            JSONObject r=readings.optJSONObject(i);
            String tag=r.optString("occasion"),num=r.optString("numberLabel");
            page.addView(ui.link(R.drawable.ic_book,r.optString("ref"),r.optString("service")+(tag.isEmpty()?"":" · "+tag)+(num.isEmpty()?"":" · "+num),()->{
                String verses=a.edition.passage(r);
                dialog(r.optString("ref"),verses.isEmpty()?(a.english()?"Scripture reference only.":"Для цього зачала подано біблійне посилання."):verses,verses.isEmpty()?"":(a.english()?"World English Bible":"П. Куліш та І. Пулюй · історичний правопис"));
            }));
        }
        JSONArray hymns=d.optJSONArray("hymns");
        if(hymns.length()>0)ui.heading(page,(a.english()?"Troparia and Kontakia":"Тропарі й кондаки"));
        for(int i=0;i<hymns.length();i++){
            JSONObject set=hymns.optJSONObject(i),h=set.optJSONObject("hymn");
            page.addView(ui.link(R.drawable.ic_book,set.optString("event"),(a.english()?"Troparion and Kontakion":"Тропар і кондак"),()->dialog(set.optString("event"),
                (a.english()?"Troparion · tone ":"Тропар · глас ")+h.optInt("troparionTone")+"\n"+h.optString("troparion")+"\n\n"+(a.english()?"Kontakion · tone ":"Кондак · глас ")+h.optInt("kontakionTone")+"\n"+h.optString("kontakion"),(a.english()?"Editorial English translation of the Ukrainian text":"Редакційний український переклад"))));
        }
        JSONArray lives=d.optJSONArray("lives");
        if(lives.length()>0)ui.heading(page,(a.english()?"Lives of the Saints":"Житія святих"));
        for(int i=0;i<lives.length();i++){
            JSONObject l=lives.optJSONObject(i);
            page.addView(ui.link(R.drawable.ic_book,l.optString("title"),l.optString("years"),()->dialog(l.optString("title"),l.optString("body"),l.optString("credit"))));
        }
        String names=join(d.optJSONArray("names"),null,", ");
        if(!names.isEmpty()){ui.heading(page,(a.english()?"Name days":"Іменини"));text(page,names,false);}
        JSONObject q=d.optJSONObject("quote");
        if(q!=null){ui.heading(page,(a.english()?"Quote of the day":"Цитата дня"));text(page,q.optString("text"),false);text(page,q.optString("by")+" · "+q.optString("translation","Переклад П. Куліша та І. Пулюя"),true);}
    }
}
