package com.shlemko.upckpcalendar;

/** Independent Julian/Gregorian conversion; no fixed 13-day assumption. */
public final class CalendarMath {
    private CalendarMath() {}
    public static int[] gregorianToJulian(int year, int month, int day) {
        return fromJulianDayJulian(gregorianToJdn(year,month,day));
    }
    public static int[] julianToGregorian(int year, int month, int day) {
        return fromJulianDayGregorian(julianToJdn(year,month,day));
    }
    public static int gregorianToJdn(int y,int m,int d) {
        int a=(14-m)/12, yy=y+4800-a, mm=m+12*a-3;
        return d+(153*mm+2)/5+365*yy+yy/4-yy/100+yy/400-32045;
    }
    public static int julianToJdn(int y,int m,int d) {
        int a=(14-m)/12, yy=y+4800-a, mm=m+12*a-3;
        return d+(153*mm+2)/5+365*yy+yy/4-32083;
    }
    private static int[] fromJulianDayJulian(int jdn) {
        int c=jdn+32082,d=(4*c+3)/1461,e=c-(1461*d)/4,m=(5*e+2)/153;
        return new int[]{d-4800+m/10,m+3-12*(m/10),e-(153*m+2)/5+1};
    }
    public static int[] fromJulianDayGregorian(int jdn) {
        int a=jdn+32044,b=(4*a+3)/146097,c=a-(146097*b)/4;
        int d=(4*c+3)/1461,e=c-(1461*d)/4,m=(5*e+2)/153;
        return new int[]{100*b+d-4800+m/10,m+3-12*(m/10),e-(153*m+2)/5+1};
    }
    public static int orthodoxPaschaJdn(int year) {
        int a=year%4,b=year%7,c=year%19;
        int d=(19*c+15)%30,e=(2*a+4*b-d+34)%7;
        int m=(d+e+114)/31, day=(d+e+114)%31+1;
        return julianToJdn(year,m,day);
    }
    public static boolean revisedLeap(int y) {
        return y % 4 == 0 && (y % 100 != 0 || y % 900 == 200 || y % 900 == 600);
    }
    private static int revisedLeapsBefore(int y) {
        int n=y-1;
        return Math.floorDiv(n,4)-Math.floorDiv(n,100)
             +Math.floorDiv(n+700,900)+Math.floorDiv(n+300,900);
    }
    private static int revisedYearStart(int y) {
        return gregorianToJdn(2000,1,1)+365*(y-2000)+revisedLeapsBefore(y)-revisedLeapsBefore(2000);
    }
    public static int revisedToJdn(int y,int m,int d) {
        int[] days={31,revisedLeap(y)?29:28,31,30,31,30,31,31,30,31,30,31};
        if(m<1||m>12||d<1||d>days[m-1]) throw new IllegalArgumentException("Invalid revised Julian date");
        int j=revisedYearStart(y)+d-1;
        for(int i=0;i<m-1;i++) j+=days[i];
        return j;
    }
    public static int[] fromRevisedJdn(int jdn) {
        int y=fromJulianDayGregorian(jdn)[0];
        while(jdn<revisedYearStart(y)) y--;
        while(jdn>=revisedYearStart(y+1)) y++;
        int[] days={31,revisedLeap(y)?29:28,31,30,31,30,31,31,30,31,30,31};
        int d=jdn-revisedYearStart(y),m=0;
        while(d>=days[m]) d-=days[m++];
        return new int[]{y,m+1,d+1};
    }
    /** All occurrences of a fixed church date inside a civil year.
     * The offset is not constant across centuries; the result can be empty or contain two dates.
     */
    static int[] fixedDatesInCivilYear(CalendarStyle s,int civilYear,int month,int day){
        if(civilYear<1||civilYear>9999||month<1||month>12||day<1||day>31)
            throw new IllegalArgumentException("Invalid date");
        int first=gregorianToJdn(civilYear,1,1),end=gregorianToJdn(civilYear+1,1,1);
        int from=s.date(first)[0],to=s.date(end-1)[0];
        java.util.ArrayList<Integer> matches=new java.util.ArrayList<>();
        for(int year=from;year<=to;year++){
            if(year<1||year>9999||day>s.daysInMonth(year,month))continue;
            int j=s.jdn(year,month,day);
            if(j>=first&&j<end)matches.add(j);
        }
        int[] out=new int[matches.size()];
        for(int i=0;i<out.length;i++)out[i]=matches.get(i);
        return out;
    }
    static final int MIN_SUPPORTED=Math.max(gregorianToJdn(1,1,1),Math.max(julianToJdn(1,1,1),revisedToJdn(1,1,1)));
    static final int MAX_SUPPORTED=Math.min(gregorianToJdn(9999,12,31),Math.min(julianToJdn(9999,12,31),revisedToJdn(9999,12,31)));
    static boolean supported(int j){return j>=MIN_SUPPORTED&&j<=MAX_SUPPORTED;}
    static int clampSupported(int j){return Math.max(MIN_SUPPORTED,Math.min(MAX_SUPPORTED,j));}
    static java.util.GregorianCalendar civilCalendar(int year,int month,int day) {
        // A civil date is not an instant in the user's timezone. UTC also preserves
        // dates skipped by a historical timezone transition (e.g. Apia, 2011-12-30).
        java.util.GregorianCalendar c=new java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"),java.util.Locale.ROOT);
        c.setGregorianChange(new java.util.Date(Long.MIN_VALUE));
        c.clear();c.setLenient(false);c.set(year,month-1,day,12,0,0);
        c.getTimeInMillis();return c;
    }
    public static int gregorianPaschaJdn(int y) {
        int a=y%19,b=y/100,c=y%100,d=b/4,e=b%4,f=(b+8)/25,g=(b-f+1)/3;
        int h=(19*a+b-d-g+15)%30,i=c/4,k=c%4,l=(32+2*e+2*i-h-k)%7;
        int m=(a+11*h+22*l)/451,n=h+l-7*m+114;
        return gregorianToJdn(y,n/31,n%31+1);
    }
}
