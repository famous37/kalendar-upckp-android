package com.shlemko.upckpcalendar;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

/**
 * The common Byzantine scriptural reference cycle, applied to the Gregorian
 * Paschalion. This is a fallback for years not covered by a published Finnish
 * annual calendar, NEVER a Finnish or UOC-KP annual service appointment.
 * No Slavonic Mark chapters, local transfers, winter weekend inventory,
 * festal rank, service instructions or Psalter stichology are inferred.
 *
 * Sources: Finnish Orthodox Church annual calendar / Liturgiset ohjeet 2027;
 * Greek Orthodox Archdiocese of Canada, Lectionary (reference edition);
 * Orthodox Metropolitanate of Hong Kong and Southeast Asia, Lectionaries.
 * See audit/GREGORIAN_COMMON_REFERENCE.md.
 */
final class GregorianReferenceReadings {
    private GregorianReferenceReadings() {}
    private static final CalendarStyle STYLE=CalendarStyle.GREGORIAN;
    enum Cycle { PASCHA, TRIODION, ORDINARY }
    static final class Base {
        final Cycle cycle;
        final int key, apostle, gospel;
        final boolean repeated;
        Base(Cycle cycle,int key,int apostle,int gospel,boolean repeated){
            this.cycle=cycle;this.key=key;this.apostle=apostle;this.gospel=gospel;this.repeated=repeated;
        }
    }
    private static int index(int i){return LectionaryCycle.validOrdinary(i)?i:-1;}
    static Base base(int j){
        int tri=LectionaryCycle.triodionDelta(j,STYLE),elapsed=LectionaryCycle.elapsed(j,STYLE);
        if(tri!=0)return new Base(Cycle.TRIODION,tri,-1,-1,false);
        if(elapsed<50)return new Base(Cycle.PASCHA,elapsed,-1,-1,false);
        int weekday=Math.floorMod(j,7);
        // The weekday recurrence from the last pre-Triodion week is also
        // attested in the Finnish 2027 calendar (Jan 11–15), where week 33
        // is repeated. This is a computed reference, not a guarantee of
        // particular fixed feast transfers or local winter appointments.
        if(LectionaryCycle.winterWeekdayRepeat(j,STYLE,false)){
            int k=index(LectionaryCycle.backwardIndex(j,STYLE));
            return new Base(Cycle.ORDINARY,0,k,k,true);
        }
        // The Saturday before the Publican and Pharisee has its proper
        // last ordinary Saturday readings (Finnish Jan 16, 2027).
        if(j==LectionaryCycle.publican(j,STYLE)-1)
            return new Base(Cycle.ORDINARY,0,229,229,true);
        int a=index(LectionaryCycle.rawApostleIndex(j,STYLE));
        int raw=LectionaryCycle.rawGospelIndex(j,STYLE),g=index(raw);
        int luke=LectionaryCycle.lukeStart(SundayCycle.previousPascha(j,STYLE),STYLE);
        boolean repeat=false;
        // Finnish Sept 15–17, 2027 documents extra pre-Luke weekdays
        // using the 11th Matthew week, not 17th-week Mark. For an extended
        // gap retain this same reference week; weekends use the last
        // available Matthew slot of the 17-week sequence. This extension
        // is for private reference only, not a published annual assignment.
        if(j<luke&&raw>=119){
            g=weekday<5?70+weekday:112+weekday;
            repeat=true;
        }
        // Where a raw winter index has run out, use the matching weekday
        // from the cycle aligned backwards to Publican Sunday, just as
        // the documented weekday recurrence does. This offers a useful
        // reference without importing the specifically Slavonic inventory
        // of displaced Sunday and Saturday service slots. The source note
        // deliberately distinguishes this from an annual appointment.
        if(a<0||g<0){
            int backward=index(LectionaryCycle.backwardIndex(j,STYLE));
            if(backward>=0){
                if(a<0)a=backward;
                if(g<0)g=backward;
                repeat=true;
            }
        }
        return new Base(Cycle.ORDINARY,0,a,g,repeat);
    }
    static String[] pair(JSONObject data,Base b)throws JSONException{
        if(b.cycle!=Cycle.ORDINARY){
            JSONArray pair=b.cycle==Cycle.TRIODION
                ?data.getJSONObject("triodion").optJSONArray(String.valueOf(b.key))
                :data.getJSONArray("pascha").optJSONArray(b.key);
            return pair==null?new String[]{"",""}:new String[]{pair.getString(0),pair.getString(1)};
        }
        JSONArray ordinary=data.getJSONArray("ordinary");
        return new String[]{
            b.apostle<0?"":ordinary.getJSONArray(b.apostle/7).getJSONArray(b.apostle%7).getString(0),
            b.gospel<0?"":ordinary.getJSONArray(b.gospel/7).getJSONArray(b.gospel%7).getString(1)};
    }
    /** Only shared named major feast references, not the UOC-KP local
     * synaxes, saints' transfers or inferred service ranks. */
    static boolean majorFixed(int key){
        switch(key){
            case 101:case 106:case 107:case 202:case 325:case 624:case 629:case 806:
            case 815:case 829:case 908:case 914:case 1001:case 1121:case 1225:case 1226:
                return true;
            default:return false;
        }
    }
    private static void weekend(List<String[]> out,int days,int j,
            String uk,String en,String apostle,String gospel){
        if(j==days)out.add(new String[]{uk,en,apostle,gospel});
    }
    static List<String[]> weekendReferences(int j){
        List<String[]> out=new ArrayList<>();
        int year=STYLE.date(j)[0],cross=STYLE.jdn(year,9,14);
        weekend(out,LectionaryCycle.before(cross,5),j,"Субота перед Воздвиженням","Saturday before Exaltation","1Cor 2:6-9","Mt 10:37-11:1");
        weekend(out,LectionaryCycle.before(cross,6),j,"Неділя перед Воздвиженням","Sunday before Exaltation","Gal 6:11-18","Jn 3:13-17");
        weekend(out,LectionaryCycle.after(cross,5),j,"Субота після Воздвиження","Saturday after Exaltation","1Cor 1:26-29","Jn 8:21-30");
        weekend(out,LectionaryCycle.after(cross,6),j,"Неділя після Воздвиження","Sunday after Exaltation","Gal 2:16-20","Mk 8:34-9:1");
        for(int y=year-1;y<=year+1;y++){
            int nat=STYLE.jdn(y,12,25),theo=STYLE.jdn(y,1,6);
            weekend(out,LectionaryCycle.before(nat,6)-7,j,"Неділя святих праотців","Sunday of the Holy Forefathers","Col 3:4-11","Lk 14:16-24");
            weekend(out,LectionaryCycle.before(nat,5),j,"Субота перед Різдвом","Saturday before Nativity","Gal 3:8-12","Lk 13:18-29");
            weekend(out,LectionaryCycle.before(nat,6),j,"Неділя святих отців перед Різдвом","Sunday of the Holy Fathers before Nativity","Heb 11:9-10,17-23,32-40","Mt 1:1-25");
            weekend(out,LectionaryCycle.after(nat,5),j,"Субота після Різдва","Saturday after Nativity","1Tim 6:11-16","Mt 12:15-21");
            weekend(out,LectionaryCycle.after(nat,6),j,"Неділя після Різдва","Sunday after Nativity","Gal 1:11-19","Mt 2:13-23");
            weekend(out,LectionaryCycle.before(theo,5),j,"Субота перед Богоявленням","Saturday before Theophany","1Tim 3:14-4:5","Mt 3:1-6");
            weekend(out,LectionaryCycle.before(theo,6),j,"Неділя перед Богоявленням","Sunday before Theophany","2Tim 4:5-8","Mk 1:1-8");
            weekend(out,LectionaryCycle.after(theo,5),j,"Субота після Богоявлення","Saturday after Theophany","Eph 6:10-17","Mt 4:1-11");
            weekend(out,LectionaryCycle.after(theo,6),j,"Неділя після Богоявлення","Sunday after Theophany","Eph 4:7-13","Mt 4:12-17");
        }
        return out;
    }
    private static void eve(LiturgicalDetails.Sink sink,int key,boolean en){
        if(key!=105&&key!=1224)return;
        boolean nativity=key==1224;
        sink.heading(nativity?tr(en,"Навечір’я Різдва · вечірня","Nativity Eve · Vespers"):
            tr(en,"Навечір’я Богоявлення · вечірня","Theophany Eve · Vespers"));
        sink.office(LiturgicalDetails.Sink.VESPERS);sink.cue("",label(en));
        for(String[] reference:FixedLectionary.evesVespers(nativity))
            sink.add(LectionaryCycle.localize(reference[0],en));
        // The Liturgy pair, and whether Vespers is joined/independent,
        // depends on the annual order. Do not infer it from the Slavonic
        // service-transfer helper.
        sink.heading(nativity?tr(en,"Навечір’я Різдва · літургія","Nativity Eve · Liturgy"):
            tr(en,"Навечір’я Богоявлення · літургія","Theophany Eve · Liturgy"));
        pair(sink,nativity?"Heb 1:1-12":"1Cor 9:19-27",nativity?"Lk 2:1-20":"Lk 3:1-18",en);
        sink.note(tr(en,"Поєднання богослужінь — за річними приписами.","Order of services according to the annual directions."));
    }
    private static String tr(boolean en,String uk,String eng){return en?eng:uk;}
    static String label(boolean en){
        return tr(en,"Довідкові читання · візантійський цикл","Reference readings · Byzantine cycle");
    }
    private static void pair(LiturgicalDetails.Sink sink,String apostle,String gospel,boolean en){
        sink.office(LiturgicalDetails.Sink.LITURGY);
        sink.cue("",label(en));
        if(!apostle.isEmpty())sink.add(tr(en,"Апостол: ","Apostle: ")+LectionaryCycle.localize(apostle,en));
        if(!gospel.isEmpty())sink.add(tr(en,"Євангеліє: ","Gospel: ")+LectionaryCycle.localize(gospel,en));
    }
    private static void offices(LiturgicalDetails.Sink sink,JSONArray rows,boolean en,boolean additional)throws JSONException{
        if(rows==null||rows.length()==0)return;
        sink.heading(additional?tr(en,"Додаткові богослужбові читання · довідка","Additional service readings · reference"):
            tr(en,"Старозавітні читання · довідка","Old Testament readings · reference"));
        String last="";
        for(int i=0;i<rows.length();i++){
            JSONArray row=rows.getJSONArray(i);String office=row.getString(0);
            if(!office.equals(last)){
                int target=office.equals("Matins")?LiturgicalDetails.Sink.MATINS:
                    office.equals("Vespers")?LiturgicalDetails.Sink.VESPERS:
                    office.endsWith("Hour")?LiturgicalDetails.Sink.HOURS:LiturgicalDetails.Sink.OTHER;
                sink.office(target);
                String title=office.equals("Memorial")
                    ?tr(en,"За упокій (якщо службу призначено)","Memorial (if appointed)")
                    :LectionaryCycle.seasonalService(office,true);
                if(!en&&!office.equals("Memorial")){
                    switch(office){
                        case "First Hour":title="Перший час";break;
                        case "Third Hour":title="Третій час";break;
                        case "Sixth Hour":title="Шостий час";break;
                        case "Ninth Hour":title="Дев’ятий час";break;
                        case "Matins":title="Утреня";break;
                        case "Vespers":title="Вечірня";break;
                        default:break;
                    }
                }
                sink.cue(title,label(en));
                last=office;
            }
            sink.add(LectionaryCycle.localize(row.getString(1),en));
        }
    }
    static void collect(JSONObject data,ChurchDate date,LiturgicalDetails.Sink sink)throws JSONException{
        if(date.calendarStyle!=STYLE||!CalendarMath.supported(date.jdn))throw new IllegalArgumentException("Gregorian date required");
        int j=date.jdn,md=LectionaryCycle.fixedKey(j,STYLE),elapsed=LectionaryCycle.elapsed(j,STYLE),
            tri=LectionaryCycle.triodionDelta(j,STYLE);
        boolean en=date.locale.getLanguage().equals("en"),lord=LectionaryCycle.fixedLordFeast(j,STYLE);
        sink.heading(label(en));
        int tone=SundayCycle.tone(j,STYLE),matins=SundayCycle.matins(j,STYLE),sunday=SundayCycle.sundayAfterPentecost(j,STYLE);
        if(elapsed==49)tone=0;
        if(!(lord&&Math.floorMod(j,7)==6)&&(tone>0||matins>0)){
            sink.heading(tr(en,"Недільний цикл · довідка","Sunday cycle · reference"));
            if(sunday>0)sink.add(tr(en,"Неділя після П’ятидесятниці: ","Sunday after Pentecost: ")+sunday);
            if(tone>0)sink.add(tr(en,"Глас: ","Tone: ")+tone);
            if(matins>0){
                sink.office(LiturgicalDetails.Sink.MATINS);
                sink.cue(tr(en,"Воскресне Євангеліє утрені, якщо призначено:","Resurrection Matins Gospel, if appointed:"),label(en));
                sink.add(matins+" · "+SundayCycle.reference(matins,en));
            }
        }
        Base base=base(j);
        String[] readings=pair(data,base);
        // Major dominical propers normally replace an ordinary Pentecost pair.
        // Retain both independent references at an exceptional Paschal/Triodion
        // collision rather than claim an unverified combined service.
        List<String[]> weekends=weekendReferences(j);
        // In the 2027 Finnish calendar the ordinary pair is displaced
        // on these major Sundays; for other ranks list only independent
        // references without asserting a combined local service.
        boolean weekendSunday=Math.floorMod(j,7)==6&&!weekends.isEmpty();
        boolean extraCrossWeekend=Math.floorMod(j,7)>=5&&!weekends.isEmpty()&&
            j<LectionaryCycle.lukeStart(SundayCycle.previousPascha(j,STYLE),STYLE)&&
            LectionaryCycle.rawApostleIndex(j,STYLE)>=119;
        boolean lordOrMajor=lord||majorFixed(md)&&md!=107&&md!=1226;
        if(!(base.cycle==Cycle.ORDINARY&&(lordOrMajor||weekendSunday||extraCrossWeekend||md==105||md==1224))){
            if(!readings[0].isEmpty()||!readings[1].isEmpty()){
                sink.heading(base.cycle==Cycle.ORDINARY
                    ?tr(en,"Рядовий цикл · довідка","Ordinary cycle · reference")
                    :tr(en,"Рухомий цикл · довідка","Movable cycle · reference"));
                pair(sink,readings[0],readings[1],en);
            }
            if(base.cycle==Cycle.ORDINARY&&(readings[0].isEmpty()||readings[1].isEmpty())&&weekends.isEmpty())
                sink.note(tr(en,"Рядові читання: за річним уставом.","Ordinary readings: according to the annual directions."));
        }
        if(tri!=0)offices(sink,data.getJSONObject("seasonalOffice").optJSONArray(String.valueOf(tri)),en,false);
        int officeKey=tri!=0?tri:elapsed;
        if(officeKey==-2){
            sink.heading(tr(en,"Утреня · дванадцять Страсних Євангелій · довідка","Matins · Twelve Passion Gospels · reference"));
            sink.office(LiturgicalDetails.Sink.MATINS);sink.cue("",label(en));
            String[] passion=LectionaryCycle.passionGospels();
            for(int i=0;i<passion.length;i++)sink.add((i+1)+". "+LectionaryCycle.localize(passion[i],en));
        }
        // These references themselves are common; never infer the local
        // Liturgy type, service hour, or Slavonic forefeast-transfer rubric.
        offices(sink,data.getJSONObject("additionalOffices").optJSONArray(String.valueOf(officeKey)),en,true);
        // These near-feast pairs are common Constantinopolitan references.
        // Never borrow the specifically Slavonic Eve/kinsmen transfers.
        if(!lord){
            for(String[] weekend:weekends){
                sink.heading(weekend[en?1:0]+tr(en," · довідка"," · reference"));
                pair(sink,weekend[2],weekend[3],en);
            }
        }
        eve(sink,md,en);
        if(majorFixed(md)&&(!(elapsed==0||tri>=-7&&tri<0)||md==325)){
            for(FixedLectionary.Entry feast:FixedLectionary.ENTRIES)if(feast.key==md){
                sink.heading(feast.title(en)+tr(en," · довідка"," · reference"));
                if(!feast.matins.isEmpty()){
                    sink.office(LiturgicalDetails.Sink.MATINS);sink.cue(
                        tr(en,"Утреня, якщо призначено:","Matins, if appointed:"),label(en));
                    sink.add(LectionaryCycle.localize(feast.matins,en));
                }
                pair(sink,md==624?"Rom 13:11-14:4":feast.apostle,feast.gospel,en);
            }
            if(md==325&&(tri>=-48&&tri<0||elapsed<=6))
                sink.note(tr(en,"Поєднання Благовіщення з постовою чи пасхальною службою потребує щорічного уставного припису.",
                    "The combination of Annunciation with a Lenten or Paschal service requires an annual liturgical direction."));
        }
    }
}
