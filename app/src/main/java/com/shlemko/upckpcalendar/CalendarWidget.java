package com.shlemko.upckpcalendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.widget.RemoteViews;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Arrays;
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
        Bundle size=manager.getAppWidgetOptions(id);
        int width=size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0);
        int height=size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,0);
        if(width>0 && height>0) {
            layout=height<90 || width<155 ? R.layout.widget_calendar_compact :
                height>=165 && width>=240 ? R.layout.widget_calendar_large : R.layout.widget_calendar;
        }
        boolean compact=layout==R.layout.widget_calendar_compact, large=layout==R.layout.widget_calendar_large;
        if(width<=0)width=compact?130:large?260:180;
        if(height<=0)height=compact?62:large?170:95;
        ChurchDate day=new ChurchDate(ChurchDate.today());
        RemoteViews views=new RemoteViews(context.getPackageName(),layout);
        boolean dark=UiTheme.isDark(context);
        views.setInt(R.id.widget_root,"setBackgroundResource",
            context.getSharedPreferences("calendar_settings",0).getInt("theme",0)==3 ? R.drawable.widget_background_black : dark?R.drawable.widget_background:R.drawable.widget_background_light);
        int accent=Color.parseColor(ThemeTokens.accent(dark)),ink=Color.parseColor(ThemeTokens.ink(dark));
        if(context.getSharedPreferences("calendar_settings",0).getBoolean("seasonal",false))
            accent=DayAppearance.accent(day,dark,accent);
        views.setTextColor(R.id.widget_date,ink); views.setTextColor(R.id.widget_saints,ink);
        views.setTextColor(R.id.widget_title,accent); views.setTextColor(R.id.widget_civil,accent);
        boolean churchFirst=CalendarPreferences.prefs(context).getBoolean("church_first",true);
        int[] primary=churchFirst?day.old:day.civil, secondary=churchFirst?day.civil:day.old;
        views.setTextViewText(R.id.widget_date,compact||width<220?shortDate(primary):ChurchDate.full(primary));
        views.setTextViewText(R.id.widget_title,CalendarPreferences.label(context));
        views.setViewVisibility(R.id.widget_title,compact?android.view.View.GONE:android.view.View.VISIBLE);
        views.setTextViewText(R.id.widget_civil,shortDate(secondary));
        views.setViewVisibility(R.id.widget_civil,Arrays.equals(primary,secondary)||compact&&height<62?android.view.View.GONE:android.view.View.VISIBLE);
        try {
            CalendarData.Day data=day.record(CalendarData.load(context));
            LinkedHashSet<String> names=new LinkedHashSet<>();
            if(!day.movable().isEmpty())names.add(DayAppearance.title(day.movable()));
            if(!data.feast.isEmpty())names.add(DayAppearance.title(data.feast));
            names.addAll(data.saints);
            if(names.isEmpty())names.add(context.getString(R.string.open_calendar));
            float density=context.getResources().getDisplayMetrics().density;
            float scaled=context.getResources().getDisplayMetrics().scaledDensity;
            int iconSize=compact?30:large?60:42, padding=compact?4:large?8:6;
            int textWidth=Math.max(45,Math.round((width-iconSize-padding*2-5)*density));
            int font=large?14:compact?11:12;
            android.text.TextPaint paint=new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(android.os.Build.VERSION.SDK_INT>=26?context.getResources().getFont(R.font.calendar_serif):android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL));
            paint.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,font,context.getResources().getDisplayMetrics()));
            int room=Math.max(1,Math.min(large?7:compact?2:3,(int)((height-padding*2-(compact?30:46))*density/Math.max(1,paint.getFontSpacing()))));
            String separator=large?"\n":" · ";
            List<String> chosen=new ArrayList<>();
            for(String name:names) {
                String candidate=shortMemorial(name,compact||width<220);
                if(candidate.isEmpty()||chosen.contains(candidate))continue;
                String trial=chosen.isEmpty()?candidate:android.text.TextUtils.join(separator,chosen)+separator+candidate;
                if(lines(trial,paint,textWidth)<=room) chosen.add(candidate);
                else if(chosen.isEmpty()) {
                    chosen.add(fitMemorial(candidate,paint,textWidth,room));break;
                }else break;
                if(chosen.size()>=(large?4:compact?1:2))break;
            }
            views.setTextViewText(R.id.widget_saints,android.text.TextUtils.join(separator,chosen));
            views.setInt(R.id.widget_saints,"setMaxLines",room);
            views.setTextViewTextSize(R.id.widget_saints,TypedValue.COMPLEX_UNIT_SP,font);
        }catch(Exception e){views.setTextViewText(R.id.widget_saints,context.getString(R.string.open_calendar));}
        Bitmap icon=widgetIcon(context,day,accent);
        views.setImageViewBitmap(R.id.widget_icon,icon);
        Intent open=new Intent(context,MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("open_today",true);
        PendingIntent click=PendingIntent.getActivity(context,id,open,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root,click);
        manager.updateAppWidget(id,views);
    }
    private static int lines(String s,android.text.TextPaint p,int width) {
        return android.text.StaticLayout.Builder.obtain(s,0,s.length(),p,Math.max(1,width)).setIncludePad(false).build().getLineCount();
    }
    private static String fitMemorial(String value,android.text.TextPaint paint,int width,int maxLines) {
        String text=value.trim();
        if(lines(text,paint,width)<=maxLines)return text;
        int end=text.length();
        while(end>0) {
            end=text.lastIndexOf(' ',end-1);
            if(end<=0)break;
            String shortened=text.substring(0,end).replaceFirst("[,;:]+$","")+"…";
            if(lines(shortened,paint,width)<=maxLines)return shortened;
        }
        return android.text.TextUtils.ellipsize(text,paint,width,android.text.TextUtils.TruncateAt.END).toString();
    }
    static String shortDate(int[] date) {
        return String.format(Locale.ROOT,"%02d.%02d.%04d",date[2],date[1],date[0]);
    }
    static String shortMemorial(String name,boolean compact) {
        String s=name.replaceAll("\\s*\\([^)]*\\)","").replaceAll("\\s+"," ").trim();
        if(compact) {
            int comma=s.indexOf(',');
            if(comma>12)s=s.substring(0,comma);
            s=s.replace("Пресвятої Владичиці нашої Богородиці і Приснодіви Марії","Пресвятої Богородиці")
                .replace("Господа Бога і Спаса нашого Ісуса Христа","Христове")
                .replace("Most Holy Theotokos","Theotokos").replace("Our Lord Jesus Christ","Christ");
        }
        return s.replaceFirst("[.;]+$","");
    }
    private static Bitmap widgetIcon(Context context,ChurchDate day,int accent) {
        Artwork.Work work=CalendarPreferences.prefs(context).getBoolean("show_icons",true)?Artwork.forDate(context,day):null;
        if(work!=null)try(InputStream in=context.getAssets().open("art/"+work.id+".webp")) {
            BitmapFactory.Options o=new BitmapFactory.Options();
            o.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(work.width,work.height)/128));
            Bitmap image=BitmapFactory.decodeStream(in,null,o);
            if(image!=null)return image;
        }catch(Exception ignored){}
        Bitmap image=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
        Drawable cross=context.getDrawable(R.drawable.ic_day_cross).mutate();
        cross.setTint(accent);cross.setBounds(8,8,88,88);
        cross.draw(new android.graphics.Canvas(image));
        return image;
    }
}
