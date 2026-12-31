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
    private static String tr(boolean en,String uk,String english){return en?english:uk;}
    static void show(MainActivity a,int anchor){show(a,anchor,null);}

    static void show(MainActivity a,int anchor,Bundle draft){
        if(a.calendarPrintForm!=null)return;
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
        final boolean[] checking={false};
        final Future<?>[] preflightTask={null};
        final TextView[] preflightButtons={null,null};
        java.util.function.Consumer<Boolean> setChecking=busy->{
            checking[0]=busy;
            for(TextView button:preflightButtons)if(button!=null){
                button.setEnabled(!busy);
                button.setAlpha(busy?.45f:1f);
            }
        };
        TextView createPdf=dialog.action(tr(en,"Створити PDF","Create PDF"),()->{
            if(checking[0])return;
            try{
                CalendarPrintPdf.Options o=options(year,month,mode,selectedPaper(paper[0],paperIds[0]),style,language,art,color);
                Bundle b=new Bundle();b.putInt("year",o.year);b.putInt("month",o.month);b.putInt("mode",o.mode);b.putInt("paper",o.paper);
                b.putInt("style",o.style.ordinal());b.putString("locale",o.locale.toLanguageTag());b.putBoolean("art",o.art);b.putBoolean("color",o.color);
                if(a.calendarPrintForm!=null)b.putBundle("form",a.calendarPrintForm.get());
                // Do not create an empty destination document when the offline
                // source collection is incomplete. Validate the exact period,
                // style and language off the UI thread, before the picker.
                if(o.mode==CalendarPrintPdf.LIVES){
                    setChecking.accept(true);
                    problem.accept(tr(en,"Перевіряємо повноту збірки житій…","Checking the complete lives collection…"));
                    android.content.Context context=a.getApplicationContext();CalendarData data=a.data;
                    preflightTask[0]=worker.submit(()->{
                        String failure=null;
                        try{PrintLives.load(context,data,o);}
                        catch(java.util.concurrent.CancellationException cancelled){return;}
                        catch(PrintLives.Incomplete e){failure=e.getMessage();}
                        catch(Exception e){android.util.Log.e("CalendarPrint","Lives preflight failed",e);
                            failure=tr(en,"Не вдалося перевірити офлайн-збірку житій.","Could not verify the offline lives collection.");}
                        final String message=failure;
                        a.runOnUiThread(()->{
                            setChecking.accept(false);
                            if(!dialog.dialog.isShowing()||a.isFinishing()||a.isDestroyed())return;
                            // Do not send stale options to the picker if the
                            // user changed any setting while preflight ran.
                            try{
                                CalendarPrintPdf.Options current=options(year,month,mode,selectedPaper(paper[0],paperIds[0]),style,language,art,color);
                                if(!sameOptions(o,current)){problem.accept(tr(en,"Параметри змінено. Повторіть створення PDF.","Options changed. Please create the PDF again."));return;}
                                if(message!=null){problem.accept(message);return;}
                                launchPicker(a,dialog,o,b);
                            }catch(IllegalArgumentException e){problem.accept(tr(en,"Перевірте параметри PDF.","Check the PDF options."));}
                            catch(android.content.ActivityNotFoundException e){a.pendingCalendarPrint=null;problem.accept(tr(en,"Немає системного засобу збереження PDF.","No system PDF save provider."));}
                        });
                    });
                }else launchPicker(a,dialog,o,b);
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
            artNote.setVisibility(lives||visible&&art.isChecked()?View.VISIBLE:View.GONE);
            artNote.setText(lives?tr(en,
                "Використовуються повні житія зі встановленої офлайн-збірки. За браком потрібних текстів видання не створюється. Повний річний PDF може бути великим.",
                "Full lives are taken from the installed offline collection. If any required text is missing, the edition will not be created. The annual PDF may be large."):
                tr(en,"Використовуються лише окремі друковані ілюстрації. За їх відсутності видання буде без відповідного зображення.","Only dedicated print artwork is used. Missing illustrations are omitted."));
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
        dialog.dialog.setOnDismissListener(d->{if(preflightTask[0]!=null)preflightTask[0].cancel(true);if(a.calendarPrintForm==formState)a.calendarPrintForm=null;});
        artStatus.run();dialog.show();
        if(draft!=null)form.post(()->form.scrollTo(0,draft.getInt("body_y")));
    }
    private static boolean sameOptions(CalendarPrintPdf.Options a,CalendarPrintPdf.Options b){
        return a.year==b.year&&a.month==b.month&&a.mode==b.mode&&a.paper==b.paper&&a.style==b.style&&a.locale.equals(b.locale)&&a.art==b.art&&a.color==b.color;
    }
    private static void launchPicker(MainActivity a,CalendarDialog dialog,CalendarPrintPdf.Options o,Bundle b){
        Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf");
        String period=o.month==0?String.valueOf(o.year):String.format(Locale.ROOT,"%04d-%02d",o.year,o.month);
        String[] types={"liturgical","flip","wall","classic","lives"};
        String[] sizes={"A5","A4","A3","A4-2up","A2","A1"};
        create.putExtra(Intent.EXTRA_TITLE,"Calendar-"+period+"-"+types[o.mode]+"-"+sizes[o.paper]+"-"+o.style.name().toLowerCase(Locale.ROOT)+"-"+o.locale.getLanguage()+".pdf");
        a.pendingCalendarPrint=b;a.startActivityForResult(create,REQUEST);dialog.dismiss();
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
        CalendarUi ui=a.ui;
        android.content.Context ctx=a.getApplicationContext();CalendarData data=a.data;
        LinearLayout body=ui.page();
        TextView status=ui.body(tr(en,"Створення попереднього перегляду…","Preparing preview…"),ui.muted);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status);
        ImageView picture=new ImageView(a);picture.setAdjustViewBounds(true);picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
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
        dlg.dialog.setOnDismissListener(d->{closed[0]=true;setPicture.accept(null);if(task[0]!=null)task[0].cancel(true);File f=pdf[0];pdf[0]=null;if(f!=null)previewWorker.execute(()->f.delete());});
        dlg.show();
        task[0]=previewWorker.submit(()->{
            File f=null;Bitmap b=null;int pages=0;String failure=null;
            try{
                f=File.createTempFile("calendar-preview-",".pdf",PrintScratch.directory(ctx.getCacheDir()));
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(f))){writePdf(ctx,data,o,out);}
                try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd)){pages=renderer.getPageCount();}
                b=renderPreview(f,0);
            }catch(java.util.concurrent.CancellationException ignored){}catch(PrintLives.Incomplete e){failure=e.getMessage();}catch(Exception e){android.util.Log.e("CalendarPrint","Preview failed",e);}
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
            if(a.pendingCalendarPrint==null&&!a.isFinishing()&&!a.isDestroyed())show(a,a.monthAnchor,draft);
        });
    }
    static void result(MainActivity a,int resultCode,Intent intent){
        Bundle b=a.pendingCalendarPrint;a.pendingCalendarPrint=null;
        if(b==null)return;
        if(resultCode!=Activity.RESULT_OK||intent==null||intent.getData()==null){
            // Cancelling the system destination picker is not cancelling the
            // form. No document is created, and all unsubmitted choices return.
            restoreAfterPicker(a,b);
            return;
        }
        Uri uri=intent.getData();
        if(!documentDestination(uri)){
            Toast.makeText(a,tr(CalendarPreferences.language(a).getLanguage().equals("en"),
                    "Не вдалося зберегти PDF. Виберіть іншу папку.","Could not save PDF. Choose another folder."),
                    Toast.LENGTH_LONG).show();
            restoreAfterPicker(a,b);
            return;
        }
        CalendarPrintPdf.Options o;
        try{o=new CalendarPrintPdf.Options(b.getInt("year"),b.getInt("month"),b.getInt("mode"),b.getInt("paper"),CalendarStyle.of(b.getInt("style")),Locale.forLanguageTag(b.getString("locale","uk")),b.getBoolean("art"),b.getBoolean("color"));}
        catch(IllegalArgumentException e){Toast.makeText(a,tr(CalendarPreferences.language(a).getLanguage().equals("en"),"Недійсні параметри PDF. Повторіть вибір.","Invalid PDF options. Please select again."),Toast.LENGTH_LONG).show();return;}
        boolean en=o.en();
        android.content.Context ctx=a.getApplicationContext();CalendarData data=a.data;
        Toast.makeText(ctx,tr(en,"Створення PDF…","Creating PDF…"),Toast.LENGTH_SHORT).show();
        worker.execute(()->{
            File tmp=null;boolean ok=false;String failure=null;
            try{
                tmp=File.createTempFile("calendar-print-",".pdf",PrintScratch.directory(ctx.getCacheDir()));
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){writePdf(ctx,data,o,out);}
                try(InputStream in=new BufferedInputStream(new FileInputStream(tmp));OutputStream out=ctx.getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException("No output stream");
                    byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                }
                ok=true;
            }catch(PrintLives.Incomplete e){failure=e.getMessage();}
            catch(Exception e){android.util.Log.e("CalendarPrint","PDF export failed",e);}
            finally{if(tmp!=null)tmp.delete();}
            final boolean saved=ok;final String message=failure;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
                Toast.makeText(ctx,saved?tr(en,"PDF збережено","PDF saved"):message!=null?message:tr(en,"Не вдалося створити PDF","PDF export failed"),Toast.LENGTH_LONG).show();
                if(saved&&!a.isFinishing()&&!a.isDestroyed()){
                    Intent open=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    // A missing viewer or a provider withdrawing its read grant
                    // cannot invalidate the file we have already saved.
                    try{a.startActivity(open);}catch(android.content.ActivityNotFoundException|SecurityException ignored){}
                }
            });
        });
    }
}
