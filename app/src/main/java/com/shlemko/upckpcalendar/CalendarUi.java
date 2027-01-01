package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class CalendarUi {
    static final int MATCH = -1, WRAP = -2;
    static final int TOUCH=48, ICON=24, CONTROL_SP=16, SECTION_SP=18;
    static final int READING_SP=18, META_SP=14, TITLE_SP=22, ROW_HEIGHT=52, CARD_RADIUS=14, FIELD_RADIUS=12;
    static final int XS=4, SM=8, MD=12, LG=16, XL=20;
    // Single type and corner scale: every screen draws from these, never from literals.
    static final int BODY_SP=15, SMALL_SP=13, FEAST_TITLE_SP=21, DATE_TITLE_SP=31;
    static final int RADIUS_SM=8, RADIUS_MD=FIELD_RADIUS, SHEET_RADIUS=20, PILL_RADIUS=24;
    static final int WINE = 0xff602b3a, GOLD = 0xffc9ad83, PAPER = 0xfff4ebdb;
    final Activity activity;
    final boolean dark, black;
    final int bg, surface, ink, muted, border, blush;
    int accent;
    private static Typeface book,bookBold;
    static Typeface MEDIUM;
    Typeface readingFont(){return book;}
    private static final Typeface CONTROL_FONT=Typeface.create("sans-serif",Typeface.NORMAL);
    Typeface controlFont(){return CONTROL_FONT;}

    CalendarUi(Activity activity) {
        this.activity = activity;
        dark = UiTheme.isDark(activity);
        black = CalendarPreferences.theme(activity) == 3;
        if (book == null) {
            book=Typeface.createFromAsset(activity.getAssets(),"fonts/NotoSerif-Regular.ttf");
            bookBold=Typeface.createFromAsset(activity.getAssets(),"fonts/NotoSerif-Bold.ttf");
            MEDIUM=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        }
        bg = black ? Color.BLACK : Color.parseColor(ThemeTokens.background(dark));
        surface = black ? 0xff100e10 : Color.parseColor(ThemeTokens.surface(dark));
        ink = Color.parseColor(ThemeTokens.ink(dark));
        muted = Color.parseColor(ThemeTokens.subtle(dark));
        accent = Color.parseColor(ThemeTokens.accent(dark));
        border = Color.parseColor(ThemeTokens.border(dark));
        blush = Color.parseColor(ThemeTokens.badge(dark));
    }
    TextView screenTitle(String label){
        TextView v=text(label,TITLE_SP,ink);
        v.setTypeface(MEDIUM);
        if(Build.VERSION.SDK_INT>=28)v.setAccessibilityHeading(true);
        return v;
    }
    TextView metadata(String label,int color){return text(label,META_SP,color);}
    TextView body(CharSequence label,int color){return text(label,BODY_SP,color);}
    // Use the selected absolute day, including its own style and both years at New Year.
    static void dayHeader(MainActivity a,LinearLayout page,ChurchDate day){
        dayHeader(a,page,day,false);
    }
    static void dayHeader(MainActivity a,LinearLayout page,ChurchDate day,boolean livesBelow){
        CalendarUi ui=a.ui;
        boolean same=java.util.Arrays.equals(day.civil,day.old);
        boolean churchFirst=CalendarPreferences.churchFirst(a);
        page.addView(ui.sectionLabel(day.weekday()));
        String main=CalendarPreferences.dateLabel(a,day,same||churchFirst);
        ui.above(page,ui.body(main+" · "+ChurchDate.full(day.primaryDate(churchFirst),day.locale),ui.ink),4);
        if(!same)ui.above(page,ui.metadata(CalendarPreferences.dateLabel(a,day,!churchFirst)+" · "+
                ChurchDate.full(day.secondaryDate(churchFirst),day.locale),ui.muted),3);
        CalendarData.Day record=day.record(a.data);
        if(!day.movable().isEmpty()||!record.feast.isEmpty()||CommemorationUi.pairedFixed(day))
            for(String title:CommemorationUi.titles(day,record)){
                if(livesBelow){
                    String raw=title.equals(CommemorationUi.qualifiedMoving(day))?CommemorationUi.movingTitle(day):
                            (record.feast.isEmpty()?CommemorationUi.fixedSaint(day):record.feast);
                    if(LifeLinks.find(a,day,raw)!=null)continue;
                }
                ui.above(page,ui.body(title,ui.ink),6);
            }
    }

    boolean psalterLink(MainActivity a,LinearLayout page,ChurchDate date,boolean en){
        page.addView(link(R.drawable.ic_book,en?"Psalter":"Псалтир","",()->PsalterReader.show(a,date)));
        return true;
    }
    LinearLayout supplement(LinearLayout page,boolean en){
        LinearLayout more=column();
        more.setVisibility(View.GONE);
        String label=en?"More about this day":"Докладніше про день";
        TextView toggle=button(label,()->{});
        toggle.setOnClickListener(v->{
            boolean expand=more.getVisibility()!=View.VISIBLE;
            more.setVisibility(expand?View.VISIBLE:View.GONE);
            toggle.setText(expand?(en?"Show less":"Згорнути"):label);
        });
        above(page,toggle,12);
        page.addView(more);
        return more;
    }
    TextView sectionLabel(String label){TextView v=text(label,BODY_SP,accent);v.setTypeface(MEDIUM);return v;}
    void card(View v){v.setBackground(shape(surface,CARD_RADIUS,border));}
    void rowMetrics(LinearLayout row){pad(row,0,SM,0,SM);row.setMinimumHeight(dp(ROW_HEIGHT));}
    int dp(float n) { return Math.round(activity.getResources().getDisplayMetrics().density * n); }
    private int length(int n) { return n < 0 ? n : dp(n); }
    LinearLayout.LayoutParams box(int width, int height) { return new LinearLayout.LayoutParams(length(width), length(height)); }
    LinearLayout.LayoutParams flex() { return new LinearLayout.LayoutParams(0, WRAP, 1); }
    void pad(View v, int l, int t, int r, int b) { v.setPadding(dp(l), dp(t), dp(r), dp(b)); }
    void above(LinearLayout into, View child, int top) {
        LinearLayout.LayoutParams params = box(MATCH, WRAP);
        params.topMargin = dp(top);
        into.addView(child, params);
    }
    LinearLayout column() {
        LinearLayout v = new LinearLayout(activity);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }
    LinearLayout row() {
        LinearLayout v = new LinearLayout(activity);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    /** A row is one action with a spoken role, even when it contains a
     * heading, supporting text, and a purely decorative icon. */
    LinearLayout actionRow(){
        LinearLayout row=new LinearLayout(activity){
            @Override public CharSequence getAccessibilityClassName(){
                return android.widget.Button.class.getName();
            }
        };
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        if(Build.VERSION.SDK_INT>=28)row.setScreenReaderFocusable(true);
        return row;
    }
    int pageGutter(){
        int width = activity.getResources().getConfiguration().screenWidthDp;
        return dp(Math.max(width < 360 ? 14 : 20, (width - 640) / 2));
    }
    LinearLayout page() {
        LinearLayout v = column();
        int gutter=pageGutter();
        v.setPadding(gutter,dp(SM),gutter,dp(SM+XS));
        return v;
    }
    ScrollView scroll(LinearLayout body) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        scroll.addView(body);
        return scroll;
    }
    TextView text(CharSequence value, float size, int color) {
        TextView v = new TextView(activity);
        typography(v,value,size,color);
        return v;
    }
    private void typography(TextView v,CharSequence value,float size,int color){
        v.setTypeface(controlFont());
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setIncludeFontPadding(true);
        if (Build.VERSION.SDK_INT >= 28) v.setFallbackLineSpacing(true);
        v.setLineSpacing(dp(1), 1.04f);
    }
    TextView serif(String value, float size, int color) {
        TextView v = text(value, size, color);
        v.setTypeface(book);
        return v;
    }
    void balance(TextView v){
        if(Build.VERSION.SDK_INT>=29)v.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
    }
    TextView editorialTitle(String label,float size,int color){
        TextView v=text(label,size,color);
        v.setTypeface(bookBold);
        v.setLetterSpacing(-.012f);
        balance(v);
        v.setLineSpacing(dp(2),1.08f);
        if(Build.VERSION.SDK_INT>=28)v.setAccessibilityHeading(true);
        return v;
    }
    LinearLayout dialogHeader(String title,String closeLabel,Runnable close){
        LinearLayout header=row();
        int gutter=pageGutter();
        header.setPadding(gutter,dp(4),Math.max(dp(8),gutter-dp(12)),dp(4));
        TextView heading=text(title,SECTION_SP,ink);
        heading.setTypeface(MEDIUM);
        balance(heading);
        if(Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        header.addView(heading,flex());
        header.addView(icon(R.drawable.ic_close,ink,closeLabel,close),box(TOUCH,TOUCH));
        return header;
    }
    TextView reading(String value,float size,int color){
        TextView v=serif(value,size,color);
        v.setLineSpacing(dp(2),1.16f);
        return v;
    }
    android.widget.EditText field(){
        android.widget.EditText v=new android.widget.EditText(activity);
        styleField(v);
        return v;
    }
    void styleField(android.widget.EditText v){
        v.setTypeface(controlFont());
        v.setTextSize(CONTROL_SP);
        v.setTextColor(ink);
        v.setHintTextColor(muted);
        v.setSingleLine(true);
        StateListDrawable field=new StateListDrawable();
        field.addState(new int[]{android.R.attr.state_focused,android.R.attr.state_enabled},
                shape(surface,FIELD_RADIUS,accent));
        field.addState(new int[]{},shape(surface,FIELD_RADIUS,Color.parseColor(ThemeTokens.controlOutline(dark))));
        v.setBackground(field);
        singleFeedback(v);
        pad(v,10,6,10,6);
        // setSingleLine/setInputType may change TextView line constraints; retain a View-level touch minimum.
        v.setMinimumHeight(dp(TOUCH));v.setMinHeight(dp(TOUCH));
    }
    android.widget.Spinner selector(String[] labels,int selected,String description){
        android.widget.Spinner spinner=new android.widget.Spinner(activity,android.widget.Spinner.MODE_DROPDOWN);
        android.widget.ArrayAdapter<String> adapter=new android.widget.ArrayAdapter<String>(activity,android.R.layout.simple_spinner_item,labels){
            @Override public View getView(int position,View convert,android.view.ViewGroup parent){
                TextView t=text(getItem(position),CONTROL_SP,ink);
                t.setGravity(Gravity.CENTER_VERTICAL);pad(t,10,8,36,8);
                return t;
            }
            @Override public View getDropDownView(int position,View convert,android.view.ViewGroup parent){
                TextView t=text(getItem(position),CONTROL_SP,ink);
                boolean current=position==spinner.getSelectedItemPosition();
                t.setSelected(current);t.setMinHeight(dp(TOUCH));
                if(current){
                    t.setTextColor(accent);
                    Drawable mark=activity.getDrawable(R.drawable.ic_check).mutate();
                    mark.setTint(accent);mark.setBounds(0,0,dp(20),dp(20));
                    t.setCompoundDrawablePadding(dp(8));
                    t.setCompoundDrawablesRelative(null,null,mark,null);
                }
                // Let the popup list own its single pressed feedback.
                singleFeedback(t);
                t.setGravity(Gravity.CENTER_VERTICAL);pad(t,12,8,12,8);
                return t;
            }
        };
        spinner.setAdapter(adapter);spinner.setSelection(selected);
        spinner.setContentDescription(description);spinner.setMinimumHeight(dp(TOUCH));
        spinner.setPopupBackgroundDrawable(shape(surface,RADIUS_MD,border));
        Drawable arrow=activity.getDrawable(R.drawable.ic_chevron_down).mutate();
        arrow.setTint(ink);
        android.graphics.drawable.LayerDrawable field=new android.graphics.drawable.LayerDrawable(
            new Drawable[]{pressed(surface,FIELD_RADIUS,Color.parseColor(ThemeTokens.controlOutline(dark))),arrow});
        field.setLayerSize(1,dp(20),dp(20));
        field.setLayerInsetEnd(1,dp(10));
        field.setLayerGravity(1,Gravity.END|Gravity.CENTER_VERTICAL);
        spinner.setBackground(field);
        singleFeedback(spinner);
        return spinner;
    }
    CalendarToggle toggle(String title,String hint,boolean checked){
        return toggle(0,title,hint,checked);
    }
    CalendarToggle toggle(int symbol,String title,String hint,boolean checked){
        return new CalendarToggle(this,symbol,title,hint,checked);
    }
    TextView small(String value, int color) {
        TextView v = text(value, SMALL_SP, color);
        v.setTypeface(MEDIUM);
        v.setLetterSpacing(0.025f);
        return v;
    }
    GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        if (stroke != Color.TRANSPARENT) d.setStroke(dp(1), stroke);
        return d;
    }
    Drawable pressed(int fill, int radius, int stroke) {
        return pressed(fill,radius,stroke,fill==WINE?GOLD:accent);
    }
    private Drawable pressed(int fill,int radius,int stroke,int focusedStroke){
        int down=ControlPressColors.pressed(fill,accent);
        int hover=ControlPressColors.hovered(fill,accent);
        StateListDrawable states=new StateListDrawable();
        // One shape per state, always with the same rounded geometry. Filled
        // controls darken their own colour; transparent ones have one subtle
        // accent shape. Never stack a ripple or grey framework overlay.
        states.addState(new int[]{-android.R.attr.state_enabled},shape(fill,radius,stroke));
        states.addState(new int[]{android.R.attr.state_pressed,android.R.attr.state_focused},shape(down,radius,focusedStroke));
        states.addState(new int[]{android.R.attr.state_pressed},shape(down,radius,stroke));
        states.addState(new int[]{android.R.attr.state_hovered,android.R.attr.state_focused},shape(hover,radius,focusedStroke));
        states.addState(new int[]{android.R.attr.state_focused},shape(fill,radius,focusedStroke));
        states.addState(new int[]{android.R.attr.state_hovered},shape(hover,radius,stroke));
        states.addState(new int[]{},shape(fill,radius,stroke));
        states.setEnterFadeDuration(0);states.setExitFadeDuration(0);
        return states;
    }
    // Custom controls already draw their own keyboard focus outline.
    // Remove the framework's automatic focus overlay and any inherited
    // foreground ripple so there is exactly one visual feedback layer.
    void singleFeedback(View v){
        if(Build.VERSION.SDK_INT>=26)v.setDefaultFocusHighlightEnabled(false);
        v.setForeground(null);
    }
    ImageView image(int resource, int color) {
        ImageView v = new ImageView(activity);
        v.setImageResource(resource);
        if (color != 0) v.setImageTintList(ColorStateList.valueOf(color));
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }
    // Identical hit areas and drag cancellation for day, month and prayer turns.
    ImageButton turnArrow(boolean forward,String label,Runnable turn){
        ImageButton arrow=icon(forward?R.drawable.ic_right:R.drawable.ic_left,ink,label,
            ()->{if(turn!=null)turn.run();});
        if(turn==null){arrow.setEnabled(false);arrow.setAlpha(.38f);}
        return arrow;
    }
    LinearLayout pageControls(String tag,String previousLabel,Runnable previous,
                              String centerLabel,Runnable center,String nextLabel,Runnable next){
        LinearLayout row=row();row.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton left=turnArrow(false,previousLabel,previous);
        ImageButton right=turnArrow(true,nextLabel,next);
        TextView middle=button(centerLabel,center);
        middle.setBackground(pressed(0,PILL_RADIUS,0));singleFeedback(middle);
        left.setTag(tag+"_previous");middle.setTag(tag+"_center");right.setTag(tag+"_next");
        row.addView(left,box(TOUCH,TOUCH));row.addView(middle,flex());row.addView(right,box(TOUCH,TOUCH));
        return row;
    }
    ImageButton icon(int resource, int color, String description, Runnable click) {
        ImageButton b = new ImageButton(activity);
        b.setImageResource(resource);
        b.setImageTintList(ColorStateList.valueOf(color));
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int inset=(TOUCH-ICON)/2;
        pad(b,inset,inset,inset,inset);
        b.setMinimumWidth(dp(TOUCH)); b.setMinimumHeight(dp(TOUCH));
        b.setContentDescription(description);
        if(Build.VERSION.SDK_INT>=26 && !description.isEmpty()) b.setTooltipText(description);
        b.setBackground(pressed(0, PILL_RADIUS, 0));
        singleFeedback(b);
        b.setOnClickListener(v -> click.run());
        cancelClickOnDrag(b);
        b.setFocusable(true);
        return b;
    }
    /** A gesture that moves past touch slop cancels the pending click,
     * even when it ends inside the same wide button or menu row.
     * Normal taps return false to the platform, so native performClick,
     * keyboard and accessibility activation are unchanged. */
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    void cancelClickOnDrag(View button){
        button.setOnTouchListener(new View.OnTouchListener(){
            final int slop=android.view.ViewConfiguration.get(activity).getScaledTouchSlop();
            float x,y;
            boolean dragged;
            public boolean onTouch(View view,android.view.MotionEvent e){
                int action=e.getActionMasked();
                if(action==android.view.MotionEvent.ACTION_DOWN){
                    x=e.getRawX();y=e.getRawY();dragged=false;return false;
                }
                if(action==android.view.MotionEvent.ACTION_CANCEL){dragged=false;return false;}
                if(dragged){if(action==android.view.MotionEvent.ACTION_UP)dragged=false;return true;}
                if(action==android.view.MotionEvent.ACTION_POINTER_DOWN||
                    (action==android.view.MotionEvent.ACTION_MOVE||action==android.view.MotionEvent.ACTION_UP)
                    && Math.hypot(e.getRawX()-x,e.getRawY()-y)>slop){
                    android.view.MotionEvent cancel=android.view.MotionEvent.obtain(e);
                    cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                    view.onTouchEvent(cancel);cancel.recycle();
                    dragged=action!=android.view.MotionEvent.ACTION_UP;
                    return true;
                }
                return false;
            }
        });
    }
    private final class ActionText extends TextView {
        private Drawable symbol;
        ActionText(){super(CalendarUi.this.activity);}
        void symbol(Drawable value){symbol=value;showSymbol(true);}
        void showSymbol(boolean visible){
            Drawable current=visible?symbol:null;
            if(getCompoundDrawablesRelative()[0]==current)return;
            setCompoundDrawablesRelative(current,null,null,null);
            if(current==null)setPaddingRelative(dp(12),getPaddingTop(),dp(12),getPaddingBottom());
        }
        @Override public CharSequence getAccessibilityClassName(){return android.widget.Button.class.getName();}
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            Drawable start=getCompoundDrawablesRelative()[0];
            if(start!=null){
                // Android anchors compound icons at the padding. Center the
                // icon and a short label together, without shrinking the text
                // or changing the actual accessible label.
                int inset=dp(12);
                if(MeasureSpec.getMode(widthSpec)==MeasureSpec.EXACTLY){
                    int run=(int)Math.ceil(getPaint().measureText(getText().toString()))
                        +start.getBounds().width()+getCompoundDrawablePadding()+dp(2);
                    inset=Math.max(inset,(MeasureSpec.getSize(widthSpec)-run)/2);
                }
                if(getPaddingStart()!=inset||getPaddingEnd()!=inset)
                    setPaddingRelative(inset,getPaddingTop(),inset,getPaddingBottom());
            }
            super.onMeasure(widthSpec,heightSpec);
        }
    }
    TextView button(String label, Runnable click) {
        TextView b=new ActionText();
        typography(b,label,CONTROL_SP,accent);
        b.setTypeface(MEDIUM);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(TOUCH));
        b.setMinimumHeight(dp(TOUCH));
        pad(b, 10, 4, 10, 4);
        b.setBackground(pressed(blush, RADIUS_MD, 0));
        singleFeedback(b);
        b.setFocusable(true);
        b.setOnClickListener(v -> click.run());
        cancelClickOnDrag(b);
        return b;
    }
    TextView dialogAction(String label,boolean primary,Runnable click){
        TextView b=button(label,click);
        if(!primary){
            b.setBackground(pressed(surface,RADIUS_MD,Color.parseColor(ThemeTokens.controlOutline(dark))));
            return b;
        }
        int fill=Color.parseColor(ThemeTokens.actionFill(dark));
        int foreground=Color.parseColor(ThemeTokens.actionInk(dark));
        b.setTextColor(foreground);
        // Contrast and focus remain on the same rounded button. The fill
        // itself darkens rather than gaining a second feedback overlay.
        b.setBackground(pressed(fill,RADIUS_MD,Color.TRANSPARENT,foreground));
        return b;
    }
    void buttonSymbol(TextView button,int resource,int color){
        Drawable icon=activity.getDrawable(resource).mutate();
        icon.setBounds(0,0,dp(20),dp(20));icon.setTint(color);
        if(button instanceof ActionText)((ActionText)button).symbol(icon);
        else button.setCompoundDrawablesRelative(icon,null,null,null);
        button.setCompoundDrawablePadding(dp(6));
    }
    void actionSymbolVisible(TextView button,boolean visible){
        if(button instanceof ActionText)((ActionText)button).showSymbol(visible);
    }
    void rule(LinearLayout parent) {
        View line = new View(activity);
        line.setBackgroundColor(border);
        parent.addView(line, new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(.75f))));
    }
    void heading(LinearLayout parent, String title) {
        TextView h = text(title, SECTION_SP, ink);
        h.setTypeface(MEDIUM);
        if (Build.VERSION.SDK_INT >= 28) h.setAccessibilityHeading(true);
        above(parent, h, 14);
    }
    LinearLayout link(int symbol, String title, String detail, Runnable action) {
        LinearLayout row = actionRow();
        rowMetrics(row);
        if (symbol != 0) {
            row.addView(image(symbol, accent), box(ICON,ICON));
        }
        LinearLayout words = column();
        pad(words, symbol == 0 ? 0 : 10, 0, 8, 0);
        TextView label = text(title, CONTROL_SP, ink);
        balance(label);
        words.addView(label);
        if (!detail.isEmpty()) above(words, metadata(detail,muted), 3);
        row.addView(words, flex());
        row.addView(image(R.drawable.ic_right, muted), box(18,18));
        row.setBackground(pressed(0, RADIUS_SM, 0));
        singleFeedback(row);
        row.setFocusable(true);
        row.setOnClickListener(v -> action.run());
        cancelClickOnDrag(row);
        return row;
    }
}
