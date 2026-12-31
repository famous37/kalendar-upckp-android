package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** A reading edition organised by source. Never infer a combined service or transfer. */
final class ServiceTexts {
    static final class Section {
        final String title;
        final List<String> rows;
        Section(String title,List<String> rows){this.title=title;this.rows=rows;}
    }
    private static void add(List<Section> out,String title,List<String> rows){
        if(!rows.isEmpty())out.add(new Section(title,rows));
    }
    static List<Section> forDay(int j,CalendarStyle style,boolean en){
        List<Section> out=new ArrayList<>();
        if(!CalendarMath.supported(j))return out;
        if(style==CalendarStyle.GREGORIAN){
            add(out,en?"Psalter · ordinary rule":"Псалтир · рядовий устав",PsalterCycle.notes(j,style,en));
            return out;
        }
        List<String> rules=new ArrayList<>();
        TypikonRules.MarkChapter mark=TypikonRules.markChapter(j,style);
        if(mark!=null)rules.add(mark.label(en));
        List<String> rank=ServiceRank.notes(j,style,en);
        if(!rank.isEmpty()){
            rules.addAll(rank);
            rules.add(en?"Menaion ranks · Typikon, chapter 47":"Ранґи служб Мінеї · Типікон, глава 47");
        }
        add(out,en?"Service rank and rubrics":"Ранґ служби та устав",rules);
        if(CalendarMath.supported(j-1))add(out,en?"Vespers on the preceding evening":"Вечірня напередодні",
                LiturgyChants.eveningNotes(j-1,style,en));
        add(out,en?"Hymns of the day":"Піснеспіви дня",HymnCycle.notes(j,style,en));
        add(out,en?"Menaion · proper hymns":"Мінея · окремі піснеспіви",MenaionHymns.serviceNotes(j,style,en));
        add(out,en?"Common Menaion":"Загальна Мінея",CommonMenaion.notes(j,style,en));
        add(out,en?"Psalter · ordinary rule":"Псалтир · рядовий устав",PsalterCycle.notes(j,style,en));
        add(out,en?"Divine Liturgy · chants":"Літургія · піснеспіви",LiturgyChants.notes(j,style,en));
        return out;
    }
    private ServiceTexts(){}
}
