package com.shlemko.upckpcalendar;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;
import android.os.SystemClock;
import android.widget.TextView;
import android.view.View;
import androidx.test.platform.app.InstrumentationRegistry;

@RunWith(AndroidJUnit4.class)
public class NextCalendarTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private void pascha(){
        rule.getScenario().onActivity(a->a.selectDay(CalendarMath.gregorianToJdn(2027,5,2)));
    }
    private void title(String label){
        onView(withText(label)).inRoot(isDialog()).check(matches(isDisplayed()));
    }
    @Test public void openLocalModulesAndReturn(){
        pascha();
        rule.getScenario().onActivity(a->PersonalCalendar.show(a));
        title("Пом’яник та іменини");pressBack();
        rule.getScenario().onActivity(a->LocalBackup.show(a));
        title("Резервна копія");pressBack();
        rule.getScenario().onActivity(a->YearOverview.show(a));
        title("Огляд року");pressBack();
        rule.getScenario().onActivity(a->IconGallery.show(a));
        title("Галерея ікон");pressBack();
        rule.getScenario().onActivity(a->ShareCard.show(a));
        title("Листівка дня");pressBack();
        rule.getScenario().onActivity(a->assertEquals(2027,a.date.civil[0]));
    }
    @Test public void offlineScriptureAndService(){
        pascha();
        rule.getScenario().onActivity(a->ServicePage.show(a,a.date));
        title("До богослужіння");
        onView(withText("Піснеспіви дня")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        title("Піснеспіви дня");pressBack();pressBack();
        rule.getScenario().onActivity(a->LiturgicalDetails.show(a,a.date));
        onView(withText(allOf(containsString("Ін."),containsString("1:1–17")))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        title("Святе Письмо");
        long until=SystemClock.elapsedRealtime()+12000;
        while(true){
            try{
                onView(withText(containsString("1:17  "))).inRoot(isDialog()).check(matches(isAssignableFrom(TextView.class)));
                break;
            }catch(androidx.test.espresso.NoMatchingViewException e){
                if(SystemClock.elapsedRealtime()>until)throw e;
                SystemClock.sleep(200);
            }
        }
        pressBack();pressBack();
    }
}
