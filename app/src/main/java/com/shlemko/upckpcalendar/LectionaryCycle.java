package com.shlemko.upckpcalendar;
import java.util.Locale;

/** Year-independent indices for the Slavonic base lectionary.
 * The September Gospel jump is independent of the Apostle.
 * Weekday realignment after Theophany; Sunday and local feast substitutions remain separate.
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
        return (delta>=-70&&delta<0)||delta==-77?delta:0;
    }
    /** 0-based ordinary row, Monday to Sunday, starting Monday of Holy Spirit.
     * Week 33 has Monday through Saturday only; Publican Sunday is in the Triodion.
     */
    static int rawApostleIndex(int j,CalendarStyle s){return elapsed(j,s)-50;}
    static int rawGospelIndex(int j,CalendarStyle s){
        int start=lukeStart(SundayCycle.previousPascha(j,s),s);
        return j>=start?17*7+j-start:rawApostleIndex(j,s);
    }
    static int publican(int j,CalendarStyle s){return SundayCycle.nextPascha(j,s)-70;}
    static int afterTheophanySunday(int j,CalendarStyle s){
        int year=s.date(publican(j,s))[0];
        return nextSunday(s.jdn(year,1,6));
    }
    /** The winter gap is measured from the common Theophany boundary,
     * not separately from the exhausted Apostle and Gospel indices.
     * The boolean argument is retained for callers of the earlier API. */
    static int winterGapWeeks(int j,CalendarStyle s,boolean gospel){
        int interval=publican(j,s)-winterWeekdayStart(j,s);
        return interval>0?(interval+6)/7:0;
    }
    /** Typikon January 7, sixth rubric: restart immediately after Theophany
     * when the feast is Sunday or Monday; otherwise after its following Sunday. */
    static int winterWeekdayStart(int j,CalendarStyle s){
        int year=s.date(publican(j,s))[0],theophany=s.jdn(year,1,6);
        int weekday=Math.floorMod(theophany,7);
        return weekday==6||weekday==0?theophany+1:nextSunday(theophany)+1;
    }
    static boolean winterWeekdayRepeat(int j,CalendarStyle s,boolean gospel){
        return j>=winterWeekdayStart(j,s)&&j<publican(j,s)
            &&Math.floorMod(j,7)<5&&validOrdinary(backwardIndex(j,s));
    }
    static int backwardIndex(int j,CalendarStyle s){return 230+j-publican(j,s);}
    /** Typikon Dec 11: proper Forefathers readings use Apostle 29, Gospel 28.
     * Exchange the corresponding ordinary Sunday slots rather than repeat them. */
    static int forefathersExchange(int j,CalendarStyle s,int raw,boolean gospel){
        if(s==CalendarStyle.GREGORIAN||Math.floorMod(j,7)!=6||!validOrdinary(raw))return raw;
        int year=s.date(SundayCycle.previousPascha(j,s))[0];
        int forefathers=before(s.jdn(year,12,25),6)-7;
        int displaced=gospel?rawGospelIndex(forefathers,s):rawApostleIndex(forefathers,s);
        int proper=(gospel?27:28)*7+6;
        if(!validOrdinary(displaced)||displaced%7!=6)return raw;
        if(j==forefathers)return proper;
        return raw==proper?displaced:raw;
    }
    /** Typikon Dec 18 assigns the 26th Saturday Apostle and 29th Saturday Gospel.
     * Exchange their ordinary slots (Andreev section 5.2) independently. */
    static int nativitySaturday(int nat){
        int saturday=before(nat,5);
        return saturday==nat-1?saturday-7:saturday;
    }
    static int nativitySaturdayExchange(int j,CalendarStyle s,int raw,boolean gospel){
        if(s==CalendarStyle.GREGORIAN||Math.floorMod(j,7)!=5||!validOrdinary(raw))return raw;
        int year=s.date(SundayCycle.previousPascha(j,s))[0];
        int special=nativitySaturday(s.jdn(year,12,25));
        int displaced=gospel?rawGospelIndex(special,s):rawApostleIndex(special,s);
        int proper=(gospel?28:25)*7+5;
        if(!validOrdinary(displaced)||displaced%7!=5)return raw;
        if(j==special)return proper;
        return raw==proper?displaced:raw;
    }
    /** Base weekend slots, before the winter recovery of displaced readings. */
    private static int baseWeekendIndex(int j,CalendarStyle s,boolean gospel){
        int raw=gospel?rawGospelIndex(j,s):rawApostleIndex(j,s);
        if(gospel&&j<lukeStart(SundayCycle.previousPascha(j,s),s)&&raw>=119)return -1;
        return nativitySaturdayExchange(j,s,forefathersExchange(j,s,raw,gospel),gospel);
    }
    /** Conservative recovery of omitted Saturday/Sunday readings after Theophany.
     * Separate Apostle and Gospel inventories: the September jump does not move
     * the Apostle. Reserve the last Saturday and Zacchaeus Sunday. A displaced
     * slot is eligible only when its earlier ordinary reading was suppressed.
     * No invented pair when the documented candidates are exhausted.
     * See audit/WINTER_WEEKEND_READINGS.md for scope and editorial policy. */
    static int[] winterWeekendPair(int j,CalendarStyle s){
        int w=Math.floorMod(j,7),end=publican(j,s),start=afterTheophanySunday(j,s)+1;
        if(s==CalendarStyle.GREGORIAN||w<5||j<start||j>=end-1||end-start>35||replacesOrdinaryLiturgy(j,s))return null;
        if(w==6&&j==end-7)return null; // explicit Zacchaeus pair in Triodion
        int p=SundayCycle.previousPascha(j,s);
        if(start<p+50)return null;
        boolean[][] used=new boolean[2][230];
        java.util.List<java.util.List<Integer>> candidates=new java.util.ArrayList<>();
        for(int k=0;k<2;k++){candidates.add(new java.util.ArrayList<>());used[k][w==6?223:229]=true;}
        int first=p+50+w;
        for(int day=first;day<start;day+=7){
            int rawA=baseWeekendIndex(day,s,false),rawG=baseWeekendIndex(day,s,true);
            boolean replaced=replacesOrdinaryLiturgy(day,s);
            int nat=s.jdn(s.date(day)[0],12,25),fathers=before(nat,6);
            boolean proper=day==fathers-7||day==nativitySaturday(nat);
            // A suppressed Saturday consumes its row only when the actual transfer
            // has a valid receiving Friday and both reading indices. Do not recurse
            // through winterWeekendPair while constructing its own inventory.
            boolean transferable=w==5&&ordinaryTransferTargetForIndices(day,s,rawA,rawG)!=Integer.MIN_VALUE;
            // A proper exchange or a Saturday transferred to Friday consumes its slot.
            for(int k=0;k<2;k++){
                int index=k==0?rawA:rawG;
                if(!validOrdinary(index)||index%7!=w)continue;
                if(!replaced||proper||transferable)used[k][index]=true;
                else if(!candidates.get(k).contains(index))candidates.get(k).add(index);
            }
        }
        // Prefer omitted winter rows; then the earlier omitted Cross rows.
        for(java.util.List<Integer> list:candidates)list.sort((a,b)->{
            boolean aw=a>=17*7,bw=b>=17*7;
            return aw==bw?Integer.compare(a,b):aw?-1:1;
        });
        int day=start+Math.floorMod(w-Math.floorMod(start,7),7);
        for(;day<=j;day+=7){
            if(day==end-7||day==end-1||replacesOrdinaryLiturgy(day,s))continue;
            int[] pair={baseWeekendIndex(day,s,false),baseWeekendIndex(day,s,true)};
            for(int k=0;k<2;k++){
                if(validOrdinary(pair[k])&&pair[k]%7==w&&!used[k][pair[k]])continue;
                pair[k]=-1;
                for(int index:candidates.get(k))if(!used[k][index]){pair[k]=index;break;}
            }
            if(validOrdinary(pair[0])&&validOrdinary(pair[1])){
                used[0][pair[0]]=true;used[1][pair[1]]=true;
            }else pair=new int[]{-1,-1};
            if(day==j)return pair;
        }
        return null;
    }
    static int apostleIndex(int j,CalendarStyle s){
        if(winterWeekdayRepeat(j,s,false))return backwardIndex(j,s);
        if(j==publican(j,s)-1)return 229;
        int[] weekend=winterWeekendPair(j,s);
        if(weekend!=null)return weekend[0];
        int raw=rawApostleIndex(j,s);
        return nativitySaturdayExchange(j,s,forefathersExchange(j,s,raw,false),false);
    }
    static int gospelIndex(int j,CalendarStyle s){
        if(winterWeekdayRepeat(j,s,true))return backwardIndex(j,s);
        if(j==publican(j,s)-1)return 229;
        int[] weekend=winterWeekendPair(j,s);
        if(weekend!=null)return weekend[1];
        int start=lukeStart(SundayCycle.previousPascha(j,s),s),raw=rawGospelIndex(j,s);
        // Before the start of Luke, repeat the last necessary Matthew weekdays
        // when the nominal 17-week Matthew/Mark sequence is exhausted.
        if(j<start&&raw>=119){
            if(autumnWeekendReplacement(j,s))return -1; // proper Cross readings
            int repeated=119-(start-j);
            return repeated>=105&&repeated<119?repeated:-1;
        }
        return nativitySaturdayExchange(j,s,forefathersExchange(j,s,raw,true),true);
    }
    static boolean validOrdinary(int i){return i>=0&&i<230;}
    /** Weekends and other exceptional winter substitutions still need precedence rules. */
    static boolean winterAdjustment(int j,CalendarStyle s){
        int[] d=s.date(j);return d[1]==12||d[1]==1||d[1]==2;
    }
    // Fixed dominical feasts replace the Sunday office as well as the daily
    // Eucharistic readings. Meeting and Annunciation have distinct rubrics.
    enum SeasonalLiturgy { BASIL, CHRYSOSTOM, PRESANCTIFIED, NO_FULL_LITURGY, NO_LITURGY }
    static SeasonalLiturgy seasonalLiturgy(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return null;
        int d=j-SundayCycle.nextPascha(j,s),w=Math.floorMod(j,7);
        // Typikon ch. 48, February 2: the Meeting on Cheese Wednesday or Friday
        // has the full Liturgy of St John Chrysostom, not an aliturgical day.
        if(d==-53||d==-51){
            if(fixedKey(j,s)==202&&MeetingCycle.cheeseLiturgyException(d))return SeasonalLiturgy.CHRYSOSTOM;
            return SeasonalLiturgy.NO_LITURGY;
        }
        if(d==-2)return SeasonalLiturgy.NO_LITURGY;
        if(d==-3||d==-1||d==-42||d==-35||d==-28||d==-21||d==-14)return SeasonalLiturgy.BASIL;
        if(d>=-6&&d<=-4)return SeasonalLiturgy.PRESANCTIFIED;
        if(d>=-48&&d<=-8){
            if(w>=5)return SeasonalLiturgy.CHRYSOSTOM;
            int pascha=SundayCycle.nextPascha(j,s);
            int churchYear=s.date(pascha)[0];
            int ann=s.jdn(churchYear,3,25)-pascha;
            int canonDay=(ann==-18||ann==-17)?-19:-17;
            if(w==2||w==4||d==canonDay)return SeasonalLiturgy.PRESANCTIFIED;
            return SeasonalLiturgy.NO_FULL_LITURGY;
        }
        if(d==-7||j==SundayCycle.previousPascha(j,s))return SeasonalLiturgy.CHRYSOSTOM;
        return null;
    }
    /** Typikon 50: Pascha itself has its own service, with the explicit
     * Annunciation combination in ch. 48. Calendar commemoration remains;
     * a fixed Menaion service is not appointed on Pascha by default. */
    static boolean paschaExcludesFixedService(int j,CalendarStyle s){
        return s!=CalendarStyle.GREGORIAN&&elapsed(j,s)==0&&fixedKey(j,s)!=325;
    }
    /** Eucharistic readings of a Menaion commemoration are not automatically
     * appointed at every service. Annunciation has its own explicit rubrics.
     * Keep the Menaion records independent of the service that uses them. */
    enum FixedReadingAppointment { ORDINARY, CONDITIONAL, OMIT_EUCHARISTIC }
    static FixedReadingAppointment fixedReadingAppointment(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN||noLiturgyRoyalHours(j,s))
            return FixedReadingAppointment.OMIT_EUCHARISTIC;
        if(TypikonRules.annunciationLiturgy(j,s)!=null||fixedLordFeast(j,s))
            return FixedReadingAppointment.ORDINARY;
        SeasonalLiturgy kind=seasonalLiturgy(j,s);
        if(kind==SeasonalLiturgy.NO_LITURGY)return FixedReadingAppointment.OMIT_EUCHARISTIC;
        if(kind==SeasonalLiturgy.PRESANCTIFIED||kind==SeasonalLiturgy.NO_FULL_LITURGY)
            return FixedReadingAppointment.CONDITIONAL;
        return FixedReadingAppointment.ORDINARY;
    }
    /** Proper Matins Gospel and liturgical readings have independent appointments.
     * For these explicit Mark-chapter combinations the Sunday or feast Gospel
     * takes precedence over the saint's Matins Gospel. */
    static boolean omitSaintMatins(FixedLectionary.Entry e,int j,CalendarStyle s){
        int tri=triodionDelta(j,s),paschal=elapsed(j,s);
        // Palm Sunday retains its own Matins Gospel even on Annunciation.
        if(e.key==325&&tri==-7)return true;
        // Ch. 48, 30 January, 24 February and 25 May (refers back to 8 May).
        if(s!=CalendarStyle.GREGORIAN){
            if(e.key==130&&(tri==-70||tri==-63||tri==-56))return true;
            if(e.key==224&&(tri==-56||tri==-49))return true;
            if(e.key==525&&paschal==42)return true;
        }
        if(e.key==224||e.key==309){
            if(tri==-42||tri==-35||tri==-28||e.key==309&&(tri==-21||tri==-14))return true;
        }
        if(e.key==423&&(paschal==7||paschal==14||paschal==21||paschal==28))return true;
        return e.key==508&&(paschal==14||paschal==21||paschal==28||paschal==35||paschal==39||paschal==42);
    }
    static boolean meetingOnlyLiturgy(int j,CalendarStyle s){
        return s!=CalendarStyle.GREGORIAN&&fixedKey(j,s)==202&&triodionDelta(j,s)==-57;
    }
    static boolean fixedLordFeast(int j,CalendarStyle s){
        int key=fixedKey(j,s);
        return key==106||key==806||key==914||key==1225;
    }
    static boolean noLiturgyRoyalHours(int j,CalendarStyle s){
        int y=s.date(j)[0];
        for(int eve:new int[]{s.jdn(y,1,5),s.jdn(y,12,24)}){
            int w=Math.floorMod(eve,7);
            if((w==5&&j==eve-1)||(w==6&&j==eve-2))return true;
        }
        return false;
    }
    /** On an extra pre-Luke weekend, the special Cross pair replaces both
     * ordinary readings; never show an orphaned ordinary Apostle. */
    static boolean autumnWeekendReplacement(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN||Math.floorMod(j,7)<5)return false;
        int p=SundayCycle.previousPascha(j,s);
        int start=lukeStart(p,s);
        if(j>=start||start<=p+50+119)return false;
        int cross=s.jdn(s.date(j)[0],9,14);
        return j==before(cross,5)||j==before(cross,6)||j==after(cross,5)||j==after(cross,6);
    }
    static boolean replacesOrdinaryLiturgy(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return false;
        if(fixedLordFeast(j,s)||noLiturgyRoyalHours(j,s)||autumnWeekendReplacement(j,s)||meetingOnlyLiturgy(j,s)||MeetingCycle.feastWithAsceticFathers(j,s))return true;
        if(Math.floorMod(j,7)==5&&j==nativitySaturday(s.jdn(s.date(j)[0],12,25)))return true;
        // The Sundays of the Forefathers and of the Fathers before Nativity
        // always use their proper Apostle and Gospel instead of the ordinary pair.
        if(Math.floorMod(j,7)==6){
            int nat=s.jdn(s.date(j)[0],12,25),fathers=before(nat,6);
            if(j==fathers||j==fathers-7)return true;
        }
        int k=fixedKey(j,s),w=Math.floorMod(j,7);
        // Typikon, March 26: Annunciation on the third, fourth or
        // Akathist Saturday of Lent uses only the festal Eucharistic pair.
        if(k==325){
            int d=triodionDelta(j,s);
            if(d==-29||d==-22||d==-15)return true;
        }
        // Great feasts of the Theotokos and saints combine with Sunday,
        // but on weekdays their own readings replace the ordinary pair.
        // Meeting and Annunciation require their own movable-cycle chapters.
        if(w!=6&&(k==101||k==624||k==629||k==815||k==829||k==908||k==1001||k==1121))return true;
        // A weekday Eve has the Eucharistic readings at the Vesperal Liturgy.
        return w<5&&(k==105||k==1224);
    }
    /** Great fixed feasts with the ordinary weekday readings moved to an adjacent day.
     * Typikon general rule: Tuesday–Saturday to the previous day; Monday to Tuesday.
     * Special Triodion, Paschal and unresolved feast collisions are excluded here. */
    static boolean ordinaryTransferFeast(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN||Math.floorMod(j,7)==6)return false;
        int k=fixedKey(j,s);
        return fixedLordFeast(j,s)||k==101||k==624||k==629||k==815||k==829||k==908||k==1001||k==1121;
    }
    static int ordinaryTransferTarget(int j,CalendarStyle s){
        if(!ordinaryTransferFeast(j,s))return Integer.MIN_VALUE;
        return ordinaryTransferTargetForIndices(j,s,apostleIndex(j,s),gospelIndex(j,s));
    }
    static int ordinaryTransferTargetForIndices(int j,CalendarStyle s,int ai,int gi){
        if(!CalendarMath.supported(j)||!ordinaryTransferFeast(j,s)||elapsed(j,s)<50||triodionDelta(j,s)!=0||autumnWeekendReplacement(j,s))return Integer.MIN_VALUE;
        int target=j+(Math.floorMod(j,7)==0?1:-1);
        if(!CalendarMath.supported(target)||elapsed(target,s)<50||triodionDelta(target,s)!=0
            ||replacesOrdinaryLiturgy(target,s))return Integer.MIN_VALUE;
        if(!validOrdinary(ai)||!validOrdinary(gi))return Integer.MIN_VALUE;
        if(!validOrdinary(apostleIndex(target,s))||!validOrdinary(gospelIndex(target,s)))return Integer.MIN_VALUE;
        return target;
    }
    static int[] ordinaryTransferSources(int j,CalendarStyle s){
        int[] sources=new int[2];int count=0;
        for(int source:new int[]{j-1,j+1})
            if(CalendarMath.supported(source)&&ordinaryTransferTarget(source,s)==j)sources[count++]=source;
        return java.util.Arrays.copyOf(sources,count);
    }
    static boolean basilLiturgyOnFixedLordFeast(int j,CalendarStyle s){
        int k=fixedKey(j,s);
        return (k==106||k==1225)&&(Math.floorMod(j,7)==6||Math.floorMod(j,7)==0);
    }
    static int fixedKey(int j,CalendarStyle s){
        int[] d=s.date(j);return d[1]*100+d[2];
    }
    static String[] fixedFeast(int j,CalendarStyle s){
        for(FixedLectionary.Entry entry:FixedLectionary.ENTRIES)
            if(entry.key==fixedKey(j,s))return new String[]{entry.apostle,entry.gospel};
        return null;
    }
    static int before(int j,int weekday){return j-1-Math.floorMod(j-1-weekday,7);}
    static int after(int j,int weekday){return j+1+Math.floorMod(weekday-j-1,7);}
    static int nativityKinsmenDay(int nativity){
        return Math.floorMod(nativity,7)==6?nativity+1:after(nativity,6);
    }
    // All applicable commemorative weekend readings; do not infer precedence at collisions.
    static java.util.List<String[]> festalWeekends(int j,CalendarStyle s){
        java.util.List<String[]> out=new java.util.ArrayList<>();
        int y=s.date(j)[0],cross=s.jdn(y,9,14);
        if(j==before(cross,5))out.add(new String[]{"Субота перед Воздвиженням","Saturday before Exaltation","1Cor 2:6-9","Mt 10:37-11:1"});
        if(j==before(cross,6))out.add(new String[]{"Неділя перед Воздвиженням","Sunday before Exaltation","Gal 6:11-18","Jn 3:13-17"});
        if(j==after(cross,5))out.add(new String[]{"Субота після Воздвиження","Saturday after Exaltation","1Cor 1:26-29","Jn 8:21-30"});
        if(j==after(cross,6))out.add(new String[]{"Неділя після Воздвиження","Sunday after Exaltation","Gal 2:16-20","Mk 8:34-9:1"});
        for(int n=y-1;n<=y+1;n++){
            int nat=s.jdn(n,12,25),theo=s.jdn(n,1,6);
            if(j==before(nat,6)-7)out.add(new String[]{"Неділя святих праотців","Sunday of the Holy Forefathers","Col 3:4-11","Lk 14:16-24"});
            int beforeNat=nativitySaturday(nat);
            if(j==beforeNat)out.add(new String[]{"Субота перед Різдвом","Saturday before Nativity","Gal 3:8-12","Lk 13:18-29"});
            // If 24 December is Saturday, the ordinary pre-Nativity Saturday
            // pair is read a week earlier. The Eve has its own Liturgy pair.
            if(j==nat-1&&Math.floorMod(j,7)==5)
                out.add(new String[]{"Навечір’я Різдва · літургія","Nativity Eve · Liturgy","Gal 3:15-22","Mt 13:31-36"});
            if(j==before(nat,6))out.add(new String[]{"Неділя святих отців перед Різдвом","Sunday of the Holy Fathers before Nativity","Heb 11:9-10,17-23,32-40","Mt 1:1-25"});
            if(j==after(nat,5))out.add(new String[]{"Субота після Різдва","Saturday after Nativity","1Tim 6:11-16","Mt 12:15-21"});
            // Typikon, 26 December, second rubric: when Nativity itself is Sunday,
            // the righteous kinsmen's commemoration is served on Monday 26 December.
            // Otherwise it is served on the following Sunday (26–31 December).
            if(j==nativityKinsmenDay(nat)){
                boolean transferred=Math.floorMod(nat,7)==6;
                out.add(new String[]{
                    transferred?"Праведні Йосиф Обручник, Давид цар і Яків, брат Господній (перенесено)":"Неділя після Різдва · праведні Йосиф, Давид і Яків",
                    transferred?"Righteous Joseph, David and James (transferred)":"Sunday after Nativity · righteous Joseph, David and James",
                    "Gal 1:11-19","Mt 2:13-23"});
            }
            if(j==before(theo,5))out.add(new String[]{"Субота перед Богоявленням","Saturday before Theophany","1Tim 3:14-4:5","Mt 3:1-11"});
            if(j==before(theo,6))out.add(new String[]{"Неділя перед Богоявленням","Sunday before Theophany","2Tim 4:5-8","Mk 1:1-8"});
            if(j==after(theo,5))out.add(new String[]{"Субота після Богоявлення","Saturday after Theophany","Eph 6:10-17","Mt 4:1-11"});
            if(j==after(theo,6))out.add(new String[]{"Неділя після Богоявлення","Sunday after Theophany","Eph 4:7-13","Mt 4:12-17"});
        }
        return out;
    }
    /** Holy Friday Royal Hours: prophecy, Apostle, Gospel for each Hour.
     * The UOC-KP Triodion text includes Jer 12:6-8 in the Ninth Hour.
     * See audit/personal-triodion-2026-12-17.json for the shorter heading. */
    static String[][] holyFridayHours(){
        return new String[][]{
            {"Zech 11:10-13","Gal 6:14-18","Mt 27:1-56"},
            {"Isa 50:4-11","Rom 5:6-11","Mk 15:16-41"},
            {"Isa 52:13-54:1","Heb 2:11-18","Lk 23:32-49"},
            {"Jer 11:18-23; 12:1-11,14-15","Heb 10:19-31","Jn 18:28-19:37"}
        };
    }
    static String[] passionGospels(){
        return new String[]{"Jn 13:31-18:1","Jn 18:1-28","Mt 26:57-75","Jn 18:28-19:16",
            "Mt 27:3-32","Mk 15:16-32","Mt 27:33-54","Lk 23:32-49","Jn 19:25-37",
            "Mk 15:43-47","Jn 19:38-42","Mt 27:62-66"};
    }
    static String seasonalService(String name,boolean en){
        if(en)return name;
        switch(name){
            case "First Hour": return "Перший час";
            case "Sixth Hour": return "Шостий час";
            case "Matins": return "Утреня";
            case "Vespers": return "Вечірня";
            default: throw new IllegalArgumentException("Unknown seasonal service: "+name);
        }
    }
    static String localize(String s,boolean en){
        if(!en)s=s.replace("(LXX), Song of the Three Holy Children","(Септуагінта), Пісня трьох отроків");
        String[][] names={{"1Cor","1 Кор."},{"2Cor","2 Кор."},{"1Thess","1 Сол."},{"2Thess","2 Сол."},{"1Tim","1 Тим."},{"2Tim","2 Тим."},{"1Pet","1 Пет."},{"2Pet","2 Пет."},{"1Jn","1 Ін."},{"2Jn","2 Ін."},{"3Jn","3 Ін."},{"Wis","Прем."},{"Deut","Втор."},{"Mal","Мал."},{"Lev","Лев."},{"1Sam","1 Цар."},{"2Sam","2 Цар."},{"1Chr","1 Пар."},{"2Chr","2 Пар."},{"Sir","Сир."},{"Ruth","Руф."},{"Ps","Пс."},{"Hos","Ос."},{"Amos","Ам."},{"Obad","Авд."},{"Nah","Наум."},{"Hab","Авв."},{"Hag","Аг."},{"Song","Пісн."},{"Prov","Притч."},{"Joel","Іоїл."},{"Zech","Зах."},{"Ezek","Єз."},{"Job","Іов."},{"Jonah","Іона."},{"Zeph","Соф."},{"Jer","Єр."},{"Gen","Бут."},{"Ex","Вих."},{"Num","Чис."},{"Josh","Нав."},{"Judg","Суд."},{"1Kgs","3 Цар."},{"2Kgs","4 Цар."},{"Isa","Іс."},{"Mic","Мих."},{"Bar","Вар."},{"Dan","Дан."},{"Acts","Діян."},{"Rom","Рим."},{"Heb","Євр."},{"Gal","Гал."},{"Eph","Еф."},{"Phil","Флп."},{"Col","Кол."},{"Tit","Тит."},{"Phlm","Флм."},{"Jas","Як."},{"Jude","Іуд."},{"Mt","Мф."},{"Mk","Мк."},{"Lk","Лк."},{"Jn","Ін."}};
        for(String[] pair:names){
            String eng=pair[0].replaceAll("^([123])","$1 ");
            s=s.replace(pair[0]+" ",(en?eng:pair[1])+" ");
        }
        return s.replace('-', '–');
    }
}
