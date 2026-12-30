package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

public class KatavasiaCycleTest {
    @Test public void nativityOdeFourAddressesChrist(){
        for(boolean en:new boolean[]{false,true}){
            String first=KatavasiaCycle.text(KatavasiaCycle.Cycle.NATIVITY,4,en);
            String both=KatavasiaCycle.text(KatavasiaCycle.Cycle.NATIVITY_BOTH,4,en);
            assertTrue(first.contains(en?"you came, O Praised One":"Ти прийшов, Всехвальний"));
            assertTrue(first.contains(en?"mountain shaded by thick woods":"гори, осіненої густим лісом"));
            assertTrue(first.contains(en?"you sprang from the Virgin":"Ти проріс від Діви"));
            assertTrue(both.startsWith(first+"\n\n"));
        }
    }
    @Test public void textSets(){
        int[] odes={1,3,4,5,6,7,8,9};
        for(boolean en:new boolean[]{false,true}){
            Set<String> seen=new HashSet<>();
            for(KatavasiaCycle.Cycle c:new KatavasiaCycle.Cycle[]{
                KatavasiaCycle.Cycle.COMMON,KatavasiaCycle.Cycle.PASCHA,
                KatavasiaCycle.Cycle.CROSS,KatavasiaCycle.Cycle.NATIVITY,
                KatavasiaCycle.Cycle.THEOPHANY,KatavasiaCycle.Cycle.MEETING,
                KatavasiaCycle.Cycle.TRANSFIGURATION,KatavasiaCycle.Cycle.DORMITION,
                KatavasiaCycle.Cycle.NATIVITY_SECOND,KatavasiaCycle.Cycle.THEOPHANY_SECOND,
                KatavasiaCycle.Cycle.BLIND_ASCENSION,KatavasiaCycle.Cycle.ASCENSION_PENTECOST,
                KatavasiaCycle.Cycle.MIDPENTECOST,KatavasiaCycle.Cycle.MEATFARE,
                KatavasiaCycle.Cycle.CHEESEFARE,KatavasiaCycle.Cycle.PRODIGAL,
                KatavasiaCycle.Cycle.PALM_SUNDAY,KatavasiaCycle.Cycle.HOLY_SATURDAY}){
                for(int ode:odes){
                    String t=KatavasiaCycle.text(c,ode,en);
                    assertNotNull(t);assertFalse(t.trim().isEmpty());
                    assertTrue(seen.add(t));
                }
                for(int ode:new int[]{0,2,10})assertNull(KatavasiaCycle.text(c,ode,en));
            }
            assertEquals(144,seen.size());
            assertNull(KatavasiaCycle.text(KatavasiaCycle.Cycle.TRIODION,1,en));
        }
    }
    @Test public void fixedFeastsAndPaschalSequence(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y);
                int[] offsets={0,7,14,21,24,28,31,35,38,39,42,47,48,49,55,56};
                KatavasiaCycle.Cycle[] expect={
                    KatavasiaCycle.Cycle.PASCHA,KatavasiaCycle.Cycle.PASCHA,
                    KatavasiaCycle.Cycle.PASCHA,KatavasiaCycle.Cycle.PASCHA,
                    KatavasiaCycle.Cycle.MIDPENTECOST,KatavasiaCycle.Cycle.PASCHA,
                    KatavasiaCycle.Cycle.MIDPENTECOST,KatavasiaCycle.Cycle.BLIND_ASCENSION,
                    KatavasiaCycle.Cycle.BLIND_ASCENSION,KatavasiaCycle.Cycle.ASCENSION_PENTECOST,
                    KatavasiaCycle.Cycle.ASCENSION_PENTECOST,KatavasiaCycle.Cycle.ASCENSION_PENTECOST,
                    KatavasiaCycle.Cycle.MEMORIAL,KatavasiaCycle.Cycle.ASCENSION_PENTECOST,
                    KatavasiaCycle.Cycle.ASCENSION_PENTECOST,KatavasiaCycle.Cycle.COMMON};
                for(int i=0;i<offsets.length;i++){
                    int j=p+offsets[i];
                    if(HymnCycle.fixed(j,s)!=null||LectionaryCycle.fixedKey(j,s)==325)continue;
                    assertEquals("Paschal offset "+offsets[i]+" year "+y,expect[i],KatavasiaCycle.cycle(j,s));
                }
                int[] keys={101,106,114,806,813,815,823,908,914,921,1121,1205,1225,1231};
                KatavasiaCycle.Cycle[] fixed={
                    KatavasiaCycle.Cycle.THEOPHANY_BOTH,KatavasiaCycle.Cycle.THEOPHANY_BOTH,
                    KatavasiaCycle.Cycle.THEOPHANY,KatavasiaCycle.Cycle.CROSS,
                    KatavasiaCycle.Cycle.CROSS,KatavasiaCycle.Cycle.DORMITION,
                    KatavasiaCycle.Cycle.DORMITION,KatavasiaCycle.Cycle.CROSS,
                    KatavasiaCycle.Cycle.CROSS,KatavasiaCycle.Cycle.CROSS,
                    KatavasiaCycle.Cycle.NATIVITY,KatavasiaCycle.Cycle.NATIVITY_SECOND,
                    KatavasiaCycle.Cycle.NATIVITY_BOTH,KatavasiaCycle.Cycle.NATIVITY};
                for(int i=0;i<keys.length;i++){
                    int j=s.jdn(y,keys[i]/100,keys[i]%100);
                    int e=LectionaryCycle.elapsed(j,s),d=LectionaryCycle.deltaToUpcoming(j,s);
                    if(e<=56||d>=-70)continue;
                    assertEquals("Fixed "+keys[i]+" year "+y,fixed[i],KatavasiaCycle.cycle(j,s));
                }
            }
        }
    }
    @Test public void ordinaryWeekdaysAndIntegration(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y);
                for(int j=p;j<s.pascha(y+1);j+=7){
                    for(boolean en:new boolean[]{false,true}){
                        java.util.List<String> a=KatavasiaCycle.notes(j,s,en);
                        assertTrue(HymnCycle.notes(j,s,en).containsAll(a));
                        for(String line:a)assertFalse(line.trim().isEmpty());
                    }
                }
                int j=s.jdn(y,7,10);
                if(Math.floorMod(j,7)!=6&&LectionaryCycle.elapsed(j,s)>56)
                    assertNull(KatavasiaCycle.cycle(j,s));
            }
        }
        int p=CalendarStyle.JULIAN.pascha(2026);
        assertNull(KatavasiaCycle.cycle(p,CalendarStyle.GREGORIAN));
    }

    @Test public void summerFeastBoundaries(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                for(int day=1;day<=31;day++){
                    int j=s.jdn(y,8,day);
                    if(!KatavasiaCycle.fullFestalMatins(j,s)||LectionaryCycle.elapsed(j,s)<=55
                       ||LectionaryCycle.deltaToUpcoming(j,s)>=-70)continue;
                    KatavasiaCycle.Cycle expected=day<=6||day==13||day>=24?
                        KatavasiaCycle.Cycle.CROSS:day<=12?
                        KatavasiaCycle.Cycle.TRANSFIGURATION:KatavasiaCycle.Cycle.DORMITION;
                    assertEquals("August "+day+" year "+y,expected,KatavasiaCycle.cycle(j,s));
                    for(boolean en:new boolean[]{false,true}){
                        java.util.List<String> notes=KatavasiaCycle.notes(j,s,en);
                        assertEquals(2,notes.size());
                        for(int ode:KatavasiaCycle.ODES)
                            assertTrue(notes.get(1).contains(KatavasiaCycle.text(expected,ode,en)));
                    }
                }
            }
        }
    }

    @Test public void twoCanonsInOdeOrder(){
        for(boolean en:new boolean[]{false,true}){
            for(int ode:KatavasiaCycle.ODES){
                assertEquals(KatavasiaCycle.text(KatavasiaCycle.Cycle.NATIVITY,ode,en)+"\n\n"+
                    KatavasiaCycle.text(KatavasiaCycle.Cycle.NATIVITY_SECOND,ode,en),
                    KatavasiaCycle.text(KatavasiaCycle.Cycle.NATIVITY_BOTH,ode,en));
                assertEquals(KatavasiaCycle.text(KatavasiaCycle.Cycle.THEOPHANY,ode,en)+"\n\n"+
                    KatavasiaCycle.text(KatavasiaCycle.Cycle.THEOPHANY_SECOND,ode,en),
                    KatavasiaCycle.text(KatavasiaCycle.Cycle.THEOPHANY_BOTH,ode,en));
            }
            assertNull(KatavasiaCycle.text(KatavasiaCycle.Cycle.NATIVITY_BOTH,2,en));
            assertNull(KatavasiaCycle.text(KatavasiaCycle.Cycle.THEOPHANY_BOTH,2,en));
        }
    }

    @Test public void lentenTriodionKatavasias(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y);
                int[] offsets={-63,-56,-49,-7,-1};
                KatavasiaCycle.Cycle[] expected={KatavasiaCycle.Cycle.PRODIGAL,KatavasiaCycle.Cycle.MEATFARE,
                    KatavasiaCycle.Cycle.CHEESEFARE,KatavasiaCycle.Cycle.PALM_SUNDAY,KatavasiaCycle.Cycle.HOLY_SATURDAY};
                for(int i=0;i<offsets.length;i++){
                    int j=p+offsets[i],k=LectionaryCycle.fixedKey(j,s);
                    if(k==325)continue;
                    int f=MeetingCycle.feastDelta(j,s);
                    boolean meetingService=f<=-48&&j==s.pascha(s.date(j)[0])+MeetingCycle.serviceDelta(f);
                    boolean meetingSeason=k>=115&&k<=209&&f<=-48&&j<=s.pascha(s.date(j)[0])+MeetingCycle.endDelta(f);
                    KatavasiaCycle.Cycle want=expected[i];
                    if(i==1&&meetingService)want=KatavasiaCycle.Cycle.MEETING;
                    if((i==0||i==2)&&meetingSeason)want=KatavasiaCycle.Cycle.MEETING;
                    assertEquals("offset "+offsets[i]+" year "+y,want,KatavasiaCycle.cycle(j,s));
                    for(boolean en:new boolean[]{false,true}){
                        java.util.List<String> notes=KatavasiaCycle.notes(j,s,en);
                        assertEquals(2,notes.size());
                        for(int ode:KatavasiaCycle.ODES)
                            assertTrue(notes.get(1).contains(KatavasiaCycle.text(want,ode,en)));
                    }
                }
            }
        }
    }

    @Test public void holyWeekAndCrossVenerationOdes(){
        int[] offsets={-28,-6,-5,-4,-3,-2};
        int[][] odes={{1,3,4,5,6,7,8,9},{1,8,9},{8,9},{3,8,9},{1,3,4,5,6,7,8,9},{5,8,9}};
        KatavasiaCycle.Cycle[] cycles={KatavasiaCycle.Cycle.LENT_CROSS,KatavasiaCycle.Cycle.HOLY_MONDAY,
            KatavasiaCycle.Cycle.HOLY_TUESDAY,KatavasiaCycle.Cycle.HOLY_WEDNESDAY,
            KatavasiaCycle.Cycle.HOLY_THURSDAY,KatavasiaCycle.Cycle.HOLY_FRIDAY};
        for(boolean en:new boolean[]{false,true}){
            int total=0;
            for(int i=0;i<cycles.length;i++){
                Set<Integer> expected=new HashSet<>();
                for(int ode:odes[i])expected.add(ode);
                for(int ode=0;ode<=10;ode++){
                    String t=KatavasiaCycle.text(cycles[i],ode,en);
                    if(expected.contains(ode)){assertNotNull(t);assertFalse(t.trim().isEmpty());total++;}
                    else assertNull(t);
                }
                for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                    for(int y=1900;y<=2200;y++){
                        int j=style.pascha(y)+offsets[i];
                        if(LectionaryCycle.fixedKey(j,style)==325)continue;
                        assertEquals(cycles[i],KatavasiaCycle.cycle(j,style));
                        java.util.List<String> a=KatavasiaCycle.notes(j,style,en);
                        assertEquals(2,a.size());
                        for(int ode=1;ode<=9;ode++){
                            String marker=(en?"Ode ":"Пісня ")+ode+". ";
                            assertEquals(expected.contains(ode),a.get(1).contains(marker));
                        }
                        assertTrue(HymnCycle.notes(j,style,en).containsAll(a));
                    }
                }
            }
            assertEquals(27,total);
        }
    }

    @Test public void orthodoxyLazarusAndUniversalMemorialSaturdays(){
        for(boolean en:new boolean[]{false,true}){
            for(int ode=1;ode<=9;ode++){
                assertNotNull(KatavasiaCycle.text(KatavasiaCycle.Cycle.MEMORIAL,ode,en));
                assertEquals(HymnCycle.resurrectionIrmos(4,ode,en),
                    KatavasiaCycle.text(KatavasiaCycle.Cycle.ORTHODOXY,ode,en));
                if(ode==2)assertNull(KatavasiaCycle.text(KatavasiaCycle.Cycle.LAZARUS,ode,en));
                else assertNotNull(KatavasiaCycle.text(KatavasiaCycle.Cycle.LAZARUS,ode,en));
            }
            for(int ode:new int[]{4,5,6})assertEquals(HymnCycle.resurrectionIrmos(8,ode,en),
                KatavasiaCycle.text(KatavasiaCycle.Cycle.LAZARUS,ode,en));
            for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                for(int y=1900;y<=2200;y++){
                    int p=style.pascha(y);
                    int[] offsets={-57,-42,-8,48};
                    KatavasiaCycle.Cycle[] expected={KatavasiaCycle.Cycle.MEMORIAL,KatavasiaCycle.Cycle.ORTHODOXY,
                        KatavasiaCycle.Cycle.LAZARUS,KatavasiaCycle.Cycle.MEMORIAL};
                    for(int i=0;i<offsets.length;i++){
                        int j=p+offsets[i];
                        if(LectionaryCycle.fixedKey(j,style)==325||HymnCycle.fixed(j,style)!=null)continue;
                        assertEquals("offset "+offsets[i]+" year "+y,expected[i],KatavasiaCycle.cycle(j,style));
                        java.util.List<String> a=KatavasiaCycle.notes(j,style,en);
                        assertEquals(2,a.size());
                        for(int ode=1;ode<=9;ode++){
                            String t=KatavasiaCycle.text(expected[i],ode,en);
                            assertEquals(t!=null,a.get(1).contains((en?"Ode ":"Пісня ")+ode+". "));
                            if(t!=null)assertTrue(a.get(1).contains(t));
                        }
                        assertTrue(HymnCycle.notes(j,style,en).containsAll(a));
                    }
                }
            }
        }
    }
}
