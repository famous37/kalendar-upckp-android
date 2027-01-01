package com.shlemko.upckpcalendar;

import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;

/** Fasting summary in the day menu and full guidance for the same date. */
final class FastingGuidanceUi {
    private FastingGuidanceUi(){}
    static String title(ChurchDate day,boolean hide){
        boolean en="en".equals(day.locale.getLanguage());
        return FastingPeriod.display(YearOverview.fasting(day,en,true),hide);
    }
    static String detail(ChurchDate day,boolean hide){
        boolean en="en".equals(day.locale.getLanguage());
        LinkedHashSet<String> lines=new LinkedHashSet<>();
        if(!hide){
            String degree=FastingGuidance.dailyLabel(day,en);
            if(!degree.isEmpty()&&!degree.equals(title(day,hide)))lines.add(degree);
        }
        String countdown=FastingPeriod.countdown(day);
        if(!countdown.isEmpty())lines.add(countdown);
        return String.join("\n",lines);
    }
    static LinearLayout row(MainActivity a,ChurchDate day){
        boolean hide=CalendarPreferences.hideDiet(a);
        String summary=title(day,hide),details=detail(day,hide);
        if(!details.isEmpty())summary+="\n"+details;
        boolean en="en".equals(day.locale.getLanguage());
        LinearLayout row=a.ui.link(R.drawable.ic_leaf,en?"Fasting":"Піст",summary,()->show(a,day));
        row.setTag("day_fasting_guidance");
        return row;
    }
    static List<ReadingsPresentation.Group> groups(ReadingsPresentation.Plan plan,boolean en){
        List<ReadingsPresentation.Group> rows=new ArrayList<>();
        for(ReadingsPresentation.Group group:plan.supplement)
            if(!ReadingsPresentation.psalter(group,en))rows.add(group);
        return rows;
    }
    static void show(MainActivity a,ChurchDate day){
        CalendarUi ui=a.ui;
        boolean en="en".equals(day.locale.getLanguage()),hide=CalendarPreferences.hideDiet(a);
        ReadingsPresentation.Plan plan=ReadingsPresentation.collect(a,day);
        LinearLayout page=ui.page();
        page.setTag("fasting_guidance_page");
        CalendarUi.dayHeader(a,page,day);
        ui.above(page,ui.editorialTitle(title(day,hide),CalendarUi.TITLE_SP,ui.accent),12);
        String countdown=FastingPeriod.countdown(day);
        if(!countdown.isEmpty())ui.above(page,ui.metadata(countdown,ui.muted),4);
        // Move every source-aware rank, marriage and fasting group here.
        // The exact fasting food label is in the practical guide below.
        // Do not display that same label/season twice.
        for(ReadingsPresentation.Group g:groups(plan,en)){
            if(ReadingsPresentation.fasting(g,en)){
                if(!hide){
                    String degree=FastingGuidance.dailyLabel(day,en);
                    String original=en?LiturgicalDetails.fastEnglish(day.fasting()):day.fasting();
                    for(ReadingsPresentation.Row entry:g.rows){
                        if(entry.text.equals(degree)||entry.text.equals(original)||entry.text.equals(title(day,hide)))continue;
                        String text=ReaderDisplay.withoutProvenance(entry.text,en);
                        if(!text.isEmpty())ui.above(page,ui.metadata(text,ui.muted),6);
                    }
                }
            }else{
                LinearLayout card=ui.column();ui.card(card);ui.pad(card,12,9,12,9);
                DailyReadingsUi.group(a,card,g,en,"");ui.above(page,card,12);
            }
        }
        if(!hide){
            LinearLayout advice=ui.column();advice.setTag("fasting_food_advice");
            String text=FastingGuidance.forDay(day,plan.degree,en);
            for(String part:text.split("\n\n")){
                int end=part.indexOf('\n');
                if(end<0){TextView body=ui.body(part,ui.ink);body.setTextIsSelectable(true);ui.above(advice,body,6);}
                else{
                    ui.heading(advice,part.substring(0,end));
                    TextView body=ui.body(part.substring(end+1),ui.ink);
                    body.setTextIsSelectable(true);ui.above(advice,body,4);
                }
            }
            page.addView(advice);
        }
        CalendarDialog.read(a,en?"Fasting guidance":"Настанови щодо посту",ui.scroll(page));
    }
}
