package com.shlemko.upckpcalendar;
import java.util.HashSet;
import java.util.Set;
public final class FixedLectionaryFormulaTest {
    private static int checks=0;
    private static void check(boolean v){checks++;if(!v)throw new AssertionError("Fixed lectionary check "+checks);}
    public static void main(String[] args){
        Set<Integer> keys=new HashSet<>();
        for(FixedLectionary.Entry e:FixedLectionary.ENTRIES){
            check(e.key>=101&&e.key<=1231);
            check(!e.uk.isEmpty()&&!e.en.isEmpty()&&!e.apostle.isEmpty()&&!e.gospel.isEmpty());
            keys.add(e.key);
        }
        check(keys.size()==110);
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            int day=s.jdn(2019,7,10);
            java.util.List<FixedLectionary.Entry> services=FixedLectionary.readings(day,s);
            check(services.stream().anyMatch(e->e.key==710&&e.matins.equals("Mt 11:27-30")&&FixedLectionary.conditional(e,day,s)));
            check(services.stream().anyMatch(e->e.key==710&&e.matins.equals("Mt 27:27-32")&&FixedLectionary.conditional(e,day,s)));
        }
        // Independently transcribed UOC-KP 2018/2019 fixed-calendar anchors.
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                for(String[] anchor:new String[][]{
                    {"710","Gal 5:22-6:2","Lk 6:17-23"},
                    {"710","1Cor 1:18-24","Mk 15:16-32"},
                    {"711","2Cor 6:1-10","Lk 7:36-50"},
                    {"802","Acts 6:8-7:5,47-60","Mt 21:33-42"},
                    {"825","Tit 1:1-4,2:15-3:3,12-13,15","Mt 5:14-19"},
                    {"1003","Acts 17:16-34","Mt 13:44-54"},
                    {"1115","Heb 13:7-16","Lk 6:17-23"},
                    {"1228","Rom 8:3-9","Lk 10:19-21"},
                    {"1227","Acts 6:8-15,7:1-5,47-60","Mt 21:33-42"},
                    {"501","Heb 13:7-16","Lk 6:17-23"},
                    {"626","Phil 2:5-11","Lk 10:38-42,11:27-28"},
                    {"702","Heb 9:1-7","Lk 10:38-42,11:27-28"},
                    {"723","Phil 2:5-11","Lk 10:38-42,11:27-28"},
                    {"728","Phil 2:5-11","Lk 10:38-42,11:27-28"},
                    {"814","Gal 5:22-6:2","Lk 6:17-23"},
                    {"826","Phil 2:5-11","Lk 10:38-42,11:27-28"},
                    {"828","Gal 5:22-6:2","Lk 6:17-23"},
                    {"831","Heb 9:1-7","Lk 10:38-42,11:27-28"},
                    {"902","Gal 5:22-6:2","Lk 6:17-23"},
                    {"905","Heb 6:13-20","Mt 23:29-39"},
                    {"924","Gal 5:22-6:2","Lk 6:17-23"},
                    {"1005","Heb 13:17-21","Mt 5:14-19"},
                    {"1022","Phil 2:5-11","Lk 10:38-42,11:27-28"},
                    {"1104","Heb 7:26-8:2","Jn 10:9-16"},
                    {"104","Rom 8:2-13","Lk 10:1-15"},
                    {"205","Heb 7:25-8:2","Jn 10:9-16"},
                    {"521","Phil 2:5-11","Lk 10:38-42,11:27-28"},
                    {"521","Acts 26:1-5,12-20","Jn 10:1-9"},
                    {"803","Gal 5:22-6:2","Lk 6:17-23"}
                }){
                    int key=Integer.parseInt(anchor[0]),day=s.jdn(y,key/100,key%100);
                    if(!CalendarMath.supported(day))continue;
                    check(FixedLectionary.readings(day,s).stream().anyMatch(e->e.key==key&&e.apostle.equals(anchor[1])&&e.gospel.equals(anchor[2])));
                }
            }
        }
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                for(FixedLectionary.Entry e:FixedLectionary.ENTRIES){
                    int[] days=FixedLectionary.serviceDates(e,y,s);
                    check(days.length>0);
                    for(int j:days){
                        check(FixedLectionary.readings(j,s).contains(e));
                        check(Math.abs(j-s.jdn(y,e.key/100,e.key%100))<=7);
                    }
                }
                for(int eve:new int[]{s.jdn(y,12,24),s.jdn(y,1,5)}){
                    int h=FixedLectionary.royalHoursDay(eve);
                    check(h<=eve&&h>=eve-2);
                    check(Math.floorMod(h,7)<5);
                }
            }
        }
        check(FixedLectionary.evesVespers(true).length==8);
        check(FixedLectionary.evesVespers(false).length==13);
        check(FixedLectionary.royalHours(true).length==4);
        check(FixedLectionary.royalHours(false).length==4);
        // Ukrainian index of paremias: each Royal Hour has a prophecy, Apostle and Gospel.
        String[][] expectedProphecies={{"Mic 5:2-4","Bar 3:36-4:4","Isa 7:10-16,8:1-4,8-10","Isa 9:6-7"},
            {"Isa 35:1-10","Isa 1:16-20","Isa 12:3-6","Isa 49:8-15"}};
        for(int feast=0;feast<2;feast++){
            String[][] hours=FixedLectionary.royalHours(feast==0);
            for(int hour=0;hour<4;hour++){
                check(hours[hour].length==3);
                check(hours[hour][0].equals(expectedProphecies[feast][hour]));
                for(String reference:hours[hour]){
                    check(LectionaryCycle.localize(reference,false).matches(".*[\\p{IsCyrillic}].*"));
                    check(!LectionaryCycle.localize(reference,true).matches(".*[\\p{IsCyrillic}].*"));
                }
            }
        }
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN})
            for(int year=1;year<=9999;year++)for(int eve:new int[]{s.jdn(year,1,5),s.jdn(year,12,24)}){
                int weekday=Math.floorMod(eve,7),hours=FixedLectionary.royalHoursDay(eve);
                check(hours==eve-(weekday==5?1:weekday==6?2:0));
                check(Math.floorMod(hours,7)==(weekday>=5?4:weekday));
            }
        check(LectionaryCycle.localize("2Kgs 2:6-14",false).equals("4 Цар. 2:6–14"));
        // Standard Menaion vigil rank, independent of the final combined service.
        for(int k:new int[]{117,120,130,423,508,511,715,926,1113,1205,1206})
            check(ServiceRank.fixedRank(k)==ServiceRank.Rank.VIGIL);
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int meet=s.jdn(y,2,2);
                if(!CalendarMath.supported(meet))continue;
                int delta=MeetingCycle.feastDelta(meet,s);
                if(delta==-57){
                    check(LectionaryCycle.meetingOnlyLiturgy(meet,s));
                    check(LectionaryCycle.replacesOrdinaryLiturgy(meet,s));
                }
                if(delta==-48){
                    check(ServiceRank.serviceRank(meet,s)!=ServiceRank.Rank.GREAT);
                    check(ServiceRank.serviceRank(meet-1,s)==ServiceRank.Rank.GREAT);
                }
                for(FixedLectionary.Entry e:FixedLectionary.ENTRIES){
                    if(e.key!=130&&e.key!=224&&e.key!=309&&e.key!=423&&e.key!=508&&e.key!=525)continue;
                    for(int day:FixedLectionary.serviceDates(e,y,s)){
                        if(!CalendarMath.supported(day))continue;
                        int tri=LectionaryCycle.triodionDelta(day,s),paschal=LectionaryCycle.elapsed(day,s);
                        boolean expected=e.key==130&&(tri==-70||tri==-63||tri==-56)
                            ||e.key==224&&(tri==-56||tri==-49)
                            ||e.key==525&&paschal==42
                            ||(e.key==224||e.key==309)&&(tri==-42||tri==-35||tri==-28||e.key==309&&(tri==-21||tri==-14))
                            ||e.key==423&&(paschal==7||paschal==14||paschal==21||paschal==28)
                            ||e.key==508&&(paschal==14||paschal==21||paschal==28||paschal==35||paschal==39||paschal==42);
                        check(LectionaryCycle.omitSaintMatins(e,day,s)==expected);
                    }
                }
            }
        }
        check(ServiceRank.fixedRank(106)==ServiceRank.Rank.GREAT);
        check(ServiceRank.fixedRank(224)==ServiceRank.Rank.POLYELEOS);
        check(ServiceRank.fixedRank(923)==ServiceRank.Rank.DOXOLOGY);
        check(ServiceRank.fixedRank(905)==ServiceRank.Rank.SIX);
        check(ServiceRank.fixedRank(720)==null);
        check(ServiceRank.fixedRank(303)==null);
        check(ServiceRank.Rank.VIGIL.vigil);
        check(!ServiceRank.Rank.POLYELEOS.vigil);
        check(!ServiceRank.Rank.DOXOLOGY.polyeleos);
        check(ServiceRank.Rank.DOXOLOGY.doxology);
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y);
                check(FixedLectionary.supplementary(p+63,s).stream().anyMatch(e->e.apostle.equals("Heb 11:33-12:2")));
                int dem=LectionaryCycle.before(s.jdn(y,10,26),5);
                check(FixedLectionary.supplementary(dem,s).stream().anyMatch(e->e.gospel.equals("Jn 5:24-30")));
                check(FixedLectionary.lesserWaterBlessing(p+24,s));
                check(FixedLectionary.lesserWaterBlessing(s.jdn(y,8,1),s));
            }
        }
        // December 26, second rubric of the Slavonic Typikon.
        // Enumerate every year, both Orthodox fixed calendars, all seven weekdays.
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            Set<Integer> weekdays=new HashSet<>();
            for(int y=1;y<=9999;y++){
                int nat=s.jdn(y,12,25);
                int weekday=Math.floorMod(nat,7);
                weekdays.add(weekday);
                int fathers=nat-1-Math.floorMod(nat-1-6,7);
                for(int sunday:new int[]{fathers-7,fathers}){
                    check(LectionaryCycle.replacesOrdinaryLiturgy(sunday,s));
                    check(LectionaryCycle.festalWeekends(sunday,s).stream().anyMatch(e->
                        e[3].equals(sunday==fathers?"Mt 1:1-25":"Lk 14:16-24")));
                }
                int saturday=nat-1-Math.floorMod(nat-1-5,7);
                if(saturday==nat-1)saturday-=7;
                for(int j=nat-8;j<nat;j++){
                    long pre=LectionaryCycle.festalWeekends(j,s).stream()
                        .filter(e->e[2].equals("Gal 3:8-12")&&e[3].equals("Lk 13:18-29")).count();
                    long eve=LectionaryCycle.festalWeekends(j,s).stream()
                        .filter(e->e[2].equals("Gal 3:15-22")&&e[3].equals("Mt 13:31-36")).count();
                    check(pre==(j==saturday?1:0));
                    check(eve==(weekday==6&&j==nat-1?1:0));
                }
                int day=LectionaryCycle.nativityKinsmenDay(nat);
                check(day>nat&&day<=nat+6);
                check(weekday==6?day==nat+1:Math.floorMod(day,7)==6);
                for(int j=nat;j<=nat+7;j++){
                    long found=LectionaryCycle.festalWeekends(j,s).stream()
                        .filter(e->e[2].equals("Gal 1:11-19")&&e[3].equals("Mt 2:13-23")).count();
                    check(found==(j==day?1:0));
                }
            }
            check(weekdays.size()==7);
        }
        check(LectionaryCycle.nativityKinsmenDay(CalendarStyle.JULIAN.jdn(2023,12,25))
            ==CalendarMath.gregorianToJdn(2024,1,8));
        check(LectionaryCycle.nativityKinsmenDay(CalendarStyle.REVISED_JULIAN.jdn(2022,12,25))
            ==CalendarMath.gregorianToJdn(2022,12,26));
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int eve=s.jdn(y,1,5);
                check(FixedLectionary.theophanyEveApostle(eve).equals(
                    Math.floorMod(eve,7)>=5?"1Cor 10:1-4":"1Cor 9:19-27"));
            }
        }
        check(FixedLectionary.theophanyEveApostle(CalendarMath.gregorianToJdn(2025,1,5)).equals("1Cor 10:1-4"));
        check(FixedLectionary.theophanyEveApostle(CalendarMath.gregorianToJdn(2024,1,5)).equals("1Cor 9:19-27"));
        // Four fixed dominical feasts; every weekday across the supported range.
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                for(int key:new int[]{106,806,914,1225}){
                    int j=s.jdn(y,key/100,key%100);
                    check(LectionaryCycle.fixedLordFeast(j,s));
                    check(LectionaryCycle.replacesOrdinaryLiturgy(j,s));
                    check(FixedLectionary.readings(j,s).stream().anyMatch(e->e.key==key));
                    int w=Math.floorMod(j,7);
                    check(LectionaryCycle.basilLiturgyOnFixedLordFeast(j,s)==
                        ((key==106||key==1225)&&(w==0||w==6)));
                }
                for(int eve:new int[]{s.jdn(y,1,5),s.jdn(y,12,24)}){
                    int h=FixedLectionary.royalHoursDay(eve);
                    check(LectionaryCycle.noLiturgyRoyalHours(h,s)==(h!=eve));
                    if(h!=eve)check(LectionaryCycle.replacesOrdinaryLiturgy(h,s));
                }
                for(int key:new int[]{101,624,629,815,829,908,1001,1121}){
                    int j=s.jdn(y,key/100,key%100);
                    // A Sunday fixed feast normally combines with the ordinary pair,
                    // but the pre-Luke Cross weekend can independently replace it.
                    // Derive the expectation from dates rather than calling the method under test.
                    int cross=s.jdn(y,9,14),beforeCross=LectionaryCycle.before(cross,6);
                    int afterCross=LectionaryCycle.after(cross,6);
                    int start=afterCross+1,p=SundayCycle.previousPascha(j,s);
                    boolean crossWeekend=key==908&&j==beforeCross&&start>p+169;
                    boolean expected=Math.floorMod(j,7)!=6||crossWeekend;
                    if(LectionaryCycle.replacesOrdinaryLiturgy(j,s)!=expected)
                        throw new AssertionError("Fixed feast ordinary readings: "+s+" "+y+" key="+key+" expected="+expected);
                    check(LectionaryCycle.replacesOrdinaryLiturgy(j,s)==expected);
                }
            }
        }
        check(ServiceRank.fixedRank(101)==ServiceRank.Rank.GREAT);
        check(ServiceRank.fixedRank(1001)==ServiceRank.Rank.GREAT);
        int theophany=CalendarStyle.JULIAN.jdn(2026,1,6);
        check(LectionaryCycle.replacesOrdinaryLiturgy(theophany,CalendarStyle.JULIAN));
        check(FixedLectionary.readings(theophany,CalendarStyle.JULIAN).stream()
            .anyMatch(e->e.apostle.equals("Tit 2:11-14,3:4-7")&&e.gospel.equals("Mt 3:13-17")));
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y);
                for(int d:new int[]{-53,-51}){
                    int j=p+d;
                    boolean meeting=j==s.jdn(y,2,2);
                    check(LectionaryCycle.seasonalLiturgy(j,s)==(meeting
                        ?LectionaryCycle.SeasonalLiturgy.CHRYSOSTOM:LectionaryCycle.SeasonalLiturgy.NO_LITURGY));
                    if(meeting)check(FixedLectionary.readings(j,s).stream().anyMatch(e->e.key==202));
                }
                check(LectionaryCycle.seasonalLiturgy(p-42,s)==LectionaryCycle.SeasonalLiturgy.BASIL);
                check(LectionaryCycle.seasonalLiturgy(p-43,s)==LectionaryCycle.SeasonalLiturgy.CHRYSOSTOM);
                for(int d=-6;d<=-4;d++)check(LectionaryCycle.seasonalLiturgy(p+d,s)==LectionaryCycle.SeasonalLiturgy.PRESANCTIFIED);
                check(LectionaryCycle.seasonalLiturgy(p-3,s)==LectionaryCycle.SeasonalLiturgy.BASIL);
                check(LectionaryCycle.seasonalLiturgy(p-2,s)==LectionaryCycle.SeasonalLiturgy.NO_LITURGY);
                check(LectionaryCycle.seasonalLiturgy(p-1,s)==LectionaryCycle.SeasonalLiturgy.BASIL);
                check(LectionaryCycle.seasonalLiturgy(p,s)==LectionaryCycle.SeasonalLiturgy.CHRYSOSTOM);
            }
        }
        System.out.println("Fixed lectionary: "+checks+" checks passed");
    }
}
