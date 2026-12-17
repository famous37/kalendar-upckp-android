package com.shlemko.upckpcalendar;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** One checkable native switch; position, a mark and a word identify its state. */
final class CalendarToggle extends LinearLayout {
    private static final int[] ON={android.R.attr.state_checked};
    private static final int TRACK_W=56, TRACK_H=28;
    final Switch control;
    final TextView stateLabel;
    private final String on,off;
    private final int onInk,offInk;
    private CompoundButton.OnCheckedChangeListener listener;

    CalendarToggle(CalendarUi ui,int symbol,String label,String hint,boolean checked){
        super(ui.activity);
        on=ui.activity.getString(R.string.control_on);
        off=ui.activity.getString(R.string.control_off);
        onInk=Color.parseColor(ThemeTokens.accent(ui.dark));
        offInk=ui.muted;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(ui.dp(CalendarUi.TOUCH));
        ui.pad(this,0,4,0,4);
        setBackground(ui.pressed(Color.TRANSPARENT,CalendarUi.RADIUS_SM,Color.TRANSPARENT));
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        if(symbol!=0){
            View mode=ui.image(symbol,ui.accent);
            LinearLayout.LayoutParams place=ui.box(CalendarUi.ICON,CalendarUi.ICON);
            place.setMarginEnd(ui.dp(10));addView(mode,place);
        }
        LinearLayout copy=ui.column();
        TextView title=ui.text(label,CalendarUi.CONTROL_SP,ui.ink);
        copy.addView(title);
        if(!hint.isEmpty())ui.above(copy,ui.metadata(hint,ui.muted),2);
        ui.pad(copy,0,0,12,0);
        copy.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        addView(copy,ui.flex());

        stateLabel=ui.small("",offInk);
        stateLabel.setLetterSpacing(0);
        stateLabel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        android.content.res.Configuration cfg=getResources().getConfiguration();
        boolean narrow=cfg.screenWidthDp<380&&cfg.fontScale>=1.5f;

        control=new Switch(ui.activity);
        control.setShowText(false);
        control.setSplitTrack(false);
        control.setThumbTintList(null);
        control.setTrackTintList(null);
        control.setSwitchPadding(0);
        control.setMinimumHeight(ui.dp(CalendarUi.TOUCH));
        control.setMinWidth(ui.dp(TRACK_W));
        control.setSwitchMinWidth(ui.dp(TRACK_W));
        control.setThumbDrawable(states(new Indicator(ui,true,true),new Indicator(ui,true,false)));
        control.setTrackDrawable(states(new Indicator(ui,false,true),new Indicator(ui,false,false)));
        control.setContentDescription(hint.isEmpty()?label:label+". "+hint);
        control.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        control.setChecked(checked);
        if(narrow){
            ui.above(copy,stateLabel,1);
            addView(control,ui.box(CalendarUi.WRAP,CalendarUi.WRAP));
        }else{
            LinearLayout device=ui.column();
            device.setGravity(Gravity.CENTER_HORIZONTAL);
            device.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            device.addView(control,ui.box(CalendarUi.WRAP,CalendarUi.WRAP));
            stateLabel.setGravity(Gravity.CENTER);
            // A MATCH_PARENT child in a WRAP_CONTENT column initially took
            // the 56dp track width and painted the last Ukrainian letter
            // outside the row. Reserve the wider word, avoiding a jump on toggle.
            int stateWidth=(int)Math.ceil(Math.max(stateLabel.getPaint().measureText(on),stateLabel.getPaint().measureText(off)))+ui.dp(2);
            stateLabel.setMinWidth(stateWidth);
            device.addView(stateLabel,ui.box(CalendarUi.WRAP,CalendarUi.WRAP));
            addView(device,ui.box(CalendarUi.WRAP,CalendarUi.WRAP));
        }
        display(checked);
        control.setOnCheckedChangeListener((button,value)->{
            display(value);
            if(listener!=null)listener.onCheckedChanged(button,value);
            // If the scroll edge exposes only the thumb, let the state word
            // come into view as well after the user's explicit toggle.
            post(()->{
                if(isAttachedToWindow()&&getHeight()>0)
                    requestRectangleOnScreen(new Rect(0,0,getWidth(),getHeight()),true);
            });
        });
        setOnClickListener(v->control.performClick());
    }
    private void display(boolean checked){
        String status=checked?on:off;
        stateLabel.setText(status);
        stateLabel.setTextColor(checked?onInk:offInk);
        if(Build.VERSION.SDK_INT>=30)control.setStateDescription(status);
    }
    boolean isChecked(){return control.isChecked();}
    void setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener listener){this.listener=listener;}

    private static StateListDrawable states(Drawable on,Drawable off){
        StateListDrawable d=new StateListDrawable();
        d.addState(ON,on);d.addState(new int[0],off);
        return d;
    }
    // Draw inside the drawable's true bounds. Native Switch still owns input,
    // thumb travel, animation, checked state and accessibility semantics.
    private static final class Indicator extends Drawable {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mark=new Path();
        private final RectF area=new RectF();
        private final boolean thumb,checked;
        private final int fill,second,w,h;
        private int opacity=255;
        Indicator(CalendarUi ui,boolean thumb,boolean checked){
            this.thumb=thumb;this.checked=checked;
            w=ui.dp(thumb?TRACK_H:TRACK_W);h=ui.dp(TRACK_H);
            fill=Color.parseColor(thumb?ThemeTokens.toggleThumb(ui.dark,checked):ThemeTokens.toggleTrack(ui.dark,checked));
            second=Color.parseColor(thumb?ThemeTokens.toggleMark(ui.dark,checked):ThemeTokens.controlOutline(ui.dark));
        }
        @Override public int getIntrinsicWidth(){return w;}
        @Override public int getIntrinsicHeight(){return h;}
        @Override public void draw(Canvas canvas){
            Rect b=getBounds();
            if(b.isEmpty())return;
            float unit=b.height()/(float)TRACK_H;
            float x=b.exactCenterX(),y=b.exactCenterY();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);paint.setAlpha(opacity);
            if(thumb){
                float r=Math.min(b.width(),b.height())/2f-unit*3;
                if(r<=0)return;
                canvas.drawCircle(x,y,r,paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(unit*1.75f);
                paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
                paint.setColor(second);paint.setAlpha(opacity);
                mark.reset();
                if(checked){
                    mark.moveTo(x-4*unit,y);mark.lineTo(x-1.2f*unit,y+2.9f*unit);mark.lineTo(x+4.4f*unit,y-2.7f*unit);
                }else{
                    mark.moveTo(x-3.7f*unit,y);mark.lineTo(x+3.7f*unit,y);
                }
                canvas.drawPath(mark,paint);
            }else{
                float stroke=unit*1.4f;
                area.set(b);area.inset(stroke/2,stroke/2);
                canvas.drawRoundRect(area,area.height()/2,area.height()/2,paint);
                if(!checked){
                    paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(stroke);
                    paint.setColor(second);paint.setAlpha(opacity);
                    canvas.drawRoundRect(area,area.height()/2,area.height()/2,paint);
                }
            }
        }
        @Override public void setAlpha(int alpha){opacity=alpha;invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
