package com.shlemko.upckpcalendar;

import java.util.Locale;

/** A civil anchor and the fixed calendar selected when a name day was saved. */
final class PersonalEntry {
    static final String NAME_DAY="nameday", HEALTH="health", REPOSE="repose";
    static final int LIMIT=500, NAME_LIMIT=100, SAINT_LIMIT=500;
    final String id,type,name,saint;
    final int jdn;
    final CalendarStyle style;

    PersonalEntry(String id,String type,String name,String saint,int jdn,CalendarStyle style){
        this.id=id;
        this.type=type;
        this.name=name.trim();
        this.saint=saint.trim();
        this.jdn=jdn;
        this.style=style;
        if(id.isEmpty()||id.length()>80||this.name.isEmpty()||this.name.length()>NAME_LIMIT
                ||this.saint.length()>SAINT_LIMIT||style==null
                ||(!type.equals(NAME_DAY)&&!type.equals(HEALTH)&&!type.equals(REPOSE))
                ||(jdn!=0&&!CalendarMath.supported(jdn))
                ||(type.equals(NAME_DAY)&&(jdn==0||this.saint.isEmpty()))
                ||(type.equals(HEALTH)&&jdn!=0)
                ||(!type.equals(NAME_DAY)&&(!this.saint.isEmpty()||style!=CalendarStyle.GREGORIAN)))
            throw new IllegalArgumentException("Invalid calendar entry");
    }

    static String iso(int jdn){
        if(jdn==0)return "";
        int[] g=CalendarMath.fromJulianDayGregorian(jdn);
        return String.format(Locale.ROOT,"%04d-%02d-%02d",g[0],g[1],g[2]);
    }
    static int parse(String iso){
        if(!iso.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new IllegalArgumentException();
        int j=CalendarStyle.GREGORIAN.jdn(Integer.parseInt(iso.substring(0,4)),
                Integer.parseInt(iso.substring(5,7)), Integer.parseInt(iso.substring(8)));
        if(!CalendarMath.supported(j))throw new IllegalArgumentException();
        return j;
    }
    private int annual(int year){
        if(jdn==0||year<1||year>9999)return 0;
        int[] date=style.date(jdn);
        if(type.equals(REPOSE)&&year<=date[0])return 0;
        int d=style.jdn(year,date[1],Math.min(date[2],style.daysInMonth(year,date[1])));
        return CalendarMath.supported(d)?d:0;
    }
    int nextAnnual(int from){
        if(jdn==0)return 0;
        int year=style.date(from)[0];
        if(type.equals(REPOSE))year=Math.max(year,style.date(jdn)[0]+1);
        int d=annual(year);
        return d>=from?d:annual(year+1);
    }
    // 0 means no event. Count the day of death as day 1, without timezone arithmetic.
    int event(int day){
        if(jdn==0||!CalendarMath.supported(day))return 0;
        if(type.equals(REPOSE)){
            int elapsed=day-jdn+1;
            if(elapsed==3||elapsed==9||elapsed==40)return elapsed;
        }
        return annual(style.date(day)[0])==day?(type.equals(NAME_DAY)?1:-1):0;
    }
}
