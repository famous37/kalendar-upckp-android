package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;
/** General provisions from UOC-KP calendar 2019, pp. 4–5; not the full Typikon. */
final class TypikonRules {
    private TypikonRules() {}

    /** Index of special Menaion–Triodion coincidences (Typikon ch. 48).
     * This returns a candidate chapter, not a resolved order of services.
     * Windows follow K. Nikolsky, glossary, "Mark chapters"; endpoints are
     * inclusive to avoid missing a possible special rubric.
     */
    enum MarkChapter {
        THREE_HIERARCHS("Три святителі","Three Hierarchs","30 січня","30 January"),
        MEETING("Стрітення Господнє та його святковий цикл","Meeting of the Lord and its festal cycle","1, 2, 9 лютого","1, 2, 9 February"),
        FORERUNNER("Перше і друге знайдення глави Іоана Предтечі","First and second finding of the head of St John the Baptist","24 лютого","24 February"),
        FORTY_MARTYRS("Сорок Севастійських мучеників","Forty Martyrs of Sebaste","9 березня","9 March"),
        ANNUNCIATION("Благовіщення Пресвятої Богородиці та його святковий цикл","Annunciation and its festal cycle","24–26 березня","24–26 March"),
        GEORGE("Великомученик Юрій","Great Martyr George","23 квітня","23 April"),
        JOHN("Апостол і євангеліст Іоан Богослов","Apostle and Evangelist John","8 травня","8 May");
        final String uk,en,sourceUk,sourceEn;
        MarkChapter(String uk,String en,String sourceUk,String sourceEn) {
            this.uk=uk;this.en=en;this.sourceUk=sourceUk;this.sourceEn=sourceEn;
        }
        String label(boolean english) {
            return (english?en:uk)+" · "+(english?"Typikon, chapter 48: ":"Типікон, глава 48: ")+(english?sourceEn:sourceUk);
        }
    }
    static MarkChapter markChapter(int jdn,CalendarStyle s) {
        int[] d=s.date(jdn),civil=CalendarMath.fromJulianDayGregorian(jdn);
        return markChapter(d[1]*100+d[2],jdn-s.pascha(civil[0]));
    }
    static MarkChapter markChapter(int k,int delta) {
        if(k==130&&delta>=-70&&delta<=-51)return MarkChapter.THREE_HIERARCHS;
        // Afterfeast duration can shorten: this is a candidate window only.
        if(k>=201&&k<=209&&delta>=-70&&delta<=-48)return MarkChapter.MEETING;
        if(k==224&&delta>=-56&&delta<=-28)return MarkChapter.FORERUNNER;
        if(k==309&&delta>=-43&&delta<=-15)return MarkChapter.FORTY_MARTYRS;
        if(k>=324&&k<=326&&delta>=-29&&delta<=3)return MarkChapter.ANNUNCIATION;
        if(k==423&&delta>=-2&&delta<=32)return MarkChapter.GEORGE;
        if(k==508&&delta>=13&&delta<=42)return MarkChapter.JOHN;
        return null;
    }

    /** Eucharistic liturgy of Annunciation in the printed Slavonic Typikon.
     * This is not the modern Greek parish rule for transferring the feast.
     * The Gregorian Paschalion option is not a verified UOC-KP calendar.
     */
    enum AnnunciationLiturgy {
        CHRYSOSTOM(false,false), CHRYSOSTOM_VESPERS(false,true),
        BASIL(true,false), BASIL_VESPERS(true,true);
        final boolean basil,vespers;
        AnnunciationLiturgy(boolean basil,boolean vespers){this.basil=basil;this.vespers=vespers;}
        String label(boolean en) {
            String name=basil?(en?"Divine Liturgy of St Basil the Great":"Божественна літургія святителя Василія Великого"):
                (en?"Divine Liturgy of St John Chrysostom":"Божественна літургія святителя Іоана Золотоустого");
            return name+(vespers?(en?", joined to Vespers":", у поєднанні з вечірнею"):"");
        }
    }
    static AnnunciationLiturgy annunciationLiturgy(int jdn,CalendarStyle style){
        if(style==CalendarStyle.GREGORIAN)return null;
        int[] d=style.date(jdn),c=CalendarMath.fromJulianDayGregorian(jdn);
        if(d[1]!=3||d[2]!=25)return null;
        return annunciationLiturgy(jdn-style.pascha(c[0]));
    }
    static AnnunciationLiturgy annunciationLiturgy(int delta){
        // Five Lenten Sundays; not Palm Sunday.
        if(delta==-42||delta==-35||delta==-28||delta==-21||delta==-14)
            return AnnunciationLiturgy.BASIL;
        // Holy Thursday and Holy Saturday retain Basil; Holy Friday is an exception.
        if(delta==-3||delta==-1)return AnnunciationLiturgy.BASIL_VESPERS;
        if(delta>=-48&&delta<=-2&&Math.floorMod(delta,7)!=0&&Math.floorMod(delta,7)!=6)
            return AnnunciationLiturgy.CHRYSOSTOM_VESPERS;
        return AnnunciationLiturgy.CHRYSOSTOM;
    }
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