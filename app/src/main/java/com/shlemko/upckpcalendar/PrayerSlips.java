package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.print.pdf.PrintedPdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.Toast;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Only explicit printing passes names to the system print dialog. No file cache. */
final class PrayerSlips extends PrintDocumentAdapter {
    private final Context app;
    private final List<PersonalEntry> records=new ArrayList<>();
    private final boolean en;
    private PrintAttributes attributes;
    private List<Slip> slips;

    static void print(MainActivity a,List<PersonalEntry> entries,boolean en){
        PrintManager manager=(PrintManager)a.getSystemService(Context.PRINT_SERVICE);
        String error=en?"Printing unavailable.":"Друк недоступний.";
        if(manager!=null){
            try{
                manager.print(en?"Prayer slips":"Записки",new PrayerSlips(a,entries,en),
                        new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
                return;
            }catch(RuntimeException unavailable){/* No print service on this device. */}
        }
        Toast.makeText(a,error,Toast.LENGTH_SHORT).show();
    }
    private PrayerSlips(Context context,List<PersonalEntry> entries,boolean en){
        this.app=context.getApplicationContext();
        this.en=en;
        for(PersonalEntry e:entries)if(!e.type.equals(PersonalEntry.NAME_DAY))records.add(e);
    }
    private static final class Slip {
        final StaticLayout title;
        final List<StaticLayout> names=new ArrayList<>();
        int height;
        Slip(StaticLayout title){ this.title=title; height=title.getHeight()+12; }
        void draw(Canvas c,float x,float y,float w,float h,Paint border){
            c.save();
            c.translate(x,y);
            c.drawRect(2,2,w-2,h-2,border);
            c.translate(12,14);
            title.draw(c);
            c.translate(0,title.getHeight()+12);
            for(StaticLayout layout:names){
                layout.draw(c);
                c.translate(0,layout.getHeight()+4);
            }
            c.restore();
        }
    }
    private static StaticLayout layout(String label,int width,boolean title){
        TextPaint ink=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        ink.setTypeface(Typeface.create(Typeface.SERIF,title?Typeface.BOLD:Typeface.NORMAL));
        ink.setColor(Color.BLACK);
        ink.setTextSize(title?16f:14f);
        return StaticLayout.Builder.obtain(label,0,label.length(),ink,width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).build();
    }
    @Override public void onLayout(PrintAttributes old,PrintAttributes next,CancellationSignal signal,
            LayoutResultCallback callback,Bundle extra){
        attributes=next;
        List<Slip> result=new ArrayList<>();
        PrintedPdfDocument doc=null;
        try{
            doc=new PrintedPdfDocument(app,next);
            int w=doc.getPageContentRect().width()/2-24;
            int h=doc.getPageContentRect().height()/2-28;
            String small=en?"Select A4 or larger paper.":"Виберіть папір А4 або більший.";
            if(w<120||h<140){callback.onLayoutFailed(small);return;}
            for(String kind:new String[]{PersonalEntry.HEALTH,PersonalEntry.REPOSE}){
                StaticLayout title=layout(kind.equals(PersonalEntry.HEALTH)?(en?"For health":"За здоров’я"):
                        (en?"For repose":"За упокій"),w,true);
                Slip slip=null;
                for(PersonalEntry e:records){
                    if(signal.isCanceled()){callback.onLayoutCancelled();return;}
                    if(!kind.equals(e.type))continue;
                    StaticLayout text=layout(e.name,w,false);
                    if(slip==null||slip.names.size()==12||slip.height+text.getHeight()>h){
                        slip=new Slip(title);result.add(slip);
                    }
                    if(slip.height+text.getHeight()>h){callback.onLayoutFailed(small);return;}
                    slip.names.add(text);
                    slip.height+=text.getHeight()+4;
                }
            }
        }catch(RuntimeException err){callback.onLayoutFailed(en?"Unable to prepare slips.":"Не вдалося підготувати записки.");return;}
        finally{if(doc!=null)doc.close();}
        slips=result;
        callback.onLayoutFinished(new PrintDocumentInfo.Builder(en?"Prayer-slips.pdf":"Записки.pdf")
                .setPageCount((result.size()+3)/4).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .build(),!next.equals(old));
    }
    private static boolean requested(PageRange[] pages,int n){
        for(PageRange p:pages)if(n>=p.getStart()&&n<=p.getEnd())return true;
        return false;
    }
    @Override public void onWrite(PageRange[] pages,ParcelFileDescriptor dest,CancellationSignal signal,
            WriteResultCallback callback){
        final PrintAttributes settings=attributes;
        final List<Slip> snapshot=slips;
        new Thread(()->{
            List<PageRange> written=new ArrayList<>();
            try(OutputStream stream=new ParcelFileDescriptor.AutoCloseOutputStream(dest)){
                PrintedPdfDocument doc=new PrintedPdfDocument(app,settings);
                try{
                Paint border=new Paint(Paint.ANTI_ALIAS_FLAG);
                border.setStyle(Paint.Style.STROKE);
                border.setStrokeWidth(.5f);
                border.setColor(Color.GRAY);
                float w=doc.getPageContentRect().width()/2f,h=doc.getPageContentRect().height()/2f;
                for(int n=0;n*4<snapshot.size();n++){
                    if(signal.isCanceled())break;
                    if(!requested(pages,n))continue;
                    PdfDocument.Page page=doc.startPage(n);
                    try{
                        for(int k=0;k<4&&n*4+k<snapshot.size();k++)
                            snapshot.get(n*4+k).draw(page.getCanvas(),k%2*w,k/2*h,w,h,border);
                    }finally{doc.finishPage(page);}
                    written.add(new PageRange(n,n));
                }
                if(!signal.isCanceled())doc.writeTo(stream);
                }finally{doc.close();}
            }catch(IOException|RuntimeException err){
                if(signal.isCanceled())callback.onWriteCancelled();
                else callback.onWriteFailed(en?"Unable to print.":"Не вдалося надрукувати.");
                return;
            }
            if(signal.isCanceled())callback.onWriteCancelled();
            else callback.onWriteFinished(written.toArray(new PageRange[0]));
        },"calendar-slips").start();
    }
}
