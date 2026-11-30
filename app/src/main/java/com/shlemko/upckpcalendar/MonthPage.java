package com.shlemko.upckpcalendar;

import android.app.AlertDialog;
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
    private final boolean fixedCellWidth;
    MonthPage(MainActivity a) {
        this.a=a; ui=a.ui;
        fixedCellWidth = a.getResources().getConfiguration().screenWidthDp < 344;
        int[] civil=CalendarMath.fromJulianDayGregorian(a.monthAnchor);
        year=civil[0];month=civil[1];start=CalendarMath.gregorianToJdn(year,month,1);
    }
    View build() {
        LinearLayout page=ui.page();
        int width=a.getResources().getConfiguration().screenWidthDp;
        int gutter=Math.min(ui.dp(20),Math.max(ui.dp(4),(ui.dp(width)-ui.dp(336))/2));
        if(width<384) page.setPadding(gutter,ui.dp(8),gutter,ui.dp(22));
        LinearLayout title=ui.row();
        TextView heading=ui.serif(monthNames()[month-1]+" "+year,26,ui.ink);
        heading.setGravity(Gravity.CENTER_VERTICAL); heading.setMinimumHeight(ui.dp(48));
        heading.setContentDescription(a.getString(R.string.month_year)+", "+heading.getText());
        heading.setFocusable(true); heading.setOnClickListener(v->picker());
        title.addView(heading,ui.flex());
        title.addView(ui.icon(R.drawable.ic_left,ui.ink,a.getString(R.string.previous_month),()->a.turnMonth(-1)),ui.box(48,48));
        title.addView(ui.icon(R.drawable.ic_right,ui.ink,a.getString(R.string.next_month),()->a.turnMonth(1)),ui.box(48,48));
        page.addView(title);
        LinearLayout grid=ui.column();
        grid.setId(R.id.month_grid);
        LinearLayout weekhead=ui.row();
        for(int i=0;i<7;i++) {
            TextView header=ui.text((ChurchDate.language.getLanguage().equals("en")?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}[i]:WEEK[i]),13,i==6?ui.accent:ui.muted);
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
                ChurchDate day=new ChurchDate(start+d-1);
                if(!day.movable().isEmpty()||!day.record(a.data).feast.isEmpty())feasts.add(day);
                row.addView(cell(day,today),cellParams(WRAP));
            }
            grid.addView(row);ui.rule(grid);
        }
        if(fixedCellWidth) {
            HorizontalScrollView narrow=new HorizontalScrollView(a);
            narrow.setId(R.id.narrow_month);
            narrow.setFillViewport(true);
            grid.setMinimumWidth(ui.dp(336));
            narrow.addView(grid,new HorizontalScrollView.LayoutParams(ui.dp(336),WRAP));
            narrow.setHorizontalScrollBarEnabled(true);page.addView(narrow);
        } else page.addView(grid);
        ChurchDate selected=new ChurchDate(a.monthAnchor);
        LinearLayout preview=ui.column();ui.pad(preview,14,9,14,5);
        preview.setBackground(ui.shape(ui.surface,12,ui.border));
        preview.addView(ui.text(selected.weekday()+" · "+ChurchDate.full(selected.civil),14,ui.accent));
        String name=selected.movable();
        if (name.isEmpty()) name=selected.record(a.data).headline();
        ui.above(preview,ui.serif(DayAppearance.title(name),a.fontSize()+1,ui.ink),4);
        TextView open=ui.button(a.getString(R.string.open_day),()->a.selectDay(selected.jdn));
        open.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);ui.pad(open,0,2,0,2);
        open.setBackground(ui.pressed(0,6,0));preview.addView(open);
        ui.above(page,preview,10);
        page.addView(ui.link(R.drawable.ic_info,a.getString(R.string.legend),"",()->new AlertDialog.Builder(a)
            .setTitle(R.string.legend).setMessage(R.string.legend_text).setPositiveButton(R.string.close,null).show()));
        page.addView(ui.link(R.drawable.ic_cross_book,a.getString(R.string.paschal_table,year),"",()->InfoPages.pascha(a,year)));
        if(!feasts.isEmpty())ui.heading(page,a.getString(R.string.month_feasts));
        for(ChurchDate day:feasts) {
            String movable=day.movable(), fixed=day.record(a.data).feast;
            String feast=movable.isEmpty()?DayAppearance.title(fixed):fixed.isEmpty()?DayAppearance.title(movable):DayAppearance.title(movable)+" · "+DayAppearance.title(fixed);
            page.addView(ui.link(0,feast,ChurchDate.format(day.civil)+" · "+day.weekday(),()->a.selectDay(day.jdn)));
            ui.rule(page);
        }
        return ui.scroll(page);
    }
    private LinearLayout.LayoutParams cellParams(int height) {
        // A horizontal scroller measures its child with an unspecified width.
        // Give each of the seven columns a real touch target in that mode.
        return fixedCellWidth ? ui.box(48,height) : new LinearLayout.LayoutParams(0,height,1);
    }
    private View cell(ChurchDate d,int today) {
        LinearLayout v=ui.column();v.setGravity(Gravity.CENTER);ui.pad(v,0,4,0,3);v.setMinimumHeight(ui.dp(52));
        boolean selected=d.jdn==a.monthAnchor, current=d.jdn==today, great=DayAppearance.great(d);
        int ink=selected?PAPER:great||Math.floorMod(d.jdn,7)==6?ui.accent:ui.ink;
        v.setBackground(ui.pressed(selected?WINE:0,10,current?(selected?GOLD:ui.accent):0));
        v.addView(ui.serif(String.valueOf(d.civil[2]),19,ink),ui.box(WRAP,WRAP));
        if(d.old[2]!=d.civil[2] || d.old[1]!=d.civil[1]) v.addView(ui.text(String.valueOf(d.old[2]),12,selected?PAPER:ui.muted),ui.box(WRAP,WRAP));
        v.addView(new Marks(a,ui,great,false,false,selected),ui.box(26,6));
        v.setContentDescription(d.weekday()+", "+ChurchDate.full(d.civil)+", "+CalendarPreferences.label(a)+", "+ChurchDate.format(d.old)
            +(current?", "+a.getString(R.string.today):"")+(great?", "+a.getString(R.string.great_feast):""));
        v.setFocusable(true);v.setSelected(selected);v.setOnClickListener(view->a.previewMonthDay(d.jdn));
        return v;
    }
    private static final class Marks extends View {
        final boolean great,fast,free;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path diamond=new Path();
        final int gold,ink;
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
    private void picker() {
        LinearLayout row=ui.row();row.setGravity(Gravity.CENTER);
        NumberPicker months=new NumberPicker(a),years=new NumberPicker(a);
        months.setMinValue(1);months.setMaxValue(12);months.setDisplayedValues(monthNames());months.setValue(month);
        years.setMinValue(Math.min(1583,year));years.setMaxValue(Math.max(9999,year));years.setValue(year);years.setWrapSelectorWheel(false);
        months.setContentDescription(a.getString(R.string.select_month));years.setContentDescription(a.getString(R.string.select_year));
        row.addView(months);row.addView(years);
        new AlertDialog.Builder(a).setTitle(R.string.month_year).setView(row)
            .setPositiveButton(R.string.choose,(dialog,which)->{
                row.clearFocus();
                int y=years.getValue(),m=months.getValue();
                a.previewMonthDay(CalendarMath.gregorianToJdn(y,m,Math.min(new ChurchDate(a.monthAnchor).civil[2],MonthGrid.daysInMonth(y,m))));
            }).setNegativeButton(R.string.cancel,null).show();
    }
}
