package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;
/** General provisions from UOC-KP calendar 2019, pp. 4–5; not the full Typikon. */
final class TypikonRules {
    private TypikonRules() {}

    /** Index of special Menaion–Triodion coincidences (Typikon ch. 48).
     * This returns a candidate chapter, not a resolved order of services.
     * The original windows follow K. Nikolsky, glossary, "Mark chapters".
     * Discrete cases follow the actual entries of ch. 48. See audit/MARK_CHAPTERS.md.
     */
    enum MarkChapter {
        THEOPHANY_LEAVETAKING("Віддання Богоявлення","Leave-taking of Theophany","14 січня","14 January"),
        THREE_HIERARCHS("Три святителі","Three Hierarchs","30 січня","30 January"),
        MEETING("Стрітення Господнє та його святковий цикл","Meeting of the Lord and its festal cycle","1, 2, 9 лютого","1, 2, 9 February"),
        FORERUNNER("Перше і друге знайдення глави Іоана Предтечі","First and second finding of the head of St John the Baptist","24 лютого","24 February"),
        FORTY_MARTYRS("Сорок Севастійських мучеників","Forty Martyrs of Sebaste","9 березня","9 March"),
        ANNUNCIATION("Благовіщення Пресвятої Богородиці та його святковий цикл","Annunciation and its festal cycle","24–26 березня","24–26 March"),
        GEORGE("Великомученик Юрій","Great Martyr George","23 квітня","23 April"),
        JOHN("Апостол і євангеліст Іоан Богослов","Apostle and Evangelist John","8 травня","8 May"),
        CONSTANTINE_HELEN("Рівноапостольні Константин і Єлена","Saints Constantine and Helen, Equal to the Apostles","21 травня, за зразком 8 травня","21 May, following 8 May"),
        THIRD_FINDING("Третє знайдення глави Іоана Предтечі","Third Finding of the Head of St John the Baptist","25 травня","25 May");
        final String uk,en,sourceUk,sourceEn;
        MarkChapter(String uk,String en,String sourceUk,String sourceEn) {
            this.uk=uk;this.en=en;this.sourceUk=sourceUk;this.sourceEn=sourceEn;
        }
        String label(boolean english) {
            return (english?en:uk)+" · "+(english?"Typikon, chapter 48: ":"Типікон, глава 48: ")+(english?sourceEn:sourceUk);
        }
    }
    static MarkChapter markChapter(int jdn,CalendarStyle s) {
        if(s==CalendarStyle.GREGORIAN)return null; // Slavonic chapters are not verified for Western Pascha.
        int[] d=s.date(jdn),civil=CalendarMath.fromJulianDayGregorian(jdn);
        return markChapter(d[1]*100+d[2],jdn-s.pascha(civil[0]));
    }
    static MarkChapter markChapter(int k,int delta) {
        if(k==114&&delta<=-70&&delta%7==0)return MarkChapter.THEOPHANY_LEAVETAKING;
        if(k==130&&delta>=-70&&delta<=-51)return MarkChapter.THREE_HIERARCHS;
        // Afterfeast duration can shorten: this is a candidate window only.
        if(k>=201&&k<=209&&delta>=-70&&delta<=-48)return MarkChapter.MEETING;
        // 24 February: Wednesday before Meatfare Sunday through Tuesday of Lent IV.
        if(k==224&&delta>=-60&&delta<=-26)return MarkChapter.FORERUNNER;
        if(k==309&&delta>=-43&&delta<=-15)return MarkChapter.FORTY_MARTYRS;
        if(k>=324&&k<=326&&delta>=-29&&delta<=3)return MarkChapter.ANNUNCIATION;
        if(k==423&&delta>=-2&&delta<=32)return MarkChapter.GEORGE;
        if(k==508&&delta>=13&&delta<=42)return MarkChapter.JOHN;
        if(k==521&&(delta==39||delta==42))return MarkChapter.CONSTANTINE_HELEN;
        // The 25 May entry has no explicit Ascension Day rule. Do not borrow 21 May.
        if(k==525&&(delta==42||delta>=47&&delta<=50||delta==55||delta==56))
            return MarkChapter.THIRD_FINDING;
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
        return new LiturgicalCalendar.FastContext(jdn,s).multi();
    }
    static boolean great(int jdn, CalendarStyle s) {
        int[] c=CalendarMath.fromJulianDayGregorian(jdn),d=s.date(jdn);
        int delta=jdn-s.pascha(c[0]), k=d[1]*100+d[2];
        return delta==-7||delta==0||delta==39||delta==49||k==101||k==106||k==202||k==325||k==624||k==629||k==806||k==815||k==829||k==908||k==914||k==1001||k==1121||k==1225;
    }
    static List<String> wedding(int jdn,CalendarStyle s,boolean en) {
        if(s==CalendarStyle.GREGORIAN)return FinnishRules.weddingReasons(jdn,en);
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

    /** Traditional baseline (Typikon 32–33; Lenten Triodion), not a personal prescription. */
    enum FastDegree {
        FREE("Без харчових обмежень","No dietary restriction"),
        CHEESE("Без м’яса; риба, яйця та молочне дозволені","No meat; fish, eggs and dairy permitted"),
        FISH("Пісна їжа з рибою, олією та вином","Fasting food with fish, oil and wine"),
        OIL("Пісна їжа з олією та вином, без риби","Fasting food with oil and wine, without fish"),
        ROE("Пісна їжа з олією; у слов’янській традиції також рибна ікра","Fasting food with oil; fish roe in the Slavonic tradition"),
        DRY("Сухоїдіння за строгим уставом","Dry eating under the strict rule"),
        COOKED_NO_OIL("Варена пісна їжа без олії та вина","Cooked fasting food without oil or wine"),
        STRICT("Суворий піст: без риби, олії та вина за строгим уставом","Strict fast: no fish, oil or wine under the strict rule"),
        HOLY_SATURDAY("Страсна субота: суворий піст, за уставом можливе вино без олії","Holy Saturday: strict fast; wine without oil in the traditional rule"),
        SPECIAL("Особливий уставний збіг — ступінь уточнюється","Special liturgical coincidence — consult the applicable rubric");
        final String uk,en;
        FastDegree(String uk,String en){this.uk=uk;this.en=en;}
        String label(boolean english){return english?en:uk;}
    }
    static FastDegree fastingDegree(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return FinnishRules.fastingDegree(j);
        LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,s);
        int k=f.key,w=f.weekday,delta=f.delta;
        boolean weekend=w>=5,weekly=w==2||w==4;
        boolean lent=f.lent,dorm=f.dormition,nat=f.nativity,apostles=f.apostles,single=f.single;
        if(f.conflict())return FastDegree.SPECIAL;
        if(f.free||k==106)return FastDegree.FREE;
        if(f.cheese)return FastDegree.CHEESE;
        if(single||k==1224)return FastDegree.OIL;
        if(lent){
            if(k==325){
                if(delta>=-6||s==CalendarStyle.GREGORIAN)return FastDegree.SPECIAL;
                return FastDegree.FISH;
            }
            if(delta==-7)return FastDegree.FISH;
            if(delta==-8)return FastDegree.ROE;
            if(delta==-1)return FastDegree.HOLY_SATURDAY;
            if(delta==-3)return FastDegree.OIL;
            if(delta>=-6)return FastDegree.STRICT;
            if(weekend)return FastDegree.OIL;
            if(delta>=-41&&(k==224||k==309||k==324||k==326||k==423||k==425))return FastDegree.OIL;
            if(delta==-18||delta==-17)return FastDegree.OIL;
            if(delta==-16)return FastDegree.SPECIAL;
            return FastDegree.STRICT;
        }
        if(dorm)return dormitionBaseline(k,w);
        if(apostles||nat){
            // UOC-KP calendars 2018/2019: Entrance permits fish even on Wednesday or Friday.
            if(nat&&k==1121)return FastDegree.FISH;
            // Preserve the edition's stricter final Nativity period and do not
            // extrapolate Slavonic service ranks to the Western Paschalion.
            if(nat&&k>=1220)return weekend||w==1||w==3?FastDegree.OIL:FastDegree.STRICT;
            ServiceRank.Rank rank=s==CalendarStyle.GREGORIAN?null:ServiceRank.serviceRank(j,s);
            return moderateFastDegree(w,rank,apostles&&k==624);
        }
        if(weekly){
            if((delta>=7&&delta<49)||k==202||k==325||k==624||k==629||k==806||k==815||k==908||k==1001||k==1121||k==508||k==926)return FastDegree.FISH;
            return FastDegree.STRICT;
        }
        return FastDegree.FREE;
    }
    /** Ordinary Dormition fast baseline; local and temple exceptions are not inferred. */
    static FastDegree dormitionBaseline(int key,int weekday){
        if(key==806)return FastDegree.FISH;
        if(weekday>=5)return FastDegree.OIL;
        return weekday==1||weekday==3?FastDegree.COOKED_NO_OIL:FastDegree.DRY;
    }
    /** Typikon 33, 48 (Nov 14), 51; conservative Monday interpretation
     * following Kashkin: oil rather than fish for middle-rank feasts. */
    static FastDegree moderateFastDegree(int weekday,ServiceRank.Rank rank,boolean nativityOfForerunner){
        if(nativityOfForerunner||weekday>=5||rank!=null&&rank.vigil)return FastDegree.FISH;
        if(rank!=null&&rank.doxology)return weekday==1||weekday==3?FastDegree.FISH:FastDegree.OIL;
        return weekday==1||weekday==3?FastDegree.OIL:FastDegree.STRICT;
    }
    static String fastingGuidance(FastDegree degree,boolean en){
        String common=en?"This is a traditional dietary guide, not an individual prescription. Local feast and parish rules, seafood and oil practices may differ.":"Це орієнтир традиційного посту, а не особистий припис. Місцеві святкові та храмові правила, вживання морепродуктів і різних олій можуть відрізнятися.";
        String pastoral=en?"Fasting is joined to prayer, repentance, Scripture, charity and reconciliation (Mt 6:1–18; Is 58:6–7). Avoid judging others. Children, pregnant or nursing women, older people, illness, necessary medicines, demanding work and limited food access call for pastoral and, where appropriate, medical guidance. Do not stop necessary medicines or fluids.":"Піст поєднується з молитвою, покаянням, читанням Писання, милостинею та примиренням (Мф. 6:1–18; Іс. 58:6–7). Не осуджуйте інших. Для дітей, вагітних і матерів, які годують, літніх людей, хворих, за необхідності ліків, важкої праці чи обмеженого доступу до їжі потрібна пастирська, а за потреби й медична порада. Не відмовляйтеся від необхідних ліків чи пиття.";
        String food=degree==FastDegree.FREE||degree==FastDegree.CHEESE||degree==FastDegree.SPECIAL?"":en?"Fasting food excludes meat, eggs and dairy. Wine permission is not an obligation. ":"Пісна їжа виключає м’ясо, яйця та молочні продукти. Дозвіл вина не є обов’язком його вживати. ";
        return food+common+"\n\n"+pastoral;
    }
}
