package com.shlemko.upckpcalendar;

import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** The daily reader uses source-aware cards; the calendar's raw collector,
 * printed text and linked chapter/Psalter readers remain unchanged. */
final class DailyReadingsUi {
    private static String tr(boolean en,String uk,String english){return en?english:uk;}
    static void show(MainActivity a,ChurchDate day){
        CalendarUi ui=a.ui;
        boolean en="en".equals(day.locale.getLanguage());
        ReadingsPresentation.Plan plan=ReadingsPresentation.collect(a,day);
        LinearLayout page=ui.page();
        CalendarUi.dayHeader(a,page,day);
        if(!plan.source.isEmpty()&&!(day.calendarStyle==CalendarStyle.GREGORIAN&&day.civil[0]==2027&&
                plan.source.startsWith(en?"Orthodox Church of Finland":"Православна Церква Фінляндії"))){
            TextView source=ui.metadata(ReaderDisplay.withoutProvenance(plan.source,en),ui.muted);
            ui.above(page,source,12);
        }
        ui.above(page,ui.metadata(tr(en,
            "Торкніться біблійного покликання, щоб відкрити текст. Час початку богослужінь уточнюйте в парафії.",
            "Tap a Bible reference to open the text. Confirm service times with your parish."),ui.muted),8);
        // Source-specific conditions are never hidden behind optional sections.
        for(String notice:new java.util.LinkedHashSet<>(plan.notices)){
            String shown=ReaderDisplay.withoutProvenance(notice,en);
            if(!shown.isEmpty())ui.above(page,ui.metadata(shown,ui.muted),6);
        }
        boolean readings=false;
        for(int office:plan.offices){
            List<ReadingsPresentation.Group> groups=plan.groups(office);
            if(groups.isEmpty())continue;
            LinearLayout card=card(ui,page,ReadingsPresentation.title(office,en));
            for(ReadingsPresentation.Group group:groups){
                group(a,card,group,en,ReadingsPresentation.title(office,en));
                readings|=hasReading(group);
            }
        }
        // Don't hide unclassified readings or legitimate no-Liturgy directions.
        if(!plan.general.isEmpty()){
            boolean generalReadings=false;
            for(ReadingsPresentation.Group group:plan.general)generalReadings|=hasReading(group);
            LinearLayout extra=expandable(ui,page,tr(en,"Порядок богослужінь і примітки","Order of services and notes"),
                !readings||generalReadings||!plan.offices.contains(LiturgicalDetails.Sink.LITURGY),en);
            for(ReadingsPresentation.Group group:plan.general)group(a,extra,group,en,"");
            readings|=generalReadings;
        }
        if(!readings)ui.above(page,ui.metadata(tr(en,
            "На цей день окремих біблійних читань не зазначено.",
            "No separate Scripture readings are listed for this day."),ui.muted),8);
        // The complete schedule (including exceptions), every kathisma and
        // psalm, and its optional online Bible links are in the same reader.
        PsalterCycle.Schedule schedule=PsalterCycle.schedule(day.jdn,day.calendarStyle,en);
        String detail=tr(en,"Усі 150 псалмів · офлайн","All 150 psalms · offline");
        if(!schedule.readings.isEmpty())detail=tr(en,"Кафизми дня · усі 150 псалмів офлайн","Daily kathismas · all 150 psalms offline");
        LinearLayout ps=ui.column();ui.card(ps);ui.pad(ps,12,2,12,2);
        ps.addView(ui.link(R.drawable.ic_book,tr(en,"Псалтир","Psalter"),detail,()->PsalterReader.show(a,day)));
        ui.above(page,ps,12);
        boolean detailed=CalendarPreferences.showDietaryDetails(a,day);
        List<ReadingsPresentation.Group> supplementary=new ArrayList<>();
        for(ReadingsPresentation.Group group:plan.supplement)
            if(!ReadingsPresentation.psalter(group,en))supplementary.add(group);
        if(!supplementary.isEmpty()){
            LinearLayout more=expandable(ui,page,tr(en,"Піст, ранг і вінчання","Fasting, rank and marriage"),false,en);
            for(ReadingsPresentation.Group group:supplementary){
                if(!detailed&&ReadingsPresentation.fasting(group,en)){
                    String summary=day.fasting();
                    if(en)summary=LiturgicalDetails.fastEnglish(summary);
                    if(summary.startsWith(en?"Cheesefare":"Сирний"))summary=summary.split(" · ")[0];
                    ui.heading(more,group.title);ui.above(more,ui.body(summary,ui.ink),3);
                }else group(a,more,group,en,"");
            }
        }
        // Standalone visible action rather than duplicated diet explanations.
        if(detailed)ui.above(page,ui.link(R.drawable.ic_leaf,tr(en,"Настанови щодо посту","Fasting guidance"),
            tr(en,"Устав саме цього дня","Guidance for this day"),
            ()->CalendarDialog.message(a,tr(en,"Настанови щодо посту","Fasting guidance"),
                FastingGuidance.forDay(day,plan.degree,en))),8);
        CalendarDialog.read(a,tr(en,"Читання дня","Daily readings"),ui.scroll(page));
    }
    private static boolean hasReading(ReadingsPresentation.Group group){
        for(ReadingsPresentation.Row row:group.rows)
            if(!ScriptureReader.readingKeys(row.text).isEmpty())return true;
        return false;
    }
    private static LinearLayout card(CalendarUi ui,LinearLayout page,String title){
        LinearLayout box=ui.column();ui.card(box);ui.pad(box,12,9,12,9);
        TextView heading=ui.screenTitle(title);heading.setTextSize(CalendarUi.SECTION_SP);
        box.addView(heading);
        ui.above(page,box,12);
        return box;
    }
    private static LinearLayout expandable(CalendarUi ui,LinearLayout page,String label,boolean open,boolean en){
        LinearLayout card=ui.column();ui.card(card);ui.pad(card,12,2,12,8);
        LinearLayout body=ui.column();body.setVisibility(open?View.VISIBLE:View.GONE);
        TextView button=ui.button(open?label+" · "+tr(en,"згорнути","collapse"):label+" · "+tr(en,"розгорнути","expand"),()->{});
        button.setOnClickListener(v->{
            boolean expand=body.getVisibility()!=View.VISIBLE;body.setVisibility(expand?View.VISIBLE:View.GONE);
            button.setText(label+" · "+(expand?tr(en,"згорнути","collapse"):tr(en,"розгорнути","expand")));
            button.setContentDescription(button.getText());
        });
        card.addView(button);card.addView(body);ui.above(page,card,12);return body;
    }
    private static void group(MainActivity a,LinearLayout box,ReadingsPresentation.Group group,boolean en,String parent){
        CalendarUi ui=a.ui;
        boolean same=group.title.equals(parent)||
            parent.equals(en?"Divine Liturgy":"Божественна літургія")&&group.title.equals(en?"Liturgy":"Літургія");
        if(!group.title.isEmpty()&&!same){
            TextView label=ui.sectionLabel(ReaderDisplay.withoutProvenance(group.title,en));
            if(Build.VERSION.SDK_INT>=28)label.setAccessibilityHeading(true);
            ui.above(box,label,8);
        }
        for(ReadingsPresentation.Row row:group.rows){
            String text=row.text;
            // Suppress only a repeated contextual heading; the original
            // source model still contains it and the heading is visible.
            if(row.kind.equals("cue")&&(text.equals(group.title)||text.equals(parent)))continue;
            // Every actual reference is passed unchanged to the existing
            // reader (composite ranges, local chapter and online fallback).
            boolean reference=!ScriptureReader.readingKeys(text).isEmpty();
            TextView view;
            if(reference){
                view=ui.reading(ReadingsPresentation.caption(text,group.office,en),CalendarUi.READING_SP,ui.ink);
                ScriptureReader.bind(a,view,text,en);
                ui.above(box,view,2);
            }else{
                text=ReaderDisplay.withoutProvenance(text,en);
                if(text.isEmpty())continue;
                view=row.kind.equals("note")||row.kind.equals("cue")?ui.metadata(text,ui.muted):ui.body(text,ui.ink);
                view.setTextIsSelectable(true);
                ui.above(box,view,4);
            }
        }
    }
    private DailyReadingsUi(){}
}
