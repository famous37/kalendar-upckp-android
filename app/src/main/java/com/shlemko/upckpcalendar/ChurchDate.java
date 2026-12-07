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
    static int fromMillis(long value) {
        GregorianCalendar cal = new GregorianCalendar();
        cal.setGregorianChange(new java.util.Date(Long.MIN_VALUE));
        cal.setTimeInMillis(value);
        return CalendarMath.gregorianToJdn(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }
    static int today() { return fromMillis(System.currentTimeMillis()); }
    static String format(int[] date) { return date[2] + " " + (language.getLanguage().equals("en") ? new java.text.DateFormatSymbols(Locale.ENGLISH).getMonths()[date[1]-1] : CalendarData.MONTHS[date[1] - 1]); }
    static String full(int[] date) { return format(date) + " " + date[0]; }
    String weekday() { return locale.getLanguage().equals("en") ? new String[]{"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"}[Math.floorMod(jdn,7)] : WEEK[Math.floorMod(jdn, 7)]; }
    String favoriteKey() { return String.format(Locale.ROOT, "%02d-%02d", old[1], old[2]); }
    Calendar asCalendar() { return CalendarMath.civilCalendar(civil[0],civil[1],civil[2]); }
    String movable() { String name=LiturgicalCalendar.movableFeast(civil[0], civil[1], civil[2],calendarStyle); return name.equals("Початок Великого посту") ? "" : name; }
    String fasting() { return LiturgicalCalendar.fastSummary(civil[0], civil[1], civil[2],calendarStyle); }
    CalendarData.Day record(CalendarData data) { return data.localized(this); }
    static int favoriteInYear(String key, int oldYear) {
        String[] parts = key.split("-");
        if (parts.length != 2) return 0;
        try {
            int m = Integer.parseInt(parts[0]), d = Integer.parseInt(parts[1]);
            if (m < 1 || m > 12 || d < 1 || d > 31) return 0;
            if (m == 2 && d == 29) while(oldYear<=9999&&!style.leap(oldYear)) oldYear++;
            if(oldYear<1||oldYear>9999)return 0;
            int jdn = style.jdn(oldYear, m, d);
            if(!CalendarMath.supported(jdn))return 0;
            int[] old = new ChurchDate(jdn).old;
            return old[1] == m && old[2] == d ? jdn : 0;
        } catch (IllegalArgumentException e) { return 0; }
    }
}
