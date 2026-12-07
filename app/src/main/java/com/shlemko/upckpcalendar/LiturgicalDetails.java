package com.shlemko.upckpcalendar;
import android.app.AlertDialog;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
final class LiturgicalDetails {
    private static JSONObject archive,editions,cycle;
    private static JSONObject read(MainActivity a,String file) throws Exception {
        try(InputStream in=a.getAssets().open(file); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            return new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
        }
    }
    private static void add(MainActivity a,LinearLayout box,String s){if(!s.isEmpty()){TextView t=a.ui.text(s,15,a.ui.ink);t.setTextIsSelectable(true);a.ui.above(box,t,5);}}
    private static void lines(MainActivity a,LinearLayout box,JSONArray arr){if(arr!=null)for(int i=0;i<arr.length();i++)add(a,box,arr.optString(i));}
    private static String fastEnglish(String s) {
        if(s.contains("Великий")) return "Great Lent";
        if(s.contains("Страсний")) return "Holy Week";
        if(s.contains("Петрів")) return "Apostles’ Fast";
        if(s.contains("Успенський")) return "Dormition Fast";
        if(s.contains("Різдвяний")) return "Nativity Fast";
        if(s.contains("Одноденний")) return "One-day fast";
        if(s.contains("Сирний")) return "Cheesefare · no meat";
        if(s.contains("Суцільний")||s.contains("Святки")) return "Fast-free period";
        if(s.startsWith("Середа")) return "Wednesday fast";
        if(s.startsWith("П’ятниця")) return "Friday fast";
        return "No fast marked";
    }
    static void show(MainActivity a,ChurchDate date) {
        boolean en=ChurchDate.language.getLanguage().equals("en");
        LinearLayout body=a.ui.column();a.ui.pad(body,18,8,18,16);
        int tone=SundayCycle.tone(date.jdn,date.calendarStyle),matins=SundayCycle.matins(date.jdn,date.calendarStyle),sunday=SundayCycle.sundayAfterPentecost(date.jdn,date.calendarStyle);
        if(tone>0||matins>0){
            a.ui.heading(body,en?"Sunday cycle":"Недільний цикл");
            if(sunday>0)add(a,body,(en?"Sunday after Pentecost: ":"Неділя після П’ятидесятниці: ")+sunday);
            if(tone>0)add(a,body,(en?"Cycle tone: ":"Глас циклу: ")+tone);
            if(matins>0)add(a,body,(en?"Base resurrection Matins Gospel: ":"Чергове воскресне Євангеліє утрені: ")+matins+" · "+SundayCycle.reference(matins,en));
            add(a,body,en?"The feast or saint may replace the ordinary reading. Consult the daily rubric.":"Свято або пам’ять святого можуть замінити чергове читання. Звіряйте з уставом дня.");
        }
        if(SundayCycle.majorCollision(date.jdn,date.calendarStyle))
            add(a,body,en?"Festal service: ordinary readings alone are insufficient.":"Святкова служба: лише рядових читань недостатньо.");
        TypikonRules.MarkChapter mark=TypikonRules.markChapter(date.jdn,date.calendarStyle);
        if(mark!=null){
            a.ui.heading(body,en?"Special service coincidence":"Особливий уставний збіг");
            add(a,body,mark.label(en));
            add(a,body,en?"Consult the corresponding Mark chapter for the combination or transfer of services and readings.":"Поєднання або перенесення служб та читань визначається відповідною Марковою главою.");
        }
        TypikonRules.AnnunciationLiturgy ann=TypikonRules.annunciationLiturgy(date.jdn,date.calendarStyle);
        if(ann!=null){
            a.ui.heading(body,en?"Annunciation · Divine Liturgy":"Благовіщення · Божественна літургія");
            add(a,body,ann.label(en));
            add(a,body,en?"Printed Slavonic Typikon, chapter 48, March 25–26. This determines the type of liturgy, not the entire order or readings.":"Друкований слов’янський Типікон, глава 48, 25–26 березня. Визначено вид літургії, а не весь порядок служби чи зачала.");
        }
        AnnunciationHolyWeek holyAnn=AnnunciationHolyWeek.of(date.jdn,date.calendarStyle);
        if(holyAnn!=null){
            a.ui.heading(body,en?"Order of services · Holy Week":"Порядок богослужінь · Страсна седмиця");
            for(String rubric:holyAnn.rubrics(en))add(a,body,rubric);
            a.ui.heading(body,en?"Matins and Liturgy readings":"Читання утрені та літургії");
            for(String reading:holyAnn.readings(en))add(a,body,reading);
            add(a,body,en?"The Hours and Old Testament readings are not yet fully indexed.":"Читання часів та паремії ще не повністю опрацьовано.");
        }
        AnnunciationPaschal paschalAnn=AnnunciationPaschal.of(date.jdn,date.calendarStyle);
        if(paschalAnn!=null){
            a.ui.heading(body,en?"Special order of services":"Особливий порядок богослужінь");
            for(String rubric:paschalAnn.rubrics(en))add(a,body,rubric);
            a.ui.heading(body,en?"Selected Matins and Liturgy readings":"Основні читання утрені та літургії");
            for(String reading:paschalAnn.readings(en))add(a,body,reading);
            add(a,body,en?"Composite Gospel subdivisions and the full Hours and Old Testament readings require further verification.":"Межі складених Євангелій, повні читання часів та паремій ще потребують звірки.");
        }
        java.util.List<String> cycleNotes=AnnunciationCycle.notes(date.jdn,date.calendarStyle,en);
        if(!cycleNotes.isEmpty()){
            a.ui.heading(body,en?"Annunciation cycle":"Святковий цикл Благовіщення");
            for(String note:cycleNotes)add(a,body,note);
        }
        boolean brightAnn=AnnunciationCycle.bright(date.jdn,date.calendarStyle);
        if(brightAnn){
            a.ui.heading(body,en?"Bright Week · order of services":"Світла седмиця · порядок богослужінь");
            for(String rubric:AnnunciationCycle.brightRubrics(en))add(a,body,rubric);
            a.ui.heading(body,en?"Matins and Liturgy readings":"Читання утрені та літургії");
            for(String reading:AnnunciationCycle.brightReadings(AnnunciationCycle.feastDelta(date.jdn,date.calendarStyle),en))add(a,body,reading);
        }
        java.util.List<String> meetingNotes=MeetingCycle.notes(date.jdn,date.calendarStyle,en);
        if(!meetingNotes.isEmpty()){
            a.ui.heading(body,en?"Meeting of the Lord · festal cycle":"Стрітення Господнє · святковий цикл");
            for(String note:meetingNotes)add(a,body,note);
        }
        java.util.List<String> saintNotes=SaintCoincidences.notes(date.jdn,date.calendarStyle,en);
        if(!saintNotes.isEmpty()){
            a.ui.heading(body,en?"Saints · special service rules":"Пам’яті святих · особливі уставні приписи");
            for(String note:saintNotes)add(a,body,note);
        }
        a.ui.heading(body,en?"Fasting and marriage":"Піст і вінчання");
        add(a,body,en?fastEnglish(date.fasting()):date.fasting());
        add(a,body,brightAnn?(en?"Bright Week: no fasting.":"Світла седмиця: посту немає."):paschalAnn!=null?paschalAnn.food(en):holyAnn!=null?holyAnn.food(en):mark==null?TypikonRules.food(date.jdn,date.calendarStyle,en):
            (en?"Food permissions for this coincidence require the special rubric.":"Ступінь посту при цьому збігу визначається особливим уставним приписом."));
        java.util.List<String> reasons=TypikonRules.wedding(date.jdn,date.calendarStyle,en);
        add(a,body,reasons.isEmpty()?(en?"No restriction found in the general rules; confirm parish feasts locally.":"За загальними правилами видання обмеження не виявлено; храмові свята уточнюються в парафії."):(en?"Marriage is not celebrated: ":"Вінчання не відправляється: ")+String.join("; ",reasons));
        add(a,body,en?"General provisions: UOC-KP calendar 2019, pp. 4–5. Not a complete Typikon.":"Загальні приписи: календар УПЦ КП 2019, с. 4–5. Не повний Типікон.");
        try {
            if(archive==null)archive=read(a,"source_calendar_2019.json");
            if(editions==null)editions=read(a,"reading_corrections_2019.json");
            if(cycle==null)cycle=read(a,"lectionary_base_2018_2019.json");
            String key=String.format(Locale.ROOT,"%04d-%02d-%02d",date.civil[0],date.civil[1],date.civil[2]);
            JSONObject day=null;
            if(date.calendarStyle==CalendarStyle.JULIAN){JSONArray ds=archive.getJSONArray("days");for(int i=0;i<ds.length();i++){JSONObject d=ds.getJSONObject(i);if(key.equals(d.optString("civil_date"))){day=d;break;}}}
            if(day!=null){
                a.ui.heading(body,en?"Readings · 2019 Ukrainian source":"Читання · видання 2019 року");
                JSONObject edited=editions.optJSONObject(key);
                lines(a,body,edited==null?day.optJSONArray("readings"):edited.optJSONArray("readings"));
                if(edited!=null){JSONArray notes=edited.optJSONArray("notes");for(int i=0;i<notes.length();i++)add(a,body,notes.getJSONObject(i).optString("reason"));}
                a.ui.heading(body,en?"Daily rubrics and commemorations (Ukrainian source)":"Уставні замітки й пам’яті першоджерела");
                lines(a,body,day.optJSONArray("rubrics"));lines(a,body,day.optJSONArray("commemorations"));
                add(a,body,(en?"Source pages: ":"Сторінки першоджерела: ")+day.optJSONArray("source_pages"));
            } else if(holyAnn==null&&paschalAnn==null&&!brightAnn) {
                int delta=date.jdn-date.calendarStyle.pascha(date.civil[0]);
                JSONObject entry=date.calendarStyle==CalendarStyle.GREGORIAN?null:cycle.optJSONObject(String.valueOf(delta));
                a.ui.heading(body,en?"Base readings":"Базові читання");
                if(mark!=null||!saintNotes.isEmpty()||!meetingNotes.isEmpty()||!cycleNotes.isEmpty())add(a,body,en?"The base cycle does not resolve the readings for this coincidence.":"Базовий цикл не визначає остаточних читань при цьому збігу.");
                if(entry!=null){lines(a,body,entry.optJSONArray("readings"));add(a,body,en?"Concordant readings in the 2018 and 2019 editions (Ukrainian). Not a complete daily lectionary.":"Збіги видань 2018 і 2019 років. Не повний лекціонарій дня; святкові збіги потребують звірки.");}
                else add(a,body,en?"No verified base reading for this date.":"Для цієї дати немає звіреного базового читання.");
            }
        }catch(Exception e){add(a,body,en?"Source unavailable.":"Джерело недоступне.");}
        ScrollView scroll=a.ui.scroll(body);
        new AlertDialog.Builder(a).setTitle(en?"Readings and rubrics":"Читання та устав").setView(scroll).setPositiveButton(android.R.string.ok,null).show();
    }
}