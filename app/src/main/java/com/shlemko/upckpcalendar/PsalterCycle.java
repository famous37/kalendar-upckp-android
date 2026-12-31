package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Typikon chapter 17: ordinary Psalter stichology, civil evening convention.
 * Each row: Matins; First, Third, Sixth, Ninth Hours; Vespers that evening.
 * The ordinary schedule is distinguished from local festal combinations.
 */
final class PsalterCycle {
    private PsalterCycle(){}
    // Septuagint numbering. Reference selections, independent of the daily assignment.
    // See audit/PSALM-SELECTIONS.md for sources and liturgical limits.
    private static final int[][] SELECTIONS={{3,37,62,87,102,142},{5,89,100},{16,24,50},{53,54,90},{83,84,85}};
    static String[] selectionNames(boolean en){
        return en?new String[]{"Six Psalms","First Hour","Third Hour","Sixth Hour","Ninth Hour"}:
                new String[]{"Шестипсалміє","Перший час","Третій час","Шостий час","Дев’ятий час"};
    }
    static int[] selection(int index){return SELECTIONS[index].clone();}
    enum Period { SUMMER, WINTER, LENT, FIFTH_WEEK, FIFTH_TRANSFER, FIFTH_WEDNESDAY, HOLY_WEEK, PASCHAL }
    private static final int[][][] SUMMER={
        {{4,5},{},{},{},{},{6}},{{7,8},{},{},{},{},{9}},{{10,11},{},{},{},{},{12}},
        {{13,14},{},{},{},{},{15}},{{19,20},{},{},{},{},{18}},{{16,17},{},{},{},{},{1}},{{2,3},{},{},{},{},{}}
    };
    private static final int[][][] WINTER={
        {{4,5,6},{},{},{},{},{18}},{{7,8,9},{},{},{},{},{18}},{{10,11,12},{},{},{},{},{18}},
        {{13,14,15},{},{},{},{},{18}},{{19,20},{},{},{},{},{18}},{{16,17},{},{},{},{},{1}},{{2,3},{},{},{},{},{}}
    };
    private static final int[][][] LENT={
        {{4,5,6},{},{7},{8},{9},{18}},{{10,11,12},{13},{14},{15},{16},{18}},
        {{19,20,1},{2},{3},{4},{5},{18}},{{6,7,8},{9},{10},{11},{12},{18}},
        {{13,14,15},{},{19},{20},{},{18}},{{16,17},{},{},{},{},{1}},{{2,3},{},{},{},{},{}}
    };
    private static final int[][][] FIFTH={
        {{4,5,6},{},{7},{8},{9},{10}},{{11,12,13},{14},{15},{16},{18},{19}},
        {{20,1,2},{3},{4},{5},{6},{7}},{{8},{},{9},{10},{11},{12}},
        {{13,14,15},{},{19},{20},{},{18}},{{16,17},{},{},{},{},{1}},{{2,3},{},{},{},{},{}}
    };
    private static final int[][][] TRANSFER={
        {{4,5,6},{7},{8},{9},{10},{11}},{{12},{},{13},{14},{15},{16}},
        {{19,20,1},{2},{3},{4},{5},{}},{{6,7,8},{9},{10},{11},{12},{}},
        {{13,14,15},{},{19},{20},{},{18}},{{16,17},{},{},{},{},{1}},{{2,3},{},{},{},{},{}}
    };
    // Kashkin, Lenten Triodion §6.5: Wednesday Annunciation variant;
    // this reconstruction is not explicitly tabulated in Typikon ch.17.
    private static final int[][][] TRANSFER_WED={
        {{4,5,6},{7},{8},{9},{10},{11}},{{12},{},{13},{14},{15},{}},
        {{16,19,20},{1},{2},{3},{4},{}},{{5,6,7},{8},{9},{10},{11},{12}},
        {{13,14,15},{},{19},{20},{},{18}},{{16,17},{},{},{},{},{1}},{{2,3},{},{},{},{},{}}
    };
    private static final int[][][] HOLY={
        {{4,5,6},{},{7},{8},{},{18}},{{9,10,11},{},{12},{13},{},{18}},
        {{14,15,16},{},{19},{20},{},{18}},{{},{},{},{},{},{}},{{},{},{},{},{},{}},
        {{17},{},{},{},{},{}},{{2,3},{},{},{},{},{}}
    };
    private static final int[][] EMPTY={{},{},{},{},{},{}};
    static Period period(int j,CalendarStyle s){
        int d=LectionaryCycle.deltaToUpcoming(j,s),e=LectionaryCycle.elapsed(j,s);
        if(e>=0&&e<=6)return Period.PASCHAL;
        if(d>=-7&&d<=-1)return Period.HOLY_WEEK;
        if(d>=-48&&d<=-8){
            if(d>=-20&&d<=-15){
                int p=SundayCycle.nextPascha(j,s),y=s.date(p)[0],ann=s.jdn(y,3,25)-p;
                return ann==-18?Period.FIFTH_WEDNESDAY:ann==-17?Period.FIFTH_TRANSFER:Period.FIFTH_WEEK;
            }
            return Period.LENT;
        }
        if(d>=-63&&d<=-49)return Period.SUMMER;
        int k=LectionaryCycle.fixedKey(j,s);
        int f=MeetingCycle.feastDelta(j,s),rel=j-s.pascha(s.date(j)[0]);
        if(f<=-48&&rel>=Math.min(MeetingCycle.serviceDelta(f),MeetingCycle.forefeastDelta(f))&&rel>=f-2&&rel<=MeetingCycle.endDelta(f))
            return Period.SUMMER;
        int year=s.date(j)[0];
        // Do not assume that the Julian Paschalion remains in the same
        // revised-Julian civil months in distant centuries.
        boolean winterBeforeTriodion=j>=s.jdn(year,1,15)&&j<s.pascha(year)-63;
        if((k>=922&&k<1220&&!(k>=1120&&k<=1125))||winterBeforeTriodion)
            return Period.WINTER;
        return Period.SUMMER;
    }
    static int[][] ordinary(int j,CalendarStyle s){
        int w=Math.floorMod(j,7);
        Period p=period(j,s);
        int[][] src;
        switch(p){
            case WINTER:src=WINTER[w];break;
            case LENT:src=LENT[w];break;
            case FIFTH_WEEK:src=FIFTH[w];break;
            case FIFTH_TRANSFER:src=TRANSFER[w];break;
            case FIFTH_WEDNESDAY:src=TRANSFER_WED[w];break;
            case HOLY_WEEK:src=HOLY[w];break;
            case PASCHAL:src=EMPTY;break;
            default:src=SUMMER[w];
        }
        int[][] out=new int[6][];
        for(int i=0;i<6;i++)out[i]=src[i].clone();
        if(p==Period.PASCHAL&&LectionaryCycle.elapsed(j,s)==6)out[5]=new int[]{1};
        if(p==Period.LENT||p==Period.FIFTH_WEEK||p==Period.FIFTH_TRANSFER||p==Period.FIFTH_WEDNESDAY||p==Period.HOLY_WEEK){
            if(LectionaryCycle.fixedKey(j,s)==325||LectionaryCycle.fixedKey(j+1,s)==325)out[5]=new int[0];
        }
        return out;
    }
    static String numbers(int[] values){
        StringBuilder b=new StringBuilder();
        for(int v:values){if(b.length()>0)b.append(", ");b.append(v);}
        return b.toString();
    }
    /** Only complete, definite kathismas. Numbers use the printed 1–20 numbering. */
    static final class Reading {
        final String office;
        final int[] kathismas;
        Reading(String office,int[] kathismas){this.office=office;this.kathismas=kathismas;}
    }
    static final class Schedule {
        final List<String> notes=new ArrayList<>();
        final List<Reading> readings=new ArrayList<>();
        private void full(String office,int... kathismas){
            notes.add(office+": "+numbers(kathismas));
            readings.add(new Reading(office,kathismas));
        }
    }
    static List<String> notes(int j,CalendarStyle s,boolean en){
        return schedule(j,s,en).notes;
    }
    static Schedule schedule(int j,CalendarStyle s,boolean en){
        Schedule schedule=new Schedule();
        List<String> out=schedule.notes;
        if(!CalendarMath.supported(j))return schedule;
        if(s==CalendarStyle.GREGORIAN)return FinnishRules.psalter(j,en);
        Period p=period(j,s);
        int[][] row=ordinary(j,s);
        int w=Math.floorMod(j,7),d=LectionaryCycle.deltaToUpcoming(j,s),e=LectionaryCycle.elapsed(j,s);
        boolean ordinarySeason=p==Period.SUMMER||p==Period.WINTER;
        ServiceRank.Rank rank=ServiceRank.serviceRank(j,s);
        ServiceRank.Rank nextRank=ServiceRank.serviceRank(j+1,s);
        boolean currentFestal=rank!=null&&rank.doxology;
        boolean currentPolyeleos=rank!=null&&rank.polyeleos;
        boolean currentVigil=rank!=null&&rank.vigil;
        boolean nextFestal=nextRank!=null&&nextRank.polyeleos;
        boolean transferred=!SaintCoincidences.notes(j,s,en).isEmpty()||!MeetingCycle.notes(j,s,en).isEmpty();
        if(ordinarySeason&&p==Period.WINTER&&currentFestal&&row[0].length==3){
            int third=row[0][2];row[0]=Arrays.copyOf(row[0],2);
            // The third kathisma moves to Vespers if no vigil was served.
            // The evening restriction is stated conditionally below.
            row[5]=new int[]{third};
        }
        String[] uk={"Утреня","Перший час","Третій час","Шостий час","Дев’ятий час","Вечірня цього дня"};
        String[] eng={"Matins","First Hour","Third Hour","Sixth Hour","Ninth Hour","Vespers that evening"};
        if(p==Period.PASCHAL&&e<6||p==Period.HOLY_WEEK&&(d==-3||d==-2)){
            if(p==Period.PASCHAL&&rank!=null&&rank.polyeleos)
                out.add(en?"No ordinary kathismas; polyeleos if the festal service is appointed.":"Рядових кафизм немає; полієлей за призначеною святковою службою.");
            else out.add(en?"Kathisma reading is suspended.":"Читання кафизм припиняється.");
            return schedule;
        }
        if(p==Period.HOLY_WEEK&&d==-1){
            out.add(en?"Matins: kathisma 17 with the Praises.":"Утреня: 17-та кафизма з похвалами.");
            schedule.readings.add(new Reading(en?eng[0]:uk[0],new int[]{17}));
            return schedule;
        }
        if(p!=Period.PASCHAL&&p!=Period.HOLY_WEEK&&w<=5){
            int midnight=w==5?9:17;
            if(currentVigil)
                out.add(en?"Midnight Office: omitted after an all-night vigil; otherwise kathisma "+midnight+".":
                        "Полунощниця: після всенічного бдіння не звершується; якщо бдіння не було — кафизма "+midnight+".");
            else schedule.full(en?"Midnight Office":"Полунощниця",midnight);
        }
        for(int i=0;i<6;i++){
            if(i==5&&e==38){
                // Typikon 50, Ascension. Chapter 48 specifies two combinations.
                int tomorrow=LectionaryCycle.fixedKey(j+1,s);
                if(tomorrow==508||tomorrow==521)
                    out.add(en?"Great Vespers of the Ascension with the Menaion service: first antiphon of kathisma 1.":
                            "Велика вечірня Вознесіння зі службою Мінеї: перший антифон 1-ї кафизми.");
                else{
                    out.add(en?"Great Vespers of the Ascension: no kathisma after Psalm 103.":
                            "Велика вечірня Вознесіння: після 103-го псалма кафизми немає.");
                    if(tomorrow==525||nextFestal)
                        out.add(en?"Confirm the combined service locally.":"Порядок поєднання служб звірте в парафії.");
                }
            }else if(i==5&&e==39){
                out.add(en?"Vespers that evening: no kathisma after an all-night vigil. If there was no vigil, read the appointed kathisma.":
                        "Вечірня цього дня: після всенічного бдіння кафизми немає. Якщо бдіння не було, читають рядову кафизму.");
                if(nextFestal)out.add(en?"Confirm the combined service locally.":"Порядок поєднання служб звірте в парафії.");
            }else if(i==5&&ordinarySeason&&w!=5&&nextFestal){
                if(LectionaryCycle.fixedLordFeast(j+1,s)&&w!=6)
                    out.add(en?"Vespers that evening: no kathisma (Lord's feast).":"Вечірня цього дня: без кафизми (Господнє свято).");
                else out.add(en?"Vespers that evening: first antiphon of kathisma 1.":"Вечірня цього дня: перший антифон 1-ї кафизми.");
            }else if(i==5&&ordinarySeason&&currentVigil&&w<5&&row[i].length>0){
                out.add(en?"Vespers that evening: no kathisma after an all-night vigil. Otherwise: "+numbers(row[i])+".":
                        "Вечірня цього дня: після всенічного бдіння кафизми немає. Якщо бдіння не було: "+numbers(row[i])+".");
            }else if(row[i].length>0){
                schedule.full(en?eng[i]:uk[i],row[i]);
            }
        }
        if(w==6&&p!=Period.PASCHAL){
            boolean babylon=d==-63||d==-56||d==-49;
            if(babylon)out.add(en?"Matins: polyeleos and Psalm 136.":"Утреня: полієлей і псалом 136.");
            else if(p==Period.WINTER||e==7||e==49||d==-7||currentPolyeleos)
                out.add(en?"Matins: polyeleos.":"Утреня: полієлей.");
            else if(d!=-7)out.add(en?"Matins: kathisma 17 when no polyeleos is appointed.":"Утреня: 17-та кафизма, якщо не призначено полієлею.");
        }
        if((ordinarySeason&&currentFestal)||transferred||p==Period.FIFTH_TRANSFER||p==Period.FIFTH_WEDNESDAY){
            out.add(en?"Festal and local service rubrics may modify the ordinary Psalter order.":"Святковий і місцевий устав можуть змінювати рядовий порядок Псалтиря.");
            // Leave the ordinary table for reference when its use is uncertain.
            schedule.readings.clear();
        }
        return schedule;
    }
}
