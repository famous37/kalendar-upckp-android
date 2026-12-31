package com.shlemko.upckpcalendar;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;

final class PsalterReader {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private PsalterReader(){}
    static void show(MainActivity a,ChurchDate date){
        boolean en="en".equals(date.locale.getLanguage());
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog dialog=new CalendarDialog(a,en?"Psalter":"Псалтир",ui.scroll(body));
        CalendarUi.dayHeader(a,body,date);
        if(date.calendarStyle==CalendarStyle.GREGORIAN)
            ui.above(body,ui.metadata(en?"The Gregorian calendar has no daily reading schedule here. All 20 kathismas are available.":
                    "Для григоріанського календаря немає щоденного розкладу читання. Доступні всі 20 кафизм.",ui.muted),8);
        PsalterCycle.Schedule schedule=PsalterCycle.schedule(date.jdn,date.calendarStyle,en);
        // A scheduled kathisma is already represented by a button. Preserve
        // qualified notes, partial psalms and exceptions in their original wording.
        java.util.Set<String> linked=new java.util.HashSet<>();
        for(PsalterCycle.Reading r:schedule.readings)linked.add(r.office+": "+PsalterCycle.numbers(r.kathismas));
        for(String line:schedule.notes)if(!linked.contains(line))
            ui.above(body,ui.body(line,ui.ink),8);

        // The online reference is optional; listing and reading still use local assets.
        ui.above(body,ui.link(0,en?"Psalter online":"Псалтир онлайн",
            en?"Open in the Bible · Psalm 1":"Відкрити в Біблії · Псалом 1",
            ()->ExternalLinks.open(a,PsalterOnline.url(1,en))),8);
        TextView status=ui.metadata(en?"Loading…":"Завантаження…",ui.muted);
        body.addView(status);
        dialog.show();
        Context context=a.getApplicationContext();
        IO.execute(()->{
            try{
                JSONArray pack=new JSONArray(Artwork.assetText(context,en?"psalter-en.json":"psalter-uk.json"));
                if(pack.length()!=20)throw new IllegalArgumentException();
                String[] ranges=new String[20];
                JSONArray[] psalms=new JSONArray[151];
                int expected=1;
                for(int i=0;i<20;i++){
                    JSONArray group=pack.getJSONArray(i);
                    for(int p=0;p<group.length();p++){
                        JSONArray ps=group.getJSONArray(p);
                        if(expected>150||ps.getInt(0)!=expected||ps.getJSONArray(1).length()==0)throw new IllegalArgumentException();
                        psalms[expected++]=ps;
                    }
                    int start=group.getJSONArray(0).getInt(0),end=group.getJSONArray(group.length()-1).getInt(0);
                    ranges[i]=(start==end?(en?"Psalm ":"Псалом ")+start:(en?"Psalms ":"Псалми ")+start+"–"+end);
                }
                if(expected!=151)throw new IllegalArgumentException();
                a.runOnUiThread(()->{
                    if(a.isDestroyed()||a.isFinishing()||!dialog.dialog.isShowing())return;
                    body.removeView(status);
                    if(!schedule.readings.isEmpty()){
                        ui.heading(body,en?"Kathismas for the day":"Кафизми дня");
                        for(PsalterCycle.Reading reading:schedule.readings){
                            for(int number:reading.kathismas){
                                String title=(en?"Kathisma ":"Кафизма ")+number;
                                body.addView(ui.link(0,reading.office+" · "+title,ranges[number-1],
                                    ()->read(a,pack.optJSONArray(number-1),title,en)));
                            }
                        }
                    }
                    LinearLayout all=ui.column();
                    if(schedule.readings.isEmpty())body.addView(all);
                    else{
                        String label=en?"All psalms and kathismas":"Усі псалми й кафизми";
                        TextView toggle=ui.button(label,()->{});
                        all.setVisibility(android.view.View.GONE);
                        toggle.setOnClickListener(v->{
                            boolean expand=all.getVisibility()!=android.view.View.VISIBLE;
                            all.setVisibility(expand?android.view.View.VISIBLE:android.view.View.GONE);
                            toggle.setText(expand?(en?"Hide list":"Згорнути перелік"):label);
                        });
                        ui.above(body,toggle,12);
                        body.addView(all);
                    }
                    selections(a,all,psalms,en);
                    ui.heading(all,en?"All kathismas":"Усі кафизми");
                    for(int i=0;i<20;i++){
                        final int which=i;
                        String title=(en?"Kathisma ":"Кафизма ")+(i+1);
                        all.addView(ui.link(0,title,ranges[i],()->read(a,pack.optJSONArray(which),title,en)));
                    }
                });
            }catch(Exception bad){
                a.runOnUiThread(()->{if(dialog.dialog.isShowing())status.setText(en?"Psalter unavailable.":"Псалтир недоступний.");});
            }
        });
    }
    private static void selections(MainActivity a,LinearLayout page,JSONArray[] psalms,boolean en){
        CalendarUi ui=a.ui;
        String title=en?"Psalm number · 1–150":"Номер псалма · 1–150";
        android.widget.EditText number=ui.field();
        number.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        number.setSingleLine();
        number.setId(android.view.View.generateViewId());
        TextView label=ui.body(title,ui.ink);
        label.setLabelFor(number.getId());
        ui.above(page,label,12);
        ui.above(page,number,6);
        Runnable open=()->{
            int value=0;
            try{value=Integer.parseInt(number.getText().toString().trim());}catch(NumberFormatException ignored){}
            if(value<1||value>150){
                number.setError(en?"Enter a number from 1 to 150.":"Уведіть число від 1 до 150.");
                number.requestFocus();
                return;
            }
            number.setError(null);
            read(a,new JSONArray().put(psalms[value]),(en?"Psalm ":"Псалом ")+value,en);
        };
        number.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        number.setOnEditorActionListener((v,id,event)->{
            if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_GO)return false;
            open.run();return true;
        });
        ui.above(page,ui.button(en?"Open psalm":"Відкрити псалом",open),6);
        ui.heading(page,en?"Matins and the ordinary Hours":"Утреня та звичайні часи");
        page.addView(ui.metadata(en?"Septuagint numbering. Reference texts only. The Royal and Paschal Hours have a different order.":
                "Нумерація Септуаґінти. Тексти для довідки. Царські та Пасхальні часи мають інший чин.",ui.muted));
        String[] names=PsalterCycle.selectionNames(en);
        for(int i=0;i<names.length;i++){
            int[] ids=PsalterCycle.selection(i);
            String name=names[i];
            page.addView(ui.link(0,name,PsalterCycle.numbers(ids),()->{
                JSONArray selected=new JSONArray();
                for(int id:ids)selected.put(psalms[id]);
                read(a,selected,name,en);
            }));
        }
    }
    private static void addVerses(CalendarUi ui,LinearLayout body,StringBuilder text){
        if(text.length()==0)return;
        TextView block=ui.reading(text.toString(),CalendarUi.READING_SP,ui.ink);
        block.setTextIsSelectable(true);
        ui.above(body,block,8);
        text.setLength(0);
    }
    private static void read(MainActivity a,JSONArray group,String title,boolean en){
        LinearLayout body=a.ui.page();
        body.setKeepScreenOn(true);
        try{
            for(int i=0;i<group.length();i++){
                JSONArray ps=group.getJSONArray(i),rows=ps.getJSONArray(1);
                int numberOfPsalm=ps.getInt(0);
                String psalmTitle=(en?"Psalm ":"Псалом ")+numberOfPsalm;
                a.ui.heading(body,psalmTitle);
                String online=PsalterOnline.url(numberOfPsalm,en);
                if(!online.isEmpty())body.addView(a.ui.link(0,psalmTitle,
                    en?"Open psalm in the Bible online":"Відкрити псалом у Біблії онлайн",
                    ()->ExternalLinks.open(a,online)));
                StringBuilder text=new StringBuilder();
                for(int k=0;k<rows.length();k++){
                    JSONArray row=rows.getJSONArray(k);
                    String number=row.optString(0,"");
                    String line=row.getString(1);
                    if("-1".equals(number)||"0".equals(number)){
                        addVerses(a.ui,body,text);
                        boolean note="-1".equals(number);
                        TextView label=note?a.ui.metadata((en?"Note · ":"Примітка · ")+line,a.ui.muted):a.ui.body(line,a.ui.ink);
                        if(!note)label.setTypeface(label.getTypeface(),android.graphics.Typeface.ITALIC);
                        label.setTextIsSelectable(true);
                        a.ui.above(body,label,8);
                        continue;
                    }
                    if(text.length()>0)text.append('\n');
                    if(!number.isEmpty())text.append(number).append("  ");
                    text.append(line);
                }
                addVerses(a.ui,body,text);
            }
            a.ui.above(body,a.ui.metadata(en?"Updated Brenton English Septuagint":"Біблія в перекладі Патріарха Філарета · УПЦ Київського Патріархату",a.ui.muted),14);
        }catch(Exception bad){
            body.removeAllViews();
            body.addView(a.ui.body(en?"Psalter unavailable.":"Псалтир недоступний.",a.ui.ink));
        }
        CalendarDialog.read(a,title,a.ui.scroll(body));
    }
}
