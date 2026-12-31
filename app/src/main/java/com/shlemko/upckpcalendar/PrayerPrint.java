package com.shlemko.upckpcalendar;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
        CalendarUi ui=a.ui;boolean en="en".equals(ChurchDate.language.getLanguage());
        String selected=draft==null?a.prayerBook.selected:draft.getString("prayer","");
        String part=draft==null?a.prayerBook.section:draft.getString("section","");
        if(selected==null)selected="";if(part==null)part="";
        final String prayerId=selected,sectionId=part;
        String current=PrayerBookPresentation.LETTERING.equals(draft==null?
            ("cu".equals(a.prayerBook.language)&&a.prayerBook.ukrainianLettering?PrayerBookPresentation.LETTERING:a.prayerBook.language):
            draft.getString("mode","uk"))?PrayerBookPresentation.LETTERING:
            (draft==null?a.prayerBook.language:draft.getString("mode","uk"));
        int langIndex=0;for(int i=0;i<LANG.length;i++)if(LANG[i].equals(current))langIndex=i;
        List<String> scopeTitles=new ArrayList<>();
        scopeTitles.add(tr(en,"Увесь молитовник","Entire prayer book"));
        if(!prayerId.isEmpty())scopeTitles.add(tr(en,"Обрана молитва або правило","Selected prayer or rule"));
        if(!prayerId.isEmpty()&&!sectionId.isEmpty()&&!"whole".equals(sectionId))
            scopeTitles.add(tr(en,"Обрана частина","Selected section"));
        int initialScope=scopeTitles.size()-1;
        if(draft!=null)initialScope=Math.max(0,Math.min(scopeTitles.size()-1,draft.getInt("scope",initialScope)));
        LinearLayout body=ui.page();
        Spinner scope=ui.selector(scopeTitles.toArray(new String[0]),initialScope,tr(en,"Обсяг видання","Edition scope"));
        add(ui,body,tr(en,"Обсяг видання","Edition scope"),scope);
        Spinner language=ui.selector(new String[]{
            tr(en,"Українська","Ukrainian"),
            tr(en,"Церковнослов’янська · ориґінал","Church Slavonic · original"),
            tr(en,"Церковнослов’янська · українські літери","Church Slavonic · Ukrainian lettering"),
            tr(en,"Англійська","English")},langIndex,tr(en,"Мова видання","Edition language"));
        add(ui,body,tr(en,"Мова видання","Edition language"),language);
        Spinner paper=ui.selector(new String[]{"A5","A4"},draft==null?0:Math.max(0,Math.min(1,draft.getInt("paper"))),tr(en,"Формат паперу","Paper size"));
        add(ui,body,tr(en,"Формат паперу","Paper size"),paper);
        TextView status=ui.body("",ui.muted);status.setTag("prayer_pdf_status");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);status.setVisibility(View.GONE);
        ui.above(body,status,8);
        ProgressBar indicator=new ProgressBar(a,null,android.R.attr.progressBarStyleSmall);
        indicator.setIndeterminate(true);indicator.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ui.accent));
        indicator.setVisibility(View.GONE);indicator.setContentDescription(tr(en,"Створення PDF","Preparing PDF"));ui.above(body,indicator,4);
        CalendarDialog dialog=new CalendarDialog(a,tr(en,"Молитовник у PDF","Prayer book PDF"),ui.scroll(body));
        final boolean[] closed={false},busy={false};
        final Future<?>[] task={null};
        final TextView[] buttons={null,null};
        java.util.function.Consumer<String> message=text->{if(closed[0])return;status.setText(text);status.setVisibility(text.isEmpty()?View.GONE:View.VISIBLE);};
        java.util.function.Consumer<Boolean> checking=value->{
            busy[0]=value;indicator.setVisibility(value?View.VISIBLE:View.GONE);
            scope.setEnabled(!value);language.setEnabled(!value);paper.setEnabled(!value);
            for(TextView b:buttons)if(b!=null){b.setEnabled(!value);b.setAlpha(value?.45f:1f);}
            if(buttons[0]!=null)buttons[0].setText(value?tr(en,"Створення…","Preparing…"):tr(en,"Створити PDF","Create PDF"));
        };
        java.util.function.Supplier<Bundle> form=()->{
            Bundle b=new Bundle();b.putBoolean("prayerbook",true);
            b.putString("prayer",prayerId);b.putString("section",sectionId);
            b.putString("mode",LANG[language.getSelectedItemPosition()]);
            b.putInt("scope",scope.getSelectedItemPosition());b.putInt("paper",paper.getSelectedItemPosition());return b;
        };
        Runnable cancel=()->{closed[0]=true;if(task[0]!=null)task[0].cancel(true);};
        a.calendarPrintCleanups.add(cancel);a.calendarPrintForm=form;
        Context ctx=a.getApplicationContext();
        buttons[0]=dialog.action(tr(en,"Створити PDF","Create PDF"),()->{
            if(closed[0]||busy[0])return;
            Bundle selectedForm=form.get();String mode=selectedForm.getString("mode");
            int selectedScope=selectedForm.getInt("scope"),size=selectedForm.getInt("paper");
            String id=selectedScope==0?"":prayerId,partId=selectedScope==2?sectionId:"";
            checking.accept(true);message.accept(tr(en,"Перевіряємо молитовне видання…","Checking the prayer edition…"));
            task[0]=CalendarPrint.submitPreparation(()->{
                CalendarPrint.Prepared prepared=null;String failure=null;
                try{
                    PrayerPrintPdf.Edition edition=PrayerPrintModel.load(ctx,mode,id,partId);
                    a.runOnUiThread(()->message.accept(tr(en,"Створюємо PDF…","Preparing PDF…")));
                    prepared=CalendarPrint.prepare(ctx,out->PrayerPrintPdf.write(ctx,edition,size,out,
                        ()->a.runOnUiThread(()->message.accept(tr(en,"Завершуємо PDF…","Finalizing PDF…")))),
                        ()->a.runOnUiThread(()->message.accept(tr(en,"Перевіряємо готовий PDF…","Checking the prepared PDF…"))));
                }catch(java.util.concurrent.CancellationException|java.io.InterruptedIOException cancelled){return;}
                catch(PrayerPrintModel.Unavailable unavailable){
                    failure=tr(en,"Обране молитовне видання недоступне для друку. Оберіть іншу мову або обсяг.",
                        "The selected prayer edition is unavailable for printing. Choose another language or scope.");
                }catch(OutOfMemoryError memory){
                    failure=tr(en,"Не вистачає пам’яті. Спробуйте менший обсяг молитов.","Not enough memory. Try a smaller prayer selection.");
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
                    String suffix=id.isEmpty()?"":("-"+id+(partId.isEmpty()?"":"-"+partId));
                    try{CalendarPrint.launchPreparedPicker(a,dialog,"Orthodox-Prayerbook-"+mode+"-"+(size==0?"A5":"A4")+suffix+".pdf",request);}
                    catch(android.content.ActivityNotFoundException|SecurityException missing){
                        result.file.delete();a.pendingCalendarPrint=null;
                        message.accept(tr(en,"Немає системного засобу збереження PDF.","No system PDF save provider."));
                    }
                });
            });
        });
        buttons[1]=dialog.secondaryAction(tr(en,"Перегляд PDF","PDF preview"),()->{
            if(closed[0]||busy[0])return;
            Bundle b=form.get();String mode=b.getString("mode");
            int selectedScope=b.getInt("scope"),size=b.getInt("paper");
            String id=selectedScope==0?"":prayerId,partId=selectedScope==2?sectionId:"";
            CalendarPrint.previewDocument(a,en,out->{
                PrayerPrintPdf.Edition edition=PrayerPrintModel.load(ctx,mode,id,partId);
                PrayerPrintPdf.write(ctx,edition,size,out,null);
            });
        });
        ui.buttonSymbol(buttons[0],R.drawable.ic_print,buttons[0].getCurrentTextColor());
        ui.buttonSymbol(buttons[1],R.drawable.ic_preview,buttons[1].getCurrentTextColor());
        dialog.dialog.setOnDismissListener(d->{
            cancel.run();a.calendarPrintCleanups.remove(cancel);
            if(a.calendarPrintForm==form)a.calendarPrintForm=null;
        });
        dialog.show();
    }
    private static void add(CalendarUi ui,LinearLayout body,String label,View control){
        TextView title=ui.metadata(label,ui.muted);
        if(control.getId()==View.NO_ID)control.setId(View.generateViewId());
        title.setLabelFor(control.getId());ui.above(body,title,10);ui.above(body,control,4);
    }
}
