package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class IconGalleryTest {
    @Test public void historicalGroupsAreExplicit() {
        assertEquals(1, IconGallery.collection("Menaion_icon_(17_c.%2C_TsAK)_-_April.jpg",""));
        assertEquals(2, IconGallery.collection("","Menologion of Basil II · Vatican Library"));
        assertEquals(3, IconGallery.collection("","Kyiv Caves Patericon, 1661"));
        assertEquals(4, IconGallery.collection("","Kyiv Caves"));
    }
    @Test public void documentedCenturiesOnly(){
        assertEquals(17,IconGallery.century("a","First quarter of the 17th century · Museum"));
        assertEquals(14,IconGallery.century("a","14th-century icon"));
        assertEquals(10,IconGallery.century("b","Menologion of Basil II, c. 985, Vatican Library"));
        assertEquals(11,IconGallery.century("b","Menologion of Basil II, 11th century"));
        assertEquals(-1,IconGallery.century("c","Before the 20th century"));
        assertEquals(-1,IconGallery.century("c","late 15th–early 16th century"));
        assertEquals(-1,IconGallery.century("c","1554 · 19th-century overpainting"));
        assertEquals(-1,IconGallery.century("c","Photo · 2016"));
        assertEquals(-1,IconGallery.century("nino","Unknown artist"));
        assertEquals(19,IconGallery.century("nino","Mikhail Sabinin · 1882"));
    }
    @Test public void searchRelevance() {
        String[] terms={"john"};
        assertEquals(0,IconGallery.rank("john","іоан","john іоан","john",terms));
        assertEquals(1,IconGallery.rank("john theologian","іоан","john theologian іоан","john",terms));
        assertEquals(2,IconGallery.rank("st john","іоан","st john іоан","john",terms));
        assertEquals(4,IconGallery.rank("george","юрій","george юрій john","john",terms));
        assertEquals(-1,IconGallery.rank("george","юрій","george юрій","john",terms));
    }
}
