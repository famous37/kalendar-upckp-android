package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class OctoechosLabelTest {
    @Test public void editionIndexKeepsBothSaturdayAndSundayEntriesDistinct(){
        java.util.Set<String> seen=new java.util.HashSet<>();
        for(int tone=1;tone<=8;tone++)for(int i=0;i<8;i++)for(boolean en:new boolean[]{true,false}){
            String url=OctoechosReader.editionLink(tone,i,en);
            assertTrue(ExternalLinks.valid(url));
            assertTrue(seen.add(url));
        }
        assertEquals(128,seen.size());
        assertTrue(OctoechosReader.editionLink(1,0,false).endsWith("/hlas-1-subota/"));
        assertTrue(OctoechosReader.editionLink(8,7,false).endsWith("/hlas-8-subota-2/"));
        assertTrue(OctoechosReader.editionLink(3,0,true).endsWith("/Tone3.pdf"));
        assertTrue(OctoechosReader.editionLink(5,1,true).endsWith("/5-1.pdf"));
    }
    @Test public void onlyDaysWithMaterialCanBeSelected(){
        assertArrayEquals(new int[]{0,1,2,3,4,5,6,7},OctoechosReader.offeredDays(1));
        assertArrayEquals(new int[]{0,1,2,3,4,5,6,7},OctoechosReader.offeredDays(3));
        assertArrayEquals(new int[]{0,1},OctoechosReader.offeredDays(8));
    }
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
