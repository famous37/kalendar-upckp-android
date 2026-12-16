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
    static final int FULL=0, FLIP=1, WALL=2, CLASSIC=3, A5=0, A4=1, A3=2, TWO_UP=3, A2=4, A1=5;
    static final class Options {
        final int year,month,mode,paper;
        final CalendarStyle style;
        final Locale locale;
        final boolean art,color;
        Options(int year,int month,int mode,int paper,CalendarStyle style,Locale locale,boolean art,boolean color){
            if(year<2||year>9998||month<0||month>12||mode<0||mode>3||paper<0||paper>5||(paper==TWO_UP&&mode!=FLIP)
                    ||(mode==CLASSIC&&paper!=A2&&paper!=A1)
                    ||(mode==WALL&&month==0&&(paper==A5||paper==A4)))
                throw new IllegalArgumentException("Invalid print options");
            this.year=year;this.month=month;this.mode=mode;this.paper=paper;this.style=style;this.locale=locale;this.art=mode!=FULL&&art;this.color=color;
        }
        boolean en(){return "en".equals(locale.getLanguage());}
        int first(){return month==0?1:month;}
        int last(){return month==0?12:month;}
        int[] size(){
            if(paper==TWO_UP)return new int[]{595,842};
            int a=paper==A5?420:paper==A4?595:paper==A3?842:paper==A2?1191:1684;
            int b=paper==A5?595:paper==A4?842:paper==A3?1191:paper==A2?1684:2384;
            return mode==FULL?new int[]{a,b}:new int[]{b,a};
        }
    }
    private final Context ctx;
    private final CalendarData data;
    private final Options o;
    private final PdfDocument doc=new PdfDocument();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Typeface serif,serifBold,sans=Typeface.create("sans-serif",Typeface.NORMAL),bold=Typeface.create("sans-serif",Typeface.BOLD);
    private final int ink,red,gold,shade,rule,w,h;
    private final LinkedHashSet<String> used=new LinkedHashSet<>();
    private final PrintDay[][] calendar=new PrintDay[12][];
    private PdfDocument.Page page;
    private Canvas c;
    private float y;
    private int n;
    private CalendarPrintPdf(Context ctx,CalendarData data,Options o){
        this.ctx=ctx;this.data=data;this.o=o;int[] size=o.size();w=size[0];h=size[1];
        serif=Typeface.createFromAsset(ctx.getAssets(),"fonts/NotoSerif-Regular.ttf");
        serifBold=Typeface.create(serif,Typeface.BOLD);
        ink=o.color?0xff27221e:0xff333333;
        red=o.color?0xff60242d:Color.BLACK;
        gold=o.color?0xff94703b:0xff777777;
        shade=o.color?0xfff2eadb:0xffeaeaea;
        rule=o.color?0xffd3c8b6:0xffc8c8c8;
    }
    static void write(Context ctx,CalendarData data,Options o,OutputStream out)throws IOException{
        CalendarPrintPdf p=new CalendarPrintPdf(ctx,data,o);
        try{
            if(o.mode==FULL){p.full();p.begin();p.publicationPanel(0,0,p.w,p.h);}else if(o.mode==FLIP)p.flip();else if(o.mode==CLASSIC)p.classic();else p.wall();
            p.finish();p.doc.writeTo(out);
        }finally{p.finish();p.doc.close();}
    }
    private String tr(String uk,String en){return o.en()?en:uk;}
    private String month(int m){return o.en()?new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[m-1]:ChurchDate.MONTH_NAMES[m-1];}
    private String title(){return o.mode==FULL?tr("Православний богослужбовий календар","Orthodox Liturgical Calendar"):tr("Православний календар","Orthodox Calendar");}
    private String period(){return o.month==0?String.valueOf(o.year):month(o.month)+" "+o.year;}
    private String style(){return o.style==CalendarStyle.JULIAN?tr("Юліанський календар","Julian calendar"):o.style==CalendarStyle.REVISED_JULIAN?tr("Новоюліанський календар","Revised Julian calendar"):tr("Григоріанський календар","Gregorian calendar");}
    private String pascha(){return tr("Пасха Христова: ","Pascha: ")+ChurchDate.full(CalendarMath.fromJulianDayGregorian(o.style.pascha(o.year)),o.locale);}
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
        p.setColor(color);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(height*.075f);p.setStrokeCap(Paint.Cap.SQUARE);
        c.drawLine(cx,top+height*.045f,cx,top+height*.955f,p);
        c.drawLine(cx-height*.16f,top+height*.22f,cx+height*.16f,top+height*.22f,p);
        c.drawLine(cx-height*.32f,top+height*.43f,cx+height*.32f,top+height*.43f,p);
        // The footrest rises to the viewer's left (Christ's right).
        c.drawLine(cx-height*.19f,top+height*.65f,cx+height*.19f,top+height*.79f,p);
    }
    /** Vector early-Christian ornament: botanical vine, not abstract rings. */
    private void sign(float x,float y,float r,int kind,int color){
        c.save();c.translate(x,y);c.scale(r,r);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(.10f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        Path q=new Path();
        if(kind==0){ // Ichthys
            q.moveTo(-1.1f,0);q.cubicTo(-.45f,-.85f,.36f,-.48f,1.03f,.58f);
            q.moveTo(-1.1f,0);q.cubicTo(-.45f,.85f,.36f,.48f,1.03f,-.58f);
            c.drawPath(q,p);p.setStyle(Paint.Style.FILL);c.drawCircle(-.72f,-.04f,.06f,p);
        }else if(kind==1){ // anchor
            c.drawCircle(0,-.80f,.15f,p);c.drawLine(0,-.65f,0,.83f,p);
            c.drawLine(-.5f,-.28f,.5f,-.28f,p);
            q.moveTo(-.84f,.18f);q.cubicTo(-.86f,.85f,-.35f,1.02f,0,.83f);
            q.cubicTo(.35f,1.02f,.86f,.85f,.84f,.18f);
            q.moveTo(-1,.41f);q.lineTo(-.84f,.18f);q.lineTo(-.62f,.41f);
            q.moveTo(.62f,.41f);q.lineTo(.84f,.18f);q.lineTo(1,.41f);c.drawPath(q,p);
        }else if(kind==2){ // Chi-Rho, secondary ornament only
            c.drawLine(0,-1,0,1,p);c.drawLine(-.7f,-.65f,.7f,.65f,p);
            c.drawLine(-.7f,.65f,.7f,-.65f,p);
            q.moveTo(0,-.95f);q.cubicTo(.82f,-1,.83f,-.23f,0,-.25f);c.drawPath(q,p);
        }else{ // vine with lobed leaves and grape cluster
            q.moveTo(-2,0);q.cubicTo(-1.2f,-.65f,-.7f,.65f,0,0);q.cubicTo(.7f,-.65f,1.2f,.65f,2,0);
            c.drawPath(q,p);
            for(int i=0;i<2;i++){
                c.save();c.translate(i==0?-1.05f:1.02f,0);if(i==1)c.scale(-1,-1);
                Path leaf=new Path();leaf.moveTo(0,0);leaf.lineTo(-.37f,-.28f);leaf.lineTo(-.65f,-.25f);
                leaf.lineTo(-.63f,-.56f);leaf.lineTo(-.83f,-.74f);leaf.lineTo(-.42f,-.78f);
                leaf.lineTo(-.21f,-1.08f);leaf.lineTo(.03f,-.82f);leaf.lineTo(.33f,-.92f);
                leaf.lineTo(.29f,-.58f);leaf.lineTo(.52f,-.38f);leaf.lineTo(.20f,-.28f);leaf.close();
                c.drawPath(leaf,p);c.drawLine(0,0,-.21f,-.81f,p);c.restore();
            }
            c.drawLine(0,0,0,.26f,p);
            for(int row=0;row<3;row++)for(int j=0;j<3-row;j++)
                c.drawCircle((j-(2-row)/2f)*.28f,.38f+row*.25f,.115f,p);
            Path tendril=new Path();tendril.moveTo(.35f,-.12f);tendril.cubicTo(.48f,-.7f,.95f,-.76f,.82f,-.42f);c.drawPath(tendril,p);
        }
        c.restore();
    }
    private void sacred(float x,float top,float height,int color,int side){
        orthodoxCross(x,top,height,color);
        center("Α",x-height*.70f,top+height*.56f,height*.30f,side,serif);
        center("Ω",x+height*.70f,top+height*.56f,height*.30f,side,serif);
    }
    private void frieze(float left,float yy,float width,float radius){
        int count=Math.max(3,Math.min(13,Math.round(width/Math.max(44,radius*12))));
        float step=width/count;float r=Math.min(radius,step/8);
        for(int i=0;i<count;i++){
            float mid=left+(i+.5f)*step;
            int kind=(i%2==1)?3:(i/2)%3;float half=(kind==3?2.3f:1.4f)*r;
            line(left+i*step+2,yy,mid-half,yy,gold);line(mid+half,yy,left+(i+1)*step-2,yy,gold);
            sign(mid,yy,r,kind,gold);
        }
    }
    private void manuscriptFrame(float width,float height,float inset){
        printFrame(width,height,inset,red);printFrame(width,height,inset+3,gold);
        float x=inset+12,yy=inset+9;
        for(float px:new float[]{x,width-x})for(float py:new float[]{yy,height-yy})sign(px,py,2.5f,3,gold);
    }
    private void monthRibbon(String name,float x,float top,float width,float height,float size){
        fill(x,top,x+width,top+height,red);
        line(x+2,top+2,x+width-2,top+2,gold);line(x+2,top+height-2,x+width-2,top+height-2,gold);
        float inset=Math.min(width*.10f,height*.80f);
        float mark=Math.min(height*.43f,12);
        center("Α",x+inset,top+height*.68f,mark,Color.WHITE,serif);
        center("Ω",x+width-inset,top+height*.68f,mark,Color.WHITE,serif);
        fitCenter(name,x+width/2,top+height*.73f,size,width-2*inset-2*mark-4,Color.WHITE,serifBold);
    }
    private void printFrame(float width,float height,float inset,int color){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(.65f);
        c.drawRect(inset,inset,width-inset,height-inset,p);
    }
    private void text(String s,float x,float y,float size,int color,Typeface f){paint.setTypeface(f);paint.setTextSize(size);paint.setColor(color);paint.setTextAlign(Paint.Align.LEFT);c.drawText(s,x,y,paint);}
    private void center(String s,float x,float y,float size,int color,Typeface f){paint.setTypeface(f);paint.setTextSize(size);text(s,x-paint.measureText(s)/2,y,size,color,f);}
    private void fitCenter(String s,float x,float y,float size,float width,int color,Typeface f){
        paint.setTypeface(f);paint.setTextSize(size);float measured=paint.measureText(s);
        if(measured>width&&measured>0)size*=width/measured;
        center(s,x,y,size,color,f);
    }
    private StaticLayout layout(String s,int width,float size,int color,Typeface f){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTypeface(f);p.setColor(color);p.setTextSize(size);
        return StaticLayout.Builder.obtain(s,0,s.length(),p,Math.max(1,width)).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).setLineSpacing(0,1.12f).build();
    }
    private void draw(StaticLayout l,float x,float top){c.save();c.translate(x,top);l.draw(c);c.restore();}
    private void begin(){if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");finish();page=doc.startPage(new PdfDocument.PageInfo.Builder(w,h,++n).create());c=page.getCanvas();fill(0,0,w,h,Color.WHITE);}
    private void finish(){if(page!=null){doc.finishPage(page);page=null;c=null;}}
    private void flowPage(){
        begin();float mid=w/2f;
        line(28,25,mid-12,25,gold);line(mid+12,25,w-28,25,gold);
        orthodoxCross(mid,15,19,red);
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
    private void bookCover(){
        begin();
        float margin=Math.max(30,w*.10f);
        manuscriptFrame(w,h,17);
        frieze(margin,h*.065f,w-2*margin,4);frieze(margin,h*.935f,w-2*margin,4);
        sacred(w/2f,h*.105f,h*.145f,red,gold);
        line(margin,h*.255f,w-margin,h*.255f,gold);
        float titleSize=Math.min(34,w*.071f);
        String name=title().toUpperCase(o.locale);
        TextPaint tp=new TextPaint(Paint.ANTI_ALIAS_FLAG);tp.setTypeface(serifBold);tp.setTextSize(titleSize);tp.setColor(red);
        StaticLayout t=StaticLayout.Builder.obtain(name,0,name.length(),tp,(int)(w-2*margin)).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).build();
        draw(t,margin,h*.29f);
        fitCenter(period(),w/2f,h*.61f,Math.min(w*.14f,72),w-2*margin,red,serifBold);
        center(style(),w/2f,h*.70f,Math.min(w*.035f,20),ink,serif);
        line(margin,h*.79f,w-margin,h*.79f,gold);
        center(tr("Місяцеслов · читання · богослужбовий устав","Menologion · readings · liturgical rubrics"),w/2f,h*.84f,Math.min(10,w*.024f),ink,serif);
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
        float r=Math.min(5,width/15f),gap=r*1.6f;
        line(cx-width/2,yy,cx-gap,yy,gold);line(cx+gap,yy,cx+width/2,yy,gold);
        sign(cx,yy,r,0,gold);
    }
    private void image(String id,float x,float top,float width,float height){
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
        float cw=width/7f,header=compact?Math.max(12,Math.min(22,cw*.42f)):23,ch=(height-header)/rows;
        fill(x,top,x+width,top+header,o.color?0xfff7f1e4:0xffeeeeee);
        for(int i=0;i<7;i++)center(week[i],x+(i+.5f)*cw,top+header-6,Math.min(compact?11:13,cw*.33f),i==6?red:ink,bold);
        line(x,top+header,x+width,top+header,rule);
        for(int d=1;d<=days(m);d++){
            PrintDay p=item(m,d);ChurchDate day=p.date;int pos=offset+d-1,col=pos%7,row=pos/7;float l=x+col*cw,t=top+header+row*ch;
            TypikonRules.FastDegree fast=p.fast;
            if(fast!=TypikonRules.FastDegree.FREE&&fast!=TypikonRules.FastDegree.SPECIAL)fill(l+.5f,t+.5f,l+cw-.5f,t+ch-.5f,shade);
            if(fast==TypikonRules.FastDegree.SPECIAL)text("*",l+1,t+6,6,ink,bold);
            boolean feast=p.great;
            center(String.valueOf(d),l+cw/2,t+ch*.51f,Math.min(compact?Math.max(15,w/65f):32,Math.min(cw*.68f,ch*.56f)),feast||col==6?red:ink,bold);
            if(!Arrays.equals(day.old,day.civil))center(day.old[2]+"."+day.old[1],l+cw/2,t+ch*.85f,Math.min(compact?Math.max(8,w/125f):12,ch*.26f),ink,sans);
            if(feast)fill(l+cw-4,t+2,l+cw-1,t+5,red);
            line(l,t+ch,l+cw,t+ch,rule);
        }
    }
    private String legend(){return tr("Малі дати — церковний стиль  ·  Затінення — піст  ·  * особливий устав","Small dates: church calendar  ·  Shading: fast  ·  * special rule");}
    private void panel(int m,float ox,float oy,float pw,float ph,boolean illustration){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        // Reserve the upper 20 pt for binding and keep the heading below it.
        manuscriptFrame(595,420,8);
        orthodoxCross(297.5f,13,15,red);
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
        fitCenter(legend(),297.5f,400,9,540,ink,serif);
        c.restore();
    }
    private void cover(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        String a=o.art?requireArtwork("pascha"):null;
        manuscriptFrame(595,420,10);
        frieze(27,29,541,4);frieze(27,391,541,4);
        if(a!=null)image(a,28,49,234,321);
        float x=a==null?50:284;int width=a==null?495:275;
        sacred(x+width/2f,43,38,red,gold);
        float titleSize=a==null?34:27;
        StaticLayout coverTitle=layout(title().toUpperCase(o.locale),width,titleSize,red,serifBold);
        while(coverTitle.getHeight()>108&&titleSize>18){
            titleSize-=.5f;coverTitle=layout(title().toUpperCase(o.locale),width,titleSize,red,serifBold);
        }
        draw(coverTitle,x,84);
        float yearBaseline=Math.max(226,84+coverTitle.getHeight()+44);
        fitCenter(period(),x+width/2f,yearBaseline,a==null?60:50,width,red,serifBold);
        fitCenter(style(),x+width/2f,yearBaseline+27,14,width,ink,serif);
        fitCenter(pascha(),x+width/2f,yearBaseline+57,13,width,red,serifBold);c.restore();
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
    private void wall(){
        begin();
        float margin=w*.033f,header=h*.115f,footer=Math.max(h*.075f,60f);
        manuscriptFrame(w,h,margin*.26f);
        fill(margin,header*.24f,w-margin,header*.70f,red);
        sacred(w/2f,header*.04f,header*.18f,red,gold);
        fitCenter(title().toUpperCase(o.locale),w/2f,header*.59f,Math.min(w*.028f,header*.30f),w-2*margin-header*1.7f,Color.WHITE,serif);
        fitCenter(period()+" · "+style(),w/2f,header*.88f,Math.min(w*.018f,header*.19f),w-2*margin,red,bold);
        ornament(w/2f,header,w-2*margin);
        float top=header+margin*.25f,bottom=h-footer;
        String a=o.month==0?(o.art?requireArtwork("pascha"):null):monthArt(o.month);
        boolean illustrated=a!=null;
        float gap=w*.012f;
        float artW=illustrated?(o.month==0?w*.24f:w*.32f):0;
        float usableW=w-2*margin-artW-(illustrated?2*gap:0);
        if(o.month==0){
            int cols=illustrated?3:4,rows=12/cols;
            float cw=usableW/cols,ch=(bottom-top-gap)/rows;
            for(int m=1;m<=12;m++){
                int col=(m-1)%cols,row=(m-1)/cols;
                // Two groups flank the central icon, six months on each side.
                if(illustrated){col=(m-1)%2;row=(m-1)%6/2;cw=usableW/4f;ch=(bottom-top-gap)/3f;}
                float x=margin+col*cw,yy=top+row*ch;
                if(illustrated&&m>6)x+=2*cw+artW+2*gap;
                monthRibbon(month(m).toUpperCase(o.locale),x+gap*.25f,yy,cw-gap*.5f,ch*.12f,Math.min(cw*.082f,19));
                grid(m,x+gap*.25f,yy+ch*.14f,cw-gap*.5f,ch*.81f,true);
            }
            if(illustrated){
                float cx=margin+usableW/2+gap;
                float span=bottom-top,artH=Math.min(span*.49f,artW*1.35f);
                sacred(cx+artW/2,top+4,Math.min(28,span*.07f),red,gold);
                float artTop=top+span*.075f;
                image(a,cx,artTop,artW,artH);
                fitCenter(PrintArtwork.title(a,o.en()),cx+artW/2,artTop+artH+15,w*.014f,artW,red,serifBold);
                float fastTop=artTop+artH+25;
                fastingPanel(cx,fastTop,artW,bottom-fastTop-4);
            }
        }else{
            if(illustrated)image(a,margin,top,artW,bottom-top-gap);
            float gx=margin+(illustrated?artW+2*gap:0);
            float ribbonH=Math.min(38,(bottom-top-gap)*.10f);
            monthRibbon(month(o.month).toUpperCase(o.locale),gx,top,usableW,ribbonH,Math.min(24,ribbonH*.60f));
            grid(o.month,gx,top+ribbonH+gap*.3f,usableW,bottom-top-gap-ribbonH-gap*.3f,false);
        }
        line(margin,bottom,w-margin,bottom,gold);
        fitCenter(legend(),w/2f,bottom+footer*.19f,w*.009f,w-2*margin,ink,sans);
        posterFooter(bottom,footer,margin,bottom+footer*.35f,footer*.60f);
        finish();
    }
    /** Colophon: language-specific, separate safe footer zones. */
    private String contacts(){return tr("Електронна пошта: ","Email: ")+"drvasylshlemko@gmail.com  ·  "+tr("Вебсайт: ","Website: ")+"drshlemko.com";}
    private void authorBlock(float x,float top,float width,float size,int color){
        fitCenter(author(),x,top+size,size,width,color,serif);
        fitCenter(contacts(),x,top+size*2.35f,size*.85f,width,color,sans);
    }
    private void posterFooter(float bottom,float footer,float margin,float authorTop,float authorHeight){
        float size=Math.min(w*.008f,footer*.17f);
        authorBlock(w/2f,bottom+footer*.32f,w-4*margin,size,ink);
    }
    private void publicationPanel(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);
        float margin=Math.min(pw,ph)*.055f,mid=pw/2f;
        manuscriptFrame(pw,ph,margin*.55f);
        frieze(margin,margin,pw-2*margin,4);frieze(margin,ph-margin,pw-2*margin,4);
        sacred(mid,ph*.09f,ph*.11f,red,gold);
        fitCenter(pascha(),mid,ph*.29f,Math.min(22,pw*.045f),pw-2*margin,red,serifBold);
        float boxW=Math.min(pw*.75f,ph*1.05f);
        fastingPanel(mid-boxW/2,ph*.34f,boxW,ph*.36f);
        ornament(mid,ph*.75f,pw*.60f);
        authorBlock(mid,ph*.80f,pw-2*margin,Math.min(12,pw*.025f),ink);
        c.restore();
    }
    private void classic(){
        begin();
        float margin=Math.max(18,w*.017f),header=h*(o.month==0?.048f:.082f),footer=Math.max(h*.065f,62f);
        int frame=o.color?0xff792c32:ink,blue=red;
        // Fine double border and a single traditional cross; no crowded repeating motifs.
        manuscriptFrame(w,h,margin*.25f);
        if(o.month==0){
            fitCenter(style()+" · "+pascha(),w/2f,header*.76f,Math.min(w/56f,header*.37f),w-4*margin,red,serif);
        }else{
            orthodoxCross(w/2f,header*.16f,header*.20f,red);
            fitCenter(title().toUpperCase(o.locale),w/2f,header*.65f,Math.min(w/28f,header*.22f),w-4*margin,ink,serif);
            fitCenter(period()+" · "+style()+" · "+pascha(),w/2f,header*.91f,Math.min(w/50f,header*.16f),w-4*margin,red,serif);
        }
        ornament(w/2f,header,w-2*margin);
        float top=header+margin*.4f, bottom=h-footer, usableW=w-2*margin,usableH=bottom-top;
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
                image(a,cx,top,artW,usableH*.80f);
                draw(layout(PrintArtwork.title(a,o.en()),(int)artW,Math.min(artW/12,20),ink,serif),cx,top+usableH*.81f);
            }
        }
        line(margin,bottom,w-margin,bottom,frame);
        String key=legend()+(o.color?tr(" · червоним — неділі та великі свята"," · red: Sundays and great feasts"):
            tr(" · чорним — неділі та великі свята"," · black: Sundays and great feasts"));
        fitCenter(key,w/2f,bottom+footer*.17f,w*.008f,w-4*margin,ink,sans);
        posterFooter(bottom,footer,margin,bottom+footer*.25f,footer*.55f);
        finish();
    }
    /** Classic quarter-based composition: six months in each half,
     * central icon above the title band and fasting summary below it.
     * All calendar text is measured before rendering. */
    private void annualClassic(float margin,float top,float usableW,float usableH,int blue){
        if(o.art)requireArtwork("pascha");
        float gap=Math.max(3,margin*.22f),minimum=o.paper==A1?8f:6f,preferred=o.paper==A1?16f:12f;
        int[][] order={{1,2,3,7,8,9},{4,5,6,10,11,12}};
        for(float fs=preferred;fs>=minimum;fs-=.25f){
            for(float fraction:o.art?new float[]{.16f,.14f,.12f,.10f,.08f}:new float[]{.12f,.09f}){
                float artW=usableW*fraction,colW=(usableW-artW-6*gap)/6f;
                if(colW<=fs*5)continue;
                MonthBlock[][] blocks=new MonthBlock[2][6];
                float[] heights=new float[2];
                for(int row=0;row<2;row++)for(int j=0;j<6;j++){
                    int m=order[row][j];
                    blocks[row][j]=measureMonth(m,1,days(m),colW,fs,true);
                    heights[row]=Math.max(heights[row],blocks[row][j].height());
                }
                for(float bandFraction:new float[]{.055f,.045f,.037f}){
                    float bandH=usableH*bandFraction;
                    float total=heights[0]+heights[1]+bandH+2*gap;
                    if(total>usableH)continue;
                    float extra=(usableH-total)/2,upper=heights[0]+extra,lower=heights[1]+extra;
                    float bandTop=top+upper+gap,bottomTop=bandTop+bandH+gap;
                    float artX=margin+3*(colW+gap),mid=artX+artW/2;
                    for(int row=0;row<2;row++){
                        float yy=row==0?top:bottomTop,rowH=row==0?upper:lower;
                        for(int j=0;j<6;j++){
                            float x=margin+j*(colW+gap)+(j>=3?artW+gap:0);
                            drawMonth(blocks[row][j],order[row][j],x,yy,colW,rowH,blue);
                        }
                    }
                    // Strong central title ribbon, framed in gold.
                    fill(margin,bandTop,w-margin,bandTop+bandH,red);
                    line(margin,bandTop+2,w-margin,bandTop+2,gold);
                    line(margin,bandTop+bandH-2,w-margin,bandTop+bandH-2,gold);
                    float sideW=3*colW+2*gap;
                    fitCenter(tr("ПРАВОСЛАВНИЙ","ORTHODOX"),margin+sideW/2,bandTop+bandH*.70f,bandH*.48f,sideW*.88f,Color.WHITE,serif);
                    fitCenter(String.valueOf(o.year),mid,bandTop+bandH*.73f,bandH*.65f,artW*.92f,Color.WHITE,serif);
                    fitCenter(tr("КАЛЕНДАР","CALENDAR"),w-margin-sideW/2,bandTop+bandH*.70f,bandH*.48f,sideW*.88f,Color.WHITE,serif);
                    if(o.art){
                        float crossH=Math.min(artW*.24f,upper*.12f);
                        sacred(mid,top+gap,crossH,red,gold);
                        float capSize=Math.min(artW*.075f,upper*.055f);
                        StaticLayout cap=layout(PrintArtwork.title("pascha",o.en()),(int)(artW-8),capSize,red,serif);
                        float imageH=Math.min(upper-crossH-cap.getHeight()-5*gap,artW*1.45f);
                        float imageTop=top+crossH+2*gap+(upper-crossH-imageH-cap.getHeight()-4*gap)/2;
                        image("pascha",artX,imageTop,artW,imageH);
                        draw(cap,artX+4,imageTop+imageH+gap);
                    }else orthodoxCross(mid,top+upper*.27f,Math.min(artW*.65f,upper*.34f),red);
                    fastingPanel(artX,bottomTop,artW,lower);
                    return;
                }
            }
        }
        throw new IllegalArgumentException("Traditional calendar exceeds readable layout; use larger paper or shorter period");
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
    private void fastingPanel(float x,float top,float width,float height){
        float pad=Math.max(4,width*.055f),mid=x+width/2;
        int panel=o.color?0xff29483d:ink;
        fill(x,top,x+width,top+height,panel);
        line(x+3,top+4,x+width-3,top+4,gold);line(x+3,top+height-4,x+width-3,top+height-4,gold);
        String[] names=o.en()?new String[]{"Great Lent and Holy Week","Apostles’ Fast","Dormition Fast","Nativity Fast"}:new String[]{"Великий піст і Страсний тиждень","Петрів піст","Успенський піст","Різдвяний піст"};
        float fs=Math.min(width*.060f,height*.047f);
        fitCenter(pascha(),mid,top+height*.12f,fs*1.20f,width-2*pad,Color.WHITE,serifBold);
        fitCenter(tr("БАГАТОДЕННІ ПОСТИ","MULTI-DAY FASTS"),mid,top+height*.23f,fs*1.05f,width-2*pad,Color.WHITE,serifBold);
        for(int i=0;i<names.length;i++){
            float yy=top+height*(.34f+i*.155f);
            fitCenter(names[i],mid,yy,fs,width-2*pad,Color.WHITE,serif);
            fitCenter(fastingRanges(i),mid,yy+height*.065f,fs*.95f,width-2*pad,Color.WHITE,sans);
        }
        sign(mid,top+height*.94f,Math.min(4,height*.02f),1,Color.WHITE);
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
        if(!compact)return layout(s,width,size,color,face);
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTypeface(face);p.setColor(color);p.setTextSize(size);
        return StaticLayout.Builder.obtain(s,0,s.length(),p,Math.max(1,width))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).setLineSpacing(0,1f).build();
    }
    private MonthBlock measureMonth(int m,int first,int last,float width,float fs,boolean compact){
        int count=last-first+1;
        String[] dates=new String[count],labels=new String[count];
        boolean[] major=new boolean[count],fast=new boolean[count];
        float dateWidth=0;
        paint.setTypeface(bold);paint.setTextSize(fs);
        for(int i=0;i<count;i++){
            PrintDay p=item(m,first+i);ChurchDate day=p.date;CalendarData.Day rec=p.record;
            major[i]=p.great||p.sunday;
            TypikonRules.FastDegree degree=p.fast;
            fast[i]=degree!=TypikonRules.FastDegree.FREE&&degree!=TypikonRules.FastDegree.SPECIAL;
            dates[i]=String.valueOf(first+i);
            if(!Arrays.equals(day.civil,day.old))dates[i]+=" ("+day.old[2]+"."+day.old[1]+")";
            if(degree==TypikonRules.FastDegree.SPECIAL)dates[i]+=" *";
            dateWidth=Math.max(dateWidth,paint.measureText(dates[i])+4);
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
