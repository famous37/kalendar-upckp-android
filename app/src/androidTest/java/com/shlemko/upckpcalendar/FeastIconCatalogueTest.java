package com.shlemko.upckpcalendar;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class FeastIconCatalogueTest {
    @Test public void noRepeatedGenericSaintImage(){
        CalendarStyle original=ChurchDate.style;
        try{
            for(CalendarStyle style:CalendarStyle.values()){
                ChurchDate.style=style;
                for(int[] date:new int[][]{{2,8},{2,17},{7,28}}){
                    ChurchDate day=new ChurchDate(style.jdn(2027,date[0],date[1]));
                    assertNull("No shared group image for "+style+" "+date[0]+"/"+date[1],FeastIcon.forDate(day));
                }
            }
        }finally{ChurchDate.style=original;}
    }
    @Test public void assignedIconsExistAndMatchBundledCatalogue()throws Exception{
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Set<String> ids=new HashSet<>();
        for(Artwork.Work work:Artwork.catalogue(ctx)){
            assertTrue(ids.add(work.id));
            assertTrue(work.source.startsWith("https://"));
            try(InputStream in=ctx.getAssets().open("art/"+work.id+".webp")){
                assertTrue(in.read()!=-1);
            }
        }
        CalendarStyle original=ChurchDate.style;
        try{
            for(CalendarStyle style:CalendarStyle.values()){
                ChurchDate.style=style;
                Set<String> used=new HashSet<>();
                int start=CalendarMath.gregorianToJdn(2027,1,1);
                for(int j=start;j<start+365;j++){
                    ChurchDate day=new ChurchDate(j);
                    String key=FeastIcon.forDate(day);
                    if(key!=null){
                        assertTrue("Missing catalogue entry "+key,ids.contains(key));
                        assertNotNull(Artwork.forDate(ctx,day));
                        if(!used.add(key))assertEquals("Only the two authentic feasts of the same apostle may reuse an icon","john_theologian",key);
                    }
                }
                assertEquals("chrysostom",FeastIcon.forDate(new ChurchDate(style.jdn(2027,11,13))));
                assertEquals("simeon_stylites",FeastIcon.forDate(new ChurchDate(style.jdn(2027,9,1))));
                assertEquals("mary_egypt",FeastIcon.forDate(new ChurchDate(style.jdn(2027,4,1))));
                assertEquals("panteleimon",FeastIcon.forDate(new ChurchDate(style.jdn(2027,7,27))));
                assertEquals("spyridon",FeastIcon.forDate(new ChurchDate(style.jdn(2027,12,12))));
                assertEquals("athanasius_cyril",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,18))));
                assertEquals("three_hierarchs",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,30))));
                assertEquals("andrew",FeastIcon.forDate(new ChurchDate(style.jdn(2027,11,30))));
                assertEquals("gregory_theologian",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,25))));
                assertEquals("anthony_great",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,17))));
                assertEquals("mercurius",FeastIcon.forDate(new ChurchDate(style.jdn(2027,11,24))));
                assertEquals("paraskeva_rome",FeastIcon.forDate(new ChurchDate(style.jdn(2027,7,26))));
                assertEquals("catherine",Artwork.additionalForDate(ctx,new ChurchDate(style.jdn(2027,11,24))).id);
                assertFalse(ids.contains("byzantine_saints"));
                assertEquals("nativity",FeastIcon.forDate(new ChurchDate(style.jdn(2027,12,25))));
                assertEquals("pascha",FeastIcon.forDate(new ChurchDate(style.pascha(2027))));
            }
        }finally{ChurchDate.style=original;}
    }
}
