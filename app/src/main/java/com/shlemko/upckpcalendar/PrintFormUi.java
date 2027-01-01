package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

/** Shared form layout only. Each publication owns its options and PDF transaction. */
final class PrintFormUi {
    final CalendarDialog dialog;
    final LinearLayout body;
    final ScrollView scroll;
    final TextView status;
    private final CalendarUi ui;
    private final boolean en;
    private final LinearLayout feedback;
    private final ProgressBar indicator;
    private TextView create,preview;

    PrintFormUi(MainActivity a,String title,boolean en){
        this.en=en;ui=a.ui;
        body=ui.page();
        scroll=ui.scroll(body);
        scroll.setTag("print_form_scroll");
        dialog=sheet(a,title,scroll);
        dialog.actions.setTag("print_actions");
        feedback=ui.row();feedback.setTag("print_status");feedback.setVisibility(View.GONE);
        ui.pad(feedback,16,4,16,0);
        indicator=new ProgressBar(a,null,android.R.attr.progressBarStyleSmall);
        indicator.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ui.accent));
        indicator.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        indicator.setVisibility(View.GONE);
        feedback.addView(indicator,ui.box(24,24));
        status=ui.metadata("",ui.accent);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setMaxLines(a.getResources().getConfiguration().screenHeightDp<480?2:3);
        status.setMovementMethod(android.text.method.ScrollingMovementMethod.getInstance());
        feedback.addView(status,ui.flex());
        dialog.beforeActions(feedback);
    }
    static CalendarDialog sheet(MainActivity a,String title,ScrollView form){
        Configuration c=a.getResources().getConfiguration();
        // Wide IMEs, short split windows and enlarged type use the inset-aware full editor.
        boolean compact=CalendarDialog.canPinControls(c)&&c.screenHeightDp>=560&&c.screenHeightDp>=c.screenWidthDp;
        form.setVerticalScrollBarEnabled(true);
        return new CalendarDialog(a,title,form,compact);
    }
    static void addField(CalendarUi ui,LinearLayout body,String label,View control){
        TextView title=ui.metadata(label,ui.muted);
        if(control.getId()==View.NO_ID)control.setId(View.generateViewId());
        title.setLabelFor(control.getId());
        ui.above(body,title,body.getChildCount()==0?0:10);
        ui.above(body,control,4);
    }
    void field(String label,View control){addField(ui,body,label,control);}
    Spinner selector(String label,String[] choices,int index){
        Spinner control=ui.selector(choices,Math.max(0,Math.min(index,choices.length-1)),label);
        field(label,control);
        return control;
    }
    Spinner period(String[] choices,int index){
        Spinner spinner=selector(en?"Period":"Період",choices,index);spinner.setTag("print_period");return spinner;
    }
    Spinner language(String[] choices,int index){
        Spinner spinner=selector(en?"Edition language":"Мова видання",choices,index);
        spinner.setTag("print_language");return spinner;
    }
    Spinner paper(String[] choices,int index){
        Spinner spinner=selector(en?"Paper size":"Формат паперу",choices,index);
        spinner.setTag("print_paper");return spinner;
    }
    Spinner replacePaper(Spinner current,String[] choices,int index){
        if(current==null)return paper(choices,index);
        Spinner next=ui.selector(choices,index,en?"Paper size":"Формат паперу");
        next.setTag(current.getTag());next.setId(current.getId());
        int at=body.indexOfChild(current);
        body.removeViewAt(at);
        body.addView(next,at,current.getLayoutParams());
        return next;
    }
    private void run(Runnable action){
        InputMethodManager keyboard=(InputMethodManager)ui.activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if(keyboard!=null)keyboard.hideSoftInputFromWindow(scroll.getWindowToken(),0);
        message("");action.run();
    }
    void create(Runnable action){
        create=dialog.action(en?"Create PDF":"Створити PDF",()->run(action));
        create.setTag("print_create");
        ui.buttonSymbol(create,R.drawable.ic_print,create.getCurrentTextColor());
    }
    void preview(Runnable action){
        preview=dialog.secondaryAction(en?"PDF preview":"Перегляд PDF",()->run(action));
        preview.setTag("print_preview");
        ui.buttonSymbol(preview,R.drawable.ic_preview,preview.getCurrentTextColor());
    }
    void message(String text){
        status.setText(text);status.scrollTo(0,0);
        feedback.setVisibility(text.isEmpty()?View.GONE:View.VISIBLE);
    }
    void busy(boolean working,View... controls){
        indicator.setVisibility(working?View.VISIBLE:View.GONE);
        ui.pad(status,working?8:0,0,0,0);
        create.setText(working?(en?"Preparing…":"Створення…"):(en?"Create PDF":"Створити PDF"));
        for(TextView b:new TextView[]{create,preview}){
            b.setEnabled(!working);b.setAlpha(working?.45f:1f);
        }
        for(View v:controls)v.setEnabled(!working);
        message(working?(en?"Preparing PDF…":"Створюємо PDF…"):"");
    }
}
