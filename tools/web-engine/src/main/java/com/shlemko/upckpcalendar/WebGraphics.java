package com.shlemko.upckpcalendar;

import org.teavm.jso.JSBody;
import java.util.*;

/** Platform surface for CalendarPrintPdf. All coordinates are PDF points. */
final class WebGraphics {
    @JSBody(params={"id"},script="return self.files.has(id);")
    static native boolean available(String id);
    @JSBody(params={"id"},script="return self.images.get(id).width;")
    static native float imageWidth(String id);
    @JSBody(params={"id"},script="return self.images.get(id).height;")
    static native float imageHeight(String id);
    @JSBody(params={"id","x","y","w","h"},script="self.pdf.image(self.images.get(id).bytes,x,y,{width:w,height:h});")
    static native void imageAt(String id,float x,float y,float w,float h);
    static void log(String tag,String message){}
    static class Color {static final int WHITE=-1,BLACK=0xff000000;}
    static class Typeface {
        static final int NORMAL=0,BOLD=1;
        int index;
        static Typeface create(String name,int index){Typeface f=new Typeface();f.index=index;return f;}
        static Typeface createFromAsset(Object assets,String path){return create(path,path.contains("Bold")?3:2);}
    }
    static class RectF {
        float left,top,right,bottom;
        RectF(){}
        RectF(float a,float b,float c,float d){left=a;top=b;right=c;bottom=d;}
        float width(){return right-left;}
        float centerX(){return (left+right)/2;}
    }
    static class Paint {
        static final int ANTI_ALIAS_FLAG=1,FILTER_BITMAP_FLAG=2,LINEAR_TEXT_FLAG=4,SUBPIXEL_TEXT_FLAG=8,HINTING_OFF=0;
        enum Style {FILL,STROKE}
        enum Cap {BUTT,ROUND,SQUARE}
        enum Join {MITER,ROUND}
        int color,cap,join;
        float width=1;
        boolean stroke;
        Paint(int flags){}
        void setColor(int c){color=c;}
        void setStrokeCap(Cap c){cap=c.ordinal();}
        void setStrokeJoin(Join j){join=j.ordinal();}
        void setStrokeWidth(float w){width=w;}
        void setStyle(Style s){stroke=s==Style.STROKE;}
    }
    static class TextPaint extends Paint {
        int face;
        float size;
        TextPaint(int flags){super(flags);}
        void setHinting(int n){}
        void setTextLocale(Locale l){}
        void setTextSize(float s){size=s;}
        void setTypeface(Typeface f){face=f.index;}
        @JSBody(params={"s","f","z","metric"},script="return self.metric(s,f,z,metric);")
        static native float metric(String s,int f,float z,int metric);
        float measureText(String s){return metric(s,face,size,0);}
        void getTextPath(String s,int start,int end,float x,float y,Path path){
            path.bounds=new RectF(metric(s,face,size,1),metric(s,face,size,2),metric(s,face,size,3),metric(s,face,size,4));
        }
    }
    static class Path {
        RectF bounds;
        StringBuilder data=new StringBuilder();
        void rewind(){data.setLength(0);}
        void computeBounds(RectF r,boolean exact){
            r.left=bounds.left;r.top=bounds.top;r.right=bounds.right;r.bottom=bounds.bottom;
        }
        void moveTo(float x,float y){data.append("M").append(x).append(" ").append(y);}
        void lineTo(float x,float y){data.append("L").append(x).append(" ").append(y);}
        void cubicTo(float a,float b,float c,float d,float e,float f){
            data.append("C").append(a).append(" ").append(b).append(" ").append(c).append(" ").append(d).append(" ").append(e).append(" ").append(f);
        }
        void close(){data.append("Z");}
    }
    static class Canvas {
        @JSBody(script="self.pdf.save();") static native void save();
        @JSBody(script="self.pdf.restore();") static native void restore();
        @JSBody(params={"x","y"},script="self.pdf.translate(x,y);") static native void translate(float x,float y);
        @JSBody(params={"x","y"},script="self.pdf.scale(x,y);") static native void scale(float x,float y);
        @JSBody(params={"a","b","c","d"},script="self.pdf.rect(a,b,c-a,d-b).clip();")
        static native void clipRect(float a,float b,float c,float d);
        @JSBody(params={"kind","a","b","c","d","path","color","w","cap","join","stroke"},
            script="self.shape(kind,a,b,c,d,path,color,w,cap,join,stroke);")
        static native void shape(int kind,float a,float b,float c,float d,String path,int color,float w,int cap,int join,boolean stroke);
        void drawLine(float a,float b,float c,float d,Paint p){shape(0,a,b,c,d,"",p.color,p.width,p.cap,p.join,true);}
        void drawRect(float a,float b,float c,float d,Paint p){shape(1,a,b,c,d,"",p.color,p.width,p.cap,p.join,p.stroke);}
        void drawCircle(float x,float y,float r,Paint p){shape(2,x,y,r,0,"",p.color,p.width,p.cap,p.join,p.stroke);}
        void drawPath(Path q,Paint p){shape(3,0,0,0,0,q.data.toString(),p.color,p.width,p.cap,p.join,p.stroke);}
        @JSBody(params={"s","x","y","f","z","color"},script="self.drawText(s,x,y,f,z,color);")
        static native void write(String s,float x,float y,int f,float z,int color);
        void drawText(String s,float x,float y,TextPaint p){write(s,x,y,p.face,p.size,p.color);}
    }
    static class PdfDocument {
        static class PageInfo {
            int w,h;
            static class Builder {
                PageInfo page=new PageInfo();
                Builder(int w,int h,int n){page.w=w;page.h=h;}
                PageInfo create(){return page;}
            }
        }
        static class Page {Canvas getCanvas(){return new Canvas();}}
        @JSBody(params={"w","h"},script="self.pdf.addPage({size:[w,h],margin:0});")
        static native void page(int w,int h);
        Page startPage(PageInfo info){page(info.w,info.h);return new Page();}
        void finishPage(Page p){}
        void writeTo(Object out){}
        void close(){}
    }
    static class Layout {enum Alignment{ALIGN_NORMAL}}
    static class StaticLayout {
        final List<String> lines=new ArrayList<>();
        final List<Integer> lineStarts=new ArrayList<>();
        TextPaint paint;
        int ascent,step,height;
        static class Builder {
            String text;
            TextPaint paint;
            int width;
            float spacing=1;
            static Builder obtain(String s,int start,int end,TextPaint p,int width){
                Builder b=new Builder();b.text=s;b.paint=p;b.width=width;return b;
            }
            Builder setAlignment(Layout.Alignment a){return this;}
            Builder setIncludePad(boolean pad){return this;}
            Builder setLineSpacing(float add,float factor){spacing=factor;return this;}
            StaticLayout build(){return new StaticLayout(this);}
        }
        StaticLayout(Builder b){
            paint=b.paint;
            ascent=Math.round(TextPaint.metric("",paint.face,paint.size,5));
            height=ascent+Math.round(TextPaint.metric("",paint.face,paint.size,6));
            step=Math.round(height*b.spacing);
            int paragraphStart=0;
            for(String paragraph:b.text.split("\\n",-1)){
                String line="";
                int lineStart=paragraphStart,wordStart=paragraphStart;
                for(String word:paragraph.split(" ")){
                    String next=line.isEmpty()?word:line+" "+word;
                    if(paint.measureText(next)<=b.width){line=next;wordStart+=word.length()+1;continue;}
                    if(!line.isEmpty()){lines.add(line);lineStarts.add(lineStart);}
                    line="";
                    lineStart=wordStart;
                    for(int i=0;i<word.length();i++){
                        char ch=word.charAt(i);
                        if(!line.isEmpty()&&paint.measureText(line+ch)>b.width){
                            lines.add(line);lineStarts.add(lineStart);line="";lineStart=wordStart+i;
                        }
                        line+=ch;
                    }
                    wordStart+=word.length()+1;
                }
                lines.add(line);lineStarts.add(lineStart);
                paragraphStart+=paragraph.length()+1;
            }
            lineStarts.add(b.text.length());
        }
        int getLineStart(int i){return lineStarts.get(i);}
        int getLineCount(){return lines.size();}
        int getLineTop(int i){return i*step;}
        int getLineBottom(int i){return i*step+(i+1==lines.size()?height:step);}
        int getHeight(){return getLineBottom(lines.size()-1);}
        void draw(Canvas c){for(int i=0;i<lines.size();i++)c.drawText(lines.get(i),0,getLineTop(i)+ascent,paint);}
    }
}
