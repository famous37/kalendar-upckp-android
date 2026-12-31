package com.shlemko.upckpcalendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Role-specific, size-adaptive home-screen panels. CalendarWidget supplies
 * each real launcher size; every returned RemoteViews is self-contained. */
final class WidgetHighlights {
    private static final int[] HEADINGS={0,R.string.next_pascha,R.string.next_fasting,
        R.string.next_upcoming,R.string.next_gospel,R.string.next_icon};
    private static final LruCache<String,Bitmap> icons=new LruCache<String,Bitmap>(3*1024*1024){
        @Override protected int sizeOf(String key,Bitmap image){return image.getAllocationByteCount();}
    };
    private static final class Panel {
        final Context c;final int id,width,height,pad,innerW,innerH,ink,accent;
        final float scale,density;final ChurchDate day;final boolean en,dark,compact;
        final WidgetStyle style;
        Panel(Context c,int id,float w,float h,int defaultW,int defaultH,ChurchDate selectedDay){
            this.c=c;this.id=id;style=WidgetStyle.load(c,id);dark=style.dark(c);
            density=c.getResources().getDisplayMetrics().density;
            width=Math.max(1,Math.round(w>0?w:defaultW));
            height=Math.max(1,Math.round(h>0?h:defaultH));
            compact=height<96||width<164;
            day=selectedDay;en="en".equals(day.locale.getLanguage());
            scale=style.multiplier(CalendarPreferences.fontMultiplier(c));
            ink=Color.parseColor(ThemeTokens.ink(dark));
            int color=Color.parseColor(ThemeTokens.accent(dark));
            accent=CalendarPreferences.readBoolean(CalendarPreferences.prefs(c),"seasonal",false)
                ?DayAppearance.accent(day,dark,color):color;
            pad=dp(compact?4:7);
            // Use a conservative 2dp measurement guard inside host bounds.
            innerW=Math.max(1,dp(width)-2*pad-dp(2));
            innerH=Math.max(1,dp(height)-2*pad-dp(2));
        }
        int dp(float n){return Math.round(n*density);}
        int font(float base){return Math.max(11,Math.min(64,Math.round(base*scale)));}
        int floor(int desired){return Math.max(11,Math.min(desired,font(desired)));}
        String tr(String uk,String eng){return en?eng:uk;}
        RemoteViews create(int layout){
            RemoteViews v=new RemoteViews(c.getPackageName(),layout);
            v.setInt(R.id.widget_card,"setBackgroundResource",style.background(c,dark));
            v.setViewPadding(R.id.widget_card,pad,pad,pad,pad);
            Intent open=DailyReminder.openIntent(c,day.jdn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .setData(android.net.Uri.parse("upckpcalendar://widget-day/"+id+"/"+day.jdn));
            v.setOnClickPendingIntent(R.id.widget_card,PendingIntent.getActivity(c,id,open,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
            return v;
        }
        WidgetHighlightText.Measure measure(int pixels){
            return new WidgetHighlightText.Measure(){
                private StaticLayout layout(String text,int sp,boolean bold){
                    TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
                    paint.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
                    paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,sp,c.getResources().getDisplayMetrics()));
                    StaticLayout.Builder b=StaticLayout.Builder.obtain(text,0,text.length(),paint,Math.max(1,pixels))
                        .setIncludePad(false).setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE)
                        .setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
                    if(android.os.Build.VERSION.SDK_INT>=28)b.setUseLineSpacingFromFallbacks(true);
                    return b.build();
                }
                public int height(String text,int sp,boolean bold){return text.isEmpty()?0:layout(text,sp,bold).getHeight();}
                public int lines(String text,int sp,boolean bold){return text.isEmpty()?0:layout(text,sp,bold).getLineCount();}
            };
        }
        void bind(RemoteViews v,int view,WidgetHighlightText.Fit f,int color,String full){
            v.setTextViewText(view,f.text);v.setTextViewTextSize(view,TypedValue.COMPLEX_UNIT_SP,f.sp);
            v.setInt(view,"setMaxLines",Math.max(1,f.lines));v.setTextColor(view,color);
            v.setViewVisibility(view,f.text.isEmpty()?View.GONE:View.VISIBLE);
            v.setContentDescription(view,full==null?f.text:full);
        }
        int height(WidgetHighlightText.Measure m,WidgetHighlightText.Fit f,boolean bold){
            return m.height(f.text,f.sp,bold);
        }
        TextPaint boldPaint(int sp){
            TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,sp,c.getResources().getDisplayMetrics()));
            return paint;
        }
        StaticLayout countdownLayout(String text,TextPaint paint){
            StaticLayout.Builder b=StaticLayout.Builder.obtain(text,0,text.length(),paint,innerW)
                .setIncludePad(false).setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE)
                .setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
            if(android.os.Build.VERSION.SDK_INT>=28)b.setUseLineSpacingFromFallbacks(true);
            return b.build();
        }
    }

    static RemoteViews views(Context c,int id,float width,float height,int kind){
        return viewsForDate(c,id,width,height,kind,CalendarPreferences.date(c,ChurchDate.today()));
    }
    static RemoteViews viewsForDate(Context c,int id,float width,float height,int kind,ChurchDate day){
        if(kind<1||kind>5)throw new IllegalArgumentException("Specialized widget kind "+kind);
        Panel p=new Panel(c,id,width,height,kind==1||kind==5?132:180,
            kind==1?64:kind==5?132:82,day);
        return kind==1?pascha(p):kind==5?icon(p):kind==4?gospel(p):list(p,kind);
    }
    private static WidgetHighlightText.Fit heading(Panel p,String value,int width,int room){
        return WidgetHighlightText.one(value,p.measure(width),p.font(p.compact?13:15),p.floor(12),true,
            Math.max(0,room));
    }
    private static WidgetHighlightText.Fit centeredCount(Panel p,WidgetHighlightText.Fit body,int floor,int room){
        if(body.text.isEmpty()||body.lines!=1)return body;
        for(int sp=body.sp;sp>=floor;sp--){
            TextPaint paint=p.boldPaint(sp);
            StaticLayout line=p.countdownLayout(body.text,paint);
            if(line.getHeight()<=room&&line.getLineCount()==1
                    &&WidgetOpticalCenter.canCenter(paint,body.text,p.innerW,room,
                        line.getHeight(),line.getLineBaseline(0)))
                return new WidgetHighlightText.Fit(body.text,sp,1,body.shown,body.total);
        }
        return null;
    }
    private static RemoteViews pascha(Panel p){
        RemoteViews v=p.create(R.layout.widget_pascha);
        int left=p.day.calendarStyle.pascha(p.day.civil[0])==p.day.jdn?0:
            SundayCycle.nextPascha(p.day.jdn,p.day.calendarStyle)-p.day.jdn;
        String title=p.tr("До Пасхи","Until Pascha");
        String count=left==0?p.tr("Сьогодні Пасха","Pascha today"):WidgetHighlightText.days(left,p.en);
        String date=CalendarMath.supported(p.day.jdn+left)
            ?ChurchDate.full(CalendarMath.fromJulianDayGregorian(p.day.jdn+left),p.day.locale):"";
        String shortDate=CalendarMath.supported(p.day.jdn+left)
            ?CalendarWidget.shortDate(CalendarMath.fromJulianDayGregorian(p.day.jdn+left)):"";
        WidgetHighlightText.Measure m=p.measure(p.innerW);
        WidgetHighlightText.Fit hd=heading(p,title,p.innerW,p.innerH/3);
        int room=Math.max(0,p.innerH-p.height(m,hd,true));
        // Reserve a short date only when it can coexist with a genuinely large countdown.
        WidgetHighlightText.Fit ft=WidgetHighlightText.one(date,m,p.font(14),p.floor(11),false,Math.max(0,room/3));
        if(ft.shown==0&&!shortDate.isEmpty())ft=WidgetHighlightText.one(shortDate,m,p.font(13),p.floor(11),false,Math.max(0,room/3));
        if(ft.shown==0||room-p.height(m,ft,false)<m.height(count,p.font(20),true))
            ft=new WidgetHighlightText.Fit("",11,0,0,1);
        int bodyRoom=room-p.height(m,ft,false);
        int bodyFloor=p.floor(16);
        int bodyTarget=p.font(WidgetNumericLayout.paschaTargetSp(p.width,p.height,p.compact));
        WidgetHighlightText.Fit body=WidgetHighlightText.one(count,m,bodyTarget,bodyFloor,true,bodyRoom);
        // Old hosts occasionally resize below the provider minimum; preserve the main number.
        if(body.text.isEmpty()){
            hd=new WidgetHighlightText.Fit("",11,0,0,1);
            ft=hd;bodyRoom=p.innerH;
            bodyFloor=p.floor(12);bodyTarget=p.font(26);
            body=WidgetHighlightText.one(count,m,bodyTarget,bodyFloor,true,bodyRoom);
        }
        // A one-line count may fit geometrically but still require a small
        // padding shift to centre its visible ink. Choose the largest font
        // which fits both the line and that entire correction. This matters
        // on short launcher cells: clamping the correction after selecting
        // the largest line leaves the count visibly below the centre.
        WidgetHighlightText.Fit centered=centeredCount(p,body,bodyFloor,bodyRoom);
        if(centered==null&&!ft.text.isEmpty()){
            // On a tight or large-font host the optional date is less
            // important than a completely visible, centred countdown.
            WidgetHighlightText.Fit retry=centeredCount(p,
                WidgetHighlightText.one(count,m,bodyTarget,bodyFloor,true,room),bodyFloor,room);
            if(retry!=null&&!retry.text.isEmpty()&&retry.lines==1&&retry.shown>=body.shown){
                ft=new WidgetHighlightText.Fit("",11,0,0,1);
                bodyRoom=room;centered=retry;
            }
        }
        if(centered==null){
            // Continue down to the established minimum before sacrificing
            // the heading; a pathological host smaller than its advertised
            // bounds keeps the bounded, non-clipped fallback.
            int minimum=p.floor(12);
            centered=centeredCount(p,body,minimum,bodyRoom);
            if(centered==null&&!hd.text.isEmpty()){
                WidgetHighlightText.Fit retry=centeredCount(p,
                    WidgetHighlightText.one(count,m,bodyTarget,minimum,true,p.innerH),minimum,p.innerH);
                if(retry!=null&&!retry.text.isEmpty()&&retry.lines==1&&retry.shown>=body.shown){
                    hd=new WidgetHighlightText.Fit("",11,0,0,1);ft=hd;
                    bodyRoom=p.innerH;centered=retry;
                }
            }
        }
        if(centered!=null)body=centered;
        p.bind(v,R.id.widget_highlight_title,hd,p.accent,title);
        p.bind(v,R.id.widget_highlight_body,body,p.ink,title+" · "+count+(date.isEmpty()?"":" · "+date));
        p.bind(v,R.id.widget_highlight_footer,ft,p.accent,date);
        if(!body.text.isEmpty()&&body.lines==1){
            TextPaint paint=p.boldPaint(body.sp);
            StaticLayout line=p.countdownLayout(body.text,paint);
            if(line.getLineCount()==1)WidgetOpticalCenter.apply(v,R.id.widget_highlight_body,paint,body.text,
                p.innerW,bodyRoom,line.getHeight(),line.getLineBaseline(0));
        }
        return v;
    }

    private static List<String> rows(Panel p,int kind){
        try{
            List<String> values=new ArrayList<>(Highlights.rows(p.c,CalendarData.load(p.c),p.day,kind));
            if(kind==2&&CalendarPreferences.hideDiet(p.c))
                for(int i=0;i<values.size();i++)values.set(i,WidgetPanels.fastingRow(values.get(i),true));
            return values;
        }catch(Exception failed){return Collections.emptyList();}
    }
    private static RemoteViews list(Panel p,int kind){
        RemoteViews v=p.create(R.layout.widget_highlight);
        List<String> full=rows(p,kind);
        if(full.isEmpty())full=Collections.singletonList(p.c.getString(R.string.open_calendar));
        List<String> display=new ArrayList<>(full);
        String title=kind==2?p.tr("Пости · 7 днів","Fasting · 7 days"):
            p.tr("Найближчі свята","Next great feasts");
        String description=p.c.getString(HEADINGS[kind]);
        boolean referenceBody=false;
        if(kind==2&&p.day.calendarStyle==CalendarStyle.GREGORIAN){
            boolean reference=p.day.civil[0]!=2027;
            referenceBody=reference;
            title=reference?p.tr("Довідка · піст","Reference fasting"):p.tr("Фінляндія · піст","Finland · fasting");
            description+=reference?p.tr(" · довідково"," · reference"):p.tr(" · православний календар Фінляндії"," · Finnish Orthodox calendar");
        }
        WidgetHighlightText.Measure m=p.measure(p.innerW);
        WidgetHighlightText.Fit hd=heading(p,title,p.innerW,Math.max(0,p.innerH/3));
        if(referenceBody&&hd.shown==0&&!display.isEmpty())
            display.set(0,p.tr("Дов. · ","Ref. · ")+display.get(0));
        int room=Math.max(0,p.innerH-p.height(m,hd,true)-p.dp(3));
        WidgetHighlightText.Fit body=WidgetHighlightText.rows(display,m,
            p.font(p.compact?15:p.height>=210?(display.size()<=2?26:20):p.height>=160?(display.size()<=2?21:18):17),
            p.floor(p.compact?12:14),room);
        if(body.text.isEmpty()){
            if(referenceBody&&hd.shown>0&&!display.isEmpty())
                display.set(0,p.tr("Дов. · ","Ref. · ")+display.get(0));
            hd=new WidgetHighlightText.Fit("",11,0,0,1);
            body=WidgetHighlightText.rows(display,m,p.font(15),p.floor(11),Math.max(0,p.innerH-p.dp(2)));
        }
        p.bind(v,R.id.widget_highlight_title,hd,p.accent,description);
        p.bind(v,R.id.widget_highlight_body,body,p.ink,description+"\n"+String.join("\n",full));
        v.setViewVisibility(R.id.widget_highlight_footer,View.GONE);
        return v;
    }

    private static Bitmap art(Panel p,Artwork.Work work,int target){
        int side=target<=144?144:target<=256?256:384;
        boolean show=CalendarPreferences.readBoolean(CalendarPreferences.prefs(p.c),"show_icons",true);
        String key=show&&work!=null?work.id+":"+side:"cross:"+p.accent+":"+side;
        Bitmap cached=icons.get(key);
        if(cached!=null)return cached;
        Bitmap bitmap=null;
        if(show&&work!=null)try(InputStream in=p.c.getAssets().open("art/"+work.id+".webp")){
            BitmapFactory.Options opts=new BitmapFactory.Options();
            opts.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(work.width,work.height)/side));
            bitmap=BitmapFactory.decodeStream(in,null,opts);
            if(bitmap!=null&&Math.max(bitmap.getWidth(),bitmap.getHeight())>side){
                float scale=side/(float)Math.max(bitmap.getWidth(),bitmap.getHeight());
                Bitmap scaled=Bitmap.createScaledBitmap(bitmap,Math.max(1,Math.round(bitmap.getWidth()*scale)),
                    Math.max(1,Math.round(bitmap.getHeight()*scale)),true);
                if(bitmap!=scaled)bitmap.recycle();
                bitmap=scaled;
            }
        }catch(Exception ignored){}
        if(bitmap==null){
            int n=Math.min(192,side);
            bitmap=Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);
            Drawable cross=p.c.getDrawable(R.drawable.ic_day_cross).mutate();
            cross.setTint(p.accent);cross.setBounds(n/12,n/12,n-n/12,n-n/12);
            cross.draw(new Canvas(bitmap));
        }
        icons.put(key,bitmap);return bitmap;
    }
    private static RemoteViews icon(Panel p){
        boolean wide=p.width>=p.height*1.35f;
        RemoteViews v=p.create(wide?R.layout.widget_icon_highlight_wide:R.layout.widget_icon_highlight);
        Artwork.Work work=Artwork.forDate(p.c,p.day);
        String title=p.c.getString(R.string.next_icon);
        String caption=work==null?p.tr("Ікона дня","Icon of the day"):Artwork.title(work,p.day.locale);
        if(work==null)try{
            CalendarData.Day d=p.day.record(CalendarData.load(p.c));
            String name=!p.day.movable().isEmpty()?DayAppearance.title(p.day.movable(),p.day.locale):
                !d.feast.isEmpty()?DayAppearance.title(d.feast,p.day.locale):d.saints.isEmpty()?"":d.saints.get(0);
            if(!name.isEmpty())caption=name;
        }catch(Exception ignored){}
        int textW=wide?Math.max(1,Math.round(p.innerW*.52f)-p.dp(5)):p.innerW;
        int textRoom=wide?p.innerH:Math.max(p.dp(22),Math.round(p.innerH*.36f));
        WidgetHighlightText.Measure m=p.measure(textW);
        WidgetHighlightText.Fit hd=heading(p,title,textW,textRoom/2);
        int room=Math.max(0,textRoom-p.height(m,hd,true)-p.dp(2));
        WidgetHighlightText.Fit cap=WidgetHighlightText.one(caption,m,p.font(p.compact?14:17),p.floor(12),true,room);
        if(cap.text.isEmpty()){
            hd=new WidgetHighlightText.Fit("",11,0,0,1);
            cap=WidgetHighlightText.one(caption,m,p.font(15),p.floor(11),true,textRoom);
        }
        p.bind(v,R.id.widget_highlight_title,hd,p.accent,title);
        p.bind(v,R.id.widget_highlight_body,cap,p.ink,caption);
        int artSide=wide?Math.min(Math.round(p.innerW*.45f),p.innerH):Math.min(p.innerW,p.innerH-textRoom);
        v.setImageViewBitmap(R.id.widget_highlight_icon,art(p,work,Math.max(1,artSide)));
        String credit=work==null?"":p.en&&!work.creditEn.isEmpty()?work.creditEn:work.credit;
        v.setContentDescription(R.id.widget_highlight_icon,caption+(credit.isEmpty()?"":" · "+credit));
        return v;
    }

    private static int quoteTarget(Panel p){
        // Readable, proportional typography across skinny and tall cells.
        // A wide, short card is still bounded by its actual measured height.
        return p.font(p.compact?15:p.height>=230&&p.width>=250?23:p.height>=160?20:17);
    }
    private static int sourceTarget(Panel p){
        return p.font(p.compact?11:p.height>=200&&p.width>=220?14:12);
    }
    private static RemoteViews quoteCard(Panel p,String title,String excerpt,String source,String access,
                                         String action,String route){
        RemoteViews v=p.create(R.layout.widget_quote);
        WidgetHighlightText.Measure m=p.measure(p.innerW);
        WidgetHighlightText.Fit hd=title.isEmpty()?new WidgetHighlightText.Fit("",11,0,0,0):
            WidgetHighlightText.one(title,m,p.font(12),p.floor(11),false,Math.max(0,p.innerH/3));
        if(!title.isEmpty()&&hd.shown==0)
            hd=WidgetHighlightText.one(p.tr("Довідка","Reference"),m,p.font(11),p.floor(11),false,Math.max(0,p.innerH/3));
        int room=Math.max(0,p.innerH-p.height(m,hd,false));
        WidgetHighlightText.ThoughtFit fit=WidgetHighlightText.thought(m,source,excerpt,
            sourceTarget(p),quoteTarget(p),p.floor(11),p.floor(12),room,p.dp(3));
        p.bind(v,R.id.widget_highlight_title,hd,p.accent,title);
        p.bind(v,R.id.widget_highlight_body,fit.quote,p.ink,
            excerpt+(source.isEmpty()?"":" · "+source));
        p.bind(v,R.id.widget_highlight_footer,fit.source,p.accent,source);
        // The complete exact source remains accessible even if the host
        // only has room for an abbreviated, visibly marked quotation.
        v.setContentDescription(R.id.widget_card,access);
        Intent open=DailyReminder.openIntent(p.c,p.day.jdn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(action,true)
            .setData(android.net.Uri.parse("upckpcalendar://"+route+"/"+p.id+"/"+p.day.jdn));
        v.setOnClickPendingIntent(R.id.widget_card,PendingIntent.getActivity(p.c,p.id,open,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
    private static RemoteViews gospel(Panel p){
        List<String> canonical;
        try{
            ChurchDate english=new ChurchDate(p.day.jdn,p.day.calendarStyle,java.util.Locale.ENGLISH);
            canonical=Highlights.rows(p.c,CalendarData.load(p.c),english,4);
        }catch(Exception unavailable){canonical=Collections.emptyList();}
        String key=WidgetGospelQuote.firstKey(canonical);
        String label=p.tr("Євангеліє дня","Gospel of the day");
        boolean reference=p.day.calendarStyle==CalendarStyle.GREGORIAN&&p.day.civil[0]!=2027;
        String selectedRow=WidgetGospelQuote.firstRow(canonical);
        if(selectedRow.contains(GregorianReferenceReadings.label(true))||selectedRow.contains("Reference only · "))reference=true;
        String qualifier=reference?p.tr("Довідка · Євангеліє","Reference Gospel"):"";
        if(key.isEmpty()){
            String text=canonical.isEmpty()?p.tr("Євангельське читання недоступне.","Gospel reading unavailable."):
                p.tr("На цей день окремого євангельського читання не зазначено.","No separate Gospel reading is listed for this day.");
            return quoteCard(p,qualifier,text,"",label+" · "+text,
                "open_gospel_readings","widget-gospel");
        }
        WidgetGospelQuote.Quote quote=WidgetGospelQuote.forKey(p.c,key,p.en);
        String source=quote==null?WidgetPanels.reference(WidgetGospelQuote.localKey(key,p.en),p.en):quote.reference;
        String text=quote==null?p.tr("Текст читання недоступний.","Reading text unavailable."):quote.text;
        // Retain the source qualifier only for genuinely reference-only
        // readings. The actual first verse and selected date are exact.
        return quoteCard(p,qualifier,text,source,(reference?qualifier:label)+" · "+text+" · "+source,
            "open_gospel_readings","widget-gospel");
    }

    /** Daily Scripture is a separate exact, source-verified editorial quote. */
    static RemoteViews bible(Context c,int id,float width,float height){
        return bibleForDate(c,id,width,height,CalendarPreferences.date(c,ChurchDate.today()));
    }
    static RemoteViews bibleForDate(Context c,int id,float width,float height,ChurchDate day){
        Panel p=new Panel(c,id,width,height,180,82,day);
        BibleQuoteCycle.Quote q=BibleQuoteCycle.select(day.jdn,day.calendarStyle,p.en);
        return quoteCard(p,"",q.text,q.citation(p.en),q.text+" · "+q.citation(p.en),
            DailyBibleQuote.OPEN_EXTRA,"widget-scripture");
    }

    static RemoteViews thought(Context c,int id,float width,float height){
        return thoughtForDate(c,id,width,height,CalendarPreferences.date(c,ChurchDate.today()));
    }
    static RemoteViews thoughtForDate(Context c,int id,float width,float height,ChurchDate day){
        return thoughtForSelection(c,id,width,height,day,
            WidgetPanels.thoughtSelection(c,day,"en".equals(day.locale.getLanguage())),false);
    }
    // Keep the former test entry point; the old title-only flag no longer
    // hides the actual daily quotation or its attribution.
    static RemoteViews thoughtForSelection(Context c,int id,float width,float height,ChurchDate day,
            String[] selected,boolean alternate){
        Panel p=new Panel(c,id,width,height,180,104,day);
        String title=p.c.getString(R.string.widget_thought_name);
        String source=selected==null?p.tr("Вивірена офлайн-збірка недоступна.",
            "The reviewed offline collection is unavailable."):
            selected[1]+"\n("+selected[2]+(selected[3].isEmpty()?"":" · "+selected[3])+")";
        String excerpt=selected==null?"":selected[4];
        WidgetHighlightText.Measure m=p.measure(p.innerW);
        // Allow wrapping naturally instead of forcing one separate line
        // for the author; preserve the exact two-line citation in TalkBack.
        String visibleSource=source.replace('\n',' ');
        WidgetHighlightText.ThoughtFit fit=WidgetHighlightText.thought(m,visibleSource,excerpt,
            sourceTarget(p),quoteTarget(p),p.floor(11),p.floor(12),p.innerH,p.dp(3));
        WidgetHighlightText.Fit xf=fit.quote,sf=fit.source;
        RemoteViews v=p.create(R.layout.widget_thought);
        v.setViewVisibility(R.id.widget_thought_title,View.GONE);
        v.setViewVisibility(R.id.widget_thought_toggle,View.GONE);
        p.bind(v,R.id.widget_thought_excerpt,xf,p.ink,excerpt);
        p.bind(v,R.id.widget_thought_source,sf,p.accent,source);
        // Tapping the card opens the complete local quotation even when
        // the home-screen host could only fit an abbreviated excerpt.
        v.setContentDescription(R.id.widget_card,title+" · "+ChurchDate.full(day.civil,day.locale)
            +"\n"+excerpt+"\n"+source);
        Intent open=DailyReminder.openIntent(c,day.jdn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("open_daily_thought",true)
            .setData(android.net.Uri.parse("upckpcalendar://widget-fathers/"+id+"/"+day.jdn));
        v.setOnClickPendingIntent(R.id.widget_card,PendingIntent.getActivity(c,id,open,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
    private WidgetHighlights(){}
}
