package com.shlemko.upckpcalendar;

import android.graphics.*;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class MonthPage {
    private static final String[] WEEK={"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
    private final MainActivity a;
    private final CalendarUi ui;
    private final int year,month,start;
    private final int minGridWidth;
    private GridViewport viewport;
    private final android.util.SparseArray<LinearLayout> dates=new android.util.SparseArray<>();
    private LinearLayout preview;
    MonthPage(MainActivity a) {
        this.a=a; ui=a.ui;
        float dateWidth=ui.text("30",SECTION_SP,ui.ink).getPaint().measureText("30");
        float weekdayWidth=0;
        for(String label:new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun","Пн","Вт","Ср","Чт","Пт","Сб","Нд"})
            weekdayWidth=Math.max(weekdayWidth,ui.text(label,META_SP,ui.ink).getPaint().measureText(label));
        // Round each target independently. Seven rounded columns can
        // otherwise exceed a grid rounded only once at fractional densities.
        minGridWidth=7*Math.max(ui.dp(TOUCH),(int)Math.ceil(Math.max(dateWidth,weekdayWidth))+ui.dp(8));
        int[] civil=CalendarMath.fromJulianDayGregorian(a.monthAnchor);
        year=civil[0];month=civil[1];start=CalendarMath.gregorianToJdn(year,month,1);
    }
    View build() {
        LinearLayout page=ui.page();
        int width=a.getResources().getConfiguration().screenWidthDp;
        int gutter=Math.min(ui.dp(20),Math.max(ui.dp(4),(ui.dp(width)-minGridWidth)/2));
        if(width<384) page.setPadding(gutter,ui.dp(8),gutter,ui.dp(22));
        LinearLayout title=ui.row();
        TextView heading=ui.screenTitle(monthNames()[month-1]+" "+year);
        heading.setGravity(Gravity.CENTER_VERTICAL); heading.setMinimumHeight(ui.dp(48));
        heading.setContentDescription(a.getString(R.string.month_year)+", "+heading.getText());
        android.graphics.drawable.Drawable arrow=a.getDrawable(R.drawable.ic_chevron_down).mutate();
        arrow.setTint(ui.accent);arrow.setBounds(0,0,ui.dp(20),ui.dp(20));
        heading.setCompoundDrawablesRelative(null,null,arrow,null);
        heading.setCompoundDrawablePadding(ui.dp(6));ui.balance(heading);
        heading.setBackground(ui.pressed(0,RADIUS_SM,0));ui.singleFeedback(heading);
        heading.setFocusable(true); heading.setOnClickListener(v->picker());ui.cancelClickOnDrag(heading);
        title.addView(heading,ui.flex());
        title.addView(ui.turnArrow(false,a.getString(R.string.previous_month),
                start>DateNavigation.MIN?()->a.turnMonth(-1):null),ui.box(TOUCH,TOUCH));
        title.addView(ui.turnArrow(true,a.getString(R.string.next_month),
                start+MonthGrid.daysInMonth(year,month)<=DateNavigation.MAX?()->a.turnMonth(1):null),ui.box(TOUCH,TOUCH));
        page.addView(title);
        viewport=new GridViewport();
        LinearLayout grid=viewport.grid;
        grid.setId(R.id.month_grid);
        LinearLayout weekhead=ui.row();
        for(int i=0;i<7;i++) {
            TextView header=ui.text((ChurchDate.language.getLanguage().equals("en")?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}[i]:WEEK[i]),META_SP,i==6?ui.accent:ui.muted);
            header.setGravity(Gravity.CENTER);ui.pad(header,0,8,0,8);weekhead.addView(header,cellParams(WRAP));
        }
        grid.addView(weekhead);ui.rule(grid);
        int[] cells=MonthGrid.days(year,month);
        int today=ChurchDate.today();
        ArrayList<ChurchDate> feasts=new ArrayList<>();
        for(int r=0;r<cells.length;r+=7) {
            if(r>0 && cells[r]==0)break;
            LinearLayout row=ui.row();
            for(int i=0;i<7;i++) {
                int d=cells[r+i];
                if(d==0) {
                    // A plain View with wrap_content can take the entire height offered by a ScrollView.
                    row.addView(new Space(a),cellParams(0));
                    continue;
                }
                if(!CalendarMath.supported(start+d-1)){row.addView(new Space(a),cellParams(0));continue;}
                ChurchDate day=new ChurchDate(start+d-1);
                if(!day.movable().isEmpty()||!day.record(a.data).feast.isEmpty())feasts.add(day);
                row.addView(cell(day,today),cellParams(WRAP));
            }
            grid.addView(row);ui.rule(grid);
        }
        page.addView(viewport,ui.box(MATCH,WRAP));
        preview=ui.actionRow();preview.setOrientation(LinearLayout.VERTICAL);ui.pad(preview,14,9,14,5);
        preview.setBackground(ui.pressed(ui.surface,CARD_RADIUS,ui.border));ui.singleFeedback(preview);
        preview.setTag("month_preview");
        preview.setOnClickListener(v->a.selectDay(a.monthAnchor));ui.cancelClickOnDrag(preview);
        updatePreview();
        ui.above(page,preview,10);
        page.addView(ui.link(R.drawable.ic_info,a.getString(R.string.legend),"",()->CalendarDialog.message(a,a.getString(R.string.legend),a.getString(R.string.legend_text))));
        page.addView(ui.link(R.drawable.ic_calculator,a.getString(R.string.feast_calculator),"",()->InfoPages.pascha(a,year)));
        boolean en=ChurchDate.language.getLanguage().equals("en");
        page.addView(ui.link(R.drawable.ic_month,en?"Year overview":"Огляд року",en?"Weeks, fasts, styles and ICS":"Тижні, пости, стилі та ICS",()->YearOverview.show(a)));
        page.addView(ui.link(R.drawable.ic_print,en?"Calendar for printing":"Календар для друку",en?"Year or month · PDF":"Рік або місяць · PDF",()->CalendarPrint.show(a,a.monthAnchor)));
        if(!feasts.isEmpty())ui.heading(page,a.getString(R.string.month_feasts));
        for(ChurchDate day:feasts) {
            String feast=String.join("\n",CommemorationUi.titles(day,day.record(a.data)));
            page.addView(ui.link(0,feast,ChurchDate.format(day.civil)+" · "+day.weekday(),()->a.selectDay(day.jdn)));
            ui.rule(page);
        }
        return ui.scroll(page);
    }
    private void updatePreview(){
        ChurchDate selected=new ChurchDate(a.monthAnchor);
        preview.removeAllViews();
        TextView previewDate=ui.metadata(selected.weekday()+" · "+CalendarPreferences.datePair(a,selected,false),ui.accent);
        previewDate.setContentDescription(selected.weekday()+", "+CalendarPreferences.datePair(a,selected,true));
        preview.addView(previewDate);
        CalendarData.Day selectedRecord=selected.record(a.data);
        for(String name:CommemorationUi.titles(selected,selectedRecord))
            ui.above(preview,ui.editorialTitle(name,CalendarUi.SECTION_SP,ui.ink),4);
        LinearLayout action=ui.row();action.setMinimumHeight(ui.dp(TOUCH));
        TextView open=ui.text(a.getString(R.string.open_day),CONTROL_SP,ui.accent);
        open.setTypeface(CalendarUi.MEDIUM);
        action.addView(open,ui.flex());action.addView(ui.image(R.drawable.ic_right,ui.accent),ui.box(18,18));
        preview.addView(action,ui.box(MATCH,WRAP));
    }
    // Keep the live grid, focus, touch targets and both scroll positions.
    boolean select(int jdn){
        LinearLayout old=dates.get(a.monthAnchor),next=dates.get(jdn);
        if(old==null||next==null)return false;
        if(old==next){viewport.revealSelected();return true;}
        ChurchDate day=new ChurchDate(jdn);
        if(CalendarPreferences.readBoolean(a.prefs,"seasonal",false)&&
            DayAppearance.accent(day,ui.dark,Color.parseColor(ThemeTokens.accent(ui.dark)))!=ui.accent)return false;
        ChurchDate previous=new ChurchDate(a.monthAnchor);
        a.monthAnchor=jdn;
        int today=ChurchDate.today();
        style(old,previous,today);style(next,day,today);
        viewport.revealSelected();
        updatePreview();CalendarMotion.results(preview);
        return true;
    }
    private void style(LinearLayout v,ChurchDate d,int today){
        boolean selected=d.jdn==a.monthAnchor,current=d.jdn==today,great=DayAppearance.great(d);
        v.setSelected(selected);
        v.setBackground(ui.pressed(selected?WINE:0,RADIUS_MD,current?(selected?GOLD:ui.accent):0));
        ((TextView)v.getChildAt(0)).setTextColor(selected?PAPER:great||Math.floorMod(d.jdn,7)==6?ui.accent:ui.ink);
        if(v.getChildCount()==3)((TextView)v.getChildAt(1)).setTextColor(selected?PAPER:ui.muted);
        Marks marks=(Marks)v.getChildAt(v.getChildCount()-1);
        marks.gold=selected||ui.dark?GOLD:0xff825718;marks.ink=selected?PAPER:ui.muted;marks.invalidate();
    }
    private LinearLayout.LayoutParams cellParams(int height) {
        return new LinearLayout.LayoutParams(0,height,1);
    }
    /** Base narrow mode on the *measured* content area, after insets,
     * split-screen and page padding. Only an overflowing grid owns pans. */
    private final class GridViewport extends HorizontalScrollView {
        private int available;
        final LinearLayout grid;
        GridViewport(){
            super(a);
            // MainActivity restores the offset posted after first measure.
            setId(R.id.narrow_month);
            setSaveEnabled(false);
            setFocusable(false);
            setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
            grid=new LinearLayout(a){
                @Override protected void onMeasure(int widthSpec,int heightSpec){
                    super.onMeasure(MeasureSpec.makeMeasureSpec(Math.max(minGridWidth,available),MeasureSpec.EXACTLY),heightSpec);
                }
            };
            grid.setOrientation(LinearLayout.VERTICAL);
            addView(grid,new FrameLayout.LayoutParams(WRAP,WRAP));
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            available=MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight();
            boolean narrow=available<minGridWidth;
            int id=narrow?R.id.narrow_month:View.NO_ID;
            if(getId()!=id)setId(id);
            if(isHorizontalScrollBarEnabled()!=narrow)setHorizontalScrollBarEnabled(narrow);
            super.onMeasure(widthSpec,heightSpec);
        }
        @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e){
            return available<minGridWidth&&super.onInterceptTouchEvent(e);
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            super.onLayout(changed,l,t,r,b);
            if(changed)revealSelected();
        }
        void revealSelected(){
            View selected=dates.get(a.monthAnchor);
            if(selected==null||getWidth()==0||available>=minGridWidth)return;
            int left=selected.getLeft(),right=selected.getRight();
            if(left<getScrollX())scrollTo(left,0);
            else if(right>getScrollX()+available)scrollTo(right-available,0);
        }
    }
    private View cell(ChurchDate d,int today) {
        LinearLayout v=ui.actionRow();v.setOrientation(LinearLayout.VERTICAL);v.setGravity(Gravity.CENTER);ui.pad(v,0,4,0,3);v.setMinimumHeight(ui.dp(52));
        boolean selected=d.jdn==a.monthAnchor, current=d.jdn==today, great=DayAppearance.great(d);
        int ink=selected?PAPER:great||Math.floorMod(d.jdn,7)==6?ui.accent:ui.ink;
        v.setBackground(ui.pressed(selected?WINE:0,RADIUS_MD,current?(selected?GOLD:ui.accent):0));ui.singleFeedback(v);
        v.addView(ui.text(String.valueOf(d.civil[2]),SECTION_SP,ink),ui.box(WRAP,WRAP));
        if(d.old[2]!=d.civil[2] || d.old[1]!=d.civil[1]) v.addView(ui.text(String.valueOf(d.old[2]),SMALL_SP,selected?PAPER:ui.muted),ui.box(WRAP,WRAP));
        v.addView(new Marks(a,ui,great,false,false,selected),ui.box(26,6));
        for(int i=0;i<v.getChildCount();i++)v.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        v.setContentDescription(d.weekday()+", "+ChurchDate.full(d.civil)+", "+CalendarPreferences.label(a)+", "+ChurchDate.full(d.old)
            +(current?", "+a.getString(R.string.today):"")+(great?", "+a.getString(R.string.great_feast):""));
        ui.cancelClickOnDrag(v);
        dates.put(d.jdn,v);v.setTag("month_day_"+d.civil[2]);v.setFocusable(true);v.setSelected(selected);v.setOnClickListener(view->{if(view.isAttachedToWindow())a.previewMonthDay(d.jdn);});
        return v;
    }
    private static final class Marks extends View {
        final boolean great,fast,free;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path diamond=new Path();
        int gold,ink;
        Marks(MainActivity a,CalendarUi ui,boolean great,boolean fast,boolean free,boolean selected) {
            super(a);this.great=great;this.fast=fast;this.free=free;
            gold=selected||ui.dark?GOLD:0xff825718;ink=selected?PAPER:ui.muted;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c) {
            float density=getResources().getDisplayMetrics().density;c.save();
            c.translate(getWidth()/2f,getHeight()/2f);c.scale(density,density);
            if(great) {
                float x=fast||free?-5:0;diamond.rewind();diamond.moveTo(x,-2.6f);diamond.lineTo(x+2.6f,0);
                diamond.lineTo(x,2.6f);diamond.lineTo(x-2.6f,0);diamond.close();
                paint.setColor(gold);c.drawPath(diamond,paint);
            }
            float x=great?4:0;paint.setColor(ink);
            if(fast)c.drawRoundRect(x-3.5f,-.85f,x+3.5f,.85f,1,1,paint);
            if(free){c.drawCircle(x-2.3f,0,1.2f,paint);c.drawCircle(x+2.3f,0,1.2f,paint);}
            c.restore();
        }
    }
    private String[] monthNames() { return ChurchDate.language.getLanguage().equals("en") ? java.util.Arrays.copyOf(new java.text.DateFormatSymbols(java.util.Locale.ENGLISH).getMonths(),12) : ChurchDate.MONTH_NAMES; }
    private void picker() { DateNavigation.show(a,a.monthAnchor,true); }
}
