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

/** Stateless launcher widgets sharing the same calendar calculations. */
public class CalendarWidget extends AppWidgetProvider {
    private static final String ROLLOVER="com.shlemko.upckpcalendar.WIDGET_ROLLOVER";
    private static void scheduleRollover(Context context) {
        AppWidgetManager widgets=AppWidgetManager.getInstance(context);
        boolean active=false;
        for(Class<?> provider:new Class<?>[]{CalendarWidget.class,CompactCalendarWidget.class,LargeCalendarWidget.class,PaschaWidget.class,FastingWidget.class,UpcomingWidget.class,GospelWidget.class,IconWidget.class,MonthWidget.class,PatristicWidget.class})
            active |= widgets.getAppWidgetIds(new ComponentName(context,provider)).length>0;
        android.app.AlarmManager alarms=context.getSystemService(android.app.AlarmManager.class);
        if(alarms==null)return;
        PendingIntent pending=PendingIntent.getBroadcast(context,674,
            new Intent(context,CalendarWidget.class).setAction(ROLLOVER),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        if(!active){alarms.cancel(pending);return;}
        long next=DailyReminder.nextAlarmMillis(System.currentTimeMillis(),java.util.TimeZone.getDefault(),0);
        alarms.setAndAllowWhileIdle(android.app.AlarmManager.RTC,next,pending);
    }
    @Override public void onDeleted(Context context,int[] ids){
        if(ids!=null)for(int id:ids)WidgetStyle.remove(context,id);
        if(kind(getClass())>=6&&ids!=null)for(int id:ids)WidgetPanels.remove(context,id);
    }
    @Override public void onRestored(Context context,int[] oldIds,int[] newIds){
        if(oldIds!=null&&newIds!=null)WidgetStyle.restore(context,oldIds,newIds);
        if(kind(getClass())>=6&&oldIds!=null&&newIds!=null)
            for(int i=0;i<Math.min(oldIds.length,newIds.length);i++)WidgetPanels.restore(context,oldIds[i],newIds[i]);
    }
    @Override public void onDisabled(Context context){scheduleRollover(context);}
    protected int layoutResource(){return R.layout.widget_calendar;}
    @Override public void onReceive(Context context,Intent intent){
        super.onReceive(context,intent);
        String action=intent.getAction();
        if(WidgetPanels.TOGGLE.equals(action)&&kind(getClass())>=6){
            int id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
            AppWidgetManager manager=AppWidgetManager.getInstance(context);
            if(ownsWidget(manager.getAppWidgetIds(new ComponentName(context,getClass())),id)){
                WidgetPanels.toggle(context,id);
                render(context,manager,id,layoutResource(),kind(getClass()));
            }
            return;
        }
        if(ROLLOVER.equals(action)||Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||
           Intent.ACTION_TIMEZONE_CHANGED.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action)||
           Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||Intent.ACTION_CONFIGURATION_CHANGED.equals(action)){
            refreshAll(context);
        }
    }
    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
        if(ids==null)return;
        int[] owned=manager.getAppWidgetIds(new ComponentName(context,getClass()));
        for(int id:ids)if(ownsWidget(owned,id))render(context,manager,id,layoutResource(),kind(getClass()));
        scheduleRollover(context);
    }
    @Override public void onAppWidgetOptionsChanged(Context context,AppWidgetManager manager,int id,android.os.Bundle options) {
        if(ownsWidget(manager.getAppWidgetIds(new ComponentName(context,getClass())),id))
            render(context,manager,id,layoutResource(),kind(getClass()));
    }
    static boolean ownsWidget(int[] owned,int id){
        if(id==AppWidgetManager.INVALID_APPWIDGET_ID || owned==null)return false;
        for(int candidate:owned)if(candidate==id)return true;
        return false;
    }
    public static void refreshAll(Context context){
        context=context.getApplicationContext();
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        updateProvider(context,manager,CalendarWidget.class,R.layout.widget_calendar);
        updateProvider(context,manager,CompactCalendarWidget.class,R.layout.widget_calendar_compact);
        updateProvider(context,manager,LargeCalendarWidget.class,R.layout.widget_calendar_large);
        updateProvider(context,manager,PaschaWidget.class,R.layout.widget_calendar_large);
        updateProvider(context,manager,FastingWidget.class,R.layout.widget_calendar_large);
        updateProvider(context,manager,UpcomingWidget.class,R.layout.widget_calendar_large);
        updateProvider(context,manager,GospelWidget.class,R.layout.widget_calendar_large);
        updateProvider(context,manager,IconWidget.class,R.layout.widget_calendar_large);
        updateProvider(context,manager,MonthWidget.class,R.layout.widget_panel);
        updateProvider(context,manager,PatristicWidget.class,R.layout.widget_panel);
        scheduleRollover(context);
    }
    private static void updateProvider(Context context,AppWidgetManager manager,Class<?> type,int layout){
        for(int id:manager.getAppWidgetIds(new ComponentName(context,type)))render(context,manager,id,layout,kind(type));
    }
    private static int kind(Class<?> type){
        if(type==PaschaWidget.class)return 1;
        if(type==FastingWidget.class)return 2;
        if(type==UpcomingWidget.class)return 3;
        if(type==GospelWidget.class)return 4;
        if(type==IconWidget.class)return 5;
        if(type==MonthWidget.class)return 6;
        if(type==PatristicWidget.class)return 7;
        return 0;
    }
    private static void render(Context context,AppWidgetManager manager,int id,int layout,int kind){
        context=CalendarPreferences.localized(context);
        Bundle size=manager.getAppWidgetOptions(id);
        int width=size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0);
        int height=size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,0);
        if(kind==6||kind==7){
            WidgetPanels.render(context,manager,id,width,height,kind==6);
            return;
        }
        if(width>0 && height>0) {
            layout=height<76 || width<155 ? R.layout.widget_calendar_compact :
                height>=120 && width>=240 ? R.layout.widget_calendar_large : R.layout.widget_calendar;
        }
        boolean compact=layout==R.layout.widget_calendar_compact, large=layout==R.layout.widget_calendar_large;
        if(width<=0)width=compact?130:large?260:180;
        if(height<=0)height=compact?62:large?170:95;
        ChurchDate day=CalendarPreferences.date(context,ChurchDate.today());
        RemoteViews views=new RemoteViews(context.getPackageName(),layout);
        WidgetStyle style=WidgetStyle.load(context,id);
        boolean dark=style.dark(context);
        views.setInt(R.id.widget_card,"setBackgroundResource",
            style.background(context,dark));
        int accent=Color.parseColor(ThemeTokens.accent(dark)),ink=Color.parseColor(ThemeTokens.ink(dark));
        if(context.getSharedPreferences("calendar_settings",0).getBoolean("seasonal",false))
            accent=DayAppearance.accent(day,dark,accent);
        views.setTextColor(R.id.widget_date,ink); views.setTextColor(R.id.widget_saints,ink);
        views.setTextColor(R.id.widget_title,accent); views.setTextColor(R.id.widget_civil,accent);
        boolean churchFirst=CalendarPreferences.churchFirst(context);
        int[] primary=day.primaryDate(churchFirst),secondary=day.secondaryDate(churchFirst);
        float density=context.getResources().getDisplayMetrics().density;
        // The API 26 layouts keep a larger image and smaller insets than the fallback.
        boolean modern=android.os.Build.VERSION.SDK_INT>=26;
        int iconSize=modern?(compact?30:large?60:42):(compact?26:large?44:36);
        int padding=modern?(compact?4:large?8:6):(compact?6:large?10:8);
        int textWidth=Math.max(24,Math.round((width-iconSize-padding*2-5-6)*density));
        int available=Math.max(1,Math.round((height-padding*2-4)*density));
        String dateText=compact||width<220?shortDate(primary):ChurchDate.full(primary,day.locale);
        String titleText=CalendarPreferences.dateLabel(context,day,churchFirst),civilText=shortDate(secondary);
        boolean showTitle=!compact, showCivil=!Arrays.equals(primary,secondary)&&(!compact||height>=76);
        float scale=style.multiplier(CalendarPreferences.fontMultiplier(context));
        int dateFont=Math.max(12,Math.round((large?24:compact?17:20)*scale)),
            metaFont=Math.max(11,Math.round((compact?11:12)*scale)),
            font=Math.max(11,Math.round((large?16:compact?14:15)*scale));
        android.text.TextPaint datePaint=paint(context,dateFont,true), metaPaint=paint(context,metaFont,false), paint=paint(context,font,false);
        // Measure with the actual scaled system font, including user accessibility settings.
        if(lines(dateText,datePaint,textWidth)>2)dateText=shortDate(primary);
        while(lines(dateText,datePaint,textWidth)>1 && dateFont>12)datePaint=paint(context,--dateFont,true);
        if(lines(dateText,datePaint,textWidth)>1)dateText=shortDate(primary);
        int header=headerHeight(dateText,datePaint,metaPaint,textWidth,showTitle,showCivil);
        while(header+paint.getFontSpacing()+density*2>available && (font>11||dateFont>13||metaFont>11)){
            if(font>11)paint=paint(context,--font,false);
            if(dateFont>13)datePaint=paint(context,--dateFont,true);
            if(metaFont>11)metaPaint=paint(context,--metaFont,false);
            header=headerHeight(dateText,datePaint,metaPaint,textWidth,showTitle,showCivil);
        }
        if(header+paint.getFontSpacing()+density*2>available && showTitle){
            showTitle=false;header=headerHeight(dateText,datePaint,metaPaint,textWidth,showTitle,showCivil);
        }
        if(header+paint.getFontSpacing()+density*2>available && showCivil){
            showCivil=false;header=headerHeight(dateText,datePaint,metaPaint,textWidth,showTitle,showCivil);
        }
        int room=Math.max(1,Math.min(large?7:compact?2:4,
            (int)((available-header-density*2)/Math.max(1,paint.getFontSpacing()))));
        views.setTextViewText(R.id.widget_date,dateText);
        views.setContentDescription(R.id.widget_date,titleText+": "+ChurchDate.full(primary,day.locale));
        views.setContentDescription(R.id.widget_civil,CalendarPreferences.dateLabel(context,day,!churchFirst)
            +": "+ChurchDate.full(secondary,day.locale));
        views.setTextViewTextSize(R.id.widget_date,TypedValue.COMPLEX_UNIT_SP,dateFont);
        views.setTextViewText(R.id.widget_title,titleText);
        views.setTextViewTextSize(R.id.widget_title,TypedValue.COMPLEX_UNIT_SP,metaFont);
        views.setViewVisibility(R.id.widget_title,showTitle?android.view.View.VISIBLE:android.view.View.GONE);
        views.setTextViewText(R.id.widget_civil,civilText);
        views.setTextViewTextSize(R.id.widget_civil,TypedValue.COMPLEX_UNIT_SP,metaFont);
        views.setViewVisibility(R.id.widget_civil,showCivil?android.view.View.VISIBLE:android.view.View.GONE);
        views.setTextViewTextSize(R.id.widget_saints,TypedValue.COMPLEX_UNIT_SP,font);
        views.setInt(R.id.widget_saints,"setMaxLines",room);
        try {
            CalendarData.Day data=day.record(CalendarData.load(context));
            LinkedHashSet<String> names=new LinkedHashSet<>();
            if(!day.movable().isEmpty())names.add(DayAppearance.title(day.movable(),day.locale));
            if(!data.feast.isEmpty())names.add(DayAppearance.title(data.feast,day.locale));
            names.addAll(data.saints);
            if(names.isEmpty())names.add(context.getString(R.string.open_calendar));
            if(kind>0){
                List<String> rows=Highlights.rows(context,CalendarData.load(context),day,kind);
                if(kind==5){
                    Artwork.Work work=Artwork.forDate(context,day);
                    if(work!=null)rows.add(Artwork.title(work,day.locale));
                }else if(kind==2&&CalendarPreferences.hideDiet(context)){
                    for(int i=0;i<rows.size();i++)rows.set(i,WidgetPanels.fastingRow(rows.get(i),true));
                }
                if(!rows.isEmpty()){names.clear();names.addAll(rows);}
                int[] headings={0,R.string.next_pascha,R.string.next_fasting,R.string.next_upcoming,R.string.next_gospel,R.string.next_icon};
                views.setTextViewText(R.id.widget_title,context.getString(headings[kind]));
            }
            String separator=large?"\n":" · ";
            List<String> chosen=new ArrayList<>();
            for(String name:names) {
                String candidate=kind==0?shortMemorial(name,compact||width<220):name;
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
        views.setOnClickPendingIntent(R.id.widget_card,click);
        manager.updateAppWidget(id,views);
    }
    private static android.text.TextPaint paint(Context context,int size,boolean bold) {
        android.text.TextPaint p=new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(android.graphics.Typeface.create("sans-serif",bold?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL));
        p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,size,context.getResources().getDisplayMetrics()));
        return p;
    }
    private static int headerHeight(String date,android.text.TextPaint datePaint,android.text.TextPaint meta,int width,boolean title,boolean civil) {
        int dateHeight=android.text.StaticLayout.Builder.obtain(date,0,date.length(),datePaint,Math.max(1,width))
            .setIncludePad(false).setMaxLines(2).build().getHeight();
        return dateHeight+(int)Math.ceil(meta.getFontSpacing())*((title?1:0)+(civil?1:0));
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
