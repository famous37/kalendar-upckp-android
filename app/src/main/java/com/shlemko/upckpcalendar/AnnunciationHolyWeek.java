package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Annunciation on Holy Monday, Tuesday or Wednesday only.
 * Slavonic Typikon, March 26, Annunciation chapters; corroborated by the
 * Byzantine-Slavonic lectionary and the 2026 Holy Tuesday rubrics.
 * No assumption about local parish practice or the Gregorian Paschalion.
 */
final class AnnunciationHolyWeek {
    final int delta;
    private AnnunciationHolyWeek(int delta){this.delta=delta;}
    static AnnunciationHolyWeek of(int jdn,CalendarStyle style){
        if(style==CalendarStyle.GREGORIAN)return null;
        int[] d=style.date(jdn),c=CalendarMath.fromJulianDayGregorian(jdn);
        if(d[1]!=3||d[2]!=25)return null;
        return ofDelta(jdn-style.pascha(c[0]));
    }
    static AnnunciationHolyWeek ofDelta(int delta){
        return delta>=-6&&delta<=-4?new AnnunciationHolyWeek(delta):null;
    }
    boolean greatCompline(){return delta!=-6;}
    boolean forgiveness(){return delta==-4;}
    String matins(boolean en){return en?"Lk 1:39–49, 56":"Лк. 1:39–49, 56";}
    String apostle(boolean en){return en?"Heb 2:11–18 · lection 306":"Євр. 2:11–18 · зачало 306";}
    String feastGospel(boolean en){return en?"Lk 1:24–38 · lection 3":"Лк. 1:24–38 · зачало 3";}
    String dayGospel(boolean en){
        String s=delta==-6?"24:3–35":delta==-5?"24:36–26:2":"26:6–16";
        int n=delta==-6?98:delta==-5?102:108;
        return (en?"Mt ":"Мф. ")+s+(en?" · lection ":" · зачало ")+n;
    }
    String food(boolean en){
        return en?"Oil and wine permitted by the special rubric; no fish.":"За особливим уставним приписом дозволяються олія та вино; без риби.";
    }
    List<String> rubrics(boolean en){
        List<String> r=new ArrayList<>();
        r.add(greatCompline()?(en?"Vigil: Great Compline with Litia, followed by Matins.":"Всенічне бдіння: велике повечір’я з литією, далі утреня."):
            (en?"Vigil: Great Vespers with Litia, followed by Matins.":"Всенічне бдіння: велика вечірня з литією, далі утреня."));
        r.add(en?"At Matins: God is the Lord and the festal troparion three times; the ordinary Matins Gospel is omitted.":"На утрені: «Бог Господь» і тропар свята тричі; рядове Євангеліє утрені не читається.");
        r.add(delta==-5?(en?"Canon of the feast with the Triodion two-ode canon.":"Канон свята поєднується з двопіснцем Тріоді."):
            (en?"Canon of the feast with the Triodion three-ode canon.":"Канон свята поєднується з трипіснцем Тріоді."));
        r.add(en?"At the Hours: readings from the four Gospels.":"На часах читається Чотириєвангеліє.");
        if(forgiveness())r.add(en?"After the Hours and Typika: rite of forgiveness.":"Після часів та зображальних — чин прощення.");
        r.add(en?"Vespers with the Liturgy of St John Chrysostom.":"Вечірня з літургією святителя Іоана Золотоустого.");
        return r;
    }
    List<String> readings(boolean en){
        List<String> r=new ArrayList<>();
        r.add((en?"Matins: ":"Утреня: ")+matins(en));
        r.add((en?"Liturgy · Apostle: ":"Літургія · Апостол: ")+apostle(en));
        r.add((en?"Liturgy · Gospel of the feast: ":"Літургія · Євангеліє свята: ")+feastGospel(en));
        r.add((en?"Liturgy · Gospel of the day: ":"Літургія · Євангеліє дня: ")+dayGospel(en));
        return r;
    }
}
