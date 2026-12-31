package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class PatristicThoughtTest {
    private static PatristicThought.Quote q(String id,String... tags){
        // Synthetic test labels are deliberately never included in the asset.
        return new PatristicThought.Quote(id,"Автор","Author","Твір, § 1","Work, § 1","Текст","Text",Arrays.asList(tags));
    }
    @Test public void chronologyAppearsInCitationAndShareButDoesNotChangeIdentity(){
        PatristicThought.Quote q=new PatristicThought.Quote("a","Автор","Author","Твір, § 1","Work, § 1",
            "Текст","Text",Arrays.asList("prayer"),"II ст.","2nd c.");
        assertEquals("Author",q.author(true));
        assertEquals("Автор (II ст.)\n(Твір, § 1)",q.citation(false));
        assertEquals("Text\n\nAuthor (2nd c.)\n(Work, § 1)",q.shareText(true));
    }
    @Test public void exactFeastTakesPriorityOverOrdinaryReading(){
        List<PatristicThought.Quote> corpus=Arrays.asList(q("a","faith"),q("b","resurrection"),
            q("c","annunciation","theotokos"),q("d","dormition","theotokos"),q("e","cross"),
            q("f","eucharist"),q("g","pentecost"));
        int j=CalendarMath.gregorianToJdn(2027,4,1);
        assertEquals("b",PatristicThought.select(corpus,j,0,0,4,1,"Mt 4:1-2").id);
        assertEquals("c",PatristicThought.select(corpus,j,1,-20,3,25,"Mt 4:1-2").id);
        assertEquals("d",PatristicThought.select(corpus,j,1,120,8,15,"Mt 4:1-2").id);
        assertEquals("e",PatristicThought.select(corpus,j,2,-2,4,1,"Mt 4:1-2").id);
        assertEquals("f",PatristicThought.select(corpus,j,0,-3,4,1,"Mt 4:1-2").id);
        assertEquals("g",PatristicThought.select(corpus,j,0,49,4,1,"Mt 4:1-2").id);
    }
    @Test public void ordinaryDayUsesGospelThemeAndStableIdOrder(){
        List<PatristicThought.Quote> corpus=Arrays.asList(q("b","charity"),q("a","charity"),q("c","faith"));
        int j=CalendarMath.gregorianToJdn(2027,10,1);
        PatristicThought.Quote x=PatristicThought.select(corpus,j,0,170,10,2,"Liturgy: Gospel: Mt 25:31-46");
        assertTrue(x.tags.contains("charity"));
        assertNotEquals(x.id,PatristicThought.selectAvoiding(corpus,j+1,0,171,10,3,"Mt 25:31-46",x,null).id);
        List<PatristicThought.Quote> reordered=Arrays.asList(corpus.get(2),corpus.get(1),corpus.get(0));
        assertEquals(x.id,PatristicThought.select(reordered,j,0,170,10,2,"Mt 25:31-46").id);
        assertEquals("Автор\n(Твір, § 1)",x.citation(false));
        assertEquals("Text\n\nAuthor\n(Work, § 1)",x.shareText(true));
        assertNull(PatristicThought.select(Collections.emptyList(),j,0,170,10,2,""));
    }
    @Test public void oddDateAvoidsBothNeighborQuotesAndAuthorsWhenPossible(){
        PatristicThought.Quote a=q("a","charity"),b=q("b","charity");
        PatristicThought.Quote c=new PatristicThought.Quote("c","Інший Отець","Another Father","Твір, § 1","Work, § 1","Текст","Text",Arrays.asList("charity"));
        PatristicThought.Quote irrelevant=q("d","resurrection");
        List<PatristicThought.Quote> corpus=Arrays.asList(a,b,c,irrelevant);
        int j=CalendarMath.gregorianToJdn(2027,10,3);
        assertEquals("c",PatristicThought.selectAvoiding(corpus,j,0,172,10,3,"Mt 25:31-46",a,b).id);
        assertEquals("b",PatristicThought.selectAvoiding(Arrays.asList(a,b),j,0,172,10,3,"Mt 25:31-46",a,b).id);
        assertEquals("a",PatristicThought.selectAvoiding(Collections.singletonList(a),j,0,172,10,3,"Mt 25:31-46",a,b).id);
    }

}
