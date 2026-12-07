package com.shlemko.upckpcalendar;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;

final class ChurchDate {
    private static final String[] WEEK = {"Понеділок", "Вівторок", "Середа", "Четвер", "П’ятниця", "Субота", "Неділя"};
    static final String[] MONTH_NAMES = {"Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень",
            "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень"};
    static CalendarStyle style=CalendarStyle.JULIAN;
    static Locale language=Locale.forLanguageTag("uk-UA");
    final int jdn;
    final CalendarStyle calendarStyle;
    final Locale locale;
    final int[] civil, old;
    ChurchDate(int jdn) { this(jdn, style, language); }
    ChurchDate(int jdn, CalendarStyle calendarStyle, Locale locale) {
        this.jdn = jdn;
        this.calendarStyle=calendarStyle;
        this.locale=locale;
        civil = CalendarMath.fromJulianDayGregorian(jdn);
        old = calendarStyle.date(jdn);
    }
    static int fromMillis(long value) { return fromMillis(value,java.util.TimeZone.getDefault()); }
    static int fromMillis(long value,java.util.TimeZone zone) {
        GregorianCalendar cal = new GregorianCalendar(zone,Locale.ROOT);
        cal.setGregorianChange(new java.util.Date(Long.MIN_VALUE));
        cal.setTimeInMillis(value);
        return CalendarMath.gregorianToJdn(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }
    static int today() { return fromMillis(System.currentTimeMillis()); }
    static String format(int[] date) { return format(date,language); }
    static String format(int[] date,Locale locale) { return date[2] + " " + (locale.getLanguage().equals("en") ? new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[date[1]-1] : CalendarData.MONTHS[date[1] - 1]); }
    static String full(int[] date) { return full(date,language); }
    static String full(int[] date,Locale locale) { return format(date,locale) + " " + date[0]; }
    String weekday() { return locale.getLanguage().equals("en") ? new String[]{"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"}[Math.floorMod(jdn,7)] : WEEK[Math.floorMod(jdn, 7)]; }
    String favoriteKey() {
        String moving=movable();
        if (!moving.isEmpty()) {
            if (moving.startsWith("Стояння преподобної Марії Єгипетської")) return "pascha:canon";
            return "pascha:"+(jdn-calendarStyle.pascha(civil[0]));
        }
        return String.format(Locale.ROOT, "%02d-%02d", old[1], old[2]);
    }
    boolean matchesFavorite(String key) {
        return favoriteKey().equals(key) || favoriteInYear(key, this)==jdn;
    }
    Calendar asCalendar() { return CalendarMath.civilCalendar(civil[0],civil[1],civil[2]); }
    String movable() { String name=LiturgicalCalendar.movableFeast(civil[0], civil[1], civil[2],calendarStyle); return name.equals("Початок Великого посту") ? "" : name; }
    String fasting() { return LiturgicalCalendar.fastSummary(civil[0], civil[1], civil[2],calendarStyle); }
    CalendarData.Day record(CalendarData data) { return data.localized(this); }
    static int favoriteInYear(String key, ChurchDate anchor) {
        CalendarStyle style=anchor.calendarStyle;
        int oldYear=anchor.old[0];
        try {
            if (key.startsWith("pascha:")) {
                String id=key.substring(7);
                int year=anchor.civil[0], p=style.pascha(year);
                int j;
                if (id.equals("canon")) {
                    int ann=style.jdn(year,3,25)-p;
                    j=p+(style!=CalendarStyle.GREGORIAN&&(ann==-18||ann==-17)?-19:-17);
                } else {
                    int offset=Integer.parseInt(id);
                    if(offset< -77||offset>63)return 0;
                    j=p+offset;
                }
                if(!CalendarMath.supported(j))return 0;
                ChurchDate day=new ChurchDate(j,style,anchor.locale);
                return day.favoriteKey().equals(key)?j:0;
            }
            String[] parts=key.split("-");
            if(parts.length!=2)return 0;
            int m=Integer.parseInt(parts[0]),d=Integer.parseInt(parts[1]);
            if(m<1||m>12||d<1||d>31||oldYear<1||oldYear>9999)return 0;
            // The same commemoration is observed on 28 February in common years.
            if(m==2&&d==29&&!style.leap(oldYear))d=28;
            int j=style.jdn(oldYear,m,d);
            return CalendarMath.supported(j)?j:0;
        } catch(IllegalArgumentException e){return 0;}
    }
}
