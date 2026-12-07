package com.shlemko.upckpcalendar;

import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.IntConsumer;
import static com.shlemko.upckpcalendar.CalendarUi.*;

/** Single calendar dialog shell. Long content scrolls independently of header/actions. */
final class CalendarDialog {
    final Dialog dialog;
    final CalendarUi ui;
    final LinearLayout actions;
    private final LinearLayout root;
    CalendarDialog(MainActivity a,String title,View content) {
        ui=a.ui;
        dialog=new Dialog(a,ui.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        root=ui.column();
        root.setBackgroundColor(ui.bg);
        root.setFocusableInTouchMode(true);
        LinearLayout header=ui.row();
        int gutter=ui.page().getPaddingLeft();
        header.setPadding(gutter,ui.dp(4),Math.max(ui.dp(8),gutter-ui.dp(12)),ui.dp(4));
        TextView heading=ui.serif(title,20,ui.ink);
        if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        header.addView(heading,ui.flex());
        header.addView(ui.icon(R.drawable.ic_close,ui.ink,a.getString(R.string.close),dialog::dismiss),ui.box(48,48));
        root.addView(header,ui.box(MATCH,WRAP));
        ui.rule(root);
        root.addView(content,new LinearLayout.LayoutParams(MATCH,0,1));
        actions=ui.column();
        actions.setPadding(gutter,ui.dp(8),gutter,ui.dp(8));
        actions.setVisibility(View.GONE);
        root.addView(actions,ui.box(MATCH,WRAP));
        dialog.setContentView(root);
        Window w=dialog.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(ui.bg));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        SystemBars.configure(w,ui.dark);
        SystemBars.listen(root,(l,t,r,b,ime)->root.setPadding(l,t,r,Math.max(b,ime)));
    }
    TextView action(String label,Runnable run){
        actions.setVisibility(View.VISIBLE);
        TextView button=ui.button(label,run);
        ui.above(actions,button,actions.getChildCount()==0?0:6);
        return button;
    }
    void dismiss(){dialog.dismiss();}
    static void time(MainActivity a,int minutes,IntConsumer callback){
        CalendarUi ui=a.ui;
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        LinearLayout body=ui.page();
        android.widget.EditText hour=ui.field(),minute=ui.field();
        android.widget.EditText[] fields={hour,minute};
        String[] labels=en?new String[]{"Hour (0–23)","Minute (0–59)"}:new String[]{"Година (0–23)","Хвилина (0–59)"};
        int[] values={minutes/60,minutes%60};
        for(int i=0;i<fields.length;i++){
            android.widget.EditText f=fields[i];
            f.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            f.setTypeface(ui.controlFont());
            f.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2)});
            f.setText(String.format(java.util.Locale.ROOT,"%02d",values[i]));
            f.setContentDescription(labels[i]);f.setSelectAllOnFocus(true);
            ui.above(body,ui.text(labels[i],14,ui.muted),10);ui.above(body,f,4);
        }
        CalendarDialog sheet=new CalendarDialog(a,a.getString(R.string.reminder_time),ui.scroll(body));
        TextView error=ui.text("",14,ui.accent);ui.above(body,error,8);
        TextView save=sheet.action(a.getString(R.string.choose),()->{
            int h=Integer.parseInt(hour.getText().toString()),m=Integer.parseInt(minute.getText().toString());
            sheet.dismiss();callback.accept(h*60+m);
        });
        Runnable validate=()->{
            boolean valid=false;
            try{
                int h=Integer.parseInt(hour.getText().toString()),m=Integer.parseInt(minute.getText().toString());
                valid=h>=0&&h<=23&&m>=0&&m<=59;
            }catch(NumberFormatException ignored){}
            save.setEnabled(valid);save.setAlpha(valid?1f:.45f);
            error.setText(valid?"":en?"Enter a valid time.":"Введіть коректний час.");
        };
        android.text.TextWatcher watcher=new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){validate.run();}
            public void afterTextChanged(android.text.Editable s){}
        };
        for(android.widget.EditText f:fields)f.addTextChangedListener(watcher);
        validate.run();sheet.show();
    }
    void show(){
        dialog.show();
        Window w=dialog.getWindow();
        w.setLayout(MATCH,MATCH);
        SystemBars.configure(w,ui.dark);
        root.requestFocus();
        root.requestApplyInsets();
    }
    static void read(MainActivity a,String title,View content){
        new CalendarDialog(a,title,content).show();
    }
    static void message(MainActivity a,String title,String message){
        LinearLayout body=a.ui.page();
        TextView text=a.ui.reading(message,a.fontSize(),a.ui.ink);
        text.setTextIsSelectable(true);
        body.addView(text);
        read(a,title,a.ui.scroll(body));
    }
    static void choose(MainActivity a,String title,String[] options,int selected,IntConsumer callback){
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog sheet=new CalendarDialog(a,title,ui.scroll(body));
        for(int i=0;i<options.length;i++){
            final int index=i;
            LinearLayout row=ui.row();
            ui.pad(row,8,8,8,8);
            row.setMinimumHeight(ui.dp(52));
            TextView label=ui.text(options[i],16,ui.ink);
            row.addView(label,ui.flex());
            if(i==selected)row.addView(ui.image(R.drawable.ic_check,ui.accent),ui.box(24,24));
            row.setSelected(i==selected);
            row.setBackground(ui.pressed(i==selected?ui.blush:0,12,0));
            row.setFocusable(true);
            row.setOnClickListener(v->{sheet.dismiss();callback.accept(index);});
            body.addView(row,ui.box(MATCH,WRAP));
            ui.rule(body);
        }
        sheet.show();
    }
}
