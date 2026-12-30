package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class HighlightsTest {
    @Test public void matinsRetainsItsServiceAndCycle(){
        assertTrue(Highlights.ordinaryMatins("Resurrection Matins Gospel (ordinary cycle): 10 · Jn 21:1–14"));
        assertTrue(Highlights.ordinaryMatins("Воскресне Євангеліє утрені (рядовий цикл): 1 · Мф. 28:16–20"));
        assertFalse(Highlights.ordinaryMatins("Resurrection Matins Gospel (ordinary cycle): 2 · 1 Jn 2:1"));
        assertFalse(Highlights.ordinaryMatins("Matins: 1 · 2, 3"));
    }
    @Test public void gospelLabelsDoNotTurnEpistlesIntoGospels(){
        for(String s:new String[]{"Lk 13:18–29","Mt 4:1–11","Matins: Jn 12:17–50","12. Mt 27:62–66",
                "Лк. 13:18–29","Утреня: Ін. 12:17–50","1. Ін. 13:31–18:1"})
            assertTrue(s,Highlights.gospelLine(s));
        for(String s:new String[]{"","1 Jn 2:1","Апостол: 2 Ін. 1:1","1. 3 Jn 1:1","Мк. 4","Jn 2","Epistle: 3 Jn 1:1"})
            assertFalse(s,Highlights.gospelLine(s));
    }
}
