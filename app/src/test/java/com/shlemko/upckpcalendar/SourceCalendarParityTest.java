package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

/** Independent civil-date anchors transcribed from the UOC-KP 2018 and 2019 calendars.
 * The historical anchors are tests, not year-specific production overrides. */
public class SourceCalendarParityTest {
    private static final CalendarStyle S=CalendarStyle.JULIAN;
    private static int j(int y,int m,int d){return CalendarMath.gregorianToJdn(y,m,d);}
    private static String fast(int n){
        int[] d=CalendarMath.fromJulianDayGregorian(n);
        return LiturgicalCalendar.fastSummary(d[0],d[1],d[2],S);
    }
    @Test public void paschalAndFastingBoundariesFromBothBooks(){
        // Pascha, Palm Sunday, Ascension, Pentecost, first Lent Monday,
        // first Apostles' Fast day, final Apostles' Fast day.
        int[][] years={
            {2018, j(2018,4,8),j(2018,4,1),j(2018,5,17),j(2018,5,27),j(2018,2,19),j(2018,6,4),j(2018,7,11)},
            {2019, j(2019,4,28),j(2019,4,21),j(2019,6,6),j(2019,6,16),j(2019,3,11),j(2019,6,24),j(2019,7,11)}
        };
        for(int[] a:years){
            int p=S.pascha(a[0]);
            assertEquals(a[1],p);
            assertEquals(a[2],p-7);
            assertEquals(a[3],p+39);
            assertEquals(a[4],p+49);
            assertEquals(a[5],p-48);
            assertEquals(a[6],p+57);
            assertEquals(a[7],S.jdn(a[0],6,28));
            assertTrue(fast(p-49).contains("Сирний"));
            assertTrue(fast(p-48).contains("Великий"));
            assertTrue(fast(p-1).contains("Страсний"));
            assertTrue(fast(p+57).contains("Петрів"));
            assertTrue(fast(a[7]).contains("Петрів"));
            assertFalse(fast(a[7]+1).contains("Петрів"));
            for(int i=0;i<7;i++){
                assertEquals(TypikonRules.FastDegree.FREE,TypikonRules.fastingDegree(p+i,S));
                assertEquals(TypikonRules.FastDegree.FREE,TypikonRules.fastingDegree(p+49+i,S));
                assertEquals(TypikonRules.FastDegree.FREE,TypikonRules.fastingDegree(p-70+i,S));
            }
            for(int i=-55;i<=-49;i++)assertEquals(TypikonRules.FastDegree.CHEESE,TypikonRules.fastingDegree(p+i,S));
            assertEquals(TypikonRules.FastDegree.OIL,TypikonRules.fastingDegree(j(a[0],1,18),S));
            assertEquals(TypikonRules.FastDegree.OIL,TypikonRules.fastingDegree(j(a[0],9,11),S));
            assertEquals(TypikonRules.FastDegree.OIL,TypikonRules.fastingDegree(j(a[0],9,27),S));
            assertTrue(fast(j(a[0],8,14)).contains("Успенський"));
            assertTrue(fast(j(a[0],8,27)).contains("Успенський"));
            assertTrue(fast(j(a[0],11,28)).contains("Різдвяний"));
        }
    }
    @Test public void printedFestalReadingsAndLentenCoincidences(){
        int ann2018=j(2018,4,7),ann2019=j(2019,4,7);
        assertEquals(-1,ann2018-S.pascha(2018));
        assertEquals(-21,ann2019-S.pascha(2019));
        assertEquals(TypikonRules.AnnunciationLiturgy.BASIL_VESPERS,TypikonRules.annunciationLiturgy(ann2018,S));
        assertEquals(TypikonRules.AnnunciationLiturgy.BASIL,TypikonRules.annunciationLiturgy(ann2019,S));
        assertEquals(4,SundayCycle.tone(ann2019,S));
        assertFalse(LectionaryCycle.replacesOrdinaryLiturgy(ann2019,S));
        assertArrayEquals(new String[]{"Heb 2:11-18","Lk 1:24-38"},LectionaryCycle.fixedFeast(ann2019,S));
        int entrance=j(2019,12,4);
        assertEquals(2,Math.floorMod(entrance,7));
        assertArrayEquals(new String[]{"Heb 9:1-7","Lk 10:38-42,11:27-28"},LectionaryCycle.fixedFeast(entrance,S));
        assertTrue(LectionaryCycle.replacesOrdinaryLiturgy(entrance,S));
        assertEquals(TypikonRules.FastDegree.FISH,TypikonRules.fastingDegree(entrance,S));
    }
    @Test public void entranceFishRuleAndBilingualDegreeAcrossSupportedChurchYears(){
        for(CalendarStyle style:CalendarStyle.values())for(int y=1;y<=9999;y++){
            int entrance=style.jdn(y,11,21);
            if(!CalendarMath.supported(entrance))continue;
            assertEquals(TypikonRules.FastDegree.FISH,TypikonRules.fastingDegree(entrance,style));
        }
        for(TypikonRules.FastDegree degree:TypikonRules.FastDegree.values()){
            assertFalse(degree.label(false).trim().isEmpty());
            assertFalse(degree.label(true).trim().isEmpty());
            assertFalse(degree.label(true).matches(".*[\\p{IsCyrillic}].*"));
        }
    }
    @Test public void civilHistoricalAnniversariesAndMovableMemorials(){
        for(CalendarStyle s:CalendarStyle.values()){
            for(int y=1;y<=9999;y++){
                int[] days={j(y,6,11),j(y,7,14),j(y,10,22),j(y,4,26)};
                String[] uk={"Патріарха Мстислава","Патріарха Володимира","інтронізації Патріарха Філарета","Чорнобильської"};
                String[] en={"Patriarch Mstyslav","Patriarch Volodymyr","enthronement of Patriarch Filaret","Chornobyl"};
                for(int k=0;k<days.length;k++){
                    int n=days[k];
                    if(!CalendarMath.supported(n))continue;
                    final String u=uk[k],e=en[k];
                    assertEquals(1,Menologion2019.memorials(n,s,false).stream().filter(v->v.contains(u)).count());
                    assertEquals(1,Menologion2019.memorials(n,s,true).stream().filter(v->v.contains(e)).count());
                    assertFalse(Menologion2019.memorials(n-1,s,false).stream().anyMatch(v->v.contains(u)));
                    assertFalse(Menologion2019.memorials(n+1,s,true).stream().anyMatch(v->v.contains(e)));
                }
                int nat=s.jdn(y,12,25),sat=LectionaryCycle.nativitySaturday(nat);
                if(CalendarMath.supported(sat)){
                    assertTrue(Menologion2019.memorials(sat,s,true).contains("Saturday before the Nativity"));
                    if(Math.floorMod(nat-1,7)==5)
                        assertFalse(Menologion2019.memorials(nat-1,s,true).contains("Saturday before the Nativity"));
                }
                int lviv=LectionaryCycle.after(s.jdn(y,4,23),6);
                if(CalendarMath.supported(lviv)){
                    assertTrue(Menologion2019.memorials(lviv,s,true).contains("Lviv Icon of the Mother of God"));
                    assertFalse(Menologion2019.memorials(lviv-1,s,true).contains("Lviv Icon of the Mother of God"));
                }
            }
        }
    }
}
