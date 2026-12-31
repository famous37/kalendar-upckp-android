package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.HorizontalScrollView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.hamcrest.Description;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.RootMatchers.isPlatformPopup;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class CalendarNavigationPolishTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private static final String[] KEYS={"calendar_style","language","theme","fontSize","favorite_old_dates","show_icons","church_first"};
    private SharedPreferences prefs;
    private Map<String,?> before;
    @Before public void setup(){
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        prefs=CalendarPreferences.prefs(c);before=prefs.getAll();
        assertTrue(prefs.edit().putInt("calendar_style",0).putString("language","uk").putInt("theme",1)
            .putInt("fontSize",18).putBoolean("show_icons",false).putBoolean("church_first",true).remove("favorite_old_dates").commit());
        rule.getScenario().recreate();
    }
    @After public void cleanup(){
        if(prefs==null)return;
        SharedPreferences.Editor e=prefs.edit();
        for(String key:KEYS){
            Object v=before.get(key);
            if(v instanceof Integer)e.putInt(key,(Integer)v);
            else if(v instanceof String)e.putString(key,(String)v);
            else if(v instanceof Boolean)e.putBoolean(key,(Boolean)v);
            else if(v instanceof Set){
                Set<String> saved=new HashSet<>();
                for(Object a:(Set<?>)v)if(a instanceof String)saved.add((String)a);
                e.putStringSet(key,saved);
            }else e.remove(key);
        }
        e.commit();
    }
    private static int civil(int y,int m,int d){return ReaderTestActions.civilJdn(y,m,d);}
    private void arrangeDay(int day){rule.getScenario().onActivity(a->a.selectDay(day));}
    private void assertDay(int expected){
        rule.getScenario().onActivity(a->{
            assertEquals(MainActivity.Screen.DAY,a.screen);
            assertEquals(expected,a.date.jdn);
        });
    }
    private static TypeSafeMatcher<CalendarIndex.Result> resultFor(int jdn){
        return new TypeSafeMatcher<CalendarIndex.Result>(){
            public boolean matchesSafely(CalendarIndex.Result result){return result.date.jdn==jdn;}
            public void describeTo(Description d){d.appendText("calendar result for JDN "+jdn);}
        };
    }
    private static void picker(){
        onView(withContentDescription(startsWith("Обрати цивільну дату,"))).perform(click());
        onView(withText("Перейти до дати")).inRoot(isDialog()).check(matches(isDisplayed()));
    }
    private static void number(String label,String value){
        onView(withContentDescription(label)).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),replaceText(value));
    }

    @Test public void relatedCommemorationsBackAndReturnAfterRecreation(){
        // 2027 Pascha 2 May -> fourth Sunday of Lent 11 April;
        // John Climacus' fixed 30 March (Julian) -> 12 April.
        int lenten=civil(2027,4,11),fixed=civil(2027,4,12);
        arrangeDay(lenten);
        onView(withText("Нерухома пам’ять")).perform(ReaderTestActions.safeScrollTo(),click());
        assertDay(fixed);
        onView(withText("Великопісне вшанування")).perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        rule.getScenario().recreate();
        pressBack();assertDay(lenten);
        onView(withText("Нерухома пам’ять")).perform(ReaderTestActions.safeScrollTo(),click());
        assertDay(fixed);
        onView(withText("Великопісне вшанування")).perform(ReaderTestActions.safeScrollTo(),click());
        assertDay(lenten);
    }

    @Test public void pickerRejectsCivilCenturyLeapAndAcceptsJulianLeap(){
        arrangeDay(civil(2100,2,28));
        picker();
        number("День","29");
        onView(withText("Обрати")).inRoot(isDialog()).check(matches(isNotEnabled()));
        onView(withText("Некоректна дата або дата поза підтримуваним діапазоном."))
            .inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        onView(withContentDescription("Вхідний календар")).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        onData(is("Юліянський")).inRoot(isPlatformPopup()).perform(click());
        onView(withText("Обрати")).inRoot(isDialog()).check((v,e)->{
            if(e!=null)throw e;
            assertTrue(v.isEnabled());
            AccessibilityNodeInfo node=v.createAccessibilityNodeInfo();
            try{assertEquals("android.widget.Button",node.getClassName().toString());}
            finally{node.recycle();}
        }).perform(click());
        assertDay(civil(2100,3,14));
        onView(withText("29 лютого")).check(matches(isDisplayed()));
    }

    @Test public void searchBackRetainsYearAndFixedBookmarkStaysInThatCivilYear(){
        int nativity=civil(2027,1,7);
        arrangeDay(nativity);
        onView(withContentDescription("Додати день до вибраного")).perform(click());
        arrangeDay(civil(2027,4,15));
        // Regardless of moving observances on the selected day, the fixed
        // occurrence is resolved inside 2027, not the next church year.
        rule.getScenario().onActivity(a->{
            assertTrue("Saving Nativity from its day stores the fixed commemoration",a.favorites().contains("12-25"));
            assertArrayEquals(new int[]{nativity},ChurchDate.favoritesInCivilYear("12-25",a.date));
        });
        onView(withContentDescription("Вибране")).perform(click());
        onView(withContentDescription("Юліянський: 25 грудня 2026 · Цивільна дата: 7 січня 2027"))
            .check(matches(isDisplayed()));
        onData(resultFor(nativity)).perform(click());
        assertDay(nativity);
        onView(withContentDescription("Пошук")).perform(click());
        onView(withContentDescription("Пошук у календарі")).perform(replaceText("Різдво"),closeSoftKeyboard());
        onData(resultFor(nativity)).perform(click());
        assertDay(nativity);
        picker();
        number("Рік","2028");
        onView(withText("Обрати")).inRoot(isDialog()).perform(click());
        assertDay(civil(2028,1,7));
        pressBack();
        rule.getScenario().onActivity(a->{
            assertEquals(MainActivity.Screen.SEARCH,a.screen);
            assertEquals("Різдво",a.query);
            assertEquals(2027,a.browseYear(true));
            android.widget.ListView list=a.findViewById(android.R.id.content).findViewWithTag("browse_list");
            assertNotNull(list);
            // The search is a virtualised list with a scrollable header. The
            // return path deliberately restores the old result position, which
            // may leave the search field detached. Verify the data before scrolling.
            boolean foundNativity=false;
            for(int i=0;i<list.getAdapter().getCount();i++){
                Object row=list.getAdapter().getItem(i);
                if(row instanceof CalendarIndex.Result){
                    CalendarIndex.Result result=(CalendarIndex.Result)row;
                    assertEquals("Returned search results remain in their original civil year",2027,result.date.civil[0]);
                    if(result.date.jdn==nativity)foundNativity=true;
                }
            }
            assertTrue("The former Nativity result is still present",foundNativity);
            list.setSelectionFromTop(0,0); // reveal the header without changing the query/year
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        onView(withContentDescription("Пошук у календарі")).check(matches(allOf(withText("Різдво"),isDisplayed())));
        onView(withText(allOf(startsWith("Знайдено"),endsWith("2027")))).check(matches(isDisplayed()));
        onData(resultFor(nativity)).perform(click());
        assertDay(nativity);
    }

    @Test public void civilMonthAcrossNewYearAndStyleLanguageSurviveBack(){
        arrangeDay(civil(2027,12,31));
        onView(withContentDescription("Місяць")).perform(click());
        onView(withText("Грудень 2027")).check(matches(isDisplayed()));
        onView(withContentDescription("Наступний місяць")).perform(click());
        onView(withText("Січень 2028")).check(matches(isDisplayed()));
        onView(withContentDescription(startsWith("Субота, 1 січня 2028,"))).perform(click());
        onView(withText("Відкрити день")).perform(ReaderTestActions.safeScrollTo(),click());
        assertDay(civil(2028,1,1));
        pressBack();
        onView(withText("Січень 2028")).check(matches(isDisplayed()));
        onView(withContentDescription("Налаштування")).perform(click());
        onView(withText("Календарний стиль")).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("Новоюліянський")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("EN")).perform(click());
        onView(withText("Calendar style")).perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        rule.getScenario().recreate();
        rule.getScenario().onActivity(a->{
            assertEquals(CalendarStyle.REVISED_JULIAN,a.date.calendarStyle);
            assertEquals("en",a.date.locale.getLanguage());
        });
        pressBack();
        onView(withText("January 2028")).check(matches(isDisplayed()));
        onView(withContentDescription(startsWith("Month and year,"))).perform(click());
        onView(withText("Today")).inRoot(isDialog()).perform(click());
        rule.getScenario().onActivity(a->assertEquals(ReaderTestActions.civilToday(),a.monthAnchor));
    }

    @Test public void monthPickerKeepsTheSelectedDayWhenDatesAreConfirmedUnchanged(){
        int selected=civil(2027,1,15);
        arrangeDay(selected);
        onView(withContentDescription("Місяць")).perform(click());
        onView(withContentDescription(containsString("Юліянський: 2 січня 2027 · Цивільна дата: 15 січня 2027")))
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        onView(withContentDescription(startsWith("Місяць і рік,")))
            .perform(ReaderTestActions.safeScrollTo(),click());
        onView(withContentDescription("День")).inRoot(isDialog()).check(matches(withText("15")));
        onView(withText("Обрати")).inRoot(isDialog()).perform(click());
        rule.getScenario().onActivity(a->assertEquals(selected,a.monthAnchor));
    }

    @Test public void narrowMonthKeepsSundayInViewAndExposesSelectedNode(){
        boolean narrow="true".equals(InstrumentationRegistry.getArguments().getString("auditNarrowMonth"));
        org.junit.Assume.assumeTrue("Dedicated narrow viewport check",narrow);
        arrangeDay(civil(2026,11,1)); // Sunday at the far edge of a Monday-first grid.
        onView(withContentDescription("Місяць")).perform(click());
        onView(withId(R.id.narrow_month)).perform(ReaderTestActions.swipeVisibleRowLeft());
        org.hamcrest.Matcher<View> sunday=withContentDescription(startsWith("Неділя, 1 листопада 2026,"));
        onView(sunday).check(matches(isCompletelyDisplayed())).perform(click());
        onView(sunday).check(matches(isCompletelyDisplayed())).check((v,e)->{
            if(e!=null)throw e;
            AccessibilityNodeInfo node=v.createAccessibilityNodeInfo();
            try{assertTrue(node.isSelected());assertTrue(node.isClickable());}
            finally{node.recycle();}
        });
        onView(withId(R.id.narrow_month)).check((v,e)->{
            if(e!=null)throw e;
            assertTrue(((HorizontalScrollView)v).getScrollX()>0);
        });
        onView(withText("Відкрити день")).perform(ReaderTestActions.safeScrollTo(),click());
        assertDay(civil(2026,11,1));
        pressBack();
        onView(sunday).perform(ReaderTestActions.safeScrollTo()).check(matches(isCompletelyDisplayed()));
    }
}
