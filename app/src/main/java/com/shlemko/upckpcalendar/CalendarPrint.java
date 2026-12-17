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
    static void show(MainActivity a,int anchor){
        CalendarUi ui=a.ui;
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        int[] date=CalendarMath.fromJulianDayGregorian(anchor);
        LinearLayout body=ui.page();
        EditText year=ui.field();year.setInputType(InputType.TYPE_CLASS_NUMBER);year.setTypeface(ui.controlFont());
        year.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        year.setText(String.valueOf(date[0]));year.setSelectAllOnFocus(true);year.setContentDescription(tr(en,"Рік","Year"));
        field(ui,body,tr(en,"Рік","Year"),year);
        String[] months=new String[13];months[0]=tr(en,"Увесь рік","Entire year");
        for(int i=1;i<=12;i++)months[i]=en?new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[i-1]:ChurchDate.MONTH_NAMES[i-1];
        Spinner month=ui.selector(months,0,tr(en,"Період","Period"));field(ui,body,tr(en,"Період","Period"),month);
        String[] modes=en?new String[]{"Full liturgical book","Illustrated flip calendar","Year / month wall calendar","Traditional wall calendar with daily commemorations"}:
            new String[]{"Повний богослужбовий календар","Ілюстрований перекидний календар","Настінний календар (рік / місяць)","Класичний настінний місяцеслов"};
        Spinner mode=ui.selector(modes,0,tr(en,"Тип видання","Edition"));field(ui,body,tr(en,"Тип видання","Edition"),mode);
        String[] paperLabels={"A5","A4","A3",tr(en,"A4 · два A5 на аркуші","A4 · two A5 per sheet"),"A2","A1"};
        LinearLayout paperHost=ui.column();
        final Spinner[] paper={null};final int[][] paperIds={null};
        field(ui,body,tr(en,"Формат паперу","Paper size"),paperHost);
        Runnable updatePaper=()->{
            int edition=mode.getSelectedItemPosition();
            int oldIndex=paper[0]==null?-1:paper[0].getSelectedItemPosition();
            int previous=oldIndex<0?CalendarPrintPdf.A5:paperIds[0][oldIndex];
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
        Switch art=new Switch(a);ui.styleSwitch(art);art.setText(tr(en,"Іконографія","Iconography"));art.setChecked(true);ui.above(body,art,10);
        Switch color=new Switch(a);ui.styleSwitch(color);color.setText(tr(en,"Кольоровий друк","Colour printing"));color.setChecked(true);ui.above(body,color,8);
        Spinner style=ui.selector(a.getResources().getStringArray(R.array.calendar_styles),CalendarPreferences.style(a).ordinal(),a.getString(R.string.calendar_style));
        field(ui,body,a.getString(R.string.calendar_style),style);
        Spinner language=ui.selector(new String[]{"Українська","English"},en?1:0,tr(en,"Мова видання","Edition language"));
        field(ui,body,tr(en,"Мова видання","Edition language"),language);
        TextView artNote=ui.body("",ui.muted);ui.above(body,artNote,6);
        TextView error=ui.body("",ui.accent);ui.above(body,error,8);
        CalendarDialog dialog=new CalendarDialog(a,tr(en,"Календар для друку","Printable calendar"),ui.scroll(body),true);
        dialog.action(tr(en,"Створити PDF","Create PDF"),()->{
            try{
                CalendarPrintPdf.Options o=options(year,month,mode,paperIds[0][paper[0].getSelectedItemPosition()],style,language,art,color);
                Bundle b=new Bundle();b.putInt("year",o.year);b.putInt("month",o.month);b.putInt("mode",o.mode);b.putInt("paper",o.paper);
                b.putInt("style",o.style.ordinal());b.putString("locale",o.locale.toLanguageTag());b.putBoolean("art",o.art);b.putBoolean("color",o.color);
                Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf");
                String period=o.month==0?String.valueOf(o.year):String.format(Locale.ROOT,"%04d-%02d",o.year,o.month);
                String[] types={"liturgical","flip","wall","classic"};
                String[] sizes={"A5","A4","A3","A4-2up","A2","A1"};
                create.putExtra(Intent.EXTRA_TITLE,"Calendar-"+period+"-"+types[o.mode]+"-"+sizes[o.paper]+"-"+o.style.name().toLowerCase(Locale.ROOT)+"-"+o.locale.getLanguage()+".pdf");
                a.pendingCalendarPrint=b;a.startActivityForResult(create,REQUEST);dialog.dismiss();
            }catch(IllegalArgumentException e){error.setText(tr(en,"Перевірте рік (2–9998) і формат. Місяцеслов: A2 або A1. Настінний: A3 або більший.","Check year (2–9998) and paper size. Traditional calendar: A2 or A1. Wall calendar: A3 or larger."));}
            catch(android.content.ActivityNotFoundException e){a.pendingCalendarPrint=null;error.setText(tr(en,"Немає системного засобу збереження PDF.","No system PDF save provider."));}
        });
        dialog.secondaryAction(tr(en,"Попередній перегляд","Preview"),()->{
            try{error.setText("");preview(a,options(year,month,mode,paperIds[0][paper[0].getSelectedItemPosition()],style,language,art,color),en);}
            catch(IllegalArgumentException e){error.setText(tr(en,"Перевірте рік і формат паперу.","Check the year and paper size."));}
        });
        Runnable artStatus=()->{
            boolean visible=mode.getSelectedItemPosition()!=CalendarPrintPdf.FULL;
            art.setVisibility(visible?View.VISIBLE:View.GONE);
            artNote.setVisibility(visible&&art.isChecked()?View.VISIBLE:View.GONE);
            artNote.setText(tr(en,"Використовуються лише окремі друковані ілюстрації. За їх відсутності видання буде без відповідного зображення.","Only dedicated print artwork is used. Missing illustrations are omitted."));
        };
        art.setOnCheckedChangeListener((button,checked)->artStatus.run());
        mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> parent,View v,int position,long id){
                updatePaper.run();
                artStatus.run();
            }
            public void onNothingSelected(android.widget.AdapterView<?> parent){}
        });
        artStatus.run();dialog.show();
    }
    private static CalendarPrintPdf.Options options(EditText year,Spinner month,Spinner mode,int paper,Spinner style,Spinner language,Switch art,Switch color){
        return new CalendarPrintPdf.Options(Integer.parseInt(year.getText().toString()),month.getSelectedItemPosition(),mode.getSelectedItemPosition(),paper,CalendarStyle.of(style.getSelectedItemPosition()),language.getSelectedItemPosition()==1?Locale.ENGLISH:Locale.forLanguageTag("uk-UA"),art.isChecked(),color.isChecked());
    }
    /** Render the actual exported PDF, not an approximation of the layout. */
    private static void preview(MainActivity a,CalendarPrintPdf.Options o,boolean en){
        CalendarUi ui=a.ui;
        android.content.Context ctx=a.getApplicationContext();CalendarData data=a.data;
        LinearLayout body=ui.page();
        TextView status=ui.body(tr(en,"Створення попереднього перегляду…","Preparing preview…"),ui.muted);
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
            if(next[0]!=null){next[0].setEnabled(!busy[0]&&current[0]+1<count[0]);next[0].setAlpha(next[0].isEnabled()?1f:.4f);}};
        java.util.function.IntConsumer render=index->{
            if(closed[0]||busy[0]||pdf[0]==null||index<0||index>=count[0])return;
            busy[0]=true;buttons.run();File f=pdf[0];
            task[0]=previewWorker.submit(()->{
                Bitmap b=null;try{b=renderPreview(f,index);}catch(Exception e){android.util.Log.e("CalendarPrint","Preview page failed",e);}
                final Bitmap rendered=b;
                main.post(()->{if(closed[0]){if(rendered!=null)rendered.recycle();return;}
                    busy[0]=false;if(rendered==null)status.setText(tr(en,"Не вдалося відобразити сторінку.","Page preview failed."));
                    else{current[0]=index;setPicture.accept(rendered);status.setText((index+1)+" / "+count[0]);}buttons.run();});
            });
        };
        previous[0]=dlg.action(tr(en,"Попередня сторінка","Previous page"),()->render.accept(current[0]-1));
        next[0]=dlg.action(tr(en,"Наступна сторінка","Next page"),()->render.accept(current[0]+1));
        buttons.run();
        dlg.dialog.setOnDismissListener(d->{closed[0]=true;setPicture.accept(null);if(task[0]!=null)task[0].cancel(true);File f=pdf[0];pdf[0]=null;if(f!=null)previewWorker.execute(()->f.delete());});
        dlg.show();
        task[0]=previewWorker.submit(()->{
            File f=null;Bitmap b=null;int pages=0;
            try{
                f=File.createTempFile("calendar-preview-",".pdf",ctx.getCacheDir());
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(f))){CalendarPrintPdf.write(ctx,data,o,out);}
                try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd)){pages=renderer.getPageCount();}
                b=renderPreview(f,0);
            }catch(java.util.concurrent.CancellationException ignored){}catch(Exception e){android.util.Log.e("CalendarPrint","Preview failed",e);}
            final File result=f;final Bitmap first=b;final int total=pages;
            main.post(()->{
                if(closed[0]||a.isFinishing()||a.isDestroyed()){if(first!=null)first.recycle();if(result!=null)result.delete();return;}
                busy[0]=false;
                if(first==null||total==0){if(result!=null)result.delete();status.setText(tr(en,"Не вдалося створити перегляд. Перевірте формат або виберіть більший аркуш.","Preview failed. Check the format or choose a larger sheet."));}
                else{pdf[0]=result;count[0]=total;setPicture.accept(first);status.setText("1 / "+total);}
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
    private static void field(CalendarUi ui,LinearLayout body,String name,View view){ui.above(body,ui.metadata(name,ui.muted),10);ui.above(body,view,4);}
    static boolean documentDestination(Uri uri) {
        // ACTION_CREATE_DOCUMENT returns a provider URI, not a filesystem path or a URL.
        return uri!=null && "content".equals(uri.getScheme())
                && !android.text.TextUtils.isEmpty(uri.getAuthority())
                && !android.text.TextUtils.isEmpty(uri.getPath());
    }
    static void result(MainActivity a,int resultCode,Intent intent){
        Bundle b=a.pendingCalendarPrint;a.pendingCalendarPrint=null;
        if(resultCode!=Activity.RESULT_OK||intent==null||intent.getData()==null||b==null)return;
        Uri uri=intent.getData();
        if(!documentDestination(uri)){
            Toast.makeText(a,tr(CalendarPreferences.language(a).getLanguage().equals("en"),
                    "Не вдалося зберегти PDF. Виберіть іншу папку.","Could not save PDF. Choose another folder."),
                    Toast.LENGTH_LONG).show();
            return;
        }
        CalendarPrintPdf.Options o;
        try{o=new CalendarPrintPdf.Options(b.getInt("year"),b.getInt("month"),b.getInt("mode"),b.getInt("paper"),CalendarStyle.of(b.getInt("style")),Locale.forLanguageTag(b.getString("locale","uk")),b.getBoolean("art"),b.getBoolean("color"));}
        catch(IllegalArgumentException e){Toast.makeText(a,tr(CalendarPreferences.language(a).getLanguage().equals("en"),"Недійсні параметри PDF. Повторіть вибір.","Invalid PDF options. Please select again."),Toast.LENGTH_LONG).show();return;}
        boolean en=o.en();
        android.content.Context ctx=a.getApplicationContext();CalendarData data=a.data;
        Toast.makeText(ctx,tr(en,"Створення PDF…","Creating PDF…"),Toast.LENGTH_SHORT).show();
        worker.execute(()->{
            File tmp=null;boolean ok=false;
            try{
                tmp=File.createTempFile("calendar-print-",".pdf",ctx.getCacheDir());
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){CalendarPrintPdf.write(ctx,data,o,out);}
                try(InputStream in=new BufferedInputStream(new FileInputStream(tmp));OutputStream out=ctx.getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException("No output stream");
                    byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                }
                ok=true;
            }catch(Exception e){android.util.Log.e("CalendarPrint","PDF export failed",e);}
            finally{if(tmp!=null)tmp.delete();}
            final boolean saved=ok;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
                Toast.makeText(ctx,saved?tr(en,"PDF збережено","PDF saved"):tr(en,"Не вдалося створити PDF","PDF export failed"),Toast.LENGTH_LONG).show();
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
