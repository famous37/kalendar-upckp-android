package com.shlemko.upckpcalendar;

import static com.shlemko.upckpcalendar.WebGraphics.*;
import android.content.Context;
import org.teavm.jso.JSBody;
import java.io.*;

/** PDFKit keeps the reserved front leaves in its page buffer. The renderer
 * fills them only when the real page numbers are known. */
final class PdfBookNavigationWriter {
    @JSBody(params={"w","h","count"},script="for(let i=0;i<count;i++)self.pdf.addPage({size:[w,h],margin:0});")
    private static native void placeholders(int w,int h,int count);
    static void reserve(PdfDocument doc,int w,int h,int count){placeholders(w,h,count);}
    @JSBody(params={"logical"},script="self.pdf.switchToPage(logical-1);")
    private static native void switchPage(int logical);
    static PdfDocument.Page contentsPage(PdfDocument doc,int w,int h,int logical){
        switchPage(logical);return new PdfDocument.Page();
    }
    @JSBody(params={"page","id","y"},script="self.pdf.switchToPage(page-1);self.pdf.addNamedDestination(id,'XYZ',0,y,null);")
    private static native void anchor(int page,String id,float y);
    @JSBody(params={"page","x","y","w","h","id"},script="self.pdf.switchToPage(page-1);self.pdf.goTo(x,y,w,h,id);")
    private static native void link(int page,float x,float y,float w,float h,String id);
    @JSBody(params={"page","x","y","w","h","url"},script="self.pdf.switchToPage(page-1);self.pdf.link(x,y,w,h,url);")
    private static native void external(int page,float x,float y,float w,float h,String url);
    @JSBody(params={"name","text"},script="self.pdf.file(new TextEncoder().encode(text).buffer,{name,type:'text/plain',description:'Sources, licences and attribution',relationship:'Supplement'});")
    private static native void attach(String name,String text);
    // PDFKit's outline.addItem binds a bookmark to the current page. Its
    // default Fit destination is replaced by the exact native XYZ position.
    @JSBody(params={"page","id","y","title","parent"},script=
        "const p=self.pdf;p.switchToPage(page-1);"+
        "const item=(parent==null?p.outline:self.printOutlineItems.get(parent)).addItem(title,{expanded:false});"+
        "item.outlineData.Dest=[p.page.dictionary,'XYZ',0,p.page.height-y,null];self.printOutlineItems.set(id,item);")
    private static native void outline(int page,String id,float y,String title,String parent);
    @JSBody(params={"total"},script="if(self.pdf.bufferedPageRange().count!==total)throw Error('PDF navigation page count mismatch');self.printOutlineItems=new Map();")
    private static native void start(int total);
    static void write(Context ctx,PdfDocument doc,OutputStream out,PdfBookNavigation nav,int total,int w,int h){
        nav.validate(total,w,h);start(total);
        for(var e:nav.anchors.entrySet())anchor(e.getValue().page,e.getKey(),e.getValue().y);
        for(PdfBookNavigation.Hotspot a:nav.links)link(a.page,a.x,a.y,a.w,a.h,a.id);
        for(PdfBookNavigation.External a:nav.externalLinks)external(a.page,a.x,a.y,a.w,a.h,a.url);
        for(PdfBookNavigation.Bookmark b:nav.outline){
            PdfBookNavigation.Anchor a=nav.target(b.id);outline(a.page,b.id,a.y,b.title,b.parent);
        }
        if(nav.attachment!=null)attach(nav.attachment.name,nav.attachment.text);
        doc.close();
    }
}
