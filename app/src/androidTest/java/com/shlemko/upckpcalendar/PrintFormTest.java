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
import static androidx.test.espresso.matcher.ViewMatchers.*;

public class PrintFormTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private void openFromMonth(){
        onView(withContentDescription("Місяць")).perform(click());
        onView(withText("Календар для друку")).perform(ReaderTestActions.safeScrollTo(),click());
        assertFooter();
    }
    private void assertFooter(){
        for(String name:new String[]{"Перегляд PDF","Створити PDF"}){
            onView(withText(name)).inRoot(isDialog()).check(matches(isCompletelyDisplayed()));
            onView(withText(name)).inRoot(isDialog()).check((v,error)->{
                if(error!=null)throw error;
                Rect shown=new Rect();
                assertTrue(name,v.getGlobalVisibleRect(shown));
                assertEquals(name+" clipped height",v.getHeight(),shown.height());
                assertTrue("48dp hit target",v.getHeight()>=Math.round(48*v.getResources().getDisplayMetrics().density));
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
            onData(is("Ілюстрований перекидний календар")).perform(click());
            onView(withContentDescription("Іконографія")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo()).check(matches(isChecked()));
            onView(withContentDescription("Кольоровий друк")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo()).check(matches(isChecked())).perform(click()).check(matches(isNotChecked()));
            onView(allOf(withText("Вимкнено"),isDescendantOfA(withTagValue(is((Object)"print_color_toggle")))))
                .inRoot(isDialog()).check(matches(isDisplayed()));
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
        onView(withContentDescription("Рік")).inRoot(isDialog()).check((view,error)->{
            if(error!=null)throw error;
            assertTrue("Year field is focused",view.hasFocus());
            if(Build.VERSION.SDK_INT>=30){
                android.view.WindowInsets insets=view.getRootWindowInsets();
                boolean visible=insets!=null&&insets.isVisible(android.view.WindowInsets.Type.ime());
                android.util.Log.i("PersonalCalendarQA","Print IME visible="+visible);
            }
        });
        assertFooter();
        onView(withContentDescription("Рік")).inRoot(isDialog()).perform(closeSoftKeyboard());
        onView(withContentDescription("Мова видання")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        assertFooter();
        onView(withContentDescription("Закрити")).inRoot(isDialog()).perform(click());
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
