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
                for(int[] date:new int[][]{{1,17},{2,8},{2,17},{7,27}}){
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
                        assertTrue("Repeated icon in 2027 "+style+" "+key,used.add(key));
                    }
                }
                assertEquals("nativity",FeastIcon.forDate(new ChurchDate(style.jdn(2027,12,25))));
                assertEquals("pascha",FeastIcon.forDate(new ChurchDate(style.pascha(2027))));
            }
        }finally{ChurchDate.style=original;}
    }
}
