package com.shlemko.upckpcalendar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Independent civil/calendar oracle; not an oracle of ecclesial rubrics. */
public final class CivilDateWindowAudit {
    private static final int FIRST=1900,LAST=2200;
    private static final int[] LENGTHS={31,28,31,30,31,30,31,31,30,31,30,31};
    private static final int EPOCH_1970_NOON=2440588,JULIAN_YEAR_ONE=1721424;
    private static final CalendarStyle[] STYLES=CalendarStyle.values();

    private static int jdn(LocalDate reference){
        return Math.toIntExact(reference.toEpochDay()+EPOCH_1970_NOON);
    }
    // Count from the independent Julian epoch documented in §15.4 of the
    // Explanatory Supplement, rather than the March-epoch code in the app.
    private static int julianReference(int y,int m,int d){
        int since=y-1;
        int j=JULIAN_YEAR_ONE+365*since+since/4+d-1;
        for(int i=1;i<m;i++)j+=LENGTHS[i-1]+(i==2&&y%4==0?1:0);
        return j;
    }
    private static boolean leap(CalendarStyle style,int y){
        if(y%4!=0)return false;
        if(style==CalendarStyle.JULIAN||y%100!=0)return true;
        return style==CalendarStyle.GREGORIAN?y%400==0:y%900==200||y%900==600;
    }
    // Sequential independent date counters, not an inversion or round trip
    // of the production converter. Revised Julian matches Gregorian at the
    // chosen modern epoch; the independently applied leap rule then advances it.
    private static final class Cursor {
        final CalendarStyle style;
        int year,month,day;
        Cursor(CalendarStyle s,int y,int m,int d) {
            style=s;year=y;month=m;day=d;
        }
        void step(){
            int limit=LENGTHS[month-1]+(month==2&&leap(style,year)?1:0);
            if(++day>limit){day=1;if(++month>12){month=1;year++;}}
        }
        int key(){return month*100+day;}
        boolean matches(int[] a){return a[0]==year&&a[1]==month&&a[2]==day;}
    }

    /** Explanatory Supplement, §15.11.5, algorithm 9. */
    private static int eastern(int year){
        int springDay=22+Math.floorMod(225-11*(year%19),30);
        int t=springDay+Math.floorMod(56+6*year-year/4-springDay,7);
        return julianReference(year,3+t/32,1+(t-1)%31);
    }
    /** Explanatory Supplement, §15.11.5, algorithm 10. */
    private static int western(int year){
        int century=year/100;
        int solar=century-century/4;
        int golden=year%19;
        int correction=Math.floorMod(15+19*golden+solar-(century-(century-17)/25)/3,30);
        int epact=correction-(golden+11*correction)/319;
        int t=22+epact+Math.floorMod(140004-year-year/4+solar-epact,7);
        return jdn(LocalDate.of(year,3+t/32,1+(t-1)%31));
    }
    private static void require(boolean ok,String where,int n){
        if(!ok)throw new AssertionError(where+" at "+n);
    }
    /** UOC-KP 2018 printed table, folio 144. Civil dates, not app-generated fixtures. */
    private static void checkKyivPatriarchateTable(){
        int[] offsets={-70,-56,-49,-7,0,24,39,49};
        int[] apostles={34,14,30,38,18,33,14,22,37,17};
        int[] annunciation={-5,-25,-9,-1,-21,-6,-25,-17,-2,-22};
        int[][] printed={
            {201,215,222,405,412,506,521,531}, // 2026
            {221,307,314,425,502,526,610,620},
            {206,220,327,409,416,510,525,604}, // March 27 is a printed typo in the Cheesefare column.
            {128,211,218,401,408,502,517,527},
            {217,303,310,421,428,522,606,616},
            {202,216,223,406,413,507,522,601},
            {222,307,314,425,502,526,610,620},
            {213,227,306,417,424,518,602,612},
            {129,212,219,402,409,503,518,528},
            {218,304,311,422,429,523,607,617}
        };
        int anchors=0;
        for(int i=0;i<printed.length;i++){
            int y=2026+i,p=CalendarStyle.JULIAN.pascha(y);
            for(int column=0;column<offsets.length;column++){
                int md=printed[i][column];
                LocalDate printedDate=LocalDate.of(y,md/100,md%100);
                if(y==2028&&column==2){
                    require(printedDate.getDayOfWeek()==DayOfWeek.MONDAY,"documented printed typo, not a Sunday",y);
                    require(jdn(LocalDate.of(2028,2,27))==p-49,"verified actual Cheesefare Sunday",y);
                    continue;
                }
                require(jdn(printedDate)==p+offsets[column],"Kyiv Patriarchate printed movable date column "+column,y);
                anchors++;
            }
            require(julianReference(y,6,28)-(p+57)+1==apostles[i],"Kyiv Patriarchate printed Apostles Fast duration",y);
            require(julianReference(y,3,25)-p==annunciation[i],"Kyiv Patriarchate printed Annunciation collision",y);
        }
        System.out.printf("Kyiv Patriarchate printed 2018 Paschal table (folio 144): %d date anchors, 10 fast durations, 10 Annunciation categories; one documented misprint, 27 March 2028 -> 27 February.%n",anchors);
    }

    public static void main(String[] args){
        require(julianReference(1899,12,20)==jdn(LocalDate.of(FIRST,1,1)),"independent epoch",FIRST);
        Cursor[] cursors={new Cursor(CalendarStyle.JULIAN,1899,12,20),
                          new Cursor(CalendarStyle.REVISED_JULIAN,FIRST,1,1),
                          new Cursor(CalendarStyle.GREGORIAN,FIRST,1,1)};
        long civil=0,styleDates=0,grids=0,fixedSets=0,paschas=0;
        int holyEarly=0,holyLate=0,bright=0;
        for(int y=FIRST;y<=LAST;y++){
            LocalDate first=LocalDate.of(y,1,1),end=first.plusYears(1);
            Map<Integer,Map<Integer,ArrayList<Integer>>> fixed=new HashMap<>();
            int east=eastern(y),west=western(y);
            require(LocalDate.ofEpochDay(east-EPOCH_1970_NOON).getDayOfWeek()==DayOfWeek.SUNDAY,"eastern reference Sunday",y);
            require(LocalDate.ofEpochDay(west-EPOCH_1970_NOON).getDayOfWeek()==DayOfWeek.SUNDAY,"western reference Sunday",y);
            for(CalendarStyle style:STYLES){
                int want=style==CalendarStyle.GREGORIAN?west:east;
                require(style.pascha(y)==want,"independent Paschalion "+style,y);
                fixed.put(style.ordinal(),new HashMap<>());
                paschas++;
            }
            for(int m=1;m<=12;m++){
                LocalDate month=LocalDate.of(y,m,1);
                int offset=month.getDayOfWeek().getValue()-1;
                require(MonthGrid.firstMondayOffset(y,m)==offset,"weekday offset",jdn(month));
                require(MonthGrid.daysInMonth(y,m)==month.lengthOfMonth(),"days in civil month",jdn(month));
                int[] cells=MonthGrid.days(y,m);
                require(cells.length==42,"month grid size",jdn(month));
                for(int n=0;n<42;n++){
                    int want=n>=offset&&n<offset+month.lengthOfMonth()?n-offset+1:0;
                    require(cells[n]==want,"month date in actual cell "+n,jdn(month));
                }
                grids++;
            }
            for(LocalDate date=first;date.isBefore(end);date=date.plusDays(1)){
                int j=jdn(date);
                require(CalendarMath.supported(j),"supported civil window",j);
                require(CalendarMath.gregorianToJdn(y,date.getMonthValue(),date.getDayOfMonth())==j,"civil count",j);
                require(Math.floorMod(j,7)+1==date.getDayOfWeek().getValue(),"independent weekday",j);
                civil++;
                for(CalendarStyle style:STYLES){
                    Cursor t=cursors[style.ordinal()];
                    require(t.matches(style.date(j)),"independent calendar date "+style,j);
                    require(style.jdn(t.year,t.month,t.day)==j,"return from independently obtained date "+style,j);
                    require(style.daysInMonth(t.year,t.month)==LENGTHS[t.month-1]+(t.month==2&&leap(style,t.year)?1:0),"civil/church month length "+style,j);
                    fixed.get(style.ordinal()).computeIfAbsent(t.key(),k->new ArrayList<>()).add(j);
                    t.step();
                    styleDates++;
                }
            }
            for(CalendarStyle style:STYLES){
                Map<Integer,ArrayList<Integer>> found=fixed.get(style.ordinal());
                for(int m=1;m<=12;m++)for(int d=1;d<=LENGTHS[m-1]+(m==2?1:0);d++){
                    ArrayList<Integer> entries=found.get(m*100+d);
                    int[] want=entries==null?new int[0]:entries.stream().mapToInt(Integer::intValue).toArray();
                    require(Arrays.equals(CalendarMath.fixedDatesInCivilYear(style,y,m,d),want),
                        "independently enumerated civil-year occurrences "+style+" "+m+"/"+d,y);
                    fixedSets++;
                }
            }
            // Route the rubric only for the exact Annunciation in every style;
            // this asserts date/precedence routing, not the service text.
            if((y>=2026&&y<=2035)||y==2100)for(CalendarStyle style:STYLES){
                int feast=style==CalendarStyle.JULIAN?julianReference(y,3,25):jdn(LocalDate.of(y,3,25));
                int delta=feast-(style==CalendarStyle.GREGORIAN?west:east);
                boolean eastern=style!=CalendarStyle.GREGORIAN;
                if(eastern)require(AnnunciationCycle.feastDelta(feast,style)==delta,"Annunciation distance",feast);
                for(int offset=-1;offset<=1;offset++){
                    boolean isFeast=eastern&&offset==0;
                    boolean early=isFeast&&delta>=-6&&delta<=-4;
                    boolean late=isFeast&&delta>=-3&&delta<=0;
                    boolean brightDay=isFeast&&delta>=1&&delta<=3;
                    require((AnnunciationHolyWeek.of(feast+offset,style)!=null)==early,"Holy Mon/Tues/Wed rubric matches exact date",feast+offset);
                    require((AnnunciationPaschal.of(feast+offset,style)!=null)==late,"Holy Thu/Fri/Sat/Pascha rubric matches exact date",feast+offset);
                    require(AnnunciationCycle.bright(feast+offset,style)==brightDay,"Bright-week rubric matches exact date",feast+offset);
                    if(early)holyEarly++;if(late)holyLate++;if(brightDay)bright++;
                }
                System.out.printf("Annunciation %d %-14s %s Easter offset %+d%n",y,style,
                    LocalDate.ofEpochDay(feast-EPOCH_1970_NOON),delta);
            }
        }
        int julian29=jdn(LocalDate.of(2100,3,14));
        require(julianReference(2100,2,29)==julian29,"Julian leap day survives civil century",julian29);
        require(!CalendarStyle.REVISED_JULIAN.leap(2100)&&!CalendarStyle.GREGORIAN.leap(2100),"no Revised/Gregorian Feb 29 in 2100",2100);
        require(jdn(LocalDate.of(2028,1,1))-jdn(LocalDate.of(2027,12,31))==1,"civil year boundary",2028);
        checkKyivPatriarchateTable();
        System.out.printf("Independent %d–%d: %d civil days; %d church-style date conversions; %d grids / %d cells; %d fixed-date occurrence sets; %d independently dated Paschas. Annunciation routes early=%d late=%d bright=%d.%n",
            FIRST,LAST,civil,styleDates,grids,grids*42,fixedSets,paschas,holyEarly,holyLate,bright);
    }
}
