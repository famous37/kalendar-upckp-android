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
    private final Typeface serif,sans=Typeface.create("sans-serif",Typeface.NORMAL),bold=Typeface.create("sans-serif",Typeface.BOLD);
    private final int ink=0xff252525,red,gold,shade,rule=0xffb6afa6,w,h;
    private final LinkedHashSet<String> used=new LinkedHashSet<>();
    private final PrintDay[][] calendar=new PrintDay[12][];
    private PdfDocument.Page page;
    private Canvas c;
    private float y;
    private int n;
    private CalendarPrintPdf(Context ctx,CalendarData data,Options o){
        this.ctx=ctx;this.data=data;this.o=o;int[] size=o.size();w=size[0];h=size[1];
        serif=Typeface.createFromAsset(ctx.getAssets(),"fonts/NotoSerif-Regular.ttf");
        red=o.color?0xff792c32:ink;gold=o.color?0xffa38a59:ink;shade=o.color?0xffeee8df:0xffe5e5e5;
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
    private String title(){return o.mode==FULL?tr("Богослужбовий календар","Liturgical Calendar"):tr("Православний церковний календар","Orthodox Church Calendar");}
    private String period(){return o.month==0?String.valueOf(o.year):month(o.month)+" "+o.year;}
    private String style(){return o.style==CalendarStyle.JULIAN?tr("Юліанський календар","Julian calendar"):o.style==CalendarStyle.REVISED_JULIAN?tr("Новоюліанський календар","Revised Julian calendar"):tr("Григоріанський календар","Gregorian calendar");}
    private String pascha(){return tr("Пасха Христова: ","Pascha: ")+ChurchDate.full(CalendarMath.fromJulianDayGregorian(o.style.pascha(o.year)),o.locale);}
    private String author(){return tr("Уклав і розробив Василь Шлемко","Compiled and developed by Vasyl Shlemko");}
    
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
            flowPage();heading(month(m)+" "+o.year,22);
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
        printFrame(w,h,17,gold);printFrame(w,h,21,rule);
        orthodoxCross(w/2f,h*.105f,h*.13f,red);
        line(margin,h*.255f,w-margin,h*.255f,gold);
        float titleSize=Math.min(34,w*.071f);
        String name=title().toUpperCase(o.locale);
        TextPaint tp=new TextPaint(Paint.ANTI_ALIAS_FLAG);tp.setTypeface(serif);tp.setTextSize(titleSize);tp.setColor(ink);
        StaticLayout t=StaticLayout.Builder.obtain(name,0,name.length(),tp,(int)(w-2*margin)).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).build();
        draw(t,margin,h*.29f);
        fitCenter(period(),w/2f,h*.57f,Math.min(w*.10f,53),w-2*margin,red,serif);
        center(style(),w/2f,h*.66f,Math.min(w*.035f,20),ink,serif);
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
                if(rank>priority&&artworkAvailable(id)){
                    best=id;priority=rank;
                }
            }
            if(priority==100)break;
        }
        // In distant calendar years no approved feast may fall in a civil month.
        // Use the central Resurrection icon as a thematic illustration, not a date claim.
        return best!=null?best:requireArtwork("pascha");
    }
    private String requireArtwork(String id){
        if(!artworkAvailable(id))throw new IllegalStateException("Missing approved print artwork: "+id);
        return id;
    }
    private void image(String id,float x,float top,float width,float height){
        Bitmap b=PrintArtwork.decode(ctx,id);
        if(b==null)throw new IllegalStateException("Cannot decode approved print artwork: "+id);
        try{
            // Constrain physical reproduction to the original pixels at 300 dpi.
            // Account for the caller canvas scale (A5 panel and two-up layout).
            Matrix transform=new Matrix();c.getMatrix(transform);
            float[] basis={1,0,0,1};transform.mapVectors(basis);
            float sx=(float)Math.hypot(basis[0],basis[1]);
            float sy=(float)Math.hypot(basis[2],basis[3]);
            float nativeScale=72f/(300f*Math.max(0.001f,Math.max(sx,sy)));
            float scale=Math.min(nativeScale,Math.min(width/b.getWidth(),height/b.getHeight())),bw=b.getWidth()*scale,bh=b.getHeight()*scale;
            if(!o.color){ColorMatrix matrix=new ColorMatrix();matrix.setSaturation(0);paint.setColorFilter(new ColorMatrixColorFilter(matrix));}
            c.drawBitmap(b,null,new RectF(x+(width-bw)/2,top+(height-bh)/2,x+(width+bw)/2,top+(height+bh)/2),paint);
            used.add(id);
        }finally{paint.setColorFilter(null);b.recycle();}
    }
    private void grid(int m,float x,float top,float width,float height,boolean compact){
        String[] week=o.en()?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
        int offset=Math.floorMod(date(m,1).jdn,7);
        int rows=(offset+days(m)+6)/7;
        float cw=width/7f,header=compact?Math.max(12,Math.min(20,cw*.42f)):18,ch=(height-header)/rows;
        for(int i=0;i<7;i++)center(week[i],x+(i+.5f)*cw,top+header-4,Math.min(compact?10:12,cw*.33f),i==6?red:ink,bold);
        line(x,top+header,x+width,top+header,rule);
        for(int d=1;d<=days(m);d++){
            PrintDay p=item(m,d);ChurchDate day=p.date;int pos=offset+d-1,col=pos%7,row=pos/7;float l=x+col*cw,t=top+header+row*ch;
            TypikonRules.FastDegree fast=p.fast;
            if(fast!=TypikonRules.FastDegree.FREE&&fast!=TypikonRules.FastDegree.SPECIAL)fill(l+.5f,t+.5f,l+cw-.5f,t+ch-.5f,shade);
            if(fast==TypikonRules.FastDegree.SPECIAL)text("*",l+1,t+6,6,ink,bold);
            boolean feast=p.great;
            center(String.valueOf(d),l+cw/2,t+ch*.51f,Math.min(compact?Math.max(14,w/65f):30,Math.min(cw*.68f,ch*.53f)),feast||col==6?red:ink,bold);
            if(!Arrays.equals(day.old,day.civil))center(day.old[2]+"."+day.old[1],l+cw/2,t+ch*.85f,Math.min(compact?Math.max(8,w/125f):11,ch*.24f),ink,sans);
            if(feast)fill(l+cw-4,t+2,l+cw-1,t+5,red);
            line(l,t+ch,l+cw,t+ch,rule);
        }
    }
    private String legend(){return tr("Малі числа — церковний стиль · затінено пісні дні · * особливий устав","Small dates: church calendar · shaded: fast · * special rule");}
    private void panel(int m,float ox,float oy,float pw,float ph,boolean illustration){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        // Reserve the upper 20 pt for binding and keep the heading below it.
        orthodoxCross(30,24,28,red);
        paint.setTypeface(serif);paint.setTextSize(26);
        String monthName=month(m).toUpperCase(o.locale);
        float monthSize=Math.min(26,26*440/Math.max(1,paint.measureText(monthName)));
        text(monthName,49,48,monthSize,ink,serif);
        center(String.valueOf(o.year),540,47,21,red,serif);
        line(20,59,575,59,gold);
        String a=illustration?monthArt(m):null;
        float gx=a==null?20:222;
        if(a!=null){
            String name=PrintArtwork.title(a,o.en());
            StaticLayout cap=layout(name,192,9,ink,serif);
            image(a,20,69,192,Math.max(1,234-cap.getHeight()));
            draw(cap,20,303-cap.getHeight());
        }
        grid(m,gx,69,575-gx,235,false);line(20,315,575,315,gold);
        ArrayList<String> feasts=new ArrayList<>();
        for(int d=1;d<=days(m);d++){
            PrintDay p=item(m,d);
            if(p.great)feasts.add(String.format(Locale.ROOT,"%02d  ",d)+String.join(" · ",p.titles));
        }
        // Only great feasts are listed below the date grid, without cutting names.
        float fs=10;int[] columns=new int[feasts.size()];float[] positions=new float[feasts.size()];
        for(;;){
            float[] tops={321,321,321};boolean fits=true;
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
        fitCenter(legend(),297.5f,402,8,555,ink,sans);
        c.restore();
    }
    private void cover(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        String a=o.art?requireArtwork("pascha"):null;
        printFrame(595,420,20,gold);
        line(28,36,567,36,rule);line(28,388,567,388,rule);
        if(a!=null)image(a,28,49,234,321);
        float x=a==null?50:284;int width=a==null?495:275;
        orthodoxCross(x+width/2f,47,30,red);
        float titleSize=a==null?34:27;
        StaticLayout coverTitle=layout(title().toUpperCase(o.locale),width,titleSize,ink,serif);
        while(coverTitle.getHeight()>108&&titleSize>18){
            titleSize-=.5f;coverTitle=layout(title().toUpperCase(o.locale),width,titleSize,ink,serif);
        }
        draw(coverTitle,x,84);
        float yearBaseline=Math.max(226,84+coverTitle.getHeight()+44);
        fitCenter(period(),x+width/2f,yearBaseline,a==null?60:42,width,red,serif);
        draw(layout(style(),width,14,ink,serif),x,yearBaseline+13);
        draw(layout(pascha(),width,13,red,serif),x,yearBaseline+43);c.restore();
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
        float margin=w*.028f,header=h*.09f,footer=Math.max(h*.10f,o.art?106f:0f);
        orthodoxCross(w/2f,header*.17f,header*.20f,red);
        fitCenter(title().toUpperCase(o.locale),w/2f,header*.60f,Math.min(w*.025f,header*.24f),w-2*margin,ink,serif);
        fitCenter(period()+" · "+style(),w/2f,header*.88f,Math.min(w*.018f,header*.19f),w-2*margin,red,bold);
        line(margin,header,w-margin,header,gold);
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
                center(month(m),x+cw/2,yy+ch*.10f,Math.min(cw*.095f,20),red,bold);
                grid(m,x+gap*.25f,yy+ch*.14f,cw-gap*.5f,ch*.81f,true);
            }
            if(illustrated){
                float cx=margin+usableW/2+gap;
                image(a,cx,top,artW,(bottom-top)*.78f);
                draw(layout(PrintArtwork.title(a,o.en()),(int)artW,w*.013f,red,serif),cx,top+(bottom-top)*.79f);
                draw(layout(pascha(),(int)artW,w*.011f,ink,serif),cx,top+(bottom-top)*.84f);
            }
        }else{
            if(illustrated)image(a,margin,top,artW,bottom-top-gap);
            grid(o.month,margin+(illustrated?artW+2*gap:0),top,usableW,bottom-top-gap,false);
        }
        line(margin,bottom,w-margin,bottom,gold);
        fitCenter(legend(),w/2f,bottom+footer*.19f,w*.009f,w-2*margin,ink,sans);
        posterFooter(bottom,footer,margin,bottom+footer*.35f,footer*.60f);
        finish();
    }
    /** Credits are derived exclusively from the approved print-art register. */
    private ArrayList<String> creditBlocks(){
        ArrayList<String> blocks=new ArrayList<>();
        for(String id:used){
            ArrayList<String> parts=new ArrayList<>();
            for(String source:PrintCredits.forSubject(id)){
                String[] fields=source.split("\\n",-1);
                parts.add(fields[0]+" · "+fields[1].substring("https://commons.wikimedia.org/wiki/".length()));
            }
            blocks.add(PrintArtwork.title(id,o.en())+" — "+String.join("; ",parts));
        }
        return blocks;
    }
    private String creditNotice(){
        LinkedHashSet<String> licenses=new LinkedHashSet<>();
        for(String id:used)for(String source:PrintCredits.forSubject(id)){
            String[] fields=source.split("\\n",-1);
            if(fields.length>2)licenses.add(fields[2]);
        }
        String notice=tr("Джерела: https://commons.wikimedia.org/wiki/ + назва File: вище. Обробка: обрізання полів і зменшення розміру за потреби, WebP, sRGB; ч/б — знебарвлення.",
                         "Sources: https://commons.wikimedia.org/wiki/ + File: name above. Processing: margin crop and downsampling as needed, WebP, sRGB; monochrome — grayscale.");
        if(!licenses.isEmpty())notice+="\n"+tr("Ліцензії (за записом); похідні CC BY-SA — за зазначеною ліцензією: ","Licenses (per entry); CC BY-SA adaptations under the stated license: ")+String.join(" · ",licenses);
        return notice;
    }
    /** Measure actual Android line layouts before drawing; never truncate a source or license. */
    private void creditColumns(float x,float top,float width,float height,int columns){
        ArrayList<String> blocks=creditBlocks();
        if(blocks.isEmpty())return;
        float gap=12,colW=(width-(columns-1)*gap)/columns;
        StaticLayout[] layouts=new StaticLayout[blocks.size()];
        int[] slots=new int[blocks.size()];float[] offsets=new float[blocks.size()];
        for(float fs=10;fs>=8;fs-=.25f){
            float[] heights=new float[columns];boolean fits=true;
            for(int i=0;i<blocks.size();i++){
                int col=0;for(int j=1;j<columns;j++)if(heights[j]<heights[col])col=j;
                StaticLayout l=layout(blocks.get(i),(int)colW,fs,ink,sans);
                layouts[i]=l;slots[i]=col;offsets[i]=heights[col];heights[col]+=l.getHeight()+3;
                if(heights[col]>height)fits=false;
            }
            if(fits){
                for(int i=0;i<blocks.size();i++)draw(layouts[i],x+slots[i]*(colW+gap),top+offsets[i]);
                return;
            }
        }
        throw new IllegalArgumentException("Artwork attribution cannot fit legibly in the selected paper format");
    }
    private void flipCredits(){
        center(tr("ДЖЕРЕЛА ІКОНОГРАФІЇ","ARTWORK SOURCES"),297.5f,24,13,red,bold);
        line(20,29,575,29,gold);
        creditColumns(20,36,555,280,2);
        StaticLayout note=layout(creditNotice(),555,8,ink,sans);
        if(note.getHeight()>46)throw new IllegalArgumentException("Artwork notice exceeds publication layout");
        draw(note,20,318);
        line(20,365,575,365,gold);
        fitCenter(author(),297.5f,378,11,555,ink,bold);
        center("drvasylshlemko@gmail.com",297.5f,391,9,ink,sans);
        center("drshlemko.com",297.5f,403,9,ink,sans);
    }
    private void posterFooter(float bottom,float footer,float margin,float authorTop,float authorHeight){
        if(used.isEmpty()){footerAuthor(authorTop,authorHeight);return;}
        float top=bottom+footer*.27f,limit=h-(o.mode==CLASSIC?margin*1.15f:margin*.65f);
        float available=w-2*margin,authorW=available*.28f,gap=12;
        float creditX=margin+authorW+gap,creditW=available-authorW-gap;
        float mid=margin+authorW/2;
        fitCenter(author(),mid,top+10,10,authorW,ink,bold);
        fitCenter("drvasylshlemko@gmail.com",mid,top+22,9,authorW,ink,sans);
        fitCenter("drshlemko.com",mid,top+34,9,authorW,ink,sans);
        StaticLayout note=layout(creditNotice(),(int)creditW,8,ink,sans);
        float creditTop=top+13,noticeTop=limit-note.getHeight();
        if(noticeTop<=creditTop)throw new IllegalArgumentException("Artwork footer exceeds available space");
        text(tr("Джерела іконографії","Artwork sources"),creditX,top+9,10,red,bold);
        creditColumns(creditX,creditTop,creditW,noticeTop-creditTop-2,1);
        draw(note,creditX,noticeTop);
    }
    private void footerAuthor(float top,float height){
        float fs=Math.min(w*.009f,height/4f),mid=w/2f;
        center(author(),mid,top+fs,fs,ink,bold);
        center("drvasylshlemko@gmail.com",mid,top+fs*2.15f,fs,ink,sans);
        center("drshlemko.com",mid,top+fs*3.3f,fs,ink,sans);
    }
    private void publicationPanel(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);
        float s=Math.min(pw/595f,ph/420f);
        c.translate((pw-595*s)/2,(ph-420*s)/2);c.scale(s,s);
        if(o.mode==FLIP&&!used.isEmpty()){flipCredits();c.restore();return;}
        float x=297.5f;
        orthodoxCross(x,104,50,red);
        line(145,170,450,170,gold);
        center(author(),x,205,16,ink,bold);
        center("drvasylshlemko@gmail.com",x,229,11,ink,sans);
        center("drshlemko.com",x,247,11,ink,sans);
        c.restore();
    }
    private void classic(){
        begin();
        float margin=Math.max(16,w*.014f),header=h*.082f,footer=Math.max(h*.092f,o.art?106f:0f);
        int frame=o.color?0xff792c32:ink,blue=red;
        // Fine double border and a single traditional cross; no crowded repeating motifs.
        printFrame(w,h,margin*.5f,frame);
        printFrame(w,h,margin*.78f,gold);
        orthodoxCross(w/2f,Math.max(header*.21f,margin*.78f+3),header*.20f,red);
        fitCenter(title().toUpperCase(o.locale),w/2f,header*.68f,Math.min(w/28f,header*.22f),w-4*margin,ink,serif);
        fitCenter(period()+" · "+style()+" · "+pascha(),w/2f,header*.91f,Math.min(w/50f,header*.16f),w-4*margin,red,serif);
        line(margin,header,w-margin,header,frame);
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
        String key=legend()+tr(" · червоним — неділі та великі свята"," · red: Sundays and great feasts");
        fitCenter(key,w/2f,bottom+footer*.17f,w*.008f,w-4*margin,ink,sans);
        posterFooter(bottom,footer,margin,bottom+footer*.25f,footer*.55f);
        finish();
    }
    /** Preflight all twelve months with Android's actual font metrics before drawing.
     * Search multiple grids and reserve artwork space; use unequal row heights
     * rather than shrinking dense months independently. */
    private void annualClassic(float margin,float top,float usableW,float usableH,int blue){
        if(o.art)requireArtwork("pascha");
        float gap=Math.max(3,margin*.28f);
        float minimum=o.paper==A1?8f:6f;
        float preferred=o.paper==A1?16f:12f;
        for(float fs=preferred;fs>=minimum;fs-=.25f){
            for(int cols:new int[]{6,4,3,12}){
                int rows=12/cols;
                for(float fraction:o.art?new float[]{.17f,.12f,.08f}:new float[]{0f}){
                    float artW=usableW*fraction;
                    float colW=(usableW-artW-(cols-1+(o.art?1:0))*gap)/cols;
                    if(colW<=fs*5)continue;
                    MonthBlock[] blocks=new MonthBlock[12];
                    float[] heights=new float[rows];
                    for(int i=0;i<12;i++){
                        blocks[i]=measureMonth(i+1,1,days(i+1),colW,fs,true);
                        heights[i/cols]=Math.max(heights[i/cols],blocks[i].height());
                    }
                    float total=(rows-1)*gap;
                    for(float height:heights)total+=height;
                    if(total>usableH)continue;
                    float extra=(usableH-total)/rows,yy=top;
                    // Reserve one dedicated artwork column on the right. This also
                    // permits odd column counts without disturbing month order.
                    float artX=margin+cols*(colW+gap);
                    for(int row=0;row<rows;row++){
                        float rowH=heights[row]+extra;
                        for(int j=0;j<cols;j++){
                            int i=row*cols+j;
                            drawMonth(blocks[i],i+1,margin+j*(colW+gap),yy,colW,rowH,blue);
                        }
                        yy+=rowH+gap;
                    }
                    if(o.art){
                        float artH=Math.min(usableH*.55f,artW*1.36f);
                        float artTop=top+gap;
                        image("pascha",artX,artTop,artW,artH);
                        draw(layout(PrintArtwork.title("pascha",o.en()),(int)artW,Math.min(artW/10f,16),red,serif),artX,artTop+artH+gap);
                    }
                    return;
                }
            }
        }
        throw new IllegalArgumentException("Traditional calendar exceeds readable layout; use larger paper or shorter period");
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
        fitCenter(month(m).toUpperCase(o.locale),x+width/2,top+b.head*.75f,Math.min(width/10f,b.head*.75f),width-2,blue,bold);
        line(x,top+b.head,x+width,top+b.head,rule);
        float extra=Math.max(0,height-b.height())/b.dates.length,yy=top+b.head;
        for(int i=0;i<b.dates.length;i++){
            float row=b.heights[i]+extra;
            if(b.fast[i])fill(x,yy,x+b.dateWidth-1,yy+row,shade);
            draw(b.dates[i],x+1,yy+b.padding);
            draw(b.labels[i],x+b.dateWidth+1,yy+b.padding);
            line(x,yy+row,x+width,yy+row,rule);
            yy+=row;
        }
    }
    /** Measured variable-height entries: never ellipsize or clip a selected commemoration. */
    private void monthList(int m,int first,int last,float x,float top,float width,float height,int blue){
        float head=Math.min(24,height*.045f);
        center(month(m).toUpperCase(o.locale),x+width/2,top+head*.75f,Math.min(width/10f,head*.75f),blue,bold);
        line(x,top+head,x+width,top+head,rule);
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
