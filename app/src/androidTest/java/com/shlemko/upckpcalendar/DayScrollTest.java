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
    @Test public void historicalAnniversariesOpenDirectlyAndLeaveTheViewedDateInPlace(){
        int jdn=CalendarMath.gregorianToJdn(2027,1,1);
        rule.getScenario().onActivity(a->a.selectDay(jdn));
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"day_history"))).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"day_history_events")))
            .inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).check(matches(isDisplayed()));
        androidx.test.espresso.Espresso.pressBack();
        rule.getScenario().onActivity(a->assertEquals(jdn,a.date.jdn));
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"day_center"))).perform(click());
        rule.getScenario().onActivity(a->assertEquals(ChurchDate.today(),a.date.jdn));
    }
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
    @Test public void consecutiveDateTransitionsReachLeapDayAndMarch() {
        android.app.Instrumentation runner=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation();
        int first=CalendarMath.gregorianToJdn(2028,2,24);
        long[] samples=new long[12];
        long before=android.os.Debug.getPss();
        for(int i=0;i<samples.length;i++) {
            int target=first+i;
            long start=android.os.SystemClock.elapsedRealtimeNanos();
            rule.getScenario().onActivity(a->a.selectDay(target));
            runner.waitForIdleSync();
            samples[i]=(android.os.SystemClock.elapsedRealtimeNanos()-start)/1000;
            rule.getScenario().onActivity(a->{
                assertEquals(target,a.date.jdn);
                assertEquals(MainActivity.Screen.DAY,a.screen);
                DayList day=a.getWindow().getDecorView().findViewWithTag("day_list");
                assertNotNull(day);
                java.util.List<String> rows=a.date.record(a.data).saints;
                int inHeading=0;
                if(target==CalendarMath.gregorianToJdn(2028,3,1)){
                    // 17 February Julian. The fixed title and the row both identify Theodore.
                    String name=CommemorationUi.fixedSaint(a.date);
                    assertEquals("Великомученика Феодора Тирона",name);
                    assertEquals("velykomuchenyk-feodor-tyron",LifeLinks.find(a,a.date,name));
                    for(String row:rows)if("velykomuchenyk-feodor-tyron".equals(LifeLinks.find(a,a.date,row)))inHeading++;
                    assertEquals(1,inHeading);
                    assertTrue(androidx.test.espresso.matcher.ViewMatchers.hasDescendant(
                            androidx.test.espresso.matcher.ViewMatchers.withText(name)).matches(day));
                }
                assertEquals(rows.size()+2-inHeading,day.getAdapter().getItemCount());
            });
        }
        // Time to the UI queue becoming idle, not frame latency or a release SLA.
        android.util.Log.i("PersonalCalendarQA","TransitionsUs="+java.util.Arrays.toString(samples)
                +" pssBeforeKiB="+before+" pssAfterKiB="+android.os.Debug.getPss());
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
