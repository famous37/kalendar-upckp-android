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
    @Test public void movableCommemorationReadingsFromBothPrintedCalendars(){
        int[][] anchors={
            {2018,2,17,1},{2019,3,9,1},
            {2018,3,4,2},{2019,3,24,2},
            {2018,4,13,3},{2019,5,3,3},
            {2018,7,29,4},{2018,10,21,4},{2019,10,27,4}
        };
        String[] apostles={"","Gal 5:22-6:2","Heb 7:26-8:2","Phil 2:5-11","Heb 13:7-16"};
        String[] gospels={"","Mt 11:27-30","Jn 10:9-16","Lk 10:38-42,11:27-28","Jn 17:1-13"};
        for(int[] a:anchors){
            int n=j(a[0],a[1],a[2]),k=a[3];
            assertTrue(FixedLectionary.supplementary(n,S).stream().anyMatch(e->e.apostle.equals(apostles[k])&&e.gospel.equals(gospels[k])));
        }
        assertFalse(FixedLectionary.supplementary(j(2019,7,28),S).stream().anyMatch(e->e.gospel.equals("Jn 17:1-13")));
        assertTrue(FixedLectionary.readings(j(2019,7,28),S).stream().anyMatch(e->e.key==715&&e.matins.equals("Jn 10:9-16")));
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y);
                for(int[] a:new int[][]{{-50,1},{-35,2},{5,3}}){
                    int n=p+a[0],k=a[1];
                    if(!CalendarMath.supported(n))continue;
                    assertTrue(FixedLectionary.supplementary(n,s).stream().anyMatch(e->e.apostle.equals(apostles[k])&&e.gospel.equals(gospels[k])));
                }
                int july=s.jdn(y,7,16),oct=s.jdn(y,10,11);
                for(int n:new int[]{Menologion2019.sixCouncilsSunday(y,s),Menologion2019.seventhCouncilSunday(y,s)}){
                    if(!CalendarMath.supported(n))continue;
                    assertEquals(6,Math.floorMod(n,7));
                    assertTrue(Math.min(Math.abs(n-july),Math.abs(n-oct))<=3);
                    boolean expected=LectionaryCycle.fixedKey(n,s)!=715;
                    assertEquals(expected,FixedLectionary.supplementary(n,s).stream().anyMatch(e->e.apostle.equals("Heb 13:7-16")&&e.gospel.equals("Jn 17:1-13")));
                }
            }
        }
    }
    @Test public void lentenReadingsAndAnnunciationWeekendPrecedence(){
        for(int[] date:new int[][]{{2018,3,24},{2019,4,13}}){
            int n=j(date[0],date[1],date[2]);
            assertEquals(-15, n-S.pascha(date[0]));
            assertTrue(FixedLectionary.supplementary(n,S).stream().anyMatch(e->
                e.apostle.equals("Heb 9:1-7")&&e.gospel.equals("Lk 10:38-42,11:27-28")));
        }
        int ann2019=j(2019,4,7);
        assertFalse(FixedLectionary.supplementary(ann2019,S).stream()
            .anyMatch(e->e.gospel.equals("Mt 4:25-5:12")));
        // All three fixed calendar days on the fourth/fifth Lenten Sundays.
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int year=1900;year<=2200;year++){
                int p=s.pascha(year);
                for(int d:new int[]{-21,-14}){
                    int n=p+d,key=LectionaryCycle.fixedKey(n,s);
                    String g=d==-21?"Mt 4:25-5:12":"Lk 7:36-50";
                    assertEquals(!(key>=324&&key<=326),
                        FixedLectionary.supplementary(n,s).stream().anyMatch(e->e.gospel.equals(g)));
                }
                for(int d:new int[]{-29,-22,-15,-28,-21,-14}){
                    int n=p+d,key=LectionaryCycle.fixedKey(n,s);
                    if(key==325&&(d==-29||d==-22||d==-15)){
                        assertTrue(LectionaryCycle.replacesOrdinaryLiturgy(n,s));
                        assertFalse(FixedLectionary.supplementary(n,s).stream().anyMatch(e->e.apostle.equals("Heb 9:1-7")));
                    }
                    if(key==326&&d!=-15)
                        assertTrue(FixedLectionary.supplementary(n,s).stream().anyMatch(e->e.apostle.equals("Heb 2:11-18")&&e.gospel.equals("Lk 1:24-38")));
                }
            }
            assertEquals(j(2027,5,2),s.pascha(2027));
            assertEquals(39,LectionaryCycle.elapsed(j(2027,6,10),s));
            assertEquals(49,LectionaryCycle.elapsed(j(2027,6,20),s));
        }
        AnnunciationHolyWeek tuesday=AnnunciationHolyWeek.of(j(2026,4,7),S);
        assertNotNull(tuesday);
        assertEquals(-5,tuesday.delta);
        assertEquals(java.util.Arrays.asList("Matins: Lk 1:39–49, 56","Liturgy · Apostle: Heb 2:11–18 · lection 306","Liturgy · Gospel of the feast: Lk 1:24–38 · lection 3","Liturgy · Gospel of the day: Mt 24:36–26:2 · lection 102"),tuesday.readings(true));
    }
    @Test public void fixedFestalPeriodsAreCompleteAndBilingual(){
        int[][] cycles={{1,2,6,14},{8,5,6,13},{8,14,15,23},{9,7,8,12},{9,13,14,21},{11,20,21,25},{12,20,25,31}};
        for(int[] f:cycles){
            int month=f[0];
            for(int day=f[1];day<=f[3];day++){
                String uk=LiturgicalCalendar.ordinaryFestalPeriod(month,day,false);
                String en=LiturgicalCalendar.ordinaryFestalPeriod(month,day,true);
                if(day==f[2]||month==1&&day==5||month==12&&day==24){
                    assertEquals("",uk);assertEquals("",en);
                }else{
                    assertTrue(uk.startsWith(day<f[2]?"Передсвято ":day==f[3]?"Віддання ":"Післясвято "));
                    assertTrue(en.startsWith(day<f[2]?"Forefeast of ":day==f[3]?"Leavetaking of ":"Afterfeast of "));
                    assertFalse(en.matches(".*[\\p{IsCyrillic}].*"));
                }
            }
        }
    }

    @Test public void theodosiusKeepsAnnualLocalPairWithoutChangingOtherServices(){
        // UOC-KP 2019 p. 19; the Zhytomyr Menaion instead assigns Heb 335 / Lk 24.
        // These are distinct service witnesses. See audit/lectionary-variants-review-2019.json.
        for(int year:new int[]{2018,2019}) {
            int local=0,ordinary=0;
            for(FixedLectionary.Entry e:FixedLectionary.readings(j(year,2,18),S)){
                if(e.key!=205)continue;
                assertEquals("Heb 7:25-8:2",e.apostle);
                assertEquals("Jn 10:9-16",e.gospel);
                local++;
            }
            for(FixedLectionary.Entry e:FixedLectionary.readings(j(year,1,14),S)){
                if(e.key==101 && "St Basil the Great".equals(e.title(true))){
                    assertEquals("Heb 7:26-8:2",e.apostle);
                    ordinary++;
                }
            }
            assertEquals(1,local);
            assertEquals(1,ordinary);
        }
    }
}
