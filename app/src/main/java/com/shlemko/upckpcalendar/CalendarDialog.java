package com.shlemko.upckpcalendar;

import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.graphics.Rect;
import android.os.Build;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.ScrollView;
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
    private final LinearLayout root,headerPanel,headerRow;
    private final boolean compact;
    private TextView primary,secondary;
    private boolean pairNormallyHorizontal,compactEditing;
    /** Short decisions stay over their context. Readers use the full viewport. */
    static CalendarDialog panel(MainActivity a,String title,View content){
        return new CalendarDialog(a,title,content,canPinControls(a.getResources().getConfiguration()));
    }
    CalendarDialog(MainActivity a,String title,View content) {
        this(a,title,content,false);
    }
    CalendarDialog(MainActivity a,String title,View content,boolean compact) {
        ui=a.ui;this.compact=compact;
        int theme=SystemBars.dialogTheme(ui,compact);
        dialog=new Dialog(a,theme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setTitle(title);
        root=new LinearLayout(a){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                if(compact){
                    int cap=ui.dp((int)(getResources().getConfiguration().screenHeightDp*.85f));
                    if(View.MeasureSpec.getMode(heightSpec)!=View.MeasureSpec.UNSPECIFIED)
                        cap=Math.min(cap,View.MeasureSpec.getSize(heightSpec));
                    // Reserve measured chrome before giving the scroll body its
                    // weighted remainder. A WRAP_CONTENT weighted ScrollView
                    // in an AT_MOST window can consume the footer's space.
                    int desired=getPaddingTop()+getPaddingBottom();
                    for(int i=0;i<getChildCount();i++){
                        View v=getChildAt(i);
                        if(v.getVisibility()==View.GONE)continue;
                        LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)v.getLayoutParams();
                        int width=getChildMeasureSpec(widthSpec,getPaddingLeft()+getPaddingRight()+p.leftMargin+p.rightMargin,p.width);
                        int mode=p.height>0?MeasureSpec.EXACTLY:MeasureSpec.AT_MOST;
                        int requested=p.height>0?p.height:cap;
                        v.measure(width,MeasureSpec.makeMeasureSpec(Math.max(0,requested),mode));
                        desired+=v.getMeasuredHeight()+p.topMargin+p.bottomMargin;
                    }
                    heightSpec=MeasureSpec.makeMeasureSpec(Math.max(1,Math.min(cap,desired)),MeasureSpec.EXACTLY);
                }
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        root.setOrientation(LinearLayout.VERTICAL);
        root.setTag("calendar_dialog_root");
        boolean frosted = compact && android.os.Build.VERSION.SDK_INT >= 31
                && a.getWindowManager().isCrossWindowBlurEnabled();
        int glass=(ui.surface & 0x00ffffff) | (frosted ? 0xd6000000 : 0xf2000000);
        root.setBackground(compact?ui.shape(glass,SHEET_RADIUS,ui.border):new ColorDrawable(ui.bg));
        if(compact)root.setClipToOutline(true);
        root.setFocusableInTouchMode(true);
        root.setDescendantFocusability(android.view.ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        int gutter=compact?ui.dp(16):ui.pageGutter();
        LinearLayout header=ui.dialogHeader(title,a.getString(R.string.close),dialog::dismiss);
        headerRow=header;
        if(compact)ui.pad(header,16,4,4,4);
        root.addView(header,ui.box(MATCH,WRAP));
        ui.rule(root);
        View headerRule=root.getChildAt(root.getChildCount()-1);
        if(compact&&content instanceof android.widget.ScrollView){
            android.widget.ScrollView scroll=(android.widget.ScrollView)content;
            scroll.setFillViewport(false);
            if(scroll.getChildCount()>0)ui.pad(scroll.getChildAt(0),16,12,16,12);
        }
        root.addView(content,new LinearLayout.LayoutParams(MATCH,0,1));
        actions=ui.column();
        actions.setPadding(gutter,ui.dp(8),gutter,ui.dp(8));
        actions.setVisibility(View.GONE);
        root.addView(actions,ui.box(MATCH,WRAP));
        // Match the main calendar: scrollable content reaches the system
        // bars, while only the chrome and first/last rows reserve safe areas.
        // Non-scrolling forms use the same shell but keep their controls clear
        // of the overlay. Compact selection dialogs retain the bounded layout.
        final GlassFrame overlay;
        final LinearLayout footerPanel;
        final int foot=ui.dp(16);
        if(!compact){
            int originalTop=content.getPaddingTop(),originalBottom=content.getPaddingBottom();
            root.removeAllViews();
            overlay=new GlassFrame(a,ui.bg,0);
            root.addView(overlay,new LinearLayout.LayoutParams(MATCH,0,1));
            overlay.addView(content,new FrameLayout.LayoutParams(MATCH,MATCH));
            headerPanel=ui.column();headerPanel.setTag("calendar_dialog_header");
            headerPanel.addView(header,ui.box(MATCH,WRAP));
            headerPanel.addView(headerRule);
            footerPanel=ui.column();footerPanel.setTag("calendar_dialog_footer");
            footerPanel.setMinimumHeight(foot);
            footerPanel.addView(actions,ui.box(MATCH,WRAP));
            // Dimmed/blurred content must not be accidentally activated through
            // the chrome. The visible header buttons and actions stay focusable.
            blockChromeTouches(headerPanel);blockChromeTouches(footerPanel);
            overlay.panels(headerPanel,footerPanel);
            overlay.addView(headerPanel,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.TOP));
            overlay.addView(footerPanel,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.BOTTOM));
            if(content instanceof ScrollView||content instanceof ListView)
                ((ViewGroup)content).setClipToPadding(false);
            overlay.panelInsets((top,bottom)->padIfChanged(content,content.getPaddingLeft(),
                originalTop+top,content.getPaddingRight(),originalBottom+bottom));
        }else{
            overlay=null;headerPanel=null;footerPanel=null;
        }
        dialog.setContentView(root);
        Window w=dialog.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(compact?android.graphics.Color.TRANSPARENT:ui.bg));
        w.setWindowAnimations(CalendarMotion.enabled(a)?(compact?R.style.CalendarCompactMotion:R.style.CalendarFullMotion):0);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        if(compact){
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(frosted ? .28f : .44f);
            if (android.os.Build.VERSION.SDK_INT >= 31 && frosted) {
                w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                WindowManager.LayoutParams params=w.getAttributes();
                params.setBlurBehindRadius(ui.dp(GlassFrame.BLUR_DP));
                w.setAttributes(params);
            }
            w.setGravity(Gravity.CENTER);
            dialog.setCanceledOnTouchOutside(true);
        }else{
            SystemBars.configureFullscreenDialog(w,ui);
            SystemBars.listen(root,(l,t,r,b,ime)->{
                View editor=root.findFocus();
                int room=(root.getHeight()>0?root.getHeight():
                    ui.dp(a.getResources().getConfiguration().screenHeightDp))-t-Math.max(b,ime);
                // In landscape a hardware-scale numeric IME can leave too
                // little room for a title, year field and a 48dp button row.
                // Reserve the editor and actions; bring the title back as
                // soon as the user dismisses the keyboard.
                boolean shortEdit=ime>b&&room<ui.dp(205);
                header.setVisibility(shortEdit?View.GONE:View.VISIBLE);
                headerRule.setVisibility(shortEdit?View.GONE:View.VISIBLE);
                padIfChanged(actions,gutter,ui.dp(shortEdit?2:8),gutter,ui.dp(shortEdit?2:8));
                // A landscape IME should not force both 48dp actions onto
                // separate rows just because optional icons took their room.
                // Labels stay at the exact chosen type size and keep their roles.
                boolean noChrome=shortEdit&&getWidth(a)>=460;
                if(noChrome!=compactEditing&&primary!=null&&secondary!=null&&actions.getChildCount()==2){
                    compactEditing=noChrome;
                    ui.actionSymbolVisible(primary,!noChrome);
                    ui.actionSymbolVisible(secondary,!noChrome);
                    arrangePair(noChrome||pairNormallyHorizontal);
                }
                // On Android 11+ the viewport itself extends behind both
                // system bars; only the header/footer reserve those areas.
                // The keyboard is a different surface and must shrink it.
                boolean keyboard=ime>b,edge=Build.VERSION.SDK_INT>=30;
                padIfChanged(root,l,edge?0:t,r,rootBottom(b,ime));
                padIfChanged(headerPanel,0,edge?t:0,0,0);
                int safeBottom=edge&&!keyboard?b:0;
                padIfChanged(footerPanel,0,0,0,safeBottom);
                int min=safeBottom+(keyboard?0:foot);
                if(footerPanel.getMinimumHeight()!=min)footerPanel.setMinimumHeight(min);
                if(keyboard&&editor instanceof android.widget.EditText)editor.post(()->{
                    if(editor.isAttachedToWindow()&&editor.hasFocus()){
                        editor.requestRectangleOnScreen(new Rect(0,0,editor.getWidth(),editor.getHeight()),true);
                        // Scrollers can draw under the chrome. The framework's
                        // focus rectangle alone may still land behind it.
                        if(content instanceof ScrollView&&isDescendant(content,editor))
                            revealInScroll((ScrollView)content,editor);
                    }
                });
                if(BuildConfig.DEBUG&&ime>b)
                    android.util.Log.i("PersonalCalendarQA","Dialog IME roomPx="+room+" bottomInset="+ime+" compactChrome="+shortEdit);
            });
        }
    }
    // Same legacy fallback as MainActivity: Android 7 already fits the
    // navigation area, Android 8–10 use the root inset; 11+ are edge-to-edge.
    static int rootBottom(int bottom,int ime){
        if(Build.VERSION.SDK_INT>=30)return ime>bottom?ime:0;
        return Build.VERSION.SDK_INT>=26?Math.max(bottom,ime):0;
    }
    static boolean padIfChanged(View v,int l,int t,int r,int b){
        if(v.getPaddingLeft()==l&&v.getPaddingTop()==t&&v.getPaddingRight()==r&&v.getPaddingBottom()==b)
            return false;
        v.setPadding(l,t,r,b);
        return true;
    }
    // Reader actions belong in the existing measured top chrome, just
    // before Close. No lower duplicate or new panel consumes reading space.
    android.widget.ImageButton headerAction(int icon,String label,Runnable action){
        android.widget.ImageButton button=ui.icon(icon,ui.ink,label,action);
        headerRow.addView(button,headerRow.getChildCount()-1,ui.box(TOUCH,TOUCH));
        return button;
    }
    // Calculator controls are part of the measured glass panel, not a
    // second opaque form over an independently clipped result viewport.
    void pinControls(View controls){
        if(compact)throw new IllegalStateException("Pinned controls require the full dialog");
        headerPanel.addView(controls,1,ui.box(MATCH,WRAP));
    }
    static boolean canPinControls(android.content.res.Configuration config){
        return config.screenWidthDp>=360&&config.screenHeightDp>=480&&config.fontScale<=1.3f;
    }
    private static boolean isDescendant(View host,View child){
        for(android.view.ViewParent parent=child.getParent();parent!=null;parent=parent.getParent())
            if(parent==host)return true;
        return false;
    }
    static void blockChromeTouches(View panel){
        panel.setClickable(true);
        panel.setFocusable(false);
        if(Build.VERSION.SDK_INT>=26)panel.setDefaultFocusHighlightEnabled(false);
        panel.setForeground(null);
        panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private static void revealInScroll(ScrollView scroll,View editor){
        Rect bounds=new Rect();editor.getDrawingRect(bounds);
        scroll.offsetDescendantRectToMyCoords(editor,bounds);
        int top=scroll.getScrollY()+scroll.getPaddingTop();
        int bottom=scroll.getScrollY()+scroll.getHeight()-scroll.getPaddingBottom();
        int delta=bounds.bottom>bottom?bounds.bottom-bottom:bounds.top<top?bounds.top-top:0;
        if(delta!=0)scroll.scrollBy(0,delta);
    }
    private static int getWidth(MainActivity a){return a.getResources().getConfiguration().screenWidthDp;}
    TextView action(String label,Runnable run){
        actions.setVisibility(View.VISIBLE);
        TextView button=ui.dialogAction(label,true,run);
        if(actions.getChildCount()==0)primary=button;
        stackActions();
        ui.above(actions,button,actions.getChildCount()==0?0:6);
        return button;
    }
    TextView secondaryAction(String label,Runnable run){
        TextView button=ui.dialogAction(label,false,run);
        if(actions.getChildCount()==1&&primary!=null){
            secondary=button;
            pairNormallyHorizontal=fitsSideBySide(primary,secondary);
            arrangePair(pairNormallyHorizontal);
        }else{
            stackActions();ui.above(actions,button,6);
        }
        return button;
    }
    private void arrangePair(boolean horizontal){
        actions.removeAllViews();
        actions.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(horizontal){
            actions.addView(secondary,new LinearLayout.LayoutParams(0,WRAP,1));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,WRAP,1);
            p.setMarginStart(ui.dp(8));
            actions.addView(primary,p);
        }else{
            actions.addView(primary,ui.box(MATCH,WRAP));ui.above(actions,secondary,6);
        }
    }
    private boolean fitsSideBySide(TextView a,TextView b){
        int width=ui.activity.getResources().getConfiguration().screenWidthDp;
        if(compact)width=Math.min(480,width-24);
        int half=(ui.dp(width)-actions.getPaddingLeft()-actions.getPaddingRight()-ui.dp(12))/2;
        // Reserve 26dp for a 20dp glyph + gap even when callers attach
        // the vector afterward. Use actual scaled text width in landscape
        // so both buttons can remain single-line above the numeric IME.
        return fitsAction(a,half)&&fitsAction(b,half);
    }
    private boolean fitsAction(TextView view,int width){
        return view.getPaint().measureText(view.getText().toString())
            +view.getPaddingLeft()+view.getPaddingRight()+ui.dp(28)<=width;
    }
    private void stackActions(){
        if(actions.getOrientation()==LinearLayout.VERTICAL)return;
        actions.setOrientation(LinearLayout.VERTICAL);
        for(int i=0;i<actions.getChildCount();i++){
            LinearLayout.LayoutParams p=ui.box(MATCH,WRAP);
            p.topMargin=i==0?0:ui.dp(6);
            actions.getChildAt(i).setLayoutParams(p);
        }
    }
    void beforeActions(View view){
        LinearLayout footer=(LinearLayout)actions.getParent();
        footer.addView(view,footer.indexOfChild(actions),ui.box(MATCH,WRAP));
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
            ui.above(body,ui.metadata(labels[i],ui.muted),10);ui.above(body,f,4);
        }
        CalendarDialog sheet=panel(a,a.getString(R.string.reminder_time),ui.scroll(body));
        TextView error=ui.text("",BODY_SP,ui.accent);ui.above(body,error,8);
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
        ((MainActivity)ui.activity).trackCalendarDialog(dialog);
        Window w=dialog.getWindow();
        if(compact){
            int available=Math.min(ui.activity.getResources().getDisplayMetrics().widthPixels,
                ui.dp(ui.activity.getResources().getConfiguration().screenWidthDp));
            int width=Math.min(ui.dp(480),Math.max(ui.dp(1),available-ui.dp(24)));
            w.setLayout(width,WRAP);
        }else{
            SystemBars.configureFullscreenDialog(w,ui);
        }
        root.requestFocus();
        root.requestApplyInsets();
    }
    static void read(MainActivity a,String title,View content){
        new CalendarDialog(a,title,content).show();
    }
    static void message(MainActivity a,String title,String message){
        LinearLayout body=a.ui.page();
        TextView text=a.ui.text(message,Math.max(15,Math.min(CalendarUi.READING_SP,20)),a.ui.ink);
        text.setLineSpacing(a.ui.dp(2),1.12f);
        text.setTextIsSelectable(true);
        body.addView(text);
        new CalendarDialog(a,title,a.ui.scroll(body),message.length()<900&&canPinControls(a.getResources().getConfiguration())).show();
    }
    static void choose(MainActivity a,String title,String[] options,int selected,IntConsumer callback){
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog sheet=panel(a,title,ui.scroll(body));
        for(int i=0;i<options.length;i++){
            final int index=i;
            LinearLayout row=ui.actionRow();
            ui.pad(row,8,8,8,8);
            row.setMinimumHeight(ui.dp(52));
            TextView label=ui.text(options[i],CONTROL_SP,i==selected?ui.accent:ui.ink);
            row.addView(label,ui.flex());
            if(i==selected)row.addView(ui.image(R.drawable.ic_check,ui.accent),ui.box(24,24));
            row.setSelected(i==selected);
            row.setContentDescription(options[i]);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.setBackground(ui.pressed(i==selected?ui.blush:0,RADIUS_MD,0));
            ui.singleFeedback(row);
            row.setFocusable(true);
            row.setOnClickListener(v->{sheet.dismiss();callback.accept(index);});
            ui.cancelClickOnDrag(row);
            body.addView(row,ui.box(MATCH,WRAP));
            ui.rule(body);
        }
        sheet.show();
    }
}
