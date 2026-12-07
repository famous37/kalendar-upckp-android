package com.shlemko.upckpcalendar;

import android.view.Gravity;
import android.view.View;
import android.widget.*;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class DayPage {
    private final MainActivity a;
    private final CalendarUi ui;
    private final ChurchDate date;
    DayPage(MainActivity a) {this.a=a; ui=a.ui; date=a.date;}

    View build() {
        LinearLayout page=ui.page();
        page.addView(cover(),ui.box(MATCH,WRAP));
        LinearLayout controls=ui.row();
        controls.addView(ui.icon(R.drawable.ic_left,ui.ink,a.getString(R.string.previous_day),() -> a.turnDay(-1)),ui.box(48,48));
        TextView today=ui.button(a.getString(R.string.today),() -> a.selectDay(ChurchDate.today()));
        today.setBackground(ui.pressed(0,24,0));
        controls.addView(today,ui.flex());
        controls.addView(ui.icon(R.drawable.ic_right,ui.ink,a.getString(R.string.next_day),() -> a.turnDay(1)),ui.box(48,48));
        page.addView(controls);
        Artwork.Work work=a.prefs.getBoolean("show_icons",true)?Artwork.forDate(a,date):null;
        CalendarData.Day record=date.record(a.data);
        String movable=date.movable();
        if (!movable.isEmpty() || !record.feast.isEmpty()) {
            band(page, a.getString(DayAppearance.great(date) ? R.string.great_feast : R.string.commemoration));
            if (!movable.isEmpty()) feast(page,movable);
            if (!record.feast.isEmpty() && !record.feast.equals(movable)) feast(page,record.feast);
        }
        if(work!=null) illustration(page,work);
        else if(a.prefs.getBoolean("show_icons",true)) {
            LinearLayout emblem=ui.row(); emblem.setGravity(Gravity.CENTER);
            ImageView mark=ui.image(R.drawable.ic_day_cross,ui.accent);
            mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            emblem.addView(mark,ui.box(26,26)); ui.above(page,emblem,4);
        }
        if (!record.saints.isEmpty()) {
            ui.heading(page,a.getString(R.string.saints));
            for (String name: record.saints) {
                TextView entry=ui.serif(name,a.fontSize(),ui.ink);
                entry.setTextIsSelectable(true);
                entry.setLineSpacing(ui.dp(2),1.05f);
                ui.pad(entry,0,7,0,8);
                page.addView(entry); ui.rule(page);
            }
        }
        LinearLayout footer=ui.row();
        boolean en=ChurchDate.language.getLanguage().equals("en");
        LinearLayout article=ui.row();
        ui.pad(article,6,4,6,4);article.setMinimumHeight(ui.dp(48));
        article.setBackground(ui.pressed(0,24,0));article.setFocusable(true);
        article.setContentDescription(CalendarArticle.title(a));
        article.setTag("day_article_entry");
        article.setOnClickListener(v->a.openArticle());
        article.addView(ui.image(R.drawable.ic_article,ui.accent),ui.box(24,24));
        if(a.getResources().getConfiguration().screenWidthDp>=360){
            TextView label=ui.text(en?"Article":"Стаття",14,ui.accent);
            label.setTypeface(CalendarUi.MEDIUM);ui.pad(label,6,0,0,0);
            article.addView(label,ui.box(WRAP,WRAP));
        }
        footer.addView(article,ui.box(WRAP,WRAP));
        footer.addView(new View(a),new LinearLayout.LayoutParams(0,0,1f));
        LinearLayout actions=ui.row(); actions.setGravity(Gravity.END);
        actions.addView(ui.icon(R.drawable.ic_date_jump,ui.accent,ChurchDate.language.getLanguage().equals("en")?"Go to date":"Перейти до дати",()->a.picker(date.jdn)),ui.box(48,48));
        actions.addView(ui.icon(R.drawable.ic_calculator,ui.accent,a.getString(R.string.feast_calculator),()->FeastCalculator.show(a,date.civil[0])),ui.box(48,48));
        actions.addView(ui.icon(R.drawable.ic_share,ui.accent,a.getString(R.string.share_day),a::share),ui.box(48,48));
        footer.addView(actions,ui.box(WRAP,WRAP));
        page.addView(footer);
        return ui.scroll(page);
    }
    private FrameLayout cover() {
        FrameLayout frame=new FrameLayout(a);
        int paper=ui.dark ? (ui.black ? 0xff1c1015 : 0xff3f212c) : 0xfff4ebdb;
        int stroke=ui.dark ? 0xff725747 : 0xffd3bd99;
        int dateInk=ui.dark ? PAPER : WINE;
        int smallInk=ui.dark ? 0xffe1cdb8 : 0xff645447;
        frame.setBackground(ui.shape(paper,14,stroke));
        frame.setClipToOutline(true);
        if (a.prefs.getBoolean("decor",true) && a.getResources().getConfiguration().fontScale<1.6f) {
            ImageView engraving=ui.image(R.drawable.church_engraving,ui.dark ? GOLD : WINE);
            engraving.setAlpha(ui.dark ? .27f : .11f);
            FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(ui.dp(105),ui.dp(98),Gravity.BOTTOM|Gravity.END);
            corner.rightMargin=ui.dp(6); frame.addView(engraving,corner);
        }
        LinearLayout content=ui.column();
        ui.pad(content,14,2,8,10);
        LinearLayout row=ui.row();
        TextView civil=ui.text(date.weekday()+" · "+ChurchDate.full(date.civil),14,smallInk);
        civil.setGravity(Gravity.CENTER_VERTICAL);
        civil.setMinHeight(ui.dp(48));
        civil.setBackground(ui.pressed(0,6,0));
        civil.setFocusable(true);
        civil.setContentDescription(a.getString(R.string.choose_civil,ChurchDate.full(date.civil)));
        civil.setOnClickListener(v -> a.picker(date.jdn)); row.addView(civil,ui.flex());
        boolean saved=a.favorites().contains(date.favoriteKey());
        ImageButton bookmark=ui.icon(R.drawable.ic_bookmark,smallInk,"",() -> {});
        mark(bookmark,saved); bookmark.setOnClickListener(v -> mark(bookmark,a.toggleFavorite()));
        row.addView(bookmark,ui.box(48,48)); content.addView(row);
        boolean primaryOld=a.prefs.getBoolean("church_first",true);
        if (!primaryOld && !java.util.Arrays.equals(date.old,date.civil)) civil.setText(date.weekday()+" · "+ChurchDate.full(date.old));
        if (java.util.Arrays.equals(date.old,date.civil)) civil.setText(date.weekday());
        TextView headline=ui.serif(ChurchDate.format(primaryOld?date.old:date.civil),32,dateInk);
        headline.setOnClickListener(v->a.picker(date.jdn));headline.setFocusable(true);
        content.addView(headline);
        TextView caption=ui.text(primaryOld?CalendarPreferences.label(a)+" · "+date.old[0]:a.getString(R.string.civil_year,date.civil[0]),14,smallInk);
        ui.above(content,caption,3);
        frame.addView(content,new FrameLayout.LayoutParams(MATCH,WRAP)); return frame;
    }
    private void mark(ImageButton b,boolean saved) {
        b.setImageResource(saved?R.drawable.ic_bookmark_saved:R.drawable.ic_bookmark);
        b.setContentDescription(a.getString(saved?R.string.remove_saved:R.string.add_saved));
        b.setSelected(saved);
    }
    private void illustration(LinearLayout page,Artwork.Work work) {
        FrameLayout frame=new FrameLayout(a);
        frame.setBackground(ui.shape(ui.surface,12,0)); frame.setClipToOutline(true);
        ImageView image=new ImageView(a);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(image,new FrameLayout.LayoutParams(MATCH,MATCH));
        int width=Math.max(100,Math.min(300,a.getResources().getConfiguration().screenWidthDp-40));
        float ratio=(float)work.height/Math.max(1,work.width);
        int cap=Math.min(300,Math.max(112,Math.round(a.getResources().getConfiguration().screenHeightDp*.36f)));
        int height=Math.min(cap,Math.max(90,Math.round(width*ratio)));
        int imageWidth=Math.min(width,Math.max(1,Math.round(height/Math.max(.1f,ratio))));
        LinearLayout.LayoutParams artSize=ui.box(imageWidth,height); artSize.gravity=Gravity.CENTER_HORIZONTAL;
        artSize.topMargin=ui.dp(5); artSize.bottomMargin=ui.dp(3);
        page.addView(frame,artSize);
        frame.setFocusable(true);
        frame.setContentDescription(a.getString(R.string.open_icon,Artwork.title(work)));
        frame.setOnClickListener(v -> IconViewer.open(a,work));
        Artwork.load(image,work,false);
    }
    private void band(LinearLayout page,String label) {
        LinearLayout row=ui.row(); row.setGravity(Gravity.CENTER);
        if (a.prefs.getBoolean("decor",true)) ornament(row);
        TextView text=ui.small(label,ui.accent); text.setGravity(Gravity.CENTER); ui.pad(text,8,0,8,0); row.addView(text,new LinearLayout.LayoutParams(WRAP,WRAP,1f));
        if (a.prefs.getBoolean("decor",true)) ornament(row);
        ui.above(page,row,12);
    }
    private void ornament(LinearLayout row) {
        View rule=new View(a); rule.setBackgroundColor(GOLD);
        row.addView(rule,new LinearLayout.LayoutParams(ui.dp(24),Math.max(1,ui.dp(.7f))));
    }
    private void feast(LinearLayout page,String name) {
        TextView title=ui.serif(DayAppearance.title(name),a.fontSize()+6,ui.ink);
        title.setGravity(Gravity.CENTER); title.setTextIsSelectable(true);
        ui.above(page,title,3);
    }
}
