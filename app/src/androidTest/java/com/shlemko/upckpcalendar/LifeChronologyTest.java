package com.shlemko.upckpcalendar;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;

@RunWith(AndroidJUnit4.class)
public final class LifeChronologyTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private void complete(){
        assumeTrue(LifeBooks.index(InstrumentationRegistry.getInstrumentation().getTargetContext()).length()==1691);
    }
    @Test public void curatedProfileAndDirectReaderUseSameReviewedIdentity(){
        complete();
        final String[] title={null},period={null},share={null};
        rule.getScenario().onActivity(a->{
            String key="@erasmus_caves";
            assertTrue(LifeReader.local(a,key,false).optString(0).contains("Еразм"));
            assertTrue(LifeReader.local(a,key,true).optString(0).contains("Erasmus"));
            boolean en=a.date.locale.getLanguage().equals("en");
            title[0]=LifeReader.local(a,key,en).optString(0);
            period[0]=LifePeriods.label(a,key,en);
            assertFalse(period[0].isEmpty());
            share[0]=en?"Share life":"Поділитися житієм";
            SaintLibrary.openLife(a,"erasmus_caves");
        });
        onView(withText(LifeShareText.heading(title[0],period[0]))).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withContentDescription(share[0])).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"life_share"))).inRoot(isDialog()).check(matches(isDisplayed()));
        pressBack();
    }
    @Test public void directoryKeepsCorrectedIdentityAndActualTransferredDate(){
        complete();
        rule.getScenario().onActivity(a->{
            String anna="muchenytsia-ahniia-anna-rymska-diva",agnes="muchenytsia-ahniia-anna-rymska";
            String tabitha="pravedna-tavifa",tabitha2="pravedna-tavifa-ioppiyska";
            for(CalendarStyle style:CalendarStyle.values()){
                ChurchDate anchor=new ChurchDate(style.jdn(2027,5,13),style,a.date.locale);
                List<LifeDirectory.Entry> entries=LifeDirectory.list(a);
                int found=0;
                for(LifeDirectory.Entry e:entries){
                    if(e.ids.contains(anna)){
                        assertFalse(e.ids.contains(agnes));
                        assertTrue(e.title.contains("Кирила")||e.title.contains("Cyril")||e.title.contains("Cyri")||e.title.contains("Kyri"));
                        found++;
                    }else if(e.ids.contains(agnes)){
                        assertFalse(e.ids.contains(anna));found++;
                    }else if(e.ids.contains(tabitha)){
                        assertTrue(e.ids.contains(tabitha2));
                        ChurchDate actual=e.occurrence(a,anchor);
                        assertNotNull(actual);
                        assertTrue(LifeLinks.forDay(a,actual).contains(tabitha2));
                        assertFalse(Arrays.equals(actual.old,new int[]{2027,5,13}));
                        found++;
                    }
                }
                assertEquals(3,found);
            }
        });
    }
}
