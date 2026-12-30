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
    @Test public void searchAndReferenceLibrary(){
        pascha();
        rule.getScenario().onActivity(AdvancedSearch::show);
        title("Розширений пошук");pressBack();
        rule.getScenario().onActivity(SaintLibrary::show);
        title("Синаксар");pressBack();
        rule.getScenario().onActivity(DayLayout::show);
        title("Вигляд дня");pressBack();
        rule.getScenario().onActivity(OfflinePacks::show);
        title("Матеріяли офлайн");pressBack();
        rule.getScenario().onActivity(a->assertEquals(5,a.date.civil[1]));
    }
    @Test public void nameDayFromLifeUsesTheChosenCommemoration(){
        int selected=CalendarMath.gregorianToJdn(2027,1,14);
        rule.getScenario().onActivity(a->{a.selectDay(selected);SaintLibrary.show(a);});
        onView(withText("Святитель Василій Великий")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo(),click());
        onView(allOf(withText("Додати іменини"),hasSibling(withText("12 лютого 2027"))))
                .inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("2027-02-12")).inRoot(isDialog()).check(matches(isAssignableFrom(android.widget.EditText.class)));
        onView(withText("Святитель Василій Великий")).inRoot(isDialog())
                .check(matches(isAssignableFrom(android.widget.EditText.class)));
        rule.getScenario().onActivity(a->assertEquals(selected,a.date.jdn));
    }
    @Test public void serviceRolesKeepTheSelectedDay(){
        pascha();
        for(int i=0;i<3;i++){
            int role=i;
            rule.getScenario().onActivity(a->OfficeReader.show(a,a.date,role));
            title(ServicePlan.roles(false)[i]);
            pressBack();
        }
        rule.getScenario().onActivity(a->assertEquals(CalendarMath.gregorianToJdn(2027,5,2),a.date.jdn));
    }
    @Test public void printAndAlerts(){
        pascha();
        rule.getScenario().onActivity(ParishBulletin::show);
        title("Парафіяльний вісник");pressBack();
        rule.getScenario().onActivity(ReminderExport::show);
        onView(withText(startsWith("Вибрані нагадування · "))).inRoot(isDialog()).check(matches(isDisplayed()));
        pressBack();
    }
    @Test public void readPsalterWithoutNetwork(){
        pascha();
        rule.getScenario().onActivity(a->PsalterReader.show(a,a.date));
        title("Псалтир");
        long limit=SystemClock.elapsedRealtime()+15000;
        while(true){
            try{
                onView(withText("Кафизма 17")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
                break;
            }catch(androidx.test.espresso.NoMatchingViewException missing){
                if(SystemClock.elapsedRealtime()>limit)throw missing;
                SystemClock.sleep(150);
            }
        }
        title("Кафизма 17");
        onView(withText("Псалом 118")).inRoot(isDialog()).check(matches(isDisplayed()));
        pressBack();pressBack();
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
