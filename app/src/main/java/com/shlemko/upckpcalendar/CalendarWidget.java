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
import android.util.TypedValue;
import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.Arrays;
import java.util.Locale;

/** Stateless launcher widgets sharing the same calendar calculations. */
public class CalendarWidget extends AppWidgetProvider {
    private static final String ROLLOVER="com.shlemko.upckpcalendar.WIDGET_ROLLOVER";
    private static void scheduleRollover(Context context) {
        AppWidgetManager widgets=AppWidgetManager.getInstance(context);
        boolean active=false;
        for(Class<?> provider:new Class<?>[]{CalendarWidget.class,CompactCalendarWidget.class,LargeCalendarWidget.class,PaschaWidget.class,FastingWidget.class,UpcomingWidget.class,GospelWidget.class,IconWidget.class,MonthWidget.class,PatristicWidget.class,BibleQuoteWidget.class})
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
        if(panelKind(kind(getClass()))&&ids!=null)for(int id:ids)WidgetPanels.remove(context,id);
    }
    @Override public void onRestored(Context context,int[] oldIds,int[] newIds){
        WidgetStyle.restore(context,oldIds,newIds,panelKind(kind(getClass())));
    }
    @Override public void onDisabled(Context context){scheduleRollover(context);}
    protected int layoutResource(){return R.layout.widget_calendar;}
    @Override public void onReceive(Context context,Intent intent){
        super.onReceive(context,intent);
        String action=intent.getAction();
        if(WidgetPanels.TOGGLE.equals(action)&&panelKind(kind(getClass()))){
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
        updateProvider(context,manager,PaschaWidget.class,R.layout.widget_pascha);
        updateProvider(context,manager,FastingWidget.class,R.layout.widget_highlight);
        updateProvider(context,manager,UpcomingWidget.class,R.layout.widget_highlight);
        updateProvider(context,manager,GospelWidget.class,R.layout.widget_highlight);
        updateProvider(context,manager,IconWidget.class,R.layout.widget_icon_highlight);
        updateProvider(context,manager,MonthWidget.class,R.layout.widget_month);
        updateProvider(context,manager,PatristicWidget.class,R.layout.widget_thought);
        updateProvider(context,manager,BibleQuoteWidget.class,R.layout.widget_highlight);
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
        if(type==BibleQuoteWidget.class)return 8;
        return 0;
    }
    private static boolean panelKind(int kind){return kind==6||kind==7;}
    private static void render(Context context,AppWidgetManager manager,int id,int layout,int kind){
        Context c=CalendarPreferences.localized(context);
        int defaultW=kind==6?180:kind==7||kind==8?210:kind==1||kind==5?132:kind>0?210:
            layout==R.layout.widget_calendar_compact?130:layout==R.layout.widget_calendar_large?260:180;
        int defaultH=kind==6?152:kind==7?150:kind==8?142:kind==1?64:kind==5?132:kind>0?120:
            layout==R.layout.widget_calendar_compact?62:layout==R.layout.widget_calendar_large?120:82;
        WidgetStyle.updateSized(c,manager,id,defaultW,defaultH,(w,h)->{
            if(kind==6)return MonthWidget.buildMonth(c,id,w,h);
            if(kind==7)return WidgetHighlights.thought(c,id,w,h);
            if(kind==8)return WidgetHighlights.bible(c,id,w,h);
            if(kind>=1&&kind<=5)return WidgetHighlights.views(c,id,w,h,kind);
            return dayViews(c,id,w,h);
        });
    }

    /** Build one RemoteViews for precisely this host size. The shared launcher
     * dispatcher chooses the right portrait, landscape or foldable variant. */
    static RemoteViews dayViews(Context context,int id,float width,float height){
        return dayViewsFor(context,id,width,height,CalendarPreferences.date(context,ChurchDate.today()));
    }
    static RemoteViews dayViewsFor(Context context,int id,float width,float height,ChurchDate day){
        DayWidgetLayout plan=DayWidgetLayout.of(width,height,android.os.Build.VERSION.SDK_INT>=31);
        boolean compact=plan.compact(),large=plan.tier==DayWidgetLayout.Tier.LARGE;
        int layout=compact?R.layout.widget_calendar_compact:large?R.layout.widget_calendar_large:R.layout.widget_calendar;
        RemoteViews views=new RemoteViews(context.getPackageName(),layout);
        WidgetStyle style=WidgetStyle.load(context,id);
        boolean dark=style.dark(context);
        int ink=Color.parseColor(ThemeTokens.ink(dark)),accent=Color.parseColor(ThemeTokens.accent(dark));
        if(CalendarPreferences.readBoolean(CalendarPreferences.prefs(context),"seasonal",false))
            accent=DayAppearance.accent(day,dark,accent);
        views.setInt(R.id.widget_card,"setBackgroundResource",style.background(context,dark));
        views.setTextColor(R.id.widget_date,ink);views.setTextColor(R.id.widget_saints,ink);
        views.setTextColor(R.id.widget_title,accent);views.setTextColor(R.id.widget_civil,accent);
        boolean churchFirst=CalendarPreferences.churchFirst(context),en=day.locale.getLanguage().equals("en");
        int[] primary=day.primaryDate(churchFirst),secondary=day.secondaryDate(churchFirst);
        int pad=dp(context,plan.padding),gap=dp(context,plan.gap),bodyGap=dp(context,plan.bodyGap),
            iconPx=dp(context,plan.icon);
        int innerWidth=Math.max(1,(int)Math.floor(plan.width*context.getResources().getDisplayMetrics().density)-2*pad);
        int innerHeight=Math.max(1,(int)Math.floor(plan.height*context.getResources().getDisplayMetrics().density)-2*pad);
        views.setViewPadding(R.id.widget_card,pad,pad,pad,pad);
        boolean art=plan.showIcon;
        // A compact two-cell card has no redundant label row. Tall cards use
        // the weekday and the differently-styled secondary date as metadata.
        boolean showTitle=!compact&&height>=90;
        boolean showCivil=!Arrays.equals(primary,secondary)&&height>=58;
        float scale=style.multiplier(CalendarPreferences.fontMultiplier(context));
        int dateFont=Math.max(12,Math.round((large?26:compact?18:21)*scale)),
            metaFont=Math.max(10,Math.round((large?12:11)*scale)),
            bodyFont=Math.max(11,Math.round((large?17:compact?14:15)*scale));
        String title=day.weekday(),dateText="",civilText="";
        String civilLabel=churchFirst?(en?"Civil":"Цивільна"):(en?"Church":"Церковна");
        String civilShort=churchFirst?(en?"Civil":"Цив."):(en?"Church":"Церк.");
        android.graphics.Typeface dateTypeface=dateTypeface(context);
        android.text.TextPaint datePaint=null,metaPaint=null,bodyPaint=null;
        int headerWidth=innerWidth,bodyWidth=innerWidth,bodyHeight=0;
        for(int attempt=0;attempt<128;attempt++){
            headerWidth=Math.max(1,innerWidth-(art?iconPx+gap:0));
            bodyWidth=compact?headerWidth:innerWidth;
            datePaint=paint(context,dateFont,dateTypeface);
            metaPaint=paint(context,metaFont,android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL));
            bodyPaint=paint(context,bodyFont,android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL));
            dateText=firstLine(datePaint,headerWidth,ChurchDate.full(primary,day.locale),
                shortDate(primary),dayMonth(primary));
            civilText=firstLine(metaPaint,headerWidth,civilLabel+" · "+ChurchDate.full(secondary,day.locale),
                civilShort+" "+shortDate(secondary),civilShort+" "+dayMonth(secondary));
            if(showTitle&&layoutOf(title,metaPaint,headerWidth).getLineCount()>1)showTitle=false;
            if(showCivil&&civilText.isEmpty())showCivil=false;
            if(dateText.isEmpty()&&dateFont>12){dateFont--;continue;}
            if(dateText.isEmpty())dateText=dayMonth(primary);
            int header=layoutOf(dateText,datePaint,headerWidth).getHeight();
            if(showTitle)header+=layoutOf(title,metaPaint,headerWidth).getHeight();
            if(showCivil)header+=layoutOf(civilText,metaPaint,headerWidth).getHeight();
            int headerBlock=compact?header:Math.max(header,art?iconPx:0);
            bodyHeight=Math.max(0,innerHeight-headerBlock-bodyGap);
            int lineHeight=layoutOf("Ag",bodyPaint,bodyWidth).getHeight();
            if(bodyHeight>=lineHeight)break;
            if(showTitle){showTitle=false;continue;}
            if(compact&&showCivil){showCivil=false;continue;}
            if(art&&!compact&&iconPx>header){art=false;continue;}
            if(dateFont>12||bodyFont>11||metaFont>10){
                if(dateFont>12)dateFont--;
                if(bodyFont>11)bodyFont--;
                if(metaFont>10)metaFont--;
                continue;
            }
            if(showCivil){showCivil=false;continue;}
            if(art){art=false;continue;}
            break;
        }
        // The same font family, size and line breaking as the actual XML are
        // used above, including modern Android nonlinear accessibility scaling.
        views.setViewVisibility(R.id.widget_icon,art?android.view.View.VISIBLE:android.view.View.GONE);
        if(art){
            if(android.os.Build.VERSION.SDK_INT>=31){
                views.setViewLayoutWidth(R.id.widget_icon,plan.icon,TypedValue.COMPLEX_UNIT_DIP);
                views.setViewLayoutHeight(R.id.widget_icon,plan.icon,TypedValue.COMPLEX_UNIT_DIP);
            }
            views.setImageViewBitmap(R.id.widget_icon,widgetIcon(context,day,accent,iconPx));
        }
        views.setTextViewText(R.id.widget_date,dateText);
        views.setTextViewTextSize(R.id.widget_date,TypedValue.COMPLEX_UNIT_SP,dateFont);
        views.setTextViewText(R.id.widget_title,title);
        views.setTextViewTextSize(R.id.widget_title,TypedValue.COMPLEX_UNIT_SP,metaFont);
        views.setViewVisibility(R.id.widget_title,showTitle?android.view.View.VISIBLE:android.view.View.GONE);
        views.setTextViewText(R.id.widget_civil,civilText);
        views.setTextViewTextSize(R.id.widget_civil,TypedValue.COMPLEX_UNIT_SP,metaFont);
        views.setViewVisibility(R.id.widget_civil,showCivil?android.view.View.VISIBLE:android.view.View.GONE);
        String exactDate=CalendarPreferences.dateLabel(context,day,churchFirst)+": "+ChurchDate.full(primary,day.locale)
            +" · "+day.weekday();
        String exactSecondary=CalendarPreferences.dateLabel(context,day,!churchFirst)+": "+ChurchDate.full(secondary,day.locale);
        if(!showCivil&&!Arrays.equals(primary,secondary))exactDate+=" · "+exactSecondary;
        views.setContentDescription(R.id.widget_date,exactDate);
        views.setContentDescription(R.id.widget_civil,exactSecondary);
        String full="",visible="";
        try{
            CalendarData.Day record=day.record(CalendarData.load(context));
            LinkedHashSet<String> names=new LinkedHashSet<>(CommemorationUi.titles(day,record));
            names.addAll(record.saints);
            if(large&&!record.note.isEmpty())names.add(record.note);
            if(names.isEmpty())names.add(context.getString(R.string.open_calendar));
            full=android.text.TextUtils.join(" · ",names);
            LinkedHashSet<String> readable=new LinkedHashSet<>();
            for(String name:names){
                String value=compact?shortMemorial(name,true):name.trim().replaceAll("\\s+"," ").replaceFirst("[.;]+$","");
                if(!value.isEmpty())readable.add(value);
            }
            String separator=large?"\n":" · ";
            if(bodyPaint!=null&&bodyHeight>0)visible=fitNames(readable,separator,bodyPaint,bodyWidth,bodyHeight);
        }catch(Exception error){
            full=context.getString(R.string.open_calendar);
            if(bodyPaint!=null&&bodyHeight>0)visible=fitText(full,bodyPaint,bodyWidth,bodyHeight);
        }
        boolean bodyVisible=!visible.isEmpty();
        views.setViewVisibility(R.id.widget_saints,bodyVisible?android.view.View.VISIBLE:android.view.View.GONE);
        views.setTextViewText(R.id.widget_saints,visible);
        views.setContentDescription(R.id.widget_saints,full);
        views.setTextViewTextSize(R.id.widget_saints,TypedValue.COMPLEX_UNIT_SP,bodyFont);
        if(bodyVisible)views.setInt(R.id.widget_saints,"setMaxLines",
            Math.max(1,layoutOf(visible,bodyPaint,bodyWidth).getLineCount()));
        if(!bodyVisible&&!full.isEmpty())views.setContentDescription(R.id.widget_date,exactDate+" · "+full);
        Intent open=new Intent(context,MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("open_today",true);
        PendingIntent click=PendingIntent.getActivity(context,id,open,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_card,click);
        return views;
    }

    private static int dp(Context context,float value){
        return Math.round(value*context.getResources().getDisplayMetrics().density);
    }
    private static android.graphics.Typeface dateTypeface(Context context){
        if(android.os.Build.VERSION.SDK_INT>=26)try{
            return android.graphics.Typeface.create(context.getResources().getFont(R.font.calendar_serif),android.graphics.Typeface.BOLD);
        }catch(android.content.res.Resources.NotFoundException ignored){}
        return android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD);
    }
    private static android.text.TextPaint paint(Context context,int size,android.graphics.Typeface typeface){
        android.text.TextPaint p=new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG|android.graphics.Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(typeface);
        p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,size,context.getResources().getDisplayMetrics()));
        return p;
    }
    private static android.text.StaticLayout layoutOf(String s,android.text.TextPaint p,int w){
        return android.text.StaticLayout.Builder.obtain(s,0,s.length(),p,Math.max(1,w))
            .setIncludePad(false).setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE).build();
    }
    private static String firstLine(android.text.TextPaint p,int width,String... alternatives){
        for(String text:alternatives)if(layoutOf(text,p,width).getLineCount()==1)return text;
        return "";
    }
    private static String dayMonth(int[] date){return String.format(Locale.ROOT,"%02d.%02d",date[2],date[1]);}
    private static boolean fits(String text,android.text.TextPaint paint,int width,int height){
        return layoutOf(text,paint,width).getHeight()<=height;
    }
    /** No arbitrary four-name cap: include every complete commemoration
     * that fits, then a readable portion of the next one if space remains. */
    private static String fitNames(LinkedHashSet<String> names,String separator,android.text.TextPaint paint,int width,int height){
        String best="";
        for(String name:names){
            String prefix=best.isEmpty()?"":best+separator;
            String candidate=prefix+name;
            if(fits(candidate,paint,width,height)){best=candidate;continue;}
            String partial=fitText(candidate,paint,width,height);
            if(best.isEmpty())return partial;
            // Never break a previously fitted subject or leave only a separator.
            if(partial.length()>prefix.length()+5&&partial.startsWith(prefix))return partial;
            return fits(best+" …",paint,width,height)?best+" …":best;
        }
        return best;
    }
    private static String fitText(String value,android.text.TextPaint paint,int width,int height){
        if(value.isEmpty()||height<=0||!fits("…",paint,width,height))return "";
        if(fits(value,paint,width,height))return value;
        // Try natural word boundaries before the code-point fallback for
        // an exceptionally narrow card. No dangling surrogate pair.
        for(int end=value.lastIndexOf(' ');end>0;end=value.lastIndexOf(' ',end-1)){
            String p=value.substring(0,end).trim().replaceFirst("[,;:.·]+$","")+"…";
            if(fits(p,paint,width,height))return p;
        }
        int low=0,high=value.codePointCount(0,value.length());
        while(low<high){
            int mid=(low+high+1)/2;
            int end=value.offsetByCodePoints(0,mid);
            if(fits(value.substring(0,end).trim()+"…",paint,width,height))low=mid;
            else high=mid-1;
        }
        return low==0?"…":value.substring(0,value.offsetByCodePoints(0,low)).trim()+"…";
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
    private static Bitmap widgetIcon(Context context,ChurchDate day,int accent,int pixels) {
        int target=Math.max(48,Math.min(384,pixels));
        Artwork.Work work=CalendarPreferences.readBoolean(CalendarPreferences.prefs(context),"show_icons",true)?Artwork.forDate(context,day):null;
        if(work!=null)try(InputStream in=context.getAssets().open("art/"+work.id+".webp")) {
            BitmapFactory.Options o=new BitmapFactory.Options();
            o.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(work.width,work.height)/target));
            Bitmap image=BitmapFactory.decodeStream(in,null,o);
            if(image!=null){
                int max=Math.max(image.getWidth(),image.getHeight());
                if(max>target){
                    float factor=target/(float)max;
                    Bitmap sized=Bitmap.createScaledBitmap(image,Math.max(1,Math.round(image.getWidth()*factor)),
                        Math.max(1,Math.round(image.getHeight()*factor)),true);
                    if(sized!=image)image.recycle();
                    image=sized;
                }
                return image;
            }
        }catch(Exception ignored){}
        Bitmap image=Bitmap.createBitmap(target,target,Bitmap.Config.ARGB_8888);
        Drawable cross=context.getDrawable(R.drawable.ic_day_cross).mutate();
        cross.setTint(accent);int margin=Math.max(1,target/12);
        cross.setBounds(margin,margin,target-margin,target-margin);
        cross.draw(new android.graphics.Canvas(image));
        return image;
    }
}
