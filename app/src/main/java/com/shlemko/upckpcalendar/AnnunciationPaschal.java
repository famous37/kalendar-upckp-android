package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;

/** Four special Annunciation chapters, Slavonic Typikon, March 26.
 * Only the verified selected rubrics are represented, not a complete service.
 * Sources: audit/MARK_CHAPTERS.md, stage four.
 */
final class AnnunciationPaschal {
    final int delta;
    private AnnunciationPaschal(int delta){this.delta=delta;}
    static AnnunciationPaschal of(int jdn, CalendarStyle style){
        if(style==CalendarStyle.GREGORIAN)return null;
        int[] d=style.date(jdn),c=CalendarMath.fromJulianDayGregorian(jdn);
        if(d[1]!=3||d[2]!=25)return null;
        return ofDelta(jdn-style.pascha(c[0]));
    }
    static AnnunciationPaschal ofDelta(int delta){
        return delta>=-3&&delta<=0?new AnnunciationPaschal(delta):null;
    }
    boolean feastFirst(){return delta==-2;}
    int eveParoemias(){return delta==-3?6:delta==-2?6:delta==-1?8:20;}
    int liturgyParoemias(){return delta==-3||delta==-2?5:delta==-1?15:0;}
    int passionGospels(){return delta==-2?12:0;}
    int festalGospelBeforePassion(){return delta==-2?8:0;}
    int festalGospelAfterOde(){return delta==0?6:0;}
    String food(boolean en){
        if(delta==-3)return en?"Oil and wine; no fish (Typikon, March 26).":"Олія та вино; без риби (Типікон, 26 березня).";
        if(delta==-2)return en?"Dry eating and wine (Typikon, March 26).":"Сухоїдіння та вино (Типікон, 26 березня).";
        if(delta==0)return en?"Pascha: no fasting.":"Пасха: посту немає.";
        return en?"Holy Saturday fasting; consult the daily rubric.":"Піст Великої суботи; ступінь посту за уставом дня.";
    }
    List<String> rubrics(boolean en){
        List<String> r=new ArrayList<>();
        if(delta==-3){
            r.add(en?"Vigil: Great Compline, Litia and Matins.":"Бдіння: велике повечір’я, литія та утреня.");
            r.add(en?"Polyeleos after the troparia; only the festal Matins Gospel.":"Полієлей після тропарів; на утрені лише Євангеліє свята.");
            r.add(en?"First Hour: the usual Holy Thursday Old Testament reading.":"На першому часі — паремія Великого четверга.");
            r.add(en?"Vespers with St Basil’s Liturgy; three Triodion and two festal readings.":"Вечірня з літургією Василія Великого: три паремії Тріоді й дві свята.");
        }else if(delta==-2){
            r.add(en?"Vigil consists of Matins. The twelve Passion Gospels remain.":"Бдіння складається з утрені. Зберігаються дванадцять Страсних Євангелій.");
            r.add(en?"Insert the festal Gospel between the seventh and eighth Passion Gospels; no polyeleos.":"Євангеліє свята між сьомим і восьмим Страсними Євангеліями; без полієлею.");
            r.add(en?"The Royal Hours retain their readings; the First Hour follows Matins.":"Великі часи зберігають читання; перший час після утрені.");
            r.add(en?"Vespers with St John Chrysostom’s Liturgy; three Triodion and two festal readings.":"Вечірня з літургією Іоана Золотоустого: три паремії Тріоді й дві свята.");
        }else if(delta==-1){
            r.add(en?"On Friday Vespers: three Triodion and five festal readings.":"На вечірні п’ятниці: три паремії Тріоді та п’ять свята.");
            r.add(en?"Matins: the burial praises, then polyeleos and the festal Gospel; the usual readings after the Great Doxology remain.":"Утреня: непорочні з похвалами, далі полієлей і Євангеліє свята; читання після великого славослов’я зберігаються.");
            r.add(en?"Vespers with St Basil’s Liturgy: fifteen Triodion readings; the festal readings were read the previous day.":"Вечірня з літургією Василія Великого: п’ятнадцять паремій Тріоді; паремії свята прочитані напередодні.");
        }else{
            r.add(en?"Kyriopascha. On Holy Saturday Vespers: one Triodion reading, five festal readings, then fourteen Triodion readings.":"Киріопасха. На вечірні Великої суботи: одна паремія Тріоді, п’ять свята, потім чотирнадцять Тріоді.");
            r.add(en?"At the Midnight Office: canon of Annunciation on six and Holy Saturday on eight.":"На полунощниці: канон Благовіщення на шість, Великої суботи на вісім.");
            r.add(en?"Paschal Matins: canons of Pascha and Annunciation on eight each; festal Gospel after Ode Six.":"Пасхальна утреня: канони Пасхи та Благовіщення на вісім кожний; Євангеліє свята після шостої пісні.");
            r.add(en?"Paschal Hours and antiphons; Liturgy of St John Chrysostom.":"Пасхальні часи й антифони; літургія Іоана Золотоустого.");
        }
        return r;
    }
    String dayApostle(boolean en){
        return delta==-3?(en?"1 Cor 11:23–32":"1 Кор. 11:23–32"):
            delta==-2?(en?"1 Cor 1:18–2:2":"1 Кор. 1:18–2:2"):
            delta==-1?(en?"Rom 6:3–11":"Рим. 6:3–11"):(en?"Acts 1:1–8":"Діян. 1:1–8");
    }
    String dayGospel(boolean en){
        if(delta==-3)return LectionaryCycle.localize("Mt 26:1-20; Jn 13:3-17; Mt 26:21-39; Lk 22:43-45; Mt 26:40-27:2",en);
        if(delta==-2)return LectionaryCycle.localize("Mt 27:1-38; Lk 23:39-43; Mt 27:39-54; Jn 19:31-37; Mt 27:55-61",en);
        return delta==-1?(en?"Mt 28:1–20":"Мф. 28:1–20"):(en?"Jn 1:1–17":"Ін. 1:1–17");
    }
    /** Retain the twelve Passion Gospels and insert the festal Gospel in place,
     * as specified by the Slavonic Typikon. No extra numbered Passion Gospel. */
    List<String> matinsReadings(boolean en){
        List<String> r=new ArrayList<>();
        String feast=en?"Gospel of the feast: Lk 1:39–49, 56":"Євангеліє свята: Лк. 1:39–49, 56";
        if(delta==-2){
            String[] passion=LectionaryCycle.passionGospels();
            for(int i=0;i<passion.length;i++){
                if(i==7)r.add(feast);
                r.add((i+1)+". "+LectionaryCycle.localize(passion[i],en));
            }
        }else{
            r.add(feast);
            if(delta==-1){
                r.add((en?"After the Great Doxology: ":"Після великого славослов’я: ")+LectionaryCycle.localize("Ezek 37:1-14",en));
                r.add(LectionaryCycle.localize("1Cor 5:6-8, Gal 3:13-14",en));
                r.add(LectionaryCycle.localize("Mt 27:62-66",en));
            }
        }
        return r;
    }
    List<String> readings(boolean en){
        List<String> r=new ArrayList<>();
        r.add(en?"Matins · Gospel of the feast: Lk 1:39–49, 56":"Утреня · Євангеліє свята: Лк. 1:39–49, 56");
        String da=(en?"Liturgy · Apostle of the day: ":"Літургія · Апостол дня: ")+dayApostle(en);
        String fa=en?"Liturgy · Apostle of the feast: Heb 2:11–18":"Літургія · Апостол свята: Євр. 2:11–18";
        String dg=(en?"Liturgy · Gospel of the day: ":"Літургія · Євангеліє дня: ")+dayGospel(en);
        String fg=en?"Liturgy · Gospel of the feast: Lk 1:24–38":"Літургія · Євангеліє свята: Лк. 1:24–38";
        r.add(feastFirst()?fa:da);r.add(feastFirst()?da:fa);
        r.add(feastFirst()?fg:dg);r.add(feastFirst()?dg:fg);
        return r;
    }
}
