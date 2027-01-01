package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.io.IOException;

/** The same print surface is used for preview, export and restored pickers.
 * Every measurement is in a virtual canvas with a 1080-unit short edge. */
final class ShareCardRenderer {
    private static final int GOLD=0xffe4bf82, LIGHT=0xfff7dfad, PAPER=0xfffff3de;
    private final Canvas c;
    private final Context app;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Typeface regular,bold,small=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    ShareCardRenderer(Canvas canvas,Context context){
        app=context;c=canvas;
        regular=Typeface.createFromAsset(app.getAssets(),"fonts/NotoSerif-Regular.ttf");
        bold=Typeface.createFromAsset(app.getAssets(),"fonts/NotoSerif-Bold.ttf");
        p.setStrokeCap(Paint.Cap.ROUND);
    }
    void draw(Bundle data,float w,float h,float scale)throws IOException {
        boolean landscape=w>h,story=h>1600,hasArt=data.containsKey("art");
        boolean caption=data.containsKey("caption"),longText=data.getString("title","").length()>130;
        float cx=landscape?w*.696f:w/2,tw=landscape?w*.49f:w*.82f;
        background(w,h);
        String credit=(hasArt?data.getString("credit",""):"");
        String textCredit=data.getString("quoteCredit","").replace('\n',' ');
        if(!textCredit.isEmpty())credit+=credit.isEmpty()?textCredit:"\n"+textCredit;
        float bottom=h-(story?122:79);
        if(!credit.isEmpty()){
            StaticLayout note=fit(credit,w*.79f,story?165:111,18,0xffdcc0a1,small,0);
            bottom-=note.getHeight();
            place(note,w/2,bottom);
            bottom-=18;
        }
        float top=story?141:87;
        StaticLayout brand=fit(data.getString("brand"),tw*.88f,50,26,GOLD,small,.15f);
        place(brand,cx,top);
        top+=brand.getHeight()+18;
        float dayH=story?78:60,churchH=story?56:44;
        center(data.getString("church"),cx,bottom-churchH/2,tw,churchH,story?31:26,GOLD,small);
        bottom-=churchH+2;
        center(data.getString("date"),cx,bottom-dayH/2,tw,dayH,story?44:36,PAPER,regular);
        bottom-=dayH+27;
        divider(cx,bottom);
        bottom-=story?45:29;
        float artX=landscape?.229f*w:cx;
        float artW=landscape?.325f*w:tw*.89f;
        float artH=landscape?bottom-top+68:(bottom-top)*(longText?.32f:caption?.42f:.56f);
        float artY=landscape?(top+bottom)/2:top+artH/2;
        if(hasArt)painting(data.getString("art"),artX,artY,artW,artH,scale);
        else medallion(artX,artY,Math.min(artW,artH)*.43f);
        if(!landscape)top+=artH+(story?48:23);
        float room=bottom-top;
        StaticLayout ref=caption?fit(data.getString("caption"),tw,room*.32f,story?36:30,LIGHT,small,0):null;
        float gap=caption?(story?30:15):0;
        float refSpace=caption?ref.getHeight()+gap:0;
        StaticLayout main=fit(data.getString("title"),tw,room-refSpace,
                caption?(story?66:54):(story?80:68),PAPER,caption?regular:bold,0);
        float y=top+(room-main.getHeight()-refSpace)/2;
        place(main,cx,y);
        if(ref!=null)place(ref,cx,y+main.getHeight()+gap);
    }

    // Balanced shaping keeps grapheme clusters, combining accents and explicit
    // attribution line breaks intact. Never ellipsize or drop a line to fit.
    private StaticLayout fit(String text,float width,float height,int max,int color,Typeface face,float tracking){
        StaticLayout best=null;
        int lo=4,hi=max;
        while(lo<=hi){
            int size=(lo+hi)/2;
            TextPaint ink=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
            ink.setColor(color);ink.setTypeface(face);ink.setTextSize(size);ink.setLetterSpacing(tracking);
            StaticLayout.Builder builder=StaticLayout.Builder.obtain(text,0,text.length(),ink,(int)width)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                    .setIncludePad(true).setLineSpacing(0,1.035f);
            if(android.os.Build.VERSION.SDK_INT>=29)
                builder.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
            StaticLayout layout=builder.build();
            boolean fits=layout.getHeight()<=height;
            for(int i=0;fits&&i<layout.getLineCount();i++)
                fits=layout.getLineLeft(i)>=-1&&layout.getLineRight(i)<=width+1;
            if(fits){best=layout;lo=size+1;}else hi=size-1;
        }
        if(best==null)throw new IllegalArgumentException("Card text exceeds its frame");
        return best;
    }
    private void place(StaticLayout text,float x,float top){
        c.save();c.translate(x-text.getWidth()/2f,top);text.draw(c);c.restore();
    }
    private void center(String text,float x,float y,float w,float h,int size,int color,Typeface face){
        StaticLayout label=fit(text,w,h,size,color,face,0);
        place(label,x,y-label.getHeight()/2f);
    }
    private void line(float width,int color){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);
    }
    private void fill(int color){p.setStyle(Paint.Style.FILL);p.setColor(color);}
    private void diamond(float x,float y,float size){
        c.save();c.translate(x,y);c.rotate(45);
        c.drawRect(-size,-size,size,size,p);c.restore();
    }
    private void background(float w,float h){
        fill(Color.WHITE);
        p.setShader(new LinearGradient(0,0,w*.4f,h,
            new int[]{0xff602233,0xff391725,0xff1a121c},null,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);
        p.setShader(new RadialGradient(w*.51f,h*.36f,Math.max(w,h)*.67f,
                0x2bec994e,0x00000000,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);p.setShader(null);
        line(2.4f,GOLD);c.drawRect(30,30,w-30,h-30,p);
        line(1.35f,0xb7d7ac72);c.drawRoundRect(43,43,w-43,h-43,43,43,p);
        for(int i=0;i<4;i++){
            c.save();c.translate((i&1)==0?0:w,(i&2)==0?0:h);
            c.scale((i&1)==0?1:-1,(i&2)==0?1:-1);
            fill(GOLD);diamond(47,47,5);
            for(int axis=0;axis<2;axis++){
                c.save();
                if(axis==1){c.rotate(90);c.scale(1,-1);}
                Path stem=new Path();stem.moveTo(58,65);stem.cubicTo(87,98,130,50,194,59);
                line(1.8f,0xcbe4bf82);c.drawPath(stem,p);
                for(int k=0;k<4;k++){
                    c.save();c.translate(76+k*23,78-k*4.6f);
                    float length=30-k*3;
                    c.rotate(k%2==0?-61:16);
                    Path leaf=new Path();leaf.moveTo(0,0);leaf.quadTo(length*.42f,-10,length,0);
                    leaf.quadTo(length*.55f,7,0,0);fill(GOLD);c.drawPath(leaf,p);c.restore();
                }
                fill(GOLD);c.drawCircle(199,59,2.8f,p);c.restore();
            }
            c.restore();
        }
    }
    private void divider(float x,float y){
        line(1.8f,0x99e4bf82);c.drawLine(x-157,y,x-26,y,p);c.drawLine(x+26,y,x+157,y,p);
        fill(GOLD);diamond(x,y,7);diamond(x-20,y,2.6f);diamond(x+20,y,2.6f);
    }
    private void medallion(float x,float y,float r){
        c.save();c.translate(x,y);c.scale(r/150,r/150);
        fill(Color.WHITE);
        p.setShader(new RadialGradient(0,0,155,0x57ffbe61,0x00efb464,Shader.TileMode.CLAMP));
        c.drawCircle(0,0,155,p);p.setShader(null);
        line(1.6f,GOLD);c.drawCircle(0,0,118,p);c.drawCircle(0,0,112,p);
        for(int i=0;i<64;i++){
            line(i%4==0?2.6f:1.4f,i%4==0?GOLD:0x99e4bf82);
            c.drawLine(0,-124,0,i%4==0?-154:i%2==0?-144:-135,p);
            if(i%8==0){fill(LIGHT);diamond(0,-161,3);}
            c.rotate(360f/64);
        }
        line(9,LIGHT);c.drawLine(0,-83,0,83,p);
        c.drawLine(-50,-15,50,-15,p);c.drawLine(-25,-53,25,-53,p);
        c.drawLine(-30,28,30,54,p);
        fill(LIGHT);diamond(0,-85,6);diamond(0,85,6);diamond(-51,-15,6);diamond(51,-15,6);
        c.restore();
    }
    private void painting(String id,float x,float y,float width,float height,float scale)throws IOException{
        Bitmap art=ShareCard.decode(app,id,width*scale,height*scale);
        try{
            float fit=Math.min((width-30)/art.getWidth(),(height-30)/art.getHeight());
            float dx=art.getWidth()*fit/2,dy=art.getHeight()*fit/2;
            fill(0x580f0710);c.drawRect(x-dx-9,y-dy-7,x+dx+9,y+dy+15,p);
            line(2.3f,GOLD);c.drawRect(x-dx-9,y-dy-9,x+dx+9,y+dy+9,p);
            line(1,LIGHT);c.drawRect(x-dx-2,y-dy-2,x+dx+2,y+dy+2,p);
            fill(Color.WHITE);c.drawBitmap(art,null,new RectF(x-dx,y-dy,x+dx,y+dy),p);
        }finally{art.recycle();}
    }
}
