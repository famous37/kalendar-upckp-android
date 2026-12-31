package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.pdf.PdfDocument;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.*;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.*;
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.*;
import java.io.*;
import java.util.*;

/** Android's native PdfDocument draws the entire book. PDFBox only moves the
 * late-rendered contents leaves into their reserved front positions and adds
 * native PDF links and outline entries. All work is local, disk-backed, and
 * no page art/text is rasterized or re-rendered. */
final class PdfBookNavigationWriter {
    static void reserve(PdfDocument doc,int w,int h,int count){}
    static PdfDocument.Page contentsPage(PdfDocument doc,int w,int h,int logical){
        return doc.startPage(new PdfDocument.PageInfo.Builder(w,h,logical).create());
    }
    static void write(Context ctx,PdfDocument drawing,OutputStream out,PdfBookNavigation nav,int total,int w,int h)throws IOException{
        File raw=null;
        try{
            // PdfDocument owns native page buffers. Release them before
            // loading the finished PDF, even on a failed first-stage write.
            try{
                raw=File.createTempFile("calendar-print-navigation-",".pdf",PrintScratch.directory(ctx.getCacheDir()));
                try(OutputStream file=new BufferedOutputStream(new FileOutputStream(raw))){drawing.writeTo(file);}
            }finally{drawing.close();}
            PDFBoxResourceLoader.init(ctx);
            try(PDDocument doc=PDDocument.load(raw,MemoryUsageSetting.setupTempFileOnly().setTempDir(PrintScratch.directory(ctx.getCacheDir())))){
                finish(doc,nav,total,w,h);
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");
                doc.save(out);
            }
        }finally{if(raw!=null)raw.delete();}
    }
    static void finish(PDDocument doc,PdfBookNavigation nav,int total,int w,int h)throws IOException{
        nav.validate(total,w,h);
        if(doc.getNumberOfPages()!=total)throw new IOException("PDF navigation page count mismatch");
        PDPageTree pages=doc.getPages();
        PDPage before=pages.get(1);
        List<PDPage> indexes=new ArrayList<>();
        for(int i=total-nav.contentsPages;i<total;i++)indexes.add(pages.get(i));
        for(PDPage index:indexes){pages.remove(index);pages.insertBefore(index,before);}
        // Cache the page objects: repeated PDPageTree traversal for a very
        // long annual book would otherwise unnecessarily multiply work.
        List<PDPage> ordered=new ArrayList<>();for(PDPage page:pages)ordered.add(page);
        for(PdfBookNavigation.Hotspot link:nav.links){
            PDPage src=ordered.get(link.page-1);
            PDAnnotationLink annotation=new PDAnnotationLink();
            annotation.setRectangle(new PDRectangle(link.x,h-link.y-link.h,link.w,link.h));
            PDBorderStyleDictionary border=new PDBorderStyleDictionary();border.setWidth(0);annotation.setBorderStyle(border);
            annotation.setDestination(destination(ordered,nav.target(link.id),h));
            src.getAnnotations().add(annotation);
        }
        for(PdfBookNavigation.External link:nav.externalLinks){
            PDAnnotationLink annotation=new PDAnnotationLink();
            annotation.setRectangle(new PDRectangle(link.x,h-link.y-link.h,link.w,link.h));
            PDBorderStyleDictionary border=new PDBorderStyleDictionary();border.setWidth(0);annotation.setBorderStyle(border);
            PDActionURI action=new PDActionURI();action.setURI(link.url);annotation.setAction(action);
            ordered.get(link.page-1).getAnnotations().add(annotation);
        }
        PDDocumentOutline outline=new PDDocumentOutline();doc.getDocumentCatalog().setDocumentOutline(outline);
        Map<String,PDOutlineItem> items=new LinkedHashMap<>();
        for(PdfBookNavigation.Bookmark item:nav.outline){
            PDOutlineItem node=new PDOutlineItem();node.setTitle(item.title);
            node.setDestination(destination(ordered,nav.target(item.id),h));
            PDOutlineNode parent=item.parent==null?outline:items.get(item.parent);
            parent.addLast(node);items.put(item.id,node);
        }
        outline.openNode();
    }
    private static PDPageXYZDestination destination(List<PDPage> pages,PdfBookNavigation.Anchor target,int h){
        PDPageXYZDestination dest=new PDPageXYZDestination();dest.setPage(pages.get(target.page-1));
        dest.setLeft(0);dest.setTop(Math.round(h-target.y));dest.setZoom(0);return dest;
    }
}
