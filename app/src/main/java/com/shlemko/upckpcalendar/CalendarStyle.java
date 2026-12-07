package com.shlemko.upckpcalendar;
/** Fixed-date calendar and explicitly selected Paschalion. */
enum CalendarStyle {
    JULIAN, REVISED_JULIAN, GREGORIAN;
    static CalendarStyle of(int value) { return value>=0 && value<values().length ? values()[value] : JULIAN; }
    int[] date(int jdn) {
        int[] g=CalendarMath.fromJulianDayGregorian(jdn);
        if(this==JULIAN) return CalendarMath.gregorianToJulian(g[0],g[1],g[2]);
        return this==REVISED_JULIAN ? CalendarMath.fromRevisedJdn(jdn) : g;
    }
    int jdn(int y,int m,int d) {
        if(m<1||m>12||d<1||d>daysInMonth(y,m))throw new IllegalArgumentException("Invalid calendar date");
        return this==JULIAN ? CalendarMath.julianToJdn(y,m,d) :
            this==REVISED_JULIAN ? CalendarMath.revisedToJdn(y,m,d) : CalendarMath.gregorianToJdn(y,m,d);
    }
    int pascha(int year) { return this==GREGORIAN ? CalendarMath.gregorianPaschaJdn(year) : CalendarMath.orthodoxPaschaJdn(year); }
    int daysInMonth(int year,int month) {
        if(month<1||month>12)throw new IllegalArgumentException("Invalid month");
        switch(month){case 2:return leap(year)?29:28;case 4:case 6:case 9:case 11:return 30;default:return 31;}
    }
    boolean leap(int year) {
        return this==JULIAN ? year%4==0 : this==REVISED_JULIAN ? CalendarMath.revisedLeap(year) :
            year%4==0 && (year%100!=0 || year%400==0);
    }
}
