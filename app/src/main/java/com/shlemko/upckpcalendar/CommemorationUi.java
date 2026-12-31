package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Presentation only: canonical feast names, dates, rankings and readings remain unchanged. */
final class CommemorationUi {
    private CommemorationUi(){}
    private static boolean en(ChurchDate d){return "en".equals(d.locale.getLanguage());}
    private static int delta(ChurchDate d){return d.jdn-d.calendarStyle.pascha(d.civil[0]);}
    private static int key(ChurchDate d){return d.old[1]*100+d.old[2];}
    // Fixed and Lenten commemorations of the same saint.
    private static final int[][] PAIRS={{217,-43},{1114,-35},{330,-21},{401,-14}};
    static boolean movingGreat(ChurchDate d){
        int n=delta(d);return n==-7||n==0||n==39||n==49;
    }
    static boolean fixedGreat(ChurchDate d){
        switch(key(d)){
            case 101:case 106:case 202:case 325:case 624:case 629:case 806:
            case 815:case 829:case 908:case 914:case 1001:case 1121:case 1225:return true;
            default:return false;
        }
    }
    static String movingCategory(ChurchDate d){
        int n=delta(d);boolean e=en(d);
        if(n>=-42&&n<=-14&&n%7==0){
            int week=(n+49)/7;
            return e?new String[]{"","First Sunday of Great Lent","Second Sunday of Great Lent","Third Sunday of Great Lent","Fourth Sunday of Great Lent","Fifth Sunday of Great Lent"}[week]:
                "Неділя "+week+"-та Великого посту";
        }
        if(n==-43)return e?"First Saturday of Great Lent":"Перша субота Великого посту";
        if(d.movable().startsWith("Стояння преподобної Марії Єгипетської"))
            return e?"Fifth week of Great Lent":"П’ятий тиждень Великого посту";
        if(n>=-6&&n<=-1)return e?"Holy Week":"Страсний тиждень";
        if(n>=1&&n<=6)return e?"Paschal cycle":"Пасхальний цикл";
        if(movingGreat(d))return e?"Movable great feast":"Рухоме велике свято";
        return e?"Movable commemoration":"Рухома пам’ять";
    }
    static String fixedCategory(ChurchDate d){
        return fixedGreat(d)?(en(d)?"Fixed great feast":"Нерухоме велике свято"):
            (en(d)?"Fixed commemoration":"Нерухома пам’ять");
    }
    static String movingTitle(ChurchDate d){
        return DayAppearance.title(d.movable(),d.locale);
    }
    static String qualifiedMoving(ChurchDate d){
        String title=movingTitle(d);
        if(title.isEmpty())return "";
        int n=delta(d);
        if((n>=-42&&n<=-14&&n%7==0)||n==-43)
            return movingCategory(d)+" · "+title;
        return title;
    }
    static String label(ChurchDate d,String raw){
        return !d.movable().isEmpty()&&raw.equals(d.movable())?qualifiedMoving(d):DayAppearance.title(raw,d.locale);
    }
    static List<String> titles(ChurchDate d,CalendarData.Day record){
        ArrayList<String> list=new ArrayList<>();
        if(!d.movable().isEmpty())list.add(qualifiedMoving(d));
        if(!record.feast.isEmpty()){
            String fixed=DayAppearance.title(record.feast,d.locale);
            if(!fixed.equals(movingTitle(d)))list.add(fixed);
        }
        if(record.feast.isEmpty()&&pairedFixed(d)){
            String saint=fixedSaint(d);
            if(!saint.equals(movingTitle(d)))list.add(saint);
        }
        if(list.isEmpty()&&!record.headline().isEmpty())list.add(DayAppearance.title(record.headline(),d.locale));
        return list;
    }
    static boolean pairedFixed(ChurchDate d){
        for(int[] pair:PAIRS)if(key(d)==pair[0])return true;
        return false;
    }
    static String fixedSaint(ChurchDate d){
        for(int[] pair:PAIRS)if(key(d)==pair[0]){
            switch(pair[0]){
                case 217:return en(d)?"Great Martyr Theodore the Recruit":"Великомученика Феодора Тирона";
                case 1114:return en(d)?"St Gregory Palamas":"Святителя Григорія Палами";
                case 330:return en(d)?"Venerable John Climacus":"Преподобного Іоана Ліствичника";
                case 401:return en(d)?"Venerable Mary of Egypt":"Преподобної Марії Єгипетської";
            }
        }
        return "";
    }
    static final class Related {
        final int jdn;
        final String label;
        Related(int jdn,String label){this.jdn=jdn;this.label=label;}
    }
    static List<Related> related(ChurchDate d){
        List<Related> result=new ArrayList<>();
        for(int[] pair:PAIRS)if(delta(d)==pair[1]){
            int other=d.calendarStyle.jdn(d.old[0],pair[0]/100,pair[0]%100);
            if(other!=d.jdn&&CalendarMath.supported(other))
                result.add(new Related(other,en(d)?"Fixed commemoration":"Нерухома пам’ять"));
        }
        for(int[] pair:PAIRS)if(key(d)==pair[0]){
            // Pair in the same ecclesiastical year, not the civil year:
            // in distant Julian centuries a fixed November date is in civil January.
            int other=d.calendarStyle.pascha(d.old[0])+pair[1];
            if(other!=d.jdn&&CalendarMath.supported(other))
                result.add(new Related(other,en(d)?"Lenten commemoration":"Великопісне вшанування"));
        }
        return result;
    }
    static int counterpart(ChurchDate d){
        List<Related> result=related(d);
        return result.isEmpty()?0:result.get(0).jdn;
    }
}
