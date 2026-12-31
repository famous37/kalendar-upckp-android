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
        int[] feastDays={106,624,629,630,1001};
        String[] tokens={"Theophany","Baptist of the Lord John","Peter and Paul","Twelve Apostles","Protection of our Most Holy Lady"};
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
                if(feastDays[i]==630) {
                    assertTrue(d.feast,d.feast.endsWith("Simon the Zealot and Matthias"));
                    assertTrue(d.saints.toString().contains("Volyn"));
                }
            }
        }
    }
    @Test public void bilingualNativityEpisodeAndFixedWordingUseTheRightFields() throws Exception {
        CalendarData data=CalendarData.load(InstrumentationRegistry.getInstrumentation().getTargetContext());
        Locale uk=Locale.forLanguageTag("uk-UA");
        assertTrue("The legacy editorial source stays intact",data.getOld(12,25).saints.toString().contains("Мельхіора"));
        for(CalendarStyle style:CalendarStyle.values()) {
            int j=style.jdn(2028,12,25);
            for(Locale locale:new Locale[]{uk,Locale.ENGLISH}) {
                boolean en=locale.equals(Locale.ENGLISH);
                ChurchDate christmas=new ChurchDate(j,style,locale);
                CalendarData.Day row=christmas.record(data);
                String note=en?"Adoration of the Magi":"Поклоніння волхвів";
                assertEquals(note,row.note);
                assertEquals(en?"Nativity of Christ":"Різдво Господа Бога і Спаса нашого Ісуса Христа",row.feast);
                assertFalse(row.saints.toString(),row.saints.toString().contains(note));
                CalendarIndex index=new CalendarIndex(data,christmas.civil[0],style,locale);
                assertTrue(note,index.find(note).stream().anyMatch(x->x.date.jdn==j&&x.label.equals(note)));
                String julian=new ChurchDate(style.jdn(2028,3,16),style,locale).record(data).saints.toString();
                assertTrue(julian,julian.contains(en?"Julian of Anazarbus (305–311)":"Юліана Аназаврського (305–311)"));
                String barlaam=new ChurchDate(style.jdn(2028,11,19),style,locale).record(data).saints.toString();
                assertTrue(barlaam,barlaam.contains(en?"Barlaam and Joasaph":"Варлаама та Іоасафа"));
                assertFalse(barlaam,barlaam.contains("Вар лаама"));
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
