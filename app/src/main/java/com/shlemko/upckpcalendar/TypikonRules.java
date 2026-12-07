package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;
/** General provisions from UOC-KP calendar 2019, pp. 4–5; not the full Typikon. */
final class TypikonRules {
    private TypikonRules() {}
    static boolean multiFast(int jdn, CalendarStyle s) {
        int[] c=CalendarMath.fromJulianDayGregorian(jdn), d=s.date(jdn);
        int p=s.pascha(c[0]), m=d[1], n=d[2];
        return (jdn>=p-48&&jdn<p)||(jdn>=p+57&&jdn<=s.jdn(d[0],6,28))
            ||(m==8&&n<=14)||(m==11&&n>=15)||(m==12&&n<=24);
    }
    static boolean great(int jdn, CalendarStyle s) {
        int[] c=CalendarMath.fromJulianDayGregorian(jdn),d=s.date(jdn);
        int delta=jdn-s.pascha(c[0]), k=d[1]*100+d[2];
        return delta==-7||delta==0||delta==39||delta==49||k==101||k==106||k==202||k==325||k==624||k==629||k==806||k==815||k==829||k==908||k==914||k==1001||k==1121||k==1225;
    }
    static List<String> wedding(int jdn,CalendarStyle s,boolean en) {
        List<String> r=new ArrayList<>();
        int[] c=CalendarMath.fromJulianDayGregorian(jdn),d=s.date(jdn),next=s.date(jdn+1);
        int p=s.pascha(c[0]),delta=jdn-p,k=d[1]*100+d[2],nk=next[1]*100+next[2],w=Math.floorMod(jdn,7);
        if(w==1||w==3||w==5)r.add(en?"Eve of Wednesday, Friday or Sunday":"Напередодні середи, п’ятниці або неділі");
        if(multiFast(jdn,s))r.add(en?"Multi-day fast":"Багатоденний піст");
        if((k>=1225)||(k>=101&&k<=107))r.add(en?"Christmastide":"Святки");
        if(delta>=-56&&delta<=-49)r.add(en?"Cheesefare period":"Сиропусний період");
        if(delta>=0&&delta<=6)r.add(en?"Bright Week":"Світла седмиця");
        if(great(jdn+1,s))r.add(en?"Eve of a great feast":"Навечір’я великого свята");
        if(k==829||k==914||nk==829||nk==914)r.add(en?"Beheading or Exaltation, or its eve":"Усікновення або Воздвиження, чи їх навечір’я");
        return r;
    }
    static String food(int jdn,CalendarStyle s,boolean en) {
        int[] c=CalendarMath.fromJulianDayGregorian(jdn),d=s.date(jdn);
        int k=d[1]*100+d[2],delta=jdn-s.pascha(c[0]),w=Math.floorMod(jdn,7);
        if(k==105||k==1224||k==829||k==914) {
            return en?"The edition permits food with oil on this observance.":"За виданням дозволяється їжа з олією.";
        }
        if(k==106||k==1225)return en?"No Wednesday/Friday fast on this feast.":"У це свято піст середи або п’ятниці скасовується.";
        if((w==2||w==4)&&((delta>=7&&delta<49)||k==202||k==806||k==908||k==1001||k==1121||k==815||k==624||k==629||k==508||k==926))
            return en?"Fish is permitted by the general rule in this edition; special coincidences require the daily rubric.":"За загальним правилом видання дозволяється риба; особливі збіги потребують уставної звірки.";
        return en?"Exact food rule depends on the daily rubric and pastoral guidance.":"Точний ступінь посту визначається уставом дня та пастирською настановою.";
    }
}