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
    static final int FULL=0, FLIP=1, WALL=2, A5=0, A4=1, A3=2, TWO_UP=3;
    static final class Options {
        final int year,month,mode,paper;
        final CalendarStyle style;
        final Locale locale;
        final boolean art,color;
        Options(int year,int month,int mode,int paper,CalendarStyle style,Locale locale,boolean art,boolean color){
            if(year<2||year>9998||month<0||month>12||mode<0||mode>2||paper<0||paper>3||(paper==TWO_UP&&mode!=FLIP))
                throw new IllegalArgumentException("Invalid print options");
            this.year=year;this.month=month;this.mode=mode;this.paper=paper;this.style=style;this.locale=locale;this.art=art;this.color=color;
        }
        boolean en(){return "en".equals(locale.getLanguage());}
        int first(){return month==0?1:month;}
        int last(){return month==0?12:month;}
        int[] size(){
            if(paper==TWO_UP)return new int[]{595,842};
            int a=paper==A5?420:paper==A4?595:842,b=paper==A5?595:paper==A4?842:1191;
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
    private final LinkedHashMap<String,Artwork.Work> used=new LinkedHashMap<>();
    private PdfDocument.Page page;
    private Canvas c;
    private float y;
    private int n;
    private CalendarPrintPdf(Context ctx,CalendarData data,Options o){
        this.ctx=ctx;this.data=data;this.o=o;int[] size=o.size();w=size[0];h=size[1];
        serif=Typeface.createFromAsset(ctx.getAssets(),"fonts/NotoSerif-Regular.ttf");
        red=o.color?0xff902632:ink;gold=o.color?0xff987742:ink;shade=o.color?0xffe2edf0:0xffe5e5e5;
    }
    static void write(Context ctx,CalendarData data,Options o,OutputStream out)throws IOException{
        CalendarPrintPdf p=new CalendarPrintPdf(ctx,data,o);
        try{
            if(o.mode==FULL)p.full();else if(o.mode==FLIP)p.flip();else p.wall();
            if(!p.used.isEmpty())p.credits();
            p.finish();p.doc.writeTo(out);
        }finally{p.finish();p.doc.close();}
    }
    private String tr(String uk,String en){return o.en()?en:uk;}
    private String month(int m){return o.en()?new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[m-1]:ChurchDate.MONTH_NAMES[m-1];}
    private String title(){return tr("Православний церковний календар","Orthodox Church Calendar");}
    private String period(){return o.month==0?String.valueOf(o.year):month(o.month)+" "+o.year;}
    private String style(){return o.style==CalendarStyle.JULIAN?tr("Юліанський календар","Julian calendar"):o.style==CalendarStyle.REVISED_JULIAN?tr("Новоюліанський календар","Revised Julian calendar"):tr("Григоріанський календар","Gregorian calendar");}
    private String pascha(){return tr("Пасха Христова: ","Pascha: ")+ChurchDate.full(CalendarMath.fromJulianDayGregorian(o.style.pascha(o.year)),o.locale);}
    private String notice(){return tr("Авторське видання. Розрахункові читання та уставні збіги слід звіряти з богослужбовим календарем парафії.","Independent edition. Calculated readings and service coincidences should be checked against the parish liturgical calendar.");}
    private ChurchDate date(int m,int d){return new ChurchDate(CalendarMath.gregorianToJdn(o.year,m,d),o.style,o.locale);}
    private int days(int m){return CalendarStyle.GREGORIAN.daysInMonth(o.year,m);}
    private void fill(float l,float t,float r,float b,int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawRect(l,t,r,b,paint);}
    private void line(float x,float y,float x2,float y2,int color){paint.setColor(color);paint.setStrokeWidth(.5f);c.drawLine(x,y,x2,y2,paint);}
    private void text(String s,float x,float y,float size,int color,Typeface f){paint.setTypeface(f);paint.setTextSize(size);paint.setColor(color);paint.setTextAlign(Paint.Align.LEFT);c.drawText(s,x,y,paint);}
    private void center(String s,float x,float y,float size,int color,Typeface f){paint.setTypeface(f);paint.setTextSize(size);text(s,x-paint.measureText(s)/2,y,size,color,f);}
    private StaticLayout layout(String s,int width,float size,int color,Typeface f){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTypeface(f);p.setColor(color);p.setTextSize(size);
        return StaticLayout.Builder.obtain(s,0,s.length(),p,Math.max(1,width)).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).setLineSpacing(0,1.12f).build();
    }
    private void draw(StaticLayout l,float x,float top){c.save();c.translate(x,top);l.draw(c);c.restore();}
    private void begin(){finish();page=doc.startPage(new PdfDocument.PageInfo.Builder(w,h,++n).create());c=page.getCanvas();fill(0,0,w,h,Color.WHITE);}
    private void finish(){if(page!=null){doc.finishPage(page);page=null;c=null;}}
    private void flowPage(){begin();text(title()+" · "+period(),24,19,9,ink,bold);line(24,25,w-24,25,gold);line(24,h-24,w-24,h-24,rule);center(String.valueOf(n),w/2f,h-11,9,ink,sans);y=36;}
    private void flow(String s,float size,int color,Typeface font){
        if(s==null||s.trim().isEmpty())return;
        StaticLayout l=layout(s,w-48,size,color,font);
        for(int first=0;first<l.getLineCount();){
            if(y+size*1.5f>h-32)flowPage();
            int last=first,top=l.getLineTop(first);
            while(last<l.getLineCount()&&y+l.getLineBottom(last)-top<=h-32)last++;
            if(last==first){flowPage();continue;}
            int height=l.getLineBottom(last-1)-top;
            c.save();c.clipRect(24,y,w-24,y+height);c.translate(24,y-top);l.draw(c);c.restore();
            y+=height+3;first=last;
        }
    }
    private void heading(String s,float size){if(y+size*3>h-32)flowPage();flow(s,size,red,bold);}
    private void full(){
        flowPage();heading(title(),24);heading(period(),25);flow(style(),13,ink,bold);flow(pascha(),13,red,bold);flow(notice(),11,ink,sans);
        heading(tr("Свята та пам’ятні дні","Feasts and commemorations"),14);
        for(FeastCalculator.Event e:FeastCalculator.events(o.style,o.year)){
            int[] d=CalendarMath.fromJulianDayGregorian(e.jdn);
            if(d[0]==o.year&&(o.month==0||d[1]==o.month))flow(ChurchDate.format(d,o.locale)+" — "+(o.en()?e.en:e.uk),11,ink,sans);
        }
        for(int m=o.first();m<=o.last();m++){
            flowPage();heading(month(m)+" "+o.year,22);
            for(int d=1;d<=days(m);d++){
                ChurchDate day=date(m,d);CalendarData.Day rec=day.record(data);
                if(y+48>h-32)flowPage();line(24,y,w-24,y,rule);y+=5;
                flow(ChurchDate.full(day.civil,o.locale)+" · "+day.weekday(),14,DayAppearance.great(day)||Math.floorMod(day.jdn,7)==6?red:ink,bold);
                if(!Arrays.equals(day.civil,day.old))flow(ChurchDate.full(day.old,o.locale)+" · "+style(),9,ink,sans);
                LinkedHashSet<String> names=new LinkedHashSet<>(CommemorationUi.titles(day,rec));names.addAll(rec.saints);if(!rec.note.isEmpty())names.add(rec.note);
                for(String name:names)flow(name,11,ink,serif);
                LiturgicalDetails.collect(ctx,day,new LiturgicalDetails.Sink(){
                    public void heading(String s){CalendarPrintPdf.this.heading(s,11);}
                    public void add(String s){flow(s,10,ink,sans);}
                });y+=7;
            }
        }
    }
    private Artwork.Work monthArt(int m){
        if(!o.art)return null;
        Artwork.Work first=null,great=null;
        for(int d=1;d<=days(m);d++){
            ChurchDate day=date(m,d);Artwork.Work a=Artwork.forDate(ctx,day);
            if(a==null)continue;if(first==null)first=a;
            if(day.jdn==o.style.pascha(o.year))return a;
            if(great==null&&DayAppearance.great(day))great=a;
        }
        return great!=null?great:first;
    }
    private void image(Artwork.Work a,float x,float top,float width,float height){
        if(a==null)return;
        try(InputStream in=ctx.getAssets().open("art/"+a.id+".webp")){
            Bitmap b=BitmapFactory.decodeStream(in);if(b==null)return;
            try{
                float scale=Math.min(width/b.getWidth(),height/b.getHeight()),bw=b.getWidth()*scale,bh=b.getHeight()*scale;
                if(!o.color){ColorMatrix matrix=new ColorMatrix();matrix.setSaturation(0);paint.setColorFilter(new ColorMatrixColorFilter(matrix));}
                c.drawBitmap(b,null,new RectF(x+(width-bw)/2,top+(height-bh)/2,x+(width+bw)/2,top+(height+bh)/2),paint);
                used.put(a.id,a);
            }finally{paint.setColorFilter(null);b.recycle();}
        }catch(IOException e){android.util.Log.w("CalendarPrint","Artwork unavailable",e);}
    }
    private void grid(int m,float x,float top,float width,float height,boolean compact){
        String[] week=o.en()?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
        float cw=width/7f,header=compact?12:18,ch=(height-header)/6f;
        int offset=Math.floorMod(date(m,1).jdn,7);
        for(int i=0;i<7;i++)center(week[i],x+(i+.5f)*cw,top+header-4,compact?7:10,i==6?red:ink,bold);
        line(x,top+header,x+width,top+header,rule);
        for(int d=1;d<=days(m);d++){
            ChurchDate day=date(m,d);int pos=offset+d-1,col=pos%7,row=pos/7;float l=x+col*cw,t=top+header+row*ch;
            TypikonRules.FastDegree fast=TypikonRules.fastingDegree(day.jdn,o.style);
            if(fast!=TypikonRules.FastDegree.FREE&&fast!=TypikonRules.FastDegree.SPECIAL)fill(l+.5f,t+.5f,l+cw-.5f,t+ch-.5f,shade);
            if(fast==TypikonRules.FastDegree.SPECIAL)text("*",l+1,t+6,6,ink,bold);
            boolean feast=DayAppearance.great(day);
            center(String.valueOf(d),l+cw/2,t+ch*.51f,Math.min(compact?14:26,Math.min(cw*.62f,ch*.53f)),feast||col==6?red:ink,bold);
            if(!Arrays.equals(day.old,day.civil))center(day.old[2]+"."+day.old[1],l+cw/2,t+ch*.85f,Math.min(compact?7:9,ch*.24f),ink,sans);
            if(feast)fill(l+cw-4,t+2,l+cw-1,t+5,red);
            line(l,t+ch,l+cw,t+ch,rule);
        }
    }
    private String legend(){return tr("Малі числа — церковний стиль · затінено пісні дні · * особливий устав","Small dates: church calendar · shaded: fast · * special rule");}
    private void panel(int m,float ox,float oy,float pw,float ph,boolean illustration){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        line(20,47,575,47,gold);text(month(m).toUpperCase(o.locale),20,36,25,ink,serif);center(String.valueOf(o.year),545,35,20,red,bold);
        Artwork.Work a=illustration?monthArt(m):null;
        float gx=a==null?20:224;
        if(a!=null){image(a,20,58,192,235);String name=o.en()&&!a.titleEn.isEmpty()?a.titleEn:a.title;StaticLayout cap=layout(name,192,9,ink,serif);if(cap.getHeight()<=23)draw(cap,20,294);}
        grid(m,gx,57,575-gx,247,false);line(20,315,575,315,gold);
        ArrayList<String> feasts=new ArrayList<>();
        for(int d=1;d<=days(m);d++){
            ChurchDate day=date(m,d);CalendarData.Day rec=day.record(data);
            if(!day.movable().isEmpty()||!rec.feast.isEmpty())feasts.add(String.format(Locale.ROOT,"%02d  ",d)+String.join(" · ",CommemorationUi.titles(day,rec)));
        }
        int shown=0;float[] top={321,321,321};
        for(String name:feasts){
            int col=0;for(int i=1;i<3;i++)if(top[i]<top[col])col=i;
            StaticLayout l=layout(name,176,9,ink,sans);if(top[col]+l.getHeight()>387)continue;
            draw(l,20+col*187,top[col]);top[col]+=l.getHeight()+3;shown++;
        }
        if(shown<feasts.size())text(tr("Інші пам’яті — у повному виданні.","More commemorations in the full edition."),20,397,8,ink,sans);
        text(legend(),20,410,8,ink,sans);c.restore();
    }
    private void cover(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        Artwork.Work a=o.art?Artwork.forDate(ctx,new ChurchDate(o.style.pascha(o.year),o.style,o.locale)):null;
        if(a!=null)image(a,20,54,220,312);
        float x=a==null?35:260;int width=a==null?525:305;
        draw(layout(title().toUpperCase(o.locale),width,24,ink,serif),x,80);
        text(period(),x,200,28,red,bold);draw(layout(style(),width,15,ink,sans),x,222);draw(layout(pascha(),width,15,red,bold),x,260);draw(layout(notice(),width,10,ink,sans),x,320);c.restore();
    }
    private void flip(){
        int slot=0;boolean two=o.paper==TWO_UP;int count=o.last()-o.first()+1+(o.month==0?1:0);
        for(int i=0;i<count;i++){
            if(!two||slot==0)begin();
            float ph=two?420:h,oy=two?slot*421:0;
            if(o.month==0&&i==0)cover(0,oy,w,ph);else panel(o.first()+i-(o.month==0?1:0),0,oy,w,ph,true);
            if(two&&slot==0){line(12,421,w-12,421,rule);slot=1;}else{finish();slot=0;}
        }
        finish();
    }
    private void wall(){
        begin();
        if(o.month!=0){panel(o.month,0,0,w,h,false);finish();return;}
        text(title()+" · "+period(),24,29,18,ink,serif);text(style()+" · "+pascha(),24,45,10,ink,sans);
        float cw=(w-48)/4f,ch=(h-82)/3f;
        for(int m=1;m<=12;m++){float x=24+(m-1)%4*cw,top=54+(m-1)/4*ch;text(month(m),x+4,top+12,11,red,bold);grid(m,x+4,top+16,cw-8,ch-20,true);}
        text(legend(),24,h-10,8,ink,sans);finish();
    }
    private void credits(){
        flowPage();heading(tr("Відомості про іконографію","Artwork credits"),18);
        for(Artwork.Work a:used.values()){
            flow(o.en()&&!a.titleEn.isEmpty()?a.titleEn:a.title,12,ink,bold);flow(o.en()&&!a.creditEn.isEmpty()?a.creditEn:a.credit,10,ink,sans);
            flow(a.source,9,ink,sans);flow(a.licenseUrl,9,ink,sans);flow(o.en()?a.changesEn:a.changes,9,ink,sans);
        }
        flow(notice(),10,ink,sans);
    }
}
