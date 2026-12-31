package com.shlemko.upckpcalendar;

import java.util.*;

/** Logical print page numbers, exact top-down destinations and visible link areas.
 * A fixed number of front matter leaves lets the real paginator run just once. */
final class PdfBookNavigation {
    static final String CONTENTS="contents",FEASTS="feasts",PUBLICATION="publication";
    static String monthIndex(int m){return "index-"+m;}
    static String month(int m){return "month-"+m;}
    static String day(int m,int d){return "day-"+m+"-"+d;}
    final int first,last,contentsPages;
    final Map<String,Anchor> anchors=new LinkedHashMap<>();
    final List<Hotspot> links=new ArrayList<>();
    final List<External> externalLinks=new ArrayList<>();
    final List<Bookmark> outline=new ArrayList<>();
    Attachment attachment;
    PdfBookNavigation(int first,int last){
        this.first=first;this.last=last;
        contentsPages=first==last?1:1+last-first+1;
    }
    /** Non-calendar books measure their own front contents leaves. They
     * share the exact page destinations, outline and link writer. */
    PdfBookNavigation(int contentsPages){
        if(contentsPages<1)throw new IllegalArgumentException("Invalid PDF contents count");
        this.first=0;this.last=0;this.contentsPages=contentsPages;
    }
    boolean annual(){return first!=last;}
    int indexPage(int m){return annual()?3+m-first:2;}
    static final class Anchor {
        final int page;final float y;
        Anchor(int page,float y){this.page=page;this.y=y;}
    }
    static final class Hotspot {
        final int page;final float x,y,w,h;final String id;
        Hotspot(int page,float x,float y,float w,float h,String id){
            this.page=page;this.x=x;this.y=y;this.w=w;this.h=h;this.id=id;
        }
    }
    static final class External {
        final int page;final float x,y,w,h;final String url;
        External(int page,float x,float y,float w,float h,String url){
            this.page=page;this.x=x;this.y=y;this.w=w;this.h=h;this.url=url;
        }
    }
    /** One optional UTF-8 supplement, in the document catalog rather than
     * a visible print leaf. Calendar PDFs do not add an attachment. */
    static final class Attachment {
        final String name,text;
        Attachment(String name,String text){this.name=name;this.text=text;}
    }
    void attach(String name,String text){
        if(attachment!=null||name==null||!name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,100}\\.txt")||
                text==null||text.trim().isEmpty())
            throw new IllegalArgumentException("Invalid PDF attachment");
        attachment=new Attachment(name,text);
    }
    static final class Bookmark {
        final String id,title,parent;
        Bookmark(String id,String title,String parent){
            this.id=id;this.title=title;this.parent=parent;
        }
    }
    void anchor(String id,int page,float y){
        if(page<1||y<0||anchors.put(id,new Anchor(page,y))!=null)
            throw new IllegalStateException("Duplicate/invalid PDF destination "+id);
    }
    int page(String id){return target(id).page;}
    Anchor target(String id){
        Anchor a=anchors.get(id);if(a==null)throw new IllegalStateException("Missing PDF destination "+id);return a;
    }
    void link(int page,float x,float y,float w,float h,String id){
        if(page<1||x<0||y<0||w<=0||h<=0)throw new IllegalArgumentException("Invalid PDF link area");
        links.add(new Hotspot(page,x,y,w,h,id));
    }
    void bookmark(String id,String title,String parent){outline.add(new Bookmark(id,title,parent));}
    void external(int page,float x,float y,float w,float h,String url){
        if(page<1||x<0||y<0||w<=0||h<=0||url==null||!url.startsWith("https://"))
            throw new IllegalArgumentException("Invalid PDF external link");
        externalLinks.add(new External(page,x,y,w,h,url));
    }
    void validate(int pages,int w,int h){
        for(Anchor a:anchors.values())if(a.page>pages||a.y>=h)throw new IllegalStateException("PDF destination outside page");
        Set<String> seen=new HashSet<>();
        for(Bookmark b:outline){
            target(b.id);
            if((b.parent!=null&&!seen.contains(b.parent))||!seen.add(b.id))
                throw new IllegalStateException("Invalid PDF outline "+b.id);
        }
        for(External link:externalLinks){
            if(link.page>pages||link.x+link.w>w+.01f||link.y+link.h>h+.01f)
                throw new IllegalStateException("PDF external link outside page "+link.page);
        }
        for(Hotspot link:links){
            target(link.id);
            if(link.page>pages||link.x+link.w>w+.01f||link.y+link.h>h+.01f)
                throw new IllegalStateException("PDF link outside page "+link.page);
        }
    }
}
