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
        LinearLayout page=ui.column();
        ui.pad(page,0,8,0,0);
        page.addView(cover(),ui.box(MATCH,WRAP));
        page.addView(dayNavigation());
        Artwork.Work work=CalendarPreferences.readBoolean(a.prefs,"show_icons",true)?Artwork.forDate(a,date):null;
        CalendarData.Day record=date.record(a.data);
        String movable=date.movable();
        String movingTitle=CommemorationUi.movingTitle(date);
        String fixedTitle=record.feast.isEmpty()?CommemorationUi.fixedSaint(date):record.feast;
        if(!movable.isEmpty()){
            band(page,CommemorationUi.movingCategory(date));
            feast(page,CommemorationUi.movingTitle(date));
        }
        if(!record.feast.isEmpty()&&!DayAppearance.title(record.feast,date.locale).equals(movingTitle)&&!LifeLinks.same(a,date,record.feast,movingTitle)){
            band(page,CommemorationUi.fixedCategory(date));
            feast(page,record.feast);
        }else if(record.feast.isEmpty()&&CommemorationUi.pairedFixed(date)){
            String saint=CommemorationUi.fixedSaint(date);
            if(!LifeLinks.same(a,date,saint,movingTitle)){
                band(page,CommemorationUi.fixedCategory(date));
                feast(page,saint);
            }
        }
        if(!record.note.isEmpty()&&!record.note.equals(record.feast)&&!record.note.equals(movable)){
            TextView note=ui.serif(record.note,Math.max(14,CalendarUi.READING_SP-1),ui.ink);
            note.setGravity(Gravity.CENTER);note.setTextIsSelectable(true);
            ui.above(page,note,5);
        }
        boolean en=date.locale.getLanguage().equals("en");
        if(CalendarPreferences.readInt(a.prefs,"parish_date",0)==RubricGuide.key(date.old))
            band(page,en?"Parish feast":"Храмове свято");
        DaySections layout=DayLayout.read(a);
        DayLayout.evening(a,page,date,layout);
        // Keep saints virtualised. Place any following sections in the existing footer.
        LinearLayout below=ui.column(),target=page;
        java.util.LinkedHashSet<String> distinct=new java.util.LinkedHashSet<>();
        if(layout.visible("saints"))distinct.addAll(record.saints);
        distinct.remove(record.feast);
        distinct.remove(movable);
        distinct.remove(record.note);
        distinct.removeIf(name->LifeLinks.same(a,date,name,movingTitle)||LifeLinks.same(a,date,name,fixedTitle));
        java.util.List<String> saints=new java.util.ArrayList<>(distinct);
        for(String section:layout.order){
            // Keep the related-date links even when icons are disabled.
            if("icons".equals(section)){
                if(work!=null){
                    illustration(target,work);
                }
                java.util.List<Artwork.Work> additionalWorks=CalendarPreferences.readBoolean(a.prefs,"show_icons",true)?Artwork.additionalWorksForDate(a,date):java.util.Collections.emptyList();
                for(Artwork.Work additional:additionalWorks){
                    LinearLayout link=ui.row();link.setGravity(Gravity.CENTER);link.setMinimumHeight(ui.dp(48));
                    link.setBackground(ui.pressed(0,RADIUS_SM,0));ui.singleFeedback(link);link.setFocusable(true);
                    ImageView thumbnail=new ImageView(a);
                    thumbnail.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    thumbnail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    link.addView(thumbnail,ui.box(64,80));
                    Artwork.load(thumbnail,additional,false);
                    TextView label=ui.text(Artwork.title(additional),Math.max(14,CalendarUi.READING_SP-2),ui.accent);
                    ui.pad(label,12,0,8,0);link.addView(label,ui.flex());
                    link.addView(ui.image(R.drawable.ic_right,ui.muted),ui.box(18,18));
                    link.setContentDescription(a.getString(R.string.open_icon,Artwork.title(additional)));
                    link.setOnClickListener(v->IconViewer.open(a,additional));ui.above(target,link,4);
                }
                for(CommemorationUi.Related related:CommemorationUi.related(date)){
                    ChurchDate other=new ChurchDate(related.jdn,date.calendarStyle,date.locale);
                    String detail=CalendarPreferences.datePair(a,other,false);
                    target.addView(ui.link(R.drawable.ic_date_jump,related.label,detail,()->a.openRelatedDay(related.jdn)));
                }
                continue;
            }
            if(!layout.visible(section))continue;
            if("readings".equals(section)){
                target.addView(ui.link(R.drawable.ic_book,DailyReadingsUi.menuTitle(en),"",()->DailyReadingsUi.menu(a,date)));
            }else if("service".equals(section)){
                if(layout.inline()&&!(layout.evening&&date.jdn==ChurchDate.today()&&CalendarMath.supported(date.jdn+1)))
                    target.addView(DayLayout.sheet(a,date));
            }else if("personal".equals(section)){
                java.util.List<String> events=PersonalCalendar.onDay(a,date);
                if(!events.isEmpty())ui.above(target,ui.metadata(String.join("\n",events),ui.accent),8);
            }else if("saints".equals(section)){
                String dayLink=SaintLibrary.dayLink(a,date);
                if(!dayLink.isEmpty()){
                    LinearLayout history=ui.link(R.drawable.ic_article,dayLink,"",()->SaintLibrary.showHistory(a));
                    history.setTag("day_history");target.addView(history);
                }
                if(!saints.isEmpty()){
                    ui.heading(target,a.getString(R.string.saints));
                    target=below;
                }
            }
        }
        LinearLayout footer=DayFooterActions.build(a,date);
        if(below.getChildCount()==0)return new DayList(a,page,saints,footer);
        below.addView(footer,ui.box(MATCH,WRAP));
        return new DayList(a,page,saints,below);
    }
    private LinearLayout dayNavigation(){
        ChurchDate now=new ChurchDate(ChurchDate.today(),date.calendarStyle,date.locale);
        boolean current=now.jdn==date.jdn;
        String today=a.getString(R.string.today);
        LinearLayout row=ui.pageControls("day",a.getString(R.string.previous_day),
            DateNavigation.supported(date.jdn-1)?()->a.turnDay(-1):null,
            today,()->a.selectDay(ChurchDate.today()),a.getString(R.string.next_day),
            DateNavigation.supported(date.jdn+1)?()->a.turnDay(1):null);
        TextView center=row.findViewWithTag("day_center");
        center.setSelected(current);
        // A date that is not today needs an unambiguous return target.
        // The civil date matches the phone even if the church year differs.
        if(!current){
            String label=today+" · "+ChurchDate.format(now.civil,date.locale);
            int width=ui.dp(a.getResources().getConfiguration().screenWidthDp-2*TOUCH)
                -2*ui.page().getPaddingLeft()-center.getPaddingLeft()-center.getPaddingRight();
            if(center.getPaint().measureText(label)<=width)center.setText(label);
            center.setBackground(ui.pressed(ui.blush,PILL_RADIUS,0));
            center.setContentDescription(("en".equals(date.locale.getLanguage())?"Return to today, ":"Повернутися на сьогодні, ")
                +ChurchDate.full(now.civil,date.locale));
        }
        return row;
    }
    private FrameLayout cover() {
        FrameLayout frame=new FrameLayout(a);
        int paper=android.graphics.Color.parseColor(ThemeTokens.cover(ui.dark,ui.black));
        int stroke=android.graphics.Color.parseColor(ThemeTokens.coverBorder(ui.dark));
        int dateInk=ui.dark ? PAPER : WINE;
        int smallInk=android.graphics.Color.parseColor(ThemeTokens.coverMeta(ui.dark));
        frame.setBackground(ui.shape(paper,CARD_RADIUS,stroke));
        frame.setClipToOutline(true);
        if (CalendarPreferences.readBoolean(a.prefs,"decor",true) && a.getResources().getConfiguration().fontScale<1.6f) {
            ImageView engraving=ui.image(R.drawable.church_engraving,ui.dark ? GOLD : WINE);
            engraving.setAlpha(ui.dark ? .27f : .11f);
            FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(ui.dp(105),ui.dp(98),Gravity.BOTTOM|Gravity.END);
            corner.rightMargin=ui.dp(6); frame.addView(engraving,corner);
        }
        LinearLayout content=ui.column();
        ui.pad(content,14,2,8,10);
        LinearLayout row=ui.row();
        boolean primaryOld=CalendarPreferences.churchFirst(a);
        String secondary=java.util.Arrays.equals(date.old,date.civil)?date.weekday():
            a.getString(R.string.day_secondary_date,date.weekday(),ChurchDate.full(date.secondaryDate(primaryOld),date.locale))+
            " · "+CalendarPreferences.dateLabel(a,date,!primaryOld);
        TextView civil=ui.metadata(secondary,smallInk);
        civil.setGravity(Gravity.CENTER_VERTICAL);
        civil.setMinHeight(ui.dp(48));
        civil.setBackground(ui.pressed(0,RADIUS_SM,0));ui.singleFeedback(civil);
        civil.setFocusable(true);ui.cancelClickOnDrag(civil);
        civil.setContentDescription(a.getString(R.string.choose_civil,date.weekday()+", "+CalendarPreferences.datePair(a,date,true)));
        civil.setOnClickListener(v -> a.picker(date.jdn)); row.addView(civil,ui.flex());
        boolean saved=a.isFavorite(date);
        ImageButton bookmark=ui.icon(R.drawable.ic_bookmark,smallInk,"",() -> {});
        mark(bookmark,saved); bookmark.setOnClickListener(v -> mark(bookmark,a.toggleFavorite()));
        row.addView(bookmark,ui.box(48,48)); content.addView(row);
        TextView headline=ui.editorialTitle(ChurchDate.format(date.primaryDate(primaryOld),date.locale),CalendarUi.DATE_TITLE_SP,dateInk);
        headline.setOnClickListener(v->a.picker(date.jdn));headline.setFocusable(true);
        headline.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);headline.setMinimumHeight(ui.dp(TOUCH));
        headline.setBackground(ui.pressed(0,RADIUS_SM,0));ui.singleFeedback(headline);ui.cancelClickOnDrag(headline);
        content.addView(headline,ui.box(MATCH,WRAP));
        TextView caption=ui.text(primaryOld?CalendarPreferences.label(a)+" · "+date.old[0]:a.getString(R.string.civil_year,date.civil[0]),BODY_SP,smallInk);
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
        frame.setBackground(ui.shape(ui.surface,RADIUS_MD,0)); frame.setClipToOutline(true);
        ImageView image=new ImageView(a);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(image,new FrameLayout.LayoutParams(MATCH,MATCH));
        int width=Math.max(100,Math.min(340,a.getResources().getConfiguration().screenWidthDp-40));
        float ratio=(float)work.height/Math.max(1,work.width);
        int cap=Math.min(340,Math.max(112,Math.round(a.getResources().getConfiguration().screenHeightDp*.40f)));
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
        if (CalendarPreferences.readBoolean(a.prefs,"decor",true)) ornament(row);
        TextView text=ui.small(label,ui.accent); text.setGravity(Gravity.CENTER); ui.pad(text,8,0,8,0); row.addView(text,new LinearLayout.LayoutParams(0,WRAP,1f));
        if (CalendarPreferences.readBoolean(a.prefs,"decor",true)) ornament(row);
        ui.above(page,row,12);
    }
    private void ornament(LinearLayout row) {
        View rule=new View(a); rule.setBackgroundColor(GOLD);
        row.addView(rule,new LinearLayout.LayoutParams(ui.dp(24),Math.max(1,ui.dp(.7f))));
    }
    private void feast(LinearLayout page,String name) {
        TextView title=ui.editorialTitle(DayAppearance.title(name),FEAST_TITLE_SP,ui.ink);
        title.setGravity(Gravity.CENTER);
        LifeLinks.bind(a,date,title,name,true);
        ui.above(page,title,3);
    }
}
