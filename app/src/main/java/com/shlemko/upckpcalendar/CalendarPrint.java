package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static com.shlemko.upckpcalendar.CalendarUi.*;

/** Configure and save an offline PDF using Android's document picker. */
final class CalendarPrint {
    static final int REQUEST=7412;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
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
        Spinner paper=ui.selector(new String[]{"A5","A4","A3",tr(en,"A4 · два A5 на аркуші","A4 · two A5 per sheet"),"A2","A1"},0,tr(en,"Формат паперу","Paper size"));
        field(ui,body,tr(en,"Формат паперу","Paper size"),paper);
        Switch art=new Switch(a);ui.styleSwitch(art);art.setText(tr(en,"Ілюстрації для друку (за наявності)","Print illustrations (when available)"));art.setChecked(true);ui.above(body,art,10);
        Switch color=new Switch(a);ui.styleSwitch(color);color.setText(tr(en,"Кольоровий друк","Colour printing"));color.setChecked(true);ui.above(body,color,8);
        Spinner style=ui.selector(a.getResources().getStringArray(R.array.calendar_styles),CalendarPreferences.style(a).ordinal(),a.getString(R.string.calendar_style));
        field(ui,body,a.getString(R.string.calendar_style),style);
        Spinner language=ui.selector(new String[]{"Українська","English"},en?1:0,tr(en,"Мова видання","Edition language"));
        field(ui,body,tr(en,"Мова видання","Edition language"),language);
        ui.above(body,ui.body(tr(en,"PDF для друку. Повне видання містить пам’яті, читання та уставні примітки. Два A5 на A4 — лише для перекидного видання; односторонній друк, масштаб 100%.","PDF for printing. Full edition includes commemorations, readings and rubrics. Two A5 on A4 is for the flip edition only; single-sided, actual size."),ui.ink),10);
        TextView error=ui.body("",ui.accent);ui.above(body,error,8);
        CalendarDialog dialog=new CalendarDialog(a,tr(en,"Календар для друку","Printable calendar"),ui.scroll(body),true);
        dialog.action(tr(en,"Створити PDF","Create PDF"),()->{
            try{
                int y=Integer.parseInt(year.getText().toString());
                CalendarPrintPdf.Options o=new CalendarPrintPdf.Options(y,month.getSelectedItemPosition(),mode.getSelectedItemPosition(),paper.getSelectedItemPosition(),CalendarStyle.of(style.getSelectedItemPosition()),language.getSelectedItemPosition()==1?Locale.ENGLISH:Locale.forLanguageTag("uk-UA"),art.isChecked(),color.isChecked());
                Bundle b=new Bundle();b.putInt("year",o.year);b.putInt("month",o.month);b.putInt("mode",o.mode);b.putInt("paper",o.paper);
                b.putInt("style",o.style.ordinal());b.putString("locale",o.locale.toLanguageTag());b.putBoolean("art",o.art);b.putBoolean("color",o.color);
                Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf");
                String period=o.month==0?String.valueOf(y):String.format(Locale.ROOT,"%04d-%02d",y,o.month);
                String[] types={"liturgical","flip","wall","classic"};
                create.putExtra(Intent.EXTRA_TITLE,"Calendar-"+period+"-"+types[o.mode]+".pdf");
                a.pendingCalendarPrint=b;a.startActivityForResult(create,REQUEST);dialog.dismiss();
            }catch(IllegalArgumentException e){error.setText(tr(en,"Перевірте рік (2–9998) і формат. Річний місяцеслов: A3, A2 або A1; рекомендовано A2/A1.","Check year (2–9998) and paper size. Annual traditional calendar: A3, A2 or A1; A2/A1 recommended."));}
            catch(android.content.ActivityNotFoundException e){a.pendingCalendarPrint=null;error.setText(tr(en,"Немає системного засобу збереження PDF.","No system PDF save provider."));}
        });
        mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> parent,View v,int position,long id){
                art.setVisibility(position==CalendarPrintPdf.FLIP||position==CalendarPrintPdf.CLASSIC?View.VISIBLE:View.GONE);
                if(position!=CalendarPrintPdf.FLIP&&paper.getSelectedItemPosition()==CalendarPrintPdf.TWO_UP)paper.setSelection(CalendarPrintPdf.A4);
                if(position==CalendarPrintPdf.WALL&&paper.getSelectedItemPosition()==CalendarPrintPdf.A5)paper.setSelection(CalendarPrintPdf.A3);
                if(position==CalendarPrintPdf.CLASSIC&&paper.getSelectedItemPosition()<CalendarPrintPdf.A3)paper.setSelection(CalendarPrintPdf.A2);
            }
            public void onNothingSelected(android.widget.AdapterView<?> parent){}
        });
        dialog.show();
    }
    private static void field(CalendarUi ui,LinearLayout body,String name,View view){ui.above(body,ui.metadata(name,ui.muted),10);ui.above(body,view,4);}
    static void result(MainActivity a,int resultCode,Intent intent){
        Bundle b=a.pendingCalendarPrint;a.pendingCalendarPrint=null;
        if(resultCode!=Activity.RESULT_OK||intent==null||intent.getData()==null||b==null)return;
        Uri uri=intent.getData();
        CalendarPrintPdf.Options o=new CalendarPrintPdf.Options(b.getInt("year"),b.getInt("month"),b.getInt("mode"),b.getInt("paper"),CalendarStyle.of(b.getInt("style")),Locale.forLanguageTag(b.getString("locale","uk")),b.getBoolean("art"),b.getBoolean("color"));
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
                    try{a.startActivity(open);}catch(android.content.ActivityNotFoundException ignored){}
                }
            });
        });
    }
}
