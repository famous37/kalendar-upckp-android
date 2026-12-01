package com.shlemko.upckpcalendar;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.matcher.ViewMatchers.*;
@RunWith(AndroidJUnit4.class)
public class IconViewerTest {
    @Rule public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);
    @Test public void tapClosesIconViewer() {
        final String[] title = new String[1];
        rule.getScenario().onActivity(a -> {
            a.selectDay(CalendarMath.gregorianToJdn(2026,4,12));
            Artwork.Work work=Artwork.forDate(a,a.date);
            assertNotNull(work);
            title[0]=Artwork.title(work);
            IconViewer.open(a,work);
        });
        onView(withContentDescription(title[0])).check(matches(isDisplayed())).perform(click());
        onView(withContentDescription(title[0])).check(doesNotExist());
    }
    @Test public void defaultCalendarStyleIsJulian() {
        assertEquals(CalendarStyle.JULIAN, CalendarStyle.of(0));
        assertEquals(CalendarStyle.JULIAN, CalendarStyle.of(-1));
    }
}
