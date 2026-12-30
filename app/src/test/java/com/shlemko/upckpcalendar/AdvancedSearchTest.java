package com.shlemko.upckpcalendar;

import static org.junit.Assert.*;
import org.junit.Test;

public class AdvancedSearchTest {
    @Test public void localizedOverlappingReadingsRespectChapterAndVerseGaps(){
        assertTrue(AdvancedSearch.Reference.parse("Luke 1:56").matches("Лк. 1:39–49, 56"));
        assertFalse(AdvancedSearch.Reference.parse("Luke 1:50").matches("Лк. 1:39–49, 56"));
        assertFalse(AdvancedSearch.Reference.parse("John 3:1").matches("Євангеліє: Ін. 3:16–21"));
        assertFalse(AdvancedSearch.Reference.parse("John 3:16").matches("1 Ін. 3:16–21"));
        assertTrue(AdvancedSearch.Reference.parse("Мт. 25").matches("Mt 24:36–26:2"));
        assertTrue(AdvancedSearch.Reference.parse("1 Corinthians 1:18").matches("1 Кор. 1:18–2:2"));
        assertNull(AdvancedSearch.Reference.parse("Jn 1:5-1"));
        assertNull(AdvancedSearch.Reference.parse("Jn 3:0"));
        assertNull(AdvancedSearch.Reference.parse("Jn 1:2,"));
    }
    @Test public void incompleteAndConditionalAppointments(){
        assertEquals(3, AdvancedSearch.appointment("Літургія Передосвячених Дарів"));
        assertEquals(4, AdvancedSearch.appointment("No Liturgy under the ordinary seasonal rule."));
        assertEquals(5, AdvancedSearch.appointment("Hours and Vespers; the Presanctified Liturgy may be appointed for a feast."));
        assertEquals(0, AdvancedSearch.appointment("Readings for the saint, if appointed at the Presanctified Liturgy:"));
        AdvancedSearch.Criteria c=new AdvancedSearch.Criteria(AdvancedSearch.Reference.parse("Jn 1:2"),2,true,false);
        c.add("Gospel: Jn 1:1–17");
        c.add("Liturgy of St John Chrysostom");
        assertFalse(c.matches());
        c.add("Permitted by general rules; arrange with your parish.");
        assertTrue(c.matches());
        c.note("For the complete order of readings, follow your parish’s liturgical calendar.");
        assertTrue(c.check());
        c.add("Readings unavailable.");
        assertFalse(c.matches());
        assertTrue(c.unavailable());
    }
}
