package com.shlemko.upckpcalendar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.List;
import java.util.regex.Pattern;
import java.util.TimeZone;

/** Floating local times follow the recipient's calendar. No exact alarm permission needed. */
final class ReminderIcs {
    private ReminderIcs(){}
    static final int GREAT=1,FAST=2,SAVED=4,REPOSE=8,NAMES=16,MEMORIAL=32,GOSPEL=64,PARISH=128;
    static final int PRIVATE=SAVED|REPOSE|NAMES|PARISH;
    private static final Pattern READING=Pattern.compile("(?:Mt|Mk|Lk|Jn|Мф[.]|Мк[.]|Лк[.]|Ін[.]) [0-9]+:");
    static String gospelLabel(List<String> lines,boolean en){
        String reading=String.join(" · ",lines);
        // The widget can return a generic link to the rubrics when no passage is appointed.
        if(!READING.matcher(reading).find())return "";
        if(reading.startsWith("Gospel: ")||reading.startsWith("Євангеліє: "))return reading;
        return (en?"Gospel · ":"Євангеліє · ")+reading;
    }
    static boolean validParish(String date){
        if(date==null||!date.matches("[0-9]{2}-[0-9]{2}"))return false;
        int month=Integer.parseInt(date.substring(0,2)),day=Integer.parseInt(date.substring(3));
        return month>=1&&month<=12&&day>=1&&day<=CalendarStyle.GREGORIAN.daysInMonth(2000,month);
    }
    static String add(String title,String extra){
        return extra.isEmpty()||title.contains(extra)?title:title.isEmpty()?extra:title+" · "+extra;
    }
    static boolean includePersonal(int mask,String type){
        return PersonalEntry.NAME_DAY.equals(type)?(mask&NAMES)!=0:
                PersonalEntry.REPOSE.equals(type)&&(mask&REPOSE)!=0;
    }
    static String fastStart(String current,String previous,boolean en){
        if(current.equals(previous))return "";
        switch(current){
            case "Великий піст":return en?"Great Lent begins":"Початок Великого посту";
            case "Петрів піст":return en?"Apostles’ Fast begins":"Початок Петрового посту";
            case "Успенський піст":return en?"Dormition Fast begins":"Початок Успенського посту";
            case "Різдвяний піст":return en?"Nativity Fast begins":"Початок Різдвяного посту";
            default:return "";
        }
    }
    static String label(String feast,String fast,boolean saved,boolean personal,boolean en){
        return label(feast,fast,"","",false,saved,personal,en);
    }
    static String label(String feast,String fast,String memorial,String gospel,boolean parish,boolean saved,boolean personal,boolean en){
        String title=add(add(add(feast,fast),memorial),gospel);
        if(parish)title=add(title,en?"Parish feast":"Храмове свято");
        if(saved&&title.isEmpty())title=en?"Saved calendar date":"Дата з вибраного";
        if(personal)title+=(title.isEmpty()?"":" · ")+(en?"Personal commemoration":"Особистий день пам’яті");
        return title;
    }
    static String build(int first,String[] labels,boolean[] privateDays,CalendarStyle style,int minutes,int lead,long now){
        if(minutes<0||minutes>=1440||(lead!=0&&lead!=1&&lead!=3&&lead!=7)||
                labels.length!=privateDays.length||labels.length>366)throw new IllegalArgumentException();
        SimpleDateFormat utc=new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'",Locale.ROOT);
        utc.setTimeZone(TimeZone.getTimeZone("UTC"));
        String stamp=utc.format(new Date(now));
        StringBuilder out=new StringBuilder("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Vasyl Shlemko//Church Calendar Reminders//EN\r\nCALSCALE:GREGORIAN\r\n");
        for(int i=0;i<labels.length;i++){
            if(labels[i]==null||labels[i].isEmpty())continue;
            int j=first+i;
            if(!CalendarMath.supported(j)||!CalendarMath.supported(j-lead))throw new IllegalArgumentException();
            int[] d=CalendarMath.fromJulianDayGregorian(j);
            String text=labels[i].replace("\\","\\\\").replace("\r\n","\n").replace('\r','\n')
                    .replace("\n","\\n").replace(",","\\,").replace(";","\\;");
            line(out,"BEGIN:VEVENT");
            line(out,"UID:alert-"+CalendarIcs.style(style)+"-"+j+"@kalendar-upckp-android.famous37.github.io");
            line(out,"DTSTAMP:"+stamp);
            line(out,String.format(Locale.ROOT,"DTSTART:%04d%02d%02dT%02d%02d00",d[0],d[1],d[2],minutes/60,minutes%60));
            line(out,"DURATION:PT1M");
            line(out,"TRANSP:TRANSPARENT");
            line(out,"SUMMARY:"+text);
            line(out,privateDays[i]?"CLASS:PRIVATE":"URL:"+CalendarLink.day(d,style));
            line(out,"BEGIN:VALARM");
            line(out,"TRIGGER:"+(lead==0?"PT0M":"-P"+lead+"D"));
            line(out,"ACTION:DISPLAY");
            line(out,"DESCRIPTION:"+text);
            line(out,"END:VALARM");
            line(out,"END:VEVENT");
        }
        return out.append("END:VCALENDAR\r\n").toString();
    }
    // Fold at UTF-8 boundaries and count the space on continuation lines.
    private static void line(StringBuilder out,String value){
        int bytes=0;
        for(int i=0;i<value.length();){
            int cp=value.codePointAt(i);i+=Character.charCount(cp);
            if((cp<32&&cp!=9)||cp==127)continue;
            int len=cp<128?1:cp<2048?2:cp<65536?3:4;
            if(bytes+len>75){out.append("\r\n ");bytes=1;}
            out.appendCodePoint(cp);bytes+=len;
        }
        out.append("\r\n");
    }
}
