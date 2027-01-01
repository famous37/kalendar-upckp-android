package com.shlemko.upckpcalendar;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.widget.ImageView;
import android.widget.Spinner;
import androidx.test.espresso.ViewInteraction;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Rule;
import org.junit.Test;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.RootMatchers.isPlatformPopup;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.*;

public class PublicationMenusTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private static ViewInteraction tagged(String tag){
        return onView(withTagValue(is((Object)tag))).inRoot(isDialog());
    }
    @Test public void allPublicationsExposeTheSameActions()throws Exception{
        for(String publication:new String[]{"calendar","prayer","bulletin"}){
            rule.getScenario().onActivity(a->{
                if(publication.equals("calendar"))CalendarPrint.show(a,a.date.jdn);
                else if(publication.equals("prayer"))PrayerPrint.show(a);
                else ParishBulletin.show(a);
            });
            for(String tag:new String[]{"print_actions","print_preview","print_create"})
                tagged(tag).check(matches(isCompletelyDisplayed()));
            tagged("print_paper").check(matches(isAssignableFrom(Spinner.class)));
            UnifiedMenusTest.snapshot("print-"+publication);
            pressBack();
        }
    }
    @Test public void rotationPreservesCustomTextAndReturnsToTheSameQuotation(){
        int day=ReaderTestActions.civilJdn(2027,1,3);
        rule.getScenario().onActivity(a->{a.selectDay(day);DailyBibleQuote.open(a,a.date);});
        tagged("daily_bible_quote_card").perform(ReaderTestActions.safeScrollTo(),click());
        tagged("card_content").perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("Власна цитата")).inRoot(isPlatformPopup()).perform(click());
        tagged("card_quotation").perform(ReaderTestActions.safeScrollTo(),
            androidx.test.espresso.action.ViewActions.replaceText("Текст листівки"),
            androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
        tagged("card_source").perform(ReaderTestActions.safeScrollTo(),
            androidx.test.espresso.action.ViewActions.replaceText("Покликання"),
            androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
        rule.getScenario().recreate();
        tagged("card_quotation").check(matches(withText("Текст листівки")));
        tagged("card_source").check(matches(withText("Покликання")));
        tagged("card_content").check((v,err)->{
            if(err!=null)throw err;
            assertEquals(3,((Spinner)v).getSelectedItemPosition());
        });
        pressBack();
        tagged("daily_bible_quote_card").perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        pressBack();
        rule.getScenario().onActivity(a->{assertNull(a.cardDraft);assertEquals(day,a.date.jdn);});
    }
    private static Bitmap image(String tag){
        Bitmap[] current={null};
        tagged(tag).check((v,err)->{
            if(err!=null)throw err;
            ImageView image=(ImageView)v;
            if(image.getDrawable() instanceof BitmapDrawable)
                current[0]=((BitmapDrawable)image.getDrawable()).getBitmap();
        });
        return current[0];
    }
    @Test public void quotesOpenTheSelectedDayAndTheDisplayedPixelsReachFullPreview()throws Exception{
        int day=ReaderTestActions.civilJdn(2027,1,3);
        rule.getScenario().onActivity(a->{a.selectDay(day);DailyBibleQuote.open(a,a.date);});
        UnifiedMenusTest.snapshot("quotes");
        for(int source:new int[]{1,2}){
            String key=source==1?"bible":"fathers";
            String prefix="daily_"+key+"_quote";
            String[] expected=new String[2];
            for(int i=0;i<2;i++){
                final int index=i;
                tagged(prefix+(index==0?"_text":"_citation")).check((v,err)->{
                    if(err!=null)throw err;
                    expected[index]=((android.widget.TextView)v).getText().toString();
                });
            }
            tagged(prefix+"_card").perform(ReaderTestActions.safeScrollTo(),click());
            tagged("card_content").check((v,err)->{
                if(err!=null)throw err;
                assertEquals(source,((Spinner)v).getSelectedItemPosition());
            });
            if(source==2){
                tagged("card_format").perform(ReaderTestActions.safeScrollTo(),click());
                onData(org.hamcrest.Matchers.anything()).inRoot(isPlatformPopup()).atPosition(2).perform(click());
            }
            int height=source==1?1080:1920;
            long limit=SystemClock.uptimeMillis()+20000;
            Bitmap png;
            do{
                SystemClock.sleep(100);png=image("card_preview");
            }while((png==null||png.getHeight()!=height)&&SystemClock.uptimeMillis()<limit);
            assertNotNull(png);assertEquals(height,png.getHeight());assertEquals(1080,png.getWidth());
            tagged("card_preview").check((v,err)->{
                if(err!=null)throw err;
                for(String text:expected)assertTrue(v.getContentDescription().toString().contains(text));
            });
            tagged("card_save").check(matches(isEnabled()));
            UnifiedMenusTest.snapshot("card-"+key);
            tagged("card_open_preview").perform(click());
            tagged("card_full_preview").check(matches(isDisplayed()));
            assertSame(png,image("card_full_preview"));
            if("true".equals(InstrumentationRegistry.getArguments().getString("offlineAudit"))){
                File dir=InstrumentationRegistry.getInstrumentation().getTargetContext().getFilesDir();
                try(FileOutputStream out=new FileOutputStream(new File(dir,"art-"+key+".png"))){
                    assertTrue(png.compress(Bitmap.CompressFormat.PNG,100,out));
                }
            }
            pressBack();tagged("card_save").check(matches(isDisplayed()));
            pressBack();tagged(prefix+"_share").check(matches(isDisplayed()));
            rule.getScenario().onActivity(a->assertEquals(day,a.date.jdn));
        }
        pressBack();
    }
}
