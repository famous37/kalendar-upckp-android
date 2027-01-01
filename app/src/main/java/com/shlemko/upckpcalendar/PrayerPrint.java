package com.shlemko.upckpcalendar;

import android.content.Context;
import android.os.Bundle;
import android.widget.*;
import java.util.concurrent.Future;

/** Prayerbook PDF form using the calendar's verified document transaction
 * and actual PDF preview. The prayer reader's preferences are not changed. */
final class PrayerPrint {
    private PrayerPrint(){}
    private static final String[] LANG={"uk","cu","cu-uk","en"};
    private static String tr(boolean en,String uk,String english){return en?english:uk;}
    static void show(MainActivity a){show(a,null);}
    static void show(MainActivity a,Bundle draft){
        if(a.calendarPrintForm!=null||CalendarPrint.busy(a))return;
        boolean en="en".equals(ChurchDate.language.getLanguage());
        String current=draft!=null?draft.getString("mode","uk"):
            ("cu".equals(a.prayerBook.language)&&a.prayerBook.ukrainianLettering?
                PrayerBookPresentation.LETTERING:a.prayerBook.language);
        int langIndex=0;for(int i=0;i<LANG.length;i++)if(LANG[i].equals(current))langIndex=i;
        PrintFormUi panel=new PrintFormUi(a,tr(en,"Молитовник у PDF","Prayer book PDF"),en);
        CalendarDialog dialog=panel.dialog;
        Spinner language=panel.language(new String[]{
            tr(en,"Українська","Ukrainian"),
            tr(en,"Церковнослов’янська · ориґінал","Church Slavonic · original"),
            tr(en,"Церковнослов’янська · українські літери","Church Slavonic · Ukrainian lettering"),
            tr(en,"Англійська","English")},langIndex);
        Spinner paper=panel.paper(new String[]{"A5","A4"},draft==null?0:draft.getInt("paper"));
        panel.status.setTag("prayer_pdf_status");
        final boolean[] closed={false},busy={false};
        final Future<?>[] task={null};
        java.util.function.Consumer<String> message=text->{if(!closed[0])panel.message(text);};
        java.util.function.Consumer<Boolean> checking=value->{
            busy[0]=value;panel.busy(value,language,paper);
        };
        java.util.function.Supplier<Bundle> form=()->{
            Bundle b=new Bundle();b.putBoolean("prayerbook",true);
            b.putString("mode",LANG[language.getSelectedItemPosition()]);
            b.putInt("paper",paper.getSelectedItemPosition());return b;
        };
        Runnable cancel=()->{closed[0]=true;if(task[0]!=null)task[0].cancel(true);};
        a.calendarPrintCleanups.add(cancel);a.calendarPrintForm=form;
        Context ctx=a.getApplicationContext();
        panel.create(()->{
            if(closed[0]||busy[0])return;
            Bundle selectedForm=form.get();String mode=selectedForm.getString("mode");
            int size=selectedForm.getInt("paper");
            checking.accept(true);message.accept(tr(en,"Перевіряємо молитовне видання…","Checking the prayer edition…"));
            task[0]=CalendarPrint.submitPreparation(()->{
                CalendarPrint.Prepared prepared=null;String failure=null;
                try{
                    PrayerPrintPdf.Edition edition=fullBook(ctx,mode);
                    a.runOnUiThread(()->message.accept(tr(en,"Створюємо PDF…","Preparing PDF…")));
                    prepared=CalendarPrint.prepare(ctx,out->PrayerPrintPdf.write(ctx,edition,size,out,
                        ()->a.runOnUiThread(()->message.accept(tr(en,"Завершуємо PDF…","Finalizing PDF…")))),
                        ()->a.runOnUiThread(()->message.accept(tr(en,"Перевіряємо готовий PDF…","Checking the prepared PDF…"))));
                }catch(java.util.concurrent.CancellationException|java.io.InterruptedIOException cancelled){return;}
                catch(PrayerPrintModel.Unavailable unavailable){
                    failure=tr(en,"Обране молитовне видання недоступне для друку. Оберіть іншу мову.",
                        "The selected prayer edition is unavailable for printing. Choose another language.");
                }catch(OutOfMemoryError memory){
                    failure=tr(en,"Бракує пам’яті. Закрийте інші застосунки й спробуйте ще раз.","Not enough memory. Close other apps and try again.");
                }catch(Exception error){android.util.Log.e("PrayerPrint","Prayer PDF preparation failed",error);
                    failure=tr(en,"Не вдалося створити PDF. Спробуйте ще раз.","Could not create the PDF. Please try again.");}
                final CalendarPrint.Prepared result=prepared;final String problem=failure;
                a.runOnUiThread(()->{
                    if(closed[0]||a.isDestroyed()||a.isFinishing()||a.isChangingConfigurations()||!dialog.dialog.isShowing()){
                        if(result!=null)result.file.delete();return;
                    }
                    checking.accept(false);
                    if(result==null){message.accept(problem==null?tr(en,"PDF недоступний.","PDF unavailable."):problem);return;}
                    Bundle request=new Bundle();request.putBundle("form",selectedForm);
                    request.putString("locale",en?"en":"uk-UA");result.bind(request);
                    try{CalendarPrint.launchPreparedPicker(a,dialog,"Orthodox-Prayerbook-"+mode+"-"+(size==0?"A5":"A4")+".pdf",request);}
                    catch(android.content.ActivityNotFoundException|SecurityException missing){
                        result.file.delete();a.pendingCalendarPrint=null;
                        message.accept(tr(en,"Немає системного засобу збереження PDF.","No system PDF save provider."));
                    }
                });
            });
        });
        panel.preview(()->{
            if(closed[0]||busy[0])return;
            Bundle b=form.get();String mode=b.getString("mode");
            int size=b.getInt("paper");
            CalendarPrint.previewDocument(a,en,out->{
                PrayerPrintPdf.Edition edition=fullBook(ctx,mode);
                PrayerPrintPdf.write(ctx,edition,size,out,null);
            });
        });
        dialog.dialog.setOnDismissListener(d->{
            cancel.run();a.calendarPrintCleanups.remove(cancel);
            if(a.calendarPrintForm==form)a.calendarPrintForm=null;
        });
        dialog.show();
    }
    // The reader position, including older restored drafts, never limits the edition.
    private static PrayerPrintPdf.Edition fullBook(Context ctx,String mode)throws Exception{
        return PrayerPrintModel.load(ctx,mode,"","");
    }
}
