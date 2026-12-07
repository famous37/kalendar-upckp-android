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
            case 106: case 202: case 325: case 624: case 629: case 806:
            case 815: case 829: case 908: case 914: case 1121: case 1225:
                return Rank.GREAT;
            case 224: case 309: case 525: case 425: case 508: case 430:
            case 619: case 809: case 926: case 1006: case 1009: case 1018:
            case 1026: case 1108: case 1114: case 1116: case 1130:
                return Rank.POLYELEOS;
            case 702: case 801: case 816: case 831: case 913: case 923:
                return Rank.DOXOLOGY;
            case 905: case 1217: return Rank.SIX;
            default:return null; // unknown is NOT daily
        }
    }
    static List<String> notes(int j,CalendarStyle s,boolean en){
        List<String> out=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN)return out;
        int key=LectionaryCycle.fixedKey(j,s);
        Rank rank=fixedRank(key);
        if(rank!=null)out.add((en?"Standard fixed-date rank: ":"Основний ранг нерухомої служби: ")+rank.label(en));
        if(key==720)out.add(en?"Prophet Elijah: six-stichera or polyeleos; vigil at a dedicated church or at the superior’s discretion.":"Пророк Ілля: шестерична або полієлейна служба; бдіння у престольному храмі або за рішенням настоятеля.");
        if(!out.isEmpty())out.add(en?"The final service order depends on Sunday, Triodion, temple feast and Mark-chapter rules.":"Остаточний чин визначається збігами з неділею, Тріоддю, храмовим святом і Марковими главами.");
        return out;
    }
}
