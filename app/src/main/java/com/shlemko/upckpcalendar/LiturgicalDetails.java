package com.shlemko.upckpcalendar;
import android.app.AlertDialog;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
final class LiturgicalDetails {
    private static volatile JSONObject cycle;
    private static JSONObject read(android.content.Context a,String file) throws Exception {
        try(InputStream in=a.getAssets().open(file); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            return new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
        }
    }
    // Validate the entire index before publishing the cached corpus; a malformed
    // asset must not silently turn a missing entry into a different day's reading.
    static void validateCycle(JSONObject data) throws JSONException {
        FinnishReadings.validate(data);
        JSONArray pascha=data.getJSONArray("pascha"),ordinary=data.getJSONArray("ordinary");
        if(pascha.length()!=50||ordinary.length()!=33)throw new JSONException("Invalid lectionary cycle length");
        for(int i=0;i<50;i++)validatePair(pascha.getJSONArray(i));
        for(int w=0;w<33;w++){
            JSONArray week=ordinary.getJSONArray(w);
            if(week.length()!=(w==32?6:7))throw new JSONException("Invalid lectionary week "+(w+1));
            for(int d=0;d<week.length();d++)validatePair(week.getJSONArray(d));
        }
        JSONObject tri=data.getJSONObject("triodion");
        int[] expected={-77,-70,-69,-68,-67,-66,-65,-64,-63,-62,-61,-60,-59,-58,-57,-56,-55,-54,-52,-50,-49,-43,-42,-36,-35,-29,-28,-22,-21,-15,-14,-8,-7,-3,-1};
        if(tri.length()!=expected.length)throw new JSONException("Invalid Triodion inventory");
        for(int d:expected)validatePair(tri.getJSONArray(String.valueOf(d)));
        for(String name:new String[]{"seasonalOffice","additionalOffices"}){
            JSONObject office=data.getJSONObject(name);
            java.util.Iterator<String> keys=office.keys();
            while(keys.hasNext()){
                String key=keys.next();
                JSONArray rows=office.getJSONArray(key);
                if(rows.length()==0)throw new JSONException("Empty service readings "+name+" "+key);
                for(int i=0;i<rows.length();i++)validatePair(rows.getJSONArray(i));
            }
        }
    }
    private static void validatePair(JSONArray pair) throws JSONException {
        if(pair.length()!=2||pair.getString(0).trim().isEmpty()||pair.getString(1).trim().isEmpty())
            throw new JSONException("Incomplete reading or service reference");
    }
    interface Sink {
        void heading(String label);
        void add(String text);
        default void rubric(String label){heading(label);}
        default void note(String text){add(text);}
        // Optional structured output. Existing display and print sinks keep their original order.
        int GENERAL=0, VESPERS=1, MATINS=2, HOURS=3, LITURGY=4, OTHER=5;
        default void office(int target){}
        default void finishServices(){}
        default void part(int target,String line){office(target);add(line);}
        // A short contextual label belongs to the following readings, even when a
        // summary omits the Apostle and the full rubric between it and the Gospel.
        default void cue(String line,String label){add(line);}
        default void parishCondition(boolean en){
            cue(en?"According to the local service appointment.":"За призначенням служби в парафії.",
                en?"If appointed in the parish":"Якщо призначено в парафії");
        }
    }
    // Both Annunciation orders begin with a single Matins Gospel. Their remaining
    // readings belong to the Liturgy, never to every service as a general rubric.
    static void combinedReadings(Sink sink,java.util.List<String> readings,boolean en){
        if(readings.isEmpty())return;
        sink.heading(en?"Matins readings":"Читання утрені");
        sink.part(Sink.MATINS,readings.get(0));
        if(readings.size()>1){
            sink.heading(en?"Liturgy readings":"Читання літургії");
            sink.office(Sink.LITURGY);
            for(int i=1;i<readings.size();i++)sink.add(readings.get(i));
        }
    }
    private static void showTransferred(Sink sink,JSONObject data,int source,CalendarStyle style,boolean en) throws JSONException {
        int ai=LectionaryCycle.apostleIndex(source,style),gi=LectionaryCycle.gospelIndex(source,style);
        JSONArray ordinary=data.getJSONArray("ordinary");
        String ap=ordinary.getJSONArray(ai/7).getJSONArray(ai%7).getString(0);
        String gospel=ordinary.getJSONArray(gi/7).getJSONArray(gi%7).getString(1);
        if(ap.isEmpty()||gospel.isEmpty())return;
        String day=SaintCoincidences.date(source,en);
        sink.cue((en?"Readings transferred from ":"Читання, перенесені з ")+day,
                (en?"Transferred from ":"Перенесено з ")+day);
        sink.add((en?"Apostle: ":"Апостол: ")+LectionaryCycle.localize(ap,en));
        sink.add((en?"Gospel: ":"Євангеліє: ")+LectionaryCycle.localize(gospel,en));
    }
    private static void showHolyFridayHours(Sink sink,boolean en){
        sink.rubric(en?"Royal Hours":"Великі часи");
        sink.office(Sink.HOURS);
        String[] labels=en?new String[]{"First Hour","Third Hour","Sixth Hour","Ninth Hour"}:new String[]{"Перший час","Третій час","Шостий час","Дев’ятий час"};
        String[][] hours=LectionaryCycle.holyFridayHours();
        for(int i=0;i<hours.length;i++){
            sink.cue(labels[i],labels[i]);
            for(String reading:hours[i])sink.add(LectionaryCycle.localize(reading,en));
        }
    }
    static String fastEnglish(String s) {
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
        boolean en=date.locale.getLanguage().equals("en");
        LinearLayout page=a.ui.page();
        CalendarUi.dayHeader(a,page,date);
        class Sections implements Sink{
            LinearLayout body=page;
            boolean linked,skipSchedule;
            public void finishServices(){
                linked=a.ui.psalterLink(a,page,date,en);
                body=a.ui.supplement(page,en);
            }
            final boolean showDiet=CalendarPreferences.showDietaryDetails(a,date);
            boolean suppressFood;
            public void heading(String label){
                skipSchedule=linked&&label.equals(en?"Psalter · ordinary rule":"Псалтир · рядовий устав");
                if(skipSchedule)return;
                suppressFood=!showDiet&&label.equals(en?"Fasting":"Піст");
                a.ui.heading(body,label);
                if(suppressFood){
                    String summary=en?fastEnglish(date.fasting()):date.fasting();
                    if(summary.startsWith(en?"Cheesefare":"Сирний"))summary=summary.split(" · ")[0];
                    a.ui.above(body,a.ui.metadata(summary,a.ui.muted),6);
                }
            }
            public void add(String text){
                if(skipSchedule||suppressFood||text.isEmpty())return;
                TextView t=a.ui.reading(text,CalendarUi.READING_SP,a.ui.ink);
                t.setTextIsSelectable(true);
                ScriptureReader.bind(a,t,text,en);
                a.ui.above(body,t,5);
            }
            public void rubric(String label){
                TextView h=a.ui.sectionLabel(label);
                if(android.os.Build.VERSION.SDK_INT>=28)h.setAccessibilityHeading(true);
                a.ui.above(body,h,16);
            }
            public void note(String text){a.ui.above(body,a.ui.metadata(text,a.ui.muted),6);}
        }
        Sections sections=new Sections();
        TypikonRules.FastDegree guidance=collect(a,date,sections);
        if(sections.showDiet)a.ui.above(sections.body,a.ui.link(R.drawable.ic_leaf,en?"Fasting guidance":"Настанови щодо посту","",()->
            CalendarDialog.message(a,en?"Fasting guidance":"Настанови щодо посту",
                TypikonRules.fastingGuidance(guidance,en))),12);
        CalendarDialog.read(a,en?"Daily readings":"Читання дня",a.ui.scroll(page));
    }

    // Finnish Gregorian Paschalion uses the same offline reader and print sink.
    // Do not run the Slavonic local-service branches after selecting this mode.
    private static TypikonRules.FastDegree collectGregorian(android.content.Context a,ChurchDate date,Sink sink,boolean en){
        int j=date.jdn;
        CalendarStyle style=date.calendarStyle;
        String service=FinnishRules.seasonalLiturgy(j,en);
        if(!service.isEmpty()){
            sink.heading(en?"Order of services":"Богослужіння");
            sink.add(service);
        }
        try{
            if(cycle==null){
                JSONObject loaded=read(a,"lectionary_cycle.json");
                validateCycle(loaded);
                cycle=loaded;
            }
            JSONArray exact=FinnishReadings.at(cycle,j);
            if(exact!=null){
                int tone=SundayCycle.tone(j,style),sunday=SundayCycle.sundayAfterPentecost(j,style);
                if(LectionaryCycle.elapsed(j,style)==49||LectionaryCycle.fixedLordFeast(j,style))tone=0;
                if(tone>0||sunday>0){
                    sink.heading(en?"Sunday cycle":"Недільний цикл");
                    if(sunday>0)sink.add((en?"Sunday after Pentecost: ":"Неділя після П’ятидесятниці: ")+sunday);
                    if(tone>0)sink.add((en?"Tone: ":"Глас: ")+tone);
                }
                FinnishReadings.render(cycle,exact,sink,en);
            }else GregorianReferenceReadings.collect(cycle,date,sink);
        }catch(Exception e){
            android.util.Log.e("LiturgicalDetails","Unable to load Finnish lectionary",e);
            sink.note(en?"Readings unavailable.":"Читання недоступні.");
        }
        sink.finishServices();
        java.util.List<String> psalter=PsalterCycle.notes(j,style,en);
        if(!psalter.isEmpty()){
            sink.heading(en?"Psalter · ordinary rule":"Псалтир · рядовий устав");
            for(String line:psalter)sink.add(line);
        }
        TypikonRules.FastDegree degree=TypikonRules.fastingDegree(j,style);
        sink.heading(en?"Fasting":"Піст");
        if(!date.fasting().equals(LiturgicalCalendar.NO_FAST_MARK))sink.add(en?fastEnglish(date.fasting()):date.fasting());
        sink.add(FinnishRules.fastingLabel(j,en));
        sink.heading(en?"Marriage":"Вінчання");
        java.util.List<String> reasons=FinnishRules.weddingReasons(j,en);
        if(!reasons.isEmpty())sink.add((en?"Marriage is not celebrated: ":"Вінчання не відправляється: ")+String.join("; ",reasons));
        else sink.add(FinnishRules.weddingAdvisory(j,en));
        return degree;
    }

    /** Shared text source for the screen and offline printed calendar. */
    static TypikonRules.FastDegree collect(android.content.Context a,ChurchDate date,Sink sink){
        boolean en=date.locale.getLanguage().equals("en");
        if(date.calendarStyle==CalendarStyle.GREGORIAN)return collectGregorian(a,date,sink,en);
        int tone=SundayCycle.tone(date.jdn,date.calendarStyle),matins=SundayCycle.matins(date.jdn,date.calendarStyle),sunday=SundayCycle.sundayAfterPentecost(date.jdn,date.calendarStyle);
        int fixedKey=LectionaryCycle.fixedKey(date.jdn,date.calendarStyle);
        boolean lordFeast=date.calendarStyle!=CalendarStyle.GREGORIAN&&LectionaryCycle.fixedLordFeast(date.jdn,date.calendarStyle);
        boolean lordFeastSunday=lordFeast&&Math.floorMod(date.jdn,7)==6;
        // Pentecost uses festal propers rather than the ordinary Sunday tone.
        if(date.jdn-SundayCycle.previousPascha(date.jdn,date.calendarStyle)==49)tone=0;
        if(!lordFeastSunday&&(tone>0||matins>0)){
            sink.heading(en?"Sunday cycle":"Недільний цикл");
            if(sunday>0)sink.add((en?"Sunday after Pentecost: ":"Неділя після П’ятидесятниці: ")+sunday);
            if(tone>0)sink.add((en?"Tone: ":"Глас: ")+tone);
            // UOC-KP 2019: Annunciation and Prince Volodymyr use their proper
            // Matins Gospel at the documented Sunday coincidences.
            boolean festalMatins=date.calendarStyle!=CalendarStyle.GREGORIAN&&(fixedKey==325||fixedKey==715||MeetingCycle.festalMatins(date.jdn,date.calendarStyle));
            if(matins>0&&!festalMatins)sink.part(Sink.MATINS,(en?"Resurrection Matins Gospel (ordinary cycle): ":"Воскресне Євангеліє утрені (рядовий цикл): ")+matins+" · "+SundayCycle.reference(matins,en));
        }
        TypikonRules.MarkChapter mark=TypikonRules.markChapter(date.jdn,date.calendarStyle);
        TypikonRules.AnnunciationLiturgy ann=TypikonRules.annunciationLiturgy(date.jdn,date.calendarStyle);
        if(ann!=null){
            sink.heading(en?"Annunciation · Divine Liturgy":"Благовіщення · Божественна літургія");
            sink.add(ann.label(en));
        }
        AnnunciationHolyWeek holyAnn=AnnunciationHolyWeek.of(date.jdn,date.calendarStyle);
        if(holyAnn!=null){
            sink.heading(en?"Order of services · Holy Week":"Порядок богослужінь · Страсна седмиця");
            for(String rubric:holyAnn.rubrics(en))sink.add(rubric);
            combinedReadings(sink,holyAnn.readings(en),en);
        }
        AnnunciationPaschal paschalAnn=AnnunciationPaschal.of(date.jdn,date.calendarStyle);
        if(paschalAnn!=null){
            sink.heading(en?"Special order of services":"Особливий порядок богослужінь");
            for(String rubric:paschalAnn.rubrics(en))sink.add(rubric);
            sink.heading(en?"Matins readings":"Читання утрені");
            sink.office(Sink.MATINS);
            for(String reading:paschalAnn.matinsReadings(en))sink.add(reading);
            if(paschalAnn.delta==-2)showHolyFridayHours(sink,en);
            sink.heading(en?"Liturgy readings":"Читання літургії");
            sink.office(Sink.LITURGY);
            java.util.List<String> eucharistic=paschalAnn.readings(en);
            for(int i=1;i<eucharistic.size();i++)sink.add(eucharistic.get(i));
        }
        java.util.List<String> cycleNotes=AnnunciationCycle.notes(date.jdn,date.calendarStyle,en);
        if(!cycleNotes.isEmpty()){
            sink.heading(en?"Annunciation cycle":"Святковий цикл Благовіщення");
            for(String note:cycleNotes)sink.add(note);
        }
        boolean brightAnn=AnnunciationCycle.bright(date.jdn,date.calendarStyle);
        if(brightAnn){
            sink.heading(en?"Bright Week · order of services":"Світла седмиця · порядок богослужінь");
            for(String rubric:AnnunciationCycle.brightRubrics(en))sink.add(rubric);
            combinedReadings(sink,AnnunciationCycle.brightReadings(AnnunciationCycle.feastDelta(date.jdn,date.calendarStyle),en),en);
        }
        java.util.List<String> meetingNotes=MeetingCycle.notes(date.jdn,date.calendarStyle,en);
        if(!meetingNotes.isEmpty()){
            sink.heading(en?"Meeting of the Lord · festal cycle":"Стрітення Господнє · святковий цикл");
            for(String note:meetingNotes)sink.add(note);
        }
        java.util.List<String> saintNotes=SaintCoincidences.notes(date.jdn,date.calendarStyle,en);
        if(!saintNotes.isEmpty()){
            sink.heading(en?"Saints · special service rules":"Пам’яті святих · особливі уставні приписи");
            for(String note:saintNotes)sink.add(note);
        }
        if(holyAnn==null&&paschalAnn==null&&!brightAnn){
            if(ann==null&&!lordFeast){
                LectionaryCycle.SeasonalLiturgy kind=LectionaryCycle.seasonalLiturgy(date.jdn,date.calendarStyle);
                if(kind!=null){
                    sink.heading(en?"Order of services":"Богослужіння");
                    switch(kind){
                        case BASIL: sink.add(en?"Liturgy of St Basil the Great":"Літургія святителя Василія Великого");break;
                        case CHRYSOSTOM: sink.add(en?"Liturgy of St John Chrysostom":"Літургія святителя Іоана Золотоустого");break;
                        case PRESANCTIFIED: sink.add(en?"Liturgy of the Presanctified Gifts":"Літургія Передосвячених Дарів");break;
                        case NO_LITURGY: sink.add(en?"No Liturgy under the ordinary seasonal rule.":"За звичайним уставом дня літургія не звершується.");break;
                        case NO_FULL_LITURGY: sink.add(en?"Hours and Vespers; the Presanctified Liturgy may be appointed for a feast.":"Часи та вечірня; у разі святкової служби можливе звершення літургії Передосвячених Дарів.");break;
                    }
                }
            }
            try{
                if(cycle==null){
                    JSONObject loaded=read(a,"lectionary_cycle.json");
                    validateCycle(loaded);
                    cycle=loaded;
                }
                int j=date.jdn;CalendarStyle style=date.calendarStyle;
                int elapsed=LectionaryCycle.elapsed(j,style),tri=LectionaryCycle.triodionDelta(j,style);
                int ai=LectionaryCycle.apostleIndex(j,style),gi=LectionaryCycle.gospelIndex(j,style);
                boolean winter=LectionaryCycle.winterAdjustment(j,style)&&tri==0&&elapsed>=50;
                boolean unresolvedCollision=false;
                boolean omitOrdinary=LectionaryCycle.replacesOrdinaryLiturgy(j,style);
                boolean incomplete=false;
                {
                    JSONArray pair=null;
                    if(tri!=0)pair=cycle.getJSONObject("triodion").optJSONArray(String.valueOf(tri));
                    else if(elapsed>=0&&elapsed<50)pair=cycle.getJSONArray("pascha").optJSONArray(elapsed);
                    else if(LectionaryCycle.validOrdinary(ai)&&LectionaryCycle.validOrdinary(gi)){
                        JSONArray w=cycle.getJSONArray("ordinary");
                        pair=new JSONArray();
                        pair.put(LectionaryCycle.validOrdinary(ai)?w.getJSONArray(ai/7).getJSONArray(ai%7).getString(0):"");
                        pair.put(LectionaryCycle.validOrdinary(gi)?w.getJSONArray(gi/7).getJSONArray(gi%7).getString(1):"");
                    }
                    if(!omitOrdinary&&pair!=null){
                        int[] transferred=LectionaryCycle.ordinaryTransferSources(j,style);
                        if(!pair.getString(0).isEmpty()||!pair.getString(1).isEmpty())sink.heading(en?"Daily readings":"Рядові читання");
                        sink.office(Sink.LITURGY);
                        for(int source:transferred)if(source<j)showTransferred(sink,cycle,source,style,en);
                        if(transferred.length>0)sink.cue(en?"Readings of the day":"Читання дня","");
                        if(!pair.getString(0).isEmpty())sink.add((en?"Apostle: ":"Апостол: ")+LectionaryCycle.localize(pair.getString(0),en));
                        else incomplete=true;
                        if(!pair.getString(1).isEmpty())sink.add((en?"Gospel: ":"Євангеліє: ")+LectionaryCycle.localize(pair.getString(1),en));
                        else incomplete=true;
                        for(int source:transferred)if(source>j)showTransferred(sink,cycle,source,style,en);
                    }else if(!omitOrdinary){
                        if(tri==0||(cycle.getJSONObject("seasonalOffice").optJSONArray(String.valueOf(tri))==null
                                &&cycle.getJSONObject("additionalOffices").optJSONArray(String.valueOf(tri))==null))incomplete=true;
                    }
                    JSONArray seasonal=tri==0?null:cycle.getJSONObject("seasonalOffice").optJSONArray(String.valueOf(tri));
                    if(seasonal!=null&&!lordFeast){
                        sink.heading(en?"Old Testament readings":"Старозавітні читання");
                        String last="";
                        for(int n=0;n<seasonal.length();n++){
                            JSONArray row=seasonal.getJSONArray(n);
                            String label=row.getString(0);
                            if(!label.equals(last)){
                                String localized=LectionaryCycle.seasonalService(label,en);
                                sink.office(label.equals("Vespers")?Sink.VESPERS:label.equals("Matins")?Sink.MATINS:Sink.HOURS);
                                sink.add(localized);last=label;
                            }
                            sink.add(LectionaryCycle.localize(row.getString(1),en));
                        }
                    }
                    int officeKey=tri!=0?tri:elapsed;
                    JSONArray additional=cycle.getJSONObject("additionalOffices").optJSONArray(String.valueOf(officeKey));
                    if(officeKey==-2){
                        sink.heading(en?"Matins · Twelve Passion Gospels":"Утреня · дванадцять Страсних Євангелій");
                        sink.office(Sink.MATINS);
                        String[] passion=LectionaryCycle.passionGospels();
                        for(int i=0;i<passion.length;i++)sink.add((i+1)+". "+LectionaryCycle.localize(passion[i],en));
                        showHolyFridayHours(sink,en);
                    }
                    SaintCoincidences.MemorialAppointment memorial=SaintCoincidences.memorialAppointment(j,style);
                    if(additional!=null){
                        boolean additionalHeading=false;
                        String[][] labels={{"Matins","Утреня"},{"Vespers","Вечірня"},{"First Hour","Перший час"},{"Third Hour","Третій час"},{"Sixth Hour","Шостий час"},{"Ninth Hour","Дев’ятий час"},{"Memorial","За упокій"}};
                        for(int i=0;i<additional.length();i++){
                            JSONArray row=additional.getJSONArray(i);String label=row.getString(0);
                            if(officeKey==-2&&label.endsWith("Hour"))continue; // already shown with the prophecies
                            int service=label.equals("Matins")?Sink.MATINS:label.equals("Vespers")?Sink.VESPERS:
                                    label.endsWith("Hour")?Sink.HOURS:Sink.OTHER;
                            boolean memorialReading=label.equals("Memorial");
                            if(memorialReading&&memorial==SaintCoincidences.MemorialAppointment.OMITTED)continue;
                            if(!additionalHeading){sink.heading(en?"Additional service readings":"Додаткові богослужбові читання");additionalHeading=true;}
                            if(memorialReading&&memorial==SaintCoincidences.MemorialAppointment.CONDITIONAL)
                                label=en?"Memorial (if the festal service is not appointed today)":"За упокій (якщо сьогодні не призначено святкову службу)";
                            else if(!en)for(String[] l:labels)if(l[0].equals(label)){label=l[1];break;}
                            sink.part(service,label+": "+LectionaryCycle.localize(row.getString(1),en));
                        }
                        if(memorial==SaintCoincidences.MemorialAppointment.CONDITIONAL)unresolvedCollision=true;
                    }
                    java.util.List<String[]> weekends=LectionaryCycle.festalWeekends(j,style);
                    if(weekends.size()>1&&!lordFeast&&!LectionaryCycle.noLiturgyRoyalHours(j,style)&&!LectionaryCycle.meetingOnlyLiturgy(j,style))unresolvedCollision=true;
                    for(String[] weekend:weekends){
                        if(lordFeast||LectionaryCycle.noLiturgyRoyalHours(j,style)||LectionaryCycle.meetingOnlyLiturgy(j,style))continue;
                        sink.heading(weekend[en?1:0]);
                        sink.office(Sink.LITURGY);
                        sink.add(LectionaryCycle.localize(weekend[2],en));
                        sink.add(LectionaryCycle.localize(weekend[3],en));
                    }
                    java.util.List<FixedLectionary.Entry> fixedReadings=FixedLectionary.readings(j,style);
                    fixedReadings.addAll(FixedLectionary.supplementary(j,style));
                    LectionaryCycle.FixedReadingAppointment appointment=LectionaryCycle.fixedReadingAppointment(j,style);
                    // On Pascha, the fixed remembrance remains in the calendar,
                    // but ordinary Menaion readings are not appended to the service.
                    // An Annunciation collision has already been handled separately.
                    if(!fixedReadings.isEmpty()&&LectionaryCycle.paschaExcludesFixedService(j,style)){
                        sink.note(en?"Pascha takes precedence over the fixed Menaion service; confirm local transferred appointments.":
                            "Пасха має перевагу над нерухомою службою Мінеї; перенесені служби звірте в парафії.");
                        fixedReadings.clear();
                    }
                    for(FixedLectionary.Entry feast:fixedReadings){
                        if(lordFeast&&feast.key!=fixedKey)continue;
                        if(LectionaryCycle.meetingOnlyLiturgy(j,style)&&feast.key!=202)continue;
                        boolean eucharistic=appointment!=LectionaryCycle.FixedReadingAppointment.OMIT_EUCHARISTIC;
                        boolean matinsAppointed=!feast.matins.isEmpty()&&!LectionaryCycle.omitSaintMatins(feast,j,style);
                        if(!eucharistic&&!matinsAppointed)continue;
                        sink.heading(feast.title(en));
                        boolean local=feast.key!=0&&FixedLectionary.conditional(feast,j,style);
                        // On Holy Spirit Monday the rubric moves Matins to Tuesday.
                        // Only the Eucharistic readings still require local confirmation.
                        boolean matinsCertain=local&&feast.key==525&&LectionaryCycle.elapsed(j,style)==51;
                        if(local){
                            unresolvedCollision=true;
                            if(!matinsCertain)sink.parishCondition(en);
                        }
                        if(matinsAppointed){
                            boolean conditionalMatins=!eucharistic||(Math.floorMod(j,7)==6&&feast.key!=325&&feast.key!=715&&!(feast.key==202&&MeetingCycle.festalMatins(j,style))&&!lordFeast);
                            sink.part(Sink.MATINS,(conditionalMatins?(en?"Proper Matins Gospel, if appointed: ":"Євангеліє утрені святого або свята, якщо призначено: "):(en?"Matins: ":"Утреня: "))+LectionaryCycle.localize(feast.matins,en));
                        }
                        if(!eucharistic)continue;
                        if(matinsCertain)sink.parishCondition(en);
                        sink.office(Sink.LITURGY);
                        if(appointment==LectionaryCycle.FixedReadingAppointment.CONDITIONAL)
                            sink.cue(en?"Readings for the saint, if appointed at the Presanctified Liturgy:":"Читання святому, якщо вони передбачені уставом літургії Передосвячених Дарів:",
                                    en?"If appointed at the Presanctified Liturgy":"Якщо призначено на літургії Передосвячених Дарів");
                        if(lordFeast)sink.add(LectionaryCycle.basilLiturgyOnFixedLordFeast(j,style)?(en?"Liturgy of St Basil the Great":"Літургія святителя Василія Великого"):(en?"Liturgy of St John Chrysostom":"Літургія святителя Іоана Золотоустого"));
                        sink.add((en?"Apostle: ":"Апостол: ")+LectionaryCycle.localize(feast.apostle,en));
                        sink.add((en?"Gospel: ":"Євангеліє: ")+LectionaryCycle.localize(feast.gospel,en));
                    }
                    if(FixedLectionary.lesserWaterBlessing(j,style)){
                        sink.heading(en?"Lesser Blessing of Water":"Мале освячення води");
                        sink.office(Sink.OTHER);
                        sink.add(LectionaryCycle.localize("Heb 2:11-18",en));
                        sink.add(LectionaryCycle.localize("Jn 5:1-4",en));
                    }
                    for(boolean nativity:new boolean[]{true,false}){
                        int year=style.date(j)[0];
                        int eve=style.jdn(year,nativity?12:1,nativity?24:5);
                        int hours=FixedLectionary.royalHoursDay(eve);
                        if(j==hours){
                            sink.heading(nativity?(en?"Royal Hours of Nativity":"Великі часи Різдва"):(en?"Royal Hours of Theophany":"Великі часи Богоявлення"));
                            sink.office(Sink.HOURS);
                            if(hours!=eve)sink.add(en?"Transferred to the preceding Friday; no Liturgy on that Friday.":"Перенесено на попередню п’ятницю; літургія цієї п’ятниці не звершується.");
                            String[] labels=en?new String[]{"First Hour","Third Hour","Sixth Hour","Ninth Hour"}:new String[]{"Перший час","Третій час","Шостий час","Дев’ятий час"};
                            String[][] hoursReadings=FixedLectionary.royalHours(nativity);
                            for(int i=0;i<labels.length;i++){
                                sink.cue(labels[i],labels[i]);
                                for(String reading:hoursReadings[i])sink.add(LectionaryCycle.localize(reading,en));
                            }
                            }
                        if(j==eve){
                            sink.heading(nativity?(en?"Nativity Eve · Vespers":"Навечір’я Різдва · вечірня"):(en?"Theophany Eve · Vespers":"Навечір’я Богоявлення · вечірня"));
                            sink.office(Sink.VESPERS);
                            String[][] readings=FixedLectionary.evesVespers(nativity);
                            for(int i=0;i<readings.length;i++)sink.add((i+1)+". "+LectionaryCycle.localize(readings[i][0],en));
                            if(nativity){
                                // Slavonic service directions (2019 and 2024):
                                // these readings belong to Vespers even when it is separate.
                                sink.add(en?(hours==eve?"Joined to the Liturgy of St Basil the Great.":"Vespers served separately from the Liturgy of St John Chrysostom."):(hours==eve?"У поєднанні з літургією святителя Василія Великого.":"Вечірня звершується окремо від літургії святителя Іоана Золотоустого."));
                                sink.add(LectionaryCycle.localize("Heb 1:1-12",en));
                                sink.add(LectionaryCycle.localize("Lk 2:1-20",en));
                            }else{
                                sink.add(en?(hours==eve?"Joined to the Liturgy of St Basil the Great.":"Separate Vespers after the Liturgy of St John Chrysostom (Slavonic rubric)."):(hours==eve?"У поєднанні з літургією святителя Василія Великого.":"Окрема вечірня після літургії святителя Іоана Золотоустого (слов’янський устав)."));
                                sink.add(LectionaryCycle.localize(FixedLectionary.theophanyEveApostle(eve),en));
                                sink.add(LectionaryCycle.localize("Lk 3:1-18",en));
                            }
                            }
                        if(!nativity&&(j==eve||j==eve+1)){
                            sink.heading(en?"Great Blessing of Water":"Велике освячення води");
                            sink.office(Sink.OTHER);
                            for(String reading:new String[]{"Isa 35:1-10","Isa 55:1-13","Isa 12:3-6"})sink.add(LectionaryCycle.localize(reading,en));
                            sink.add((en?"Apostle: ":"Апостол: ")+LectionaryCycle.localize("1Cor 10:1-4",en));
                            sink.add((en?"Gospel: ":"Євангеліє: ")+LectionaryCycle.localize("Mk 1:9-11",en));
                        }
                    }
                    // A limited, explicitly source-qualified reference fills
                    // only an audited blank winter date, not an ordinary or local
                    // Eucharistic appointment. It retains the local-practice warning.
                    if(incomplete&&pair==null&&tri==0&&!omitOrdinary&&elapsed>=50&&
                       weekends.isEmpty()&&fixedReadings.isEmpty()&&seasonal==null&&additional==null&&
                       !FixedLectionary.lesserWaterBlessing(j,style)){
                        WinterReferenceReadings.Entry ref=WinterReferenceReadings.at(j,style);
                        if(ref!=null){
                            sink.heading(en?"Reference readings · not a UOC-KP appointment":"Довідкові читання · не уставне призначення УПЦ КП");
                            sink.office(Sink.LITURGY);
                            sink.cue(ref.label(en),ref.label(en)); // qualifier survives Gospel widgets
                            for(int index=0;index<ref.refs.length;index++)
                                sink.add((index%2==0?(en?"Apostle: ":"Апостол: "):(en?"Gospel: ":"Євангеліє: "))+
                                    LectionaryCycle.localize(ref.refs[index],en));
                        }
                    }
                    if(incomplete||unresolvedCollision||(!lordFeast&&(mark!=null||winter)&&!omitOrdinary))sink.note(en?"For the complete order of readings, follow your parish’s liturgical calendar.":"Повний порядок читань — за богослужбовим календарем парафії.");
                }
            }catch(Exception e){android.util.Log.e("LiturgicalDetails","Unable to load lectionary",e);sink.add(en?"Readings unavailable.":"Читання недоступні.");}
        }
        sink.finishServices();
        // Calendar reference only: full hymn texts are kept outside the daily readings and rubrics UI.
        java.util.List<String> psalter=PsalterCycle.notes(date.jdn,date.calendarStyle,en);
        if(!psalter.isEmpty()){
            sink.heading(en?"Psalter · ordinary rule":"Псалтир · рядовий устав");
            for(String line:psalter)sink.add(line);
        }
        java.util.List<String> rankNotes=ServiceRank.notes(date.jdn,date.calendarStyle,en);
        if(!rankNotes.isEmpty()){
            sink.heading(en?"Service rank":"Ранг богослужіння");
            for(String note:rankNotes)sink.add(note);
        }
        TypikonRules.FastDegree degree=TypikonRules.fastingDegree(date.jdn,date.calendarStyle);
        String specialFood=brightAnn?(en?"Bright Week: no fasting.":"Світла седмиця: посту немає."):
            paschalAnn!=null?paschalAnn.food(en):holyAnn!=null?holyAnn.food(en):null;
        sink.heading(en?"Fasting":"Піст");
        if(!date.fasting().equals(LiturgicalCalendar.NO_FAST_MARK))sink.add(en?fastEnglish(date.fasting()):date.fasting());
        sink.add(specialFood!=null?specialFood:degree.label(en));
        if(specialFood==null&&mark!=null&&degree!=TypikonRules.FastDegree.SPECIAL)sink.add(en?"Festal dispensations follow the local Typikon.":"Святкові послаблення — за місцевим уставом.");

        java.util.List<String> reasons=TypikonRules.wedding(date.jdn,date.calendarStyle,en);
        sink.heading(en?"Marriage":"Вінчання");
        sink.add(reasons.isEmpty()?(en?"Permitted by general rules; arrange with your parish.":"За загальним правилом дозволено; узгодьте з парафією."):(en?"Marriage is not celebrated: ":"Вінчання не відправляється: ")+String.join("; ",reasons));
        return specialFood==null?degree:TypikonRules.FastDegree.SPECIAL;
    }
}
