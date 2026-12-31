package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Long-range check of date-dependent ancillary features without building an APK. */
public class CalendarWindowSupportTest {
    private static final int FIRST=2027,LAST=2040;
    private static int jdn(LocalDate d){return CalendarMath.gregorianToJdn(d.getYear(),d.getMonthValue(),d.getDayOfMonth());}
    private static final DateTimeFormatter BASIC=DateTimeFormatter.BASIC_ISO_DATE;
    private static String unfold(String ics){return ics.replace("\r\n ","");}
    private static void folded(String ics){
        for(String line:ics.split("\r\n"))assertTrue(line.getBytes(StandardCharsets.UTF_8).length<=75);
    }
    @Test public void widgetGridsAndLinksThrough2040(){
        int days=0,grids=0;
        for(int year=FIRST;year<=LAST;year++)for(int month=1;month<=12;month++){
            YearMonth m=YearMonth.of(year,month);LocalDate first=m.atDay(1);
            for(boolean sunday:new boolean[]{false,true}){
                int expected=(first.getDayOfWeek().getValue()-(sunday?0:1))%7;
                int offset=WidgetPanels.firstColumn(jdn(first),sunday);
                assertEquals(expected,offset);
                assertEquals(((offset+m.lengthOfMonth()+6)/7)*7,WidgetPanels.monthCells(offset,m.lengthOfMonth()));
                grids++;
            }
            for(int n=1;n<=m.lengthOfMonth();n++){
                LocalDate d=m.atDay(n);int[] civil={year,month,n};
                for(CalendarStyle style:CalendarStyle.values()){
                    String link=CalendarLink.day(civil,style);
                    assertTrue(link.endsWith("#date="+d+"&style="+CalendarIcs.style(style)));
                }
                days++;
            }
        }
        assertEquals(5114,days);assertEquals(336,grids);
    }
    @Test public void yearlyIcsAndPrivacyThrough2040(){
        int calendarEvents=0,reminderEvents=0;
        for(int y=FIRST;y<=LAST;y++){
            LocalDate first=LocalDate.of(y,1,1),end=first.plusYears(1);
            int n=first.lengthOfYear();
            for(CalendarStyle style:CalendarStyle.values())for(boolean en:new boolean[]{false,true}){
                ArrayList<CalendarIcs.Day> input=new ArrayList<>();String[] reminders=new String[n];boolean[] personal=new boolean[n];
                for(int i=0;i<n;i++){
                    // A synthetic event each civil day, stressing leap days, clipping,
                    // escaping, UTF-8 and public/private export rather than re-testing Typikon.
                    String title=en?"Feast, day "+(i+1):"Пам’ять, день "+(i+1);
                    input.add(new CalendarIcs.Day(jdn(first.plusDays(i)),title,i<17||i>=n-3?(en?"Fast":"Піст"):""));
                    personal[i]=i%3==0;reminders[i]=ReminderIcs.label(title,"",false,personal[i],en);
                }
                String ics=CalendarIcs.build(input,style,en,true,true,0);folded(ics);
                String plain=unfold(ics);Set<String> unique=new HashSet<>();
                Matcher m=Pattern.compile("UID:feast-[^\\r]+\\r\\nDTSTAMP:[^\\r]+\\r\\nDTSTART;VALUE=DATE:(\\d{8})\\r\\nDTEND;VALUE=DATE:(\\d{8})").matcher(plain);
                int k=0;while(m.find()){
                    LocalDate d=first.plusDays(k++);
                    assertEquals(d.format(BASIC),m.group(1));assertEquals(d.plusDays(1).format(BASIC),m.group(2));
                    assertTrue(unique.add(m.group(1)));
                    assertTrue(plain.contains(CalendarLink.day(new int[]{d.getYear(),d.getMonthValue(),d.getDayOfMonth()},style)));
                }
                assertEquals(n,k);calendarEvents+=k;
                assertTrue(plain.contains("DTSTART;VALUE=DATE:"+first.format(BASIC)+"\r\nDTEND;VALUE=DATE:"+first.plusDays(17).format(BASIC)));
                assertTrue(plain.contains("DTSTART;VALUE=DATE:"+end.minusDays(3).format(BASIC)+"\r\nDTEND;VALUE=DATE:"+end.format(BASIC)));
                String alarms=ReminderIcs.build(jdn(first),reminders,personal,style,8*60+30,3,0);folded(alarms);
                String[] events=unfold(alarms).split("BEGIN:VEVENT\r\n",-1);assertEquals(n+1,events.length);
                for(int i=0;i<n;i++){
                    String event=events[i+1];LocalDate d=first.plusDays(i);
                    assertTrue(event.contains("DTSTART:"+d.format(BASIC)+"T083000"));
                    assertTrue(event.contains("TRIGGER:-P3D"));
                    assertEquals(personal[i],event.contains("CLASS:PRIVATE"));
                    assertEquals(!personal[i],event.contains("URL:"));
                    reminderEvents++;
                }
            }
        }
        assertEquals(30684,calendarEvents);assertEquals(30684,reminderEvents);
    }
    @Test public void remindersKeepCivilWallTimeAcrossZones(){
        // Chosen hours avoid ambiguous/missing DST transition wall times.
        // Midnight rollover and after-request scheduling are both covered.
        String[] zones={"UTC","Europe/Kyiv","Africa/Addis_Ababa","Pacific/Palau","America/New_York","Australia/Sydney"};
        int cases=0;
        for(String z:zones){
            ZoneId zone=ZoneId.of(z);TimeZone legacy=TimeZone.getTimeZone(z);
            for(LocalDate d=LocalDate.of(FIRST,1,1);d.isBefore(LocalDate.of(LAST+1,1,1));d=d.plusDays(1)){
                for(boolean after:new boolean[]{false,true}){
                    ZonedDateTime now=d.atTime(after?23:0,30).atZone(zone);
                    ZonedDateTime wanted=(after?d.plusDays(1):d).atTime(8,30).atZone(zone);
                    long actual=DailyReminder.nextAlarmMillis(now.toInstant().toEpochMilli(),legacy,510);
                    assertEquals(z+" "+d,wanted.toInstant().toEpochMilli(),actual);assertTrue(actual>now.toInstant().toEpochMilli());
                    cases++;
                }
            }
        }
        assertEquals(61368,cases);
    }
    @Test public void personalAnniversariesAndMemorialsThrough2040(){
        int checks=0;
        for(CalendarStyle style:CalendarStyle.values()){
            int anchor=style.jdn(2028,2,29);
            PersonalEntry name=new PersonalEntry("n",PersonalEntry.NAME_DAY,"Sample","Saint",anchor,style);
            for(int year=FIRST;year<=LAST;year++){
                int due=style.jdn(year,2,Math.min(29,style.daysInMonth(year,2)));
                assertEquals(due,name.nextAnnual(style.jdn(year,1,1)));
                assertEquals(1,name.event(due));
                assertEquals(0,name.event(due-1));
                checks++;
            }
        }
        for(int year=FIRST;year<=LAST;year++){
            int death=jdn(LocalDate.of(year,12,31));
            PersonalEntry repose=new PersonalEntry("r",PersonalEntry.REPOSE,"Sample","",death,CalendarStyle.GREGORIAN);
            for(int n:new int[]{3,9,40})assertEquals(n,repose.event(death+n-1));
            assertEquals(-1,repose.event(jdn(LocalDate.of(year+1,12,31))));
            checks++;
        }
        assertEquals(56,checks);
    }
}
