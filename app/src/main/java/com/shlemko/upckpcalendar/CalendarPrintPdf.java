package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.io.*;
import java.util.*;

/** Offline PDF editions using the application's calendar and lectionary. */
final class CalendarPrintPdf {
    static final int FULL=0, FLIP=1, WALL=2, CLASSIC=3, LIVES=4, A5=0, A4=1, A3=2, TWO_UP=3, A2=4, A1=5;
    static final class Options {
        final int year,month,mode,paper;
        final CalendarStyle style;
        final Locale locale;
        final boolean art,color;
        Options(int year,int month,int mode,int paper,CalendarStyle style,Locale locale,boolean art,boolean color){
            if(year<2||year>9998||month<0||month>12||mode<0||mode>LIVES||paper<0||paper>5||(paper==TWO_UP&&mode!=FLIP)
                    ||(mode==CLASSIC&&paper!=A2&&paper!=A1)
                    ||(mode==LIVES&&paper!=A5&&paper!=A4)
                    ||(mode==WALL&&month==0&&(paper==A5||paper==A4)))
                throw new IllegalArgumentException("Invalid print options");
            this.year=year;this.month=month;this.mode=mode;this.paper=paper;this.style=style;this.locale=locale;this.art=mode!=FULL&&mode!=LIVES&&art;this.color=color;
        }
        boolean en(){return "en".equals(locale.getLanguage());}
        int first(){return month==0?1:month;}
        int last(){return month==0?12:month;}
        int[] size(){
            if(paper==TWO_UP)return new int[]{595,842};
            int a=paper==A5?420:paper==A4?595:paper==A3?842:paper==A2?1191:1684;
            int b=paper==A5?595:paper==A4?842:paper==A3?1191:paper==A2?1684:2384;
            return mode==FULL||mode==LIVES?new int[]{a,b}:new int[]{b,a};
        }
    }
    private final Context ctx;
    private final CalendarData data;
    private final Options o;
    private final PdfDocument doc=new PdfDocument();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final TextPaint linePaint;
    private final Typeface serif,serifBold,sans=Typeface.create("sans-serif",Typeface.NORMAL),bold=Typeface.create("sans-serif",Typeface.BOLD);
    private final int ink,red,gold,shade,rule,w,h,wine,green,pale;
    private final LinkedHashSet<String> used=new LinkedHashSet<>();
    private final PrintDay[][] calendar=new PrintDay[12][];
    private PdfDocument.Page page;
    private Canvas c;
    private float y;
    private int n;
    private CalendarPrintPdf(Context ctx,CalendarData data,Options o){
        this.ctx=ctx;this.data=data;this.o=o;int[] size=o.size();w=size[0];h=size[1];
        linePaint=pdfTextPaint();
        serif=Typeface.createFromAsset(ctx.getAssets(),"fonts/NotoSerif-Regular.ttf");
        serifBold=Typeface.createFromAsset(ctx.getAssets(),"fonts/NotoSerif-Bold.ttf");
        ink=o.color?0xff302923:0xff333333;
        wine=o.color?0xff5b1b28:Color.BLACK;
        green=o.color?0xff52664b:0xff777777;
        pale=o.color?0xfff9f5ed:0xfff5f5f5;
        red=o.color?0xff60242d:Color.BLACK;
        gold=o.color?0xffa47b40:0xff777777;
        shade=o.color?0xfff2eadb:0xffeaeaea;
        rule=o.color?0xffd3c8b6:0xffc8c8c8;
    }
    /** Complete, already resolved and preflighted lives in the chosen language.
     * The provider preserves calendar order and deduplicates canonical article
     * identities within this date only. Every article includes the title at 0,
     * followed by all original paragraphs. No network or placeholder fallback. */
    interface LifeSource {
        List<List<String>> articles(ChurchDate date,CalendarData.Day record) throws IOException;
    }
    static void write(Context ctx,CalendarData data,Options o,OutputStream out)throws IOException{
        write(ctx,data,o,out,null);
    }
    static void write(Context ctx,CalendarData data,Options o,OutputStream out,LifeSource lives)throws IOException{
        if(o.mode==LIVES&&lives==null)throw new IOException(o.en()?"Complete lives are required for this edition.":"Для цього видання потрібні повні житія святих.");
        CalendarPrintPdf p=new CalendarPrintPdf(ctx,data,o);
        try{
            if(o.mode==FULL){p.full();p.begin();p.publicationPanel(0,0,p.w,p.h);}
            else if(o.mode==LIVES){p.lives(lives);p.begin();p.publicationPanel(0,0,p.w,p.h);}
            else if(o.mode==FLIP)p.flip();else if(o.mode==CLASSIC)p.classic();else p.wall();
            p.finish();p.doc.writeTo(out);
        }finally{p.finish();p.doc.close();}
    }
    private String tr(String uk,String en){return o.en()?en:uk;}
    private String month(int m){return o.en()?new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[m-1]:ChurchDate.MONTH_NAMES[m-1];}
    private String title(){return o.mode==FULL||o.mode==LIVES?tr("Православний богослужбовий календар","Orthodox Liturgical Calendar"):tr("Православний календар","Orthodox Calendar");}
    private String period(){return o.month==0?String.valueOf(o.year):month(o.month)+" "+o.year;}
    private String style(){return o.style==CalendarStyle.JULIAN?tr("Юліанський календар","Julian calendar"):o.style==CalendarStyle.REVISED_JULIAN?tr("Новоюліанський календар","Revised Julian calendar"):tr("Григоріанський календар","Gregorian calendar");}
    private String pascha(){return tr("Пасха Христова: ","Pascha: ")+ChurchDate.full(CalendarMath.fromJulianDayGregorian(o.style.pascha(o.year)),o.locale);}
    private String paschaCaption(){return tr("Пасха Христова · ","Pascha · ")+ChurchDate.full(CalendarMath.fromJulianDayGregorian(o.style.pascha(o.year)),o.locale);}
    private String author(){return tr("Уклав і розробив Василь Шлемко","Compiled and designed by Vasyl Shlemko");}
    
    /** A single immutable presentation snapshot per civil date, with explicit style and locale. */
    static final class PrintDay {
        final ChurchDate date;
        final CalendarData.Day record;
        final List<String> titles,commemorations;
        final boolean great,sunday;
        final TypikonRules.FastDegree fast;
        PrintDay(CalendarData data,ChurchDate date){
            this.date=date;record=date.record(data);
            titles=Collections.unmodifiableList(new ArrayList<>(CommemorationUi.titles(date,record)));
            LinkedHashSet<String> all=new LinkedHashSet<>(titles);
            all.addAll(record.saints);if(!record.note.isEmpty())all.add(record.note);
            commemorations=Collections.unmodifiableList(new ArrayList<>(all));
            great=DayAppearance.great(date);sunday=Math.floorMod(date.jdn,7)==6;
            fast=TypikonRules.fastingDegree(date.jdn,date.calendarStyle);
        }
    }
    static PrintDay resolve(CalendarData data,Options o,int month,int day){
        if(month<o.first()||month>o.last()||day<1||day>CalendarStyle.GREGORIAN.daysInMonth(o.year,month))
            throw new IllegalArgumentException("Day outside selected print period");
        return new PrintDay(data,new ChurchDate(CalendarMath.gregorianToJdn(o.year,month,day),o.style,o.locale));
    }
    private PrintDay item(int m,int d){
        if(calendar[m-1]==null)calendar[m-1]=new PrintDay[days(m)];
        PrintDay p=calendar[m-1][d-1];
        if(p==null)calendar[m-1][d-1]=p=resolve(data,o,m,d);
        return p;
    }
    private ChurchDate date(int m,int d){return item(m,d).date;}
    private int days(int m){return CalendarStyle.GREGORIAN.daysInMonth(o.year,m);}
    private void fill(float l,float t,float r,float b,int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawRect(l,t,r,b,paint);}
    private void line(float x,float y,float x2,float y2,int color){paint.setColor(color);paint.setStrokeWidth(.5f);c.drawLine(x,y,x2,y2,paint);}
    /** Eight-ended Orthodox cross, in vector geometry independent of fonts and artwork. */
    private void orthodoxCross(float cx,float top,float height,int color){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.SQUARE);
        float[][] segments={{0,.06f,0,.94f},{-.17f,.24f,.17f,.24f},{-.33f,.44f,.33f,.44f},{-.20f,.66f,.20f,.80f}};
        for(int layer=0;layer<2;layer++){
            p.setColor(layer==0?gold:color);p.setStrokeWidth(height*(layer==0?.097f:.073f));
            for(float[] s:segments)c.drawLine(cx+s[0]*height,top+s[1]*height,cx+s[2]*height,top+s[3]*height,p);
        }
    }
    private void sign(float x,float y,float r,int kind,int color){
        c.save();c.translate(x,y);c.scale(r,r);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(.10625f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        Path q=new Path();
        if(kind==0){
            q.moveTo(-1.5f,0);q.cubicTo(-.5f,-1,.5f,-.6f,1.3f,.75f);
            q.moveTo(-1.5f,0);q.cubicTo(-.5f,1,.5f,.6f,1.3f,-.75f);
            c.drawPath(q,p);p.setStyle(Paint.Style.FILL);c.drawCircle(-.95f,-.06f,.09f,p);
        }else if(kind==1){
            c.drawCircle(0,-.9f,.17f,p);c.drawLine(0,-.72f,0,.88f,p);c.drawLine(-.57f,-.28f,.57f,-.28f,p);
            q.moveTo(-.94f,.18f);q.cubicTo(-.9f,.83f,-.37f,1.1f,0,.88f);
            q.cubicTo(.37f,1.1f,.9f,.83f,.94f,.18f);
            q.moveTo(-1.13f,.48f);q.lineTo(-.94f,.18f);q.lineTo(-.62f,.44f);
            q.moveTo(.62f,.44f);q.lineTo(.94f,.18f);q.lineTo(1.13f,.48f);c.drawPath(q,p);
        }else if(kind==2){
            c.drawLine(0,-1.05f,0,1.05f,p);c.drawLine(-.75f,-.7f,.75f,.7f,p);
            c.drawLine(-.75f,.7f,.75f,-.7f,p);q.moveTo(0,-1.02f);q.cubicTo(.99f,-1.1f,.99f,-.21f,0,-.22f);c.drawPath(q,p);
        }else{
            q.moveTo(-2.4f,0);q.cubicTo(-1.6f,-.65f,-.8f,.65f,0,0);q.cubicTo(.8f,-.65f,1.6f,.65f,2.4f,0);c.drawPath(q,p);
            for(int s:new int[]{-1,1}){
                c.save();c.scale(s,1);
                Path leaf=new Path();leaf.moveTo(.85f,.1f);leaf.lineTo(.6f,-.4f);leaf.lineTo(.35f,-.52f);
                leaf.lineTo(.7f,-.65f);leaf.lineTo(.86f,-1.13f);leaf.lineTo(1.12f,-.77f);leaf.lineTo(1.53f,-.86f);
                leaf.lineTo(1.39f,-.48f);leaf.lineTo(1.67f,-.27f);leaf.lineTo(1.2f,-.25f);leaf.close();
                p.setStyle(Paint.Style.FILL);p.setColor(o.color?0xffedf0e5:0xffeeeeee);c.drawPath(leaf,p);
                p.setStyle(Paint.Style.STROKE);p.setColor(green);p.setStrokeWidth(.09375f);c.drawPath(leaf,p);
                p.setStrokeWidth(.075f);c.drawLine(.85f,.1f,.9f,-.88f,p);
                p.setColor(color);p.setStrokeWidth(.10625f);Path tendril=new Path();tendril.moveTo(1.5f,0);
                tendril.cubicTo(2,-.3f,2.15f,-.85f,1.82f,-.75f);tendril.cubicTo(1.58f,-.68f,1.8f,-.45f,1.93f,-.61f);
                c.drawPath(tendril,p);c.restore();
            }
            c.drawLine(0,0,0,.26f,p);p.setStrokeWidth(.075f);
            for(int j=0;j<3;j++)for(int k=0;k<3-j;k++){
                float gx=(k-(2-j)/2f)*.3f,gy=.36f+j*.28f;
                p.setStyle(Paint.Style.FILL);p.setColor(o.color?0xffe5c98f:0xffcccccc);c.drawCircle(gx,gy,.13f,p);
                p.setStyle(Paint.Style.STROKE);p.setColor(color);c.drawCircle(gx,gy,.13f,p);
            }
        }
        c.restore();
    }
    private void sacred(float x,float top,float height,int color,int side){
        orthodoxCross(x,top,height,wine);
        center("Α",x-height*.63f,top+height*.52f,height*.25f,side,serif);
        center("Ω",x+height*.63f,top+height*.52f,height*.25f,side,serif);
    }
    private void frieze(float left,float yy,float width,float radius){
        friezePattern(left,yy,width,radius,new int[]{3,0,3,1,3,2,3,0,3});
    }
    private void friezePattern(float left,float yy,float width,float radius,int[] seq){
        float step=width/seq.length,r=Math.min(radius,step/6);
        for(int i=0;i<seq.length;i++){
            float mid=left+(i+.5f)*step,half=r*(seq[i]==3?2.55f:1.75f);
            line(left+i*step+2,yy,mid-half,yy,gold);line(mid+half,yy,left+(i+1)*step-2,yy,gold);
            sign(mid,yy,r,seq[i],gold);
        }
    }
    private void manuscriptFrame(float width,float height,float inset){
        printFrame(width,height,inset,red);printFrame(width,height,inset+3,gold);
        float x=inset+12,yy=inset+9;
        for(float px:new float[]{x,width-x})for(float py:new float[]{yy,height-yy})sign(px,py,2.5f,3,gold);
    }
    private void monthRibbon(String name,float x,float top,float width,float height,float size){
        fill(x,top,x+width,top+height,red);
        float edge=Math.min(2,height*.13f);
        line(x+2,top+edge,x+width-2,top+edge,gold);
        line(x+2,top+height-edge,x+width-2,top+height-edge,gold);
        float inset=Math.min(width*.10f,height*.80f),mark=Math.min(height*.43f,12);
        float insideTop=top+edge+.25f,insideHeight=height-2*edge-.5f;
        float safeY=Math.min(1.15f,insideHeight*.14f);
        inkCenter("Α",x,insideTop,2*inset,insideHeight,mark,1,safeY,Color.WHITE,serif);
        inkCenter("Ω",x+width-2*inset,insideTop,2*inset,insideHeight,mark,1,safeY,Color.WHITE,serif);
        inkCenter(name,x+inset+mark+2,insideTop,width-2*inset-2*mark-4,insideHeight,
            size,.5f,safeY,Color.WHITE,serifBold);
    }
    private void printFrame(float width,float height,float inset,int color){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(.65f);
        c.drawRect(inset,inset,width-inset,height-inset,p);
    }
    /**
     * Android's PDF canvas records the shaped positions, including hinted
     * integer advances. At small sizes the old flags put 4.83 pt digits
     * 4 pt apart, so the embedded outlines really overlapped in readers.
     * Keep fractional advances for both measuring and drawing; do not
     * rasterize text or add arbitrary tracking.
     */
    private TextPaint pdfTextPaint(){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.LINEAR_TEXT_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        p.setHinting(Paint.HINTING_OFF);
        p.setTextLocale(o.locale);
        return p;
    }
    private void type(TextPaint p,Typeface face,float size,int color){
        p.setTypeface(face);p.setTextSize(size);p.setColor(color);
    }
    private float measure(String s,float size,Typeface f){
        type(linePaint,f,size,ink);
        return linePaint.measureText(s);
    }
    private void text(String s,float x,float y,float size,int color,Typeface f){
        type(linePaint,f,size,color);
        c.drawText(s,x,y,linePaint);
    }
    private void center(String s,float x,float y,float size,int color,Typeface f){
        text(s,x-measure(s,size,f)/2,y,size,color,f);
    }
    private void fitCenter(String s,float x,float y,float size,float width,int color,Typeface f){
        float measured=measure(s,size,f);
        if(measured>width&&measured>0)size*=width/measured;
        center(s,x,y,size,color,f);
    }
    private final Path textOutline=new Path();
    private RectF glyphInk(String value,float size,Typeface face){
        type(linePaint,face,size,ink);
        textOutline.rewind();
        linePaint.getTextPath(value,0,value.length(),0,0,textOutline);
        RectF bounds=new RectF();
        textOutline.computeBounds(bounds,true);
        return bounds;
    }
    /**
     * Fit the shaped ink, not a fixed baseline. The whole row shares one
     * baseline so letters with ascenders and descenders do not jump. Paths
     * are only measured: real, selectable text is still sent to PdfDocument.
     */
    private void inkBand(String[] names,float x,float top,float width,float height,float size,
            float padX,float padY,int color,int lastColor,Typeface face){
        if(width<=2*padX||height<=2*padY)return;
        float column=width/names.length,lo=0,hi=0;
        RectF[] boxes=new RectF[names.length];
        for(int attempt=0;attempt<3;attempt++){
            lo=Float.POSITIVE_INFINITY;hi=Float.NEGATIVE_INFINITY;
            float widest=0;
            for(int i=0;i<names.length;i++){
                RectF bounds=glyphInk(names[i],size,face);
                boxes[i]=bounds;
                lo=Math.min(lo,bounds.top);hi=Math.max(hi,bounds.bottom);
                widest=Math.max(widest,bounds.width());
            }
            if(widest<=0||hi<=lo)return;
            float shrink=Math.min((column-2*padX)/widest,(height-2*padY)/(hi-lo));
            if(shrink>=.9999f||attempt==2)break;
            size*=shrink*.995f;
        }
        float baseline=top+(height-lo-hi)/2;
        for(int i=0;i<names.length;i++)
            text(names[i],x+(i+.5f)*column-boxes[i].centerX(),baseline,size,
                i+1==names.length?lastColor:color,face);
    }
    private void inkCenter(String name,float x,float top,float width,float height,float size,
            float padX,float padY,int color,Typeface face){
        inkBand(new String[]{name},x,top,width,height,size,padX,padY,color,color,face);
    }
    private StaticLayout layout(String s,int width,float size,int color,Typeface f){
        return paragraph(s,width,size,color,f,1.12f);
    }
    private StaticLayout paragraph(String s,int width,float size,int color,Typeface f,float spacing){
        TextPaint p=pdfTextPaint();type(p,f,size,color);
        return StaticLayout.Builder.obtain(s,0,s.length(),p,Math.max(1,width))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).setLineSpacing(0,spacing).build();
    }
    private void draw(StaticLayout l,float x,float top){c.save();c.translate(x,top);l.draw(c);c.restore();}
    private void begin(){if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");finish();page=doc.startPage(new PdfDocument.PageInfo.Builder(w,h,++n).create());c=page.getCanvas();fill(0,0,w,h,Color.WHITE);}
    private void finish(){if(page!=null){doc.finishPage(page);page=null;c=null;}}
    private void flowPage(){
        begin();float mid=w/2f;
        line(28,25,mid-12,25,gold);line(mid+12,25,w-28,25,gold);
        sign(mid,25,4.4f,new int[]{3,0,1,2}[((Math.max(2,n)-2)/24)%4],gold);
        fill(52,20,74,30,Color.WHITE);fill(w-74,20,w-52,30,Color.WHITE);
        sign(63,25,4,n%2==0?0:1,gold);sign(w-63,25,4,n%2==0?2:3,gold);
        line(28,h-26,w-28,h-26,rule);
        center(String.valueOf(n),mid,h-12,9,ink,serif);y=39;
    }
    private void flow(String s,float size,int color,Typeface font){
        if(s==null||s.trim().isEmpty())return;
        StaticLayout l=layout(s,w-56,size,color,font);
        for(int first=0;first<l.getLineCount();){
            if(y+size*1.5f>h-32)flowPage();
            int last=first,top=l.getLineTop(first);
            while(last<l.getLineCount()&&y+l.getLineBottom(last)-top<=h-32)last++;
            if(last==first){flowPage();continue;}
            int height=l.getLineBottom(last-1)-top;
            c.save();c.clipRect(28,y,w-28,y+height);c.translate(28,y-top);l.draw(c);c.restore();
            y+=height+3;first=last;
        }
    }
    private void heading(String s,float size){if(y+size*3>h-32)flowPage();flow(s,size,red,bold);}
    private void full(){
        bookCover();flowPage();heading(tr("Річне коло свят","Annual cycle of feasts"),22);flow(style(),12,ink,serif);flow(pascha(),13,red,bold);
        heading(tr("Свята та пам’ятні дні","Feasts and commemorations"),14);
        for(FeastCalculator.Event e:FeastCalculator.events(o.style,o.year)){
            int[] d=CalendarMath.fromJulianDayGregorian(e.jdn);
            if(d[0]==o.year&&(o.month==0||d[1]==o.month))flow(ChurchDate.format(d,o.locale)+" — "+(o.en()?e.en:e.uk),11,ink,sans);
        }
        for(int m=o.first();m<=o.last();m++){
            flowPage();
            monthRibbon(month(m)+" "+o.year,28,y,w-56,28,20);
            y+=34;
            for(int d=1;d<=days(m);d++){
                PrintDay p=item(m,d);ChurchDate day=p.date;
                if(y+52>h-32)flowPage();line(28,y,w-28,y,rule);y+=6;
                flow(ChurchDate.full(day.civil,o.locale)+" · "+day.weekday(),14,p.great||p.sunday?red:ink,bold);
                if(!Arrays.equals(day.civil,day.old))flow(ChurchDate.full(day.old,o.locale)+" · "+style(),9,ink,sans);
                for(String name:p.commemorations)flow(name,11,ink,serif);
                LiturgicalDetails.collect(ctx,day,new LiturgicalDetails.Sink(){
                    public void heading(String s){CalendarPrintPdf.this.heading(s,11);}
                    public void add(String s){flow(s,10,ink,sans);}
                });y+=7;
            }
        }
    }
    // The ordinary FULL edition above remains unchanged. The full-lives
    // edition has a separate paginator: no clipped duplicate paragraph text
    // is emitted outside the visible page (important for search/copy/print).
    private ChurchDate runningDay;
    private float lifeSize(){return o.paper==A4?12:11;}
    private void lifeContinuationPage(){
        flowPage();
        if(runningDay!=null){
            fitCenter(ChurchDate.full(runningDay.civil,o.locale)+tr(" · продовження"," · continued"),
                    w/2f,y+8,9,w-56,red,serif);
            y+=16;
        }
    }
    private StaticLayout lifeLayout(String s,float size,int color,Typeface font,float spacing){
        return paragraph(s,w-56,size,color,font,spacing);
    }
    private void lifeFlow(String s,float size,int color,Typeface font,float spacing,float gap){
        if(s==null||s.trim().isEmpty())return;
        StaticLayout whole=lifeLayout(s,size,color,font,spacing);
        int count=whole.getLineCount();
        for(int first=0;first<count;){
            // Choose a complete visible line range. Each piece is measured
            // again as a standalone layout and drawn only once on this page.
            if(y+size*1.60f>h-32)lifeContinuationPage();
            int top=whole.getLineTop(first),last=first;
            while(last<count&&y+whole.getLineBottom(last)-top<=h-32)last++;
            if(last==first){lifeContinuationPage();continue;}
            // Avoid a lone line at the foot or head of a continued paragraph.
            if(last<count&&last-first==1){lifeContinuationPage();continue;}
            if(count-last==1&&last-first>2)last--;
            StaticLayout visible=null;
            while(last>first){
                if(first==0&&last==count)visible=whole;
                else{
                    int start=whole.getLineStart(first);
                    int end=last==count?s.length():whole.getLineStart(last);
                    // Only boundary whitespace is suppressed; the entire
                    // non-whitespace source span is preserved in sequence.
                    while(end>start&&Character.isWhitespace(s.charAt(end-1)))end--;
                    visible=lifeLayout(s.substring(start,end),size,color,font,spacing);
                }
                if(y+visible.getHeight()<=h-32)break;
                last--;visible=null;
            }
            if(visible==null){
                // A normal line cannot exceed a fresh A5/A4 page. A broken
                // backend must fail, rather than loop or truncate its text.
                if(y<70)throw new IllegalStateException("Printed life line exceeds page");
                lifeContinuationPage();continue;
            }
            draw(visible,28,y);
            y+=visible.getHeight();first=last;
            if(first<count)lifeContinuationPage();
            else y+=gap;
        }
    }
    private void lifeHeading(String s,float size,int color,Typeface font,float reserve){
        StaticLayout l=lifeLayout(s,size,color,font,1.12f);
        if(y+l.getHeight()+reserve>h-32)lifeContinuationPage();
        lifeFlow(s,size,color,font,1.12f,4);
    }
    private void lives(LifeSource source)throws IOException{
        bookCover();flowPage();
        lifeHeading(tr("Річне коло свят","Annual cycle of feasts"),22,red,bold,20);
        lifeFlow(style(),12,ink,serif,1.12f,3);
        lifeFlow(pascha(),13,red,bold,1.12f,4);
        lifeHeading(tr("Свята та пам’ятні дні","Feasts and commemorations"),14,red,bold,16);
        for(FeastCalculator.Event e:FeastCalculator.events(o.style,o.year)){
            int[] d=CalendarMath.fromJulianDayGregorian(e.jdn);
            if(d[0]==o.year&&(o.month==0||d[1]==o.month))
                lifeFlow(ChurchDate.format(d,o.locale)+" — "+(o.en()?e.en:e.uk),11,ink,sans,1.12f,3);
        }
        for(int m=o.first();m<=o.last();m++){
            runningDay=null;flowPage();
            monthRibbon(month(m)+" "+o.year,28,y,w-56,28,20);y+=34;
            for(int d=1;d<=days(m);d++){
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");
                PrintDay p=item(m,d);ChurchDate day=p.date;
                List<List<String>> articles=source.articles(day,p.record);
                if(articles==null||articles.isEmpty())
                    throw new IOException(tr("Немає повних житій на ","No complete lives for ")+ChurchDate.full(day.civil,o.locale));
                // A new day never receives the previous day's running heading.
                runningDay=null;
                if(y+82>h-32)flowPage();
                runningDay=day;
                line(28,y,w-28,y,rule);y+=6;
                lifeHeading(ChurchDate.full(day.civil,o.locale)+" · "+day.weekday(),o.paper==A4?17:14,
                        p.great||p.sunday?red:ink,bold,25);
                if(!Arrays.equals(day.civil,day.old))
                    lifeFlow(ChurchDate.full(day.old,o.locale)+" · "+style(),9,ink,sans,1.10f,3);
                for(String name:p.commemorations)lifeFlow(name,11,ink,serif,1.12f,3);
                LiturgicalDetails.collect(ctx,day,new LiturgicalDetails.Sink(){
                    public void heading(String s){lifeHeading(s,11,red,bold,16);}
                    public void add(String s){lifeFlow(s,10,ink,sans,1.12f,3);}
                });
                y+=7;
                lifeHeading(tr("Житія святих","Lives of Saints"),o.paper==A4?16:14,red,serifBold,36);
                for(List<String> article:articles){
                    if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");
                    if(article==null||article.size()<2)
                        throw new IOException(tr("Неповне житіє на ","Incomplete life for ")+ChurchDate.full(day.civil,o.locale));
                    for(String part:article)
                        if(part==null||part.trim().isEmpty())
                            throw new IOException(tr("Неповне житіє на ","Incomplete life for ")+ChurchDate.full(day.civil,o.locale));
                    lifeHeading(article.get(0),o.paper==A4?13:12,wine,serifBold,lifeSize()*3.5f);
                    for(int i=1;i<article.size();i++)
                        lifeFlow(article.get(i),lifeSize(),ink,serif,1.16f,4.5f);
                    y+=4;
                }
                y+=8;runningDay=null;
            }
        }
    }
    private void bookCover(){
        begin();
        c.save();c.scale(w/420f,h/595f);
        printFrame(420,595,13,wine);printFrame(420,595,16,gold);
        int[] seq={3,0,3,1,3,2,3};
        friezePattern(30,27,360,6,seq);friezePattern(30,568,360,6,seq);
        sacred(210,52,76,wine,gold);
        String[] lines=o.en()?new String[]{"ORTHODOX","LITURGICAL","CALENDAR"}:
            new String[]{"ПРАВОСЛАВНИЙ","БОГОСЛУЖБОВИЙ","КАЛЕНДАР"};
        for(int i=0;i<3;i++)fitCenter(lines[i],210,181+i*39,27,360,wine,serifBold);
        line(66,281,354,281,gold);
        fitCenter(period(),210,365,66,360,wine,serifBold);
        fitCenter(style(),210,408,16,360,ink,serif);
        fitCenter(o.mode==LIVES?tr("Місяцеслов · читання · устав · житія святих","Menologion · readings · rubrics · lives of saints"):
                tr("Місяцеслов · читання · богослужбовий устав","Menologion · readings · liturgical rubrics"),210,492,11,360,ink,serif);
        c.restore();
    }
    /** Only separately reviewed print artwork is eligible. Never substitute app thumbnails. */
    private final Map<String,Boolean> artworkAvailability=new HashMap<>();
    private boolean artworkAvailable(String id){
        if(id==null||!o.art)return false;
        Boolean available=artworkAvailability.get(id);
        if(available==null){
            available=PrintArtwork.available(ctx,id);
            artworkAvailability.put(id,available);
        }
        return available;
    }
    private String monthArt(int m){
        if(!o.art)return null;
        String best=null;int priority=0;
        for(int d=1;d<=days(m);d++){
            ChurchDate day=date(m,d);
            for(String id:new String[]{PrintArtwork.movableSubject(day),PrintArtwork.fixedSubject(day)}){
                int rank=PrintArtwork.priority(id);
                if(rank>priority&&unrestrictedArtwork(id)&&artworkAvailable(id)){
                    best=id;priority=rank;
                }
            }
            if(priority==100)break;
        }
        // In distant calendar years no approved feast may fall in a civil month.
        // Use the central Resurrection icon as a thematic illustration, not a date claim.
        return best!=null?best:requireArtwork("pascha");
    }
    // Standalone calendars must not require a technical attribution page.
    // Keep all approved assets for the app, but select only PD/CC0 for print.
    private boolean unrestrictedArtwork(String id){
        if(id==null)return false;
        String[] sources=PrintCredits.forSubject(id);
        if(sources.length==0)return false;
        for(String source:sources){
            String line=source.split("\\n",-1)[0];
            if(!line.endsWith("Public domain")&&!line.endsWith("CC0"))return false;
        }
        return true;
    }
    private String requireArtwork(String id){
        if(!unrestrictedArtwork(id)||!artworkAvailable(id))throw new IllegalStateException("Missing unrestricted approved print artwork: "+id);
        return id;
    }
    private void ornament(float cx,float yy,float width){
        frieze(cx-width/2,yy,width,Math.min(4,width/100f));
    }
    private RectF image(String id,float x,float top,float width,float height){
        Bitmap source=PrintArtwork.decode(ctx,id);
        if(source==null)throw new IllegalStateException("Cannot decode approved print artwork: "+id);
        Bitmap reduced=null,monochrome=null;
        try{
            Matrix transform=new Matrix();c.getMatrix(transform);
            float[] basis={1,0,0,1};transform.mapVectors(basis);
            float sx=(float)Math.hypot(basis[0],basis[1]),sy=(float)Math.hypot(basis[2],basis[3]);
            float scale=Math.min((width-8)/source.getWidth(),(height-8)/source.getHeight());
            float bw=source.getWidth()*scale,bh=source.getHeight()*scale;
            // Export only the pixels useful at the physical print size. Never alter approved assets.
            float dpi=o.mode==FLIP?160f:180f;
            float factor=Math.min(1f,Math.max(bw*sx*dpi/(72f*source.getWidth()),bh*sy*dpi/(72f*source.getHeight())));
            int maxSide=o.mode==FLIP?800:1400;
            factor=Math.min(factor,maxSide/(float)Math.max(source.getWidth(),source.getHeight()));
            int rw=Math.max(1,Math.round(source.getWidth()*factor)),rh=Math.max(1,Math.round(source.getHeight()*factor));
            reduced=Bitmap.createScaledBitmap(source,rw,rh,true);
            float l=x+(width-bw)/2,t=top+(height-bh)/2;
            fill(l-3,t-3,l+bw+3,t+bh+3,gold);
            fill(l-1,t-1,l+bw+1,t+bh+1,o.color?0xfffaf6ec:Color.WHITE);
            Bitmap printable=reduced;
            if(!o.color){
                // Materialize grayscale before PDF encoding; do not depend on PDF backend filters.
                monochrome=Bitmap.createBitmap(rw,rh,Bitmap.Config.ARGB_8888);
                ColorMatrix matrix=new ColorMatrix();matrix.setSaturation(0);
                Paint grayPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
                grayPaint.setColorFilter(new ColorMatrixColorFilter(matrix));
                new Canvas(monochrome).drawBitmap(reduced,0,0,grayPaint);
                printable=monochrome;
            }
            c.drawBitmap(printable,null,new RectF(l,t,l+bw,t+bh),paint);
            used.add(id);
            return new RectF(l,t,l+bw,t+bh);
        }finally{
            paint.setColorFilter(null);
            if(monochrome!=null)monochrome.recycle();
            if(reduced!=null&&reduced!=source)reduced.recycle();
            source.recycle();
        }
    }
    private void grid(int m,float x,float top,float width,float height,boolean compact){
        String[] week=o.en()?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
        int offset=Math.floorMod(date(m,1).jdn,7);
        int rows=(offset+days(m)+6)/7;
        float cw=width/7f,header=compact?Math.max(15,Math.min(24,cw*.48f)):23,ch=(height-header)/rows;
        fill(x,top,x+width,top+header,o.color?0xfff7f1e4:0xffeeeeee);
        inkBand(week,x,top,width,header,Math.min(compact?11:13,cw*.39f),1,1.35f,ink,red,bold);
        line(x,top+header,x+width,top+header,rule);
        for(int d=1;d<=days(m);d++){
            PrintDay p=item(m,d);ChurchDate day=p.date;int pos=offset+d-1,col=pos%7,row=pos/7;float l=x+col*cw,t=top+header+row*ch;
            TypikonRules.FastDegree fast=p.fast;
            if(fast!=TypikonRules.FastDegree.FREE&&fast!=TypikonRules.FastDegree.SPECIAL)fill(l+.5f,t+.5f,l+cw-.5f,t+ch-.5f,shade);
            if(fast==TypikonRules.FastDegree.SPECIAL)text("*",l+1,t+6,6,ink,bold);
            boolean feast=p.great;
            boolean dual=!Arrays.equals(day.old,day.civil);
            float upper=ch*(dual?.625f:1f);
            float topInset=Math.min(3.5f,ch*.095f),clearance=Math.min(1.2f,ch*.042f);
            inkCenter(String.valueOf(d),l,t+topInset,cw,upper-topInset,
                Math.min(compact?Math.max(15,w/65f):32,Math.min(cw*.68f,ch*.56f)),1,clearance,feast||col==6?red:ink,bold);
            if(dual)
                inkCenter(day.old[2]+"."+day.old[1],l,t+upper,cw,ch-upper,
                    Math.min(compact?Math.max(8,w/125f):12,ch*.26f),1,clearance,ink,sans);
            if(feast)fill(l+cw-4,t+2,l+cw-1,t+5,red);
            line(l,t+ch,l+cw,t+ch,rule);
        }
    }
    private String legend(){return tr("Малі дати — церковний стиль  ·  Затінення — піст  ·  * особливий устав","Small dates: church calendar  ·  Shading: fast  ·  * special rule");}
    private String panelLegend(int m){
        // A single month has no annual cover to identify the selected style.
        if(o.month==0)return legend();
        for(int day=1;day<=days(m);day++){
            ChurchDate p=date(m,day);
            if(!Arrays.equals(p.old,p.civil))return style()+"  ·  "+legend();
        }
        return style()+"  ·  "+tr("Затінення — піст  ·  * особливий устав","Shading: fast  ·  * special rule");
    }
    private void panel(int m,float ox,float oy,float pw,float ph,boolean illustration){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        // Reserve the upper 20 pt for binding and keep the heading below it.
        manuscriptFrame(595,420,8);
        sign(297.5f,20,4.8f,3,gold);
        sign(105,19,4.8f,0,gold);sign(190,19,4.8f,3,gold);sign(405,19,4.8f,3,gold);sign(490,19,4.8f,1,gold);
        monthRibbon(month(m).toUpperCase(o.locale)+" · "+o.year,20,30,555,32,23);
        String a=illustration?monthArt(m):null;
        float gx=a==null?25:220;
        if(a!=null){
            String name=PrintArtwork.title(a,o.en());
            StaticLayout cap=layout(name,182,11,red,serif);
            float imageH=220-cap.getHeight();
            image(a,25,75,182,imageH);
            draw(cap,25,75+imageH+5);
        }
        grid(m,gx,75,570-gx,223,false);ornament(297.5f,312,544);
        ArrayList<String> feasts=new ArrayList<>();
        for(int d=1;d<=days(m);d++){
            PrintDay p=item(m,d);
            if(p.great)feasts.add(String.format(Locale.ROOT,"%02d  ",d)+String.join(" · ",p.titles));
        }
        // Only great feasts are listed below the date grid, without cutting names.
        if(feasts.isEmpty()){
            for(int d=1;d<=days(m);d++){
                PrintDay p=item(m,d);ChurchDate day=p.date;
                if(a!=null&&(Objects.equals(PrintArtwork.fixedSubject(day),a)||Objects.equals(PrintArtwork.movableSubject(day),a))){
                    feasts.add(String.format(Locale.ROOT,"%02d  ",d)+PrintArtwork.title(a,o.en()));break;
                }
            }
        }
        float fs=11;int[] columns=new int[feasts.size()];float[] positions=new float[feasts.size()];
        for(;;){
            float[] tops={322,322,322};boolean fits=true;
            for(int i=0;i<feasts.size();i++){
                int col=0;for(int j=1;j<3;j++)if(tops[j]<tops[col])col=j;
                StaticLayout l=layout(feasts.get(i),176,fs,ink,serif);
                columns[i]=col;positions[i]=tops[col];tops[col]+=l.getHeight()+3;
                if(tops[col]>393)fits=false;
            }
            if(fits)break;
            if(fs<=7)throw new IllegalArgumentException("Great feast list exceeds flip calendar layout");
            fs-=.5f;
        }
        for(int i=0;i<feasts.size();i++)draw(layout(feasts.get(i),176,fs,ink,serif),20+columns[i]*187,positions[i]);
        fitCenter(panelLegend(m),297.5f,400,9,540,ink,serif);
        c.restore();
    }
    private void cover(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        String a=o.art?requireArtwork("pascha"):null;
        printFrame(595,420,13,wine);printFrame(595,420,16,gold);
        int[] seq={3,0,3,1,3,2,3};
        friezePattern(30,27,535,6.5f,seq);friezePattern(30,393,535,6.5f,seq);
        if(a!=null){
            image(a,28,45,242,289);
            fitCenter(PrintArtwork.title(a,o.en()),149,347,12,230,wine,serifBold);
            fitCenter(paschaCaption(),149,363,10.6f,230,wine,serif);
        }
        float mid=a==null?297.5f:421,width=a==null?495:272;
        sacred(mid,55,55,wine,gold);
        String[] lines=o.en()?new String[]{"ORTHODOX","CALENDAR"}:new String[]{"ПРАВОСЛАВНИЙ","КАЛЕНДАР"};
        for(int i=0;i<lines.length;i++)fitCenter(lines[i],mid,158+i*35,24,width,wine,serifBold);
        line(mid-125,212,mid+125,212,gold);
        fitCenter(period(),mid,290,59,width,wine,serifBold);
        fitCenter(style(),mid,326,14,width,ink,serif);
        if(a==null)fitCenter(paschaCaption(),mid,354,13,width,wine,serif);
        else friezePattern(307,347,228,2.5f,new int[]{3,3,3,3,3,3,3});
        c.restore();
    }
    private void flip(){
        int slot=0;boolean two=o.paper==TWO_UP;int count=o.last()-o.first()+1+(o.month==0?2:1);
        for(int i=0;i<count;i++){
            if(!two||slot==0)begin();
            float ph=two?420:h,oy=two?slot*421:0;
            if(o.month==0&&i==0)cover(0,oy,w,ph);
            else if(i==count-1)publicationPanel(0,oy,w,ph);
            else panel(o.first()+i-(o.month==0?1:0),0,oy,w,ph,true);
            if(two&&slot==0){line(12,421,w-12,421,rule);slot=1;}else{finish();slot=0;}
        }
        finish();
    }
    /** Single title above the calendar, one central emblem inside the content. */
    private void posterHeading(float margin,float header){
        float s=o.mode==CLASSIC?w/1684f:w/1191f,mid=w/2f;
        frieze(30*s,24*s,w-60*s,6*s);
        fitCenter(title().toUpperCase(o.locale)+" · "+period(),mid,68*s,
            (o.mode==CLASSIC?36:31)*s,w-90*s,wine,serifBold);
        fitCenter(style(),mid,86*s,14*s,w-56*s,ink,serif);
        line(28*s,94*s,w-28*s,94*s,gold);
    }
    /** Original Refined reference coordinates; only text/date content is dynamic. */
    private void referencePaschalCenter(float x,float width,float top,float split,boolean classic,boolean art){
        float s=classic?w/1684f:w/1191f,mid=x+width/2;
        float crossH=Math.min((classic?85:48)*s,width*.33f),crossY=top+(classic?9:5)*s;
        sacred(mid,crossY,crossH,wine,gold);
        float sideInset=Math.min((classic?22:33)*s,width*.085f),ornamentR=Math.min(7*s,width*.026f);
        sign(x+sideInset,crossY+crossH*(classic?.59f:.55f),ornamentR,3,gold);
        sign(x+width-sideInset,crossY+crossH*(classic?.59f:.55f),ornamentR,3,gold);
        float imageTop=crossY+crossH+(classic?12:9)*s,imageBottom=split-(classic?69:46)*s;
        if(art){
            // The original sample has a 7 pt inset on either side and centered aspect-preserving art.
            RectF bounds=image("pascha",x+7*s-4,imageTop-4,width-14*s+8,imageBottom-imageTop+8);
            float capY=bounds.bottom+23*s;
            fitCenter(PrintArtwork.title("pascha",o.en()),mid,capY,(classic?20:16)*s,width-6*s,wine,serifBold);
            fitCenter(paschaCaption(),mid,capY+(classic?21:16)*s,(classic?14:12)*s,width-6*s,wine,serif);
        }else fitCenter(paschaCaption(),mid,split-26*s,(classic?14:12)*s,width-6*s,wine,serif);
    }
    private void wall(){
        begin();
        float margin=w*(40f/1191),header=w*(94f/1191),footer=Math.max(h*.075f,60f);
        printFrame(w,h,8*w/1191f,wine);printFrame(w,h,12*w/1191f,gold);
        posterHeading(margin,header);
        float top=o.month==0?106*w/1191f:header+margin*.25f,bottom=o.month==0?775*h/842f:h-footer;
        String a=o.month==0?(o.art?requireArtwork("pascha"):null):monthArt(o.month);
        boolean illustrated=a!=null;
        float gap=o.month==0?13*w/1191f:w*.012f;
        float artW=illustrated?(o.month==0?293*w/1191f:w*.32f):0;
        float usableW=w-2*margin-artW-(illustrated?2*gap:0);
        if(o.month==0){
            int cols=illustrated?3:4,rows=12/cols;
            float cw=usableW/cols,ch=(bottom-top-gap)/rows;
            for(int m=1;m<=12;m++){
                int col=(m-1)%cols,row=(m-1)/cols;
                if(illustrated){col=(m-1)%2;row=(m-1)%6/2;cw=usableW/4f;ch=(bottom-top-gap)/3f;}
                float x=margin+col*cw,yy=top+row*ch;
                if(illustrated&&m>6)x+=2*cw+artW+2*gap;
                monthRibbon(month(m).toUpperCase(o.locale),x+gap*.25f,yy,cw-gap*.5f,ch*.12f,Math.min(cw*.082f,19));
                grid(m,x+gap*.25f,yy+ch*.14f,cw-gap*.5f,ch*.81f,true);
            }
            if(illustrated){
                float cx=margin+usableW/2+gap,span=bottom-top;
                float split=510*h/842f;
                referencePaschalCenter(cx,artW,top,split,false,true);
                referenceFastingPanel(cx,split+4*w/1191f,artW,bottom-split-4*w/1191f,false,w/1191f);
            }
        }else{
            if(illustrated){
                sacred(margin+artW/2,top+4,Math.min(artW*.20f,54),red,gold);
                image(a,margin,top+Math.min(artW*.20f,54)+12,artW,bottom-top-gap-Math.min(artW*.20f,54)-12);
            }
            float gx=margin+(illustrated?artW+2*gap:0);
            float ribbonH=Math.min(38,(bottom-top-gap)*.10f);
            monthRibbon(month(o.month).toUpperCase(o.locale),gx,top,usableW,ribbonH,Math.min(24,ribbonH*.60f));
            grid(o.month,gx,top+ribbonH+gap*.3f,usableW,bottom-top-gap-ribbonH-gap*.3f,false);
        }
        line(margin,bottom,w-margin,bottom,gold);
        fitCenter(legend(),w/2f,o.month==0?798*h/842f:bottom+footer*.19f,8*w/1191f,w-2*margin,ink,serif);
        posterFooter(bottom,footer,margin,bottom+footer*.35f,footer*.60f);
        finish();
    }
    /** Colophon: language-specific, separate safe footer zones. */
    private String contacts(){return "drvasylshlemko@gmail.com · drshlemko.com";}
    private void authorBlock(float x,float top,float width,float size,int color){
        fitCenter(author(),x,top+size,size,width,color,serif);
        fitCenter(contacts(),x,top+size*2.35f,size*.81f,width,color,sans);
    }
    private void posterFooter(float bottom,float footer,float margin,float authorTop,float authorHeight){
        float s=o.mode==CLASSIC?w/1684f:w/1191f;
        float baseline=o.month==0?(o.mode==CLASSIC?(o.paper==A1?1612.5f:1150f):812*h/842f):bottom+footer*.48f;
        fitCenter(author(),w/2f,baseline,(o.mode==CLASSIC?11:8)*s,w-4*margin,ink,serif);
        fitCenter(contacts(),w/2f,baseline+(o.mode==CLASSIC?14:12)*s,(o.mode==CLASSIC?9:7)*s,w-4*margin,ink,serif);
    }
    private void publicationPanel(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);
        float mid=pw/2f;
        printFrame(pw,ph,13,wine);printFrame(pw,ph,16,gold);
        int[] seq={3,0,3,1,3,2,3};
        friezePattern(30,27,pw-60,pw>ph?6.5f:6,seq);
        friezePattern(30,ph-27,pw-60,pw>ph?6.5f:6,seq);
        sign(mid,pw>ph?62.5f:88.5f,pw>ph?9:11,2,gold);
        fitCenter(paschaCaption(),mid,ph*.26f,18,pw-60,wine,serifBold);
        float x=pw*.18f,top=ph*.32f,width=pw*.64f,height=ph*.41f;
        bookFastingPanel(x,top,width,height);
        friezePattern(pw*.22f,ph*.78f,pw*.56f,2.5f,new int[]{3,3,3,3,3,3,3});
        fitCenter(author(),mid,ph*.85f,12,pw-60,ink,serif);
        fitCenter(contacts(),mid,ph*.89f,9.7f,pw-60,ink,sans);
        c.restore();
    }
    private void bookFastingPanel(float x,float top,float width,float height){
        float mid=x+width/2,pad=width*.055f,header=height*.17f;
        fill(x,top,x+width,top+height,pale);
        Paint frame=new Paint(Paint.ANTI_ALIAS_FLAG);frame.setColor(gold);frame.setStyle(Paint.Style.STROKE);frame.setStrokeWidth(1);
        c.drawRect(x,top,x+width,top+height,frame);frame.setStrokeWidth(.45f);
        c.drawRect(x+3,top+3,x+width-3,top+height-3,frame);
        fill(x+5,top+5,x+width-5,top+header,wine);
        inkCenter(tr("БАГАТОДЕННІ ПОСТИ","MULTI-DAY FASTS"),x+5,top+5,width-10,header-5,
            Math.min(width*.074f,height*.07f),pad,1.35f,Color.WHITE,serifBold);
        String[] names=o.en()?new String[]{"Great Lent and Holy Week","Apostles’ Fast","Dormition Fast","Nativity Fast"}:new String[]{"Великий піст і Страсний тиждень","Петрів піст","Успенський піст","Різдвяний піст"};
        float step=(height-header-10)/4;
        for(int i=0;i<names.length;i++){
            float yy=top+header+5+i*step;
            if(i>0)line(x+pad,yy,x+width-pad,yy,gold);
            fitCenter(names[i],mid,yy+step*.36f,Math.min(width*.066f,step*.27f),width-2*pad,ink,serif);
            fitCenter(fastingRanges(i),mid,yy+step*.76f,Math.min(width*.075f,step*.31f),width-2*pad,wine,serifBold);
        }
    }
    private void classic(){
        begin();
        float s=w/1684f,margin=28*s,header=94*s,footer=Math.max(h*.065f,62f);
        int frame=o.color?0xff792c32:ink,blue=red;
        // Fine double border and a single traditional cross; no crowded repeating motifs.
        printFrame(w,h,8*s,wine);printFrame(w,h,12*s,gold);
        posterHeading(margin,header);
        float top=o.month==0?(o.paper==A1?140:100):header+margin*.4f;
        float bottom=o.month==0?(o.paper==A1?1555:1111):h-footer,usableW=w-2*margin,usableH=bottom-top;
        if(o.month==0){
            annualClassic(margin,top,usableW,usableH,blue);
        }else{
            float gap=margin*.5f;
            String a=monthArt(o.month);
            boolean illustrated=a!=null;
            float artW=illustrated?usableW*.22f:0,col=(usableW-artW-(illustrated?3:2)*gap)/3f;
            for(int i=0;i<3;i++){
                int first=i*11+1,last=Math.min(days(o.month),(i+1)*11);
                if(first<=last)monthList(o.month,first,last,margin+i*(col+gap)+(illustrated&&i>=1?artW+gap:0),top,col,usableH,blue);
            }
            if(illustrated){
                float cx=margin+col+gap;
                float crossH=Math.min(artW*.24f,usableH*.12f);
                sacred(cx+artW/2,top+4,crossH,red,gold);
                image(a,cx,top+crossH+12,artW,usableH*.80f-crossH-12);
                fitCenter(PrintArtwork.title(a,o.en()),cx+artW/2,top+usableH*.85f,Math.min(artW/12,20),artW,red,serifBold);
            }
        }
        line(margin,bottom,w-margin,bottom,frame);
        String key=legend()+(o.color?tr(" · червоним — неділі та великі свята"," · red: Sundays and great feasts"):
            tr(" · чорним — неділі та великі свята"," · black: Sundays and great feasts"));
        fitCenter(key,w/2f,o.month==0?(o.paper==A1?1588.4f:1133f):bottom+footer*.17f,10*w/1684f,w-4*margin,ink,serif);
        posterFooter(bottom,footer,margin,bottom+footer*.25f,footer*.55f);
        finish();
    }
    /** Classic quarter-based composition: six months in each half,
     * central icon above the title band and fasting summary below it.
     * All calendar text is measured before rendering. */
    private void annualClassic(float margin,float top,float usableW,float usableH,int blue){
        if(o.art)requireArtwork("pascha");
        float s=w/1684f,referenceGap=6.3f*s,referenceArt=264*s;
        float split=o.paper==A1?911:632,bottom=top+usableH;
        float minimum=o.paper==A1?8f:6f,preferred=o.paper==A1?8.8f:6f;
        int[][] order={{1,2,3,7,8,9},{4,5,6,10,11,12}};
        // First exhaust the exact reference geometry at readable font sizes.
        // Only if it cannot fit, lend width from the central panel to the
        // text columns symmetrically. Never omit names or clip rows.
        float smallestOverflow=Float.POSITIVE_INFINITY;
        for(float ratio:new float[]{1f,.90f,.80f,.70f,.60f,.50f}){
            float gap=referenceGap,artW=referenceArt*ratio;
            float colW=(usableW-artW-6*gap)/6f,artX=w/2f-artW/2;
            for(float fs=preferred;fs>=minimum-.001f;fs=Math.max(minimum,fs-.2f)){
                MonthBlock[][] blocks=new MonthBlock[2][6];float[] heights=new float[2];
                for(int row=0;row<2;row++)for(int j=0;j<6;j++){
                    int m=order[row][j];
                    blocks[row][j]=measureMonth(m,1,days(m),colW,fs,true);
                    heights[row]=Math.max(heights[row],blocks[row][j].height());
                }
                float low=top+heights[0]+8*s,high=bottom-heights[1]-6*s;
                smallestOverflow=Math.min(smallestOverflow,low-high);
                if(low<=high){
                    float divider=Math.max(low,Math.min(high,split));
                    for(int row=0;row<2;row++){
                        float yy=row==0?top:divider+6*s,rowH=row==0?divider-top-8*s:bottom-yy;
                        for(int j=0;j<6;j++){
                            float x=margin+j*(colW+gap)+(j>=3?artW+gap:0);
                            drawMonth(blocks[row][j],order[row][j],x,yy,colW,rowH,blue);
                        }
                    }
                    friezePattern(30*s,divider,w-60*s,4.4f*s,new int[]{3,0,3,1,3,2,3,0,3,1,3});
                    referencePaschalCenter(artX,artW,top,divider,true,o.art);
                    referenceFastingPanel(artX,divider+9*s,artW,bottom-divider-9*s,true,s);
                    android.util.Log.i("CalendarPrintQA","Classic fit "+o.year+" "+o.style+" "+o.locale+" "+o.paper+" ratio="+ratio+" font="+fs);
                    return;
                }
                if(fs<=minimum)break;
            }
        }
        throw new IllegalArgumentException("Traditional calendar exceeds readable layout: "+o.year+" "+o.style+" "+o.locale+" paper="+o.paper+" overflow="+smallestOverflow+" pt; use larger paper or shorter period");
    }
    private String fastingRanges(int category){
        ArrayList<String> ranges=new ArrayList<>();
        int first=CalendarMath.gregorianToJdn(o.year,1,1),last=CalendarMath.gregorianToJdn(o.year,12,31),start=-1;
        for(int j=first;j<=last+1;j++){
            boolean active=false;
            if(j<=last){
                LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,o.style);
                active=category==0?f.lent:category==1?f.apostles:category==2?f.dormition:f.nativity;
            }
            if(active&&start<0)start=j;
            if(!active&&start>=0){
                int[] a=CalendarMath.fromJulianDayGregorian(start),b=CalendarMath.fromJulianDayGregorian(j-1);
                ranges.add(String.format(Locale.ROOT,"%02d.%02d–%02d.%02d",a[2],a[1],b[2],b[1]));start=-1;
            }
        }
        return ranges.isEmpty()?tr("немає","none"):String.join("; ",ranges);
    }
    private void referenceFastingPanel(float x,float top,float width,float height,boolean classic,float s){
        float mid=x+width/2,bh=height*.135f;
        fill(x+s,top,x+width-s,top+height,pale);
        Paint frame=new Paint(Paint.ANTI_ALIAS_FLAG);frame.setColor(gold);frame.setStyle(Paint.Style.STROKE);frame.setStrokeWidth(.9f*s);
        c.drawRect(x+s,top,x+width-s,top+height,frame);frame.setStrokeWidth(.6f*s);
        c.drawRect(x+4*s,top+3*s,x+width-4*s,top+height-3*s,frame);
        fill(x+5*s,top+5*s,x+width-5*s,top+5*s+bh,wine);
        String[] names=o.en()?new String[]{"Great Lent and Holy Week","Apostles’ Fast","Dormition Fast","Nativity Fast"}:new String[]{"Великий піст і Страсний тиждень","Петрів піст","Успенський піст","Різдвяний піст"};
        inkCenter(tr("БАГАТОДЕННІ ПОСТИ","MULTI-DAY FASTS"),x+5*s,top+5*s,width-10*s,bh,
            (classic?17:15)*s,6*s,1.35f*s,Color.WHITE,serifBold);
        float start=top+bh+10*s,row=(top+height-start-6*s)/4;
        for(int i=0;i<names.length;i++){
            float yy=start+i*row;
            fitCenter(names[i],mid,yy+row*.36f,(classic?13:10)*s,width-20*s,ink,serif);
            fitCenter(fastingRanges(i),mid,yy+row*.71f,(classic?19:13)*s,width-20*s,wine,serifBold);
            if(i<3)line(x+14*s,yy+row,x+width-14*s,yy+row,gold);
        }
    }
    private void fastingPanel(float x,float top,float width,float height){
        referenceFastingPanel(x,top,width,height,false,Math.min(width/293f,height/261f));
    }
    private static final class MonthBlock {
        final StaticLayout[] dates,labels;
        final float[] heights;
        final boolean[] fast;
        final float dateWidth,head,padding;
        MonthBlock(int count,float dateWidth,float head,float padding){
            dates=new StaticLayout[count];labels=new StaticLayout[count];
            heights=new float[count];fast=new boolean[count];
            this.dateWidth=dateWidth;this.head=head;this.padding=padding;
        }
        float height(){float total=head;for(float v:heights)total+=v;return total;}
    }
    private StaticLayout compactLayout(String s,int width,float size,int color,Typeface face,boolean compact){
        return paragraph(s,width,size,color,face,compact?1f:1.12f);
    }
    private MonthBlock measureMonth(int m,int first,int last,float width,float fs,boolean compact){
        int count=last-first+1;
        String[] dates=new String[count],labels=new String[count];
        boolean[] major=new boolean[count],fast=new boolean[count];
        float dateWidth=0;
        for(int i=0;i<count;i++){
            PrintDay p=item(m,first+i);ChurchDate day=p.date;CalendarData.Day rec=p.record;
            major[i]=p.great||p.sunday;
            TypikonRules.FastDegree degree=p.fast;
            fast[i]=degree!=TypikonRules.FastDegree.FREE&&degree!=TypikonRules.FastDegree.SPECIAL;
            dates[i]=String.valueOf(first+i);
            if(!Arrays.equals(day.civil,day.old))dates[i]+=" ("+day.old[2]+"."+day.old[1]+")";
            if(degree==TypikonRules.FastDegree.SPECIAL)dates[i]+=" *";
            dateWidth=Math.max(dateWidth,measure(dates[i],fs,bold)+4);
            LinkedHashSet<String> names=new LinkedHashSet<>(p.titles);
            if(o.month!=0)names.addAll(rec.saints);
            else if(!rec.saints.isEmpty())names.add(rec.saints.get(0));
            if(names.isEmpty()&&!rec.note.isEmpty())names.add(rec.note);
            labels[i]=String.join(" · ",names);
        }
        dateWidth=compact?Math.min(width*.38f,dateWidth):Math.max(width*.19f,fs*3.8f);
        float padding=compact?.5f:1f;
        MonthBlock b=new MonthBlock(count,dateWidth,Math.max(fs+4,Math.min(24,fs*1.5f)),padding);
        for(int i=0;i<count;i++){
            int color=major[i]?red:ink;
            b.fast[i]=fast[i];
            b.dates[i]=compactLayout(dates[i],(int)(dateWidth-2),fs,color,bold,compact);
            b.labels[i]=compactLayout(labels[i],(int)(width-dateWidth-4),fs,color,serif,compact);
            b.heights[i]=Math.max(b.dates[i].getHeight(),b.labels[i].getHeight())+2*padding;
        }
        return b;
    }
    private void drawMonth(MonthBlock b,int m,float x,float top,float width,float height,int blue){
        monthRibbon(month(m).toUpperCase(o.locale),x,top,width,b.head,Math.min(width/10f,b.head*.68f));
        float extra=Math.max(0,height-b.height())/b.dates.length,yy=top+b.head;
        for(int i=0;i<b.dates.length;i++){
            float row=b.heights[i]+extra;
            if(b.fast[i])fill(x,yy,x+b.dateWidth-1,yy+row,shade);
            draw(b.dates[i],x+1,yy+b.padding);
            draw(b.labels[i],x+b.dateWidth+1,yy+b.padding);
            if(i%7==6||i==b.dates.length-1)line(x,yy+row,x+width,yy+row,rule);
            yy+=row;
        }
    }
    /** Measured variable-height entries: never ellipsize or clip a selected commemoration. */
    private void monthList(int m,int first,int last,float x,float top,float width,float height,int blue){
        float head=Math.min(24,height*.045f);
        monthRibbon(month(m).toUpperCase(o.locale),x,top,width,head,Math.min(width/10f,head*.68f));
        int count=last-first+1;
        String[] dates=new String[count],labels=new String[count];
        boolean[] major=new boolean[count],fast=new boolean[count];
        for(int i=0;i<count;i++){
            PrintDay p=item(m,first+i);ChurchDate day=p.date;CalendarData.Day rec=p.record;
            major[i]=p.great||p.sunday;
            TypikonRules.FastDegree degree=p.fast;
            fast[i]=degree!=TypikonRules.FastDegree.FREE&&degree!=TypikonRules.FastDegree.SPECIAL;
            dates[i]=String.valueOf(first+i);
            if(!Arrays.equals(day.civil,day.old))dates[i]+=" ("+day.old[2]+"."+day.old[1]+")";
            if(degree==TypikonRules.FastDegree.SPECIAL)dates[i]+=" *";
            LinkedHashSet<String> names=new LinkedHashSet<>(p.titles);
            // One primary saint plus feast titles; the liturgical edition contains the full list.
            if(o.month!=0)names.addAll(rec.saints);
            else if(!rec.saints.isEmpty())names.add(rec.saints.get(0));
            if(names.isEmpty()&&!rec.note.isEmpty())names.add(rec.note);
            labels[i]=String.join(" · ",names);
        }
        float minimum=o.month==0?(o.paper==A1?8f:6f):8f;
        float available=height-head,fs=Math.max(minimum,Math.min(width/16f,o.month==0?15:19));
        StaticLayout[] dl=new StaticLayout[count],tl=new StaticLayout[count];
        float[] rh=new float[count];
        float dateWidth=0,total=0;
        for(;;){
            dateWidth=Math.max(width*.19f,fs*3.8f);
            total=0;
            for(int i=0;i<count;i++){
                dl[i]=layout(dates[i],(int)(dateWidth-2),fs,major[i]?red:ink,bold);
                tl[i]=layout(labels[i],(int)(width-dateWidth-4),fs,major[i]?red:ink,serif);
                rh[i]=Math.max(dl[i].getHeight(),tl[i].getHeight())+2;
                total+=rh[i];
            }
            if(total<=available)break;
            if(fs<=minimum)throw new IllegalArgumentException("Traditional calendar exceeds readable layout; use larger paper or shorter period");
            fs=Math.max(minimum,fs-.25f);
        }
        float extra=(available-total)/count,yy=top+head;
        for(int i=0;i<count;i++){
            float row=rh[i]+extra;
            if(fast[i])fill(x,yy,x+dateWidth-1,yy+row,shade);
            draw(dl[i],x+1,yy+1);
            draw(tl[i],x+dateWidth+1,yy+1);
            line(x,yy+row,x+width,yy+row,rule);
            yy+=row;
        }
    }
}
