package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.pdf.PdfDocument;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.*;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import com.tom_roush.pdfbox.cos.COSArray;
import com.tom_roush.pdfbox.cos.COSStream;
import com.tom_roush.pdfbox.pdmodel.font.PDFont;
import com.tom_roush.pdfbox.cos.COSName;
import java.nio.charset.StandardCharsets;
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
        if(nav.attachment!=null){
            repairPrayerText(ordered);
            attach(doc,nav.attachment);
        }
    }
    /**
     * Shaping і + a combining accent selects Noto Serif's idotlesscy
     * (GID 2048 in both bundled faces). It has no standalone Unicode scalar.
     * Skia writes U+0000 for that glyph. Restore its base letter in ToUnicode
     * only, leaving the following mark, glyphs, positions and page streams intact.
     */
    private static void repairPrayerText(List<PDPage> pages)throws IOException{
        Set<COSStream> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        for(PDPage page:pages){
            PDResources resources=page.getResources();
            if(resources==null)continue;
            for(COSName key:resources.getFontNames()){
                PDFont font=resources.getFont(key);
                if(font==null||font.getName()==null||!font.getName().contains("NotoSerif")||
                        !"Identity-H".equals(font.getCOSObject().getNameAsString(COSName.ENCODING)))continue;
                Object map=font.getCOSObject().getDictionaryObject(COSName.TO_UNICODE);
                if(!(map instanceof COSStream)||!seen.add((COSStream)map))continue;
                COSStream stream=(COSStream)map;
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                try(InputStream source=stream.createInputStream()){
                    byte[] buffer=new byte[4096];
                    for(int n;(n=source.read(buffer))!=-1;)bytes.write(buffer,0,n);
                }
                String cmap=bytes.toString("US-ASCII");
                String fixed=cmap.replaceAll("(?im)^([ \\t]*<0800>[ \\t]*(?:<0800>[ \\t]*)?)<0000>[ \\t]*$", "$1<0456>");
                if(!fixed.equals(cmap)){
                    try(OutputStream out=stream.createOutputStream(COSName.FLATE_DECODE)){
                        out.write(fixed.getBytes(StandardCharsets.US_ASCII));
                    }
                }
            }
        }
    }
    /** A standard embedded file in the Catalog's name tree, available in
     * ordinary PDF attachment panels. No visible page or text is added. */
    private static void attach(PDDocument doc,PdfBookNavigation.Attachment attachment)throws IOException{
        PDDocumentCatalog catalog=doc.getDocumentCatalog();
        PDDocumentNameDictionary names=catalog.getNames();
        if(names==null)names=new PDDocumentNameDictionary(catalog);
        if(names.getEmbeddedFiles()!=null)throw new IOException("Unexpected existing PDF attachment");
        byte[] bytes=attachment.text.getBytes(StandardCharsets.UTF_8);
        PDEmbeddedFile embedded=new PDEmbeddedFile(doc,new ByteArrayInputStream(bytes),COSName.FLATE_DECODE);
        embedded.setSubtype("text/plain");embedded.setSize(bytes.length);
        PDComplexFileSpecification spec=new PDComplexFileSpecification();
        spec.setFile(attachment.name);spec.setFileUnicode(attachment.name);
        spec.setFileDescription("Sources, licences and attribution");
        spec.setEmbeddedFile(embedded);spec.setEmbeddedFileUnicode(embedded);
        spec.getCOSObject().setName(COSName.getPDFName("AFRelationship"),"Supplement");
        PDEmbeddedFilesNameTreeNode tree=new PDEmbeddedFilesNameTreeNode();
        tree.setNames(Collections.singletonMap(attachment.name,spec));
        names.setEmbeddedFiles(tree);catalog.setNames(names);
        // Associated-file relationship supplements standard EmbeddedFiles
        // name-tree discovery in PDF readers. It never affects printed art.
        COSArray associated=new COSArray();associated.add(spec.getCOSObject());
        catalog.getCOSObject().setItem(COSName.getPDFName("AF"),associated);
    }
    private static PDPageXYZDestination destination(List<PDPage> pages,PdfBookNavigation.Anchor target,int h){
        PDPageXYZDestination dest=new PDPageXYZDestination();dest.setPage(pages.get(target.page-1));
        dest.setLeft(0);dest.setTop(Math.round(h-target.y));dest.setZoom(0);return dest;
    }
}
