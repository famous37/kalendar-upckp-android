package com.shlemko.upckpcalendar;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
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
        if (a.prefs.getBoolean("show_icons",true)) {
            Artwork.Work work=Artwork.forDate(a,date);
            if (work!=null) illustration(page,work);
        }

        CalendarData.Day record=date.record(a.data);
        String movable=date.movable();
        if (!movable.isEmpty() || !record.feast.isEmpty()) {
            band(page, a.getString(DayAppearance.great(date) ? R.string.great_feast : R.string.commemoration));
            if (!movable.isEmpty()) feast(page,movable);
            if (!record.feast.isEmpty() && !record.feast.equals(movable)) feast(page,record.feast);
        }
        if (!record.note.isEmpty()) {
            TextView note=ui.text(record.note,a.fontSize()-2,ui.muted);
            note.setGravity(Gravity.CENTER); ui.above(page,note,6);
        }
        String fasting=date.fasting();
        if (!LiturgicalCalendar.NO_FAST_MARK.equals(fasting)) {
            LinearLayout wrap=ui.row();
            wrap.setGravity(Gravity.CENTER);
            LinearLayout pill=ui.row();
            ui.pad(pill,12,6,12,6);
            pill.setBackground(ui.shape(ui.blush,18,0));
            pill.addView(ui.image(R.drawable.ic_leaf,ui.accent),ui.box(20,20));
            TextView label=ui.text(fasting,14,ui.ink);
            ui.pad(label,7,0,0,0);
            pill.addView(label);
            wrap.addView(pill,ui.box(WRAP,WRAP));
            ui.above(page,wrap,9);
        }
        if (!record.saints.isEmpty()) {
            ui.heading(page,a.getString(R.string.saints));
            for (String name: record.saints) {
                TextView entry=ui.serif(name,a.fontSize(),ui.ink);
                entry.setTextIsSelectable(true);
                entry.setLineSpacing(ui.dp(2),1.05f);
                ui.pad(entry,0,9,0,10);
                page.addView(entry); ui.rule(page);
            }
        }
        if (date.civil[0]==2018) readings(page);
        page.addView(ui.link(R.drawable.ic_share,a.getString(R.string.share_day),"",a::share));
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
        ui.pad(content,16,4,9,14);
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
        if (!primaryOld) civil.setText(a.getString(R.string.civil_secondary,date.weekday(),ChurchDate.full(date.old)));
        TextView headline=ui.serif(ChurchDate.format(primaryOld?date.old:date.civil),36,dateInk);
        content.addView(headline);
        TextView caption=ui.text(a.getString(primaryOld?R.string.church_year:R.string.civil_year,(primaryOld?date.old:date.civil)[0]),14,smallInk);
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
        frame.setBackground(ui.shape(0xff483726,12,0)); frame.setClipToOutline(true);
        ImageView image=new ImageView(a);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(image,new FrameLayout.LayoutParams(MATCH,MATCH));
        int width=Math.min(640,a.getResources().getConfiguration().screenWidthDp-32);
        page.addView(frame,ui.box(MATCH,Math.max(152,Math.min(275,width*54/100))));
        ImageView expand=ui.image(R.drawable.ic_expand,Color.WHITE);
        expand.setBackground(ui.shape(0xa3271c19,18,0)); ui.pad(expand,6,6,6,6);
        FrameLayout.LayoutParams at=new FrameLayout.LayoutParams(ui.dp(32),ui.dp(32),Gravity.BOTTOM|Gravity.END);
        at.rightMargin=at.bottomMargin=ui.dp(8);frame.addView(expand,at);
        frame.setForeground(ui.pressed(0,12,0)); frame.setFocusable(true);
        frame.setContentDescription(a.getString(R.string.open_icon,work.title));
        frame.setOnClickListener(v -> IconViewer.open(a,work));
        Artwork.load(image,work,false);
    }
    private void band(LinearLayout page,String label) {
        LinearLayout row=ui.row(); row.setGravity(Gravity.CENTER);
        if (a.prefs.getBoolean("decor",true)) ornament(row);
        TextView text=ui.small(label,ui.accent); ui.pad(text,10,0,10,0); row.addView(text);
        if (a.prefs.getBoolean("decor",true)) ornament(row);
        ui.above(page,row,12);
    }
    private void ornament(LinearLayout row) {
        View rule=new View(a); rule.setBackgroundColor(GOLD);
        row.addView(rule,new LinearLayout.LayoutParams(ui.dp(32),Math.max(1,ui.dp(.7f))));
    }
    private void feast(LinearLayout page,String name) {
        TextView title=ui.serif(DayAppearance.title(name),a.fontSize()+6,ui.ink);
        title.setGravity(Gravity.CENTER); title.setTextIsSelectable(true);
        ui.above(page,title,3);
    }
    private void readings(LinearLayout page) {
        try {
            JSONObject entry=a.readings();
            if (entry==null) return;
            String lines=entry.optString("scripture_lines_2018").replace("\\n","\n").trim();
            if (lines.isEmpty()) return;
            ui.heading(page,a.getString(R.string.readings));
            TextView text=ui.serif(lines,a.fontSize(),ui.ink);text.setTextIsSelectable(true);
            ui.above(page,text,8);
            JSONArray pages=entry.getJSONArray("source_pages");
            int first=pages.getInt(0),last=pages.getInt(1);
            ui.above(page,ui.text(a.getString(R.string.reading_source,first+(first==last?"":"–"+last)),13,ui.muted),5);
        } catch (Exception e) {ui.above(page,ui.text(a.getString(R.string.reading_failed),14,ui.muted),8);}
    }
}
