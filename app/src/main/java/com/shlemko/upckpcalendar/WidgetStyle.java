package com.shlemko.upckpcalendar;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import android.widget.Spinner;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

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
        return palette(CalendarPreferences.theme(c))==3?R.drawable.widget_background_black:
            dark?R.drawable.widget_background:R.drawable.widget_background_light;
    }
    interface SizeFactory { RemoteViews create(int width,int height); }
    /**
     * Android 12+ supplies actual paired DP sizes. Deliver a responsive
     * RemoteViews map so the launcher can select the correct allocation when
     * rotating or folding, without running the provider for every resize.
     * Older/unsupported launchers get their two estimated orientation sizes.
     */
    static void updateSized(Context c,AppWidgetManager manager,int id,int defaultW,int defaultH,SizeFactory factory){
        Bundle options=manager.getAppWidgetOptions(id);
        RemoteViews result=null;
        if(Build.VERSION.SDK_INT>=31){
            result=exactViews(options,factory);
        }
        if(result==null){
            WidgetSizePlan.Size[] legacy=WidgetSizePlan.legacy(
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),defaultW,defaultH);
            RemoteViews portrait=factory.create(legacy[0].w(),legacy[0].h());
            result=legacy[0].same(legacy[1])?portrait:
                new RemoteViews(factory.create(legacy[1].w(),legacy[1].h()),portrait);
        }
        manager.updateAppWidget(id,result);
    }
    @android.annotation.TargetApi(31)
    private static RemoteViews exactViews(Bundle options,SizeFactory factory){
        float[][] values;
        try{
            ArrayList<SizeF> supplied=options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if(supplied==null||supplied.isEmpty())return null;
            values=new float[supplied.size()][];
            for(int i=0;i<supplied.size();i++){
                SizeF size=supplied.get(i);
                if(size!=null)values[i]=new float[]{size.getWidth(),size.getHeight()};
            }
        }catch(RuntimeException invalidOptions){
            // A malformed or unsupported launcher option must not break the widget.
            return null;
        }
        List<WidgetSizePlan.Size> sizes=WidgetSizePlan.exact(values);
        if(sizes.isEmpty())return null;
        if(sizes.size()==1)return factory.create(sizes.get(0).w(),sizes.get(0).h());
        Map<SizeF,RemoteViews> views=new LinkedHashMap<>();
        for(WidgetSizePlan.Size size:sizes)views.put(new SizeF(size.width,size.height),factory.create(size.w(),size.h()));
        return new RemoteViews(views);
    }

    static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget_panels",0);}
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
    // Compute moves against one snapshot. Android may reuse an old ID as
    // a destination in this same batch, including a swap between two widgets.
    // Null marks a deletion. Never clear unrelated launcher preferences.
    static Map<String,Object> restoreChanges(Map<String,?> original,int[] oldIds,int[] newIds,boolean panels){
        Map<String,Object> changes=new HashMap<>();
        if(oldIds==null || newIds==null || oldIds.length!=newIds.length)return changes;
        Set<Integer> from=new HashSet<>(),to=new HashSet<>();
        for(int i=0;i<oldIds.length;i++){
            if(oldIds[i]<=0 || newIds[i]<=0 || !from.add(oldIds[i]) || !to.add(newIds[i]))return changes;
        }
        for(int old:oldIds){
            changes.put(key(old),null);
            if(panels)changes.put(WidgetPanels.key(old),null);
        }
        for(int i=0;i<oldIds.length;i++){
            Object raw=original.get(key(oldIds[i]));
            int style=raw instanceof Integer?decode((Integer)raw).encode():0;
            changes.put(key(newIds[i]),style==0?null:Integer.valueOf(style));
            if(panels){
                Object alternate=original.get(WidgetPanels.key(oldIds[i]));
                changes.put(WidgetPanels.key(newIds[i]),alternate instanceof Boolean?alternate:null);
            }
        }
        return changes;
    }
    static void restore(Context c,int[] oldIds,int[] newIds,boolean panels){
        SharedPreferences preferences=prefs(c);
        Map<String,Object> changes=restoreChanges(preferences.getAll(),oldIds,newIds,panels);
        if(changes.isEmpty())return;
        SharedPreferences.Editor edit=preferences.edit();
        for(Map.Entry<String,Object> entry:changes.entrySet()){
            String key=entry.getKey();
            Object value=entry.getValue();
            if(value instanceof Integer)edit.putInt(key,(Integer)value);
            else if(value instanceof Boolean)edit.putBoolean(key,(Boolean)value);
            else edit.remove(key);
        }
        edit.apply();
    }
    static void show(MainActivity a){
        boolean en="en".equals(a.date.locale.getLanguage());
        AppWidgetManager manager=AppWidgetManager.getInstance(a);
        LinearLayout page=a.ui.page();
        CalendarDialog sheet=new CalendarDialog(a,en?"Home screen widgets":"Віджети головного екрана",a.ui.scroll(page));
        Class<?>[] types={CalendarWidget.class,CompactCalendarWidget.class,LargeCalendarWidget.class,
                PaschaWidget.class,FastingWidget.class,UpcomingWidget.class,GospelWidget.class,IconWidget.class,
                MonthWidget.class,PatristicWidget.class,BibleQuoteWidget.class};
        String[] labels={en?"Day":"День",en?"Compact day":"Стислий день",en?"Large day":"Великий день",
                a.getString(R.string.next_pascha),a.getString(R.string.next_fasting),a.getString(R.string.next_upcoming),
                a.getString(R.string.next_gospel),a.getString(R.string.next_icon),a.getString(R.string.widget_month_name),
                a.getString(R.string.widget_thought_name),a.getString(R.string.widget_bible_quote_name)};
        for(int i=0;i<types.length;i++){
            ComponentName provider=new ComponentName(a,types[i]);
            int[] ids=manager.getAppWidgetIds(provider);
            for(int id:ids){
                android.os.Bundle bounds=manager.getAppWidgetOptions(id);
                String name=labels[i]+(ids.length>1?" · № "+id:"");
                String hint=sizeLabel(a,bounds);
                page.addView(a.ui.link(R.drawable.ic_preview,name,hint,()->edit(a,provider,name,id,en)));
            }
        }
        if(page.getChildCount()==0)page.addView(a.ui.body(en?
                "Add a calendar widget to your home screen first. Each widget can have its own theme and text size.":
                "Додайте віджет календаря на головний екран. Для кожного віджета можна вибрати окрему тему й розмір тексту.",a.ui.ink));
        sheet.show();
    }
    private static String sizeLabel(Context c,Bundle options){
        int minW=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int minH=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
        if(Build.VERSION.SDK_INT>=31){
            try{
                ArrayList<SizeF> actual=options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
                if(actual!=null&&!actual.isEmpty()){
                    boolean landscape=c.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
                    SizeF best=null;
                    for(SizeF size:actual){
                        if(size==null||!WidgetSizePlan.usable(size.getWidth())||!WidgetSizePlan.usable(size.getHeight()))continue;
                        if(best==null||(landscape?size.getWidth()/size.getHeight()>best.getWidth()/best.getHeight():size.getWidth()/size.getHeight()<best.getWidth()/best.getHeight()))
                            best=size;
                    }
                    if(best!=null)return Math.round(best.getWidth())+" × "+Math.round(best.getHeight())+" dp";
                }
            }catch(RuntimeException ignored){/* legacy launcher */}
        }
        if(minW<=0||minH<=0)return "";
        WidgetSizePlan.Size[] values=WidgetSizePlan.legacy(minW,minH,
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),minW,minH);
        WidgetSizePlan.Size value=values[c.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE?1:0];
        return value.w()+" × "+value.h()+" dp";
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
        a.ui.above(page,a.ui.metadata(en?"The layout adapts to the widget’s actual size. Enlarge the widget to show more content.":
                "Вигляд пристосовується до справжнього розміру віджета. Збільште його, щоб бачити більше змісту.",a.ui.muted),10);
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
