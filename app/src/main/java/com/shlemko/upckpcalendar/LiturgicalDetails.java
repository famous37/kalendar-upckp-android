package com.shlemko.upckpcalendar;
import android.app.AlertDialog;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
final class LiturgicalDetails {
    private static JSONObject cycle;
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
        int fixedKey=LectionaryCycle.fixedKey(date.jdn,date.calendarStyle);
        boolean lordFeastSunday=date.calendarStyle!=CalendarStyle.GREGORIAN&&Math.floorMod(date.jdn,7)==6&&(fixedKey==1225||fixedKey==106);
        if(lordFeastSunday){
            a.ui.heading(body,en?"Festal Matins":"Святкова утреня");
            add(a,body,en?"Nativity or Theophany on Sunday: the festal service replaces the resurrection service (Slavonic Typikon, Dec 24).":"Різдво Христове або Богоявлення в неділю: святкова служба замінює воскресну (слов’янський Типікон, 24 грудня).");
        }
        if(!lordFeastSunday&&(tone>0||matins>0)){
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
        java.util.List<String> rankNotes=ServiceRank.notes(date.jdn,date.calendarStyle,en);
        if(!rankNotes.isEmpty()){
            a.ui.heading(body,en?"Liturgical rank":"Богослужбовий ранг");
            for(String note:rankNotes)add(a,body,note);
        }
        a.ui.heading(body,en?"Fasting and marriage":"Піст і вінчання");
        add(a,body,en?fastEnglish(date.fasting()):date.fasting());
        TypikonRules.FastDegree degree=TypikonRules.fastingDegree(date.jdn,date.calendarStyle);
        String specialFood=brightAnn?(en?"Bright Week: no fasting.":"Світла седмиця: посту немає."):
            paschalAnn!=null?paschalAnn.food(en):holyAnn!=null?holyAnn.food(en):null;
        a.ui.heading(body,en?"Fasting degree":"Ступінь посту");
        add(a,body,specialFood!=null?specialFood:degree.label(en));
        if(specialFood==null&&mark!=null)add(a,body,en?"The special Mark chapter may modify this general degree.":"Особлива Маркова глава може змінювати загальний ступінь посту.");
        a.ui.heading(body,en?"Fasting guidance":"Настанови щодо посту");
        add(a,body,TypikonRules.fastingGuidance(specialFood==null?degree:TypikonRules.FastDegree.SPECIAL,en));
        java.util.List<String> reasons=TypikonRules.wedding(date.jdn,date.calendarStyle,en);
        add(a,body,reasons.isEmpty()?(en?"No restriction found in the general rules; confirm parish feasts locally.":"За загальними правилами видання обмеження не виявлено; храмові свята уточнюються в парафії."):(en?"Marriage is not celebrated: ":"Вінчання не відправляється: ")+String.join("; ",reasons));
        add(a,body,en?"General fasting and marriage provisions. Not a complete Typikon.":"Загальні приписи щодо посту й вінчання. Не повний Типікон.");
        if(holyAnn==null&&paschalAnn==null&&!brightAnn){
            try{
                if(cycle==null)cycle=read(a,"lectionary_cycle.json");
                int j=date.jdn;CalendarStyle style=date.calendarStyle;
                int elapsed=LectionaryCycle.elapsed(j,style),tri=LectionaryCycle.triodionDelta(j,style);
                int ai=LectionaryCycle.apostleIndex(j,style),gi=LectionaryCycle.gospelIndex(j,style);
                boolean winter=LectionaryCycle.winterAdjustment(j,style)&&tri==0&&elapsed>=50;
                boolean collision=mark!=null||!saintNotes.isEmpty()||!meetingNotes.isEmpty()||!cycleNotes.isEmpty()||SundayCycle.majorCollision(j,style);
                a.ui.heading(body,en?"Base lectionary":"Базовий лекціонарій");
                if(style==CalendarStyle.GREGORIAN){
                    add(a,body,en?"The Gregorian Paschalion is not verified against the Slavonic rubrics.":"Григоріанська пасхалія не звірена зі слов’янським уставом.");
                }else{
                    JSONArray pair=null;
                    if(tri!=0)pair=cycle.getJSONObject("triodion").optJSONArray(String.valueOf(tri));
                    else if(elapsed>=0&&elapsed<50)pair=cycle.getJSONArray("pascha").optJSONArray(elapsed);
                    else if(LectionaryCycle.validOrdinary(ai)||LectionaryCycle.validOrdinary(gi)){
                        JSONArray w=cycle.getJSONArray("ordinary");
                        pair=new JSONArray();
                        pair.put(LectionaryCycle.validOrdinary(ai)?w.getJSONArray(ai/7).getJSONArray(ai%7).getString(0):"");
                        pair.put(LectionaryCycle.validOrdinary(gi)?w.getJSONArray(gi/7).getJSONArray(gi%7).getString(1):"");
                    }
                    if(pair!=null){
                        if(!pair.getString(0).isEmpty())add(a,body,(en?"Apostle: ":"Апостол: ")+LectionaryCycle.localize(pair.getString(0),en));
                        else add(a,body,en?"Apostle: substitution not yet resolved.":"Апостол: заміна ще не визначена.");
                        if(!pair.getString(1).isEmpty())add(a,body,(en?"Gospel: ":"Євангеліє: ")+LectionaryCycle.localize(pair.getString(1),en));
                        else add(a,body,en?"Gospel: substitution not yet resolved.":"Євангеліє: заміна ще не визначена.");
                    }else{
                        JSONArray office=tri==0?null:cycle.getJSONObject("lentenOffice").optJSONArray(String.valueOf(tri));
                        if(office!=null){
                            a.ui.heading(body,en?"Hours and Vespers (source in Ukrainian)":"Часи та вечірня");
                            lines(a,body,office);
                        }else if(tri==0||cycle.getJSONObject("additionalOffices").optJSONArray(String.valueOf(tri))==null)add(a,body,en?"No verified base entry for this cycle day.":"Для цього дня циклу немає звіреного базового запису.");
                    }
                    int officeKey=tri!=0?tri:elapsed;
                    JSONArray additional=cycle.getJSONObject("additionalOffices").optJSONArray(String.valueOf(officeKey));
                    if(officeKey==-2){
                        a.ui.heading(body,en?"Matins · Twelve Passion Gospels":"Утреня · дванадцять Страсних Євангелій");
                        String[] passion=LectionaryCycle.passionGospels();
                        for(int i=0;i<passion.length;i++)add(a,body,(i+1)+". "+LectionaryCycle.localize(passion[i],en));
                    }
                    if(additional!=null){
                        a.ui.heading(body,en?"Additional service readings":"Додаткові богослужбові читання");
                        String[][] labels={{"Matins","Утреня"},{"Vespers","Вечірня"},{"First Hour","Перший час"},{"Third Hour","Третій час"},{"Sixth Hour","Шостий час"},{"Ninth Hour","Дев’ятий час"},{"Memorial","За упокій"}};
                        for(int i=0;i<additional.length();i++){
                            JSONArray row=additional.getJSONArray(i);String label=row.getString(0);
                            if(!en)for(String[] l:labels)if(l[0].equals(label)){label=l[1];break;}
                            add(a,body,label+": "+LectionaryCycle.localize(row.getString(1),en));
                        }
                        if(officeKey==48||officeKey==-57||officeKey==-36||officeKey==-29||officeKey==-22)collision=true;
                    }
                    for(String[] weekend:LectionaryCycle.festalWeekends(j,style)){
                        a.ui.heading(body,weekend[en?1:0]);
                        add(a,body,LectionaryCycle.localize(weekend[2],en));
                        add(a,body,LectionaryCycle.localize(weekend[3],en));
                        collision=true;
                    }
                    if(tri==0&&(LectionaryCycle.winterWeekdayRepeat(j,style,false)||LectionaryCycle.winterWeekdayRepeat(j,style,true)))
                        add(a,body,en?"Weekday readings realigned by the Theophany repetition rule.":"Рядові читання вирівняно за правилом Богоявленської відступки.");
                    if(winter)add(a,body,en?"Winter weekend and festal substitutions require the daily rubric.":"Зимові суботні, недільні та святкові заміни потребують звірки за уставом дня.");
                    java.util.List<FixedLectionary.Entry> fixedReadings=FixedLectionary.readings(j,style);
                    fixedReadings.addAll(FixedLectionary.supplementary(j,style));
                    for(FixedLectionary.Entry feast:fixedReadings){
                        a.ui.heading(body,feast.title(en));
                        if(feast.key!=0&&FixedLectionary.conditional(feast,j,style))
                            add(a,body,en?"If the service is appointed on this date.":"Якщо службу призначено на цей день.");
                        if(!feast.matins.isEmpty())add(a,body,(en?"Matins: ":"Утреня: ")+LectionaryCycle.localize(feast.matins,en));
                        add(a,body,(en?"Apostle: ":"Апостол: ")+LectionaryCycle.localize(feast.apostle,en));
                        add(a,body,(en?"Gospel: ":"Євангеліє: ")+LectionaryCycle.localize(feast.gospel,en));
                        collision=true;
                    }
                    if(FixedLectionary.lesserWaterBlessing(j,style)){
                        a.ui.heading(body,en?"Lesser Blessing of Water":"Мале освячення води");
                        add(a,body,LectionaryCycle.localize("Heb 2:11-18",en));
                        add(a,body,LectionaryCycle.localize("Jn 5:1-4",en));
                    }
                    for(boolean nativity:new boolean[]{true,false}){
                        int year=style.date(j)[0];
                        int eve=style.jdn(year,nativity?12:1,nativity?24:5);
                        int hours=FixedLectionary.royalHoursDay(eve);
                        if(j==hours){
                            a.ui.heading(body,nativity?(en?"Royal Hours of Nativity":"Великі часи Різдва"):(en?"Royal Hours of Theophany":"Великі часи Богоявлення"));
                            if(hours!=eve)add(a,body,en?"Transferred to the preceding Friday; no Liturgy on that Friday.":"Перенесено на попередню п’ятницю; літургія цієї п’ятниці не звершується.");
                            String[] labels=en?new String[]{"First Hour","Third Hour","Sixth Hour","Ninth Hour"}:new String[]{"Перший час","Третій час","Шостий час","Дев’ятий час"};
                            String[][] hoursReadings=FixedLectionary.royalHours(nativity);
                            for(int i=0;i<labels.length;i++){
                                add(a,body,labels[i]);
                                // NT readings verified in the Slavonic annual index; OT hour subdivisions under review.
                                for(int k=1;k<hoursReadings[i].length;k++)add(a,body,LectionaryCycle.localize(hoursReadings[i][k],en));
                            }
                            collision=true;
                        }
                        if(j==eve){
                            a.ui.heading(body,nativity?(en?"Nativity Eve · Vespers":"Навечір’я Різдва · вечірня"):(en?"Theophany Eve · Vespers":"Навечір’я Богоявлення · вечірня"));
                            String[][] readings=FixedLectionary.evesVespers(nativity);
                            for(int i=0;i<readings.length;i++)add(a,body,(i+1)+". "+LectionaryCycle.localize(readings[i][0],en));
                            if(nativity){
                                // Slavonic service directions (2019 and 2024):
                                // these readings belong to Vespers even when it is separate.
                                add(a,body,en?(hours==eve?"Joined to the Liturgy of St Basil the Great.":"Vespers served separately from the Liturgy of St John Chrysostom."):(hours==eve?"У поєднанні з літургією святителя Василія Великого.":"Вечірня звершується окремо від літургії святителя Іоана Золотоустого."));
                                add(a,body,LectionaryCycle.localize("Heb 1:1-12",en));
                                add(a,body,LectionaryCycle.localize("Lk 2:1-20",en));
                            }else{
                                add(a,body,en?(hours==eve?"Joined to the Liturgy of St Basil the Great.":"Separate Vespers after the Liturgy of St John Chrysostom (Slavonic rubric)."):(hours==eve?"У поєднанні з літургією святителя Василія Великого.":"Окрема вечірня після літургії святителя Іоана Золотоустого (слов’янський устав)."));
                                add(a,body,LectionaryCycle.localize(FixedLectionary.theophanyEveApostle(eve),en));
                                add(a,body,LectionaryCycle.localize("Lk 3:1-18",en));
                            }
                            collision=true;
                        }
                        if(!nativity&&(j==eve||j==eve+1)){
                            a.ui.heading(body,en?"Great Blessing of Water":"Велике освячення води");
                            for(String reading:new String[]{"Isa 35:1-10","Isa 55:1-13","Isa 12:3-6","1Cor 10:1-4","Mk 1:9-11"})add(a,body,LectionaryCycle.localize(reading,en));
                        }
                    }
                    if(collision)add(a,body,en?"These are source readings, not a resolved combined service; apply the special rubric.":"Це читання окремих циклів, а не остаточний порядок їх поєднання; застосовується особливий устав.");
                }
            }catch(Exception e){add(a,body,en?"Lectionary unavailable.":"Лекціонарій недоступний.");}
        }
        ScrollView scroll=a.ui.scroll(body);
        new AlertDialog.Builder(a).setTitle(en?"Readings and rubrics":"Читання та устав").setView(scroll).setPositiveButton(android.R.string.ok,null).show();
    }
}