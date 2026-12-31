package com.shlemko.upckpcalendar;

import java.time.LocalDate;
import org.junit.Test;
import static org.junit.Assert.*;

/** Independent published Orthodox calendar date fixtures, not app-generated.
 * OCA 2026–2030: https://www.oca.org/fs/paschal-cycle
 * ACROD old/new: https://www.acrod.org/prayercorner/movablefeasts/?acrod_pc_cal=old&pc_year=2026
 * and https://www.acrod.org/prayercorner/movablefeasts/?acrod_pc_cal=new&pc_year=2026
 */
public class PublishedPaschalDatesTest {
    private static int j(int y,int md) {
        return Math.toIntExact(LocalDate.of(y,md/100,md%100).toEpochDay()+2440588L);
    }

    @Test public void publishedPaschalCycleDates() {
        int[] offsets={-77,-70,-63,-56,-49,-48,-7,0,24,39,49,57};
        int[][] oca={
            {125,201,208,215,222,223,405,412,506,521,531,608},
            {214,221,228,307,314,315,425,502,526,610,620,628},
            {130,206,213,220,227,228,409,416,510,525,604,612},
            {121,128,204,211,218,219,401,408,502,517,527,604},
            {210,217,224,303,310,311,421,428,522,606,616,624}
        };
        for (int i=0;i<oca.length;i++) {
            int y=2026+i;
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}) {
                for(int k=0;k<offsets.length;k++)
                    assertEquals(s+" "+y+" offset "+offsets[k],j(y,oca[i][k]),s.pascha(y)+offsets[k]);
            }
        }
        int[] western={405,328,416,401,421};
        for(int i=0;i<western.length;i++)
            assertEquals("Western "+(2026+i),j(2026+i,western[i]),CalendarStyle.GREGORIAN.pascha(2026+i));
    }
    @Test public void publishedApostlesFastBoundaries() {
        int[] starts={608,628,612,604,624};
        int[] oldDays={34,14,30,38,18},newDays={21,1,17,25,5};
        for(int i=0;i<starts.length;i++){
            int y=2026+i,first=j(y,starts[i]);
            for(CalendarStyle s:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN}){
                int last=j(y,s==CalendarStyle.JULIAN?711:628);
                assertEquals(s+" "+y+" published length",s==CalendarStyle.JULIAN?oldDays[i]:newDays[i],last-first+1);
                assertFalse(new LiturgicalCalendar.FastContext(first-1,s).apostles);
                for(int q=first;q<=last;q++) assertTrue(new LiturgicalCalendar.FastContext(q,s).apostles);
                assertFalse(new LiturgicalCalendar.FastContext(last+1,s).apostles);
            }
        }
        // 2024: the fixed feast is before the Monday following All Saints
        // in the new calendar, so no multi-day Apostles Fast.
        int p=CalendarStyle.REVISED_JULIAN.pascha(2024);
        assertEquals(j(2024,505),p);
        for(int q=j(2024,601);q<=j(2024,731);q++)
            assertFalse(new LiturgicalCalendar.FastContext(q,CalendarStyle.REVISED_JULIAN).apostles);
        assertTrue(new LiturgicalCalendar.FastContext(p+57,CalendarStyle.JULIAN).apostles);
    }
    @Test public void fixedFeastsAndCenturyBoundary() {
        int[][] dates={
            {106,119},{202,215},{325,407},{624,707},{629,712},
            {806,819},{815,828},{908,921},{914,927},{1001,1014},{1121,1204}
        };
        for(int[] md:dates) {
            assertEquals(j(2027,md[1]),CalendarStyle.JULIAN.jdn(2027,md[0]/100,md[0]%100));
            assertEquals(j(2027,md[0]),CalendarStyle.REVISED_JULIAN.jdn(2027,md[0]/100,md[0]%100));
            assertEquals(j(2027,md[0]),CalendarStyle.GREGORIAN.jdn(2027,md[0]/100,md[0]%100));
        }
        assertEquals(j(2027,107),CalendarStyle.JULIAN.jdn(2026,12,25));
        assertEquals(j(2101,108),CalendarStyle.JULIAN.jdn(2100,12,25));
        // The Revised Julian calendar diverges from Gregorian after February 2800.
        // https://www.stnicholasstratford.org/article_aug2016_calendar
        assertEquals(j(2800,229),CalendarStyle.REVISED_JULIAN.jdn(2800,3,1));
        assertFalse(CalendarStyle.REVISED_JULIAN.leap(2800));
        assertTrue(CalendarStyle.GREGORIAN.leap(2800));
        assertTrue(CalendarStyle.REVISED_JULIAN.leap(2900));
        assertFalse(CalendarStyle.GREGORIAN.leap(2900));
    }
}
