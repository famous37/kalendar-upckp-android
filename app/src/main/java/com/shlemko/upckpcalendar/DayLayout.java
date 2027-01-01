package com.shlemko.upckpcalendar;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;

/** Day-page controls. Tomorrow's service is an explicit preview, never a date change. */
final class DayLayout {
    private final MainActivity a;
    private final CalendarUi ui;
    private final DaySections draft;
    private final boolean en;
    private final String[] labels;
    private final LinearLayout rows;
    private final ScrollView scroll;
    private DayLayout(MainActivity activity){
        a=activity;ui=a.ui;draft=read(a);en="en".equals(a.date.locale.getLanguage());
        labels=en?new String[]{"Icons",DailyReadingsUi.menuTitle(en),"Psalter","Fasting","Prayer list and name days","Saints and commemorations"}:
            new String[]{"Ікони",DailyReadingsUi.menuTitle(en),"Псалтир","Піст","Пом’яник та іменини","Святі та пам’яті дня"};
        rows=ui.column();scroll=ui.scroll(ui.page());
    }
    static DaySections read(MainActivity a){
        DaySections layout;
        try{
            layout=DaySections.restore(a.prefs.getString("day_order_v1",null),
                    a.prefs.getStringSet("day_hidden_v1",Collections.emptySet()),
                    a.prefs.getBoolean("show_icons",true),a.prefs.getBoolean("day_evening",false),
                    a.prefs.getInt("day_evening_minutes",1080));
        }catch(ClassCastException invalid){layout=new DaySections();}
        layout.combineDailyLinks();
        return layout;
    }
    static void show(MainActivity a){new DayLayout(a).open();}
    private void open(){
        LinearLayout body=(LinearLayout)scroll.getChildAt(0);
        CalendarDialog dialog=new CalendarDialog(a,en?"Day layout":"Вигляд дня",scroll);
        String[] presets=en?new String[]{"Standard","Compact","With readings"}:
                new String[]{"Звичайний","Стислий","З читаннями"};
        String title=en?"Choose a preset":"Вибрати готовий вигляд";
        body.addView(ui.link(R.drawable.ic_preview,title,android.text.TextUtils.join(" · ",presets),
                ()->CalendarDialog.choose(a,title,presets,-1,which->{draft.preset(which);draft.combineDailyLinks();sections();})));
        ui.heading(body,en?"Sections":"Розділи");
        ui.above(body,ui.metadata(en?"Choose what to display. Tap a number to move a section.":
                "Виберіть, що показувати. Торкніться числа, щоб пересунути розділ.",ui.muted),6);
        ui.above(body,rows,8);sections();
        CalendarToggle hideDiet=ui.toggle(en?"Hide dietary details":"Приховати відомості про їжу",
                en?"Keep fasting dates and periods in the calendar and rubrics.":
                "У календарі й уставі залишаться назви та дати постів.",CalendarPreferences.hideDiet(a));
        ui.above(body,hideDiet,12);
        ui.heading(body,en?"Evening preparation":"Вечірня підготовка");
        CalendarToggle evening=ui.toggle(en?"Tomorrow’s readings":"Читання на завтра",
                en?"At the chosen time, show a link to tomorrow’s readings. Choose With readings to switch the readings automatically. The civil date stays unchanged.":
                "О вибраній годині з’явиться посилання на завтра. У вигляді «З читаннями» текст на головній сторінці зміниться автоматично. Цивільна дата залишиться.",draft.evening);
        body.addView(evening);
        TextView time=ui.button(timeLabel(),()->{});
        time.setVisibility(draft.evening?View.VISIBLE:View.GONE);
        time.setOnClickListener(v->CalendarDialog.time(a,draft.minutes,value->{draft.minutes=value;time.setText(timeLabel());}));
        evening.setOnCheckedChangeListener((btn,value)->{
            draft.evening=value;time.setVisibility(value?View.VISIBLE:View.GONE);
        });
        ui.above(body,time,4);
        dialog.action(en?"Save":"Зберегти",()->{
            a.prefs.edit().putString("day_order_v1",android.text.TextUtils.join(",",draft.order))
                    .putStringSet("day_hidden_v1",new HashSet<>(draft.hidden))
                    .putBoolean("show_icons",draft.visible("icons"))
                    .putBoolean("hide_diet",hideDiet.isChecked())
                    .putBoolean("day_evening",draft.evening)
                    .putInt("day_evening_minutes",draft.minutes).apply();
            dialog.dismiss();a.refreshSettings();CalendarWidget.refreshAll(a);
        });
        dialog.secondaryAction(en?"Cancel":"Скасувати",dialog::dismiss);
        dialog.show();
    }
    private String timeLabel(){
        return (en?"From ":"Від ")+String.format(Locale.ROOT,"%02d:%02d",draft.minutes/60,draft.minutes%60);
    }
    private String label(String key){return labels[DaySections.KEYS.indexOf(key)];}
    private void sections(){
        int offset=scroll.getScrollY();
        rows.removeAllViews();
        // Keep legacy slots in backups and preserve the inline-reading preset.
        java.util.List<String> movable=new java.util.ArrayList<>(draft.order);
        movable.remove("service");movable.remove("personal");movable.remove("fasting");
        String[] choices=new String[movable.size()];
        for(int i=0;i<choices.length;i++)choices[i]=(i+1)+" · "+label(movable.get(i));
        for(int i=0;i<choices.length;i++){
            int position=i;
            String key=movable.get(i),title=label(key);
            LinearLayout row=ui.row();
            TextView move=ui.button(String.valueOf(i+1),()->CalendarDialog.choose(a,
                    (en?"Move · ":"Пересунути · ")+title,choices,position,target->{
                        movable.remove(key);movable.add(target,key);
                        int n=0;
                        for(int slot=0;slot<draft.order.size();slot++)
                            if(movable.contains(draft.order.get(slot)))draft.order.set(slot,movable.get(n++));
                        sections();
                    }));
            move.setContentDescription((en?"Move section · ":"Пересунути розділ · ")+choices[i]);
            row.addView(move,ui.box(48,48));
            CalendarToggle toggle=ui.toggle(title,"",draft.visible(key));
            toggle.setOnCheckedChangeListener((button,enabled)->draft.visible(key,enabled));
            LinearLayout.LayoutParams params=ui.flex();params.setMarginStart(ui.dp(8));
            row.addView(toggle,params);
            ui.above(rows,row,4);ui.rule(rows);
        }
        scroll.post(()->scroll.scrollTo(0,offset));
    }
    // The liturgical preset puts the service first. Build the day sheet only when visible.
    static LinearLayout sheet(MainActivity a,ChurchDate date){
        boolean en="en".equals(date.locale.getLanguage());
        CalendarUi ui=a.ui;
        LinearLayout block=ui.column();
        ui.above(block,ui.sectionLabel(ChurchDate.full(date.civil,date.locale)),8);
        ServicePlan plan=ServicePlan.daily(a,date);
        for(ServicePlan.Part part:plan.select(ServicePlan.PRIEST,0)){
            if(part.type>1)continue;
            ui.above(block,ui.sectionLabel(part.title),10);
            for(String row:part.rows){
                String shown=ReaderDisplay.withoutProvenance(row,en);
                if(shown.isEmpty())continue;
                TextView line=ui.reading(shown,CalendarUi.READING_SP,ui.ink);
                ScriptureReader.bind(a,line,row,en);
                ui.above(block,line,5);
            }
        }
        return block;
    }
    static void evening(MainActivity a,LinearLayout page,ChurchDate date,DaySections layout){
        if(!layout.evening||!CalendarMath.supported(date.jdn+1)||date.jdn!=ChurchDate.today())return;
        ChurchDate next=new ChurchDate(date.jdn+1,date.calendarStyle,date.locale);
        boolean en="en".equals(date.locale.getLanguage());
        LinearLayout link=a.ui.link(R.drawable.ic_article,en?"Tomorrow’s readings":"Читання на завтра",
                ChurchDate.full(next.civil,next.locale),()->DailyReadingsUi.show(a,next));
        link.setVisibility(View.GONE);
        LinearLayout inline=layout.inline()?a.ui.column():null;
        // Bind to the virtualised header. No background timer, alarm or notification.
        link.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            private final Runnable update=new Runnable(){
                int showing=-1;
                @Override public void run(){
                    Calendar now=Calendar.getInstance();
                    int minutes=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
                    boolean offer=layout.offer(date.jdn,ChurchDate.today(),minutes);
                    link.setVisibility(offer?View.VISIBLE:View.GONE);
                    ChurchDate target=offer?next:date;
                    if(inline!=null&&showing!=target.jdn){
                        showing=target.jdn;inline.removeAllViews();
                        if(offer)for(String title:CommemorationUi.titles(next,next.record(a.data)))
                            a.ui.above(inline,a.ui.body(title,a.ui.accent),6);
                        inline.addView(sheet(a,target));
                    }
                    link.postDelayed(this,60000L-now.get(Calendar.SECOND)*1000L-now.get(Calendar.MILLISECOND)+50L);
                }
            };
            public void onViewAttachedToWindow(View v){v.removeCallbacks(update);update.run();}
            public void onViewDetachedFromWindow(View v){v.removeCallbacks(update);}
        });
        page.addView(link);
        if(inline!=null)page.addView(inline);
    }
}
