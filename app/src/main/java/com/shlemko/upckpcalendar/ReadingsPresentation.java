package com.shlemko.upckpcalendar;

import android.content.Context;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Presentation only: collect the very same source events as the print engine.
 * Never infer a missing reference, replace a source, or join different service
 * appointments. Preserve all contextual labels and the order within each group. */
final class ReadingsPresentation {
    static final class Row {
        final String kind,text;
        Row(String kind,String text){this.kind=kind;this.text=text;}
    }
    static final class Group {
        final int office;
        final String title,kind;
        final boolean supplement;
        final List<Row> rows=new ArrayList<>();
        Group(int office,String title,String kind,boolean supplement){
            this.office=office;this.title=title;this.kind=kind;this.supplement=supplement;
        }
        void add(String kind,String text){if(!text.isEmpty())rows.add(new Row(kind,text));}
    }
    static final class Plan {
        final ChurchDate day;
        final List<Group> general=new ArrayList<>(),services=new ArrayList<>(),supplement=new ArrayList<>();
        final List<String> notices=new ArrayList<>();
        final List<Integer> offices=new ArrayList<>();
        TypikonRules.FastDegree degree;
        String source="";
        Plan(ChurchDate day){this.day=day;}
        List<Group> groups(int office){
            List<Group> out=new ArrayList<>();
            for(Group group:services)if(group.office==office)out.add(group);
            return out;
        }
    }
    static String title(int office,boolean en){
        switch(office){
            case LiturgicalDetails.Sink.VESPERS:return en?"Vespers":"Вечірня";
            case LiturgicalDetails.Sink.MATINS:return en?"Matins":"Утреня";
            case LiturgicalDetails.Sink.HOURS:return en?"Hours":"Часи";
            case LiturgicalDetails.Sink.LITURGY:return en?"Divine Liturgy":"Божественна літургія";
            case LiturgicalDetails.Sink.OTHER:return en?"Other services":"Інші богослужіння";
            default:return en?"Order of services":"Порядок богослужінь";
        }
    }
    /** Label only genuinely bare Liturgy citations. Existing source labels
     * remain verbatim; no claim about an unspecified Old Testament office. */
    static String caption(String text,int office,boolean en){
        if(office!=LiturgicalDetails.Sink.LITURGY)return text;
        String[] gospel=en?new String[]{"Mt ","Mk ","Lk ","Jn "}:
            new String[]{"Мф. ","Мк. ","Лк. ","Ін. "};
        String[] apostles=en?new String[]{"Acts ","Rom ","1Cor ","2Cor ","Gal ","Eph ","Phil ","Col ",
            "1Thess ","2Thess ","1Tim ","2Tim ","Tit ","Phlm ","Heb ","Jas ","1Pet ","2Pet ","1Jn ","2Jn ","3Jn ","Jude "}:
            new String[]{"Діян. ","Рим. ","1 Кор. ","2 Кор. ","Гал. ","Еф. ","Флп. ","Кол. ",
            "1 Сол. ","2 Сол. ","1 Тим. ","2 Тим. ","Тит. ","Флм. ","Євр. ","Як. ","1 Пет. ","2 Пет. ","1 Ін. ","2 Ін. ","3 Ін. ","Іуд. "};
        for(String book:gospel)if(bare(text,book))return (en?"Gospel: ":"Євангеліє: ")+text;
        for(String book:apostles)if(bare(text,book))return (en?"Apostle: ":"Апостол: ")+text;
        return text;
    }
    private static boolean bare(String text,String book){
        return text.startsWith(book)&&text.length()>book.length()&&Character.isDigit(text.charAt(book.length()));
    }
    static boolean psalter(Group g,boolean en){
        return g.supplement&&g.title.equals(en?"Psalter · ordinary rule":"Псалтир · рядовий устав");
    }
    static boolean fasting(Group g,boolean en){
        return g.supplement&&g.title.equals(en?"Fasting":"Піст");
    }
    static Plan collect(Context c,ChurchDate day){
        Collector sink=new Collector(day);
        TypikonRules.FastDegree degree=LiturgicalDetails.collect(c,day,sink);
        return sink.complete(degree);
    }
    /** Package-visible for deterministic tests with synthetic boundary events. */
    static final class Collector implements LiturgicalDetails.Sink {
        final Plan plan;
        final boolean en;
        private final List<Row> pending=new ArrayList<>();
        private final LinkedHashSet<Integer> observed=new LinkedHashSet<>();
        private String heading="",headingKind="heading",condition="";
        private boolean after,reference;
        private int office=GENERAL;
        private Group active;
        Collector(ChurchDate day){
            plan=new Plan(day);en="en".equals(day.locale.getLanguage());
        }
        private void checkSource(String text){
            if(text.contains(GregorianReferenceReadings.label(en))||text.contains("Reference only · ")||
                text.contains("Лише довідково · ")||text.contains("not a UOC-KP appointment")||
                text.contains("не уставне призначення УПЦ КП"))reference=true;
        }
        private Group ensure(){
            if(active!=null)return active;
            active=new Group(office,heading,headingKind,after);
            if(after)plan.supplement.add(active);
            else if(office==GENERAL)plan.general.add(active);
            else{plan.services.add(active);observed.add(office);}
            // A parish condition declared before a saint's Matins and Liturgy
            // applies to both. A later condition must not qualify certain Matins.
            if(!after&&office!=GENERAL&&!condition.isEmpty())active.add("cue",condition);
            for(Row row:pending)active.rows.add(row);
            pending.clear();
            return active;
        }
        private void flush(){
            if(!pending.isEmpty()){
                Group group=ensure();
                if(!pending.isEmpty()){group.rows.addAll(pending);pending.clear();}
            }
        }
        private void begin(String label,String kind){
            flush();checkSource(label);
            heading=label;headingKind=kind;office=GENERAL;condition="";active=null;
        }
        public void heading(String label){begin(label,"heading");}
        public void rubric(String label){begin(label,"rubric");}
        public void office(int target){
            if(target!=office){office=target;active=null;}
        }
        public void add(String text){
            if(text==null||text.isEmpty())return;
            checkSource(text);ensure().add("text",text);
        }
        private boolean containsCue(Group group,String text){
            if(group==null)return false;
            for(Row row:group.rows)if(row.kind.equals("cue")&&row.text.equals(text))return true;
            return false;
        }
        private void addCue(String text){
            if(text==null||text.isEmpty())return;
            checkSource(text);
            if(!after&&office==GENERAL&&active==null)pending.add(new Row("cue",text));
            else ensure().add("cue",text);
        }
        public void cue(String line,String label){
            // The original words survive. A source-only qualifier in the
            // structured label may be absent from the legacy flat display.
            checkSource(label);
            boolean source=label.contains(GregorianReferenceReadings.label(en))||
                label.contains("Reference only · ")||label.contains("Лише довідково · ");
            if(source&&!label.equals(line)&&!line.contains(label)&&!containsCue(active,label))addCue(label);
            if(!line.isEmpty())addCue(line);
            else if(!label.isEmpty()&&!source)addCue(label);

        }
        public void parishCondition(boolean en){
            // Some calls are made just after certain Matins and before the
            // conditional Liturgy; defer introduction until the next group.
            condition=en?"According to the local service appointment.":"За призначенням служби в парафії.";
        }
        public void note(String text){
            if(text==null||text.isEmpty())return;
            checkSource(text);
            if(after)ensure().add("note",text);
            else plan.notices.add(text);
        }
        public void finishServices(){
            flush();after=true;heading="";headingKind="heading";office=GENERAL;condition="";active=null;
        }
        Plan complete(TypikonRules.FastDegree degree){
            flush();plan.degree=degree;
            // Exact Finnish appointments already express the guide's own
            // office sequence. Preserve the first occurrence of each office.
            if(plan.day.calendarStyle==CalendarStyle.GREGORIAN)plan.offices.addAll(observed);
            else{
                int delta=plan.day.jdn-plan.day.calendarStyle.pascha(plan.day.civil[0]);
                int[] order=delta>=-6&&delta<0?new int[]{MATINS,HOURS,VESPERS,LITURGY,OTHER}:
                    delta==0?new int[]{MATINS,OTHER,LITURGY,VESPERS,HOURS}:
                    new int[]{VESPERS,MATINS,HOURS,LITURGY,OTHER};
                for(int o:order)if(observed.contains(o))plan.offices.add(o);
            }
            // Retain the source group order within each office; no reference
            // is deduplicated across separate commemorations.
            List<Group> sorted=new ArrayList<>();
            for(int o:plan.offices)sorted.addAll(plan.groups(o));
            plan.services.clear();plan.services.addAll(sorted);
            if(plan.day.calendarStyle==CalendarStyle.GREGORIAN){
                plan.source=reference||plan.day.civil[0]!=2027?
                    (en?"Reference Byzantine cycle · Gregorian Paschalion; not a published annual appointment.":
                        "Довідковий візантійський цикл · григоріянська пасхалія; не річне уставне призначення."):
                    (en?"Orthodox Church of Finland · published calendar and liturgical guide for 2027.":
                        "Православна Церква Фінляндії · календар і богослужбові настанови на 2027 рік.");
            }else if(reference)plan.source=en?"Reference-only readings are identified separately; they are not UOC-KP appointments.":
                "Довідкові читання позначено окремо; це не уставні призначення УПЦ КП.";
            return plan;
        }
    }
    private ReadingsPresentation(){}
}
