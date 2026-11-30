package com.shlemko.upckpcalendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Three stateless launcher widgets sharing the same calendar calculations. */
public class CalendarWidget extends AppWidgetProvider {
    protected int layoutResource(){return R.layout.widget_calendar;}
    @Override public void onReceive(Context context,Intent intent){
        super.onReceive(context,intent);
        String action=intent.getAction();
        if(Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||
           Intent.ACTION_TIMEZONE_CHANGED.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action)||
           Intent.ACTION_CONFIGURATION_CHANGED.equals(action)){
            refreshAll(context);
        }
    }
    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
        for(int id:ids)render(context,manager,id,layoutResource());
    }
    @Override public void onAppWidgetOptionsChanged(Context context,AppWidgetManager manager,int id,android.os.Bundle options) {
        render(context,manager,id,layoutResource());
    }
    public static void refreshAll(Context context){
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        updateProvider(context,manager,CalendarWidget.class,R.layout.widget_calendar);
        updateProvider(context,manager,CompactCalendarWidget.class,R.layout.widget_calendar_compact);
        updateProvider(context,manager,LargeCalendarWidget.class,R.layout.widget_calendar_large);
    }
    private static void updateProvider(Context context,AppWidgetManager manager,Class<?> type,int layout){
        for(int id:manager.getAppWidgetIds(new ComponentName(context,type)))render(context,manager,id,layout);
    }
    private static void render(Context context,AppWidgetManager manager,int id,int layout){
        context=CalendarPreferences.localized(context);
        ChurchDate.style=CalendarPreferences.style(context);
        ChurchDate.language=CalendarPreferences.language(context);
        Calendar now=new java.util.GregorianCalendar();
        int y=now.get(Calendar.YEAR),m=now.get(Calendar.MONTH)+1,d=now.get(Calendar.DAY_OF_MONTH);
        ChurchDate day=new ChurchDate(ChurchDate.today());
        int[] old=day.old;
        RemoteViews views=new RemoteViews(context.getPackageName(),layout);
        boolean dark=UiTheme.isDark(context);
        views.setInt(R.id.widget_root,"setBackgroundResource",
            context.getSharedPreferences("calendar_settings",0).getInt("theme",0)==3 ? R.drawable.widget_background_black : dark?R.drawable.widget_background:R.drawable.widget_background_light);
        int accent=Color.parseColor(ThemeTokens.accent(dark));
        if(context.getSharedPreferences("calendar_settings",0).getBoolean("seasonal",false))
            accent=DayAppearance.accent(new ChurchDate(ChurchDate.today()),dark,accent);
        views.setTextColor(R.id.widget_title,accent);
        views.setTextViewText(R.id.widget_title, CalendarPreferences.label(context));
        views.setTextColor(R.id.widget_date,Color.parseColor(ThemeTokens.ink(dark)));
        views.setTextColor(R.id.widget_saints,Color.parseColor(ThemeTokens.ink(dark)));
        if(layout==R.layout.widget_calendar_large){
            views.setTextColor(R.id.widget_civil,Color.parseColor(ThemeTokens.subtle(dark)));
            views.setTextColor(R.id.widget_fast,accent);
        }
        views.setTextViewText(R.id.widget_date,ChurchDate.format(old));
        try{
            CalendarData.Day data=CalendarData.load(context).getOld(old[1],old[2]);
            String movable=day.movable();
            views.setTextViewText(R.id.widget_saints,DayAppearance.title(movable.isEmpty()?data.headline():movable));
        }catch(Exception e){views.setTextViewText(R.id.widget_saints,context.getString(R.string.open_calendar));}
        if(layout==R.layout.widget_calendar_large){
            views.setTextViewText(R.id.widget_civil, context.getString(R.string.civil_widget,new SimpleDateFormat("d MMMM yyyy",CalendarPreferences.language(context)).format(now.getTime())));
            views.setViewVisibility(R.id.widget_fast,android.view.View.GONE);
            views.setViewVisibility(R.id.widget_civil,java.util.Arrays.equals(day.old,day.civil)?android.view.View.GONE:android.view.View.VISIBLE);
        }
        Intent open=new Intent(context,MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("open_today",true);
        PendingIntent click=PendingIntent.getActivity(context,id,open,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root,click);
        manager.updateAppWidget(id,views);
    }
}
