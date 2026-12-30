package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class HymnCycleTest {
    private static void valid(HymnCycle.Pair p){
        assertNotNull(p);
        assertEquals(p.troparionUk.isEmpty(),p.troparionEn.isEmpty());
        assertEquals(p.kontakionUk.isEmpty(),p.kontakionEn.isEmpty());
        assertTrue(p.troparionUk.isEmpty()?p.troparionTone==0:p.troparionTone>=1&&p.troparionTone<=8);
        assertTrue(p.kontakionUk.isEmpty()?p.kontakionTone==0:p.kontakionTone>=1&&p.kontakionTone<=8);
    }
    @Test public void secondToneFirstIrmosDescribesPowerBeyondArms(){
        assertTrue(HymnCycle.resurrectionIrmos(2,1,false).contains("могутніша за всяку зброю"));
        assertTrue(HymnCycle.resurrectionIrmos(2,1,true).contains("power greater than arms"));
    }
    @Test public void baseTables(){
        for(int t=1;t<=8;t++){
            HymnCycle.Pair p=HymnCycle.resurrection(t);valid(p);
            assertEquals(t,p.troparionTone);assertEquals(t,p.kontakionTone);
        }
        for(int w=0;w<6;w++)for(HymnCycle.Pair p:HymnCycle.weekday(w))valid(p);
        assertEquals(0,HymnCycle.weekday(6).length);
        assertNull(HymnCycle.resurrection(0));assertNull(HymnCycle.resurrection(9));
    }

    @Test public void holyWeekTexts(){
        int[] counts={4,4,4,4,6,8};
        for(boolean en:new boolean[]{false,true}){
            java.util.List<String> outside=new java.util.ArrayList<>();
            assertFalse(HymnCycle.appendHolyWeek(outside,-7,en));
            assertFalse(HymnCycle.appendHolyWeek(outside,0,en));
            assertTrue(outside.isEmpty());
            for(int d=-6;d<=-1;d++){
                java.util.List<String> out=new java.util.ArrayList<>();
                assertTrue(HymnCycle.appendHolyWeek(out,d,en));
                assertEquals(counts[d+6],out.size());
                for(String line:out)assertFalse(line.trim().isEmpty());
            }
        }
    }
    @Test public void festalHymnWindows(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            int y=2026;
            int[][] windows={{1,6,14},{8,6,13},{8,15,23},{9,8,12},{9,14,21},{11,21,25},{12,25,31}};
            for(int[] w:windows){
                int first=s.jdn(y,w[0],w[1]),last=s.jdn(y,w[0],w[2]);
                HymnCycle.Pair p=HymnCycle.fixed(first,s);valid(p);
                assertNull(HymnCycle.afterfeast(first,s));
                for(int j=first+1;j<=last;j++)assertSame(p,HymnCycle.afterfeast(j,s));
                assertNull(HymnCycle.afterfeast(last+1,s));
            }
            int p=s.pascha(y);
            HymnCycle.Pair a=HymnCycle.afterfeast(p+40,s),t=HymnCycle.afterfeast(p+51,s);
            valid(a);valid(t);
            assertEquals("ascension",a.id);assertEquals("pentecost",t.id);
            for(int d=40;d<=47;d++)assertSame(a,HymnCycle.afterfeast(p+d,s));
            for(int d=51;d<=55;d++)assertSame(t,HymnCycle.afterfeast(p+d,s));
            assertNull(HymnCycle.afterfeast(p+48,s));
            assertNull(HymnCycle.afterfeast(p+56,s));
        }
    }
    @Test public void forefeastPropers(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            int y=2026;
            int[] keys={102,103,104,105,324,805,814,907,913,1120,1220,1224};
            for(int k:keys){
                int j=s.jdn(y,k/100,k%100);
                if(LectionaryCycle.deltaToUpcoming(j,s)>=-8||LectionaryCycle.elapsed(j,s)<=7
                        ||k==324&&s==CalendarStyle.REVISED_JULIAN)
                    assertNull(HymnCycle.forefeast(j,s));
                else valid(HymnCycle.forefeast(j,s));
            }
            for(int k:new int[]{106,806,815,908,1225})
                assertNull(HymnCycle.forefeast(s.jdn(y,k/100,k%100),s));
            int f=MeetingCycle.feastDelta(s.jdn(y,2,2),s);
            int d=MeetingCycle.forefeastDelta(f);
            if(f<=-48&&d!=Integer.MIN_VALUE){
                HymnCycle.Pair p=HymnCycle.forefeast(s.pascha(y)+d,s);
                valid(p);assertEquals("pre_meeting",p.id);
            }
            assertNull(HymnCycle.forefeast(s.pascha(y),s));
        }
    }
    @Test public void markChapterHymnDates(){
        // Civil dates. The Annunciation falls on Wednesday of Lent V and on Palm Sunday.
        int[][] examples={{2026,3,23,24},{2038,4,5,6},{2058,4,4,6}};
        for(int[] ex:examples){
            CalendarStyle s=ex[0]==2026?CalendarStyle.REVISED_JULIAN:CalendarStyle.JULIAN;
            int actual=CalendarMath.gregorianToJdn(ex[0],ex[1],ex[2]);
            int fixed=CalendarMath.gregorianToJdn(ex[0],ex[1],ex[3]);
            HymnCycle.Pair pair=HymnCycle.forefeast(actual,s);
            assertNotNull(pair);
            assertEquals("pre_annunciation",pair.id);
            assertNull(HymnCycle.forefeast(fixed,s));
            for(boolean en:new boolean[]{true,false}){
                String t=en?pair.troparionEn:pair.troparionUk;
                assertEquals(1,java.util.Collections.frequency(HymnCycle.notes(actual,s,en),t));
                assertFalse(HymnCycle.notes(fixed,s,en).contains(t));
            }
        }
        for(int key:new int[]{508,521,525}){
            CalendarStyle s=key==508?CalendarStyle.JULIAN:CalendarStyle.REVISED_JULIAN;
            int year=key==525?2031:2034;
            int j=s.jdn(year,5,key%100);
            assertEquals(s.pascha(year)+42,j);
            HymnCycle.Pair ascension=HymnCycle.afterfeast(j-1,s);
            assertEquals("ascension",ascension.id);
            assertSame(ascension,HymnCycle.afterfeast(j+1,s));
            assertNull(HymnCycle.afterfeast(j,s));
            for(boolean en:new boolean[]{true,false}){
                java.util.List<String> notes=HymnCycle.notes(j,s,en);
                assertFalse(notes.contains(en?ascension.troparionEn:ascension.troparionUk));
                assertFalse(notes.contains(en?ascension.kontakionEn:ascension.kontakionUk));
            }
        }
    }
    @Test public void allYearAssignments(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y);
                if(!CalendarMath.supported(p-70)||!CalendarMath.supported(p+56))continue;
                for(int d=-70;d<=-14;d+=7)valid(HymnCycle.movable(p+d,s));
                for(int d:new int[]{14,21,24,28,31,35,42,56})valid(HymnCycle.movable(p+d,s));
                for(int k:new int[]{106,325,806,815,908,914,1121,1225})valid(HymnCycle.fixed(s.jdn(y,k/100,k%100),s));
                for(int d=-6;d<=-1;d++){
                    java.util.List<String> uk=HymnCycle.notes(p+d,s,false),en=HymnCycle.notes(p+d,s,true);
                    assertFalse(uk.isEmpty());assertEquals(uk.size(),en.size());
                    assertFalse(HymnCycle.resurrectionTroparion(p+d,s));
                }
                assertFalse(HymnCycle.notes(p,s,false).isEmpty());
                assertFalse(HymnCycle.notes(p,s,true).isEmpty());
                assertFalse(HymnCycle.resurrectionTroparion(p+7,s));
                assertFalse(HymnCycle.resurrectionTroparion(p+49,s));
                assertFalse(HymnCycle.resurrectionTroparion(p-7,s));
                assertTrue(HymnCycle.notes(p,CalendarStyle.GREGORIAN,false).isEmpty());
            }
        }
    }

    @Test public void resurrectionTheotokia() {
        java.util.Set<String> texts=new java.util.HashSet<>();
        for(int t=1;t<=8;t++){
            for(boolean en:new boolean[]{false,true}){
                String h=HymnCycle.resurrectionTheotokion(t,en);
                assertNotNull(h);
                assertFalse(h.trim().isEmpty());
                assertTrue(texts.add(h));
                java.util.List<String> out=new java.util.ArrayList<>();
                HymnCycle.appendResurrectionTheotokion(out,t,en);
                assertEquals(2,out.size());
                assertTrue(out.get(0).endsWith(" "+t));
                assertEquals(h,out.get(1));
            }
        }
        assertNull(HymnCycle.resurrectionTheotokion(0,false));
        assertNull(HymnCycle.resurrectionTheotokion(9,true));
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            java.util.Set<Integer> ordinaryTones=new java.util.HashSet<>();
            for(int y=2000;y<=2030;y++){
                int p=s.pascha(y);
                for(int d=0;d<=250;d+=7){
                    int j=p+d;
                    for(boolean en:new boolean[]{false,true}){
                        java.util.List<String> out=HymnCycle.notes(j,s,en);
                        String label=en?"Resurrection Theotokion · tone ":"Воскресний богородичний · глас ";
                        int tone=SundayCycle.tone(j,s);
                        boolean present=out.contains(label+tone);
                        if(present){
                            assertTrue(HymnCycle.resurrectionTroparion(j,s));
                            assertTrue(out.contains(HymnCycle.resurrectionTheotokion(tone,en)));
                            assertTrue(MenaionHymns.notes(j,s,en).isEmpty());
                            assertTrue(CommonMenaion.notes(j,s,en).isEmpty());
                            assertTrue(d>56);
                            ordinaryTones.add(tone);
                        }
                        if(d<=56)assertFalse(present);
                    }
                }
            }
            assertEquals(8,ordinaryTones.size());
        }
    }

    @Test public void matinsProkeimena() {
        String[] psalms={"11","7","95","43","9","79","9","145"};
        for(int tone=1;tone<=8;tone++){
            for(boolean en:new boolean[]{false,true}){
                String[] p=HymnCycle.matinsProkeimenon(tone,en);
                assertEquals(3,p.length);
                assertEquals(psalms[tone-1],p[0]);
                assertFalse(p[1].trim().isEmpty());
                assertFalse(p[2].trim().isEmpty());
            }
        }
        assertEquals(0,HymnCycle.matinsProkeimenon(0,false).length);
        assertEquals(0,HymnCycle.matinsProkeimenon(9,true).length);
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            java.util.Set<Integer> seen=new java.util.HashSet<>();
            for(int y=2000;y<=2030;y++){
                int p=s.pascha(y);
                for(int d=0;d<=350;d+=7){
                    int j=p+d;
                    if(j>=s.pascha(y+1))break;
                    boolean expected=HymnCycle.ordinaryMatinsProkeimenon(j,s);
                    int tone=SundayCycle.tone(j,s);
                    for(boolean en:new boolean[]{false,true}){
                        java.util.List<String> out=HymnCycle.notes(j,s,en);
                        String prefix=en?"Matins prokeimenon · tone ":"Прокимен утрені · глас ";
                        assertEquals(expected,out.contains(prefix+tone));
                    }
                    if(expected){
                        assertTrue(d>=63);
                        assertFalse(SundayCycle.majorCollision(j,s));
                        seen.add(tone);
                    }
                    if(d<=56)assertFalse(expected);
                    assertFalse(HymnCycle.ordinaryMatinsProkeimenon(j+1,s));
                    assertFalse(HymnCycle.ordinaryMatinsProkeimenon(j,CalendarStyle.GREGORIAN));
                }
            }
            assertEquals(8,seen.size());
        }
    }

    @Test public void resurrectionHypakoeAndExaposteilaria(){
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> texts=new java.util.HashSet<>();
            for(int tone=1;tone<=8;tone++){
                String h=HymnCycle.hypakoe(tone,en);
                assertNotNull(h);assertFalse(h.trim().isEmpty());assertTrue(texts.add(h));
            }
            for(int n=1;n<=11;n++){
                String h=HymnCycle.exaposteilarion(n,en);
                assertNotNull(h);assertFalse(h.trim().isEmpty());assertTrue(texts.add(h));
                assertFalse(SundayCycle.reference(n,en).isEmpty());
            }
            assertNull(HymnCycle.hypakoe(0,en));assertNull(HymnCycle.hypakoe(9,en));
            assertNull(HymnCycle.exaposteilarion(0,en));assertNull(HymnCycle.exaposteilarion(12,en));
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> tones=new java.util.HashSet<>(),gospels=new java.util.HashSet<>();
                boolean distinct=false;
                for(int y=2000;y<=2030;y++){
                    int p=s.pascha(y);
                    for(int j=p;j<s.pascha(y+1);j+=7){
                        java.util.List<String> a=new java.util.ArrayList<>(),b=new java.util.ArrayList<>();
                        HymnCycle.appendHypakoe(a,j,s,en);
                        HymnCycle.appendExaposteilarion(b,j,s,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,s);
                        assertEquals(ordinary?2:0,a.size());assertEquals(ordinary?4:0,b.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,s),g=SundayCycle.matins(j,s);
                            tones.add(t);gospels.add(g);distinct|=t!=g;
                            assertEquals(HymnCycle.hypakoe(t,en),a.get(1));
                            assertEquals(HymnCycle.exaposteilarion(g,en),b.get(1));
                            assertEquals(HymnCycle.exaposteilarionTheotokion(g,en),b.get(3));
                            java.util.List<String> st=new java.util.ArrayList<>();
                            HymnCycle.appendGospelSticheron(st,j,s,en);
                            assertEquals(2,st.size());
                            assertEquals(HymnCycle.gospelSticheron(g,en),st.get(1));
                            assertTrue(b.get(0).contains(SundayCycle.reference(g,en)));
                            java.util.List<String> notes=HymnCycle.notes(j,s,en);
                            assertTrue(notes.containsAll(a));assertTrue(notes.containsAll(b));
                        }
                    }
                }
                assertEquals(8,tones.size());assertEquals(11,gospels.size());assertTrue(distinct);
            }
        }
    }

    @Test public void completeGospelHymnCycle(){
        int[] tones={1,2,3,4,5,6,7,8,5,6,8};
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> unique=new java.util.HashSet<>();
            for(int n=1;n<=11;n++){
                assertEquals(tones[n-1],HymnCycle.gospelSticheronTone(n));
                String t=HymnCycle.exaposteilarionTheotokion(n,en);
                String st=HymnCycle.gospelSticheron(n,en);
                assertNotNull(t);assertNotNull(st);
                assertFalse(t.trim().isEmpty());assertFalse(st.trim().isEmpty());
                assertTrue(unique.add(t));assertTrue(unique.add(st));
            }
            for(int n:new int[]{0,12}){
                assertNull(HymnCycle.exaposteilarionTheotokion(n,en));
                assertNull(HymnCycle.gospelSticheron(n,en));
                assertEquals(0,HymnCycle.gospelSticheronTone(n));
            }
        }
    }

    @Test public void dogmatikaAndGradualAntiphons(){
        for(boolean en:new boolean[]{false,true}){
            int total=0;
            java.util.Set<String> dogmatika=new java.util.HashSet<>();
            java.util.Set<String> verses=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                String dog=HymnCycle.dogmatikon(t,en);
                assertNotNull(dog);assertFalse(dog.trim().isEmpty());
                assertTrue(dogmatika.add(dog));
                int count=HymnCycle.anabathmoiCount(t);
                assertEquals(t==8?4:3,count);total+=count;
                for(int n=1;n<=count;n++){
                    String[] parts=HymnCycle.anabathmos(t,n,en);
                    assertEquals(3,parts.length);
                    for(String part:parts){assertFalse(part.trim().isEmpty());assertTrue(verses.add(part));}
                    parts[0]="changed";
                    assertNotEquals("changed",HymnCycle.anabathmos(t,n,en)[0]);
                }
                assertEquals(0,HymnCycle.anabathmos(t,count+1,en).length);
                assertEquals(0,HymnCycle.anabathmos(t,0,en).length);
            }
            assertEquals(25,total);assertEquals(75,verses.size());
            for(int t:new int[]{0,9}){
                assertNull(HymnCycle.dogmatikon(t,en));assertEquals(0,HymnCycle.anabathmoiCount(t));
                assertEquals(0,HymnCycle.anabathmos(t,1,en).length);
            }
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> seen=new java.util.HashSet<>();
                for(int y=2000;y<=2030;y++){
                    for(int j=s.pascha(y);j<s.pascha(y+1);j+=7){
                        java.util.List<String> v=new java.util.ArrayList<>(),m=new java.util.ArrayList<>();
                        HymnCycle.appendDogmatikon(v,j,s,en);
                        HymnCycle.appendAnabathmoi(m,j,s,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,s);
                        int t=SundayCycle.tone(j,s);
                        assertEquals(ordinary?2:0,v.size());
                        assertEquals(ordinary?2*HymnCycle.anabathmoiCount(t):0,m.size());
                        if(ordinary){
                            seen.add(t);
                            assertEquals(HymnCycle.dogmatikon(t,en),v.get(1));
                            java.util.List<String> notes=HymnCycle.notes(j,s,en);
                            assertTrue(notes.containsAll(v));assertTrue(notes.containsAll(m));
                        }
                    }
                }
                assertEquals(8,seen.size());
            }
        }
    }

    @Test public void resurrectionIrmoiAndEvlogitaria(){
        int[] odes={1,3,4,5,6,7,8,9};
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> unique=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                for(int ode:odes){
                    String text=HymnCycle.resurrectionIrmos(t,ode,en);
                    assertNotNull(text);assertFalse(text.trim().isEmpty());
                    assertTrue(unique.add(text));
                }
                for(int ode:new int[]{0,2,10})assertNull(HymnCycle.resurrectionIrmos(t,ode,en));
            }
            assertEquals(64,unique.size());
            for(int n=1;n<=6;n++){
                String text=HymnCycle.evlogitarion(n,en);
                assertNotNull(text);assertFalse(text.trim().isEmpty());assertTrue(unique.add(text));
            }
            assertEquals(70,unique.size());
            assertNull(HymnCycle.evlogitarion(0,en));assertNull(HymnCycle.evlogitarion(7,en));
            assertNull(HymnCycle.resurrectionIrmos(0,1,en));
            assertNull(HymnCycle.resurrectionIrmos(9,1,en));
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> seen=new java.util.HashSet<>();
                for(int y=2000;y<=2030;y++){
                    for(int j=s.pascha(y);j<s.pascha(y+1);j+=7){
                        java.util.List<String> a=new java.util.ArrayList<>(),b=new java.util.ArrayList<>();
                        HymnCycle.appendResurrectionIrmoi(a,j,s,en);
                        HymnCycle.appendEvlogitaria(b,j,s,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,s);
                        assertEquals(ordinary?16:0,a.size());
                        assertEquals(ordinary?2:0,b.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,s);seen.add(t);
                            for(int i=0;i<odes.length;i++)
                                assertEquals(HymnCycle.resurrectionIrmos(t,odes[i],en),a.get(2*i+1));
                            for(int n=1;n<=6;n++)assertTrue(b.get(1).contains(HymnCycle.evlogitarion(n,en)));
                            java.util.List<String> notes=HymnCycle.notes(j,s,en);
                            assertTrue(notes.containsAll(a));assertTrue(notes.containsAll(b));
                        }
                    }
                }
                assertEquals(8,seen.size());
            }
        }
    }

    @Test public void apostichaTheotokiaAndFirstKathismaSedalens(){
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> unique=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                String text=HymnCycle.apostichaTheotokion(t,en);
                assertNotNull(text);assertFalse(text.trim().isEmpty());assertTrue(unique.add(text));
                for(int n=1;n<=3;n++){
                    String sedalen=HymnCycle.firstKathismaSedalen(t,n,en);
                    assertNotNull(sedalen);assertFalse(sedalen.trim().isEmpty());assertTrue(unique.add(sedalen));
                }
                assertNull(HymnCycle.firstKathismaSedalen(t,0,en));
                assertNull(HymnCycle.firstKathismaSedalen(t,4,en));
            }
            assertEquals(32,unique.size());
            for(int t:new int[]{0,9}){
                assertNull(HymnCycle.apostichaTheotokion(t,en));
                assertNull(HymnCycle.firstKathismaSedalen(t,1,en));
            }
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> matinsTones=new java.util.HashSet<>(),vespersTones=new java.util.HashSet<>();
                for(int y=2000;y<=2030;y++){
                    for(int j=s.pascha(y);j<s.pascha(y+1);j+=7){
                        java.util.List<String> m=new java.util.ArrayList<>(),v=new java.util.ArrayList<>();
                        HymnCycle.appendFirstKathismaSedalens(m,j,s,en);
                        HymnCycle.appendApostichaTheotokion(v,j,s,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,s);
                        boolean aposticha=ordinary&&MenaionHymns.notes(j,s,en).isEmpty()&&CommonMenaion.notes(j,s,en).isEmpty();
                        assertEquals(ordinary?2:0,m.size());
                        assertEquals(aposticha?2:0,v.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,s);matinsTones.add(t);
                            for(int n=1;n<=3;n++)assertTrue(m.get(1).contains(HymnCycle.firstKathismaSedalen(t,n,en)));
                            assertTrue(HymnCycle.notes(j,s,en).containsAll(m));
                            if(aposticha){
                                vespersTones.add(t);
                                assertEquals(HymnCycle.apostichaTheotokion(t,en),v.get(1));
                                assertTrue(HymnCycle.notes(j,s,en).containsAll(v));
                            }
                        }
                    }
                }
                assertEquals(8,matinsTones.size());assertEquals(8,vespersTones.size());
            }
        }
    }

    @Test public void secondKathismaSedalens(){
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> texts=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                for(int n=1;n<=3;n++){
                    String h=HymnCycle.secondKathismaSedalen(t,n,en);
                    assertNotNull(h);assertFalse(h.trim().isEmpty());assertTrue(texts.add(h));
                }
                assertNull(HymnCycle.secondKathismaSedalen(t,0,en));
                assertNull(HymnCycle.secondKathismaSedalen(t,4,en));
            }
            assertEquals(24,texts.size());
            assertNull(HymnCycle.secondKathismaSedalen(0,1,en));
            assertNull(HymnCycle.secondKathismaSedalen(9,1,en));
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> seen=new java.util.HashSet<>();
                for(int y=2000;y<=2030;y++)for(int j=s.pascha(y);j<s.pascha(y+1);j+=7){
                    java.util.List<String> out=new java.util.ArrayList<>();
                    HymnCycle.appendSecondKathismaSedalens(out,j,s,en);
                    boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,s);
                    assertEquals(ordinary?2:0,out.size());
                    if(ordinary){
                        int t=SundayCycle.tone(j,s);seen.add(t);
                        assertTrue(out.get(1).contains("9:2"));
                        assertEquals(t==8,out.get(1).contains(en?"(standing)":"(стоячи)"));
                        for(int n=1;n<=3;n++)assertTrue(out.get(1).contains(HymnCycle.secondKathismaSedalen(t,n,en)));
                        assertTrue(HymnCycle.notes(j,s,en).containsAll(out));
                    }
                }
                assertEquals(8,seen.size());
            }
        }
    }
    @Test public void festalZadostoyniki(){
        String[] ids={"nativity","theophany","meeting","annunciation","transfiguration","dormition","birth_mary","cross","entrance_mary","palms","ascension","pentecost","pascha","midpentecost","lazarus","holy_thursday","holy_saturday"};
        int[] tones={1,2,3,4,4,1,8,8,4,4,5,4,1,8,8,6,6};
        for(int i=0;i<ids.length;i++){
            HymnCycle.Zadostoynik z=HymnCycle.zadostoynik(ids[i]);
            assertNotNull(z);assertEquals(tones[i],z.tone);
            assertFalse(z.irmosUk.isEmpty());assertFalse(z.irmosEn.isEmpty());
            assertEquals(z.refrainUk.isEmpty(),z.refrainEn.isEmpty());
            for(boolean en:new boolean[]{false,true})assertFalse(z.text(en).trim().isEmpty());
        }
        assertNull(HymnCycle.zadostoynik("unknown"));
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y);
                for(int d=-8;d<=56;d++){
                    int j=p+d;
                    HymnCycle.Zadostoynik z=HymnCycle.festalZadostoynik(j,s);
                    if(d==-3||d==-1){
                        assertNotNull(z);assertEquals(d==-3?"holy_thursday":"holy_saturday",z.id);
                    }else if(LectionaryCycle.fixedKey(j,s)!=325&&HymnCycle.fixed(j,s)==null){
                        String expected=d==-8?"lazarus":d==-7?"palms":d<0?null:
                            d==24||d==31?"midpentecost":d<=38?"pascha":d<=47?"ascension":
                            d>=49&&d<=55?"pentecost":null;
                        if(expected==null)assertNull(z);
                        else{assertNotNull(z);assertEquals(expected,z.id);}
                    }
                    if(z!=null)for(boolean en:new boolean[]{false,true}){
                        java.util.List<String> a=new java.util.ArrayList<>();
                        HymnCycle.appendFestalZadostoynik(a,j,s,en);
                        assertEquals(2,a.size());assertEquals(z.text(en),a.get(1));
                    }
                }
                for(int k:new int[]{106,806,815,908,914,1121,1225}){
                    int j=s.jdn(y,k/100,k%100);
                    if(LectionaryCycle.elapsed(j,s)<=55||LectionaryCycle.deltaToUpcoming(j,s)>=-8)continue;
                    assertNotNull(HymnCycle.festalZadostoynik(j,s));
                }
            }
        }
        int p=CalendarStyle.JULIAN.pascha(2026);
        assertNull(HymnCycle.festalZadostoynik(p,CalendarStyle.GREGORIAN));
        assertEquals("pascha",HymnCycle.festalZadostoynik(p+25,CalendarStyle.JULIAN).id);
        assertEquals("midpentecost",HymnCycle.festalZadostoynik(p+31,CalendarStyle.JULIAN).id);
        assertTrue(HymnCycle.notes(p,CalendarStyle.JULIAN,false).stream().anyMatch(x->x.startsWith("Літургія · задостойник")));
    }

    @Test public void festalMagnifications(){
        String[] ids={"nativity","theophany","meeting","annunciation","palms","antipascha","ascension","pentecost","transfiguration","dormition","birth_mary","cross","entrance_mary"};
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> seen=new java.util.HashSet<>();
            for(String id:ids){
                String h=HymnCycle.festalMagnification(id,en);
                assertNotNull(h);assertFalse(h.trim().isEmpty());assertTrue(seen.add(h));
            }
            assertEquals(13,seen.size());
            assertNull(HymnCycle.festalMagnification("pascha",en));
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                for(int y=1900;y<=2200;y++){
                    int p=s.pascha(y);
                    int[] dates={p-7,p+7,p+39,p+49};
                    String[] expected={"palms","antipascha","ascension","pentecost"};
                    for(int i=0;i<dates.length;i++){
                        int j=dates[i];
                        if(HymnCycle.fixed(j,s)!=null)continue;
                        assertEquals(expected[i],HymnCycle.festalMagnificationId(j,s));
                        java.util.List<String> out=new java.util.ArrayList<>();
                        HymnCycle.appendFestalMagnification(out,j,s,en);
                        assertEquals(2,out.size());assertEquals(HymnCycle.festalMagnification(expected[i],en),out.get(1));
                    }
                    if(HymnCycle.fixed(p,s)==null)assertNull(HymnCycle.festalMagnificationId(p,s));
                    for(int d:new int[]{8,40,50})if(HymnCycle.fixed(p+d,s)==null)
                        assertNull(HymnCycle.festalMagnificationId(p+d,s));
                }
            }
        }
    }

    @Test public void vespersStichera(){
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> seen=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                for(int i=1;i<=7;i++){
                    String h=HymnCycle.vespersSticheron(t,i,en);
                    assertNotNull(h);assertFalse(h.trim().isEmpty());assertTrue(seen.add(h));
                }
                assertNull(HymnCycle.vespersSticheron(t,0,en));
                assertNull(HymnCycle.vespersSticheron(t,8,en));
            }
            assertEquals(56,seen.size());
            assertNull(HymnCycle.vespersSticheron(0,1,en));
            assertNull(HymnCycle.vespersSticheron(9,1,en));
            for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> tones=new java.util.HashSet<>();
                for(int y=2000;y<=2030;y++){
                    for(int j=style.pascha(y);j<style.pascha(y+1);j+=7){
                        java.util.List<String> out=new java.util.ArrayList<>();
                        HymnCycle.appendVespersStichera(out,j,style,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,style);
                        assertEquals(ordinary?4:0,out.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,style);tones.add(t);
                            for(int i=1;i<=7;i++){
                                String hymn=HymnCycle.vespersSticheron(t,i,en);
                                assertTrue(out.get(i<=3?1:3).contains(hymn));
                                assertFalse(out.get(i<=3?3:1).contains(hymn));
                            }
                            assertTrue(HymnCycle.notes(j,style,en).containsAll(out));
                        }
                        java.util.List<String> weekday=new java.util.ArrayList<>();
                        HymnCycle.appendVespersStichera(weekday,j+1,style,en);
                        assertTrue(weekday.isEmpty());
                    }
                }
                assertEquals(8,tones.size());
            }
        }
    }

    @Test public void resurrectionAposticha(){
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> seen=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                for(int i=1;i<=4;i++){
                    String h=HymnCycle.apostichaSticheron(t,i,en);
                    assertNotNull(h);
                    assertFalse(h.trim().isEmpty());
                    assertTrue(seen.add(h));
                }
                assertNull(HymnCycle.apostichaSticheron(t,0,en));
                assertNull(HymnCycle.apostichaSticheron(t,5,en));
            }
            assertEquals(32,seen.size());
            assertNull(HymnCycle.apostichaSticheron(0,1,en));
            assertNull(HymnCycle.apostichaSticheron(9,1,en));
            for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> tones=new java.util.HashSet<>();
                for(int y=2000;y<=2030;y++){
                    for(int j=style.pascha(y);j<style.pascha(y+1);j+=7){
                        java.util.List<String> out=new java.util.ArrayList<>();
                        HymnCycle.appendApostichaStichera(out,j,style,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,style);
                        assertEquals(ordinary?2:0,out.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,style);
                            tones.add(t);
                            String body=out.get(1);
                            int previous=-1;
                            for(int i=1;i<=4;i++){
                                int at=body.indexOf(HymnCycle.apostichaSticheron(t,i,en));
                                assertTrue(at>previous);
                                previous=at;
                            }
                            assertEquals(3,body.split(en?"Verse ":"Стих ",-1).length-1);
                            java.util.List<String> notes=HymnCycle.notes(j,style,en);
                            assertTrue(notes.containsAll(out));
                            java.util.List<String> theotokion=new java.util.ArrayList<>();
                            HymnCycle.appendApostichaTheotokion(theotokion,j,style,en);
                            if(!theotokion.isEmpty()){
                                assertTrue(notes.indexOf(out.get(1))<notes.indexOf(theotokion.get(0)));
                            }
                        }
                        java.util.List<String> weekday=new java.util.ArrayList<>();
                        HymnCycle.appendApostichaStichera(weekday,j+1,style,en);
                        assertTrue(weekday.isEmpty());
                    }
                }
                assertEquals(8,tones.size());
            }
        }
    }

    @Test public void resurrectionPraises(){
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> seen=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                for(int i=1;i<=8;i++){
                    String h=HymnCycle.praisesSticheron(t,i,en);
                    assertNotNull(h);
                    assertFalse(h.trim().isEmpty());
                    assertTrue(seen.add(h));
                }
                assertNull(HymnCycle.praisesSticheron(t,0,en));
                assertNull(HymnCycle.praisesSticheron(t,9,en));
            }
            assertEquals(64,seen.size());
            assertNull(HymnCycle.praisesSticheron(0,1,en));
            assertNull(HymnCycle.praisesSticheron(9,1,en));
            String[] refs={"149:10","150:1","150:2","150:3","150:4","150:5–6","9:33","9:2"};
            for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> tones=new java.util.HashSet<>();
                for(int y=2000;y<=2030;y++){
                    for(int j=style.pascha(y);j<style.pascha(y+1);j+=7){
                        java.util.List<String> out=new java.util.ArrayList<>();
                        HymnCycle.appendPraisesStichera(out,j,style,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,style);
                        assertEquals(ordinary?4:0,out.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,style);
                            tones.add(t);
                            for(int g=0;g<2;g++){
                                String body=out.get(g*2+1);
                                int previous=-1;
                                for(int i=g*4+1;i<=g*4+4;i++){
                                    String ref=(en?"Verse (Ps ":"Стих (Пс. ")+refs[i-1]+"):";
                                    int v=body.indexOf(ref);
                                    int h=body.indexOf(HymnCycle.praisesSticheron(t,i,en));
                                    assertTrue(v>previous);
                                    assertTrue(h>v);
                                    previous=h;
                                    assertFalse(out.get(3-g*2).contains(HymnCycle.praisesSticheron(t,i,en)));
                                }
                            }
                            java.util.List<String> notes=HymnCycle.notes(j,style,en);
                            assertTrue(notes.containsAll(out));
                            java.util.List<String> exa=new java.util.ArrayList<>();
                            java.util.List<String> gospel=new java.util.ArrayList<>();
                            HymnCycle.appendExaposteilarion(exa,j,style,en);
                            HymnCycle.appendGospelSticheron(gospel,j,style,en);
                            assertFalse(exa.isEmpty());
                            assertFalse(gospel.isEmpty());
                            assertTrue(notes.indexOf(exa.get(0))<notes.indexOf(out.get(0)));
                            assertTrue(notes.indexOf(out.get(3))<notes.indexOf(gospel.get(0)));
                        }
                        java.util.List<String> weekday=new java.util.ArrayList<>();
                        HymnCycle.appendPraisesStichera(weekday,j+1,style,en);
                        assertTrue(weekday.isEmpty());
                        java.util.List<String> gregorian=new java.util.ArrayList<>();
                        HymnCycle.appendPraisesStichera(gregorian,j,CalendarStyle.GREGORIAN,en);
                        assertTrue(gregorian.isEmpty());
                    }
                }
                assertEquals(8,tones.size());
            }
        }
    }

    @Test public void resurrectionIkoiAndBeatitudes(){
        for(boolean en:new boolean[]{false,true}){
            java.util.Set<String> seenIkoi=new java.util.HashSet<>();
            java.util.Set<String> seenBeatitudes=new java.util.HashSet<>();
            for(int t=1;t<=8;t++){
                String ikos=HymnCycle.resurrectionIkos(t,en);
                assertNotNull(ikos);assertFalse(ikos.trim().isEmpty());
                assertTrue(seenIkoi.add(ikos));
                for(int n=1;n<=8;n++){
                    String hymn=HymnCycle.beatitudeTroparion(t,n,en);
                    assertNotNull(hymn);assertFalse(hymn.trim().isEmpty());
                    assertTrue(seenBeatitudes.add(hymn));
                }
                assertNull(HymnCycle.beatitudeTroparion(t,0,en));
                assertNull(HymnCycle.beatitudeTroparion(t,9,en));
            }
            assertEquals(8,seenIkoi.size());
            assertEquals(64,seenBeatitudes.size());
            assertNull(HymnCycle.resurrectionIkos(0,en));
            assertNull(HymnCycle.resurrectionIkos(9,en));
            assertNull(HymnCycle.beatitudeTroparion(0,1,en));
            assertNull(HymnCycle.beatitudeTroparion(9,1,en));
            for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                java.util.Set<Integer> tones=new java.util.HashSet<>();
                for(int year=2000;year<=2030;year++){
                    for(int j=style.pascha(year);j<style.pascha(year+1);j+=7){
                        java.util.List<String> ikoi=new java.util.ArrayList<>();
                        java.util.List<String> beatitudes=new java.util.ArrayList<>();
                        HymnCycle.appendResurrectionIkos(ikoi,j,style,en);
                        HymnCycle.appendBeatitudeTroparia(beatitudes,j,style,en);
                        boolean ordinary=HymnCycle.ordinaryMatinsProkeimenon(j,style);
                        assertEquals(ordinary?2:0,ikoi.size());
                        assertEquals(ordinary?2:0,beatitudes.size());
                        if(ordinary){
                            int t=SundayCycle.tone(j,style);
                            tones.add(t);
                            assertTrue(ikoi.get(1).contains(HymnCycle.resurrectionIkos(t,en)));
                            HymnCycle.Pair pair=HymnCycle.resurrection(t);
                            assertTrue(ikoi.get(1).startsWith(en?pair.kontakionEn:pair.kontakionUk));
                            String body=beatitudes.get(1);
                            int previous=-1;
                            for(int n=1;n<=8;n++){
                                int pos=body.indexOf(HymnCycle.beatitudeTroparion(t,n,en));
                                assertTrue(pos>previous);
                                previous=pos;
                            }
                            assertTrue(body.contains((en?"Glory (Triadikon): ":"Слава (троїчний): ")+HymnCycle.beatitudeTroparion(t,7,en)));
                            assertTrue(body.contains((en?"Now and ever (Theotokion): ":"І нині (богородичний): ")+HymnCycle.beatitudeTroparion(t,8,en)));
                            java.util.List<String> notes=HymnCycle.notes(j,style,en);
                            assertTrue(notes.containsAll(ikoi));
                            assertTrue(notes.containsAll(beatitudes));
                            assertEquals(notes.indexOf(HymnCycle.resurrectionIrmos(t,6,en))+1,notes.indexOf(ikoi.get(0)));
                            assertTrue(notes.indexOf(ikoi.get(1))<notes.indexOf(HymnCycle.resurrectionIrmos(t,7,en)));
                            java.util.List<String> gospel=new java.util.ArrayList<>();
                            HymnCycle.appendGospelSticheron(gospel,j,style,en);
                            assertFalse(gospel.isEmpty());
                            assertTrue(notes.indexOf(gospel.get(1))<notes.indexOf(beatitudes.get(0)));
                        }
                        for(CalendarStyle excluded:new CalendarStyle[]{style,CalendarStyle.GREGORIAN}){
                            java.util.List<String> omitted=new java.util.ArrayList<>();
                            int day=excluded==style?j+1:j;
                            HymnCycle.appendResurrectionIkos(omitted,day,excluded,en);
                            HymnCycle.appendBeatitudeTroparia(omitted,day,excluded,en);
                            assertTrue(omitted.isEmpty());
                        }
                    }
                }
                assertEquals(8,tones.size());
            }
        }
    }
}
