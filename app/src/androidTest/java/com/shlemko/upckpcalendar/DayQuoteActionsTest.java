package com.shlemko.upckpcalendar;

import android.content.SharedPreferences;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.action.ViewActions.click;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

@RunWith(AndroidJUnit4.class)
public final class DayQuoteActionsTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void oneShortcutReadsTheSelectedDateWithExactCitationsInBothThemes(){
        SharedPreferences prefs=CalendarPreferences.prefs(InstrumentationRegistry.getInstrumentation().getTargetContext());
        String oldLanguage=prefs.getString("language",null);
        boolean hadTheme=prefs.contains("theme"),hadStyle=prefs.contains("calendar_style");
        int oldTheme=prefs.getInt("theme",0),oldStyle=prefs.getInt("calendar_style",0);
        int[] oldDay={0};
        rule.getScenario().onActivity(a->oldDay[0]=a.date.jdn);
        try{
            for(int mode=0;mode<2;mode++){
                boolean en=mode==1;
                CalendarStyle style=en?CalendarStyle.GREGORIAN:CalendarStyle.JULIAN;
                prefs.edit().putString("language",en?"en":"uk").putInt("theme",en?2:1)
                    .putInt("calendar_style",style.ordinal()).commit();
                rule.getScenario().recreate();
                int jdn=style.pascha(2027)-2;
                BibleQuoteCycle.Quote[] bible={null};
                PatristicThought.Quote[] fathers={null};
                rule.getScenario().onActivity(a->{
                    a.navigate(MainActivity.Screen.DAY);a.selectDay(jdn);
                    assertEquals(jdn,a.date.jdn);assertEquals(style,a.date.calendarStyle);
                    assertEquals(en?"en":"uk",a.date.locale.getLanguage());
                    assertEquals(en,a.ui.dark);
                    bible[0]=BibleQuoteCycle.select(jdn,style,en);
                    fathers[0]=PatristicThought.forDate(a,a.date);
                    assertNotNull(fathers[0]);
                    DayList day=a.getWindow().getDecorView().findViewWithTag("day_list");
                    day.restore(0,0);
                });
                onView(isRoot()).check(matches(not(hasDescendant(withText(en?"Scripture quotation of the day":"Цитата зі Святого Письма")))));
                onView(isRoot()).check(matches(not(hasDescendant(withTagValue(is((Object)"daily_thought_card"))))));
                rule.getScenario().onActivity(a->((DayList)a.getWindow().getDecorView().findViewWithTag("day_list")).showFooter());
                onView(isRoot()).check(matches(not(hasDescendant(withText(en?"Scripture quotation of the day":"Цитата зі Святого Письма")))));
                onView(isRoot()).check(matches(not(hasDescendant(withTagValue(is((Object)"daily_thought_card"))))));
                for(String tag:new String[]{"day_date_jump","day_bible_quote","day_name_days"}){
                    onView(withTagValue(is((Object)tag))).check((view,error)->{
                        if(error!=null)throw error;
                        assertTrue(view instanceof ImageButton&&view.isClickable()&&view.isFocusable());
                        assertTrue(view.getContentDescription().length()>0);
                        int touch=Math.round(48*view.getResources().getDisplayMetrics().density);
                        assertTrue(view.getWidth()>=touch&&view.getHeight()>=touch);
                        LinearLayout line=(LinearLayout)((View)view.getParent()).getParent();
                        assertTrue(((View)view.getParent()).getWidth()>=touch);
                        assertTrue(line.getWidth()>=line.getChildCount()*touch);
                    });
                }
                onView(withTagValue(is((Object)"day_fathers_quote"))).check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
                onView(withTagValue(is((Object)"day_bible_quote"))).perform(click());
                onView(withTagValue(is((Object)"daily_bible_quote_text"))).inRoot(isDialog())
                    .check(matches(withText(bible[0].text)));
                onView(withTagValue(is((Object)"daily_bible_quote_citation"))).inRoot(isDialog())
                    .check(matches(withText(bible[0].citation(en))));
                onView(withTagValue(is((Object)"daily_bible_quote_share"))).inRoot(isDialog())
                    .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()))
                    .check(matches(isAssignableFrom(ImageButton.class)));

                onView(withTagValue(is((Object)"daily_fathers_quote_text"))).inRoot(isDialog())
                    .check(matches(withText(fathers[0].text(en))));
                onView(withTagValue(is((Object)"daily_fathers_quote_citation"))).inRoot(isDialog())
                    .check(matches(withText(fathers[0].citation(en))));
                onView(withTagValue(is((Object)"daily_fathers_quote_share"))).inRoot(isDialog())
                    .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()))
                    .check(matches(isAssignableFrom(ImageButton.class)));
                pressBack();
                rule.getScenario().onActivity(a->assertEquals(jdn,a.date.jdn));
            }
        }finally{
            SharedPreferences.Editor edit=prefs.edit();
            if(oldLanguage==null)edit.remove("language");else edit.putString("language",oldLanguage);
            if(hadTheme)edit.putInt("theme",oldTheme);else edit.remove("theme");
            if(hadStyle)edit.putInt("calendar_style",oldStyle);else edit.remove("calendar_style");
            edit.commit();
            rule.getScenario().recreate();
            rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.selectDay(oldDay[0]);});
        }
    }
}
