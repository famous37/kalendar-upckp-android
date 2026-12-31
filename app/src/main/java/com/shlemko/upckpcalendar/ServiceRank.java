package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;

/** Typikon chapter 47: standard Menaion ranks, not final combined service.
 * Never infer a rank from an undocumented legacy display marker.
 */
final class ServiceRank {
    enum Rank {
        GREAT("Велике свято","Great feast",true,true,true),
        VIGIL("Бдінна служба","Vigil service",true,true,true),
        POLYELEOS("Полієлейна служба","Polyeleos service",false,true,true),
        DOXOLOGY("Славословна служба","Doxology service",false,false,true),
        SIX("Шестерична служба","Six-stichera service",false,false,false),
        DAILY("Вседенна служба","Daily service",false,false,false);
        final String uk,en; final boolean vigil,polyeleos,doxology;
        Rank(String uk,String en,boolean v,boolean p,boolean d){this.uk=uk;this.en=en;vigil=v;polyeleos=p;doxology=d;}
        String label(boolean english){return english?en:uk;}
    }
    private ServiceRank(){}
    static Rank fixedRank(int key){
        switch(key){
            case 101: case 106: case 202: case 325: case 624: case 629: case 806:
            case 815: case 829: case 908: case 914: case 1001: case 1121: case 1225:
                return Rank.GREAT;
            // Kashkin, Ustav pravoslavnogo bogosluzheniia, III §2:
            // eleven standard vigil services in the Slavonic Menaion.
            case 117: case 120: case 130: case 423: case 508: case 511:
            case 715: case 926: case 1113: case 1205: case 1206:
                return Rank.VIGIL;
            case 111: case 125: case 127: case 224: case 309: case 525:
            case 425: case 430: case 521: case 619: case 809: case 928:
            case 1006: case 1009: case 1018: case 1026: case 1108:
            case 1114: case 1116: case 1130:
                return Rank.POLYELEOS;
            case 702: case 801: case 816: case 831: case 913: case 923:
                return Rank.DOXOLOGY;
            case 905: case 1217: return Rank.SIX;
            default:return null; // unknown is NOT daily
        }
    }
    /** Actual service-day rank, not the unchanged civil display of the memorial.
     * Alternative transfers remain possible rather than an asserted appointment. */
    static Rank serviceRank(int j,CalendarStyle s){
        if(LectionaryCycle.paschaExcludesFixedService(j,s))return null;
        int key=LectionaryCycle.fixedKey(j,s);
        // The Menaion rank alone cannot appoint the Third Finding on Ascension.
        // The +50 transfer to Tuesday Matins remains a definite service.
        boolean unresolvedFinding=key==525&&s!=CalendarStyle.GREGORIAN&&LectionaryCycle.elapsed(j,s)==39;
        Rank result=unresolvedFinding?null:fixedRank(key);
        int y=s.date(j)[0];
        // First remove displaced or optional fixed-day ranks.
        for(FixedLectionary.Entry e:FixedLectionary.ENTRIES){
            if(e.key!=key||e.transfer.isEmpty())continue;
            int[] days=FixedLectionary.serviceDates(e,y,s);
            if(days.length!=1||days[0]!=j)result=null;
        }
        // Then add definite transfers; order of records cannot change the result.
        for(FixedLectionary.Entry e:FixedLectionary.ENTRIES){
            if(e.transfer.isEmpty()||(unresolvedFinding&&e.key==525))continue;
            int[] days=FixedLectionary.serviceDates(e,y,s);
            if(days.length==1&&days[0]==j){
                Rank r=fixedRank(e.key);
                if(r!=null&&(result==null||r.ordinal()<result.ordinal()))result=r;
            }
        }
        return result;
    }
    static List<String> notes(int j,CalendarStyle s,boolean en){
        List<String> out=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN)return out;
        int key=LectionaryCycle.fixedKey(j,s);
        Rank rank=serviceRank(j,s);
        if(rank!=null)out.add((en?"Menaion rank: ":"Ранг служби Мінеї: ")+rank.label(en));
        if(key==720)out.add(en?"Prophet Elijah: six-stichera or polyeleos; vigil at a dedicated church or at the superior’s discretion.":"Пророк Ілля: шестерична або полієлейна служба; бдіння у престольному храмі або за рішенням настоятеля.");
        return out;
    }
}
