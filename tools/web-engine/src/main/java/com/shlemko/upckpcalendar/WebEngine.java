package com.shlemko.upckpcalendar;
import android.widget.TextView;
import java.util.Locale;
import java.util.List;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSExport;

/** Adapter to the actual Android calendar source. No duplicate liturgical algorithms. */
public final class WebEngine {
    private static MainActivity activity;
    @JSBody(params={"s"},script="return JSON.stringify(s);") private static native String quote(String s);
    private static String q(String s){return quote(s==null?"":s);}
    private static String strings(List<String> a){
        StringBuilder b=new StringBuilder("[");
        for(String s:a){if(b.length()>1)b.append(',');b.append(q(s));}
        return b.append(']').toString();
    }
    private static ChurchDate date(int j,int style,String lang){
        if(!CalendarMath.supported(j))throw new IllegalArgumentException("Unsupported date");
        return new ChurchDate(j,CalendarStyle.of(style),"en".equals(lang)?Locale.ENGLISH:new Locale("uk","UA"));
    }
    @JSExport public static void initialize(String uk,String en,String readings){
        if(activity!=null)return;
        try{
            MainActivity a=new MainActivity();
            a.assets.put("calendar.json",uk);
            a.assets.put("calendar_en_2027.json",en);
            a.assets.put("lectionary_cycle.json",readings);
            LiturgicalDetails.validateCycle(new JSONObject(readings));
            a.data=CalendarData.load(a);
            activity=a;
        }catch(Exception e){throw new IllegalStateException("Calendar initialization failed",e);}
    }
    @JSExport public static String day(int j,int style,String lang){
        ChurchDate d=date(j,style,lang);
        CalendarData.Day r=d.record(activity.data);
        StringBuilder rel=new StringBuilder("[");
        for(CommemorationUi.Related x:CommemorationUi.related(d)){
            if(rel.length()>1)rel.append(',');
            rel.append("{\"j\":").append(x.jdn).append(",\"label\":").append(q(x.label)).append('}');
        }
        rel.append(']');
        String mov=PrintArtwork.movableSubject(d),fix=PrintArtwork.fixedSubject(d);
        String print=PrintArtwork.priority(mov)>=PrintArtwork.priority(fix)?mov:fix;
        return "{\"j\":"+j+",\"civil\":"+ints(d.civil)+",\"old\":"+ints(d.old)
          +",\"feast\":"+q(DayAppearance.title(r.feast,d.locale))+",\"moving\":"+q(CommemorationUi.movingTitle(d))
          +",\"note\":"+q(r.note)+",\"saints\":"+strings(r.saints)
          +",\"fasting\":"+q(d.fasting().equals(LiturgicalCalendar.NO_FAST_MARK)?"":("en".equals(lang)?LiturgicalDetails.fastEnglish(d.fasting()):d.fasting()))
          +",\"art\":"+q(FeastIcon.forDate(d))+",\"fixedArt\":"+q(FeastIcon.fixedForDate(d))+",\"great\":"+DayAppearance.great(d)
          +",\"fastDegree\":"+q(TypikonRules.fastingDegree(j,d.calendarStyle).name())
          +",\"printArt\":"+q(print)+",\"printArtPriority\":"+PrintArtwork.priority(print)+",\"printArtTitle\":"+q(PrintArtwork.title(print,"en".equals(lang)))
          +",\"movingCategory\":"+q(CommemorationUi.movingCategory(d))+",\"fixedCategory\":"+q(CommemorationUi.fixedCategory(d))
          +",\"fixedSaint\":"+q(CommemorationUi.fixedSaint(d))+",\"related\":"+rel
          +",\"titles\":"+strings(CommemorationUi.titles(d,r))+",\"favorite\":"+q(d.favoriteKey())
          +",\"additionalArt\":"+q(d.old[1]==11&&d.old[2]==24?"catherine":"")+"}";
    }
    private static String ints(int[] a){
        StringBuilder out=new StringBuilder("[");
        for(int i=0;i<a.length;i++){
            if(i>0)out.append(',');
            out.append(a[i]);
        }
        return out.append(']').toString();
    }
    @JSExport public static int favoriteDate(String key,int anchor,int style,String lang){return ChurchDate.favoriteInYear(key,date(anchor,style,lang));}
    @JSExport public static String details(int j,int style,String lang){
        MainActivity a=activity;
        a.result=null;a.guidance="";
        LiturgicalDetails.show(a,date(j,style,lang));
        if(a.result==null)throw new IllegalStateException("No liturgical rows");
        StringBuilder b=new StringBuilder("{\"rank\":").append(SearchFacets.rank(j,CalendarStyle.of(style)))
                .append(",\"fast\":").append(SearchFacets.fasting(j,CalendarStyle.of(style))).append(",\"rows\":[");
        boolean first=true;
        for(TextView row:a.result.rows){
            if(row.action!=null)row.action.run();
            if(!first)b.append(',');first=false;
            b.append("{\"kind\":").append(q(row.kind)).append(",\"text\":").append(q(row.text)).append('}');
        }
        return b.append("],\"guidance\":").append(q(a.guidance)).append('}').toString();
    }
    /** The daily reading screen groups the source rows without changing the
     * legacy flat details export used by other views and tests. */
    @JSExport public static String readingPresentation(int j,int style,String lang){
        ChurchDate day=date(j,style,lang);
        boolean en="en".equals(lang);
        ReadingsPresentation.Plan plan=ReadingsPresentation.collect(activity,day);
        StringBuilder out=new StringBuilder("{\"source\":").append(q(plan.source))
            .append(",\"notices\":").append(strings(plan.notices)).append(",\"offices\":[");
        boolean first=true;
        for(int office:plan.offices){
            if(!first)out.append(',');first=false;
            out.append("{\"id\":").append(office).append(",\"title\":")
                .append(q(ReadingsPresentation.title(office,en))).append(",\"groups\":");
            readingGroups(out,plan.groups(office),en);out.append('}');
        }
        out.append("],\"general\":");readingGroups(out,plan.general,en);
        out.append(",\"supplement\":");readingGroups(out,plan.supplement,en);
        return out.append(",\"guidance\":").append(q(FastingGuidance.forDay(day,plan.degree,en))).append('}').toString();
    }
    private static void readingGroups(StringBuilder out,java.util.List<ReadingsPresentation.Group> groups,boolean en){
        out.append('[');boolean first=true;
        for(ReadingsPresentation.Group group:groups){
            if(!first)out.append(',');first=false;
            out.append("{\"office\":").append(group.office).append(",\"title\":").append(q(group.title))
                .append(",\"kind\":").append(q(group.kind)).append(",\"psalter\":").append(ReadingsPresentation.psalter(group,en))
                .append(",\"fasting\":").append(ReadingsPresentation.fasting(group,en)).append(",\"rows\":[");
            boolean firstRow=true;
            for(ReadingsPresentation.Row row:group.rows){
                if(!firstRow)out.append(',');firstRow=false;
                out.append("{\"kind\":").append(q(row.kind)).append(",\"text\":").append(q(row.text))
                    .append(",\"caption\":").append(q(ReadingsPresentation.caption(row.text,group.office,en))).append('}');
            }
            out.append("]}");
        }
        out.append(']');
    }
    @JSExport public static String highlights(int j,int style,String lang,int kind){
        return strings(Highlights.rows(activity,activity.data,date(j,style,lang),kind));
    }
    @JSExport public static String parishQr(int j,int style){return ParishDates.qr(j,CalendarStyle.of(style));}
    @JSExport public static String psalterReadings(int j,int style,String lang){
        if(style<0||style>2)return "[]";
        PsalterCycle.Schedule schedule=PsalterCycle.schedule(j,CalendarStyle.of(style),"en".equals(lang));
        StringBuilder out=new StringBuilder("[");
        for(PsalterCycle.Reading r:schedule.readings){
            if(out.length()>1)out.append(',');
            out.append('[').append(q(r.office)).append(',').append(ints(r.kathismas)).append(']');
        }
        return out.append(']').toString();
    }
    @JSExport public static String psalmSets(String lang){
        String[] titles=PsalterCycle.selectionNames("en".equals(lang));
        StringBuilder out=new StringBuilder("[");
        for(int i=0;i<titles.length;i++){
            if(i>0)out.append(',');
            out.append('[').append(q(titles[i])).append(',').append(ints(PsalterCycle.selection(i))).append(']');
        }
        return out.append(']').toString();
    }
    @JSExport public static String accentHymn(String text){
        return HymnAccents.display(text);
    }
    @JSExport public static int bookTone(int j,int style){
        return ServiceBooks.suggestedTone(j,CalendarStyle.of(style));
    }
    @JSExport public static String serviceBooks(int j,int style,String lang){
        boolean en="en".equals(lang);
        java.util.List<String> fields=new java.util.ArrayList<>();
        fields.add(ServiceBooks.title(en));fields.add(ServiceBooks.note(en));
        for(ServiceBooks.Book b:ServiceBooks.list(j,CalendarStyle.of(style),en)){
            fields.add(b.name);fields.add(b.url);
        }
        return strings(fields);
    }
    @JSExport public static String explainDay(int j,int style,String lang,int parish){
        return strings(RubricGuide.explain(j,CalendarStyle.of(style),"en".equals(lang),parish));
    }
    @JSExport public static String parishRange(int j,int style,int mode){
        int[] dates=ParishDates.range(j,CalendarStyle.of(style),mode);
        return "["+dates[0]+","+dates[1]+"]";
    }
    @JSExport public static String servicePlan(int j,int style,String lang,int role,int office){
        return encodePlan(ServicePlan.forDay(activity,date(j,style,lang)),lang,role,office);
    }
    @JSExport public static String dailyPlan(int j,int style,String lang){
        return encodePlan(ServicePlan.daily(activity,date(j,style,lang)),lang,ServicePlan.PRIEST,0);
    }
    @JSExport public static String psalterNotes(int j,int style,String lang){
        CalendarStyle s=CalendarStyle.of(style);
        if(!CalendarMath.supported(j))return "[]";
        return strings(PsalterCycle.notes(j,s,"en".equals(lang)));
    }
    private static String encodePlan(ServicePlan p,String lang,int role,int office){
        boolean en="en".equals(lang);
        StringBuilder b=new StringBuilder("{\"roles\":").append(strings(java.util.Arrays.asList(ServicePlan.roles(en))))
            .append(",\"offices\":").append(strings(java.util.Arrays.asList(ServicePlan.offices(en))))
            .append(",\"sections\":[");
        boolean first=true;
        for(ServicePlan.Part x:p.select(role,office)){
            if(!first)b.append(',');
            first=false;
            b.append("{\"office\":").append(x.office).append(",\"type\":").append(x.type)
             .append(",\"title\":").append(q(x.title)).append(",\"rows\":").append(strings(x.rows)).append('}');
        }
        return b.append("]}").toString();
    }
    @JSExport public static String serviceTexts(int j,int style,String lang){
        StringBuilder b=new StringBuilder("[");
        for(ServiceTexts.Section s:ServiceTexts.forDay(j,CalendarStyle.of(style),"en".equals(lang))){
            if(b.length()>1)b.append(',');
            b.append("{\"title\":").append(q(s.title)).append(",\"rows\":").append(strings(s.rows)).append('}');
        }
        return b.append(']').toString();
    }
    @JSExport public static String printEdition(int year,int month,int edition,int paper,int style,boolean english,boolean color,boolean art,boolean prepare) throws java.io.IOException {
        CalendarPrintPdf.Options options=new CalendarPrintPdf.Options(year,month,edition,paper,
            CalendarStyle.of(style),english?Locale.ENGLISH:new Locale("uk","UA"),art,color);
        if(prepare)return CalendarPrintPdf.subjects(activity,activity.data,options);
        if(edition==CalendarPrintPdf.LIVES)throw new IOException("Complete paired lives required");
        CalendarPrintPdf.write(activity,activity.data,options,null);
        return "";
    }

    /** The worker supplies a locally validated, complete day index and
     * immutable full paragraphs. The adapter verifies the whole period
     * before the compositor can emit a page. */
    @JSExport public static String printLives(int year,int month,int edition,int paper,int style,boolean english,boolean color,boolean art,String payload) throws IOException {
        if(edition!=CalendarPrintPdf.LIVES)throw new IllegalArgumentException("Invalid lives edition");
        CalendarPrintPdf.Options options=new CalendarPrintPdf.Options(year,month,edition,paper,
            CalendarStyle.of(style),english?Locale.ENGLISH:new Locale("uk","UA"),art,color);
        final Map<Integer,List<List<String>>> schedule=new LinkedHashMap<>();
        try{
            JSONObject source=new JSONObject(payload);
            JSONObject days=source.getJSONObject("days"),articles=source.getJSONObject("articles");
            Map<String,List<String>> texts=new LinkedHashMap<>();
            int total=0;
            for(int m=options.first();m<=options.last();m++){
                for(int d=1;d<=CalendarStyle.GREGORIAN.daysInMonth(year,m);d++){
                    int j=CalendarMath.gregorianToJdn(year,m,d);
                    JSONArray ids=days.getJSONArray(String.valueOf(j));
                    if(ids.length()==0)throw new IllegalArgumentException("Empty day lives");
                    LinkedHashSet<String> seen=new LinkedHashSet<>();
                    ArrayList<List<String>> row=new ArrayList<>();
                    for(int k=0;k<ids.length();k++){
                        String id=ids.getString(k);
                        if(id.isEmpty()||!seen.add(id))throw new IllegalArgumentException("Invalid life ID");
                        List<String> lines=texts.get(id);
                        if(lines==null){
                            JSONArray article=articles.getJSONArray(id);
                            if(article.length()<2)throw new IllegalArgumentException("Incomplete life");
                            ArrayList<String> paragraphs=new ArrayList<>();
                            for(int p=0;p<article.length();p++){
                                String line=article.getString(p);
                                if(line.trim().isEmpty())throw new IllegalArgumentException("Empty paragraph");
                                paragraphs.add(line);
                            }
                            lines=Collections.unmodifiableList(paragraphs);texts.put(id,lines);
                        }
                        row.add(lines);
                    }
                    total+=row.size();schedule.put(j,Collections.unmodifiableList(row));
                }
            }
            if(schedule.size()!=days.length()||texts.size()!=articles.length()||total!=source.getNonnegativeInt("total"))
                throw new IllegalArgumentException("Lives coverage mismatch");
        }catch(Exception invalid){throw new IOException("Invalid complete lives index",invalid);}
        CalendarPrintPdf.write(activity,activity.data,options,null,(date,record)->{
            List<List<String>> entries=schedule.get(date.jdn);
            if(entries==null)throw new IOException("Date missing from lives index");
            return entries;
        });
        return "";
    }

    /** A preflighted, source-bound prayer edition, using exactly the same
     * renderer and PDF navigation model as Android. Invalid input emits no page. */
    @JSExport public static String printPrayers(int paper,String payload) throws IOException {
        PrayerPrintPdf.Edition edition;
        try {
            JSONObject source=new JSONObject(payload);
            String language=source.getString("language");
            JSONArray rawGroups=source.getJSONArray("groups"),rawCredits=source.getJSONArray("credits");
            ArrayList<PrayerPrintPdf.Group> groups=new ArrayList<>();
            ArrayList<String> credits=new ArrayList<>();
            for(int g=0;g<rawGroups.length();g++){
                JSONObject group=rawGroups.getJSONObject(g);JSONArray rawEntries=group.getJSONArray("entries");
                ArrayList<PrayerPrintPdf.Entry> entries=new ArrayList<>();
                for(int e=0;e<rawEntries.length();e++){
                    JSONObject entry=rawEntries.getJSONObject(e);JSONArray rawSections=entry.getJSONArray("sections");
                    ArrayList<PrayerPrintPdf.Section> sections=new ArrayList<>();
                    for(int r=0;r<rawSections.length();r++){
                        JSONObject section=rawSections.getJSONObject(r);JSONArray rawBlocks=section.getJSONArray("blocks");
                        ArrayList<PrayerPrintPdf.Block> blocks=new ArrayList<>();
                        for(int b=0;b<rawBlocks.length();b++){
                            JSONObject block=rawBlocks.getJSONObject(b);
                            blocks.add(new PrayerPrintPdf.Block(block.getString("type"),block.getString("text")));
                        }
                        sections.add(new PrayerPrintPdf.Section(section.getString("id"),section.getString("title"),blocks));
                    }
                    entries.add(new PrayerPrintPdf.Entry(entry.getString("id"),entry.getString("title"),sections));
                }
                groups.add(new PrayerPrintPdf.Group(group.getString("id"),group.getString("title"),entries));
            }
            for(int c=0;c<rawCredits.length();c++)credits.add(rawCredits.getString(c));
            edition=new PrayerPrintPdf.Edition(language,"en".equals(language),groups,credits);
        }catch(Exception invalid){throw new IOException("Invalid prayer print edition",invalid);}
        PrayerPrintPdf.write(activity==null?new MainActivity():activity,edition,paper,null,null);
        return "";
    }
}
