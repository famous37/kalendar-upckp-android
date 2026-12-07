package com.shlemko.upckpcalendar;
import java.util.Locale;

/** Year-independent indices for the Slavonic base lectionary.
 * The September Gospel jump is independent of the Apostle.
 * Christmas/Theophany and the pre-Triodion realignment require further rubrics.
 */
final class LectionaryCycle {
    private LectionaryCycle(){}
    static int previousSunday(int j){return j-1-Math.floorMod(j-1-6,7);}
    static int nextSunday(int j){return j+1+Math.floorMod(6-j-1,7);}
    static int lukeStart(int pascha,CalendarStyle style){
        int year=style.date(pascha)[0];
        return nextSunday(style.jdn(year,9,14))+1;
    }
    static int deltaToUpcoming(int j,CalendarStyle s){return j-SundayCycle.nextPascha(j,s);}
    static int elapsed(int j,CalendarStyle s){return j-SundayCycle.previousPascha(j,s);}
    static int triodionDelta(int j,CalendarStyle s){
        int delta=deltaToUpcoming(j,s);
        return delta>=-70&&delta<0?delta:0;
    }
    /** 0-based ordinary row, Monday to Sunday, starting Monday of Holy Spirit. */
    static int apostleIndex(int j,CalendarStyle s){return elapsed(j,s)-50;}
    static int gospelIndex(int j,CalendarStyle s){
        int start=lukeStart(SundayCycle.previousPascha(j,s),s);
        return j>=start?17*7+j-start:apostleIndex(j,s);
    }
    static boolean validOrdinary(int i){return i>=0&&i<32*7;}
    /** Later winter readings must not be represented as a resolved daily order. */
    static boolean winterAdjustment(int j,CalendarStyle s){
        int[] d=s.date(j);return d[1]==12||d[1]==1||d[1]==2;
    }
    static int fixedKey(int j,CalendarStyle s){
        int[] d=s.date(j);return d[1]*100+d[2];
    }
    static String[] fixedFeast(int j,CalendarStyle s){
        switch(fixedKey(j,s)){
            case 106:return new String[]{"Tit 2:11-14,3:4-7","Mt 3:13-17"};
            case 202:return new String[]{"Heb 7:7-17","Lk 2:22-40"};
            case 325:return new String[]{"Heb 2:11-18","Lk 1:24-38"};
            case 624:return new String[]{"Rom 13:11-14:4","Lk 1:5-25,57-68,76,80"};
            case 629:return new String[]{"2Cor 11:21-12:9","Mt 16:13-19"};
            case 806:return new String[]{"2Pet 1:10-19","Mt 17:1-9"};
            case 815:return new String[]{"Phil 2:5-11","Lk 10:38-42,11:27-28"};
            case 908:return new String[]{"Phil 2:5-11","Lk 10:38-42,11:27-28"};
            case 914:return new String[]{"1Cor 1:18-24","Jn 19:6-11,13-20,25-28,30-35"};
            case 1121:return new String[]{"Heb 9:1-7","Lk 10:38-42,11:27-28"};
            case 1225:return new String[]{"Gal 4:4-7","Mt 2:1-12"};
            default:return null;
        }
    }
    static String localize(String s,boolean en){
        String[][] names={{"1Cor","1 Кор."},{"2Cor","2 Кор."},{"1Thess","1 Сол."},{"2Thess","2 Сол."},{"1Tim","1 Тим."},{"2Tim","2 Тим."},{"1Pet","1 Пет."},{"2Pet","2 Пет."},{"1Jn","1 Ін."},{"2Jn","2 Ін."},{"3Jn","3 Ін."},{"Acts","Діян."},{"Rom","Рим."},{"Heb","Євр."},{"Gal","Гал."},{"Eph","Еф."},{"Phil","Флп."},{"Col","Кол."},{"Tit","Тит."},{"Jas","Як."},{"Jude","Іуд."},{"Mt","Мф."},{"Mk","Мк."},{"Lk","Лк."},{"Jn","Ін."}};
        for(String[] pair:names){
            String eng=pair[0].replaceAll("^([123])","$1 ");
            s=s.replace(pair[0]+" ",(en?eng:pair[1])+" ");
        }
        return s.replace('-', '–');
    }
}
