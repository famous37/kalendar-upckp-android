package com.shlemko.upckpcalendar;

/** A calendar period, not a count of food permissions. Holy Week stays
 * continuous with Great Lent as it does in LiturgicalCalendar.FastContext. */
final class FastingPeriod {
    final boolean active;
    final int days,boundary;
    final String name;
    private FastingPeriod(boolean active,int days,int boundary,String name){
        this.active=active;this.days=days;this.boundary=boundary;this.name=name;
    }
    private static String period(int j,CalendarStyle style){
        int[] civil=CalendarMath.fromJulianDayGregorian(j);
        String label=LiturgicalCalendar.fastSummary(civil[0],civil[1],civil[2],style);
        switch(label){
            case "Страсний тиждень":case "Великий піст":return "Великий піст";
            case "Петрів піст":case "Успенський піст":case "Різдвяний піст":return label;
            default:return "";
        }
    }
    static FastingPeriod at(int j,CalendarStyle style){
        if(!CalendarMath.supported(j))return null;
        String current=period(j,style);
        for(int i=1;i<=366&&CalendarMath.supported(j+i);i++){
            String next=period(j+i,style);
            if(!next.equals(current)){
                if(current.isEmpty())return new FastingPeriod(false,i,j+i,next);
                return new FastingPeriod(true,i,j+i-1,current);
            }
        }
        // The supported calendar ends before a reliable boundary can be shown.
        return null;
    }
    static String display(String text,boolean hideDiet){
        if(!hideDiet)return text;
        int pos=text.indexOf(" · ");
        return pos>0&&(text.startsWith("Сирний")||text.startsWith("Cheesefare"))?text.substring(0,pos):text;
    }
    static String countdown(ChurchDate day){
        FastingPeriod period=at(day.jdn,day.calendarStyle);
        if(period==null)return "";
        boolean en="en".equals(day.locale.getLanguage());
        String civil=ChurchDate.full(CalendarMath.fromJulianDayGregorian(period.boundary),day.locale);
        if(!period.active){
            String name=en?LiturgicalDetails.fastEnglish(period.name):period.name;
            return (en?"Next multi-day fast · ":"Наступний багатоденний піст · ")+name+"\n"+
                    (en?"Days until it begins · ":"Днів до початку · ")+period.days+" · "+civil;
        }
        String count=(en?"Days left including this date · ":"Залишилося днів разом із цим днем · ")+period.days;
        if("Великий піст".equals(day.fasting()))count+=en?" (including Holy Week)":" (зі Страсним тижнем)";
        return count+"\n"+(en?"Last fasting day · ":"Останній день посту · ")+civil;
    }
}
