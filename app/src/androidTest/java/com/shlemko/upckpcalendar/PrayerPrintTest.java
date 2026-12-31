package com.shlemko.upckpcalendar;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.os.ParcelFileDescriptor;
import android.view.View;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.*;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.*;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import java.io.*;
import java.text.Normalizer;
import java.util.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.*;

/** Native prayerbook entry point and the real PDF/SAF transaction. */
@RunWith(AndroidJUnit4.class)
public final class PrayerPrintTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private static Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    private static String shell(String command)throws IOException{
        ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);
        try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(fd);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[4096];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);return out.toString("UTF-8");
        }
    }
    @Test public void prayerbookFormPreviewAndCancelledDocumentPickerRetainSelection()throws Exception{
        rule.getScenario().onActivity(a->{
            a.navigate(MainActivity.Screen.PRAYERBOOK);a.prayerBook.showGroups();a.render();
            a.openPrayerCategory("daily");a.openPrayer("daily-creed");
            assertTrue(a.prayerBook.reading());
            View print=a.getWindow().getDecorView().findViewWithTag("prayerbook_pdf");
            assertNotNull(print);assertTrue(print.performClick());
            assertNotNull(a.calendarPrintForm);
            android.os.Bundle b=a.calendarPrintForm.get();
            assertTrue(b.getBoolean("prayerbook"));assertEquals("daily-creed",b.getString("prayer"));
            assertEquals(1,b.getInt("scope"));assertEquals(0,b.getInt("paper"));
            assertNull(a.pendingCalendarPrint);
        });
        // The actual PDF preview renders and parses a native PDF, not an
        // imitation. Wait for its real page counter.
        onView(withText("Перегляд PDF")).inRoot(isDialog()).perform(click());
        long limit=SystemClock.uptimeMillis()+120000;
        boolean preview=false;
        while(SystemClock.uptimeMillis()<limit){
            try{onView(withText(containsString("1 / "))).inRoot(isDialog()).check(matches(isDisplayed()));preview=true;break;}
            catch(androidx.test.espresso.NoMatchingViewException|AssertionError notReady){SystemClock.sleep(150);}
        }
        assertTrue("Actual prayerbook PDF preview opened",preview);
        androidx.test.espresso.Espresso.pressBack();
        onView(withText("Створити PDF")).inRoot(isDialog()).perform(click());
        limit=SystemClock.uptimeMillis()+120000;boolean picker=false;
        while(SystemClock.uptimeMillis()<limit){
            for(String line:shell("dumpsys activity activities").split("\n"))
                if(line.contains("ResumedActivity")&&line.contains("documentsui")&&
                    (line.contains("PickActivity")||(Build.VERSION.SDK_INT<=25&&line.contains("DocumentsActivity"))))picker=true;
            if(picker)break;SystemClock.sleep(150);
        }
        assertTrue("Validated prayerbook destination picker opened",picker);
        final String[] name={null};
        rule.getScenario().onActivity(a->{
            assertNotNull(a.pendingCalendarPrint);
            android.os.Bundle request=a.pendingCalendarPrint;
            assertTrue(request.getBundle("form").getBoolean("prayerbook"));
            name[0]=request.getString("preparedPdf");
            try{
                File ready=PrintScratch.prepared(a.getCacheDir(),name[0]);
                PrintFileTransaction.Fingerprint fingerprint=PrintFileTransaction.inspect(ready);
                assertEquals(request.getLong("preparedBytes"),fingerprint.bytes);
                assertEquals(request.getString("preparedSha256"),fingerprint.sha256);
            }catch(IOException invalid){throw new AssertionError(invalid);}
        });
        shell("input keyevent KEYCODE_BACK");
        if(Build.VERSION.SDK_INT<=25){
            SystemClock.sleep(900);
            for(int i=0;i<3;i++){
                boolean documents=false;
                for(String line:shell("dumpsys activity activities").split("\n"))
                    if(line.contains("ResumedActivity")&&line.contains("documentsui"))documents=true;
                if(!documents)break;
                shell("input keyevent KEYCODE_BACK");SystemClock.sleep(900);
            }
        }
        onView(withText("Створити PDF")).inRoot(isDialog()).check(matches(isDisplayed()));
        rule.getScenario().onActivity(a->{
            assertNull(a.pendingCalendarPrint);assertNotNull(a.calendarPrintForm);
            android.os.Bundle form=a.calendarPrintForm.get();
            assertTrue(form.getBoolean("prayerbook"));assertEquals("daily-creed",form.getString("prayer"));
            try{PrintScratch.prepared(a.getCacheDir(),name[0]);fail("Cancelled prayer PDF remained");}
            catch(IOException expected){}
        });
        androidx.test.espresso.Espresso.pressBack();
    }
    private static PDPageXYZDestination destination(PDAnnotation annotation)throws Exception{
        assertTrue(annotation instanceof PDAnnotationLink);
        return (PDPageXYZDestination)((PDAnnotationLink)annotation).getDestination();
    }
    private static String ink(String s){
        return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}|\\s+","");
    }
    private static void checkPdf(PrayerPrintPdf.Edition model,int paper)throws Exception{
        Context ctx=context();CalendarPrint.Prepared prepared=CalendarPrint.prepare(ctx,
            out->PrayerPrintPdf.write(ctx,model,paper,out,null),null);
        try{
            PDFBoxResourceLoader.init(ctx);
            try(PDDocument pdf=PDDocument.load(prepared.file,MemoryUsageSetting.setupTempFileOnly().setTempDir(ctx.getCacheDir()))){
                assertFalse(pdf.isEncrypted());assertTrue(pdf.getNumberOfPages()>=4);
                int width=paper==PrayerPrintPdf.A5?420:595,height=paper==PrayerPrintPdf.A5?595:842;
                assertEquals(width,pdf.getPage(0).getMediaBox().getWidth(),.01f);
                assertEquals(height,pdf.getPage(0).getMediaBox().getHeight(),.01f);
                PDOutlineItem toc=pdf.getDocumentCatalog().getDocumentOutline().getFirstChild();
                assertEquals(model.en?"Contents":"Зміст",toc.getTitle());
                assertEquals(1,pdf.getPages().indexOf(toc.findDestinationPage(pdf)));
                PDOutlineItem category=toc.getNextSibling();
                int firstBody=pdf.getPages().indexOf(category.findDestinationPage(pdf)),rows=2;
                assertTrue(firstBody>=2);
                for(PrayerPrintPdf.Group group:model.groups){
                    assertNotNull(category);assertEquals(group.title,category.getTitle());
                    assertTrue(pdf.getPages().indexOf(category.findDestinationPage(pdf))>=firstBody);rows++;
                    PDOutlineItem entry=category.getFirstChild();
                    for(PrayerPrintPdf.Entry prayer:group.entries){
                        assertNotNull(entry);assertEquals(prayer.title,entry.getTitle());
                        assertTrue(pdf.getPages().indexOf(entry.findDestinationPage(pdf))>=firstBody);rows++;
                        if(prayer==group.entries.get(0)&&prayer.title.equals(group.title)){
                            // One visible heading, two real hierarchical
                            // bookmarks at the identical source location.
                            assertEquals(pdf.getPages().indexOf(category.findDestinationPage(pdf)),
                                pdf.getPages().indexOf(entry.findDestinationPage(pdf)));
                            assertEquals(((PDPageXYZDestination)category.getDestination()).getTop(),
                                ((PDPageXYZDestination)entry.getDestination()).getTop());
                        }
                        PDOutlineItem part=entry.getFirstChild();
                        for(PrayerPrintPdf.Section section:prayer.sections){
                            assertNotNull(part);assertEquals(section.title,part.getTitle());rows++;
                            int page=pdf.getPages().indexOf(part.findDestinationPage(pdf));
                            assertTrue(page>=firstBody&&page<pdf.getNumberOfPages()-1);
                            part=part.getNextSibling();
                        }
                        assertNull(part);entry=entry.getNextSibling();
                    }
                    assertNull(entry);category=category.getNextSibling();
                }
                assertNotNull(category);assertEquals(model.en?"Sources and bibliography":"Джерела та бібліографія",category.getTitle());
                int credits=pdf.getPages().indexOf(category.findDestinationPage(pdf));
                assertEquals("One concise penultimate source page",pdf.getNumberOfPages()-2,credits);
                assertTrue(credits>firstBody);
                PDOutlineItem colophon=category.getNextSibling();assertNotNull(colophon);
                assertEquals(model.en?"Publication details":"Вихідні відомості",colophon.getTitle());
                assertEquals(pdf.getNumberOfPages()-1,pdf.getPages().indexOf(colophon.findDestinationPage(pdf)));
                assertNull(colophon.getNextSibling());
                if(model.credits.contains(PrayerPrintPdf.CC_LICENSE)){
                    Set<String> uris=new HashSet<>();
                    for(PDAnnotation a:pdf.getPage(credits).getAnnotations())
                        if(a instanceof PDAnnotationLink&&((PDAnnotationLink)a).getAction() instanceof com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI)
                            uris.add(((com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI)((PDAnnotationLink)a).getAction()).getURI());
                    assertEquals(new HashSet<>(Arrays.asList("https://ru.wikisource.org/w/index.php?oldid=5667455",
                        "https://creativecommons.org/licenses/by-sa/4.0/")),uris);
                }
                int actualRows=0;
                for(int page=1;page<firstBody;page++)for(PDAnnotation annotation:pdf.getPage(page).getAnnotations()){
                    PDPageXYZDestination dest=destination(annotation);
                    int target=pdf.getPages().indexOf(dest.getPage());
                    assertTrue(dest.getTop()>0&&dest.getTop()<=height);
                    if(target>=firstBody)actualRows++;else assertEquals(1,target);
                }
                assertEquals(rows,actualRows);
                // Real text extraction from body pages, including Slavonic
                // characters; source model itself is exhaustively exact-tested.
                PDFTextStripper stripper=new PDFTextStripper();
                stripper.setStartPage(firstBody+1);stripper.setEndPage(Math.min(credits,firstBody+3));
                String extracted=ink(stripper.getText(pdf));
                String witness="";
                for(PrayerPrintPdf.Block block:model.groups.get(0).entries.get(0).sections.get(0).blocks){
                    if("text".equals(block.type)){witness=ink(block.text);break;}
                }
                assertFalse(witness.isEmpty());
                assertTrue("Prayer text must be selectable in the PDF",extracted.contains(witness.substring(0,Math.min(12,witness.length()))));
            }
        }finally{prepared.file.delete();}
    }
    @Test public void actualNativePdfInFourRepresentationsAndBothBookSizesPlusFullBook()throws Exception{
        Context ctx=context();
        for(String mode:new String[]{"uk","en","cu","cu-uk"}){
            PrayerPrintPdf.Edition rule=PrayerPrintModel.load(ctx,mode,"morning-rule","");
            for(int paper:new int[]{PrayerPrintPdf.A5,PrayerPrintPdf.A4})checkPdf(rule,paper);
        }
        checkPdf(PrayerPrintModel.load(ctx,"uk","",""),PrayerPrintPdf.A4);
    }
}
