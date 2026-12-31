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
        LinearLayout controls=ui.row();
        controls.addView(ui.icon(R.drawable.ic_left,ui.ink,a.getString(R.string.previous_day),() -> a.turnDay(-1)),ui.box(48,48));
        TextView today=ui.button(a.getString(R.string.today),() -> a.selectDay(ChurchDate.today()));
        today.setBackground(ui.pressed(0,PILL_RADIUS,0));ui.singleFeedback(today);
        controls.addView(today,ui.flex());
        controls.addView(ui.icon(R.drawable.ic_right,ui.ink,a.getString(R.string.next_day),() -> a.turnDay(1)),ui.box(48,48));
        page.addView(controls);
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
                DailyBibleQuote.card(a,target,date);
                target.addView(ui.link(R.drawable.ic_book, en?"Daily readings":"Читання дня","",()->DailyReadingsUi.show(a,date)));
                PatristicThought.card(a,target,date);
            }else if("service".equals(section)){
                if(layout.inline()&&!(layout.evening&&date.jdn==ChurchDate.today()&&CalendarMath.supported(date.jdn+1)))
                    target.addView(DayLayout.sheet(a,date));
            }else if("fasting".equals(section)){
                boolean hide=CalendarPreferences.hideDiet(a);
                String summary=FastingPeriod.display(YearOverview.fasting(date,en,true),hide);
                TextView fast=ui.body(summary,ui.accent);
                fast.setGravity(Gravity.CENTER);ui.above(target,fast,8);
                String countdown=FastingPeriod.countdown(date);
                if(!countdown.isEmpty()){
                    TextView period=ui.metadata(countdown,ui.muted);
                    period.setGravity(Gravity.CENTER);ui.above(target,period,5);
                }
                if(!hide)ui.above(target,ui.link(R.drawable.ic_leaf,
                    en?"Fasting degree and guidance":"Ступінь посту й настанови",
                    FastingGuidance.dailyLabel(date,en),()->CalendarDialog.message(a,
                        en?"Fasting guidance":"Настанови щодо посту",FastingGuidance.forDay(date,en))),8);
            }else if("personal".equals(section)){
                java.util.List<String> events=PersonalCalendar.onDay(a,date);
                if(!events.isEmpty())ui.above(target,ui.metadata(String.join("\n",events),ui.accent),8);
            }else if("saints".equals(section)){
                String dayLink=SaintLibrary.dayLink(a,date);
                if(!saints.isEmpty()||!dayLink.isEmpty())ui.heading(target,a.getString(R.string.saints));
                if(!dayLink.isEmpty())target.addView(ui.link(R.drawable.ic_book,dayLink,
                        ChurchDate.full(date.civil,date.locale),()->SaintLibrary.show(a)));
                if(!saints.isEmpty())target=below;
            }
        }
        LinearLayout footer=ui.row();
        ui.pad(footer,0,0,0,12);
        ImageButton article=ui.icon(R.drawable.ic_article,ui.accent,CalendarArticle.title(a),a::openArticle);
        article.setTag("day_article_entry");
        footer.addView(article,ui.box(48,48));
        footer.addView(new View(a),new LinearLayout.LayoutParams(0,0,1f));
        LinearLayout actions=ui.row(); actions.setGravity(Gravity.END);
        actions.addView(ui.icon(R.drawable.ic_date_jump,ui.accent,ChurchDate.language.getLanguage().equals("en")?"Go to date":"Перейти до дати",()->a.picker(date.jdn)),ui.box(48,48));
        actions.addView(ui.icon(R.drawable.ic_calculator,ui.accent,a.getString(R.string.feast_calculator),()->FeastCalculator.show(a,date.civil[0])),ui.box(48,48));
        actions.addView(ui.icon(R.drawable.ic_name_days,ui.accent,en?"Prayer list and name days":"Пом’яник та іменини",()->PersonalCalendar.show(a)),ui.box(48,48));
        actions.addView(ui.icon(R.drawable.ic_share,ui.accent,a.getString(R.string.share_day),a::share),ui.box(48,48));
        footer.addView(actions,ui.box(WRAP,WRAP));
        if(below.getChildCount()==0)return new DayList(a,page,saints,footer);
        below.addView(footer,ui.box(MATCH,WRAP));
        return new DayList(a,page,saints,below);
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
        civil.setFocusable(true);
        civil.setContentDescription(a.getString(R.string.choose_civil,date.weekday()+", "+CalendarPreferences.datePair(a,date,true)));
        civil.setOnClickListener(v -> a.picker(date.jdn)); row.addView(civil,ui.flex());
        boolean saved=a.isFavorite(date);
        ImageButton bookmark=ui.icon(R.drawable.ic_bookmark,smallInk,"",() -> {});
        mark(bookmark,saved); bookmark.setOnClickListener(v -> mark(bookmark,a.toggleFavorite()));
        row.addView(bookmark,ui.box(48,48)); content.addView(row);
        TextView headline=ui.editorialTitle(ChurchDate.format(date.primaryDate(primaryOld),date.locale),CalendarUi.DATE_TITLE_SP,dateInk);
        headline.setOnClickListener(v->a.picker(date.jdn));headline.setFocusable(true);
        content.addView(headline);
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
