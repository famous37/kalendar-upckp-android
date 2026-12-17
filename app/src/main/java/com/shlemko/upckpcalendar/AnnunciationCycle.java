package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;

/** Annunciation cycle in the printed Slavonic Typikon.
 * Civil-day offsets refer to the liturgical day, not the preceding evening.
 * No claim of a complete local parish or UOC-KP service order.
 */
final class AnnunciationCycle {
    private AnnunciationCycle(){}
    static int feastDelta(int jdn,CalendarStyle s){
        int y=s.date(jdn)[0];
        return s.jdn(y,3,25)-s.pascha(y);
    }
    static int forefeastDelta(int f){
        if(f==-7)return -10;
        if(f>=-6&&f<=3)return Integer.MIN_VALUE;
        if(f==-18||f==-16)return f-2;
        return f-1;
    }
    static boolean hasLeaveTaking(int f){return f<-8;}
    static int greatCanonDelta(int f){return f==-18||f==-17?-19:-17;}
    static List<String> notes(int j,CalendarStyle s,boolean en){
        List<String> r=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN)return r;
        int f=feastDelta(j,s),y=s.date(j)[0],d=j-s.pascha(y);
        // Outside the documented traditional range do not extrapolate special chapters.
        if(f < -48 || f > 3)return r;
        int pre=forefeastDelta(f);
        if(d==pre)r.add(en?"Forefeast of Annunciation (service day).":"Передсвято Благовіщення (день служби).");
        if(d==f-1&&pre!=d)r.add(pre==Integer.MIN_VALUE?
            (en?"No separate forefeast service in this coincidence.":"При цьому збігу окремої служби передсвята немає."):
            (en?"The forefeast service has been transferred to an earlier day.":"Службу передсвята перенесено на попередній день."));
        if(d==f+1)r.add(hasLeaveTaking(f)?
            (en?"Leave-taking of Annunciation.":"Віддання Благовіщення."):
            (en?"No separate leave-taking service. The appointed hymns of the Archangel and both canons of March 26 are assigned to a Compline in the sixth week of Lent; exact day requires the rubric.":"Окремої служби віддання немає. Стихири Архангела й обидва канони 26 березня переносяться на повечір’я шостої седмиці посту; день визначається за уставом."));
        if(greatCanonDelta(f)!=-17){
            if(d==-19)r.add(en?"Great Canon service transferred to Tuesday of the fifth week.":"Службу Великого канону перенесено на вівторок п’ятої седмиці.");
            if(d==-17)r.add(en?"The Typikon appoints the Great Canon service for Tuesday this week.":"За уставом службу Великого канону цього тижня призначено на вівторок.");
        }
        return r;
    }
    static boolean bright(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return false;
        int[] d=s.date(j);
        int f=feastDelta(j,s);
        return d[1]==3&&d[2]==25&&f>=1&&f<=3;
    }
    static List<String> brightRubrics(boolean en){
        List<String> r=new ArrayList<>();
        r.add(en?"Great Vespers with Paschal opening, five festal Old Testament readings and Litia.":"Велика вечірня з пасхальним початком, п’ятьма пареміями свята та литією.");
        r.add(en?"Matins: Paschal opening, polyeleos and festal Gospel; no Six Psalms or kathismas.":"Утреня: пасхальний початок, полієлей і Євангеліє свята; без шестипсалмія та кафизм.");
        r.add(en?"Canons: Pascha on six and Annunciation on eight.":"Канони: Пасхи на шість, Благовіщення на вісім.");
        r.add(en?"Paschal Hours; Liturgy of St John Chrysostom.":"Пасхальні часи; літургія Іоана Золотоустого.");
        return r;
    }
    static List<String> brightReadings(int delta,boolean en){
        List<String> r=new ArrayList<>();
        if(delta<1||delta>3)return r;
        String[] apostle={"1:12–17, 21–26","2:14–21","2:22–36"};
        String[] gospel={"1:18–28","24:12–35","1:35–51"};
        r.add(en?"Matins: Lk 1:39–49, 56":"Утреня: Лк. 1:39–49, 56");
        r.add(en?"Liturgy · Apostle of the feast: Heb 2:11–18":"Літургія · Апостол свята: Євр. 2:11–18");
        r.add((en?"Liturgy · Apostle of the day: Acts ":"Літургія · Апостол дня: Діян. ")+apostle[delta-1]);
        r.add(en?"Liturgy · Gospel of the feast: Lk 1:24–38":"Літургія · Євангеліє свята: Лк. 1:24–38");
        r.add((en?"Liturgy · Gospel of the day: ":"Літургія · Євангеліє дня: ")+(delta==2?(en?"Lk ":"Лк. "):(en?"Jn ":"Ін. "))+gospel[delta-1]);
        return r;
    }
}
