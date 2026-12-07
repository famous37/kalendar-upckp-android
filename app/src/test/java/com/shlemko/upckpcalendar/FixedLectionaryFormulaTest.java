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
        check(keys.size()==64);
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
        check(LectionaryCycle.localize("2Kgs 2:6-14",false).equals("4 Цар. 2:6–14"));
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
        System.out.println("Fixed lectionary: "+checks+" checks passed");
    }
}
