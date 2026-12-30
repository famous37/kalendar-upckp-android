package com.shlemko.upckpcalendar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Only liturgical labels, never data from the private prayer list, enter this exporter. */
final class CalendarIcs {
    static final class Day {
        final int jdn;
        final String feast,fast;
        Day(int jdn,String feast,String fast){
            this.jdn=jdn; this.feast=feast; this.fast=fast;
        }
    }
    private CalendarIcs(){}
    static String style(CalendarStyle s){
        return s==CalendarStyle.GREGORIAN?"gregorian":s==CalendarStyle.REVISED_JULIAN?"revised":"julian";
    }
    static String build(List<Day> days, CalendarStyle style, boolean en,boolean feasts,boolean fasts,long now){
        if(!feasts&&!fasts)throw new IllegalArgumentException("No categories");
        SimpleDateFormat utc=new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'",Locale.ROOT);
        utc.setTimeZone(TimeZone.getTimeZone("UTC"));
        String stamp=utc.format(new Date(now));
        StringBuilder ics=new StringBuilder("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Vasyl Shlemko//Orthodox Church Calendar//EN\r\nCALSCALE:GREGORIAN\r\n");
        for(int i=0;i<days.size();i++){
            Day d=days.get(i);
            if(feasts&&!d.feast.isEmpty())event(ics,d.jdn,d.jdn+1,style,"feast",d.feast,stamp,en);
            if(!fasts||d.fast.isEmpty())continue;
            if(i>0&&d.jdn==days.get(i-1).jdn+1&&d.fast.equals(days.get(i-1).fast))continue;
            // Merge uninterrupted fasts, clipped to the exported civil year.
            int n=i+1;
            while(n<days.size()&&days.get(n).jdn==d.jdn+n-i&&d.fast.equals(days.get(n).fast))n++;
            event(ics,d.jdn,d.jdn+n-i,style,"fast",d.fast,stamp,en);
        }
        return ics.append("END:VCALENDAR\r\n").toString();
    }
    private static String date(int jdn){
        int[] d=CalendarMath.fromJulianDayGregorian(jdn);
        return String.format(Locale.ROOT,"%04d%02d%02d",d[0],d[1],d[2]);
    }
    private static void event(StringBuilder out,int start,int end,CalendarStyle s,String kind,String label,String stamp,boolean en){
        line(out,"BEGIN:VEVENT");
        line(out,"UID:"+kind+"-"+style(s)+"-"+start+"@kalendar-upckp-android.famous37.github.io");
        line(out,"DTSTAMP:"+stamp);
        line(out,"DTSTART;VALUE=DATE:"+date(start));
        if(CalendarMath.fromJulianDayGregorian(end)[0]>9999)line(out,"DURATION:P"+(end-start)+"D");
        else line(out,"DTEND;VALUE=DATE:"+date(end));
        line(out,"SUMMARY:"+label.replace("\\","\\\\").replace("\r\n","\n").replace('\r','\n')
                .replace("\n","\\n").replace(",","\\,").replace(";","\\;"));
        line(out,"CATEGORIES:"+(kind.equals("feast")?(en?"Feasts":"Свята"):(en?"Fasts":"Пости")));
        line(out,"TRANSP:TRANSPARENT");
        line(out,"URL:"+CalendarLink.day(CalendarMath.fromJulianDayGregorian(start),s));
        line(out,"END:VEVENT");
    }
    // RFC 5545 §3.1 counts octets, including the continuation space, never split a code point.
    private static void line(StringBuilder out,String value){
        int bytes=0;
        for(int i=0;i<value.length();){
            int cp=value.codePointAt(i);
            if((cp<32&&cp!=9)||cp==127){i++;continue;}
            int len=cp<128?1:cp<2048?2:cp<65536?3:4;
            if(bytes+len>75){out.append("\r\n ");bytes=1;}
            out.appendCodePoint(cp);
            bytes+=len;i+=Character.charCount(cp);
        }
        out.append("\r\n");
    }
}
