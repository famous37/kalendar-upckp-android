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
                    ||(mode==CLASSIC&&(paper==A5||(month==0&&paper==A4))))
                throw new IllegalArgumentException("Invalid print options");
            this.year=year;this.month=month;this.mode=mode;this.paper=paper;this.style=style;this.locale=locale;this.art=art;this.color=color;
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
            if(o.mode==FULL)p.full();else if(o.mode==FLIP)p.flip();else if(o.mode==CLASSIC)p.classic();else p.wall();
            p.finish();p.doc.writeTo(out);
        }finally{p.finish();p.doc.close();}
    }
    private String tr(String uk,String en){return o.en()?en:uk;}
    private String month(int m){return o.en()?new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[m-1]:ChurchDate.MONTH_NAMES[m-1];}
    private String title(){return tr("Православний церковний календар","Orthodox Church Calendar");}
    private String period(){return o.month==0?String.valueOf(o.year):month(o.month)+" "+o.year;}
    private String style(){return o.style==CalendarStyle.JULIAN?tr("Юліанський календар","Julian calendar"):o.style==CalendarStyle.REVISED_JULIAN?tr("Новоюліанський календар","Revised Julian calendar"):tr("Григоріанський календар","Gregorian calendar");}
    private String pascha(){return tr("Пасха Христова: ","Pascha: ")+ChurchDate.full(CalendarMath.fromJulianDayGregorian(o.style.pascha(o.year)),o.locale);}
    private String author(){return tr("Уклав і розробив д-р Василь Шлемко","Compiled and developed by Dr Vasyl Shlemko");}
    private String vocation(){return tr("Лікар, православний християнин","Physician, Orthodox Christian");}
    private static final String CONTACT="drvasylshlemko@gmail.com · drshlemko.com";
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
        flowPage();heading(title(),24);heading(period(),25);flow(style(),13,ink,bold);flow(pascha(),13,red,bold);flow(notice(),11,ink,sans);flow(author(),12,ink,bold);flow(vocation(),11,ink,sans);flow(CONTACT,10,ink,sans);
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
    /** Only separately reviewed print artwork is eligible. Never substitute app thumbnails. */
    private String monthArt(int m){
        if(!o.art)return null;
        String first=null;
        for(int d=1;d<=days(m);d++){
            ChurchDate day=date(m,d);
            if(day.jdn==o.style.pascha(o.year)&&PrintArtwork.available(ctx,"pascha"))return "pascha";
            if(!DayAppearance.great(day))continue;
            String id=FeastIcon.movableForDate(day);
            if(!PrintArtwork.available(ctx,id))id=FeastIcon.fixedForDate(day);
            if(first==null&&PrintArtwork.available(ctx,id))first=id;
        }
        return first;
    }
    private void image(String id,float x,float top,float width,float height){
        Bitmap b=PrintArtwork.decode(ctx,id);
        if(b==null)return;
        try{
            float scale=Math.min(width/b.getWidth(),height/b.getHeight()),bw=b.getWidth()*scale,bh=b.getHeight()*scale;
            if(!o.color){ColorMatrix matrix=new ColorMatrix();matrix.setSaturation(0);paint.setColorFilter(new ColorMatrixColorFilter(matrix));}
            c.drawBitmap(b,null,new RectF(x+(width-bw)/2,top+(height-bh)/2,x+(width+bw)/2,top+(height+bh)/2),paint);
            used.add(id);
        }finally{paint.setColorFilter(null);b.recycle();}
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
        String a=illustration?monthArt(m):null;
        float gx=a==null?20:224;
        if(a!=null){image(a,20,58,192,235);String name=PrintArtwork.title(a,o.en());StaticLayout cap=layout(name,192,9,ink,serif);if(cap.getHeight()<=23)draw(cap,20,294);}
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
        if(shown<feasts.size())text(tr("Інші пам’яті — у повному виданні.","More commemorations in the full edition."),20,391,7,ink,sans);
        text(legend(),20,402,7,ink,sans);
        center(author()+" · "+CONTACT,297.5f,413,7,ink,sans);c.restore();
    }
    private void cover(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);fill(0,0,595,420,Color.WHITE);
        String a=o.art&&PrintArtwork.available(ctx,"pascha")?"pascha":null;
        if(a!=null)image(a,20,54,220,312);
        float x=a==null?35:260;int width=a==null?525:305;
        draw(layout(title().toUpperCase(o.locale),width,24,ink,serif),x,80);
        text(period(),x,200,28,red,bold);draw(layout(style(),width,15,ink,sans),x,222);draw(layout(pascha(),width,15,red,bold),x,260);draw(layout(notice(),width,10,ink,sans),x,303);
        center(author(),297.5f,383,10,ink,bold);center(vocation(),297.5f,397,9,ink,sans);center(CONTACT,297.5f,411,8,ink,sans);c.restore();
    }
    private void flip(){
        int slot=0;boolean two=o.paper==TWO_UP;int count=o.last()-o.first()+1+(o.month==0?2:0);
        for(int i=0;i<count;i++){
            if(!two||slot==0)begin();
            float ph=two?420:h,oy=two?slot*421:0;
            if(o.month==0&&i==0)cover(0,oy,w,ph);
            else if(o.month==0&&i==count-1)publicationPanel(0,oy,w,ph);
            else panel(o.first()+i-(o.month==0?1:0),0,oy,w,ph,true);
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
        text(legend(),24,h-23,8,ink,sans);center(author()+" · "+CONTACT,w/2f,h-10,8,ink,sans);finish();
    }
    private void publicationPanel(float ox,float oy,float pw,float ph){
        c.save();c.translate(ox,oy);c.scale(pw/595f,ph/420f);
        fill(0,0,595,420,Color.WHITE);
        center(tr("Відомості про видання","Publication details"),297.5f,55,20,red,serif);
        line(35,68,560,68,gold);
        center(author(),297.5f,110,16,ink,bold);
        center(vocation(),297.5f,132,12,ink,sans);
        center(CONTACT,297.5f,152,11,ink,sans);
        draw(layout(notice(),505,12,ink,sans),45,178);
        draw(layout(tr("Друк у фактичному розмірі (100%). Для перекидного видання залиште верхнє поле під пружину. Перед тиражем перевірте пробний примірник.","Print at actual size (100%). Allow top binding space for the flip edition. Check a proof before printing a run."),505,11,ink,sans),45,235);
        if(!used.isEmpty())draw(layout(tr("Ілюстрації — новостворені зображення у традиційній іконографічній манері.","Illustrations are newly created images in the traditional iconographic manner."),505,10,ink,sans),45,303);
        c.restore();
    }
    private void classic(){
        begin();
        float margin=Math.max(16,w*.014f),header=h*.083f,footer=h*.065f;
        int frame=o.color?0xff823a35:ink,blue=o.color?0xff375569:ink;
        // Quiet double rule and repeating geometric crosses, not simulated gilding.
        paint.setColor(frame);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.2f);
        c.drawRect(margin/2,margin/2,w-margin/2,h-margin/2,paint);
        c.drawRect(margin*.78f,margin*.78f,w-margin*.78f,h-margin*.78f,paint);
        paint.setStyle(Paint.Style.FILL);
        float step=Math.max(16,w/75f);
        for(float x=margin*1.3f;x<w-margin;x+=step){
            line(x,margin*.32f,x,margin*.66f,frame);line(x-2,margin*.49f,x+2,margin*.49f,frame);
            line(x,h-margin*.32f,x,h-margin*.66f,frame);line(x-2,h-margin*.49f,x+2,h-margin*.49f,frame);
        }
        center(title().toUpperCase(o.locale),w/2f,header*.47f,Math.min(w/28f,43),blue,serif);
        center(period()+" · "+style(),w/2f,header*.77f,Math.min(w/48f,24),red,bold);
        line(margin,header,w-margin,header,frame);
        float top=header+margin*.4f, bottom=h-footer, usableW=w-2*margin,usableH=bottom-top;
        if(o.month==0){
            float centerW=usableW*.16f,gap=margin*.36f,col=(usableW-centerW-6*gap)/6f,row=(usableH-gap)/2f;
            for(int m=1;m<=12;m++){
                int slot=(m-1)%6;
                float x=margin+slot*(col+gap)+(slot>=3?centerW+gap:0);
                monthList(m,1,days(m),x,top+((m-1)/6)*(row+gap),col,row,blue);
            }
            float cx=margin+3*(col+gap);
            if(o.art&&PrintArtwork.available(ctx,"pascha"))image("pascha",cx+gap,top+gap,centerW-2*gap,usableH*.40f);
            float infoTop=top+(used.contains("pascha")?usableH*.43f:usableH*.12f);
            draw(layout(pascha(),(int)(centerW-2*gap),Math.min(centerW/11f,20),red,bold),cx+gap,infoTop);
            draw(layout(tr("Дати подано за цивільним календарем. У дужках — дати обраного церковного календаря. Червоним — неділі та великі свята.","Civil dates are shown first. Parentheses give dates in the selected church calendar. Red: Sundays and great feasts."),(int)(centerW-2*gap),Math.min(centerW/14f,13),ink,sans),cx+gap,infoTop+usableH*.13f);
            draw(layout(tr("Подано вибрані щоденні пам’яті. Повний місяцеслов — у богослужбовому виданні.","Selected daily commemorations. The full menologion is in the liturgical edition."),(int)(centerW-2*gap),Math.min(centerW/14f,13),ink,sans),cx+gap,infoTop+usableH*.32f);
        }else{
            float gap=margin*.5f,col=(usableW-2*gap)/3f;
            for(int i=0;i<3;i++){
                int first=i*11+1,last=Math.min(days(o.month),(i+1)*11);
                if(first<=last)monthList(o.month,first,last,margin+i*(col+gap),top,col,usableH,blue);
            }
        }
        line(margin,bottom,w-margin,bottom,frame);
        float fs=Math.min(w/110f,13);
        center(author()+" · "+vocation(),w/2f,bottom+footer*.35f,fs,ink,bold);
        center(CONTACT,w/2f,bottom+footer*.64f,fs,ink,sans);
        if(!used.isEmpty())center(tr("Новостворена іконографія","Newly created iconography"),w/2f,bottom+footer*.85f,Math.max(7,fs*.75f),ink,sans);
        finish();
    }
    private void monthList(int m,int first,int last,float x,float top,float width,float height,int blue){
        float head=Math.min(22,height*.06f),row=(height-head)/(last-first+1);
        center(month(m).toUpperCase(o.locale),x+width/2,top+head*.75f,Math.min(width/10f,head*.75f),blue,bold);
        line(x,top+head,x+width,top+head,rule);
        for(int d=first;d<=last;d++){
            ChurchDate day=date(m,d);CalendarData.Day rec=day.record(data);
            boolean major=DayAppearance.great(day)||Math.floorMod(day.jdn,7)==6;
            float y=top+head+(d-first)*row;
            float fs=Math.min(Math.min(width/18f,row*.40f),o.month==0?13:19);
            float dateWidth=Math.max(width*.20f,fs*3.6f);
            String dates=String.valueOf(d);
            if(!Arrays.equals(day.civil,day.old))dates+=" ("+day.old[2]+"."+day.old[1]+")";
            draw(layout(dates,(int)dateWidth,fs,major?red:ink,bold),x+1,y+1);
            LinkedHashSet<String> names=new LinkedHashSet<>();
            names.addAll(CommemorationUi.titles(day,rec));
            if(!rec.saints.isEmpty())names.add(rec.saints.get(0));
            if(names.isEmpty()&&!rec.note.isEmpty())names.add(rec.note);
            String label=String.join(" · ",names);
            TextPaint tp=new TextPaint(Paint.ANTI_ALIAS_FLAG);tp.setTypeface(serif);tp.setTextSize(fs);tp.setColor(major?red:ink);
            int tw=Math.max(1,(int)(width-dateWidth-3));
            int maxLines=Math.max(1,(int)((row-2)/(fs*1.23f)));
            StaticLayout l=StaticLayout.Builder.obtain(label,0,label.length(),tp,tw)
                .setIncludePad(false).setMaxLines(maxLines).setEllipsize(android.text.TextUtils.TruncateAt.END).setEllipsizedWidth(tw).build();
            c.save();c.clipRect(x+dateWidth,y,x+width,y+row);draw(l,x+dateWidth,y+1);c.restore();
            line(x,y+row,x+width,y+row,rule);
        }
    }
}
