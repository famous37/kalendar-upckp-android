package com.shlemko.upckpcalendar;

import android.view.View;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.action.ViewActions.click;

@RunWith(AndroidJUnit4.class)
public class DayScrollTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void longDayScrollsWithoutTurningAndFooterRemainsReachable(){
        int[] selected=new int[2];
        rule.getScenario().onActivity(a->{
            a.navigate(MainActivity.Screen.DAY);
            int start=CalendarMath.gregorianToJdn(2027,1,1);
            for(int j=start;j<start+365;j++){
                int count=new ChurchDate(j).record(a.data).saints.size();
                if(count>selected[1]){selected[0]=j;selected[1]=count;}
            }
            assertTrue(selected[1]>8);a.selectDay(selected[0]);
            DayList list=a.getWindow().getDecorView().findViewWithTag("day_list");
            assertEquals(selected[1]+2,list.getAdapter().getItemCount());
        });
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"day_list"))).perform(verticalSwipe());
        rule.getScenario().onActivity(a->{
            assertEquals(selected[0],a.date.jdn);
            DayList list=a.getWindow().getDecorView().findViewWithTag("day_list");
            assertTrue(list.canScrollVertically(-1));
            list.stopScroll();list.showFooter();
        });
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"day_article_entry"))).check(matches(isDisplayed())).perform(click());
        rule.getScenario().onActivity(a->assertEquals(MainActivity.Screen.ARTICLE,a.screen));
    }
    private static androidx.test.espresso.ViewAction verticalSwipe(){
        androidx.test.espresso.action.CoordinatesProvider start=v->point(v,.52f,.76f);
        androidx.test.espresso.action.CoordinatesProvider end=v->point(v,.49f,.29f);
        return new androidx.test.espresso.action.GeneralSwipeAction(androidx.test.espresso.action.Swipe.FAST,start,end,androidx.test.espresso.action.Press.FINGER);
    }
    private static float[] point(View v,float x,float y){
        int[] p=new int[2];v.getLocationOnScreen(p);
        return new float[]{p[0]+v.getWidth()*x,p[1]+v.getHeight()*y};
    }
}
