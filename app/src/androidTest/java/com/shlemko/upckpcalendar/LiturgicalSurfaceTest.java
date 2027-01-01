package com.shlemko.upckpcalendar;

import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class LiturgicalSurfaceTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private void date(int year,int month,int day){
        rule.getScenario().onActivity(a->a.selectDay(ReaderTestActions.civilJdn(year,month,day)));
    }
    private void rubrics(){
        onView(withText("Читання дня")).check(doesNotExist());
        onView(withTagValue(is((Object)"day_fasting_guidance"))).check(doesNotExist());
        onView(withText("Читання дня і піст")).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("Піст")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Читання дня")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("Читання дня")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Вінчання")).inRoot(isDialog()).check(doesNotExist());
        onView(withText("Ранг богослужіння")).inRoot(isDialog()).check(doesNotExist());
        onView(withText("Настанови щодо посту")).inRoot(isDialog()).check(doesNotExist());
    }
    @Test public void uocKp2018HolySaturdayThenPaschaReadingsHaveTheirOwnDates() {
        // Kyiv Patriarchate calendar 2018, printed folios 92–93.
        date(2018,4,7);rubrics();
        onView(withText(containsString("7 квітня 2018"))).inRoot(isDialog()).check(matches(isDisplayed()));
        // The heading and the actual notes are available without an expansion tap.
        onView(withText("Порядок богослужінь і примітки")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(allOf(isDisplayed(),not(isClickable()))));
        onView(withText(startsWith("Божественна літургія святителя Василія Великого")))
            .inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        onView(withText("Літургія · Апостол дня: Рим. 6:3–11")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        onView(withText("Літургія · Апостол свята: Євр. 2:11–18")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        pressBack();
        onView(withText("Читання дня і піст")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withTagValue(is((Object)"day_fasting_guidance"))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onView(withTagValue(is((Object)"fasting_guidance_page"))).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Вінчання")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        pressBack();
        onView(withText("Читання дня і піст")).inRoot(isDialog()).check(matches(isDisplayed()));
        pressBack();
        onView(withContentDescription("Наступний день")).perform(ReaderTestActions.safeScrollTo(),click());
        rubrics();
        onView(withText(containsString("8 квітня 2018"))).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText(allOf(containsString("Діян."),containsString("1:1–8")))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        onView(withText(allOf(containsString("Ін."),containsString("1:1–17")))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
    }

    @Test public void annunciationGoodFridayIncludesTwelvePassionReadingsAndOneUnnumberedFeastGospel(){
        date(2034,4,7);rubrics();
        onView(withText("Читання утрені")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo())
            .check((heading,error)->{
                if(error!=null)throw error;
                LinearLayout parent=(LinearLayout)heading.getParent();
                int numbered=0,index7=-1,index8=-1,festal=-1;
                boolean inSection=false;
                for(int i=0;i<parent.getChildCount();i++){
                    if(parent.getChildAt(i)==heading){inSection=true;continue;}
                    if(!inSection||!(parent.getChildAt(i) instanceof TextView))continue;
                    String text=((TextView)parent.getChildAt(i)).getText().toString();
                    if(text.equals("Великі часи"))break;
                    if(text.matches("^\\d+\\. .*"))numbered++;
                    if(text.startsWith("7. "))index7=i;
                    if(text.startsWith("8. "))index8=i;
                    if(text.equals("Євангеліє свята: Лк. 1:39–49, 56"))festal=i;
                }
                assertEquals(12,numbered);
                assertTrue("Festal Gospel is between the seventh and eighth",index7>=0&&index7<festal&&festal<index8);
            });
        onView(withText("Великі часи")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo())
            .check(matches(isDisplayed()));
    }
}
