package com.shlemko.upckpcalendar;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;
public class EnglishCalendarTest {
    @Test public void archivedFixedMemoriesAndTitlesAgreeAcrossStyles() throws Exception {
        CalendarData data=CalendarData.load(InstrumentationRegistry.getInstrumentation().getTargetContext());
        Locale uk=Locale.forLanguageTag("uk-UA");
        int[] keys={307,403,419,518,630,908,1013};
        String[] ua={"Споручниця грішних","Нев’янучий цвіт","Пісідійської","семи Вселенських",
                "Волинської","Кам’янка-Струмилової","Семиозерної"};
        String[] en={"Surety of Sinners","Unfading Flower","Pisidia","Seven Ecumenical Councils",
                "Volyn","Kamianka-Strumylova","Seven Lakes"};
        int[] feastDays={106,624,629,1001};
        String[] tokens={"Theophany","Baptist of the Lord John","Peter and Paul","Protection of our Most Holy Lady"};
        for(CalendarStyle mode:CalendarStyle.values()) {
            for(int i=0;i<keys.length;i++){
                int j=mode.jdn(2028,keys[i]/100,keys[i]%100);
                String u=new ChurchDate(j,mode,uk).record(data).saints.toString();
                String e=new ChurchDate(j,mode,Locale.ENGLISH).record(data).saints.toString();
                assertTrue(ua[i],u.contains(ua[i]));
                assertTrue(en[i],e.contains(en[i]));
                assertEquals(u.indexOf(ua[i]),u.lastIndexOf(ua[i]));
                assertEquals(e.indexOf(en[i]),e.lastIndexOf(en[i]));
                if(keys[i]==908)for(String existing:new String[]{"Холмської","Почаївської","Курської","Домницької","Ліснинської"})
                    assertTrue(existing,u.contains(existing));
            }
            for(int i=0;i<feastDays.length;i++){
                int j=mode.jdn(2028,feastDays[i]/100,feastDays[i]%100);
                CalendarData.Day d=new ChurchDate(j,mode,Locale.ENGLISH).record(data);
                assertTrue(d.feast,d.feast.contains(tokens[i]));
                assertFalse(d.saints.toString().contains(tokens[i]));
                if(feastDays[i]==629)assertTrue(d.saints.toString().contains("Kasperivka"));
            }
        }
    }
    @Test public void englishCalendarHasEveryFixedDay() throws Exception {
        CalendarData data=CalendarData.load(InstrumentationRegistry.getInstrumentation().getTargetContext());
        Locale old=ChurchDate.language; CalendarStyle style=ChurchDate.style;
        try {
            ChurchDate.language=Locale.ENGLISH;
            for(CalendarStyle mode:CalendarStyle.values()) {
                ChurchDate.style=mode;
                int start=CalendarMath.gregorianToJdn(2027,1,1);
                for(int j=start;j<start+365;j++) {
                    ChurchDate d=new ChurchDate(j);
                    assertFalse(d.record(data).headline().trim().isEmpty());
                }
            }
            ChurchDate.style=CalendarStyle.JULIAN;
            ChurchDate christmas=new ChurchDate(CalendarMath.gregorianToJdn(2027,1,7));
            assertEquals("Nativity of Christ",christmas.record(data).feast);
            assertTrue(new ChurchDate(CalendarMath.gregorianToJdn(2027,1,14)).record(data).saints.toString().contains("Basil"));
        } finally { ChurchDate.language=old; ChurchDate.style=style; }
    }
}
