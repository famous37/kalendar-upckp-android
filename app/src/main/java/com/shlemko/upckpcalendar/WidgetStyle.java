package com.shlemko.upckpcalendar;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import android.widget.Spinner;

/** Launcher instance preferences stay on the device. */
final class WidgetStyle {
    static final int[] PERCENT={0,90,100,110,125,150};
    final int theme,scale;
    WidgetStyle(int theme,int scale){
        this.theme=theme>=1&&theme<=3?theme:0;
        this.scale=scale>=1&&scale<PERCENT.length?scale:0;
    }
    float multiplier(float inherited){return scale==0?inherited:PERCENT[scale]/100f;}
    int palette(int inherited){return theme==0?inherited:theme;}
    boolean dark(Context c){return theme==0?UiTheme.isDark(c):theme!=1;}
    int background(Context c,boolean dark){
        return palette(CalendarPreferences.prefs(c).getInt("theme",0))==3?R.drawable.widget_background_black:
            dark?R.drawable.widget_background:R.drawable.widget_background_light;
    }
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget_panels",0);}
    private static String key(int id){return "style_"+id;}
    static WidgetStyle load(Context c,int id){
        try{return decode(prefs(c).getInt(key(id),0));}catch(ClassCastException e){return decode(0);}
    }
    int encode(){return theme*10+scale;}
    static WidgetStyle decode(int value){
        if(value<0||value>35||value%10>=PERCENT.length)return new WidgetStyle(0,0);
        return new WidgetStyle(value/10,value%10);
    }
    static void remove(Context c,int id){prefs(c).edit().remove(key(id)).apply();}
    static void restore(Context c,int[] oldIds,int[] newIds){
        SharedPreferences.Editor edit=prefs(c).edit();
        int count=Math.min(oldIds.length,newIds.length);
        for(int i=0;i<count;i++)edit.remove(key(oldIds[i]));
        for(int i=0;i<count;i++)edit.putInt(key(newIds[i]),load(c,oldIds[i]).encode());
        edit.apply();
    }
    static void show(MainActivity a){
        boolean en="en".equals(a.date.locale.getLanguage());
        AppWidgetManager manager=AppWidgetManager.getInstance(a);
        LinearLayout page=a.ui.page();
        CalendarDialog sheet=new CalendarDialog(a,en?"Home screen widgets":"Віджети головного екрана",a.ui.scroll(page));
        Class<?>[] types={CalendarWidget.class,CompactCalendarWidget.class,LargeCalendarWidget.class,
                PaschaWidget.class,FastingWidget.class,UpcomingWidget.class,GospelWidget.class,IconWidget.class,
                MonthWidget.class,PatristicWidget.class};
        String[] labels={en?"Day":"День",en?"Compact day":"Стислий день",en?"Large day":"Великий день",
                a.getString(R.string.next_pascha),a.getString(R.string.next_fasting),a.getString(R.string.next_upcoming),
                a.getString(R.string.next_gospel),a.getString(R.string.next_icon),a.getString(R.string.widget_month_name),
                a.getString(R.string.widget_thought_name)};
        for(int i=0;i<types.length;i++){
            ComponentName provider=new ComponentName(a,types[i]);
            int[] ids=manager.getAppWidgetIds(provider);
            for(int id:ids){
                android.os.Bundle bounds=manager.getAppWidgetOptions(id);
                int w=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
                int h=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
                String name=labels[i]+(ids.length>1?" · № "+id:"");
                String hint=w>0&&h>0?w+" × "+h+" dp":"";
                page.addView(a.ui.link(R.drawable.ic_preview,name,hint,()->edit(a,provider,name,id,en)));
            }
        }
        if(page.getChildCount()==0)page.addView(a.ui.body(en?
                "Add a calendar widget to your home screen first. Each widget can have its own theme and text size.":
                "Додайте віджет календаря на головний екран. Для кожного віджета можна вибрати окрему тему й розмір тексту.",a.ui.ink));
        sheet.show();
    }
    private static void edit(MainActivity a,ComponentName provider,String title,int id,boolean en){
        WidgetStyle current=load(a,id);
        LinearLayout page=a.ui.page();
        CalendarDialog sheet=new CalendarDialog(a,title,a.ui.scroll(page));
        String inherit=en?"As in the app":"Як у застосунку";
        String[] themes=a.getResources().getStringArray(R.array.themes);
        themes[0]=inherit;
        String[] sizes=new String[PERCENT.length];sizes[0]=inherit;
        for(int i=1;i<sizes.length;i++)sizes[i]=PERCENT[i]+"%";
        String colours=a.getString(R.string.theme),font=en?"Text size":"Розмір тексту";
        Spinner theme=a.ui.selector(themes,current.theme,colours),size=a.ui.selector(sizes,current.scale,font);
        a.ui.heading(page,colours);page.addView(theme);
        a.ui.heading(page,font);page.addView(size);
        a.ui.above(page,a.ui.metadata(en?"Text may shrink to fit the widget.":
                "Якщо місця замало, текст автоматично зменшиться.",a.ui.muted),10);
        sheet.action(en?"Save":"Зберегти",()->{
            AppWidgetManager manager=AppWidgetManager.getInstance(a);
            if(CalendarWidget.ownsWidget(manager.getAppWidgetIds(provider),id)){
                WidgetStyle chosen=new WidgetStyle(theme.getSelectedItemPosition(),size.getSelectedItemPosition());
                if(chosen.encode()==0)remove(a,id);
                else prefs(a).edit().putInt(key(id),chosen.encode()).apply();
                CalendarWidget.refreshAll(a.getApplicationContext());
            }
            sheet.dismiss();
        });
        sheet.secondaryAction(en?"Cancel":"Скасувати",sheet::dismiss);
        sheet.show();
    }
}
