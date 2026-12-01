package com.shlemko.upckpcalendar;


/** Gregorian month grid with Monday as the first weekday; 0 denotes empty cells. */
public final class MonthGrid {
    private MonthGrid(){}
    public static int daysInMonth(int year,int month){
        if(month<1||month>12)throw new IllegalArgumentException("Invalid month");
        return new int[]{31,CalendarStyle.GREGORIAN.leap(year)?29:28,31,30,31,30,31,31,30,31,30,31}[month-1];
    }
    public static int firstMondayOffset(int year,int month){
        return Math.floorMod(CalendarMath.gregorianToJdn(year,month,1),7);
    }
    public static int[] days(int year,int month){
        int[] cells=new int[42];
        int start=firstMondayOffset(year,month),count=daysInMonth(year,month);
        for(int d=1;d<=count;d++)cells[start+d-1]=d;
        return cells;
    }
}
