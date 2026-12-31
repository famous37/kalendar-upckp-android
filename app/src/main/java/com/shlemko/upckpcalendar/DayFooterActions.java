package com.shlemko.upckpcalendar;

import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;

/** The daily actions are shortcuts, not a second copy of the devotional cards.
 * Every reader uses the exact selected date, locale and calendar style. */
final class DayFooterActions {
    private DayFooterActions(){}
    private static ImageButton icon(CalendarUi ui,int id,String tag,String label,Runnable open){
        ImageButton button=ui.icon(id,ui.accent,label,open);
        button.setTag(tag);
        return button;
    }
    static LinearLayout build(MainActivity a,ChurchDate date){
        CalendarUi ui=a.ui;
        boolean en="en".equals(date.locale.getLanguage());
        ImageButton[] buttons={
            icon(ui,R.drawable.ic_article,"day_article_entry",CalendarArticle.title(a),a::openArticle),
            icon(ui,R.drawable.ic_date_jump,"day_date_jump",en?"Go to date":"Перейти до дати",()->a.picker(date.jdn)),
            icon(ui,R.drawable.ic_bible_quote,"day_bible_quote",en?"Scripture quotation of the day":"Щоденна цитата зі Святого Письма",()->DailyBibleQuote.open(a,date)),
            icon(ui,R.drawable.ic_fathers_quote,"day_fathers_quote",en?"Patristic thought of the day":"Святоотцівська думка дня",()->PatristicThought.open(a,date)),
            icon(ui,R.drawable.ic_calculator,"day_feast_calculator",a.getString(R.string.feast_calculator),()->FeastCalculator.show(a,date.civil[0])),
            icon(ui,R.drawable.ic_name_days,"day_name_days",en?"Prayer list and name days":"Пом’яник та іменини",()->PersonalCalendar.show(a)),
            icon(ui,R.drawable.ic_share,"day_share",a.getString(R.string.share_day),a::share)
        };
        LinearLayout footer=ui.column();
        footer.setTag("day_footer_actions");
        ui.pad(footer,0,0,0,12);
        int touch=ui.dp(48),width=ui.dp(a.getResources().getConfiguration().screenWidthDp)-2*ui.page().getPaddingLeft();
        int next=0;
        for(int size:DayFooterLayout.rows(width,touch)){
            LinearLayout line=ui.row();
            line.setGravity(Gravity.CENTER);
            for(int i=0;i<size;i++){
                FrameLayout cell=new FrameLayout(a);
                line.addView(cell,new LinearLayout.LayoutParams(0,touch,1f));
                cell.addView(buttons[next++],new FrameLayout.LayoutParams(touch,touch,Gravity.CENTER));
            }
            footer.addView(line,ui.box(CalendarUi.MATCH,CalendarUi.WRAP));
        }
        return footer;
    }
}
