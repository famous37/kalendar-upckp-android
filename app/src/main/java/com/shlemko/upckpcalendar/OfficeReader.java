package com.shlemko.upckpcalendar;

import android.content.SharedPreferences;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

/** One bounded reading position per role. The cursor belongs to a day, style, office and language. */
final class OfficeReader {
    private final MainActivity activity;
    private final CalendarUi ui;
    private final ChurchDate date;
    private final boolean en;
    private final int role;
    private final String[] offices;
    private final ServicePlan plan;
    private final LinearLayout page;
    private final ScrollView scroll;
    private final CalendarDialog dialog;
    private final SharedPreferences prefs;
    private final String key,context;
    private int office,zoom,generation;
    private boolean restoring;
    private static final int RANGE=10000;
    private static final float[] SIZE={1,1.18f,1.4f,1.65f};

    static void show(MainActivity a,ChurchDate date,int role){
        if(role>=0&&role<=2)new OfficeReader(a,date,role).open();
    }
    private OfficeReader(MainActivity a,ChurchDate d,int role){
        activity=a;ui=a.ui;date=d;this.role=role;
        en="en".equals(date.locale.getLanguage());offices=ServicePlan.offices(en);
        prefs=a.getSharedPreferences("office_reader",0);key="cursor"+role;
        context=d.jdn+"/"+d.calendarStyle.ordinal()+"/"+en;
        plan=ServicePlan.forDay(a,d);
        page=ui.page();scroll=ui.scroll(page);
        dialog=new CalendarDialog(a,ServicePlan.roles(en)[role],scroll);
    }
    private int bounded(String field,int limit){
        try{int value=prefs.getInt(field,0);return value>=0&&value<limit?value:0;}
        catch(ClassCastException invalid){return 0;}
    }
    private int position(){
        int height=page.getHeight()+scroll.getPaddingTop()+scroll.getPaddingBottom()-scroll.getHeight();
        return height>0?Math.round(RANGE*Math.min(1f,Math.max(0f,scroll.getScrollY()/(float)height))):0;
    }
    private void remember(){
        if(restoring)return;
        prefs.edit().putString(key,context).putInt(key+"_office",office).putInt(key+"_top",position()).putInt("size",zoom).apply();
    }
    private void open(){
        int top=0;
        try{if(context.equals(prefs.getString(key,""))){office=bounded(key+"_office",offices.length);top=bounded(key+"_top",RANGE+1);}}
        catch(ClassCastException ignored){}
        zoom=bounded("size",SIZE.length);
        scroll.setKeepScreenOn(true);
        dialog.action(en?"Select service":"Вибрати службу",()->CalendarDialog.choose(activity,
                en?"Service":"Богослужіння",offices,office,selected->{
                    if(office!=selected){office=selected;render(0);}
                }));
        dialog.secondaryAction(en?"Text size":"Розмір тексту",()->CalendarDialog.choose(activity,
                en?"Text size":"Розмір тексту",new String[]{"100%","118%","140%","165%"},zoom,selected->{
                    int progress=position();zoom=selected;render(progress);
                }));
        dialog.dialog.setOnDismissListener(d->{remember();scroll.setKeepScreenOn(false);});
        dialog.show();
        render(top);
    }
    private void render(int progress){
        restoring=true;
        int update=++generation;
        page.removeAllViews();
        page.addView(ui.sectionLabel(date.weekday()+" · "+ChurchDate.full(date.civil,date.locale)));
        ui.heading(page,offices[office]);
        for(String title:CommemorationUi.titles(date,date.record(activity.data)))ui.above(page,ui.body(title,ui.ink),4);
        String[] order=en?new String[]{"Rubrics first","Readings first","Chants first"}:
                new String[]{"Спершу устав","Спершу читання","Спершу піснеспіви"};
        ui.above(page,ui.metadata(order[role]+(en?". Check combinations and transfers with your parish.":
                ". Поєднання та перенесення служб звіряйте з приписами парафії."),ui.muted),10);
        List<ServicePlan.Part> parts=plan.select(role,office);
        boolean specific=false;
        for(ServicePlan.Part p:parts)if(office==0||p.office==office||(office==5&&p.type==0))specific=true;
        if(!specific){
            String message=parts.isEmpty()?(en?"This edition has no separate selection for the chosen service.":
                "У цьому виданні немає окремої добірки для вибраної служби."):(en?
                "No separate selection for this service. See the daily material below.":
                "Окремої добірки для цієї служби немає. Нижче подано матеріяли дня.");
            ui.above(page,ui.metadata(message,ui.muted),10);
            if(office!=0)page.addView(ui.link(R.drawable.ic_book,en?"Show whole day":"Показати весь день","",()->{
                office=0;render(0);
            }));
        }
        java.util.Map<TextView,String> variants=new java.util.LinkedHashMap<>();
        boolean accents=!en&&bounded("stress",2)==1;
        CalendarToggle switcher=en?null:ui.toggle("Наголоси для читання","Воскресні тропарі та кондаки",accents);
        int controlsAt=page.getChildCount();
        View[] headings=new View[parts.size()];
        String[] titles=new String[parts.size()];
        String jump=en?"Go to section":"Перейти до розділу";
        Runnable contents=()->CalendarDialog.choose(activity,jump,titles,-1,i->{
            View target=headings[i];
            scroll.post(()->{
                if(update!=generation||!dialog.dialog.isShowing()||target==null)return;
                scroll.scrollTo(0,Math.max(0,target.getTop()-ui.dp(8)));
                target.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                remember();
            });
        });
        if(parts.size()>1)page.addView(ui.link(R.drawable.ic_book,jump,"",contents));
        for(int i=0;i<parts.size();i++){
            ServicePlan.Part part=parts.get(i);
            titles[i]=(i+1)+". "+part.title;
            ui.heading(page,part.title);
            headings[i]=page.getChildAt(page.getChildCount()-1);
            for(String row:part.rows){
                String marked=en?row:HymnAccents.display(row);
                TextView t=ui.reading(accents?marked:row,CalendarUi.READING_SP*SIZE[zoom],ui.ink);
                if(!marked.equals(row))variants.put(t,row);
                t.setTextIsSelectable(true);
                if(part.type<=1)ScriptureReader.bind(activity,t,row,en);
                ui.above(page,t,8);
            }
        }
        if(switcher!=null&&!variants.isEmpty()){
            page.addView(switcher,controlsAt);
            switcher.setOnCheckedChangeListener((button,checked)->{
                prefs.edit().putInt("stress",checked?1:0).apply();
                for(java.util.Map.Entry<TextView,String> row:variants.entrySet()){
                    String value=row.getValue();
                    row.getKey().setText(checked?HymnAccents.display(value):value);
                }
            });
        }
        if(parts.size()>1)page.addView(ui.link(R.drawable.ic_book,en?"Service contents":"Зміст служби","",contents));
        page.addView(ui.link(R.drawable.ic_book,en?"Readings and rubrics":"Читання та устав","",()->LiturgicalDetails.show(activity,date)));
        page.addView(ui.link(R.drawable.ic_book,en?"Psalter":"Псалтир","",()->PsalterReader.show(activity,date)));
        ServicePage.bookLink(activity,page,date,en);
        page.postOnAnimation(()->page.post(()->{
            if(generation!=update||!dialog.dialog.isShowing())return;
            int span=page.getHeight()+scroll.getPaddingTop()+scroll.getPaddingBottom()-scroll.getHeight();
            scroll.scrollTo(0,Math.round(Math.max(0,span)*(progress/(float)RANGE)));
            restoring=false;
        }));
    }
}
