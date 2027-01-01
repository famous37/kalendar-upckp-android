package com.shlemko.upckpcalendar;

import android.view.View;
import android.widget.LinearLayout;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MonthGeometryTest {
    @Rule public final ActivityScenarioRule<MainActivity> activity=new ActivityScenarioRule<>(MainActivity.class);

    @Test public void novemberBeginningOnSundayHasSevenSpacedColumnsAndCompactWeeks() {
        activity.getScenario().onActivity(a -> {
            a.selectDay(CalendarMath.gregorianToJdn(2026,11,1));
        });
        onView(withContentDescription("Місяць")).perform(click());
        onView(withId(R.id.month_grid)).check(matches(isDisplayed()));
        activity.getScenario().onActivity(a -> {
            LinearLayout grid=a.findViewById(R.id.month_grid);
            assertNotNull(grid);
            LinearLayout week=(LinearLayout)grid.getChildAt(2);
            LinearLayout next=(LinearLayout)grid.getChildAt(4);
            assertEquals(7,week.getChildCount());
            assertEquals("Empty cells must not stretch the first week",next.getHeight(),week.getHeight(),a.ui.dp(2));
            assertTrue("A week should fit its two dates and mark",week.getHeight()<a.ui.dp(106));
            int previousRight=0;
            for (int column=0; column<7; column++) {
                View cell=next.getChildAt(column);
                assertTrue("Every date has a 48dp-wide touch target",cell.getWidth()>=a.ui.dp(48)-1);
                assertTrue("Every date has a 48dp-high touch target",cell.getHeight()>=a.ui.dp(48));
                assertEquals(previousRight,cell.getLeft());
                previousRight=cell.getRight();
            }
        });
    }

    private static float[] point(View cell,float fraction){
        int[] xy=new int[2];cell.getLocationOnScreen(xy);
        return new float[]{xy[0]+cell.getWidth()*fraction,xy[1]+cell.getHeight()*.5f};
    }
    @Test public void repeatedTapsKeepGridAndOpenOnlyTheSelectedDate(){
        activity.getScenario().onActivity(a->{
            a.monthAnchor=CalendarMath.gregorianToJdn(2026,12,7);
            a.navigate(MainActivity.Screen.MONTH);
        });
        View[] grid={null};
        activity.getScenario().onActivity(a->grid[0]=a.findViewById(R.id.month_grid));
        // Moving inside one date past touch slop but below the page-turn
        // threshold must cancel the tap, while the very next tap still works.
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"month_day_9"))).perform(
            new androidx.test.espresso.action.GeneralSwipeAction(
                androidx.test.espresso.action.Swipe.FAST,
                v->point(v,.30f),v->point(v,.70f),androidx.test.espresso.action.Press.FINGER));
        activity.getScenario().onActivity(a->{
            assertSame(grid[0],a.findViewById(R.id.month_grid));
            assertEquals(CalendarMath.gregorianToJdn(2026,12,7),a.monthAnchor);
        });
        for(int day:new int[]{8,9,10,9,7}){
            onView(withTagValue(org.hamcrest.Matchers.is((Object)("month_day_"+day)))).perform(click());
            activity.getScenario().onActivity(a->{
                assertSame(grid[0],a.findViewById(R.id.month_grid));
                assertEquals(CalendarMath.gregorianToJdn(2026,12,day),a.monthAnchor);
                for(int i=1;i<=31;i++)assertEquals(i==day,grid[0].findViewWithTag("month_day_"+i).isSelected());
            });
        }
        onView(withText(R.string.open_day)).perform(ReaderTestActions.safeScrollTo(),click());
        activity.getScenario().onActivity(a->assertEquals(CalendarMath.gregorianToJdn(2026,12,7),a.date.jdn));
    }
}
