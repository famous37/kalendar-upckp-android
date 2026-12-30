package com.shlemko.upckpcalendar;

import java.util.List;
import java.util.ArrayList;

/** Render the calendar's own decisions, including all transfer alternatives.
 * A local parish date never changes the fixed or moveable cycle. */
final class RubricGuide {
    private RubricGuide(){}
    static int key(int[] date){return date[1]*100+date[2];}
    static boolean local(int[] date,int mmdd,CalendarStyle style){
        return key(date)==mmdd;
    }
    static List<String> explain(int j,CalendarStyle style,boolean en,int parish){
        List<String> out=new ArrayList<>();
        if(!CalendarMath.supported(j))return out;
        int[] date=style.date(j);
        if(local(date,parish,style)){
            out.add(en?"Parish feast · Your local date. Confirm the vigil, combinations and any transfers with your priest.":
                    "Храмове свято · Ваша місцева дата. Бдіння, поєднання й перенесення служб звірте зі священником.");
        }
        int year=CalendarMath.fromJulianDayGregorian(j)[0];
        int p=style.pascha(year);
        out.add((en?"Pascha this year · ":"Пасха цього року · ")+SaintCoincidences.date(p,en)+
                (en?" (civil date)":" (цивільна дата)"));
        if(style==CalendarStyle.GREGORIAN){
            out.add(en?"The Gregorian Paschalion has no verified Slavonic service combinations in this edition.":
                    "Для григоріянської пасхалії в цьому виданні немає звірених поєднань служб за слов’янським уставом.");
            return out;
        }
        ServiceRank.Rank rank=ServiceRank.serviceRank(j,style);
        out.add(rank==null?(en?"This edition gives no definite Menaion rank for this date.":
                "На цю дату видання не подає однозначного ранґу служби Мінеї."):
                (en?"Typikon, chapter 47 · ":"Типікон, глава 47 · ")+rank.label(en));
        TypikonRules.MarkChapter mark=TypikonRules.markChapter(j,style);
        if(mark!=null){
            out.add((en?"Consult the Mark chapter for this combination · ":"Для цього збігу звірте Маркову главу · ")+mark.label(en));
        }
        TypikonRules.AnnunciationLiturgy ann=TypikonRules.annunciationLiturgy(j,style);
        if(ann!=null)out.add(ann.label(en));
        for(FixedLectionary.Entry e:FixedLectionary.ENTRIES){
            if(e.transfer.isEmpty())continue;
            int fixed=style.jdn(date[0],e.key/100,e.key%100);
            int[] possible=FixedLectionary.serviceDates(e,date[0],style);
            if(possible.length==0||possible.length==1&&possible[0]==fixed)continue;
            boolean applies=j==fixed;
            StringBuilder dates=new StringBuilder();
            for(int candidate:possible){
                if(j==candidate)applies=true;
                if(dates.length()>0)dates.append(en?" or ":" або ");
                dates.append(SaintCoincidences.date(candidate,en));
            }
            if(applies)out.add(e.title(en)+(en?" · commemoration ":" · пам’ять ")+SaintCoincidences.date(fixed,en)+
                    (possible.length>1?(en?". Possible service dates · ":". Можливі дати служби · "):
                    (en?". Service transferred to ":". Службу перенесено на "))+dates+(en?" (civil dates)":" (цивільні дати)"));
        }
        for(String line:MeetingCycle.notes(j,style,en))if(!out.contains(line))out.add(line);
        for(String line:SaintCoincidences.notes(j,style,en))if(!out.contains(line))out.add(line);
        out.add(en?"The Menaion gives fixed commemorations. The Triodion and Pentecostarion follow Pascha. The Octoechos provides the weekly tones.":
                "Мінея містить нерухомі пам’яті. Пісна й Цвітна Тріоді залежать від дати Пасхи. Октоїх подає тижневі гласи.");
        out.add(en?"General provisions · UOC-KP Church Calendar, 2019, pp. 4–5. Local appointments are made in the parish.":
                "Загальні приписи · Церковний календар УПЦ КП на 2019 рік, с. 4–5. Місцевий порядок визначають у парафії.");
        return out;
    }
}
