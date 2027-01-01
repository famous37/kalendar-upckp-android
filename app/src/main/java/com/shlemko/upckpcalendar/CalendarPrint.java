package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import static com.shlemko.upckpcalendar.CalendarUi.*;

/** Configure and save an offline PDF using Android's document picker. */
final class CalendarPrint {
    static final int REQUEST=7412;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final ExecutorService previewWorker=Executors.newSingleThreadExecutor();
    private static volatile boolean saving;
    static boolean busy(MainActivity a){return a.pendingCalendarPrint!=null||saving;}
    static Future<?> submitPreparation(Runnable task){return worker.submit(task);}
    interface PdfSource {void write(OutputStream out)throws Exception;}
    static final class Prepared {
        final File file;final PrintFileTransaction.Fingerprint fingerprint;
        Prepared(File file,PrintFileTransaction.Fingerprint fingerprint){this.file=file;this.fingerprint=fingerprint;}
        void bind(Bundle request){
            request.putString("preparedPdf",file.getName());
            request.putLong("preparedBytes",fingerprint.bytes);
            request.putString("preparedSha256",fingerprint.sha256);
        }
    }
    /** Same validated private file contract used by calendar and prayerbook.
     * Nothing is written to a document provider before this succeeds. */
    static Prepared prepare(android.content.Context ctx,PdfSource source,Runnable verifying)throws Exception{
        File file=File.createTempFile("calendar-print-",".pdf",PrintScratch.directory(ctx.getCacheDir()));
        boolean ready=false;
        try{
            try(OutputStream out=new BufferedOutputStream(new FileOutputStream(file))){source.write(out);}
            if(verifying!=null)verifying.run();
            PrintFileTransaction.Fingerprint checked=PrintFileTransaction.inspect(file);
            try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
                    PdfRenderer renderer=new PdfRenderer(fd)){
                if(renderer.getPageCount()<1)throw new IOException("PDF has no pages");
            }
            if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
            ready=true;return new Prepared(file,checked);
        }finally{if(!ready)file.delete();}
    }
    private static String tr(boolean en,String uk,String english){return en?english:uk;}
    static void show(MainActivity a,int anchor){show(a,anchor,null);}

    static void show(MainActivity a,int anchor,Bundle draft){
        if(a.calendarPrintForm!=null||a.pendingCalendarPrint!=null||saving)return;
        CalendarUi ui=a.ui;
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        int[] date=CalendarMath.fromJulianDayGregorian(anchor);
        LinearLayout body=ui.page();
        EditText year=ui.field();year.setInputType(InputType.TYPE_CLASS_NUMBER);year.setTypeface(ui.controlFont());
        year.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        year.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        year.setText(draft==null?String.valueOf(date[0]):draft.getString("year_text",String.valueOf(date[0])));
        year.setSelectAllOnFocus(true);year.setContentDescription(tr(en,"Рік","Year"));
        field(ui,body,tr(en,"Рік","Year"),year);
        TextView error=ui.body("",ui.accent);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        error.setVisibility(View.GONE);ui.above(body,error,4);
        ProgressBar busyIndicator=new ProgressBar(a,null,android.R.attr.progressBarStyleSmall);
        busyIndicator.setIndeterminate(true);
        busyIndicator.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ui.accent));
        busyIndicator.setContentDescription(tr(en,"Створення PDF","Preparing PDF"));
        busyIndicator.setVisibility(View.GONE);
        ui.above(body,busyIndicator,4);
        ScrollView form=ui.scroll(body);
        form.setVerticalScrollBarEnabled(true);
        String[] months=new String[13];months[0]=tr(en,"Увесь рік","Entire year");
        for(int i=1;i<=12;i++)months[i]=en?new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[i-1]:ChurchDate.MONTH_NAMES[i-1];
        Spinner month=ui.selector(months,draft==null?0:draft.getInt("month"),tr(en,"Період","Period"));field(ui,body,tr(en,"Період","Period"),month);
        String[] modes=en?new String[]{"Full liturgical book","Illustrated flip calendar","Year / month wall calendar","Traditional wall calendar with daily commemorations","Liturgical calendar with lives of the saints"}:
            new String[]{"Повний богослужбовий календар","Ілюстрований перекидний календар","Настінний календар (рік / місяць)","Класичний настінний місяцеслов","Богослужбовий календар із житіями святих"};
        Spinner mode=ui.selector(modes,draft==null?0:draft.getInt("mode"),tr(en,"Тип видання","Edition"));field(ui,body,tr(en,"Тип видання","Edition"),mode);
        String[] paperLabels={"A5","A4","A3",tr(en,"A4 · два A5 на аркуші","A4 · two A5 per sheet"),"A2","A1"};
        LinearLayout paperHost=ui.column();
        final Spinner[] paper={null};final int[][] paperIds={null};
        field(ui,body,tr(en,"Формат паперу","Paper size"),paperHost);
        Runnable updatePaper=()->{
            int edition=mode.getSelectedItemPosition();
            int oldIndex=paper[0]==null?-1:paper[0].getSelectedItemPosition();
            int previous=oldIndex<0?(draft==null?CalendarPrintPdf.A5:draft.getInt("paper")):paperIds[0][oldIndex];
            int[] ids=edition==CalendarPrintPdf.CLASSIC?new int[]{CalendarPrintPdf.A2,CalendarPrintPdf.A1}:
                edition==CalendarPrintPdf.WALL?new int[]{CalendarPrintPdf.A3,CalendarPrintPdf.A2,CalendarPrintPdf.A1}:
                edition==CalendarPrintPdf.FLIP?new int[]{CalendarPrintPdf.A5,CalendarPrintPdf.A4,CalendarPrintPdf.A3,CalendarPrintPdf.TWO_UP}:
                new int[]{CalendarPrintPdf.A5,CalendarPrintPdf.A4};
            int selected=0;String[] labels=new String[ids.length];
            for(int i=0;i<ids.length;i++){labels[i]=paperLabels[ids[i]];if(ids[i]==previous)selected=i;}
            paperIds[0]=ids;paper[0]=ui.selector(labels,selected,tr(en,"Формат паперу","Paper size"));
            paperHost.removeAllViews();paperHost.addView(paper[0],new LinearLayout.LayoutParams(-1,-2));
        };
        updatePaper.run();
        CalendarToggle art=ui.toggle(tr(en,"Іконографія","Iconography"),"",draft==null||draft.getBoolean("art",true));ui.above(body,art,10);
        CalendarToggle color=ui.toggle(tr(en,"Кольоровий друк","Colour printing"),"",draft==null||draft.getBoolean("color",true));
        color.setTag("print_color_toggle");ui.above(body,color,8);
        Spinner style=ui.selector(a.getResources().getStringArray(R.array.calendar_styles),draft==null?CalendarPreferences.style(a).ordinal():draft.getInt("style"),a.getString(R.string.calendar_style));
        field(ui,body,a.getString(R.string.calendar_style),style);
        Spinner language=ui.selector(new String[]{"Українська","English"},draft==null?(en?1:0):draft.getInt("language"),tr(en,"Мова видання","Edition language"));
        field(ui,body,tr(en,"Мова видання","Edition language"),language);
        TextView artNote=ui.body("",ui.muted);ui.above(body,artNote,6);
        // This is a multi-field editor, not a small confirmation sheet. Use the
        // inset-aware full dialog with one scrolling body and permanent footer.
        CalendarDialog dialog=new CalendarDialog(a,tr(en,"Календар для друку","Printable calendar"),form);
        dialog.actions.setTag("print_actions");
        form.setTag("print_form_scroll");
        java.util.function.Consumer<String> problem=message->{
            error.setText(message);error.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);
            if(!message.isEmpty())form.post(()->form.smoothScrollTo(0,0));
        };
        year.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence x,int start,int count,int after){}
            public void onTextChanged(CharSequence x,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable x){if(error.getVisibility()==View.VISIBLE)problem.accept("");}
        });
        final boolean[] checking={false},closed={false};
        final Future<?>[] preflightTask={null};
        Runnable cancelPreparation=()->{
            closed[0]=true;
            if(preflightTask[0]!=null)preflightTask[0].cancel(true);
        };
        a.calendarPrintCleanups.add(cancelPreparation);
        final TextView[] preflightButtons={null,null};
        java.util.function.Consumer<Boolean> setChecking=busy->{
            checking[0]=busy;
            busyIndicator.setVisibility(busy?View.VISIBLE:View.GONE);
            if(preflightButtons[0]!=null)preflightButtons[0].setText(busy?tr(en,"Створення…","Preparing…"):tr(en,"Створити PDF","Create PDF"));
            for(TextView button:preflightButtons)if(button!=null){
                button.setEnabled(!busy);
                button.setAlpha(busy?.45f:1f);
            }
        };
        TextView createPdf=dialog.action(tr(en,"Створити PDF","Create PDF"),()->{
            if(closed[0]||checking[0])return;
            try{
                CalendarPrintPdf.Options o=options(year,month,mode,selectedPaper(paper[0],paperIds[0]),style,language,art,color);
                Bundle b=new Bundle();b.putInt("year",o.year);b.putInt("month",o.month);b.putInt("mode",o.mode);b.putInt("paper",o.paper);
                b.putInt("style",o.style.ordinal());b.putString("locale",o.locale.toLanguageTag());b.putBoolean("art",o.art);b.putBoolean("color",o.color);
                if(a.calendarPrintForm!=null)b.putBundle("form",a.calendarPrintForm.get());
                // Finish and validate the real PDF in private storage before
                // asking the system to create any destination document.
                // This also preflights the selected lives exactly once.
                setChecking.accept(true);
                problem.accept(o.mode==CalendarPrintPdf.LIVES?
                    tr(en,"Перевіряємо повноту збірки житій…","Checking the complete lives collection…"):
                    tr(en,"Створюємо PDF…","Preparing PDF…"));
                android.content.Context context=a.getApplicationContext();CalendarData data=a.data;
                preflightTask[0]=worker.submit(()->{
                    File draftPdf=null;PrintFileTransaction.Fingerprint fingerprint=null;String failure=null;
                    try{
                        PrintLives lives=o.mode==CalendarPrintPdf.LIVES?PrintLives.load(context,data,o):null;
                        a.runOnUiThread(()->{if(!closed[0]&&checking[0]&&dialog.dialog.isShowing())problem.accept(tr(en,"Створюємо PDF…","Preparing PDF…"));});
                        draftPdf=File.createTempFile("calendar-print-",".pdf",PrintScratch.directory(context.getCacheDir()));
                        Runnable finalizing=()->a.runOnUiThread(()->{
                            if(!closed[0]&&checking[0]&&dialog.dialog.isShowing())
                                problem.accept(tr(en,"Завершуємо PDF…","Finalizing PDF…"));
                        });
                        try(OutputStream out=new BufferedOutputStream(new FileOutputStream(draftPdf))){
                            CalendarPrintPdf.write(context,data,o,out,lives,finalizing);
                        }
                        a.runOnUiThread(()->{if(!closed[0]&&checking[0]&&dialog.dialog.isShowing())problem.accept(tr(en,"Перевіряємо готовий PDF…","Checking the prepared PDF…"));});
                        fingerprint=PrintFileTransaction.inspect(draftPdf);
                        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(draftPdf,ParcelFileDescriptor.MODE_READ_ONLY);
                                PdfRenderer renderer=new PdfRenderer(fd)){
                            if(renderer.getPageCount()<1)throw new IOException("PDF has no pages");
                        }
                        if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
                    }catch(java.util.concurrent.CancellationException|InterruptedIOException cancelled){
                        if(draftPdf!=null)draftPdf.delete();return;
                    }catch(PrintLives.Incomplete e){failure=e.getMessage();}
                    catch(OutOfMemoryError lowMemory){failure=tr(en,"Не вистачає пам’яті для цього видання. Спробуйте створити PDF за місяць.","Not enough memory for this edition. Try creating a monthly PDF.");}
                    catch(Exception e){android.util.Log.e("CalendarPrint","PDF preparation failed",e);
                        failure=tr(en,"Не вдалося створити справний PDF. Перевірте параметри або виберіть менший період.","Could not prepare a valid PDF. Check the options or choose a shorter period.");}
                    if(failure!=null&&draftPdf!=null){draftPdf.delete();draftPdf=null;}
                    final File prepared=draftPdf;final PrintFileTransaction.Fingerprint checked=fingerprint;final String message=failure;
                    a.runOnUiThread(()->{
                        if(closed[0]||!dialog.dialog.isShowing()||a.isChangingConfigurations()||a.isFinishing()||a.isDestroyed()){
                            if(prepared!=null)prepared.delete();return;
                        }
                        setChecking.accept(false);
                        // Never save a PDF prepared for stale form options.
                        try{
                            CalendarPrintPdf.Options current=options(year,month,mode,selectedPaper(paper[0],paperIds[0]),style,language,art,color);
                            if(!sameOptions(o,current)){if(prepared!=null)prepared.delete();problem.accept(tr(en,"Параметри змінено. Повторіть створення PDF.","Options changed. Please create the PDF again."));return;}
                            if(message!=null){problem.accept(message);return;}
                            if(prepared==null||checked==null){problem.accept(tr(en,"Не вдалося створити PDF.","Could not prepare the PDF."));return;}
                            b.putString("preparedPdf",prepared.getName());
                            b.putLong("preparedBytes",checked.bytes);b.putString("preparedSha256",checked.sha256);
                            launchPicker(a,dialog,o,b);
                        }catch(IllegalArgumentException e){if(prepared!=null)prepared.delete();problem.accept(tr(en,"Перевірте параметри PDF.","Check the PDF options."));}
                        catch(android.content.ActivityNotFoundException|SecurityException e){if(prepared!=null)prepared.delete();a.pendingCalendarPrint=null;problem.accept(tr(en,"Немає системного засобу збереження PDF.","No system PDF save provider."));}
                    });
                });
            }catch(IllegalArgumentException e){problem.accept(tr(en,"Введіть рік від 2 до 9998 та перевірте формат паперу.","Enter a year from 2 to 9998 and check the paper size."));}
            catch(android.content.ActivityNotFoundException e){a.pendingCalendarPrint=null;problem.accept(tr(en,"Немає системного засобу збереження PDF.","No system PDF save provider."));}
        });
        TextView previewPdf=dialog.secondaryAction(tr(en,"Перегляд PDF","PDF preview"),()->{
            if(checking[0])return;
            try{problem.accept("");preview(a,options(year,month,mode,selectedPaper(paper[0],paperIds[0]),style,language,art,color),en);}
            catch(IllegalArgumentException e){problem.accept(tr(en,"Введіть рік від 2 до 9998 та перевірте формат паперу.","Enter a year from 2 to 9998 and check the paper size."));}
        });
        preflightButtons[0]=createPdf;preflightButtons[1]=previewPdf;
        ui.buttonSymbol(createPdf,R.drawable.ic_print,createPdf.getCurrentTextColor());
        ui.buttonSymbol(previewPdf,R.drawable.ic_preview,previewPdf.getCurrentTextColor());
        Runnable artStatus=()->{
            boolean lives=mode.getSelectedItemPosition()==CalendarPrintPdf.LIVES;
            boolean visible=mode.getSelectedItemPosition()!=CalendarPrintPdf.FULL&&!lives;
            art.setVisibility(visible?View.VISIBLE:View.GONE);
            artNote.setVisibility(lives?View.VISIBLE:View.GONE);
            artNote.setText(tr(en,"Повний річний PDF може бути великим.","The annual PDF may be large."));
        };
        art.setOnCheckedChangeListener((button,checked)->artStatus.run());
        mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> parent,View v,int position,long id){
                updatePaper.run();
                artStatus.run();
            }
            public void onNothingSelected(android.widget.AdapterView<?> parent){}
        });
        // Activity recreation (rotation/font/theme) keeps the unsubmitted form.
        // Never persist it as an export request or launch the picker on restore.
        java.util.function.Supplier<Bundle> formState=()->{
            Bundle b=new Bundle();
            b.putString("year_text",year.getText().toString());b.putInt("month",month.getSelectedItemPosition());
            b.putInt("mode",mode.getSelectedItemPosition());
            b.putInt("paper",selectedPaper(paper[0],paperIds[0]));
            b.putInt("style",style.getSelectedItemPosition());b.putInt("language",language.getSelectedItemPosition());
            b.putBoolean("art",art.isChecked());b.putBoolean("color",color.isChecked());b.putInt("body_y",form.getScrollY());
            return b;
        };
        a.calendarPrintForm=formState;
        dialog.dialog.setOnDismissListener(d->{
            cancelPreparation.run();a.calendarPrintCleanups.remove(cancelPreparation);
            if(a.calendarPrintForm==formState)a.calendarPrintForm=null;
        });
        artStatus.run();dialog.show();
        if(draft!=null)form.post(()->form.scrollTo(0,draft.getInt("body_y")));
    }
    private static boolean sameOptions(CalendarPrintPdf.Options a,CalendarPrintPdf.Options b){
        return a.year==b.year&&a.month==b.month&&a.mode==b.mode&&a.paper==b.paper&&a.style==b.style&&a.locale.equals(b.locale)&&a.art==b.art&&a.color==b.color;
    }
    private static void launchPicker(MainActivity a,CalendarDialog dialog,CalendarPrintPdf.Options o,Bundle b){
        String period=o.month==0?String.valueOf(o.year):String.format(Locale.ROOT,"%04d-%02d",o.year,o.month);
        String[] types={"liturgical","flip","wall","classic","lives"};
        String[] sizes={"A5","A4","A3","A4-2up","A2","A1"};
        launchPreparedPicker(a,dialog,"Calendar-"+period+"-"+types[o.mode]+"-"+sizes[o.paper]+"-"+
            o.style.name().toLowerCase(Locale.ROOT)+"-"+o.locale.getLanguage()+".pdf",b);
    }
    static void launchPreparedPicker(MainActivity a,CalendarDialog dialog,String filename,Bundle request){
        Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf");
        create.putExtra(Intent.EXTRA_TITLE,filename);
        a.pendingCalendarPrint=request;a.startActivityForResult(create,REQUEST);dialog.dismiss();
    }
    private static void writePdf(android.content.Context ctx,CalendarData data,CalendarPrintPdf.Options o,OutputStream out)throws IOException{
        if(o.mode==CalendarPrintPdf.LIVES)CalendarPrintPdf.write(ctx,data,o,out,PrintLives.load(ctx,data,o));
        else CalendarPrintPdf.write(ctx,data,o,out);
    }
    private static int selectedPaper(Spinner view,int[] ids){
        int index=view.getSelectedItemPosition();
        return ids[index>=0&&index<ids.length?index:0];
    }
    private static CalendarPrintPdf.Options options(EditText year,Spinner month,Spinner mode,int paper,Spinner style,Spinner language,CalendarToggle art,CalendarToggle color){
        return new CalendarPrintPdf.Options(Integer.parseInt(year.getText().toString()),month.getSelectedItemPosition(),mode.getSelectedItemPosition(),paper,CalendarStyle.of(style.getSelectedItemPosition()),language.getSelectedItemPosition()==1?Locale.ENGLISH:Locale.forLanguageTag("uk-UA"),art.isChecked(),color.isChecked());
    }
    /** Render the actual exported PDF, not an approximation of the layout. */
    private static void preview(MainActivity a,CalendarPrintPdf.Options o,boolean en){
        android.content.Context ctx=a.getApplicationContext();CalendarData data=a.data;
        previewDocument(a,en,out->writePdf(ctx,data,o,out));
    }
    static void previewDocument(MainActivity a,boolean en,PdfSource source){
        CalendarUi ui=a.ui;
        android.content.Context ctx=a.getApplicationContext();
        LinearLayout body=ui.page();
        TextView status=ui.body(tr(en,"Створення попереднього перегляду…","Preparing preview…"),ui.muted);
        status.setTag("pdf_preview_status");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status);
        ImageView picture=new ImageView(a);picture.setAdjustViewBounds(true);picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        picture.setTag("pdf_preview_page");
        picture.setContentDescription(tr(en,"Сторінка PDF","PDF page"));
        body.addView(picture,new LinearLayout.LayoutParams(-1,-2));
        CalendarDialog dlg=new CalendarDialog(a,tr(en,"Попередній перегляд PDF","PDF preview"),ui.scroll(body));
        android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
        final File[] pdf={null};final int[] current={0},count={0};final boolean[] busy={true},closed={false};
        final Future<?>[] task={null};final Bitmap[] visibleBitmap={null};
        java.util.function.Consumer<Bitmap> setPicture=b->{
            Bitmap old=visibleBitmap[0];visibleBitmap[0]=b;
            picture.setImageBitmap(b);
            if(old!=null&&old!=b&&!old.isRecycled())old.recycle();
        };
        final TextView[] previous={null},next={null};
        Runnable buttons=()->{if(previous[0]!=null){previous[0].setEnabled(!busy[0]&&current[0]>0);previous[0].setAlpha(previous[0].isEnabled()?1f:.4f);}
            if(next[0]!=null){next[0].setEnabled(!busy[0]&&current[0]+1<count[0]);next[0].setAlpha(next[0].isEnabled()?1f:.4f);}
            status.setEnabled(!busy[0]&&count[0]>1);};
        java.util.function.IntConsumer render=index->{
            if(closed[0]||busy[0]||pdf[0]==null||index<0||index>=count[0])return;
            busy[0]=true;buttons.run();File f=pdf[0];
            task[0]=previewWorker.submit(()->{
                Bitmap b=null;try{b=renderPreview(f,index);}catch(Exception e){android.util.Log.e("CalendarPrint","Preview page failed",e);}
                final Bitmap rendered=b;
                main.post(()->{if(closed[0]){if(rendered!=null)rendered.recycle();return;}
                    busy[0]=false;if(rendered==null)status.setText(tr(en,"Не вдалося відобразити сторінку.","Page preview failed."));
                    else{current[0]=index;setPicture.accept(rendered);status.setText(a.getString(R.string.pdf_preview_position,index+1,count[0])+(count[0]>1?tr(en," · перейти"," · go to page"):""));}buttons.run();});
            });
        };
        // Tap the page counter to jump directly to any page of a long book.
        status.setOnClickListener(v->{
            if(busy[0]||closed[0]||count[0]<2)return;
            LinearLayout jumpBody=ui.page();
            EditText field=ui.field();
            field.setInputType(InputType.TYPE_CLASS_NUMBER);
            field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            field.setText(String.valueOf(current[0]+1));field.setSelectAllOnFocus(true);
            field.setContentDescription(tr(en,"Номер сторінки","Page number"));
            jumpBody.addView(ui.body(tr(en,"Від 1 до ","From 1 to ")+count[0],ui.muted));
            jumpBody.addView(field,new LinearLayout.LayoutParams(-1,-2));
            CalendarDialog jump=new CalendarDialog(a,tr(en,"Перейти до сторінки","Go to page"),ui.scroll(jumpBody),true);
            Runnable go=()->{
                int n;try{n=Integer.parseInt(field.getText().toString().trim());}catch(NumberFormatException e){n=0;}
                if(n<1||n>count[0]){field.setError(tr(en,"Введіть дійсний номер сторінки","Enter a valid page number"));return;}
                jump.dismiss();if(n!=current[0]+1)render.accept(n-1);
            };
            jump.action(tr(en,"Перейти","Go"),go);
            field.setOnEditorActionListener((input,action,event)->{
                if(action==android.view.inputmethod.EditorInfo.IME_ACTION_GO){go.run();return true;}return false;
            });
            jump.show();
        });
        next[0]=dlg.action(tr(en,"Наступна сторінка","Next page"),()->render.accept(current[0]+1));
        previous[0]=dlg.secondaryAction(tr(en,"Попередня сторінка","Previous page"),()->render.accept(current[0]-1));
        ui.buttonSymbol(previous[0],R.drawable.ic_left,previous[0].getCurrentTextColor());
        ui.buttonSymbol(next[0],R.drawable.ic_right,next[0].getCurrentTextColor());
        buttons.run();
        Runnable cancelPreview=()->{
            if(closed[0])return;
            closed[0]=true;setPicture.accept(null);if(task[0]!=null)task[0].cancel(true);
            File f=pdf[0];pdf[0]=null;if(f!=null)previewWorker.execute(()->f.delete());
        };
        a.calendarPrintCleanups.add(cancelPreview);
        dlg.dialog.setOnDismissListener(d->{cancelPreview.run();a.calendarPrintCleanups.remove(cancelPreview);});
        dlg.show();
        task[0]=previewWorker.submit(()->{
            File f=null;Bitmap b=null;int pages=0;String failure=null;
            try{
                f=File.createTempFile("calendar-preview-",".pdf",PrintScratch.directory(ctx.getCacheDir()));
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(f))){source.write(out);}
                try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd)){pages=renderer.getPageCount();}
                b=renderPreview(f,0);
            }catch(java.util.concurrent.CancellationException ignored){}catch(PrintLives.Incomplete e){failure=e.getMessage();}
            catch(PrayerPrintModel.Unavailable unavailable){failure=tr(en,"Обране молитовне видання недоступне для друку.","The selected prayer edition is unavailable for printing.");}
            catch(OutOfMemoryError lowMemory){failure=tr(en,"Не вистачає пам’яті для перегляду.","Not enough memory for preview.");}
            catch(Exception e){android.util.Log.e("CalendarPrint","Preview failed",e);}
            final File result=f;final Bitmap first=b;final int total=pages;final String message=failure;
            main.post(()->{
                if(closed[0]||a.isFinishing()||a.isDestroyed()){if(first!=null)first.recycle();if(result!=null)result.delete();return;}
                busy[0]=false;
                if(first==null||total==0){if(result!=null)result.delete();status.setText(message!=null?message:tr(en,"Не вдалося створити перегляд. Перевірте формат або виберіть більший аркуш.","Preview failed. Check the format or choose a larger sheet."));}
                else{pdf[0]=result;count[0]=total;setPicture.accept(first);status.setText(a.getString(R.string.pdf_preview_position,1,total)+(total>1?tr(en," · перейти"," · go to page"):""));}
                buttons.run();
            });
        });
    }
    private static Bitmap renderPreview(File f,int index)throws IOException{
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd);PdfRenderer.Page page=renderer.openPage(index)){
            float scale=Math.min(1.5f,1800f/Math.max(page.getWidth(),page.getHeight()));
            Bitmap b=Bitmap.createBitmap(Math.max(1,Math.round(page.getWidth()*scale)),Math.max(1,Math.round(page.getHeight()*scale)),Bitmap.Config.ARGB_8888);
            b.eraseColor(android.graphics.Color.WHITE);
            try{page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);return b;}catch(RuntimeException e){b.recycle();throw e;}
        }
    }
    private static void field(CalendarUi ui,LinearLayout body,String name,View view){
        TextView label=ui.metadata(name,ui.muted);
        if(view.getId()==View.NO_ID)view.setId(View.generateViewId());
        label.setLabelFor(view.getId());ui.above(body,label,10);ui.above(body,view,4);
    }
    static boolean documentDestination(Uri uri) {
        // ACTION_CREATE_DOCUMENT returns a provider URI, not a filesystem path or a URL.
        return uri!=null && "content".equals(uri.getScheme())
                && !android.text.TextUtils.isEmpty(uri.getAuthority())
                && !android.text.TextUtils.isEmpty(uri.getPath());
    }
    private static void restoreAfterPicker(MainActivity a,Bundle request){
        Bundle draft=request.getBundle("form");
        if(draft!=null&&!a.isFinishing()&&!a.isDestroyed())a.getWindow().getDecorView().post(()->{
            if(a.pendingCalendarPrint==null&&!a.isFinishing()&&!a.isDestroyed()){
                if(draft.getBoolean("prayerbook"))PrayerPrint.show(a,draft);
                else if(draft.getBoolean("bulletin"))ParishBulletin.show(a,draft);
                else show(a,a.monthAnchor,draft);
            }
        });
    }
    private static File preparedFile(android.content.Context ctx,Bundle b){
        try{return PrintScratch.prepared(ctx.getCacheDir(),b.getString("preparedPdf"));}
        catch(IOException missing){return null;}
    }
    private static void discard(File file){if(file!=null)file.delete();}
    /** A genuinely finishing activity abandons its outstanding picker request.
     * Configuration recreation retains the pending Bundle and prepared bytes. */
    static void abandonPending(MainActivity a){
        Bundle pending=a.pendingCalendarPrint;a.pendingCalendarPrint=null;
        if(pending!=null)discard(preparedFile(a.getApplicationContext(),pending));
    }
    private static boolean deleteCreatedDocument(android.content.Context ctx,Uri uri){
        // ACTION_CREATE_DOCUMENT creates a new document rather than an
        // existing file chosen for editing. Clean up only the exact returned
        // document; do not traverse the provider or delete other files.
        try{return android.provider.DocumentsContract.isDocumentUri(ctx,uri)&&
            android.provider.DocumentsContract.deleteDocument(ctx.getContentResolver(),uri);}
        catch(Exception denied){return false;}
    }
    static void result(MainActivity a,int resultCode,Intent intent){
        Bundle b=a.pendingCalendarPrint;a.pendingCalendarPrint=null;
        if(b==null)return;
        android.content.Context ctx=a.getApplicationContext();
        File prepared=preparedFile(ctx,b);
        if(resultCode!=Activity.RESULT_OK||intent==null||intent.getData()==null){
            discard(prepared);
            // No destination was created; preserve every form choice.
            restoreAfterPicker(a,b);return;
        }
        Uri uri=intent.getData();
        if(!documentDestination(uri)){
            discard(prepared);
            Toast.makeText(a,tr(CalendarPreferences.language(a).getLanguage().equals("en"),
                    "Не вдалося зберегти PDF. Виберіть іншу папку.","Could not save PDF. Choose another folder."),
                    Toast.LENGTH_LONG).show();
            restoreAfterPicker(a,b);return;
        }
        boolean en="en".equals(Locale.forLanguageTag(b.getString("locale","uk")).getLanguage());
        PrintFileTransaction.Fingerprint expected=new PrintFileTransaction.Fingerprint(b.getLong("preparedBytes",-1),b.getString("preparedSha256",""));
        saving=true;
        Toast.makeText(ctx,tr(en,"Збереження PDF…","Saving PDF…"),Toast.LENGTH_LONG).show();
        worker.execute(()->{
            boolean ok=false,removed=false;
            try{
                if(prepared==null)throw new IOException("Prepared PDF unavailable");
                PrintFileTransaction.require(prepared,expected);
                try(OutputStream out=ctx.getContentResolver().openOutputStream(uri,"wt")){
                    PrintFileTransaction.copy(prepared,expected,out);
                }
                // Re-open after the provider has committed/closed the writer.
                // No success or external viewer until the saved bytes match.
                try(InputStream saved=ctx.getContentResolver().openInputStream(uri)){
                    PrintFileTransaction.verify(saved,expected);
                }
                ok=true;
            }catch(Exception e){
                android.util.Log.e("CalendarPrint","PDF save failed",e);
                removed=deleteCreatedDocument(ctx,uri);
            }finally{discard(prepared);}
            final boolean saved=ok,cleaned=removed;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
                saving=false;
                String message=saved?tr(en,"PDF збережено","PDF saved"):
                    cleaned?tr(en,"Не вдалося зберегти PDF. Спробуйте іншу папку.","Could not save the PDF. Try another folder."):
                    tr(en,"Не вдалося перевірити збережений PDF. Якщо залишився неповний файл, вилучіть його та спробуйте іншу папку.","Could not verify the saved PDF. If an incomplete file remains, remove it and try another folder.");
                Toast.makeText(ctx,message,Toast.LENGTH_LONG).show();
                if(saved&&!a.isFinishing()&&!a.isDestroyed()){
                    Intent open=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try{a.startActivity(open);}catch(android.content.ActivityNotFoundException|SecurityException ignored){}
                }else if(!saved)restoreAfterPicker(a,b);
            });
        });
    }

}
