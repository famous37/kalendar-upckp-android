package com.shlemko.upckpcalendar;

import android.app.Dialog;
import android.graphics.Color;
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
        dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        root=ui.column();
        root.setBackgroundColor(ui.bg);
        LinearLayout header=ui.row();
        ui.pad(header,20,4,8,4);
        TextView heading=ui.serif(title,20,ui.ink);
        if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        header.addView(heading,ui.flex());
        header.addView(ui.icon(R.drawable.ic_close,ui.ink,a.getString(R.string.close),dialog::dismiss),ui.box(48,48));
        root.addView(header,ui.box(MATCH,WRAP));
        ui.rule(root);
        root.addView(content,new LinearLayout.LayoutParams(MATCH,0,1));
        actions=ui.column();
        ui.pad(actions,20,8,20,8);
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
    void show(){
        dialog.show();
        Window w=dialog.getWindow();
        w.setLayout(MATCH,MATCH);
        SystemBars.configure(w,ui.dark);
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
