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
    private final PdfBookNavigation navigation;
    private boolean writingContents;
    private int navigationMonth;
    private CalendarPrintPdf(Context ctx,CalendarData data,Options o){
        this.ctx=ctx;this.data=data;this.o=o;int[] size=o.size();w=size[0];h=size[1];
        navigation=o.mode==FULL||o.mode==LIVES?new PdfBookNavigation(o.first(),o.last()):null;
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
        write(ctx,data,o,out,lives,null);
    }
    /** Optional actual-stage callback after rendering, before PDF serialization
     * and navigation finalization. Existing export and browser calls are unchanged. */
    static void write(Context ctx,CalendarData data,Options o,OutputStream out,LifeSource lives,Runnable finalizing)throws IOException{
        if(o.mode==LIVES&&lives==null)throw new IOException(o.en()?"Complete lives are required for this edition.":"Для цього видання потрібні повні житія святих.");
        CalendarPrintPdf p=new CalendarPrintPdf(ctx,data,o);
        boolean transferred=false;
        try{
            if(o.mode==FULL||o.mode==LIVES){
                if(o.mode==FULL)p.full();else p.lives(lives);
                p.begin();p.navigation.anchor(PdfBookNavigation.PUBLICATION,p.n,0);
                p.publicationPanel(0,0,p.w,p.h);
                int total=p.n;p.contents(total);p.finish();
                if(finalizing!=null)finalizing.run();
                transferred=true;
                PdfBookNavigationWriter.write(ctx,p.doc,out,p.navigation,total,p.w,p.h);
            }else{
                if(o.mode==FLIP)p.flip();else if(o.mode==CLASSIC)p.classic();else p.wall();
                p.finish();
                if(finalizing!=null)finalizing.run();
                p.doc.writeTo(out);
            }
        }finally{p.finish();if(!transferred)p.doc.close();}
    }
    private String tr(String uk,String en){return o.en()?en:uk;}
    private String month(int m){return o.en()?new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[m-1]:ChurchDate.MONTH_NAMES[m-1];}
    private String title(){return o.mode==FULL||o.mode==LIVES?tr("Православний богослужбовий календар","Orthodox Liturgical Calendar"):tr("Православний календар","Orthodox Calendar");}
    private String period(){return o.month==0?String.valueOf(o.year):month(o.month)+" "+o.year;}
    private String style(){return o.style==CalendarStyle.JULIAN?tr("Юліянський календар","Julian calendar"):o.style==CalendarStyle.REVISED_JULIAN?tr("Новоюліянський календар","Revised Julian calendar"):tr("Григоріянський календар · фінська пасхалія","Gregorian calendar · Finnish Paschalion");}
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
    private void begin(){if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");finish();++n;page=writingContents?PdfBookNavigationWriter.contentsPage(doc,w,h,n):doc.startPage(new PdfDocument.PageInfo.Builder(w,h,n).create());c=page.getCanvas();fill(0,0,w,h,Color.WHITE);}
    private void finish(){if(page!=null){doc.finishPage(page);page=null;c=null;}}
    private void flowPage(){
        begin();float mid=w/2f;
        line(28,25,mid-12,25,gold);line(mid+12,25,w-28,25,gold);
        sign(mid,25,4.4f,new int[]{3,0,1,2}[((Math.max(2,n)-2)/24)%4],gold);
        fill(52,20,74,30,Color.WHITE);fill(w-74,20,w-52,30,Color.WHITE);
        sign(63,25,4,n%2==0?0:1,gold);sign(w-63,25,4,n%2==0?2:3,gold);
        line(28,h-26,w-28,h-26,rule);
        center(String.valueOf(n),mid,h-12,9,ink,serif);
        if(navigation!=null)bookFooter();
        y=39;
    }
    private void flow(String s,float size,int color,Typeface font){
        // Draw only the visible fragment of a wrapped paragraph. The old
        // clipped whole-layout draw emitted off-page hidden text when a long
        // commemoration crossed a page, impairing PDF search and extraction.
        // With no runningDay in FULL or contents, the same proven paginator
        // creates ordinary numbered pages without a continuation heading.
        lifeFlow(s,size,color,font,1.12f,3);
    }
    private void heading(String s,float size){if(y+size*3>h-32)flowPage();flow(s,size,red,bold);}
    private void full(){
        bookStart();heading(tr("Річне коло свят","Annual cycle of feasts"),22);flow(style(),12,ink,serif);flow(pascha(),13,red,bold);
        heading(tr("Свята та пам’ятні дні","Feasts and commemorations"),14);
        for(FeastCalculator.Event e:FeastCalculator.events(o.style,o.year)){
            int[] d=CalendarMath.fromJulianDayGregorian(e.jdn);
            if(d[0]==o.year&&(o.month==0||d[1]==o.month))flow(ChurchDate.format(d,o.locale)+" — "+(o.en()?e.en:e.uk),11,ink,sans);
        }
        for(int m=o.first();m<=o.last();m++){
            navigationMonth=m;flowPage();
            navigation.anchor(PdfBookNavigation.month(m),n,y);
            monthRibbon(month(m)+" "+o.year,28,y,w-56,28,20);
            y+=34;
            for(int d=1;d<=days(m);d++){
                PrintDay p=item(m,d);ChurchDate day=p.date;
                String dateHeading=ChurchDate.full(day.civil,o.locale)+" · "+day.weekday();
                String oldDate=Arrays.equals(day.civil,day.old)?"":ChurchDate.full(day.old,o.locale)+" · "+style();
                int headingColor=p.great||p.sunday?red:ink;
                // Keep the date, optional second-calendar date and opening
                // commemoration together, even in compact A5 or a long list.
                float reserve=6+layout(dateHeading,w-56,14,headingColor,bold).getHeight()+3;
                if(!oldDate.isEmpty())reserve+=layout(oldDate,w-56,9,ink,sans).getHeight()+3;
                reserve+=p.commemorations.isEmpty()?28:lifeTextReserve(p.commemorations.get(0),11,ink,serif,1.12f);
                if(y+Math.max(52,reserve)>h-32)flowPage();
                navigation.anchor(PdfBookNavigation.day(m,d),n,y);
                line(28,y,w-28,y,rule);y+=6;
                flow(dateHeading,14,headingColor,bold);
                if(!oldDate.isEmpty())flow(oldDate,9,ink,sans);
                for(String name:p.commemorations)flow(name,11,ink,serif);
                LifeRubrics rubrics=new LifeRubrics();
                LiturgicalDetails.collect(ctx,day,rubrics);rubrics.finish();y+=7;
            }
        }
    }
    // Both liturgical book editions share a visible-fragment paginator:
    // no clipped duplicate paragraph text is emitted outside the visible
    // page (important for search/copy/print).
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
    private static final float LIFE_HEADING_GAP=4;
    private void lifeHeading(String s,float size,int color,Typeface font,float reserve){
        StaticLayout l=lifeLayout(s,size,color,font,1.12f);
        if(y+l.getHeight()+LIFE_HEADING_GAP+reserve>h-32)lifeContinuationPage();
        lifeFlow(s,size,color,font,1.12f,LIFE_HEADING_GAP);
    }
    /** Reserve measured opening text, including the flow's minimum-start rule.
     * Long paragraphs need three opening lines; short ones stay in full. */
    private float lifeTextReserve(String s,float size,int color,Typeface font,float spacing){
        StaticLayout l=lifeLayout(s,size,color,font,spacing);
        int lines=Math.min(3,l.getLineCount());
        return Math.max(size*1.60f,l.getLineBottom(lines-1)+1);
    }
    private float lifeTitleSize(){return o.paper==A4?13:12;}
    private float lifeBodyReserve(List<String> article){
        return Math.max(lifeSize()*3.5f,lifeTextReserve(article.get(1),lifeSize(),ink,serif,1.16f));
    }
    private float lifeFirstArticleReserve(List<String> article){
        return lifeLayout(article.get(0),lifeTitleSize(),wine,serifBold,1.12f).getHeight()
                +LIFE_HEADING_GAP+lifeBodyReserve(article);
    }
    /** Keep each rubric heading with the opening lines of its actual next row.
     * Consecutive headings are reserved as a group; nothing is dropped. */
    private final class LifeRubrics implements LiturgicalDetails.Sink {
        private final List<String> pending=new ArrayList<>();
        public void heading(String s){if(s!=null&&!s.trim().isEmpty())pending.add(s);}
        private void flush(float after){
            float reserve=after;
            float[] heights=new float[pending.size()];
            for(int i=pending.size()-1;i>=0;i--){
                heights[i]=lifeLayout(pending.get(i),11,red,bold,1.12f).getHeight()+LIFE_HEADING_GAP;
                reserve+=heights[i];
            }
            for(int i=0;i<pending.size();i++){
                reserve-=heights[i];
                lifeHeading(pending.get(i),11,red,bold,reserve);
            }
            pending.clear();
        }
        public void add(String s){
            if(s==null||s.trim().isEmpty())return;
            if(!pending.isEmpty())flush(lifeTextReserve(s,10,ink,sans,1.12f));
            lifeFlow(s,10,ink,sans,1.12f,3);
        }
        void finish(){if(!pending.isEmpty())flush(0);}
    }
    private void lives(LifeSource source)throws IOException{
        bookStart();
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
            runningDay=null;navigationMonth=m;flowPage();
            navigation.anchor(PdfBookNavigation.month(m),n,y);
            monthRibbon(month(m)+" "+o.year,28,y,w-56,28,20);y+=34;
            for(int d=1;d<=days(m);d++){
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");
                PrintDay p=item(m,d);ChurchDate day=p.date;
                List<List<String>> articles=source.articles(day,p.record);
                if(articles==null||articles.isEmpty())
                    throw new IOException(tr("Немає повних житій на ","No complete lives for ")+ChurchDate.full(day.civil,o.locale));
                // A new day never receives the previous day's running heading.
                runningDay=null;
                String dateHeading=ChurchDate.full(day.civil,o.locale)+" · "+day.weekday();
                float headingSize=o.paper==A4?17:14;
                int headingColor=p.great||p.sunday?red:ink;
                float startReserve=6+lifeLayout(dateHeading,headingSize,headingColor,bold,1.12f).getHeight()+LIFE_HEADING_GAP+25;
                if(y+Math.max(82,startReserve)>h-32)flowPage();
                runningDay=day;
                navigation.anchor(PdfBookNavigation.day(m,d),n,y);
                line(28,y,w-28,y,rule);y+=6;
                lifeHeading(dateHeading,headingSize,headingColor,bold,25);
                if(!Arrays.equals(day.civil,day.old))
                    lifeFlow(ChurchDate.full(day.old,o.locale)+" · "+style(),9,ink,sans,1.10f,3);
                for(String name:p.commemorations)lifeFlow(name,11,ink,serif,1.12f,3);
                LifeRubrics rubrics=new LifeRubrics();
                LiturgicalDetails.collect(ctx,day,rubrics);rubrics.finish();
                for(List<String> article:articles){
                    if(article==null||article.size()<2)
                        throw new IOException(tr("Неповне житіє на ","Incomplete life for ")+ChurchDate.full(day.civil,o.locale));
                    for(String part:article)
                        if(part==null||part.trim().isEmpty())
                            throw new IOException(tr("Неповне житіє на ","Incomplete life for ")+ChurchDate.full(day.civil,o.locale));
                }
                y+=7;
                // The section heading, the first article title and its opening
                // paragraph must begin on the same page.
                lifeHeading(tr("Житія святих","Lives of Saints"),o.paper==A4?16:14,red,serifBold,
                        lifeFirstArticleReserve(articles.get(0)));
                for(List<String> article:articles){
                    if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");
                    lifeHeading(article.get(0),lifeTitleSize(),wine,serifBold,lifeBodyReserve(article));
                    for(int i=1;i<article.size();i++)
                        lifeFlow(article.get(i),lifeSize(),ink,serif,1.16f,4.5f);
                    y+=4;
                }
                y+=8;runningDay=null;
            }
        }
    }
    private void bookStart(){
        bookCover();finish();
        PdfBookNavigationWriter.reserve(doc,w,h,navigation.contentsPages);
        n+=navigation.contentsPages;flowPage();
        navigation.anchor(PdfBookNavigation.FEASTS,n,y);
    }
    private void bookFooter(){
        // Omit any self-link on the front contents page. Running pages
        // always return to the front and, in annual books, to their month.
        if(!writingContents||n>2){
            String label=tr("До змісту","Contents");
            text(label,28,h-12,9,red,sans);
            navigation.link(n,28,h-23,measure(label,9,sans)+8,18,PdfBookNavigation.CONTENTS);
        }
        if(!writingContents&&navigationMonth>0&&navigation.annual()){
            String label=tr("До місяця","Month index");float width=measure(label,9,sans);
            text(label,w-28-width,h-12,9,red,sans);
            navigation.link(n,w-36-width,h-23,width+8,18,PdfBookNavigation.monthIndex(navigationMonth));
        }
    }
    private void contents(int total){
        finish();writingContents=true;navigationMonth=0;n=1;
        try{
            navigation.anchor(PdfBookNavigation.CONTENTS,2,39);
            for(int m=o.first();m<=o.last();m++)
                navigation.anchor(PdfBookNavigation.monthIndex(m),navigation.indexPage(m),39);
            if(navigation.annual())annualContents();
            for(int m=o.first();m<=o.last();m++)dailyContents(m);
            if(n!=1+navigation.contentsPages)throw new IllegalStateException("Invalid front contents pagination");
            finish();n=total;
            navigation.bookmark(PdfBookNavigation.CONTENTS,tr("Зміст","Contents"),null);
            navigation.bookmark(PdfBookNavigation.FEASTS,tr("Річне коло свят","Annual cycle of feasts"),null);
            for(int m=o.first();m<=o.last();m++){
                String parent=PdfBookNavigation.month(m);
                navigation.bookmark(parent,month(m)+" "+o.year,null);
                navigation.bookmark(PdfBookNavigation.monthIndex(m),tr("Покажчик днів","Daily index"),parent);
                for(int d=1;d<=days(m);d++){
                    ChurchDate day=date(m,d);
                    navigation.bookmark(PdfBookNavigation.day(m,d),
                        ChurchDate.full(day.civil,o.locale)+" · "+day.weekday(),parent);
                }
            }
            navigation.bookmark(PdfBookNavigation.PUBLICATION,tr("Вихідні відомості","Publication details"),null);
        }finally{writingContents=false;}
    }
    private void contentsHeading(String title,String copy){
        // The original running-page ornament, palette and real embedded
        // fonts are used unchanged. Index text has its own sans-serif face
        // so it is unambiguous when extracting the actual lives.
        heading(title,22);flow(copy,10,ink,sans);y+=5;
    }
    private void indexValue(String id,float left,float right,float top,float row,String label,float size){
        float baseline=top+row*.70f;
        String value=String.valueOf(navigation.page(id));float end=right-3;
        float pageSize=Math.min(12,row*.48f),valueWidth=measure(value,pageSize,bold);
        float maxWidth=end-valueWidth-12-left-3;
        if(measure(label,size,sans)>maxWidth)size*=maxWidth/measure(label,size,sans);
        text(label,left+3,baseline,size,red,sans);
        text(value,end-valueWidth,baseline,pageSize,red,bold);
        navigation.link(n,left,top,right-left,row,id);
    }
    private void annualContents(){
        flowPage();
        contentsHeading(tr("Зміст","Contents"),tr("Оберіть початок місяця або покажчик днів. Числа праворуч — сторінки.","Choose a month opening or its daily index. Numbers on the right are page numbers."));
        float left=28,right=w-28,mid=left+(right-left)*.60f;
        float row=Math.min(36,(h-55-y-20)/15);
        indexValue(PdfBookNavigation.FEASTS,left,right,y,row,tr("Річне коло свят","Annual cycle of feasts"),11);y+=row+4;
        monthRibbon(tr("Місяць","Month"),left,y,mid-left-8,20,12);
        monthRibbon(tr("Покажчик днів","Daily index"),mid+2,y,right-mid-2,20,12);y+=24;
        for(int m=o.first();m<=o.last();m++){
            indexValue(PdfBookNavigation.month(m),left,mid-8,y,row,month(m),12);
            indexValue(PdfBookNavigation.monthIndex(m),mid+2,right,y,row,tr("Дні","Days"),11);
            line(left,y+row,right,y+row,rule);y+=row;
        }
        y+=3;
        indexValue(PdfBookNavigation.PUBLICATION,left,right,y,row,tr("Вихідні відомості","Publication details"),11);y+=row;
        if(y>h-32)throw new IllegalStateException("Annual contents overflow");
    }
    private void dailyContents(int m){
        flowPage();
        if(n!=navigation.indexPage(m))throw new IllegalStateException("Unexpected month index page");
        contentsHeading(navigation.annual()?tr("Покажчик днів","Daily index"):tr("Зміст","Contents"),
            tr("Оберіть дату, щоб перейти до відповідної сторінки.","Choose a date to jump to its page."));
        monthRibbon(month(m)+" "+o.year,28,y,w-56,28,20);y+=32;
        float row=22,left=28,right=w-28;
        indexValue(PdfBookNavigation.month(m),left,right,y,row,tr("Початок місяця","Month opening"),11);y+=row;
        if(!navigation.annual()){
            indexValue(PdfBookNavigation.FEASTS,left,right,y,row,tr("Річне коло свят","Annual cycle of feasts"),11);y+=row;
        }
        y+=4;
        int rows=(days(m)+1)/2;
        float col=(w-56-18)/2;
        for(int k=0;k<2;k++){
            float x=left+k*(col+18);
            text(tr("Дата","Date"),x+3,y+13,10,ink,bold);
            String pageTitle=tr("Стор.","Page");
            text(pageTitle,x+col-3-measure(pageTitle,10,bold),y+13,10,ink,bold);
            line(x,y+18,x+col,y+18,gold);
        }
        y+=20;
        row=Math.min(32,(h-55-y-(!navigation.annual()?24:0))/rows);
        for(int d=1;d<=days(m);d++){
            int k=(d-1)/rows,i=(d-1)%rows;float x=left+k*(col+18),yy=y+i*row;
            ChurchDate day=date(m,d);
            indexValue(PdfBookNavigation.day(m,d),x,x+col,yy,row,d+" · "+day.weekday(),11);
            line(x,yy+row,x+col,yy+row,rule);
        }
        y+=rows*row;
        if(!navigation.annual()){
            y+=4;indexValue(PdfBookNavigation.PUBLICATION,left,right,y,20,tr("Вихідні відомості","Publication details"),11);y+=20;
        }
        if(y>h-32)throw new IllegalStateException("Daily contents overflow");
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
        // No appropriate approved icon in this month: keep the icon slot
        // and draw its vector Orthodox cross, not an unrelated image.
        return best;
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
    /** Missing/disabled artwork is a normal print variant, not an error. */
    private String paschaArtwork(){
        return unrestrictedArtwork("pascha")&&artworkAvailable("pascha")?"pascha":null;
    }
    /** Large proportional eight-ended cross in the former icon rectangle. */
    private void iconCross(float x,float top,float width,float height){
        if(width<=8||height<=8)return;
        float size=Math.min(height*.92f,width*1.16f);
        orthodoxCross(x+width/2,top+(height-size)/2,size,wine);
    }
    private void ornament(float cx,float yy,float width){
        frieze(cx-width/2,yy,width,Math.min(4,width/100f));
    }
    // Nominal dates of the feasts, not a claim that a combined service
    // cannot move them. The Feast Calculator is the baseline; include the
    // documented Menaion vigil and polyeleos memories as principal days.
    // The named ranks are established in ServiceRank, not guessed from
    // legacy display punctuation or from icon availability.
    private List<FeastCalculator.Event> printEvents;
    private void featuredFixed(List<FeastCalculator.Event> events,int key,String uk,String en){
        ServiceRank.Rank rank=ServiceRank.fixedRank(key);
        if(rank!=ServiceRank.Rank.VIGIL&&rank!=ServiceRank.Rank.POLYELEOS)return;
        for(int j:CalendarMath.fixedDatesInCivilYear(o.style,o.year,key/100,key%100))
            events.add(new FeastCalculator.Event(j,uk,en));
    }
    private List<FeastCalculator.Event> printEvents(){
        if(printEvents==null){
            ArrayList<FeastCalculator.Event> events=new ArrayList<>(FeastCalculator.events(o.style,o.year));
            featuredFixed(events,111,"Преподобного Феодосія Великого","Venerable Theodosius the Great");
            featuredFixed(events,117,"Преподобного Антонія Великого","Venerable Anthony the Great");
            featuredFixed(events,120,"Преподобного Євфимія Великого","Venerable Euthymius the Great");
            featuredFixed(events,125,"Святителя Григорія Богослова","St Gregory the Theologian");
            featuredFixed(events,127,"Перенесення мощей Іоана Золотоустого","Translation of the relics of St John Chrysostom");
            featuredFixed(events,130,"Собор трьох святителів","Synaxis of the Three Hierarchs");
            featuredFixed(events,224,"Перше й друге знайдення глави Іоана Предтечі","First and Second Finding of the Head of St John the Forerunner");
            featuredFixed(events,309,"Сорока мучеників Севастійських","Forty Martyrs of Sebaste");
            featuredFixed(events,423,"Великомученика Юрія Переможця","Great Martyr George the Victory-bearer");
            featuredFixed(events,425,"Апостола і євангелиста Марка","Apostle and Evangelist Mark");
            featuredFixed(events,430,"Апостола Якова Зеведеєва","Apostle James, son of Zebedee");
            featuredFixed(events,508,"Апостола і євангелиста Іоана Богослова","Apostle and Evangelist John the Theologian");
            featuredFixed(events,511,"Рівноапостольних Кирила й Методія","Equals-to-the-Apostles Cyril and Methodius");
            featuredFixed(events,521,"Рівноапостольних Константина й Олени","Equals-to-the-Apostles Constantine and Helen");
            featuredFixed(events,525,"Третє знайдення глави Іоана Предтечі","Third Finding of the Head of St John the Forerunner");
            featuredFixed(events,619,"Апостола Юди, брата Господнього","Apostle Jude, the Lord’s brother");
            featuredFixed(events,715,"Рівноапостольного князя Володимира","Equal-to-the-Apostles Prince Volodymyr");
            featuredFixed(events,809,"Апостола Матфія","Apostle Matthias");
            featuredFixed(events,926,"Апостола і євангелиста Іоана Богослова","Apostle and Evangelist John the Theologian");
            featuredFixed(events,928,"Преподобного Харитона Сповідника","Venerable Chariton the Confessor");
            featuredFixed(events,1006,"Апостола Фоми","Apostle Thomas");
            featuredFixed(events,1009,"Апостола Якова Алфеєва","Apostle James, son of Alphaeus");
            featuredFixed(events,1018,"Апостола і євангелиста Луки","Apostle and Evangelist Luke");
            featuredFixed(events,1026,"Великомученика Димитрія Солунського","Great Martyr Demetrius of Thessalonica");
            featuredFixed(events,1108,"Собор Архістратига Михаїла та інших Небесних Сил","Synaxis of the Archangel Michael and the Heavenly Powers");
            featuredFixed(events,1113,"Святителя Іоана Золотоустого","St John Chrysostom");
            featuredFixed(events,1114,"Апостола Филипа","Apostle Philip");
            featuredFixed(events,1116,"Апостола і євангелиста Матфея","Apostle and Evangelist Matthew");
            featuredFixed(events,1130,"Апостола Андрія Первозваного","Apostle Andrew the First-called");
            featuredFixed(events,1205,"Преподобного Сави Освяченого","Venerable Sabbas the Sanctified");
            featuredFixed(events,1206,"Святителя Миколая Чудотворця","St Nicholas the Wonderworker");
            // Named Lenten Sundays and All Saints are resolved by the same
            // Paschal cycle, and are not listed as fixed feasts.
            int pascha=o.style.pascha(o.year);
            events.add(new FeastCalculator.Event(pascha-42,"Торжество Православ’я","Triumph of Orthodoxy"));
            events.add(new FeastCalculator.Event(pascha-35,"Святителя Григорія Палами","St Gregory Palamas"));
            events.add(new FeastCalculator.Event(pascha-28,"Хрестопоклонна неділя","Sunday of the Veneration of the Cross"));
            events.add(new FeastCalculator.Event(pascha-21,"Преподобного Іоана Ліствичника","Venerable John Climacus"));
            events.add(new FeastCalculator.Event(pascha-14,"Преподобної Марії Єгипетської","Venerable Mary of Egypt"));
            events.add(new FeastCalculator.Event(pascha+56,"Неділя всіх святих","Sunday of All Saints"));
            events.add(new FeastCalculator.Event(pascha+63,"Неділя всіх святих землі Української","Sunday of All Saints of Ukraine"));
            events.removeIf(e->CalendarMath.fromJulianDayGregorian(e.jdn)[0]!=o.year);
            Collections.sort(events,Comparator.comparingInt(e->e.jdn));
            printEvents=events;
        }
        return printEvents;
    }
    private List<FeastCalculator.Event> monthEvents(int m){
        ArrayList<FeastCalculator.Event> events=new ArrayList<>();
        for(FeastCalculator.Event event:printEvents())
            if(CalendarMath.fromJulianDayGregorian(event.jdn)[1]==m)events.add(event);
        return events;
    }
    private String shortEvent(FeastCalculator.Event e){
        // Abridged names retain the feast identity; the flip footer uses the
        // complete source titles. These are labels, not a second calendar.
        switch(e.uk){
            case "Вхід Господній у Єрусалим":return tr("Вербна неділя","Palm Sunday");
            case "Вознесіння Господнє":return tr("Вознесіння","Ascension");
            case "П’ятидесятниця":return tr("П’ятидесятниця","Pentecost");
            case "Початок Великого посту":return tr("Початок посту","Great Lent begins");
            case "Троїцька поминальна субота":return tr("Троїцька субота","Trinity Memorial Sat.");
            case "Різдво Христове":return tr("Різдво Христове","Nativity of Christ");
            case "Обрізання Господнє":return tr("Обрізання","Circumcision");
            case "Стрітення Господнє":return tr("Стрітення","Meeting of the Lord");
            case "Благовіщення Пресвятої Богородиці":return tr("Благовіщення","Annunciation");
            case "Різдво Іоана Предтечі":return tr("Різдво Предтечі","Nativity of St John");
            case "Апостолів Петра і Павла":return tr("Апп. Петра і Павла","Sts Peter and Paul");
            case "Преображення Господнє":return tr("Преображення","Transfiguration");
            case "Успіння Пресвятої Богородиці":return tr("Успіння Богородиці","Dormition");
            case "Усікновення глави Іоана Предтечі":return tr("Усікновення Предтечі","Beheading of St John");
            case "Різдво Пресвятої Богородиці":return tr("Різдво Богородиці","Nativity of Theotokos");
            case "Воздвиження Хреста Господнього":return tr("Воздвиження Хреста","Exaltation of the Cross");
            case "Покрова Пресвятої Богородиці":return tr("Покрова Богородиці","Protection of Theotokos");
            case "Введення в храм Пресвятої Богородиці":return tr("Введення в храм","Entry of the Theotokos");
            case "Преподобного Феодосія Великого":return tr("Прп. Феодосія Вел.","St Theodosius the Great");
            case "Преподобного Антонія Великого":return tr("Прп. Антонія Вел.","St Anthony the Great");
            case "Преподобного Євфимія Великого":return tr("Прп. Євфимія Вел.","St Euthymius the Great");
            case "Святителя Григорія Богослова":return tr("Свт. Григорія Богослова","St Gregory the Theologian");
            case "Перенесення мощей Іоана Золотоустого":return tr("Мощі Іоана Золотоустого","Relics: Chrysostom");
            case "Собор трьох святителів":return tr("Трьох святителів","Three Hierarchs");
            case "Перше й друге знайдення глави Іоана Предтечі":return tr("Глава Предтечі (1–2)","St John’s Head (1–2)");
            case "Сорока мучеників Севастійських":return tr("40 мчч. Севастійських","40 Martyrs of Sebaste");
            case "Великомученика Юрія Переможця":return tr("Вмч. Юрія Переможця","St George");
            case "Апостола і євангелиста Марка":return tr("Ап. Марка","Ap. Mark");
            case "Апостола Якова Зеведеєва":return tr("Ап. Якова Зеведеєва","Ap. James (Zebedee)");
            case "Апостола і євангелиста Іоана Богослова":return tr("Ап. Іоана Богослова","St John the Theologian");
            case "Рівноапостольних Кирила й Методія":return tr("Кирила й Методія","Cyril and Methodius");
            case "Рівноапостольних Константина й Олени":return tr("Константина й Олени","Constantine & Helen");
            case "Третє знайдення глави Іоана Предтечі":return tr("Глава Предтечі (3-тє)","St John’s Head (3rd)");
            case "Апостола Юди, брата Господнього":return tr("Ап. Юди","Ap. Jude");
            case "Рівноапостольного князя Володимира":return tr("Кн. Володимира","Prince Volodymyr");
            case "Апостола Матфія":return tr("Ап. Матфія","Ap. Matthias");
            case "Преподобного Харитона Сповідника":return tr("Прп. Харитона","St Chariton");
            case "Апостола Фоми":return tr("Ап. Фоми","Ap. Thomas");
            case "Апостола Якова Алфеєва":return tr("Ап. Якова Алфеєва","Ap. James (Alphaeus)");
            case "Апостола і євангелиста Луки":return tr("Ап. Луки","Ap. Luke");
            case "Великомученика Димитрія Солунського":return tr("Вмч. Димитрія","St Demetrius");
            case "Собор Архістратига Михаїла та інших Небесних Сил":return tr("Собор арханг. Михаїла","Archangel Michael");
            case "Святителя Іоана Золотоустого":return tr("Свт. Іоана Золотоустого","St John Chrysostom");
            case "Апостола Филипа":return tr("Ап. Филипа","Ap. Philip");
            case "Апостола і євангелиста Матфея":return tr("Ап. Матфея","Ap. Matthew");
            case "Апостола Андрія Первозваного":return tr("Ап. Андрія","Ap. Andrew");
            case "Преподобного Сави Освяченого":return tr("Прп. Сави Освяченого","St Sabbas the Sanctified");
            case "Святителя Миколая Чудотворця":return tr("Свт. Миколая","St Nicholas");
            case "Торжество Православ’я":return tr("Торжество Православ’я","Orthodoxy Sunday");
            case "Святителя Григорія Палами":return tr("Свт. Григорія Палами","St Gregory Palamas");
            case "Хрестопоклонна неділя":return tr("Хрестопоклонна","Veneration of the Cross");
            case "Преподобного Іоана Ліствичника":return tr("Прп. Іоана Ліствичника","St John Climacus");
            case "Преподобної Марії Єгипетської":return tr("Прп. Марії Єгипетської","St Mary of Egypt");
            case "Неділя всіх святих":return tr("Всіх святих","All Saints");
            case "Неділя всіх святих землі Української":return tr("Всіх святих України","All Saints of Ukraine");
            default:return o.en()?e.en:e.uk;
        }
    }
    /** Uniform short labels for the narrow month columns of the annual
     * poster. Each title identifies the same event as the full flip list;
     * abbreviations replace repeated titles, never an event or date. */
    private String wallEvent(FeastCalculator.Event e){
        switch(e.uk){
            case "Вознесіння Господнє":return tr("Вознесіння","Ascension");
            case "П’ятидесятниця":return tr("Свята Тройця","Pentecost");
            case "Покрова Пресвятої Богородиці":return tr("Покрова","Protection of Mary");
            case "Успіння Пресвятої Богородиці":return tr("Успіння","Dormition");
            case "Різдво Пресвятої Богородиці":return tr("Різдво Богородиці","Mary’s Nativity");
            case "Введення в храм Пресвятої Богородиці":return tr("Введення в храм","Entry to Temple");
            case "Стрітення Господнє":return tr("Стрітення","Meeting of Lord");
            case "Воздвиження Хреста Господнього":return tr("Воздвиж. Хреста","Exaltation of Cross");
            case "Усікновення глави Іоана Предтечі":return tr("Усікн. Предтечі","Beheading of John");
            case "Апостолів Петра і Павла":return tr("Петра і Павла","Sts Peter and Paul");
            case "Троїцька поминальна субота":return tr("Троїцька субота","Trinity Mem. Sat.");
            case "Преподобного Феодосія Великого":return tr("Феодосія Вел.","Theodosius Great");
            case "Преподобного Антонія Великого":return tr("Антонія Вел.","Anthony the Great");
            case "Преподобного Євфимія Великого":return tr("Євфимія Вел.","Euthymius Great");
            case "Святителя Григорія Богослова":return tr("Григорія Богосл.","Gregory Theol.");
            case "Перенесення мощей Іоана Золотоустого":return tr("Мощі Золотоуст.","Relics: Chrysostom");
            case "Перше й друге знайдення глави Іоана Предтечі":return tr("Глава Іоана (1–2)","John’s Head (1–2)");
            case "Сорока мучеників Севастійських":return tr("40 мчч. Севаст.","40 of Sebaste");
            case "Великомученика Юрія Переможця":return tr("Вмч. Юрія","St George");
            case "Апостола Якова Зеведеєва":return tr("Якова Зевед.","James (Zebedee)");
            case "Апостола і євангелиста Іоана Богослова":return tr("Іоана Богосл.","John Theologian");
            case "Рівноапостольних Кирила й Методія":return tr("Кирила й Методія","Cyril & Methodius");
            case "Рівноапостольних Константина й Олени":return tr("Конст. й Олени","Constantine & Helen");
            case "Третє знайдення глави Іоана Предтечі":return tr("Глава Іоана (3-тє)","John’s Head (3rd)");
            case "Апостола Якова Алфеєва":return tr("Якова Алф.","James (Alphaeus)");
            case "Собор Архістратига Михаїла та інших Небесних Сил":return tr("Арханг. Михаїла","Archangel Michael");
            case "Святителя Іоана Золотоустого":return tr("Іоана Золотоуст.","John Chrysostom");
            case "Преподобного Сави Освяченого":return tr("Сави Освяч.","Sabbas Sanctified");
            case "Торжество Православ’я":return tr("Торж. Правосл.","Orthodoxy Sunday");
            case "Святителя Григорія Палами":return tr("Григорія Палами","Gregory Palamas");
            case "Хрестопоклонна неділя":return tr("Хрестопоклонна","Cross Sunday");
            case "Преподобного Іоана Ліствичника":return tr("Іоана Ліствич.","John Climacus");
            case "Преподобної Марії Єгипетської":return tr("Марії Єгипет.","Mary of Egypt");
            case "Неділя всіх святих землі Української":return tr("Святих України","Saints of Ukraine");
            default:return shortEvent(e);
        }
    }
    private String eventLine(FeastCalculator.Event e,boolean brief){
        return String.format(Locale.ROOT,"%02d  ",CalendarMath.fromJulianDayGregorian(e.jdn)[2])+
            (brief?shortEvent(e):(o.en()?e.en:e.uk));
    }
    private String noMonthEvents(){
        return tr("Немає дат із річного переліку свят","No dates from the annual feast list");
    }
    /** Derive a compact daily label from the same localized calendar entry.
     * Parenthesized dates and long group enumerations are not needed in a cell. */
    private String conciseName(String raw){
        String value=raw.replaceAll("\\s*\\([^)]*\\)","").replaceAll("\\s+"," ").trim();
        int colon=value.indexOf(':');
        if(colon>0){
            String before=value.substring(0,colon).trim();
            // A named synaxis or martyr group is meaningful without the list;
            // retain the first named individual after generic headings.
            if(before.matches("(?iu).*(Собор|мчч|отрок|Martyrs|Synaxis|Youths).*")&&!before.matches("(?iu)^(Апп\\. «?від 70-ти»?|Apostles of the Seventy)$"))
                value=before;
        }
        value=value.replaceAll("[.,;: ]+$","");
        if(o.en()){
            value=value.replaceFirst("(?i)^Venerable ","Ven. ")
                .replaceFirst("(?i)^Hieromartyrs? ","Hierom. ")
                .replaceFirst("(?i)^Great Martyrs? ","Gt. Mart. ")
                .replaceFirst("(?i)^Martyrs? ","Mart. ")
                .replaceFirst("(?i)^Apostles? ","Ap. ")
                .replaceFirst("(?i)^Prophet ","Proph. ")
                .replaceFirst("(?i)^Equal-to-the-Apostles ","St ")
                .replaceAll("(?i) of (the )?Most Holy Theotokos"," of the Theotokos");
        }else{
            value=value.replaceFirst("^Великомученика ","Вмч. ")
                .replaceFirst("^Святителя ","Свт. ")
                .replaceFirst("^Преподобного ","Прп. ")
                .replaceFirst("^Преподобної ","Прп. ")
                .replaceFirst("^Апостола ","Ап. ")
                .replace("Пресвятої Богородиці","Богородиці");
        }
        // A group commemorated together may have dozens of names. Its first
        // member and group marker remain faithful in a deliberately short cell.
        String[] fragments=value.split(o.en()?"(?i),? and with (him|her|them) |,? and others":"(?:,? і з ним[и]? |,? та інших|,? та iнших)");
        if(fragments.length>1)value=fragments[0].trim();
        return value.isEmpty()?raw.trim():value;
    }
    /** Reviewed short forms of unusually long commemorations in the bilingual
     * menologion. Keys are church-calendar month/day, never civil dates.
     * Only one identifiable commemoration is printed in each small cell. */
    private String shortFixed(PrintDay p){
        switch(p.date.old[1]*100+p.date.old[2]){
            case 107:return tr("Собор Іоана Предтечі","Synaxis of St John");
            case 127:return tr("Мощі Іоана Золотоустого","Relics: Chrysostom");
            case 129:return tr("Мощі Ігнатія Богоносця","Relics: St Ignatius");
            case 130:return tr("Трьох святителів","Three Hierarchs");
            case 131:return tr("Безсрр. Кира й Іоана","Sts Cyrus and John");
            case 208:return tr("Вмч. Феодора Стратилата","Theodore Stratelates");
            case 209:return tr("Мч. Никифора","Mart. Nicephorus");
            case 210:return tr("Сщмч. Харалампія","St Charalampus");
            case 211:return tr("Сщмч. Власія","St Blaise of Sebaste");
            case 212:return tr("Іверська ікона","Iveron Icon");
            case 216:return tr("Мчч. Памфіла й інших","Mart. Pamphilus");
            case 217:return tr("Вмч. Феодора Тирона","St Theodore Tyron");
            case 223:return tr("Сщмч. Полікарпа","St Polycarp of Smyrna");
            case 224:return tr("Глава Предтечі (1–2)","St John’s Head (1–2)");
            case 225:return tr("Свт. Тарасія","St Tarasius");
            case 307:return tr("Єпископи Херсонесу","Bishops of Chersonesus");
            case 310:return tr("Мч. Кодрата","Mart. Quadratus");
            case 311:return tr("Свт. Софронія","St Sophronius");
            case 319:return tr("Хрисанфа і Дарії","Chrysanthus and Daria");
            case 320:return tr("Отці обителі св. Сави","Martyrs of St Sabbas");
            case 323:return tr("Прмч. Никона","St Nikon");
            case 331:return tr("Сщмч. Іпатія","St Hypatius");
            case 410:return tr("Мч. Терентія","Mart. Terence");
            case 416:return tr("Мц. Агапії","Mart. Agapia");
            case 420:return tr("Прп. Феодора Трихини","St Theodore Trichinas");
            case 421:return tr("Сщмч. Януарія","St Januarius");
            case 424:return tr("Мч. Сави Стратилата","St Sabbas Stratelates");
            case 427:return tr("Ап. Симеона","Ap. Symeon");
            case 502:return tr("Свт. Афанасія Великого","St Athanasius");
            case 504:return tr("Мц. Пелагеї","Mart. Pelagia");
            case 513:return tr("Мц. Гликерії","Mart. Glyceria");
            case 518:return tr("Отці семи Соборів","Fathers of 7 Councils");
            case 521:return tr("Вишгородська ікона","Vyshhorod Icon");
            case 524:return tr("Прп. Симеона Стовпника","St Symeon Stylite");
            case 525:return tr("Глава Предтечі (3-тє)","St John’s Head (3rd)");
            case 528:return tr("Прп. Микити Сповідника","St Nicetas Confessor");
            case 529:return tr("Мц. Феодосії","Mart. Theodosia");
            case 530:return tr("Прп. Ісаакія Сповідника","St Isaac Confessor");
            case 602:return tr("Свт. Никифора Сповідника","St Nicephorus");
            case 603:return tr("Мч. Лукиліана","Mart. Lucillian");
            case 609:return tr("Свт. Кирила Олекс.","St Cyril of Alexandria");
            case 610:return tr("Сщмч. Тимофія","St Timothy of Prusa");
            case 616:return tr("Свт. Тихона","St Tikhon of Amathus");
            case 617:return tr("Мч. Мануїла","Mart. Manuel");
            case 618:return tr("Мч. Леонтія","Mart. Leontius");
            case 625:return tr("Прмц. Февронії","Ven. Mart. Febronia");
            case 630:return tr("Собор 12 апостолів","Synaxis of 12 Apostles");
            case 702:return tr("Риза Богородиці","Robe of the Theotokos");
            case 709:return tr("Сщмч. Панкратія","St Pancratius");
            case 722:return tr("Марії Магдалини","St Mary Magdalene");
            case 723:return tr("Почаївська ікона","Pochaiv Icon");
            case 725:return tr("Успіння прав. Анни","Dormition of St Anna");
            case 727:return tr("Вмч. Пантелеймона","St Panteleimon");
            case 728:return tr("Ап. Прохора","Ap. Prochorus");
            case 802:return tr("Мощі св. Стефана","Relics of St Stephen");
            case 810:return tr("Мч. Лаврентія","Mart. Laurence");
            case 811:return tr("Мч. Євпла","Mart. Euplus");
            case 813:return tr("Мощі прп. Максима","Relics of St Maximus");
            case 819:return tr("Мч. Андрія Стратилата","Mart. Andrew Stratelates");
            case 825:return tr("Мощі ап. Варфоломія","Relics: Bartholomew");
            case 830:return tr("Свт. Олександра","St Alexander");
            case 831:return tr("Пояс Богородиці","Cincture of the Theotokos");
            case 901:return tr("Церковне новоліття","Church New Year");
            case 902:return tr("Мч. Маманта","Mart. Mamas");
            case 904:return tr("Сщмч. Вавили","St Babylas");
            case 912:return tr("Сщмч. Автонома","St Autonomus");
            case 920:return tr("Вмч. Євстафія Плакиди","St Eustathius Placidas");
            case 925:return tr("Прп. Єфросинії","St Euphrosyne");
            case 926:return tr("Ап. Іоана Богослова","St John the Theologian");
            case 930:return tr("Григорія Вірменського","St Gregory of Armenia");
            case 1003:return tr("Сщмч. Дионисія Ареопагіта","St Dionysius the Areopagite");
            case 1014:return tr("Мч. Назарія","Mart. Nazarius");
            case 1023:return tr("Якова, брата Госп.","James, Lord’s brother");
            case 1024:return tr("Мч. Арефи","Mart. Arethas");
            case 1028:return tr("Мц. Параскеви","Mart. Parasceva");
            case 1102:return tr("Мч. Акиндина","Mart. Acindynus");
            case 1105:return tr("Мч. Галактіона","Mart. Galaction");
            case 1108:return tr("Собор архангела Михаїла","Synaxis: Archangel Michael");
            case 1116:return tr("Ап. Матфея","Ap. Matthew");
            case 1117:return tr("Свт. Григорія Чудотворця","St Gregory Wonderworker");
            case 1123:return tr("Свт. Амфилохія","St Amphilochius");
            case 1128:return tr("Стефана Нового","St Stephen the New");
            case 1129:return tr("Мч. Парамона","Mart. Paramon");
            case 1206:return tr("Свт. Миколая Чудотворця","St Nicholas");
            case 1214:return tr("Мч. Фирса","Mart. Thyrsus");
            case 1217:return tr("Даниїла й трьох отроків","Daniel & Three Youths");
            case 1221:return tr("Мц. Юліянії","Mart. Juliana");
            case 1222:return tr("Вмц. Анастасії","St Anastasia");
            case 1224:return tr("Різдвяний святвечір","Christmas Eve");
            case 1227:return tr("Першомуч. Стефана","St Stephen Protomartyr");
            default:return "";
        }
    }
    /** Short labels for the named movable commemorations, using their
     * actually resolved title (including the transferred Great Canon). */
    private String shortMoving(PrintDay p){
        String moving=CommemorationUi.movingTitle(p.date);
        if(moving.isEmpty())return "";
        if(p.date.movable().startsWith("Стояння преподобної Марії Єгипетської"))
            return tr("Стояння Марії Єгипетської","Canon of St Mary");
        switch(p.date.jdn-p.date.calendarStyle.pascha(p.date.civil[0])){
            case -77:return tr("Неділя Закхея","Zacchaeus Sunday");
            case -70:return tr("Митаря й фарисея","Publican & Pharisee");
            case -63:return tr("Блудного сина","Prodigal Son");
            case -56:return tr("Неділя м’ясопусна","Meatfare Sunday");
            case -57:return tr("Вселенська пом. субота","Universal Memorial Sat.");
            case -50:return tr("Собор прп. отців","Synaxis of the Ascetics");
            case -49:return tr("Прощена неділя","Forgiveness Sunday");
            case -43:return tr("Вмч. Феодора Тирона","St Theodore Tyron");
            case -42:return tr("Торжество Православ’я","Orthodoxy Sunday");
            case -36:return tr("2-га пом. субота","2nd Memorial Sat.");
            case -35:return tr("Свт. Григорія Палами","St Gregory Palamas");
            case -29:return tr("3-тя пом. субота","3rd Memorial Sat.");
            case -28:return tr("Хрестопоклонна","Veneration of the Cross");
            case -22:return tr("4-та пом. субота","4th Memorial Sat.");
            case -21:return tr("Прп. Іоана Ліствичника","St John Climacus");
            case -15:return tr("Похвала Богородиці","Akathist Saturday");
            case -14:return tr("Прп. Марії Єгипетської","St Mary of Egypt");
            case 7:return tr("Фомина неділя","Thomas Sunday");
            case 14:return tr("Жінок-мироносиць","Myrrhbearers");
            case 21:return tr("Неділя розслабленого","Paralytic Sunday");
            case 24:return tr("Переполовення","Mid-Pentecost");
            case 28:return tr("Неділя самарянки","Samaritan Woman");
            case 31:return tr("Відд. Переполовення","Mid-Pentecost end");
            case 35:return tr("Неділя сліпого","Blind Man Sunday");
            case 38:return tr("Віддання Пасхи","Pascha leave-taking");
            case 42:return tr("Отці І Собору","Fathers of Nicaea I");
            case 47:return tr("Відд. Вознесіння","Ascension leave-taking");
            case 55:return tr("Відд. П’ятидесятниці","Pentecost leave-taking");
            case 56:return tr("Неділя всіх святих","All Saints Sunday");
            case 63:return tr("Всіх святих України","All Saints of Ukraine");
            default:return conciseName(moving);
        }
    }
    /** Complete, source-derived short forms. A small cell may name one
     * saint rather than all their epithets; type never shrinks to fit. */
    private List<String> compactCellNames(String value){
        LinkedHashSet<String> names=new LinkedHashSet<>();
        names.add(value);
        switch(value){
            case "Хрестопоклонна":names.add("Хресто-\nпоклонна");break;
            case "Veneration of the Cross":names.add("Cross Sunday");break;
            case "Преображення":names.add("Преобра-\nження");break;
            case "Transfiguration":names.add("Transfigu-\nration");break;
            case "Благовіщення":names.add("Благові-\nщення");break;
            case "Воздвиження Хреста":names.add("Воздвиж. Хреста");break;
            case "Собор арханг. Михаїла":case "Собор архангела Михаїла":
                names.add("Арханг. Михаїла");break;
            case "П’ятидесятниця":names.add("Свята Тройця");break;
            case "Богоявлення":names.add("Бого-\nявлення");break;
            case "Переполовення":names.add("Переполо-\nвення");break;
            case "Відд. Переполовення":names.add("Відд. Перепол.");break;
            case "Відд. П’ятидесятниці":names.add("Відд. Тройці");break;
        }
        String ranks=o.en()?"(?iu)^(?:Sts?|Ven\\.?(?: Mart\\.)?|Hierom\\.|Gt\\. Mart\\.|Mart\\.|Ap\\.|Proph\\.) +":
            "(?iu)^(?:Св|Свтт?|Прпп?|Мчч?|Мцц?|Сщмчч?|Прмчч?|Прмцц?|Вмчч?|Вмцц?|Апп?|Прор|Правв?|Бл[гж]в?)\\. +";
        String core=value.replaceFirst(ranks,"").trim();
        if(!core.equals(value)&&!core.isEmpty()){
            String rank=value.substring(0,value.length()-core.length()).trim();
            int comma=core.indexOf(',');
            String clause=comma>0?core.substring(0,comma).trim():core;
            if(!clause.isEmpty()&&Character.isUpperCase(clause.charAt(0))){
                names.add(rank+" "+clause);
                String first=clause.split(" ")[0].replaceAll("[.,;:…()]+$","");
                if(!first.isEmpty()&&Character.isUpperCase(first.charAt(0))&&
                        !Arrays.asList("Bishop","Archbishop","Patriarch","Holy","Great","The","Єпископа",
                            "Архиєпископа","Патріярха","Святого","Святих").contains(first)){
                    String singular=rank.replace("Sts","St").replace("Свтт.","Свт.")
                        .replace("Прпп.","Прп.").replace("Мчч.","Мч.").replace("Мцц.","Мц.")
                        .replace("Сщмчч.","Сщмч.").replace("Прмчч.","Прмч.")
                        .replace("Прмцц.","Прмц.").replace("Вмчч.","Вмч.").replace("Вмцц.","Вмц.")
                        .replace("Апп.","Ап.").replace("Правв.","Прав.");
                    names.add(singular+" "+first);
                    names.add(first);
                }
            }
        }
        return new ArrayList<>(names);
    }
    private List<String> dailyNames(PrintDay p){
        LinkedHashSet<String> choices=new LinkedHashSet<>();
        for(FeastCalculator.Event e:monthEvents(p.date.civil[1]))if(e.jdn==p.date.jdn)choices.add(shortEvent(e));
        String moving=shortMoving(p);
        if(!moving.isEmpty())choices.add(moving);
        String fixed=shortFixed(p);
        if(!fixed.isEmpty())choices.add(fixed);
        if(!p.record.feast.isEmpty())choices.add(conciseName(p.record.feast));
        // The principal feast stays first. If an exceptionally long label
        // cannot fit, a whole alternate saint from that day is still valid.
        for(String name:p.record.saints)choices.add(conciseName(name));
        for(String name:p.titles)choices.add(conciseName(name));
        if(!p.record.note.isEmpty())choices.add(conciseName(p.record.note));
        choices.remove("");
        if(choices.isEmpty())throw new IllegalStateException("Missing daily print title: "+p.date.jdn);
        LinkedHashSet<String> compact=new LinkedHashSet<>();
        for(String choice:choices)compact.addAll(compactCellNames(choice));
        return new ArrayList<>(compact);
    }
    private boolean cellLineFits(String value,float size,float width){
        // Text advance alone can understate the final glyph outline
        // (e.g. an English line ending "of"). Choose a different wrap or
        // source-derived abbreviation, never squeeze the font.
        if(measure(value,size,serif)>width-.2f)return false;
        RectF b=glyphInk(value,size,serif),ref=glyphInk(ROLE_LETTERS,size,serif);
        float baseline=(FLIP_CELL_LEADING-ref.top-ref.bottom)/2;
        return b.width()<=width-.2f && baseline+b.top>=.05f && baseline+b.bottom<=FLIP_CELL_LEADING-.05f;
    }
    private List<String> wrapCell(String value,float size,float width,int maxLines){
        ArrayList<String> lines=new ArrayList<>();
        if(value.contains("\n")){
            for(String line:value.split("\n")){
                if(line.isEmpty()||!cellLineFits(line,size,width))return null;
                lines.add(line);
            }
            return lines.size()<=maxLines?lines:null;
        }
        String current="";
        for(String word:value.split(" ")){
            String next=current.isEmpty()?word:current+" "+word;
            if(cellLineFits(next,size,width)){current=next;continue;}
            if(current.isEmpty()||lines.size()+1>=maxLines||!cellLineFits(word,size,width))return null;
            lines.add(current);current=word;
        }
        if(!current.isEmpty())lines.add(current);
        return lines.isEmpty()?null:lines;
    }
    private static final float FLIP_CIVIL=16,FLIP_CHURCH=8.8f,FLIP_WEEK=12.5f,
        FLIP_CELL=7.4f,FLIP_CELL_LEADING=9.1f,FLIP_EVENT=9.2f,WALL_CIVIL=11.5f,WALL_CHURCH=6.1f,
        WALL_WEEK=9.5f,WALL_EVENT=8.4f;
    private static final String ROLE_DIGITS="0123456789.",ROLE_LETTERS="АЇЙҐДЦЩÁÅgjpqy";
    /** Center a fixed type role by the same reference baseline. No font
     * reduction, stretching, or clipping to accommodate an individual word. */
    private void fixedInk(String value,String reference,float x,float top,float width,float height,
            float size,float padX,float padY,int color,Typeface face){
        RectF b=glyphInk(value,size,face),ref=glyphInk(reference,size,face);
        float baseline=top+(height-ref.top-ref.bottom)/2;
        if(b.width()>width-2*padX+.08f||baseline+b.top<top+padY-.15f||
                baseline+b.bottom>top+height-padY+.15f)
            throw new IllegalArgumentException("Fixed print type does not fit: "+value);
        text(value,x+width/2-b.centerX(),baseline,size,color,face);
    }
    private void fixedMonthRibbon(String name,float x,float top,float width,float height,
            float size,float mark,float scale){
        fill(x,top,x+width,top+height,red);
        float edge=Math.min(2*scale,height*.13f);
        line(x+2*scale,top+edge,x+width-2*scale,top+edge,gold);
        line(x+2*scale,top+height-edge,x+width-2*scale,top+height-edge,gold);
        float inset=Math.min(width*.10f,height*.80f),insideTop=top+edge+.25f*scale,insideH=height-2*edge-.5f*scale;
        fixedInk("Α","ΑΩ",x,insideTop,2*inset,insideH,mark,.4f*scale,.3f*scale,Color.WHITE,serif);
        fixedInk("Ω","ΑΩ",x+width-2*inset,insideTop,2*inset,insideH,mark,.4f*scale,.3f*scale,Color.WHITE,serif);
        fixedInk(name,"АЇЙҐДЦЩABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789·",x+inset+mark+2*scale,insideTop,
            width-2*inset-2*mark-4*scale,insideH,size,.5f*scale,.3f*scale,Color.WHITE,serifBold);
    }
    private void cellLabel(PrintDay p,float x,float top,float width,float height){
        List<String> lines=null;
        for(String name:dailyNames(p)){
            lines=wrapCell(name,FLIP_CELL,width-2,2);
            if(lines!=null)break;
        }
        if(lines==null)throw new IllegalStateException("No fixed-size commemoration: "+p.date.jdn+" "+dailyNames(p));
        float lh=FLIP_CELL_LEADING,yy=top+(height-lines.size()*lh)/2;
        for(String name:lines){
            fixedInk(name,ROLE_LETTERS,x,yy,width,lh,FLIP_CELL,1,.1f,p.great||p.sunday?red:ink,serif);
            yy+=lh;
        }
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
        grid(m,x,top,width,height,compact,false);
    }
    private void grid(int m,float x,float top,float width,float height,boolean compact,boolean dailyLabels){
        String[] week=o.en()?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
        int offset=Math.floorMod(date(m,1).jdn,7);
        int rows=(offset+days(m)+6)/7;
        float scale=compact?w/1191f:dailyLabels?1:w/595f;
        float cw=width/7f,header=compact?15*scale:dailyLabels?23:23*scale,ch=(height-header)/rows;
        float weekSize=compact?WALL_WEEK*scale:dailyLabels?FLIP_WEEK:12*scale;
        float civilSize=compact?WALL_CIVIL*scale:dailyLabels?FLIP_CIVIL:20*scale;
        float churchSize=compact?WALL_CHURCH*scale:dailyLabels?FLIP_CHURCH:10*scale;
        fill(x,top,x+width,top+header,o.color?0xfff7f1e4:0xffeeeeee);
        String refWeek=String.join("",week);
        for(int i=0;i<7;i++)
            fixedInk(week[i],refWeek,x+i*cw,top,cw,header,weekSize,.5f*scale,.4f*scale,i==6?red:ink,bold);
        line(x,top+header,x+width,top+header,rule);
        for(int d=1;d<=days(m);d++){
            PrintDay p=item(m,d);ChurchDate day=p.date;int pos=offset+d-1,col=pos%7,row=pos/7;float l=x+col*cw,t=top+header+row*ch;
            TypikonRules.FastDegree fast=p.fast;
            if(fast!=TypikonRules.FastDegree.FREE&&fast!=TypikonRules.FastDegree.SPECIAL)fill(l+.5f,t+.5f,l+cw-.5f,t+ch-.5f,shade);
            if(fast==TypikonRules.FastDegree.SPECIAL)text("*",l+1*scale,t+6*scale,6*scale,ink,bold);
            boolean feast=p.great;
            boolean dual=!Arrays.equals(day.old,day.civil);
            if(dailyLabels){
                float dateH=ch*.41f;
                float numberW=dual?(cw-8)*.47f:cw-8;
                fixedInk(String.valueOf(d),ROLE_DIGITS,l+4,t+.5f,numberW,dateH-.5f,
                    civilSize,.6f,.1f,feast||col==6?red:ink,bold);
                if(dual)fixedInk(day.old[2]+"."+day.old[1],ROLE_DIGITS,l+4+numberW,t+.5f,cw-8-numberW,dateH-.5f,
                    churchSize,.4f,.1f,ink,sans);
                cellLabel(p,l+1,t+dateH,cw-2,ch-dateH-.7f);
            }else{
                float upper=ch*(dual?.57f:1f);
                fixedInk(String.valueOf(d),ROLE_DIGITS,l,t,cw,upper,civilSize,
                    .4f*scale,.2f*scale,feast||col==6?red:ink,bold);
                if(dual)fixedInk(day.old[2]+"."+day.old[1],ROLE_DIGITS,l,t+upper,cw,ch-upper,
                    churchSize,.4f*scale,.2f*scale,ink,sans);
            }
            if(feast)fill(l+cw-4*scale,t+2*scale,l+cw-1*scale,t+5*scale,red);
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
        fixedMonthRibbon(month(m).toUpperCase(o.locale)+" · "+o.year,20,30,555,32,23,12,1);
        String a=illustration?monthArt(m):null;
        float gx=187,aw=148;
        if(a!=null){
            String name=PrintArtwork.title(a,o.en());
            StaticLayout cap=layout(name,(int)aw,11,red,serif);
            float imageH=220-cap.getHeight();
            image(a,25,75,aw,imageH);
            draw(cap,25,75+imageH+5);
        }else{
            iconCross(25,75,aw,190);
            center(paschaCaption(),25+aw/2,286,8.5f,red,serif);
        }
        grid(m,gx,75,570-gx,223,false,true);ornament(297.5f,310,544);
        center(tr("ВЕЛИКІ СВЯТА Й ВАЖЛИВІ ДНІ","GREAT FEASTS AND PRINCIPAL DAYS"),
            297.5f,323,9.2f,wine,serifBold);
        List<FeastCalculator.Event> events=monthEvents(m);
        ArrayList<String> feasts=new ArrayList<>();
        for(FeastCalculator.Event e:events)feasts.add(eventLine(e,false));
        if(feasts.isEmpty())feasts.add(noMonthEvents());
        int[] columns=new int[feasts.size()];float[] positions=new float[feasts.size()];
        StaticLayout[] blocks=new StaticLayout[feasts.size()];
        boolean fits=false;
        for(int pass=0;pass<2&&!fits;pass++){
            if(pass==1&&!events.isEmpty()){
                feasts.clear();for(FeastCalculator.Event e:events)feasts.add(eventLine(e,true));
            }
            float[] tops={330,330,330};fits=true;
            for(int i=0;i<feasts.size();i++){
                int col=0;for(int j=1;j<3;j++)if(tops[j]<tops[col])col=j;
                StaticLayout l=compactLayout(feasts.get(i),176,FLIP_EVENT,ink,serif,true);
                blocks[i]=l;columns[i]=col;positions[i]=tops[col];tops[col]+=l.getHeight()+1.6f;
                if(tops[col]>394)fits=false;
            }
        }
        if(!fits)throw new IllegalArgumentException("Fixed-size flip feast list exceeds calendar layout");
        for(int i=0;i<blocks.length;i++)draw(blocks[i],20+columns[i]*187,positions[i]);
        center(panelLegend(m)+tr("  ·  Пам’яті скорочено","  ·  Commemorations abridged"),297.5f,400,8.5f,ink,serif);
        c.restore();
    }
    private void cover(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        String a=paschaArtwork();
        printFrame(595,420,13,wine);printFrame(595,420,16,gold);
        int[] seq={3,0,3,1,3,2,3};
        friezePattern(30,27,535,6.5f,seq);friezePattern(30,393,535,6.5f,seq);
        if(a!=null){
            image(a,28,45,242,289);
            fitCenter(PrintArtwork.title(a,o.en()),149,347,12,230,wine,serifBold);
            fitCenter(paschaCaption(),149,363,10.6f,230,wine,serif);
        }else{
            iconCross(28,45,242,289);
            fitCenter(paschaCaption(),149,363,10.6f,230,wine,serif);
        }
        float mid=421,width=272;
        sacred(mid,55,55,wine,gold);
        String[] lines=o.en()?new String[]{"ORTHODOX","CALENDAR"}:new String[]{"ПРАВОСЛАВНИЙ","КАЛЕНДАР"};
        for(int i=0;i<lines.length;i++)fitCenter(lines[i],mid,158+i*35,24,width,wine,serifBold);
        line(mid-125,212,mid+125,212,gold);
        fitCenter(period(),mid,290,59,width,wine,serifBold);
        fitCenter(style(),mid,326,14,width,ink,serif);
        friezePattern(307,347,228,2.5f,new int[]{3,3,3,3,3,3,3});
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
        if(art)sacred(mid,crossY,crossH,wine,gold);
        float sideInset=Math.min((classic?22:33)*s,width*.085f),ornamentR=Math.min(7*s,width*.026f);
        if(art){
            sign(x+sideInset,crossY+crossH*(classic?.59f:.55f),ornamentR,3,gold);
            sign(x+width-sideInset,crossY+crossH*(classic?.59f:.55f),ornamentR,3,gold);
        }
        float imageTop=crossY+crossH+(classic?12:9)*s,imageBottom=split-(classic?69:46)*s;
        if(art){
            // The original sample has a 7 pt inset on either side and centered aspect-preserving art.
            RectF bounds=image("pascha",x+7*s-4,imageTop-4,width-14*s+8,imageBottom-imageTop+8);
            float capY=bounds.bottom+23*s;
            fitCenter(PrintArtwork.title("pascha",o.en()),mid,capY,(classic?20:16)*s,width-6*s,wine,serifBold);
            fitCenter(paschaCaption(),mid,capY+(classic?21:16)*s,(classic?14:12)*s,width-6*s,wine,serif);
        }else{
            iconCross(x+7*s,crossY,width-14*s,split-crossY-44*s);
            fitCenter(paschaCaption(),mid,split-26*s,(classic?14:12)*s,width-6*s,wine,serif);
        }
    }
    /** One compact, measured feast list under every month of the annual
     * poster. Abbreviated event titles are readable without losing dates. */
    private void wallMonth(int m,float x,float top,float width,float height,float scale){
        float ribbonH=height*.115f;
        fixedMonthRibbon(month(m).toUpperCase(o.locale),x,top,width,ribbonH,16.5f*scale,9.5f*scale,scale);
        ArrayList<String> entries=new ArrayList<>();
        for(FeastCalculator.Event e:monthEvents(m))entries.add(String.format(Locale.ROOT,"%02d  ",
            CalendarMath.fromJulianDayGregorian(e.jdn)[2])+wallEvent(e));
        if(entries.isEmpty())entries.add(tr("Без дат із річного переліку","No annual-list dates"));
        // Preserve the date grid. Choose one or two ordered columns for
        // the month list by measured total height, not a fixed line count.
        float fs=WALL_EVENT*scale,feastH=0,gridTop=top+ribbonH+3*scale,maxList=height*.33f,entryGap=.6f*scale;
        StaticLayout[] layouts=null;
        int cut=entries.size(),columnCount=1;
        {
            float best=Float.POSITIVE_INFINITY;
            for(int cols=1;cols<=(entries.size()>3?2:1);cols++){
                float colW=width/cols;
                StaticLayout[] test=new StaticLayout[entries.size()];
                float[] sums=new float[entries.size()+1];
                for(int i=0;i<entries.size();i++){
                    test[i]=compactLayout(entries.get(i),(int)(colW-5*scale),fs,ink,serif,true);
                    sums[i+1]=sums[i]+test[i].getHeight()+entryGap;
                }
                int split=entries.size();float need=sums[split];
                if(cols==2){
                    need=Float.POSITIVE_INFINITY;
                    for(int i=1;i<entries.size();i++){
                        float high=Math.max(sums[i],sums[entries.size()]-sums[i]);
                        if(high<need){need=high;split=i;}
                    }
                }
                if(need<best){best=need;layouts=test;cut=split;columnCount=cols;}
            }
            feastH=best;
            if(feastH>maxList)throw new IllegalArgumentException("Fixed-size month feast list exceeds annual poster layout");
        }
        float listTop=top+height-feastH-3*scale;
        grid(m,x,gridTop,width,listTop-gridTop-3*scale,true);
        line(x+1*scale,listTop-1*scale,x+width-1*scale,listTop-1*scale,gold);
        float yy=listTop,colW=width/columnCount;
        for(int i=0;i<layouts.length;i++){
            if(i==cut)yy=listTop;
            draw(layouts[i],x+2*scale+(i>=cut?colW:0),yy);
            yy+=layouts[i].getHeight()+entryGap;
        }
    }
    private void wall(){
        begin();
        float margin=w*(40f/1191),header=w*(94f/1191),footer=Math.max(h*.075f,60f);
        printFrame(w,h,8*w/1191f,wine);printFrame(w,h,12*w/1191f,gold);
        posterHeading(margin,header);
        float top=o.month==0?106*w/1191f:header+margin*.25f,bottom=o.month==0?775*h/842f:h-footer;
        String a=o.month==0?paschaArtwork():monthArt(o.month);
        boolean illustrated=a!=null;
        float gap=o.month==0?13*w/1191f:w*.012f;
        // Reserve the historical central column, whether or not art exists.
        float artW=o.month==0?293*w/1191f:w*.32f;
        float usableW=w-2*margin-artW-2*gap;
        if(o.month==0){
            float cw=usableW/4f,ch=(bottom-top-gap)/3f;
            for(int m=1;m<=12;m++){
                int col=(m-1)%2,row=(m-1)%6/2;
                float x=margin+col*cw+(m>6?2*cw+artW+2*gap:0),yy=top+row*ch;
                wallMonth(m,x+gap*.25f,yy,cw-gap*.5f,ch-3*w/1191f,w/1191f);
            }
            float cx=margin+usableW/2+gap;
            float split=510*h/842f;
            referencePaschalCenter(cx,artW,top,split,false,illustrated);
            referenceFastingPanel(cx,split+4*w/1191f,artW,bottom-split-4*w/1191f,false,w/1191f);
        }else{
            if(illustrated){
                sacred(margin+artW/2,top+4,Math.min(artW*.20f,54),red,gold);
                image(a,margin,top+Math.min(artW*.20f,54)+12,artW,bottom-top-gap-Math.min(artW*.20f,54)-12);
            }else{
                iconCross(margin,top,artW,bottom-top-28*w/1191f);
                fitCenter(paschaCaption(),margin+artW/2,bottom-14*w/1191f,12*w/1191f,artW,red,serif);
            }
            float gx=margin+artW+2*gap;
            float ribbonH=Math.min(38*w/595f,(bottom-top-gap)*.10f);
            fixedMonthRibbon(month(o.month).toUpperCase(o.locale),gx,top,usableW,ribbonH,16*w/595f,9*w/595f,w/595f);
            grid(o.month,gx,top+ribbonH+gap*.3f,usableW,bottom-top-gap-ribbonH-gap*.3f,false);
        }
        line(margin,bottom,w-margin,bottom,gold);
        center(legend(),w/2f,o.month==0?798*h/842f:bottom+footer*.19f,8*w/1191f,ink,serif);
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
        if(o.style==CalendarStyle.GREGORIAN)
            fitCenter(tr("Пасхалія: Фінляндська Православна Церква · ort.fi",
                "Paschalion: Orthodox Church of Finland · ort.fi"),mid,ph*.299f,9,pw-60,ink,serif);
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
            float artW=usableW*.22f,col=(usableW-artW-3*gap)/3f;
            for(int i=0;i<3;i++){
                int first=i*11+1,last=Math.min(days(o.month),(i+1)*11);
                if(first<=last)monthList(o.month,first,last,margin+i*(col+gap)+(i>=1?artW+gap:0),top,col,usableH,blue);
            }
            if(illustrated){
                float cx=margin+col+gap;
                float crossH=Math.min(artW*.24f,usableH*.12f);
                sacred(cx+artW/2,top+4,crossH,red,gold);
                image(a,cx,top+crossH+12,artW,usableH*.80f-crossH-12);
                fitCenter(PrintArtwork.title(a,o.en()),cx+artW/2,top+usableH*.85f,Math.min(artW/12,20),artW,red,serifBold);
            }else{
                float cx=margin+col+gap;
                iconCross(cx,top+4,artW,usableH*.80f);
                fitCenter(paschaCaption(),cx+artW/2,top+usableH*.85f,Math.min(artW/12,20),artW,red,serifBold);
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
        boolean illustrated=paschaArtwork()!=null;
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
                    referencePaschalCenter(artX,artW,top,divider,true,illustrated);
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
