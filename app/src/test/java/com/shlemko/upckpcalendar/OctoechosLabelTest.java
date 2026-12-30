package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class OctoechosLabelTest {
    @Test public void breaksAreDiscretionaryInUkrainianOnly(){
        for(String title:new String[]{"Хрестовоскресний канон","Хрестобогородичний","Богородичний канон"}){
            String display=OctoechosReader.bookLabel(title);
            assertTrue(display.contains("\u00ad"));
            assertEquals(title,display.replace("\u00ad",""));
            assertEquals(display,OctoechosReader.bookLabel(display));
        }
        String en="Cross and Resurrection canon";
        assertEquals(en,OctoechosReader.bookLabel(en));
    }
}
