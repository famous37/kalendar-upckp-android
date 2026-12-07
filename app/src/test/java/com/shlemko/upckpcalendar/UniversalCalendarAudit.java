package com.shlemko.upckpcalendar;
import java.time.LocalDate;
import java.util.Calendar;
import java.util.Arrays;

public final class UniversalCalendarAudit {
    private static long checks,days,emptyFixed,doubleFixed;
    private static void check(boolean ok,String what,int j){
        checks++;if(!ok)throw new AssertionError(what+" @ JDN "+j);
    }
    public static void main(String[] args){
        int min=CalendarMath.gregorianToJdn(1,1,1),end=CalendarMath.gregorianToJdn(10000,1,1);
        for(int j=min;j<end;j++){
            days++;
            LocalDate civil=LocalDate.ofEpochDay((long)j-2440588);
            int[] g=CalendarMath.fromJulianDayGregorian(j);
            check(g[0]==civil.getYear()&&g[1]==civil.getMonthValue()&&g[2]==civil.getDayOfMonth(),"Gregorian independent reference",j);
            check(Math.floorMod(j,7)==civil.getDayOfWeek().getValue()-1,"weekday",j);
            for(CalendarStyle s:CalendarStyle.values()){
                int[] d=s.date(j);
                check(s.jdn(d[0],d[1],d[2])==j,"round trip "+s,j);
                check(d[2]>=1&&d[2]<=s.daysInMonth(d[0],d[1]),"valid day "+s,j);
                int p=SundayCycle.previousPascha(j,s),n=SundayCycle.nextPascha(j,s);
                check(p<=j&&n>j&&n-p>=350&&n-p<=385,"Paschal cycle "+s,j);
                int tone=SundayCycle.tone(j,s),matins=SundayCycle.matins(j,s);
                check(tone>=0&&tone<=8&&matins>=0&&matins<=11,"Sunday indices "+s,j);
                if(Math.floorMod(j,7)!=6)check(tone==0&&matins==0,"weekday not Sunday "+s,j);
                int tri=LectionaryCycle.triodionDelta(j,s);
                check(tri==0||tri==-77||(tri>=-70&&tri<=-1),"Triodion index "+s,j);
                LiturgicalCalendar.FastContext fast=new LiturgicalCalendar.FastContext(j,s);
                check(fast.multi()==TypikonRules.multiFast(j,s),"Shared fasting period "+s,j);
                // Independently verify intervals using civil Pascha and church date.
                int pascha=s.pascha(g[0]),key=d[1]*100+d[2];
                check(fast.lent==(j>=pascha-48&&j<pascha),"Lent interval "+s,j);
                check(fast.apostles==(j>=pascha+57&&j<=s.jdn(d[0],6,28)),"Apostles interval "+s,j);
                check(fast.dormition==(key>=801&&key<=814),"Dormition interval "+s,j);
                check(fast.nativity==(key>=1115&&key<=1224),"Nativity interval "+s,j);
                TypikonRules.FastDegree degree=TypikonRules.fastingDegree(j,s);
                if(fast.conflict())check(degree==TypikonRules.FastDegree.SPECIAL,"Fasting collision "+s,j);
                else if(fast.free||key==106)check(degree==TypikonRules.FastDegree.FREE,"Fast-free dispensation "+s,j);
                else if(fast.cheese)check(degree==TypikonRules.FastDegree.CHEESE,"Cheesefare "+s,j);
                // Check consistent Paschal distances, not theological correctness of the selected pericope.
                check(LectionaryCycle.elapsed(j,s)==j-p,"elapsed Pascha "+s,j);
            }
        }
        for(int y=1;y<=9999;y++){
            int first=CalendarMath.gregorianToJdn(y,1,1),last=CalendarMath.gregorianToJdn(y+1,1,1)-1;
            for(CalendarStyle s:CalendarStyle.values()){
                int pascha=s.pascha(y);
                check(Math.floorMod(pascha,7)==6,"Pascha Sunday "+s,pascha);
                if(s!=CalendarStyle.GREGORIAN){
                    int[] old=CalendarMath.gregorianToJulian(CalendarMath.fromJulianDayGregorian(pascha)[0],CalendarMath.fromJulianDayGregorian(pascha)[1],CalendarMath.fromJulianDayGregorian(pascha)[2]);
                    check(old[0]==y&&((old[1]==3&&old[2]>=22)||(old[1]==4&&old[2]<=25)),"Julian Pascha range",pascha);
                }
                for(int[] md:new int[][]{{12,25},{1,6},{2,2},{2,29},{9,14},{12,6}}){
                    int[] actual=CalendarMath.fixedDatesInCivilYear(s,y,md[0],md[1]);
                    int count=0;
                    // Independent search near the two ends' church years; check set membership.
                    for(int k=y-2;k<=y+2;k++){
                        if(k<1||k>9999||md[1]>s.daysInMonth(k,md[0]))continue;
                        int j=s.jdn(k,md[0],md[1]);
                        if(j<first||j>last)continue;
                        count++;check(Arrays.binarySearch(actual,j)>=0,"fixed occurrence "+s,j);
                    }
                    check(count==actual.length,"fixed count "+s,first);
                    if(actual.length==0)emptyFixed++;
                    if(actual.length>1)doubleFixed++;
                }
                for(int m=1;m<=12;m++){
                    int[] cells=MonthGrid.days(y,m);int d=0;
                    for(int cell:cells)if(cell>0){d++;check(cell==d,"month cell",first);}
                    check(d==MonthGrid.daysInMonth(y,m),"month length",first);
                }
            }
        }
        for(int[] d:new int[][]{{1,1,1},{1500,2,28},{1582,10,10},{1600,2,29},{2100,3,1},{9999,12,31}}){
            Calendar c=CalendarMath.civilCalendar(d[0],d[1],d[2]);
            check(c.get(Calendar.YEAR)==d[0]&&c.get(Calendar.MONTH)==d[1]-1&&c.get(Calendar.DAY_OF_MONTH)==d[2],"proleptic Java bridge",CalendarMath.gregorianToJdn(d[0],d[1],d[2]));
        }
        java.util.TimeZone originalZone=java.util.TimeZone.getDefault();
        try {
            for(String zone:new String[]{"Pacific/Apia","Pacific/Kiritimati","America/New_York","UTC"}){
                java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(zone));
                Calendar skipped=CalendarMath.civilCalendar(2011,12,30);
                check(skipped.get(Calendar.YEAR)==2011&&skipped.get(Calendar.MONTH)==11&&skipped.get(Calendar.DAY_OF_MONTH)==30,"Civil date independent of timezone "+zone,0);
            }
        } finally {java.util.TimeZone.setDefault(originalZone);}
        // Every displayed movable observance belongs to its explicitly calculated civil Paschal year.
        for(int year=1;year<=9999;year++)for(CalendarStyle style:CalendarStyle.values()){
            int p=style.pascha(year);
            for(int offset:new int[]{-77,-70,-48,-8,-7,0,7,39,49,56,63}){
                int[] day=CalendarMath.fromJulianDayGregorian(p+offset);
                check(day[0]==year,"Movable feast civil-year scope "+style,p+offset);
                check(!LiturgicalCalendar.movableFeast(day[0],day[1],day[2],style).isEmpty(),"Movable feast lookup "+style,p+offset);
            }
        }
        // Exercise every movable label (including the transferred Great Canon)
        // in both ordinary and extreme civil years and all three styles.
        for(int year:new int[]{1,4,100,400,1582,1900,2000,2018,2019,2026,2027,2028,2100,2800,9999})
            for(CalendarStyle style:CalendarStyle.values()){
                int p=style.pascha(year);
                for(int offset=-77;offset<=63;offset++){
                    int[] day=CalendarMath.fromJulianDayGregorian(p+offset);
                    String uk=LiturgicalCalendar.movableFeast(day[0],day[1],day[2],style);
                    if(uk.isEmpty())continue;
                    String en=FeastNames.english(uk);
                    check(!en.trim().isEmpty()&&!en.matches(".*\\p{IsCyrillic}.*"),"English movable title "+style,p+offset);
                }
            }
        check(CalendarMath.fixedDatesInCivilYear(CalendarStyle.JULIAN,2027,12,25)[0]==CalendarMath.gregorianToJdn(2027,1,7),"modern Nativity",0);
        check(CalendarMath.fixedDatesInCivilYear(CalendarStyle.GREGORIAN,2027,2,29).length==0,"common year leap date",0);
        check(CalendarMath.fixedDatesInCivilYear(CalendarStyle.REVISED_JULIAN,2800,2,29).length==0,"revised century",0);
        check(CalendarMath.clampSupported(Integer.MIN_VALUE)==CalendarMath.MIN_SUPPORTED,"minimum navigation",0);
        check(CalendarMath.clampSupported(Integer.MAX_VALUE)==CalendarMath.MAX_SUPPORTED,"maximum navigation",0);
        System.out.println("Universal calendar: "+checks+" checks; "+days+" civil days; "+emptyFixed+" empty fixed-date sets; "+doubleFixed+" multiple fixed-date sets");
    }
}
