package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.View;
import android.widget.LinearLayout;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.OutputStream;
import org.junit.Rule;
import org.junit.Test;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.RootMatchers.isPlatformPopup;
import static androidx.test.espresso.matcher.ViewMatchers.*;

public class PrintFormTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private void openFromMonth(){
        onView(withContentDescription("Місяць")).perform(click());
        onView(withText("Календар для друку")).perform(ReaderTestActions.safeScrollTo(),click());
        assertFooter();
    }
    private String shell(String command)throws Exception{
        android.os.ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);
        try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(
            new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd),java.nio.charset.StandardCharsets.UTF_8))){
            StringBuilder text=new StringBuilder();
            for(String line;(line=in.readLine())!=null;)text.append(line).append('\n');
            return text.toString();
        }
    }
    private void assertFooter(){
        for(String tag:new String[]{"print_actions","print_create","print_preview"})
            onView(withTagValue(is((Object)tag))).inRoot(isDialog()).check(matches(isCompletelyDisplayed()));
        for(String name:new String[]{"Перегляд PDF","Створити PDF"}){
            onView(withText(name)).inRoot(isDialog()).check(matches(isCompletelyDisplayed()));
            onView(withText(name)).inRoot(isDialog()).check((v,error)->{
                if(error!=null)throw error;
                Rect shown=new Rect();
                assertTrue(name,v.getGlobalVisibleRect(shown));
                assertEquals(name+" clipped height",v.getHeight(),shown.height());
                assertTrue("48dp hit target",v.getHeight()>=Math.round(48*v.getResources().getDisplayMetrics().density));
                assertEquals(android.widget.Button.class.getName(),v.getAccessibilityClassName().toString());
            });
        }
    }
    @Test public void realPrintEntryKeepsActionsVisibleAndSettingsAcrossRecreation() throws Exception {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        int prior=CalendarPreferences.prefs(ctx).getInt("theme",0);
        CalendarPreferences.prefs(ctx).edit().putInt("theme",2).commit();
        try{
            rule.getScenario().recreate();
            openFromMonth();
            onView(withContentDescription("Рік")).inRoot(isDialog())
                .perform(click(),replaceText("1"),closeSoftKeyboard());
            onView(withText("Перегляд PDF")).inRoot(isDialog()).perform(click());
            onView(withText("Введіть рік від 2 до 9998 та перевірте формат паперу."))
                .inRoot(isDialog()).check(matches(isDisplayed()));
            onView(withContentDescription("Рік")).inRoot(isDialog())
                .perform(replaceText("2028"),closeSoftKeyboard());
            onView(withContentDescription("Тип видання")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo(),click());
            onData(is("Ілюстрований перекидний календар")).inRoot(isPlatformPopup()).perform(click());
            onView(withContentDescription("Іконографія")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo()).check(matches(isChecked()));
            onView(withContentDescription("Кольоровий друк")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo()).check(matches(isChecked())).perform(click()).check(matches(isNotChecked()));
            onView(allOf(withText("Вимкнено"),isDescendantOfA(withTagValue(is((Object)"print_color_toggle")))))
                .inRoot(isDialog()).check(doesNotExist());
            assertFooter();
            if(Build.VERSION.SDK_INT>=29)capture("print-dark-footer-"+configuration());
            rule.getScenario().recreate();
            assertFooter();
            rule.getScenario().onActivity(a->{
                assertNotNull(a.calendarPrintForm);
                android.os.Bundle restored=a.calendarPrintForm.get();
                assertEquals("2028",restored.getString("year_text"));
                assertEquals(CalendarPrintPdf.FLIP,restored.getInt("mode"));
                assertFalse(restored.getBoolean("color"));
                assertTrue(restored.getBoolean("art"));
            });
            onView(withContentDescription("Закрити")).inRoot(isDialog()).perform(click());
        }finally{CalendarPreferences.prefs(ctx).edit().putInt("theme",prior).commit();}
    }
    @Test public void bulletinSharesPrintControlsAndRetainsDraft(){
        rule.getScenario().onActivity(ParishBulletin::show);
        assertFooter();
        onView(withTagValue(is((Object)"print_period"))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("Місяць")).inRoot(isPlatformPopup()).perform(click());
        onView(withTagValue(is((Object)"print_paper"))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("A5")).inRoot(isPlatformPopup()).perform(click());
        onView(withContentDescription("Назва парафії")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),replaceText("Собор"),closeSoftKeyboard());
        onView(withTagValue(is((Object)"bulletin_printer"))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        assertFooter();
        rule.getScenario().recreate();
        assertFooter();
        rule.getScenario().onActivity(a->{
            android.os.Bundle draft=a.calendarPrintForm.get();
            assertTrue(draft.getBoolean("bulletin"));
            assertEquals(1,draft.getInt("period"));assertEquals(1,draft.getInt("paper"));
            assertEquals("Собор",draft.getString("field0"));
            assertNull(a.pendingCalendarPrint);
        });
        onView(withTagValue(is((Object)"print_preview"))).inRoot(isDialog()).perform(click());
        final boolean[] rendered={false};
        long deadline=android.os.SystemClock.uptimeMillis()+60000;
        do{
            onView(withTagValue(is((Object)"pdf_preview_page"))).inRoot(isDialog()).check((view,error)->{
                if(error!=null)throw error;
                android.graphics.drawable.Drawable page=((android.widget.ImageView)view).getDrawable();
                if(page instanceof android.graphics.drawable.BitmapDrawable){
                    Bitmap bitmap=((android.graphics.drawable.BitmapDrawable)page).getBitmap();
                    assertEquals(Math.round(420*1.5f),bitmap.getWidth());
                    assertEquals(Math.round(595*1.5f),bitmap.getHeight());
                    rendered[0]=!bitmap.isRecycled();
                }
            });
            if(rendered[0])break;
            android.os.SystemClock.sleep(100);
        }while(android.os.SystemClock.uptimeMillis()<deadline);
        assertTrue("The actual A5 bulletin preview rendered",rendered[0]);
        androidx.test.espresso.Espresso.pressBack();
        assertFooter();
        onView(withContentDescription("Назва парафії")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(withText("Собор")));
        androidx.test.espresso.Espresso.pressBack();
        rule.getScenario().onActivity(a->{assertNull(a.calendarPrintForm);assertNull(a.pendingCalendarPrint);});
    }
    @Test public void tallFormAndNumericKeyboardDoNotHideFooter(){
        openFromMonth();
        String cfg=configuration();
        rule.getScenario().onActivity(a->{
            android.content.res.Configuration c=a.getResources().getConfiguration();
            android.util.Log.i("PersonalCalendarQA","Print form "+cfg+" viewport="+c.screenWidthDp+"x"+c.screenHeightDp+" font="+c.fontScale+" orientation="+c.orientation);
            if(!cfg.equals("normal")){
                assertTrue("Font scaling applied: "+c.fontScale,c.fontScale>=1.55f);
                assertEquals(cfg.contains("landscape")?android.content.res.Configuration.ORIENTATION_LANDSCAPE:
                    android.content.res.Configuration.ORIENTATION_PORTRAIT,c.orientation);
                assertTrue("Small device",Math.min(c.screenWidthDp,c.screenHeightDp)<=380);
            }
        });
        onView(withContentDescription("Рік")).inRoot(isDialog()).perform(click());
        // Real IME on the Android 35 runner when available, not a mock margin.
        if(Build.VERSION.SDK_INT>=30){
            boolean[] shown={false};
            long until=android.os.SystemClock.uptimeMillis()+3000;
            do{
                onView(withContentDescription("Рік")).inRoot(isDialog()).check((view,error)->{
                    if(error!=null)throw error;
                    assertTrue("Year field is focused",view.hasFocus());
                    android.view.WindowInsets insets=view.getRootWindowInsets();
                    shown[0]=insets!=null&&insets.isVisible(android.view.WindowInsets.Type.ime());
                });
                if(!shown[0])android.os.SystemClock.sleep(60);
            }while(!shown[0]&&android.os.SystemClock.uptimeMillis()<until);
            android.util.Log.i("PersonalCalendarQA","Print IME visible="+shown[0]+" profile="+cfg);
            if(!cfg.equals("normal"))assertTrue("Numeric keyboard is actually visible in "+cfg,shown[0]);
        }
        assertFooter();
        onView(withContentDescription("Рік")).inRoot(isDialog()).perform(closeSoftKeyboard());
        onView(withContentDescription("Мова видання")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        assertFooter();
        onView(withContentDescription("Закрити")).inRoot(isDialog()).perform(click());
    }
    @Test public void previewAndCancellingRealDocumentPickerKeepTheDraft() throws Exception {
        openFromMonth();
        onView(withContentDescription("Рік")).inRoot(isDialog())
            .perform(click(),replaceText("2028"),closeSoftKeyboard());
        onView(withContentDescription("Період")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("Лютий")).inRoot(isPlatformPopup()).perform(click());
        onView(withContentDescription("Тип видання")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("Ілюстрований перекидний календар")).inRoot(isPlatformPopup()).perform(click());
        onView(withContentDescription("Кольоровий друк")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("Перегляд PDF")).inRoot(isDialog()).perform(click());
        waitForPage("Сторінка 1 із 2 · перейти");
        onView(withText("Наступна сторінка")).inRoot(isDialog()).perform(click());
        waitForPage("Сторінка 2 із 2 · перейти");
        // Both the form and its preview own a close button. Close only the
        // topmost window via Back; reopening must not switch the edition.
        androidx.test.espresso.Espresso.pressBack();
        assertFooter();
        onView(withText("Створити PDF")).inRoot(isDialog()).perform(click());
        // The destination picker now opens only after real PDF preparation
        // and PdfRenderer validation, which may take time on slow hardware.
        long deadline=android.os.SystemClock.uptimeMillis()+90000;
        boolean picker=false;
        while(android.os.SystemClock.uptimeMillis()<deadline){
            for(String line:shell("dumpsys activity activities").split("\\n"))
                if(line.contains("ResumedActivity")&&line.contains("documentsui")&&
                    (line.contains("PickActivity") || (Build.VERSION.SDK_INT<=25 && line.contains("DocumentsActivity"))))picker=true;
            if(picker)break;
            android.os.SystemClock.sleep(75);
        }
        assertTrue("Android document picker actually opened",picker);
        final String[] preparedName={null};
        rule.getScenario().onActivity(a->{
            assertNotNull(a.pendingCalendarPrint);
            preparedName[0]=a.pendingCalendarPrint.getString("preparedPdf");
            try{
                java.io.File prepared=PrintScratch.prepared(a.getCacheDir(),preparedName[0]);
                PrintFileTransaction.Fingerprint fingerprint=PrintFileTransaction.inspect(prepared);
                assertEquals(fingerprint.bytes,a.pendingCalendarPrint.getLong("preparedBytes"));
                assertEquals(fingerprint.sha256,a.pendingCalendarPrint.getString("preparedSha256"));
            }catch(java.io.IOException failure){throw new AssertionError(failure);}
        });
        if(Build.VERSION.SDK_INT<=25){
            // Nougat can show a drawer or keyboard before leaving DocumentsUI.
            android.os.SystemClock.sleep(1200);
            for(int attempt=0;attempt<4;attempt++){
                String state=shell("dumpsys activity activities");
                boolean documents=false;
                for(String line:state.split("\\n"))
                    if(line.contains("ResumedActivity") && line.contains("documentsui"))documents=true;
                if(!documents)break;
                shell("input keyevent KEYCODE_BACK");
                android.os.SystemClock.sleep(900);
            }
        } else shell("input keyevent KEYCODE_BACK");
        assertFooter();
        rule.getScenario().onActivity(a->{
            assertNull(a.pendingCalendarPrint);
            try{PrintScratch.prepared(a.getCacheDir(),preparedName[0]);fail("Cancelled prepared PDF remained");}
            catch(java.io.IOException expected){}
            assertNotNull(a.calendarPrintForm);
            android.os.Bundle b=a.calendarPrintForm.get();
            assertEquals("2028",b.getString("year_text"));
            assertEquals(2,b.getInt("month"));
            assertEquals(CalendarPrintPdf.FLIP,b.getInt("mode"));
            assertFalse(b.getBoolean("color"));
        });
        onView(withContentDescription("Закрити")).inRoot(isDialog()).perform(click());
    }
    @Test public void livesEditionUsesBookFormatsAndSurvivesRecreation(){
        openFromMonth();
        onView(withContentDescription("Тип видання")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("Богослужбовий календар із житіями святих")).inRoot(isPlatformPopup()).perform(click());
        onView(withContentDescription("Формат паперу")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("A4")).inRoot(isPlatformPopup()).perform(click());
        onView(withContentDescription("Іконографія")).inRoot(isDialog())
            .check(matches(withEffectiveVisibility(Visibility.GONE)));
        java.util.concurrent.atomic.AtomicBoolean ownerDestroyed=new java.util.concurrent.atomic.AtomicBoolean();
        rule.getScenario().onActivity(a->{
            assertEquals("The live form has one owner cleanup",1,a.calendarPrintCleanups.size());
            a.calendarPrintCleanups.add(()->ownerDestroyed.set(true));
        });
        rule.getScenario().recreate();
        assertTrue("Activity destruction cancels its owned print work",ownerDestroyed.get());
        assertFooter();
        rule.getScenario().onActivity(a->{
            assertEquals("Restored form has a fresh owner, not old callbacks",1,a.calendarPrintCleanups.size());
            assertNull("Rotation alone cannot launch a destination picker",a.pendingCalendarPrint);
            android.os.Bundle b=a.calendarPrintForm.get();
            assertEquals(CalendarPrintPdf.LIVES,b.getInt("mode"));
            assertEquals(CalendarPrintPdf.A4,b.getInt("paper"));
        });
        onView(withContentDescription("Закрити")).inRoot(isDialog()).perform(click());
    }
    private void waitForPage(String page){
        long deadline=android.os.SystemClock.uptimeMillis()+12000;
        androidx.test.espresso.NoMatchingViewException missing=null;
        do{
            try{
                onView(withText(page)).inRoot(isDialog()).check(matches(isDisplayed()));
                return;
            }catch(androidx.test.espresso.NoMatchingViewException next){
                missing=next;
                android.os.SystemClock.sleep(80);
            }
        }while(android.os.SystemClock.uptimeMillis()<deadline);
        assertNotNull(missing);throw missing;
    }
    @Test public void compactDialogReservesFooterBeforeLongScroll(){
        rule.getScenario().onActivity(a->{
            CalendarUi ui=a.ui;
            LinearLayout body=ui.page();
            for(int i=0;i<40;i++)ui.above(body,ui.body("Option "+i,ui.ink),6);
            CalendarDialog compact=new CalendarDialog(a,"Compact-long test",ui.scroll(body),true);
            compact.action("Done QA",compact::dismiss);compact.secondaryAction("Preview QA",()->{});
            compact.show();
        });
        onView(withText("Done QA")).inRoot(isDialog()).check(matches(isCompletelyDisplayed()));
        onView(withText("Preview QA")).inRoot(isDialog()).check(matches(isCompletelyDisplayed()));
        onView(withText("Option 39")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo());
        onView(withText("Done QA")).inRoot(isDialog()).check(matches(isCompletelyDisplayed())).perform(click());
    }
    private static String configuration(){
        String tag=InstrumentationRegistry.getArguments().getString("printConfiguration","normal");
        if(!tag.matches("[a-z0-9-]{1,32}"))throw new AssertionError("Configuration label");
        return tag;
    }
    private void capture(String tag) throws Exception {
        Bitmap b=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(b);
        try{
            Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
            ContentValues meta=new ContentValues();
            meta.put(MediaStore.Images.Media.DISPLAY_NAME,tag+".png");
            meta.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            meta.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/KalendarThemeQA");
            Uri u=ctx.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,meta);
            assertNotNull(u);
            try(OutputStream out=ctx.getContentResolver().openOutputStream(u)){
                assertNotNull(out);assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
            }
        }finally{b.recycle();}
    }
}
