package com.shlemko.upckpcalendar;

import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;

@RunWith(AndroidJUnit4.class)
public class CalendarDialogTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void commonHeaderAndReadingTypography(){
        rule.getScenario().onActivity(a->{
            CalendarUi ui=a.ui;
            LinearLayout body=ui.page();
            TextView text=ui.reading("Reading sample",a.fontSize(),ui.ink);
            assertSame(ui.readingFont(),text.getTypeface());
            assertEquals(ui.ink,text.getCurrentTextColor());
            EditText field=ui.field();
            assertTrue(field.getMinHeight()>=ui.dp(48));
            assertEquals(ui.ink,field.getCurrentTextColor());
            body.addView(text);body.addView(field);
            CalendarDialog modal=new CalendarDialog(a,"Modal QA",ui.scroll(body));
            modal.show();
            assertTrue(modal.dialog.isShowing());
        });
        onView(withText("Modal QA")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Reading sample")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(org.hamcrest.Matchers.allOf(isAssignableFrom(android.widget.ImageButton.class),
            withParent(hasDescendant(withText("Modal QA"))))).inRoot(isDialog()).perform(click());
    }
    @Test public void dateDialogDoesNotChangeCalendarPreferenceUntilSelection(){
        rule.getScenario().onActivity(a->{
            CalendarStyle original=CalendarPreferences.style(a);
            DateNavigation.show(a,CalendarMath.gregorianToJdn(2026,12,7),false);
            assertSame(original,CalendarPreferences.style(a));
        });
        onView(withText("2026")).inRoot(isDialog()).check(matches(isDisplayed()));
        androidx.test.espresso.Espresso.pressBack();
    }
}
