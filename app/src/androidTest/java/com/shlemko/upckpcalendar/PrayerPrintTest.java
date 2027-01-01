package com.shlemko.upckpcalendar;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.graphics.Rect;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.action.Press;
import androidx.test.espresso.action.Swipe;
import org.hamcrest.Matcher;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.*;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.*;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import java.nio.charset.StandardCharsets;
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
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.allOf;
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
    private static void toolbarIcon(){
        onView(withTagValue(is((Object)"prayerbook_pdf"))).check((view,error)->{
            if(error!=null)throw error;
            assertTrue(view instanceof ImageButton&&view.isClickable()&&view.isFocusable());
            assertEquals("Молитовник у PDF",view.getContentDescription());
            int touch=Math.round(48*view.getResources().getDisplayMetrics().density);
            assertTrue(view.getWidth()>=touch&&view.getHeight()>=touch);
            View root=view.getRootView(),bar=root.findViewWithTag("calendar_top");
            Rect icon=new Rect(),header=new Rect();
            assertTrue(view.getGlobalVisibleRect(icon));assertTrue(bar.getGlobalVisibleRect(header));
            assertEquals(view.getWidth(),icon.width());assertEquals(view.getHeight(),icon.height());
            assertTrue("Print stays at the right edge of the measured header",Math.abs(header.right-bar.getPaddingRight()-icon.right)<=1);
            View page=root.findViewWithTag("prayerbook_page");assertNotNull(page);
            assertNull("No duplicate print row in scrolling contents",page.findViewWithTag("prayerbook_pdf"));
        });
        onView(withTagValue(is((Object)"prayerbook_toolbar_title"))).check((view,error)->{
            if(error!=null)throw error;
            TextView t=(TextView)view;
            assertEquals("Молитовник",t.getText().toString());
            android.text.Layout layout=t.getLayout();assertNotNull(layout);
            assertTrue(layout.getLineCount()>0);
            for(int i=0;i<layout.getLineCount();i++)assertEquals(0,layout.getEllipsisCount(i));
            assertEquals(t.length(),layout.getLineEnd(layout.getLineCount()-1));
        });
    }
    private static ViewAction dragPrint(){
        return new ViewAction(){
            public Matcher<View> getConstraints(){return allOf(isAssignableFrom(ImageButton.class),isDisplayed());}
            public String getDescription(){return "Drag within the prayerbook print icon without activating it";}
            public void perform(UiController ui,View view){
                int[] xy=new int[2];view.getLocationOnScreen(xy);
                float d=view.getResources().getDisplayMetrics().density;
                float[] start={xy[0]+6*d,xy[1]+view.getHeight()/2f},end={xy[0]+view.getWidth()-6*d,start[1]};
                assertTrue(end[0]-start[0]>2*android.view.ViewConfiguration.get(view.getContext()).getScaledTouchSlop());
                assertEquals(Swipe.Status.SUCCESS,Swipe.FAST.sendSwipe(ui,start,end,Press.FINGER.describePrecision()));
                ui.loopMainThreadUntilIdle();
            }
        };
    }
    private static void choices(String label,String... wanted){
        onView(withContentDescription(label)).inRoot(isDialog()).check((view,error)->{
            if(error!=null)throw error;
            assertTrue(view instanceof Spinner);Spinner spinner=(Spinner)view;
            assertEquals(wanted.length,spinner.getAdapter().getCount());
            for(int i=0;i<wanted.length;i++)assertEquals(wanted[i],spinner.getAdapter().getItem(i).toString());
        });
    }
    private static void choose(String label,int value){
        onView(withContentDescription(label)).inRoot(isDialog()).perform(new ViewAction(){
            public Matcher<View> getConstraints(){return isAssignableFrom(Spinner.class);}
            public String getDescription(){return "Choose available edition option "+value;}
            public void perform(UiController ui,View view){
                Spinner spinner=(Spinner)view;assertTrue(value<spinner.getAdapter().getCount());
                spinner.setSelection(value);ui.loopMainThreadUntilIdle();
            }
        });
    }
    private static void completeEdition(android.os.Bundle form){
        assertNotNull(form);
        assertTrue(form.getBoolean("prayerbook"));
        for(String key:new String[]{"prayer","section","scope"})
            assertFalse("Print must be independent of the reader: "+key,form.containsKey(key));
    }
    private void menu(){
        toolbarIcon();
        onView(withTagValue(is((Object)"prayerbook_pdf"))).perform(click());
        checkFullBookForm();
    }
    private void checkFullBookForm(){
        onView(withText("Молитовник у PDF")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Обсяг видання")).inRoot(isDialog()).check(doesNotExist());
        onView(withContentDescription("Обсяг видання")).inRoot(isDialog()).check(doesNotExist());
        onView(withText("Увесь молитовник")).inRoot(isDialog()).check(doesNotExist());
        choices("Мова видання","Українська","Церковнослов’янська · ориґінал",
            "Церковнослов’янська · українські літери","Англійська");
        choices("Формат паперу","A5","A4");
        rule.getScenario().onActivity(a->{
            assertNotNull(a.calendarPrintForm);android.os.Bundle b=a.calendarPrintForm.get();
            completeEdition(b);
            assertEquals(0,b.getInt("paper"));assertNull("Print opens options, not an automatic export",a.pendingCalendarPrint);
        });
    }
    @Test public void settingsOpensTheSameFullBookFormAndReturnsToPrinting(){
        rule.getScenario().onActivity(a->{
            a.navigate(MainActivity.Screen.SETTINGS);
            View root=a.findViewById(android.R.id.content);
            View group=root.findViewWithTag("settings_group_4");
            View print=root.findViewWithTag("settings_prayer_print");
            assertNotNull(group);assertNotNull(print);assertFalse(print.isShown());
            assertTrue(group.performClick());assertTrue(print.isShown());
            assertTrue(print.performClick());
        });
        checkFullBookForm();
        onView(withText("Перегляд PDF")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Створити PDF")).inRoot(isDialog()).check(matches(isDisplayed()));
        androidx.test.espresso.Espresso.pressBack();
        rule.getScenario().onActivity(a->{
            assertEquals(MainActivity.Screen.SETTINGS,a.screen);
            assertTrue((a.settingsGroups&(1<<4))!=0);
            assertNull(a.calendarPrintForm);
        });
    }
    @Test public void prayerbookFormPreviewAndCancelledDocumentPickerRetainSelection()throws Exception{
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(context());
        boolean hadFont=prefs.contains("fontSize");int oldFont=prefs.getInt("fontSize",18);
        try{
            rule.getScenario().onActivity(a->{
                a.navigate(MainActivity.Screen.PRAYERBOOK);a.prayerBook.showGroups();a.render();
                a.setPrayerLanguage("uk");
            });
            toolbarIcon();
            onView(withTagValue(is((Object)"prayerbook_pdf"))).perform(dragPrint());
            rule.getScenario().onActivity(a->{assertNull(a.calendarPrintForm);assertNull(a.pendingCalendarPrint);});
            menu();androidx.test.espresso.Espresso.pressBack();
            rule.getScenario().onActivity(a->{assertTrue(a.prayerBook.groups());a.openPrayerCategory("morning");});
            menu();androidx.test.espresso.Espresso.pressBack();
            rule.getScenario().onActivity(a->{assertEquals("morning",a.prayerBook.category);a.openPrayer("morning-rule");});
            menu();androidx.test.espresso.Espresso.pressBack();
            rule.getScenario().onActivity(a->{assertEquals("morning-rule",a.prayerBook.selected);a.openPrayerSection("prayer-1");});
            menu();
            choose("Мова видання",3);choose("Формат паперу",1);
            rule.getScenario().onActivity(a->{
                android.os.Bundle b=a.calendarPrintForm.get();assertEquals("en",b.getString("mode"));
                assertEquals(1,b.getInt("paper"));assertEquals("uk",a.prayerBook.language);
            });
            // Enlarged native font exercises the responsive header and the
            // actual restored print form without choosing a different prayer.
            prefs.edit().putInt("fontSize",28).commit();
            rule.getScenario().recreate();
            onView(withText("Молитовник у PDF")).inRoot(isDialog()).check(matches(isDisplayed()));
            rule.getScenario().onActivity(a->{
                android.os.Bundle b=a.calendarPrintForm.get();completeEdition(b);
                assertEquals("morning-rule",a.prayerBook.selected);
                assertEquals("en",b.getString("mode"));assertEquals(1,b.getInt("paper"));
                assertEquals("prayer-1",a.prayerBook.section);assertEquals("uk",a.prayerBook.language);
                assertNull(a.pendingCalendarPrint);
            });
            androidx.test.espresso.Espresso.pressBack();toolbarIcon();
            // Force the actual header into a narrow measured viewport (as
            // in split screen) at the enlarged font. The existing action
            // views must reflow, with Print still fixed at the right.
            final int[] previous={-1};
            try{
                rule.getScenario().onActivity(a->{
                    View bar=a.getWindow().getDecorView().findViewWithTag("calendar_top");
                    android.view.ViewGroup.LayoutParams lp=bar.getLayoutParams();
                    previous[0]=lp.width;lp.width=a.ui.dp(240);bar.setLayoutParams(lp);
                });
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                toolbarIcon();
                onView(withTagValue(is((Object)"calendar_top"))).check((view,error)->{
                    if(error!=null)throw error;
                    assertEquals(android.widget.LinearLayout.VERTICAL,((android.widget.LinearLayout)view).getOrientation());
                    assertNotNull(view.findViewWithTag("prayer_share"));
                });
            }finally{
                rule.getScenario().onActivity(a->{
                    View bar=a.getWindow().getDecorView().findViewWithTag("calendar_top");
                    android.view.ViewGroup.LayoutParams lp=bar.getLayoutParams();
                    lp.width=previous[0];bar.setLayoutParams(lp);
                });
            }
        }finally{
            android.content.SharedPreferences.Editor reset=prefs.edit();
            if(hadFont)reset.putInt("fontSize",oldFont);else reset.remove("fontSize");
            reset.commit();rule.getScenario().recreate();
        }
        rule.getScenario().onActivity(a->{
            a.prayerBook.showGroups();a.render();a.openPrayerCategory("daily");a.openPrayer("daily-creed");
            assertTrue(a.prayerBook.reading());
        });
        menu();
        // Opening Print from a single Creed must still preview the full edition.
        // The actual preview must display that page count and rendered ink;
        // a dialog opening or a placeholder/old counter is not enough.
        int expectedPages=fullBookPreviewPageCount();
        onView(withText("Перегляд PDF")).inRoot(isDialog()).perform(click());
        android.graphics.Bitmap first=waitForRenderedPrayerPage(1,expectedPages);
        onView(withText("Наступна сторінка")).inRoot(isDialog()).perform(click());
        android.graphics.Bitmap second=waitForRenderedPrayerPage(2,expectedPages);
        assertNotSame("Next page replaces the actual rendered bitmap",first,second);
        onView(withText("Попередня сторінка")).inRoot(isDialog()).perform(click());
        assertNotSame("Previous page renders the cover again",second,waitForRenderedPrayerPage(1,expectedPages));
        androidx.test.espresso.Espresso.pressBack();
        rule.getScenario().onActivity(a->{
            assertNotNull(a.calendarPrintForm);
            android.os.Bundle draft=a.calendarPrintForm.get();
            completeEdition(draft);
            assertEquals("daily-creed",a.prayerBook.selected);
            assertEquals("whole",a.prayerBook.section);
            assertEquals("uk",draft.getString("mode"));assertEquals(0,draft.getInt("paper"));
            assertNull(a.pendingCalendarPrint);
        });
        onView(withText("Створити PDF")).inRoot(isDialog()).perform(click());
        long limit=SystemClock.uptimeMillis()+120000;boolean picker=false;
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
            completeEdition(request.getBundle("form"));
            name[0]=request.getString("preparedPdf");
            try{
                File ready=PrintScratch.prepared(a.getCacheDir(),name[0]);
                PrintFileTransaction.Fingerprint fingerprint=PrintFileTransaction.inspect(ready);
                assertEquals(request.getLong("preparedBytes"),fingerprint.bytes);
                assertEquals(request.getString("preparedSha256"),fingerprint.sha256);
                try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(ready,ParcelFileDescriptor.MODE_READ_ONLY);
                    android.graphics.pdf.PdfRenderer pdf=new android.graphics.pdf.PdfRenderer(fd)){
                    assertEquals("Saved edition must match the full preview",expectedPages,pdf.getPageCount());
                }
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
            completeEdition(form);assertEquals("daily-creed",a.prayerBook.selected);
            try{PrintScratch.prepared(a.getCacheDir(),name[0]);fail("Cancelled prayer PDF remained");}
            catch(IOException expected){}
        });
        androidx.test.espresso.Espresso.pressBack();
    }
    private static int fullBookPreviewPageCount()throws Exception{
        Context ctx=context();
        PrayerPrintPdf.Edition edition=PrayerPrintModel.load(ctx,"uk","","");
        assertEquals(12,edition.groups.size());
        CalendarPrint.Prepared prepared=CalendarPrint.prepare(ctx,
            out->PrayerPrintPdf.write(ctx,edition,PrayerPrintPdf.A5,out,null),null);
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(prepared.file,ParcelFileDescriptor.MODE_READ_ONLY);
                android.graphics.pdf.PdfRenderer pdf=new android.graphics.pdf.PdfRenderer(fd)){
            int pages=pdf.getPageCount();assertTrue("Full book includes all groups and contents",pages>edition.groups.size());
            return pages;
        }finally{prepared.file.delete();}
    }
    private static android.graphics.Bitmap waitForRenderedPrayerPage(int page,int total){
        long deadline=SystemClock.uptimeMillis()+120000;
        final String expected="Сторінка "+page+" із "+total+" · перейти";
        final String[] actual={"<preview status absent>"};
        final boolean[] ready={false};
        do{
            try{
                onView(withTagValue(is((Object)"pdf_preview_status"))).inRoot(isDialog()).check((view,error)->{
                    if(error!=null)throw error;
                    actual[0]=((TextView)view).getText().toString();
                    ready[0]=expected.equals(actual[0])&&view.isEnabled();
                    if(!actual[0].equals("Створення попереднього перегляду…")
                            &&!actual[0].matches("Сторінка \\d+ із "+total+" · перейти"))
                        fail("Native prayer PDF preview reported: "+actual[0]);
                });
            }catch(androidx.test.espresso.NoMatchingViewException notReady){ready[0]=false;}
            if(ready[0])break;
            SystemClock.sleep(100);
        }while(SystemClock.uptimeMillis()<deadline);
        assertTrue("Rendered prayer PDF page: expected "+expected+", actual "+actual[0],ready[0]);
        onView(withTagValue(is((Object)"pdf_preview_status"))).inRoot(isDialog())
            .check(matches(allOf(withText(expected),isDisplayed())));
        final android.graphics.Bitmap[] bitmap={null};
        onView(withTagValue(is((Object)"pdf_preview_page"))).inRoot(isDialog()).check((view,error)->{
            if(error!=null)throw error;
            assertTrue(view.isShown());
            android.graphics.drawable.Drawable drawable=((android.widget.ImageView)view).getDrawable();
            assertTrue("The actual PDF preview has a bitmap",drawable instanceof android.graphics.drawable.BitmapDrawable);
            bitmap[0]=((android.graphics.drawable.BitmapDrawable)drawable).getBitmap();
            assertNotNull(bitmap[0]);assertFalse(bitmap[0].isRecycled());
            assertEquals(Math.round(420*1.5f),bitmap[0].getWidth());
            assertEquals(Math.round(595*1.5f),bitmap[0].getHeight());
            int ink=0;
            for(int y=0;y<bitmap[0].getHeight();y+=4)for(int x=0;x<bitmap[0].getWidth();x+=4){
                int rgb=bitmap[0].getPixel(x,y);
                if((rgb&0x00ffffff)!=0x00ffffff)ink++;
            }
            assertTrue("Rendered native PDF page is not blank",ink>50);
        });
        return bitmap[0];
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
                int firstBody=pdf.getPages().indexOf(category.findDestinationPage(pdf)),rows=1;
                assertTrue(firstBody>=2);
                for(PrayerPrintPdf.Group group:model.groups){
                    assertNotNull(category);assertEquals(group.title,category.getTitle());
                    assertTrue(pdf.getPages().indexOf(category.findDestinationPage(pdf))>=firstBody);rows++;
                    PDOutlineItem child=category.getFirstChild();
                    for(PrayerPrintPdf.Entry prayer:group.entries){
                        boolean merged=prayer==group.entries.get(0)&&prayer.title.trim().equalsIgnoreCase(group.title.trim());
                        PDOutlineItem entry=merged?category:child;
                        assertNotNull(entry);
                        if(!merged){
                            assertEquals(prayer.title,entry.getTitle());
                            assertTrue(pdf.getPages().indexOf(entry.findDestinationPage(pdf))>=firstBody);rows++;
                        }
                        PDOutlineItem part=merged?child:entry.getFirstChild();
                        for(PrayerPrintPdf.Section section:prayer.sections){
                            if(prayer.sections.size()==1&&section.title.trim().equalsIgnoreCase(prayer.title.trim()))continue;
                            assertNotNull(part);assertEquals(section.title,part.getTitle());rows++;
                            int page=pdf.getPages().indexOf(part.findDestinationPage(pdf));
                            assertTrue(page>=firstBody&&page<pdf.getNumberOfPages()-1);
                            part=part.getNextSibling();
                        }
                        if(merged)child=part; // distinct parts are category children
                        else{assertNull(part);child=entry.getNextSibling();}
                    }
                    assertNull(child);category=category.getNextSibling();
                }
                // No visible source leaf or source TOC row. The last
                // destination is the colophon; rights remain readable in
                // one actual UTF-8 file in the ordinary catalog name tree.
                PDOutlineItem colophon=category;assertNotNull(colophon);
                assertEquals(model.en?"Publication details":"Вихідні відомості",colophon.getTitle());
                int last=pdf.getNumberOfPages()-1;
                assertEquals(last,pdf.getPages().indexOf(colophon.findDestinationPage(pdf)));
                assertNull(colophon.getNextSibling());
                PDDocumentNameDictionary names=pdf.getDocumentCatalog().getNames();
                assertNotNull(names);assertNotNull(names.getEmbeddedFiles());
                Map<String,PDComplexFileSpecification> attached=names.getEmbeddedFiles().getNames();
                assertEquals(1,attached.size());
                PDComplexFileSpecification file=attached.get(PrayerPrintPdf.ATTRIBUTION_FILE);
                assertNotNull(file);assertEquals(PrayerPrintPdf.ATTRIBUTION_FILE,file.getFilename());
                PDEmbeddedFile embedded=file.getEmbeddedFileUnicode();
                assertNotNull(embedded);assertEquals("text/plain",embedded.getSubtype());
                byte[] expectedNotice=PrayerPrintPdf.attributionText(model).getBytes(StandardCharsets.UTF_8);
                assertEquals(expectedNotice.length,embedded.getSize());
                try(InputStream in=embedded.createInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] chunk=new byte[4096];for(int n;(n=in.read(chunk))!=-1;)out.write(chunk,0,n);
                    assertArrayEquals("Complete exact legal attachment",expectedNotice,out.toByteArray());
                }
                PDFTextStripper frameText=new PDFTextStripper();
                frameText.setStartPage(1);frameText.setEndPage(1);
                String cover=ink(frameText.getText(pdf));
                assertTrue(cover.contains(ink(model.en?"ORTHODOX PRAYER BOOK":"ПРАВОСЛАВНИЙ МОЛИТОВНИК")));
                assertFalse(cover.contains("drshlemko.com"));
                frameText.setStartPage(last+1);frameText.setEndPage(last+1);
                String closing=ink(frameText.getText(pdf));
                assertTrue(closing.contains(ink(model.en?"Compiled and designed by Vasyl Shlemko":"Уклав і розробив Василь Шлемко")));
                assertTrue(closing.contains("drshlemko.com"));
                assertFalse(closing.contains("MITLicense"));
                int actualRows=0;
                for(int page=1;page<firstBody;page++){
                    float previous=PrayerPrintPdf.CONTENTS_TOP;
                    for(PDAnnotation annotation:pdf.getPage(page).getAnnotations()){
                        PDPageXYZDestination dest=destination(annotation);
                        int target=pdf.getPages().indexOf(dest.getPage());
                        assertTrue(dest.getTop()>0&&dest.getTop()<=height);
                        if(target>=firstBody){
                            actualRows++;
                            com.tom_roush.pdfbox.pdmodel.common.PDRectangle rect=annotation.getRectangle();
                            float top=height-rect.getUpperRightY(),bottom=height-rect.getLowerLeftY();
                            assertTrue("Exact native TOC row bounds and order",top>=previous-.01f&&
                                bottom>top&&bottom<=height-PrayerPrintPdf.CONTENTS_BOTTOM+.01f);
                            previous=bottom;
                        }else assertEquals(1,target);
                    }
                }
                assertEquals(rows,actualRows);
                // Real text extraction from body pages, including Slavonic
                // characters; source model itself is exhaustively exact-tested.
                PDFTextStripper stripper=new PDFTextStripper();
                stripper.setStartPage(firstBody+1);stripper.setEndPage(Math.min(last,firstBody+3));
                String extracted=ink(stripper.getText(pdf));
                String witness="";
                for(PrayerPrintPdf.Block block:model.groups.get(0).entries.get(0).sections.get(0).blocks){
                    if("text".equals(block.type)){witness=ink(block.text);break;}
                }
                assertFalse(witness.isEmpty());
                String sample=witness.substring(0,Math.min(12,witness.length()));
                if(!extracted.contains(sample)){
                    StringBuilder fonts=new StringBuilder();
                    PDResources resources=pdf.getPage(firstBody).getResources();
                    for(com.tom_roush.pdfbox.cos.COSName key:resources.getFontNames()){
                        com.tom_roush.pdfbox.pdmodel.font.PDFont face=resources.getFont(key);
                        fonts.append(face.getName()).append(" ").append(face.toUnicode(2048)).append(" ");
                        Object map=face.getCOSObject().getDictionaryObject(com.tom_roush.pdfbox.cos.COSName.TO_UNICODE);
                        if(map instanceof com.tom_roush.pdfbox.cos.COSStream){
                            try(BufferedReader in=new BufferedReader(new InputStreamReader(
                                    ((com.tom_roush.pdfbox.cos.COSStream)map).createInputStream(),StandardCharsets.US_ASCII))){
                                for(String row;(row=in.readLine())!=null;)
                                    if(row.contains("0800")||row.contains("<0000>"))fonts.append(row).append(" ");
                            }
                        }
                    }
                    fail("Prayer text must be selectable: "+model.language+" paper="+paper+" expected="+sample+
                        " fonts="+fonts+" actual="+extracted.substring(0,Math.min(180,extracted.length())));
                }
            }
        }finally{prepared.file.delete();}
    }
    @Test public void actualNativePdfInFourRepresentationsAndBothBookSizesPlusFullBook()throws Exception{
        Context ctx=context();
        // Keep focused renderer fixtures alongside the complete edition.
        checkPdf(PrayerPrintModel.load(ctx,"uk","daily-creed",""),PrayerPrintPdf.A5);
        for(String mode:new String[]{"uk","en","cu","cu-uk"}){
            PrayerPrintPdf.Edition rule=PrayerPrintModel.load(ctx,mode,"morning-rule","");
            for(int paper:new int[]{PrayerPrintPdf.A5,PrayerPrintPdf.A4})checkPdf(rule,paper);
        }
        // This authentic source has the CC BY-SA witness, whose exact URL
        // and licence must survive the embedded-file transaction as well.
        checkPdf(PrayerPrintModel.load(ctx,"cu","daily-travel",""),PrayerPrintPdf.A5);
        checkPdf(PrayerPrintModel.load(ctx,"uk","",""),PrayerPrintPdf.A4);
    }

    @Test public void parishMonthAndPrayerSaveRoundTripThroughAndroidProvider()throws Exception{
        Context ctx=context();
        ParishBulletin[] issue=new ParishBulletin[1];
        rule.getScenario().onActivity(a->{
            ChurchDate jan=new ChurchDate(CalendarMath.gregorianToJdn(2027,1,1),CalendarStyle.JULIAN,new Locale("uk","UA"));
            issue[0]=new ParishBulletin(a,jan,new String[]{"Собор","Літургія 9:00","Збори громади"},1,true);
        });
        CalendarPrint.Prepared bulletin=CalendarPrint.prepare(ctx,out->issue[0].writePdf(1,out),null);
        try{
            PDFBoxResourceLoader.init(ctx);
            try(PDDocument doc=PDDocument.load(bulletin.file)){
                assertTrue(doc.getNumberOfPages()>1);
                assertEquals(420,doc.getPage(0).getMediaBox().getWidth(),.1);
                assertEquals(595,doc.getPage(0).getMediaBox().getHeight(),.1);
                String text=ink(new PDFTextStripper().getText(doc));
                for(String word:new String[]{"Собор","Літургія","Збори громади","31 січня 2027"})
                    assertTrue(word,text.contains(ink(word)));
            }
            if(Build.VERSION.SDK_INT>=29)saveAndReopen(bulletin);
        }finally{bulletin.file.delete();}
        if(Build.VERSION.SDK_INT>=29){
            PrayerPrintPdf.Edition book=PrayerPrintModel.load(ctx,"uk","","");
            CalendarPrint.Prepared prayer=CalendarPrint.prepare(ctx,out->PrayerPrintPdf.write(ctx,book,PrayerPrintPdf.A5,out,null),null);
            try{saveAndReopen(prayer);}finally{prayer.file.delete();}
        }
    }
    @androidx.annotation.RequiresApi(29)
    private void saveAndReopen(CalendarPrint.Prepared prepared)throws Exception{
        android.content.ContentResolver resolver=context().getContentResolver();
        android.content.ContentValues values=new android.content.ContentValues();
        values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME,"Calendar-QA-"+UUID.randomUUID()+".pdf");
        values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE,"application/pdf");
        values.put(android.provider.MediaStore.MediaColumns.IS_PENDING,1);
        android.net.Uri uri=resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
        assertNotNull(uri);
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        android.content.IntentFilter filter=new android.content.IntentFilter(android.content.Intent.ACTION_VIEW);
        filter.addDataType("application/pdf");filter.addDataScheme("content");
        android.app.Instrumentation.ActivityMonitor monitor=inst.addMonitor(filter,
            new android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_CANCELED,null),true);
        try{
            rule.getScenario().onActivity(a->{
                android.os.Bundle b=new android.os.Bundle();prepared.bind(b);a.pendingCalendarPrint=b;
                CalendarPrint.result(a,android.app.Activity.RESULT_OK,new android.content.Intent().setData(uri));
            });
            long end=SystemClock.uptimeMillis()+30000;
            while(monitor.getHits()==0&&SystemClock.uptimeMillis()<end)SystemClock.sleep(100);
            assertEquals("Open the verified document exactly once",1,monitor.getHits());
            assertFalse("Temporary file cleared after save",prepared.file.exists());
            try(InputStream stream=resolver.openInputStream(uri)){
                PrintFileTransaction.verify(stream,prepared.fingerprint);
            }
            try(ParcelFileDescriptor fd=resolver.openFileDescriptor(uri,"r");
                android.graphics.pdf.PdfRenderer renderer=new android.graphics.pdf.PdfRenderer(fd)){
                assertTrue(renderer.getPageCount()>1);
            }
        }finally{inst.removeMonitor(monitor);resolver.delete(uri,null,null);}
    }
}
