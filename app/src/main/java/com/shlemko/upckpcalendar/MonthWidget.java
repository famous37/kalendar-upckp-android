package com.shlemko.upckpcalendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.text.DateFormatSymbols;
import java.util.Locale;

/** Responsive civil month with selectable days, liturgical feast marks and no bitmap. */
public final class MonthWidget extends CalendarWidget {
    private static final int[] WEEKDAYS={
        R.id.widget_month_weekday_0,R.id.widget_month_weekday_1,R.id.widget_month_weekday_2,
        R.id.widget_month_weekday_3,R.id.widget_month_weekday_4,R.id.widget_month_weekday_5,R.id.widget_month_weekday_6
    };
    private static final int[] ROWS={
        R.id.widget_month_row_0,R.id.widget_month_row_1,R.id.widget_month_row_2,
        R.id.widget_month_row_3,R.id.widget_month_row_4,R.id.widget_month_row_5
    };
    private static final int[] DATES={
        R.id.widget_month_date_00,R.id.widget_month_date_01,R.id.widget_month_date_02,R.id.widget_month_date_03,R.id.widget_month_date_04,R.id.widget_month_date_05,R.id.widget_month_date_06,
        R.id.widget_month_date_07,R.id.widget_month_date_08,R.id.widget_month_date_09,R.id.widget_month_date_10,R.id.widget_month_date_11,R.id.widget_month_date_12,R.id.widget_month_date_13,
        R.id.widget_month_date_14,R.id.widget_month_date_15,R.id.widget_month_date_16,R.id.widget_month_date_17,R.id.widget_month_date_18,R.id.widget_month_date_19,R.id.widget_month_date_20,
        R.id.widget_month_date_21,R.id.widget_month_date_22,R.id.widget_month_date_23,R.id.widget_month_date_24,R.id.widget_month_date_25,R.id.widget_month_date_26,R.id.widget_month_date_27,
        R.id.widget_month_date_28,R.id.widget_month_date_29,R.id.widget_month_date_30,R.id.widget_month_date_31,R.id.widget_month_date_32,R.id.widget_month_date_33,R.id.widget_month_date_34,
        R.id.widget_month_date_35,R.id.widget_month_date_36,R.id.widget_month_date_37,R.id.widget_month_date_38,R.id.widget_month_date_39,R.id.widget_month_date_40,R.id.widget_month_date_41
    };
    @Override protected int layoutResource(){return R.layout.widget_month;}

    static RemoteViews buildMonth(Context c,int id,float width,float height){
        ChurchDate today=CalendarPreferences.date(c,ChurchDate.today());
        int year=today.civil[0],month=today.civil[1];
        boolean en="en".equals(today.locale.getLanguage());
        boolean sundayFirst;
        try{sundayFirst=WidgetStyle.prefs(c).getBoolean(WidgetPanels.key(id),false);}
        catch(ClassCastException invalid){sundayFirst=false;}
        int first=CalendarMath.gregorianToJdn(year,month,1);
        int days=CalendarStyle.GREGORIAN.daysInMonth(year,month);
        MonthWidgetMetrics metrics=new MonthWidgetMetrics(first,days,sundayFirst,width,height);
        WidgetStyle style=WidgetStyle.load(c,id);
        float multiplier=style.multiplier(CalendarPreferences.fontMultiplier(c));
        boolean dark=style.dark(c);
        int ink=Color.parseColor(ThemeTokens.ink(dark)),muted=Color.parseColor(ThemeTokens.subtle(dark)),
            accent=Color.parseColor(ThemeTokens.accent(dark));
        boolean seasonal=CalendarPreferences.readBoolean(CalendarPreferences.prefs(c),"seasonal",false);
        int titleAccent=seasonal?DayAppearance.accent(today,dark,accent):accent;
        RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.widget_month);
        views.setInt(R.id.widget_card,"setBackgroundResource",style.background(c,dark));

        String[] week=en?new String[]{"Mo","Tu","We","Th","Fr","Sa","Su"}:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
        String title=(en?new DateFormatSymbols(Locale.ENGLISH).getMonths()[month-1]:ChurchDate.MONTH_NAMES[month-1])+" "+year;
        String toggle=(sundayFirst?week[6]:week[0])+" ↔";
        String switchDescription=sundayFirst?(en?"Week starts Sunday. Start on Monday.":"Тиждень починається з неділі. Починати з понеділка."):
            (en?"Week starts Monday. Start on Sunday.":"Тиждень починається з понеділка. Починати з неділі.");
        DisplayMetrics dm=c.getResources().getDisplayMetrics();
        // Measure real glyphs with the same native typeface and font scale as the layout;
        // all day cells use one size and all weekdays another, never per-day shrink.
        String[] digits=new String[31];
        for(int i=0;i<31;i++)digits[i]=Integer.toString(i+1);
        float dayPx=fit(dm,multiplier,metrics.daySp,metrics.cellWidth,metrics.dayHeight,true,digits);
        // Android centers the line metrics, which need not center the visible
        // numeral. Measure regular/bold glyph ink against the same cell.
        Paint digitPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
        digitPaint.setTextSize(dayPx);
        Typeface regularDigits=Typeface.create("sans-serif",Typeface.NORMAL);
        Typeface boldDigits=Typeface.create("sans-serif",Typeface.BOLD);
        int cellW=(int)Math.floor(metrics.cellWidth*dm.density),cellH=(int)Math.floor(metrics.dayHeight*dm.density);
        float weekPx=fit(dm,multiplier,metrics.weekdaySp,metrics.cellWidth,metrics.weekdayHeight,true,week);
        float titlePx=fit(dm,multiplier,metrics.titleSp,metrics.titleWidth,metrics.headerHeight,true,title);
        float togglePx=fit(dm,multiplier,metrics.toggleSp,MonthWidgetMetrics.TOGGLE_WIDTH-4,metrics.headerHeight,true,toggle);
        label(views,R.id.widget_month_title,title,titleAccent,titlePx);
        label(views,R.id.widget_month_toggle,toggle,titleAccent,togglePx);
        views.setContentDescription(R.id.widget_month_title,title+" · "+ChurchDate.full(today.civil,today.locale)
            +" · "+today.weekday()+" · "+c.getString(R.string.open_calendar));
        views.setContentDescription(R.id.widget_month_toggle,switchDescription);
        for(int col=0;col<7;col++){
            int k=(col+(sundayFirst?6:0))%7;
            label(views,WEEKDAYS[col],week[k],k==6?accent:muted,weekPx);
        }
        for(int row=0;row<6;row++)
            views.setViewVisibility(ROWS[row],row<metrics.weeks?View.VISIBLE:View.GONE);
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
        for(int cell=0;cell<metrics.weeks*7;cell++){
            int target=DATES[cell],n=metrics.dayAt(cell);
            if(n==0){
                views.setViewVisibility(target,View.INVISIBLE);
                continue;
            }
            int jdn=first+n-1;
            ChurchDate date=new ChurchDate(jdn,today.calendarStyle,today.locale);
            boolean selected=jdn==today.jdn,supported=CalendarMath.supported(jdn),
                great=supported&&DayAppearance.great(date);
            int color=great?(seasonal?DayAppearance.accent(date,dark,accent):accent):ink;
            CharSequence value=Integer.toString(n);
            if(selected||great){
                SpannableString bold=new SpannableString(value);
                bold.setSpan(new StyleSpan(Typeface.BOLD),0,bold.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                value=bold;
            }
            views.setViewVisibility(target,View.VISIBLE);
            views.setInt(target,"setBackgroundResource",selected?
                (dark?R.drawable.widget_month_today_dark:R.drawable.widget_month_today_light):0);
            label(views,target,value,color,dayPx);
            digitPaint.setTypeface(selected||great?boldDigits:regularDigits);
            WidgetOpticalCenter.apply(views,target,digitPaint,Integer.toString(n),cellW,cellH);
            String desc=ChurchDate.full(date.civil,date.locale)+" · "+date.weekday()
                +(selected?(en?" · Today":" · Сьогодні"):"")+(great?(en?" · Great feast":" · Велике свято"):"");
            views.setContentDescription(target,desc);
            // Distinct immutable PendingIntent identities survive repeated launcher redraws;
            // openIntent's bounded date is handled by MainActivity on both start and reuse.
            if(supported&&metrics.individualDates())views.setOnClickPendingIntent(target,openDay(c,id,jdn,flags));
            else views.setOnClickPendingIntent(target,null);
        }
        PendingIntent todayClick=openDay(c,id,today.jdn,flags);
        views.setOnClickPendingIntent(R.id.widget_card,todayClick);
        views.setOnClickPendingIntent(R.id.widget_month_title,todayClick);
        Intent option=new Intent(c,MonthWidget.class).setAction(WidgetPanels.TOGGLE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        views.setOnClickPendingIntent(R.id.widget_month_toggle,PendingIntent.getBroadcast(c,id,option,flags));
        return views;
    }

    private static PendingIntent openDay(Context c,int id,int jdn,int flags){
        Intent open=DailyReminder.openIntent(c,jdn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .setData(Uri.parse("upckpcalendar://widget-month/"+id+"/"+jdn));
        return PendingIntent.getActivity(c,id,open,flags);
    }

    private static void label(RemoteViews v,int id,CharSequence value,int color,float sizePx){
        v.setTextViewText(id,value);
        v.setTextColor(id,color);
        v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_PX,sizePx);
    }

    /** Use PX after measurement so accessibility-scaled SP is not applied twice.
     * Leave room for independent cell-pixel rounding and for glyph ascenders. */
    private static float fit(DisplayMetrics dm,float scale,float sp,float widthDp,float heightDp,boolean bold,String... samples){
        float size=Math.max(1,TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,sp*scale,dm));
        float w=Math.max(1,(float)Math.floor(widthDp*dm.density)-2),
              h=Math.max(1,(float)Math.floor(heightDp*dm.density)-2);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        for(int i=0;i<3;i++){
            p.setTextSize(size);
            float widest=1;
            for(String s:samples)widest=Math.max(widest,p.measureText(s));
            Paint.FontMetrics fm=p.getFontMetrics();
            float line=Math.max(1,fm.descent-fm.ascent);
            float factor=Math.min(1,Math.min(w/widest,h/line));
            if(factor>=1)break;
            size=Math.max(1,size*factor*.99f);
        }
        return Math.max(1,(float)Math.floor(size*4)/4);
    }
}
