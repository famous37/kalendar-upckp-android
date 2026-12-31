package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class LectionaryCycleTest {
    @Test public void paschaExcludesUnappointedMenaionButNotAnnunciation(){
        CalendarStyle revised=CalendarStyle.REVISED_JULIAN;
        for(int year:new int[]{2027,2032,2038}){
            int pascha=revised.pascha(year);
            assertTrue(LectionaryCycle.paschaExcludesFixedService(pascha,revised));
            assertNull(ServiceRank.serviceRank(pascha,revised));
            assertFalse(FixedLectionary.readings(pascha,revised).isEmpty()); // preserved index
            assertFalse(LectionaryCycle.paschaExcludesFixedService(pascha-1,revised));
            assertFalse(LectionaryCycle.paschaExcludesFixedService(pascha+1,revised));
        }
        int mark=revised.pascha(2038);
        assertTrue(MenaionHymns.notes(mark,revised,true).stream().anyMatch(x->x.contains("Evangelist Mark")));
        assertTrue(MenaionHymns.serviceNotes(mark,revised,true).isEmpty());
        CalendarStyle julian=CalendarStyle.JULIAN;
        int found=0;
        for(int y=1900;y<=2200;y++){
            int p=julian.pascha(y);
            if(LectionaryCycle.fixedKey(p,julian)==325){
                assertFalse(LectionaryCycle.paschaExcludesFixedService(p,julian));
                assertNotNull(AnnunciationPaschal.of(p,julian));
                found++;
            }
        }
        assertTrue(found>0);
    }
    @Test public void allYearsAndCalendarStyles(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y),start=LectionaryCycle.lukeStart(p,s);
                assertEquals(0,LectionaryCycle.elapsed(p,s));
                assertEquals(7,LectionaryCycle.elapsed(p+7,s));
                assertEquals(-70,LectionaryCycle.triodionDelta(p-70,s));
                assertEquals(-1,LectionaryCycle.triodionDelta(p-1,s));
                assertEquals(0,LectionaryCycle.apostleIndex(p+50,s));
                assertEquals(119,LectionaryCycle.gospelIndex(start,s));
                assertEquals(0,Math.floorMod(start,7));
                assertTrue(start>s.jdn(y,9,14));
                assertTrue(start<=s.jdn(y,9,14)+8);
                assertNotNull(LectionaryCycle.fixedFeast(s.jdn(y,12,25),s));
            }
        }
    }
    @Test public void boundsAndTranslation(){
        assertTrue(LectionaryCycle.validOrdinary(223));
        assertTrue(LectionaryCycle.validOrdinary(224));
        assertTrue(LectionaryCycle.validOrdinary(229));
        assertFalse(LectionaryCycle.validOrdinary(230));
        assertFalse(LectionaryCycle.validOrdinary(-1));
        assertEquals("1 Кор. 1:1–9",LectionaryCycle.localize("1Cor 1:1-9",false));
        assertEquals("1 Cor 1:1–9",LectionaryCycle.localize("1Cor 1:1-9",true));
    }
    @Test public void weekendRulesAcrossYearBoundaries(){
        CalendarStyle s=CalendarStyle.JULIAN;
        for(int y=1900;y<=2200;y++){
            int nat=s.jdn(y,12,25),cross=s.jdn(y,9,14),theo=s.jdn(y,1,6);
            assertTrue(LectionaryCycle.festalWeekends(LectionaryCycle.before(nat,6)-7,s).stream().anyMatch(x->x[3].equals("Lk 14:16-24")));
            assertTrue(LectionaryCycle.festalWeekends(LectionaryCycle.after(cross,5),s).stream().anyMatch(x->x[3].equals("Jn 8:21-30")));
            assertTrue(LectionaryCycle.festalWeekends(LectionaryCycle.before(theo,6),s).stream().anyMatch(x->x[3].equals("Mk 1:1-8")));
        }
        assertEquals(12,LectionaryCycle.passionGospels().length);
        assertEquals("Rom 13:12-14:4",LectionaryCycle.fixedFeast(s.jdn(2027,6,24),s)[0]);
    }
    @Test public void preTriodionAndWeekdayAlignment(){
        int repeats=0,autumnRepeats=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++){
                int p=s.pascha(y),publican=p-70;
                assertEquals(-77,LectionaryCycle.triodionDelta(p-77,s));
                assertEquals(229,LectionaryCycle.apostleIndex(publican-1,s));
                assertEquals(229,LectionaryCycle.gospelIndex(publican-1,s));
                for(int j=publican-42;j<publican;j++){
                    for(boolean gospel:new boolean[]{false,true}){
                        if(LectionaryCycle.winterWeekdayRepeat(j,s,gospel)){
                            int index=gospel?LectionaryCycle.gospelIndex(j,s):LectionaryCycle.apostleIndex(j,s);
                            assertTrue(LectionaryCycle.validOrdinary(index));
                            assertEquals(Math.floorMod(j,7),Math.floorMod(index,7));
                            repeats++;
                        }
                    }
                }
                int start=LectionaryCycle.lukeStart(p,s);
                for(int j=p+50+119;j<start;j++){
                    int index=LectionaryCycle.gospelIndex(j,s);
                    if(LectionaryCycle.autumnWeekendReplacement(j,s))assertEquals(-1,index);
                    else {
                        int expected=119-(start-j);
                        assertEquals(expected>=105&&expected<119?expected:-1,index);
                        if(index>=0){
                            assertEquals(Math.floorMod(j,7),index%7);
                            autumnRepeats++;
                        }
                    }
                }
            }
        }
        assertTrue(repeats>0);
        assertTrue(autumnRepeats>0);
    }
    @Test public void winterWeekdayStartAllYears(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int feast=s.jdn(y,1,6),w=Math.floorMod(feast,7);
                int expected=feast+(w==6||w==0?1:7-w);
                assertEquals(expected,LectionaryCycle.winterWeekdayStart(feast,s));
                for(boolean gospel:new boolean[]{false,true}){
                    assertFalse(LectionaryCycle.winterWeekdayRepeat(expected-1,s,gospel));
                    if(expected<s.pascha(y)-70&&LectionaryCycle.validOrdinary(230+expected-(s.pascha(y)-70)))
                        assertTrue(LectionaryCycle.winterWeekdayRepeat(expected,s,gospel));
                }
            }
        }
        CalendarStyle s=CalendarStyle.JULIAN;
        assertEquals(CalendarMath.gregorianToJdn(2009,1,20),LectionaryCycle.winterWeekdayStart(s.jdn(2009,1,6),s));
        assertEquals(CalendarMath.gregorianToJdn(2031,1,20),LectionaryCycle.winterWeekdayStart(s.jdn(2031,1,6),s));
    }
    @Test public void unifiedWinterWeekdaysAndExtraCrossWeekends(){
        int winterDays=0,extraWeekends=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y),publican=p-70;
                int feast=s.jdn(y,1,6),start=LectionaryCycle.winterWeekdayStart(feast,s);
                for(int j=start;j<publican;j++){
                    if(Math.floorMod(j,7)>=5)continue;
                    int expected=230+j-publican;
                    if(!LectionaryCycle.validOrdinary(expected))continue;
                    assertTrue(LectionaryCycle.winterWeekdayRepeat(j,s,false));
                    assertTrue(LectionaryCycle.winterWeekdayRepeat(j,s,true));
                    assertEquals(expected,LectionaryCycle.apostleIndex(j,s));
                    assertEquals(expected,LectionaryCycle.gospelIndex(j,s));
                    assertEquals(Math.floorMod(j,7),expected%7);
                    winterDays++;
                }
                int cross=s.jdn(y,9,14);
                for(int j=cross-7;j<=cross+7;j++){
                    if(!LectionaryCycle.autumnWeekendReplacement(j,s))continue;
                    assertTrue(Math.floorMod(j,7)>=5);
                    assertTrue(LectionaryCycle.replacesOrdinaryLiturgy(j,s));
                    assertFalse(LectionaryCycle.festalWeekends(j,s).isEmpty());
                    extraWeekends++;
                }
            }
        }
        assertTrue(winterDays>0);
        assertTrue(extraWeekends>0);
    }
    @Test public void forefathersReadingExchange(){
        int exchanges=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int nat=s.jdn(y,12,25),f=LectionaryCycle.before(nat,6)-7;
                for(boolean gospel:new boolean[]{false,true}){
                    int raw=gospel?LectionaryCycle.rawGospelIndex(f,s):LectionaryCycle.rawApostleIndex(f,s);
                    int proper=(gospel?27:28)*7+6;
                    if(!LectionaryCycle.validOrdinary(raw)||raw%7!=6)continue;
                    assertEquals(proper,LectionaryCycle.forefathersExchange(f,s,raw,gospel));
                    int other=f+proper-raw;
                    assertEquals(proper,gospel?LectionaryCycle.rawGospelIndex(other,s):LectionaryCycle.rawApostleIndex(other,s));
                    assertEquals(raw,LectionaryCycle.forefathersExchange(other,s,proper,gospel));
                    if(raw!=proper)exchanges++;
                }
            }
        }
        assertTrue(exchanges>0);
    }
    @Test public void adjacentFeastTransfersAllYears(){
        int monday=0,other=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                for(int k:new int[]{101,624,629,815,829,908,1001,1121}){
                    int j=s.jdn(y,k/100,k%100);
                    if(!CalendarMath.supported(j))continue;
                    int target=LectionaryCycle.ordinaryTransferTarget(j,s);
                    if(Math.floorMod(j,7)==6)assertEquals(Integer.MIN_VALUE,target);
                    if(target==Integer.MIN_VALUE)continue;
                    assertTrue(LectionaryCycle.replacesOrdinaryLiturgy(j,s));
                    assertFalse(LectionaryCycle.replacesOrdinaryLiturgy(target,s));
                    assertEquals(j+(Math.floorMod(j,7)==0?1:-1),target);
                    assertTrue(java.util.Arrays.stream(LectionaryCycle.ordinaryTransferSources(target,s)).anyMatch(v->v==j));
                    if(target>j)monday++;else other++;
                }
            }
        }
        assertTrue(monday>0);
        assertTrue(other>0);
        CalendarStyle s=CalendarStyle.JULIAN;
        int birth=s.jdn(2008,6,24);
        assertEquals(birth+1,LectionaryCycle.ordinaryTransferTarget(birth,s));
        int dormition=s.jdn(2025,8,15);
        assertEquals(dormition-1,LectionaryCycle.ordinaryTransferTarget(dormition,s));
    }
    @Test public void suppressedSaturdayIsConsumedOnlyByARealTransfer(){
        int transferred=0,blocked=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1900;y<=2200;y++)for(int key:new int[]{101,106,624,629,806,815,829,908,914,1001,1121,1225}){
                int j=s.jdn(y,key/100,key%100);
                if(Math.floorMod(j,7)!=5)continue;
                int ai=LectionaryCycle.apostleIndex(j,s),gi=LectionaryCycle.gospelIndex(j,s);
                int target=LectionaryCycle.ordinaryTransferTargetForIndices(j,s,ai,gi);
                assertEquals(LectionaryCycle.ordinaryTransferTarget(j,s),target);
                assertEquals(Integer.MIN_VALUE,LectionaryCycle.ordinaryTransferTargetForIndices(j,s,-1,gi));
                assertEquals(Integer.MIN_VALUE,LectionaryCycle.ordinaryTransferTargetForIndices(j,s,ai,-1));
                if(target==Integer.MIN_VALUE)blocked++;
                else{
                    assertEquals(j-1,target);
                    assertFalse(LectionaryCycle.replacesOrdinaryLiturgy(target,s));
                    assertTrue(java.util.Arrays.stream(LectionaryCycle.ordinaryTransferSources(target,s)).anyMatch(x->x==j));
                    transferred++;
                }
            }
        }
        assertTrue(transferred>0);
        assertTrue(blocked>0);
    }
    @Test public void nativitySaturdayReadingExchange(){
        int checked=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int nat=s.jdn(y,12,25),sat=LectionaryCycle.nativitySaturday(nat);
                assertEquals(5,Math.floorMod(sat,7));
                assertTrue(sat<nat-1&&sat>=nat-8);
                assertTrue(LectionaryCycle.replacesOrdinaryLiturgy(sat,s));
                assertTrue(LectionaryCycle.festalWeekends(sat,s).stream().anyMatch(x->x[3].equals("Lk 13:18-29")));
                for(boolean gospel:new boolean[]{false,true}){
                    int raw=gospel?LectionaryCycle.rawGospelIndex(sat,s):LectionaryCycle.rawApostleIndex(sat,s);
                    int proper=(gospel?28:25)*7+5;
                    if(!LectionaryCycle.validOrdinary(raw)||raw%7!=5)continue;
                    assertEquals(proper,LectionaryCycle.nativitySaturdayExchange(sat,s,raw,gospel));
                    int other=sat+proper-raw;
                    if((gospel?LectionaryCycle.rawGospelIndex(other,s):LectionaryCycle.rawApostleIndex(other,s))==proper){
                        assertEquals(raw,LectionaryCycle.nativitySaturdayExchange(other,s,proper,gospel));
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked>0);
    }
    @Test public void lordFeastAdjacentTransfers(){
        CalendarStyle s=CalendarStyle.JULIAN;
        int transfiguration=s.jdn(2025,8,6);
        assertEquals(transfiguration-1,LectionaryCycle.ordinaryTransferTarget(transfiguration,s));
        for(int y=1900;y<=2200;y++){
            for(int key:new int[]{106,806,914,1225}){
                int j=s.jdn(y,key/100,key%100);
                assertEquals(Math.floorMod(j,7)!=6,LectionaryCycle.ordinaryTransferFeast(j,s));
            }
        }
    }
    @Test public void winterWeekendsHaveCompleteNonRepeatingPairs(){
        int checked=0,recovered=0;
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int end=s.pascha(y)-70;
                int start=LectionaryCycle.afterTheophanySunday(end-1,s)+1;
                java.util.Set<Integer> a=new java.util.HashSet<>(),g=new java.util.HashSet<>();
                for(int j=start;j<end-1;j++){
                    if(!CalendarMath.supported(j)||Math.floorMod(j,7)<5)continue;
                    int[] pair=LectionaryCycle.winterWeekendPair(j,s);
                    if(pair==null)continue;
                    assertEquals(LectionaryCycle.validOrdinary(pair[0]),LectionaryCycle.validOrdinary(pair[1]));
                    assertEquals(pair[0],LectionaryCycle.apostleIndex(j,s));
                    assertEquals(pair[1],LectionaryCycle.gospelIndex(j,s));
                    if(pair[0]<0)continue;
                    assertEquals(Math.floorMod(j,7),pair[0]%7);
                    assertEquals(Math.floorMod(j,7),pair[1]%7);
                    assertTrue(a.add(pair[0]));assertTrue(g.add(pair[1]));
                    assertNotEquals(223,pair[0]);assertNotEquals(223,pair[1]);
                    assertNotEquals(229,pair[0]);assertNotEquals(229,pair[1]);
                    checked++;
                    if(!LectionaryCycle.validOrdinary(LectionaryCycle.rawApostleIndex(j,s))||!LectionaryCycle.validOrdinary(LectionaryCycle.rawGospelIndex(j,s)))recovered++;
                }
            }
        }
        assertTrue(checked>0);assertTrue(recovered>0);
    }
    @Test public void completeUkrainianHolySaturdayReference(){
        String ref="Dan 3:1-23 (LXX), Song of the Three Holy Children";
        assertEquals("Дан. 3:1–23 (Септуагінта), Пісня трьох отроків",LectionaryCycle.localize(ref,false));
        assertEquals("Dan 3:1–23 (LXX), Song of the Three Holy Children",LectionaryCycle.localize(ref,true));
    }
    @Test public void previousYearCycleInJanuary(){
        CalendarStyle s=CalendarStyle.JULIAN;
        int j=CalendarMath.gregorianToJdn(2027,1,4);
        assertEquals(j-s.pascha(2026),LectionaryCycle.elapsed(j,s));
        assertTrue(LectionaryCycle.winterAdjustment(j,s));
    }
    @Test public void fixedReadingsFollowSeasonalAppointment(){
        for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
            for(int y=1;y<=9999;y++){
                int p=s.pascha(y);
                for(int d:new int[]{-53,-51,-2,-6,-5,-4,-42,-35,-28,-21,-14,-7,0,49}){
                    int j=p+d;
                    if(!CalendarMath.supported(j))continue;
                    LectionaryCycle.SeasonalLiturgy kind=LectionaryCycle.seasonalLiturgy(j,s);
                    LectionaryCycle.FixedReadingAppointment actual=LectionaryCycle.fixedReadingAppointment(j,s);
                    if(TypikonRules.annunciationLiturgy(j,s)!=null||LectionaryCycle.fixedLordFeast(j,s))continue;
                    if(LectionaryCycle.noLiturgyRoyalHours(j,s)||kind==LectionaryCycle.SeasonalLiturgy.NO_LITURGY)
                        assertEquals(LectionaryCycle.FixedReadingAppointment.OMIT_EUCHARISTIC,actual);
                    else if(kind==LectionaryCycle.SeasonalLiturgy.PRESANCTIFIED||kind==LectionaryCycle.SeasonalLiturgy.NO_FULL_LITURGY)
                        assertEquals(LectionaryCycle.FixedReadingAppointment.CONDITIONAL,actual);
                    else assertEquals(LectionaryCycle.FixedReadingAppointment.ORDINARY,actual);
                }
            }
        }
        CalendarStyle s=CalendarStyle.JULIAN;
        int p=s.pascha(2019);
        assertEquals(LectionaryCycle.FixedReadingAppointment.OMIT_EUCHARISTIC,LectionaryCycle.fixedReadingAppointment(p-2,s));
        assertEquals(LectionaryCycle.FixedReadingAppointment.CONDITIONAL,LectionaryCycle.fixedReadingAppointment(p-6,s));
        assertEquals(LectionaryCycle.FixedReadingAppointment.ORDINARY,LectionaryCycle.fixedReadingAppointment(p-21,s));
    }
}
