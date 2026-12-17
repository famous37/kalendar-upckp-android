package com.shlemko.upckpcalendar;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** One native, checkable control with a visible text state and a solid, outlined track. */
final class CalendarToggle extends LinearLayout {
    private static final int[] ON={android.R.attr.state_checked};
    final Switch control;
    final TextView stateLabel;
    private final String on,off;
    private CompoundButton.OnCheckedChangeListener listener;

    CalendarToggle(CalendarUi ui,String label,String hint,boolean checked){
        super(ui.activity);
        boolean english=CalendarPreferences.language(ui.activity).getLanguage().equals("en");
        on=english?"On":"Увімкнено";off=english?"Off":"Вимкнено";
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(ui.dp(CalendarUi.TOUCH));
        ui.pad(this,0,4,0,4);
        setBackground(ui.pressed(Color.TRANSPARENT,CalendarUi.RADIUS_SM,Color.TRANSPARENT));
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        LinearLayout copy=ui.column();
        copy.addView(ui.text(label,CalendarUi.CONTROL_SP,ui.ink));
        if(!hint.isEmpty())ui.above(copy,ui.metadata(hint,ui.muted),2);
        stateLabel=ui.metadata("",ui.muted);
        ui.above(copy,stateLabel,1);
        ui.pad(copy,0,0,12,0);
        copy.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        addView(copy,ui.flex());

        control=new Switch(ui.activity);
        control.setShowText(false);
        control.setSplitTrack(false);
        control.setThumbTintList(null);
        control.setTrackTintList(null);
        control.setMinimumHeight(ui.dp(CalendarUi.TOUCH));
        control.setMinWidth(ui.dp(52));
        control.setSwitchMinWidth(ui.dp(52));
        control.setThumbDrawable(states(
            indicator(ui,22,22,ThemeTokens.toggleThumb(ui.dark,true),null),
            indicator(ui,22,22,ThemeTokens.toggleThumb(ui.dark,false),null)));
        control.setTrackDrawable(states(
            indicator(ui,52,26,ThemeTokens.toggleTrack(ui.dark,true),ThemeTokens.toggleTrack(ui.dark,true)),
            indicator(ui,52,26,ThemeTokens.toggleTrack(ui.dark,false),ThemeTokens.controlOutline(ui.dark))));
        // Single TalkBack node. Position and the visible status also work without hue.
        control.setContentDescription(hint.isEmpty()?label:label+". "+hint);
        control.setChecked(checked);
        addView(control,ui.box(CalendarUi.WRAP,CalendarUi.WRAP));
        display(checked);
        control.setOnCheckedChangeListener((button,value)->{
            display(value);
            if(listener!=null)listener.onCheckedChanged(button,value);
        });
        setOnClickListener(v->control.performClick());
    }
    private void display(boolean checked){
        String status=checked?on:off;
        stateLabel.setText(status);
        if(Build.VERSION.SDK_INT>=30)control.setStateDescription(status);
    }
    boolean isChecked(){return control.isChecked();}
    void setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener listener){this.listener=listener;}

    private static StateListDrawable states(GradientDrawable on,GradientDrawable off){
        StateListDrawable d=new StateListDrawable();
        d.addState(ON,on);d.addState(new int[0],off);
        return d;
    }
    private static GradientDrawable indicator(CalendarUi ui,int width,int height,String color,String outline){
        GradientDrawable d=new GradientDrawable();
        d.setSize(ui.dp(width),ui.dp(height));
        d.setCornerRadius(ui.dp(height/2f));
        d.setColor(Color.parseColor(color));
        if(outline!=null)d.setStroke(ui.dp(1.4f),Color.parseColor(outline));
        return d;
    }
}
