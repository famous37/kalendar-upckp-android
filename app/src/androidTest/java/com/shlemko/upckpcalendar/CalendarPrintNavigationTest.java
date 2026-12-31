package com.shlemko.upckpcalendar;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.tom_roush.pdfbox.pdmodel.*;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.*;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

/** Both liturgical modes must write real, in-page destinations and the
 * contents in the reserved front position, not append a disconnected index. */
@RunWith(AndroidJUnit4.class)
public final class CalendarPrintNavigationTest {
    @Test public void bothBookModesHaveWorkingDailyContents()throws Exception{
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        CalendarData data=CalendarData.load(ctx);
        for(int mode:new int[]{CalendarPrintPdf.FULL,CalendarPrintPdf.LIVES}){
            Locale lang=mode==CalendarPrintPdf.FULL?Locale.ENGLISH:new Locale("uk","UA");
            int paper=mode==CalendarPrintPdf.FULL?CalendarPrintPdf.A4:CalendarPrintPdf.A5;
            CalendarPrintPdf.Options opts=new CalendarPrintPdf.Options(2027,2,mode,paper,CalendarStyle.REVISED_JULIAN,lang,false,true);
            File f=File.createTempFile("calendar-linked-",".pdf",ctx.getCacheDir());
            try{
                try(OutputStream out=new FileOutputStream(f)){
                    CalendarPrintPdf.write(ctx,data,opts,out,(date,record)->Collections.singletonList(
                        Arrays.asList("Synthetic fixture "+date.civil[2],"A deliberately synthetic paragraph checks the PDF navigation.")));
                }
                try(PDDocument pdf=PDDocument.load(f,MemoryUsageSetting.setupTempFileOnly().setTempDir(ctx.getCacheDir()))){
                    int n=pdf.getNumberOfPages();assertTrue(n>4);
                    PDOutlineItem toc=pdf.getDocumentCatalog().getDocumentOutline().getFirstChild();
                    assertEquals(opts.en()?"Contents":"Зміст",toc.getTitle());
                    assertEquals(1,pdf.getPages().indexOf(toc.findDestinationPage(pdf)));
                    PDOutlineItem feasts=toc.getNextSibling(),month=feasts.getNextSibling(),publication=month.getNextSibling();
                    assertEquals(n-1,pdf.getPages().indexOf(publication.findDestinationPage(pdf)));
                    PDOutlineItem item=month.getFirstChild();assertEquals(1,pdf.getPages().indexOf(item.findDestinationPage(pdf)));
                    List<PDAnnotation> links=pdf.getPage(1).getAnnotations();assertEquals(31,links.size());
                    // Month opening, feast list, then exactly 28 daily rows, then publication.
                    for(int d=1;d<=28;d++){
                        item=item.getNextSibling();assertNotNull(item);
                        assertTrue(item.getTitle().startsWith(d+" "));
                        PDPageXYZDestination dest=(PDPageXYZDestination)((PDAnnotationLink)links.get(d+1)).getDestination();
                        int page=pdf.getPages().indexOf(item.findDestinationPage(pdf));
                        assertEquals(page,pdf.getPages().indexOf(dest.getPage()));
                        assertTrue(page>=3&&page<n-1);assertTrue(dest.getTop()>0&&dest.getTop()<=opts.size()[1]);
                        assertEquals(((PDPageXYZDestination)item.getDestination()).getTop(),dest.getTop());
                    }
                    assertNull(item.getNextSibling());
                    for(int page=2;page<n-1;page++){
                        List<PDAnnotation> back=pdf.getPage(page).getAnnotations();
                        assertEquals(1,back.size());
                        PDPageXYZDestination dest=(PDPageXYZDestination)((PDAnnotationLink)back.get(0)).getDestination();
                        assertEquals(1,pdf.getPages().indexOf(dest.getPage()));
                    }
                }
            }finally{f.delete();}
        }
    }
}
