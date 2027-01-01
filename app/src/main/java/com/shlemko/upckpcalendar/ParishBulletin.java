package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Canvas;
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
import android.text.InputFilter;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.widget.TextView;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Public calendar data and text typed into this form only. No saved personal lists. */
final class ParishBulletin extends PrintDocumentAdapter {
    private final Context app;
    private final boolean en;
    private final String title,period,style;
    private final List<String[]> week=new ArrayList<>();
    private final String[] fields;
    private final int start;
    private final CalendarStyle calendar;
    private final boolean qr;
    private static final PrintAttributes.MediaSize[] MEDIA={PrintAttributes.MediaSize.ISO_A4,PrintAttributes.MediaSize.ISO_A5,PrintAttributes.MediaSize.ISO_A6};
    private static final String[] PAPER={"A4","A5","A6"};
    private static String[] options(boolean en){
        return en?new String[]{"Week","Month","Great Lent · Forty Days","Holy Week"}:
                new String[]{"Тиждень","Місяць","Великий піст · Чотиридесятниця","Страсна седмиця"};
    }
    private static String dates(ChurchDate d,int mode){
        int[] range=ParishDates.range(d.jdn,d.calendarStyle,mode);
        return ChurchDate.full(CalendarMath.fromJulianDayGregorian(range[0]),d.locale)+" – "+
                ChurchDate.full(CalendarMath.fromJulianDayGregorian(range[1]),d.locale);
    }
    private PrintAttributes attributes;
    private List<List<Block>> pages;

    ParishBulletin(MainActivity a,ChurchDate anchor,String[] fields,int mode,boolean qr){
        app=a.getApplicationContext();en="en".equals(anchor.locale.getLanguage());
        title=en?"Parish bulletin":"Парафіяльний вісник";
        this.fields=fields;
        style=a.getResources().getStringArray(R.array.calendar_styles)[anchor.calendarStyle.ordinal()]
                +(en?" · Civil dates":" · Цивільні дати");
        int[] range=ParishDates.range(anchor.jdn,anchor.calendarStyle,mode);
        int first=range[0],last=range[1];
        start=first;calendar=anchor.calendarStyle;this.qr=qr;
        period=options(en)[mode]+" · "+dates(anchor,mode);
        for(int j=first;j<=last;j++){
            ChurchDate d=new ChurchDate(j,anchor.calendarStyle,anchor.locale);
            String name=TextUtils.join(" · ",CommemorationUi.titles(d,d.record(a.data)));
            String fast=LiturgicalCalendar.NO_FAST_MARK.equals(d.fasting())?"":YearOverview.fasting(d,en,true);
            week.add(new String[]{d.weekday(),ChurchDate.format(d.civil,d.locale),name,fast});
        }
    }
    static void show(MainActivity a){show(a,new Bundle());}
    static void show(MainActivity a,Bundle saved){
        if(CalendarPrint.busy(a))return;
        ChurchDate anchor=a.date;
        String[] values={"","",""};
        ParishBulletin draft=new ParishBulletin(a,anchor,values,0,false);
        boolean en=draft.en;
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog dialog=new CalendarDialog(a,draft.title,ui.scroll(body));
        int[] choice={saved.getInt("period"),saved.getInt("paper")};
        String[] options=options(en);
        TextView period=ui.button(options[choice[0]],()->{}),paper=ui.button(PAPER[choice[1]],()->{});
        TextView label=ui.body(dates(anchor,choice[0]),ui.ink);
        period.setOnClickListener(v->CalendarDialog.choose(a,en?"Period":"Період",options,choice[0],i->{
            choice[0]=i;period.setText(options[i]);label.setText(dates(anchor,i));
        }));
        paper.setOnClickListener(v->CalendarDialog.choose(a,en?"Paper size":"Формат паперу",PAPER,choice[1],i->{
            choice[1]=i;paper.setText(PAPER[i]);
        }));
        ui.heading(body,en?"Period":"Період");
        body.addView(period);ui.above(body,label,6);
        ui.heading(body,en?"Paper size":"Формат паперу");
        body.addView(paper);
        CalendarToggle qr=ui.toggle(en?"QR code for each day":"QR-код на кожен день",
                en?"Each code links only to the public date and calendar style.":"Кожен код містить лише посилання на дату й календарний стиль.",saved.getBoolean("qr"));
        ui.above(body,qr,8);
        ui.above(body,ui.metadata(draft.style,ui.muted),6);
        ui.above(body,ui.body(en?"All fields are optional. The text you enter appears only in the bulletin.":
                "Усі поля можна залишити порожніми. Заповнені поля з’являться тільки у віснику.",ui.ink),10);
        String[] labels=en?new String[]{"Parish name","Service times","Announcements"}:
                new String[]{"Назва парафії","Розклад богослужінь","Оголошення"};
        int[] max={90,260,400},lines={1,4,6};
        EditText[] edits=new EditText[3];
        for(int i=0;i<3;i++){
            ui.above(body,ui.body(labels[i],ui.muted),14);
            EditText edit=edits[i]=ui.field();
            edit.setSaveEnabled(false);edit.setContentDescription(labels[i]);
            edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max[i])});
            if(i>0){
                edit.setSingleLine(false);edit.setMinLines(3);edit.setMaxLines(lines[i]+2);
                edit.setGravity(Gravity.START|Gravity.TOP);
            }
            edit.setText(saved.getString("field"+i,""));ui.above(body,edit,6);
        }
        java.util.function.Supplier<Bundle> form=()->{
            Bundle b=new Bundle();b.putBoolean("bulletin",true);b.putInt("period",choice[0]);
            b.putInt("paper",choice[1]);b.putBoolean("qr",qr.isChecked());
            for(int i=0;i<3;i++)b.putString("field"+i,edits[i].getText().toString());
            return b;
        };
        a.calendarPrintForm=form;
        final java.util.concurrent.Future<?>[] task={null};
        final boolean[] closed={false};
        Runnable cancel=()->{closed[0]=true;if(task[0]!=null)task[0].cancel(true);};
        a.calendarPrintCleanups.add(cancel);
        dialog.dialog.setOnDismissListener(d->{
            cancel.run();a.calendarPrintCleanups.remove(cancel);
            if(a.calendarPrintForm==form)a.calendarPrintForm=null;
        });
        TextView print=ui.button(en?"Print":"Друк",()->{});
        ui.above(body,print,14);
        TextView[] actions=new TextView[2];
        java.util.function.IntConsumer run=operation->{
            if(closed[0]||task[0]!=null||CalendarPrint.busy(a))return;
            String[] text=new String[3];
            for(int i=0;i<3;i++){
                text[i]=edits[i].getText().toString().trim();
                if(text[i].split("\r\n?|\n",-1).length>lines[i]){
                    edits[i].setError((en?"Maximum lines · ":"Допустима кількість рядків · ")+lines[i]);
                    edits[i].requestFocus();return;
                }
            }
            int size=choice[1];
            Bundle snapshot=form.get();
            ParishBulletin issue;
            try{issue=new ParishBulletin(a,anchor,text,choice[0],qr.isChecked());}
            catch(RuntimeException error){
                android.util.Log.e("ParishBulletin","Calendar data",error);
                Toast.makeText(a,en?"Could not load this period.":"Не вдалося завантажити обраний період.",Toast.LENGTH_LONG).show();return;
            }
            CalendarPrint.PdfSource source=out->issue.writePdf(size,out);
            if(operation==1){CalendarPrint.previewDocument(a,en,source);return;}
            if(operation==2){
                try{
                    PrintManager printer=(PrintManager)a.getSystemService(Context.PRINT_SERVICE);
                    if(printer!=null&&printer.print(issue.title,issue,new PrintAttributes.Builder()
                            .setMediaSize(MEDIA[size]).build())!=null)return;
                }catch(RuntimeException unavailable){android.util.Log.w("ParishBulletin","Printer unavailable",unavailable);}
                Toast.makeText(a,en?"No print service. Save the PDF instead.":"Служба друку недоступна. Збережіть PDF.",Toast.LENGTH_LONG).show();
            }
            java.util.function.Consumer<Boolean> busy=working->{
                for(TextView button:actions)button.setEnabled(!working);
                for(EditText edit:edits)edit.setEnabled(!working);
                period.setEnabled(!working);paper.setEnabled(!working);print.setEnabled(!working);
                qr.setEnabled(!working);qr.control.setEnabled(!working);
                actions[0].setText(working?(en?"Preparing…":"Створення…"):(en?"Create PDF":"Створити PDF"));
            };
            busy.accept(true);
            task[0]=CalendarPrint.submitPreparation(()->{
                CalendarPrint.Prepared result;
                try{result=CalendarPrint.prepare(issue.app,source,null);}
                catch(Exception failure){
                    android.util.Log.e("ParishBulletin","PDF preparation",failure);
                    a.runOnUiThread(()->{
                        if(closed[0]||a.isDestroyed())return;
                        task[0]=null;busy.accept(false);
                        Toast.makeText(a,en?"Could not create PDF. Try a larger page.":"Не вдалося створити PDF. Оберіть більший формат.",Toast.LENGTH_LONG).show();
                    });return;
                }
                a.runOnUiThread(()->{
                    if(closed[0]||a.isDestroyed()||a.isFinishing()||a.isChangingConfigurations()){
                        result.file.delete();return;
                    }
                    task[0]=null;busy.accept(false);
                    Bundle request=new Bundle();request.putBundle("form",snapshot);
                    request.putString("locale",en?"en":"uk-UA");result.bind(request);
                    try{CalendarPrint.launchPreparedPicker(a,dialog,"Parish-Bulletin-"+PAPER[size]+".pdf",request);}
                    catch(android.content.ActivityNotFoundException|SecurityException missing){
                        result.file.delete();a.pendingCalendarPrint=null;
                        Toast.makeText(a,en?"No document picker.":"Засіб збереження недоступний.",Toast.LENGTH_LONG).show();
                    }
                });
            });
        };
        actions[0]=dialog.action(en?"Create PDF":"Створити PDF",()->run.accept(0));
        actions[1]=dialog.secondaryAction(en?"PDF preview":"Перегляд PDF",()->run.accept(1));
        print.setOnClickListener(v->run.accept(2));
        dialog.show();
    }
    private static final int WINE=0xff692438, INK=0xff222124, MUTED=0xff494447;
    private static final class Block {
        final List<StaticLayout> texts=new ArrayList<>();
        final List<Integer> x=new ArrayList<>(),y=new ArrayList<>();
        final boolean rule;
        int height;
        int qrDay;
        CalendarStyle qrStyle;
        Block(boolean rule){this.rule=rule;}
        int add(String s,int left,int top,int width,float size,int color,boolean bold,boolean serif){
            if(s.isEmpty())return top;
            TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(size);paint.setColor(color);
            paint.setTypeface(Typeface.create(serif?Typeface.SERIF:Typeface.SANS_SERIF,bold?Typeface.BOLD:Typeface.NORMAL));
            StaticLayout layout=StaticLayout.Builder.obtain(s,0,s.length(),paint,width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).setLineSpacing(0,1.05f).build();
            texts.add(layout);x.add(left);y.add(top);
            int end=top+layout.getHeight();
            height=Math.max(height,end);return end;
        }
        void draw(Canvas c,int left,int top,int w,Paint stroke){
            if(rule)c.drawLine(left,top,left+w,top,stroke);
            if(qrStyle!=null){
                // Encode off the UI thread when writing a requested page, with a four-module quiet zone.
                String bits=ParishDates.qr(qrDay,qrStyle);
                int n=(int)Math.sqrt(bits.length());
                Paint dark=new Paint();dark.setColor(0xff000000);
                float pitch=60f/(n+8);
                c.save();c.translate(left+w-60+4*pitch,top+4+4*pitch);c.scale(pitch,pitch);
                for(int y0=0;y0<n;y0++){
                    int x0=0;
                    while(x0<n){
                        if(bits.charAt(y0*n+x0)=='0'){x0++;continue;}
                        int begin=x0++;
                        while(x0<n&&bits.charAt(y0*n+x0)=='1')x0++;
                        c.drawRect(begin,y0,x0,y0+1,dark);
                    }
                }
                c.restore();
            }
            for(int n=0;n<texts.size();n++){
                c.save();c.translate(left+x.get(n),top+y.get(n));
                texts.get(n).draw(c);c.restore();
            }
        }
    }
    private List<Block> blocks(int w,float size){
        List<Block> list=new ArrayList<>();
        Block head=new Block(false);
        int y=head.add(fields[0].isEmpty()?(en?"Orthodox Church Calendar":"Церковний календар"):title,
                0,0,w,size*.86f,WINE,true,false);
        y=head.add(fields[0].isEmpty()?title:fields[0],0,y+4,w,size*1.65f,INK,true,true);
        head.add(period+"\n"+style,0,y+5,w,size*.9f,MUTED,false,false);list.add(head);
        int usable=w-(qr?66:0);
        boolean stacked=usable<225;
        int col=stacked?usable:usable/4, dayIndex=0;
        for(String[] day:week){
            Block row=new Block(true);
            int date=row.add(day[0],0,6,col-6,size*.94f,WINE,true,false);
            int afterDate=row.add(day[1],0,date+1,col-6,size*.86f,MUTED,false,false);
            if(qr){row.qrDay=start+dayIndex;row.qrStyle=calendar;row.height=Math.max(64,row.height);}
            dayIndex++;
            int end=row.add(day[2],stacked?0:col,stacked?afterDate+3:6,stacked?usable:usable-col,size,INK,true,true);
            row.add(day[3],stacked?0:col,end+2,stacked?usable:usable-col,size*.86f,MUTED,false,false);
            list.add(row);
        }
        for(int i=1;i<=2;i++){
            if(fields[i].isEmpty())continue;
            Block note=new Block(true);
            int end=note.add(i==1?(en?"Service times":"Розклад богослужінь"):(en?"Announcements":"Оголошення"),
                    0,7,w,size*1.08f,WINE,true,true);
            note.add(fields[i],0,end+3,w,size,INK,false,true);list.add(note);
        }
        Block credit=new Block(true);
        credit.add(en?"Orthodox Church Calendar · Vasyl Shlemko":"Церковний календар · Василь Шлемко",0,6,w,9,MUTED,false,false);
        list.add(credit);return list;
    }
    private List<List<Block>> paginate(int w,int h,CancellationSignal cancel){
        List<List<Block>> sheets=new ArrayList<>();
        if(w<175||h<248||w>=h)throw new IllegalArgumentException();
        sizes: for(float size:new float[]{12,11.5f,11,10.5f,10,9.5f}){
            if(cancel.isCanceled())return null;
            sheets.clear();
            List<Block> sheet=new ArrayList<>();sheets.add(sheet);int used=0;
            for(Block row:blocks(w,size)){
                if(row.height>h){if(size<=9.5f)throw new IllegalArgumentException();continue sizes;}
                if(used+row.height>h){
                    sheet=new ArrayList<>();sheets.add(sheet);used=0;
                }
                sheet.add(row);used+=row.height+7;
            }
            if(sheets.size()==1||week.size()>7&&size<=10.5f)break;
        }
        return sheets;
    }
    // Standalone document: no printer, spooler or print service required.
    void writePdf(int size,OutputStream out)throws IOException{
        int width=new int[]{595,420,298}[size],height=new int[]{842,595,420}[size];
        List<List<Block>> sheets=paginate(width-48,height-48,new CancellationSignal());
        PdfDocument doc=new PdfDocument();
        try{
            for(int i=0;i<sheets.size();i++){
                if(Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException();
                PdfDocument.Page page=doc.startPage(new PdfDocument.PageInfo.Builder(width,height,i+1).create());
                try{drawPage(page,sheets.get(i),width-48);}finally{doc.finishPage(page);}
            }
            doc.writeTo(out);
        }finally{doc.close();}
    }
    private static void drawPage(PdfDocument.Page page,List<Block> rows,int width){
        Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setColor(0xffb9aaa2);stroke.setStrokeWidth(.6f);
        int top=24;
        for(Block block:rows){
            block.draw(page.getCanvas(),24,top,width,stroke);top+=block.height+7;
        }
    }
    @Override public void onLayout(PrintAttributes old,PrintAttributes next,CancellationSignal cancel,
            LayoutResultCallback result,Bundle extras){
        PrintedPdfDocument doc=null;
        try{
            doc=new PrintedPdfDocument(app,next);
            int w=doc.getPageContentRect().width()-48,h=doc.getPageContentRect().height()-48;
            List<List<Block>> sheets=paginate(w,h,cancel);
            if(sheets==null){result.onLayoutCancelled();return;}
            pages=sheets;attributes=next;
            result.onLayoutFinished(new PrintDocumentInfo.Builder(en?"Parish-bulletin.pdf":"Парафіяльний-вісник.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(sheets.size()).build(),!next.equals(old));
        }catch(RuntimeException err){result.onLayoutFailed(en?"Select portrait paper with smaller margins.":"Виберіть книжковий формат із меншими полями.");}
        finally{if(doc!=null)doc.close();}
    }
    private static boolean requested(PageRange[] ranges,int n){
        for(PageRange r:ranges)if(r.getStart()<=n&&n<=r.getEnd())return true;
        return false;
    }
    @Override public void onWrite(PageRange[] ranges,ParcelFileDescriptor target,CancellationSignal cancel,
            WriteResultCallback result){
        PrintAttributes options=attributes;
        List<List<Block>> snapshot=pages;
        new Thread(()->{
            List<PageRange> written=new ArrayList<>();
            try(OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(target)){
                PrintedPdfDocument doc=new PrintedPdfDocument(app,options);
                try{
                    int w=doc.getPageContentRect().width()-48;
                    for(int i=0;i<snapshot.size()&&!cancel.isCanceled();i++){
                        if(!requested(ranges,i))continue;
                        PdfDocument.Page page=doc.startPage(i);
                        try{
                            drawPage(page,snapshot.get(i),w);
                        }finally{doc.finishPage(page);}
                        written.add(new PageRange(i,i));
                    }
                    if(!cancel.isCanceled())doc.writeTo(out);
                }finally{doc.close();}
            }catch(IOException|RuntimeException err){
                if(cancel.isCanceled())result.onWriteCancelled();
                else result.onWriteFailed(en?"Could not print the bulletin.":"Не вдалося надрукувати вісник.");
                return;
            }
            if(cancel.isCanceled())result.onWriteCancelled();
            else result.onWriteFinished(written.toArray(new PageRange[0]));
        },"calendar-parish-print").start();
    }
}
