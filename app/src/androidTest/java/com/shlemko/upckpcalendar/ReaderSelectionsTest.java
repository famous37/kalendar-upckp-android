package com.shlemko.upckpcalendar;

import android.content.Context;
import android.os.SystemClock;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.hamcrest.Matcher;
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
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.*;

/** Use explicit reading dates without moving the calendar or writing personal entries. */
@RunWith(AndroidJUnit4.class)
public class ReaderSelectionsTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private int originalDay;

    @Before public void rememberDay(){
        rule.getScenario().onActivity(a->originalDay=a.date.jdn);
    }
    private void checkDay(){
        rule.getScenario().onActivity(a->assertEquals(originalDay,a.date.jdn));
    }
    private static ChurchDate pascha(Locale locale){
        return new ChurchDate(ReaderTestActions.civilJdn(2027,5,2),CalendarStyle.JULIAN,locale);
    }

    // The book loaders use private executors. Poll the active dialog's hierarchy
    // without sleeping on the UI thread or retrying a click that already succeeded.
    private static void awaitRow(String label){
        onView(isRoot()).inRoot(isDialog()).perform(new ViewAction(){
            public Matcher<View> getConstraints(){return isRoot();}
            public String getDescription(){return "Wait for the offline reader to show "+label;}
            public void perform(UiController ui,View root){
                Matcher<View> loaded=hasDescendant(withText(label));
                long limit=SystemClock.elapsedRealtime()+15000;
                while(!loaded.matches(root)){
                    if(SystemClock.elapsedRealtime()>=limit)fail("Offline reader did not show "+label);
                    ui.loopMainThreadForAtLeast(75);
                }
                ui.loopMainThreadUntilIdle();
            }
        });
    }
    private static void openRow(String label){
        onView(withText(label)).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
    }
    private static void choose(String description,String option){
        onView(allOf(isAssignableFrom(Spinner.class),withContentDescription(description)))
                .inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onData(is(option)).inRoot(isPlatformPopup()).perform(click());
    }
    private static void contains(String label){
        onView(isRoot()).inRoot(isDialog()).check(matches(hasDescendant(withText(label))));
    }
    private static void excludes(String label){
        onView(isRoot()).inRoot(isDialog()).check(matches(not(hasDescendant(withText(label)))));
    }
    private static void selectable(String beginning){
        onView(withText(startsWith(beginning))).inRoot(isDialog()).check((view,missing)->{
            if(missing!=null)throw missing;
            assertTrue("Reader text must support selection",((TextView)view).isTextSelectable());
        });
    }
    private static void collectHeadings(View v,String prefix,List<Integer> found){
        if(v instanceof TextView){
            String text=((TextView)v).getText().toString();
            if(text.startsWith(prefix)&&text.substring(prefix.length()).matches("[0-9]+"))
                found.add(Integer.valueOf(text.substring(prefix.length())));
        }else if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)collectHeadings(group.getChildAt(i),prefix,found);
        }
    }
    private static void psalms(String prefix,Integer... expected){
        // Read only canonical body headings, not the separate fixed dialog
        // title or labelled online action. Any duplicate heading still fails.
        onView(isAssignableFrom(ScrollView.class)).inRoot(isDialog()).check((scroll,missing)->{
            if(missing!=null)throw missing;
            List<Integer> actual=new ArrayList<>();
            collectHeadings(scroll,prefix,actual);
            assertEquals(Arrays.asList(expected),actual);
        });
    }

    @Test public void dailyReadingsAreBundledWithoutLegacyBooks() throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        List<String> files=Arrays.asList(app.getAssets().list(""));
        for(String lang:new String[]{"uk","en"}){
            org.junit.Assert.assertFalse(files.contains("octoechos-"+lang+".json"));
            org.junit.Assert.assertTrue(files.contains("readings-"+lang+".json"));
            org.junit.Assert.assertTrue(files.contains("psalter-"+lang+".json"));
        }
    }

    @Test public void psalmNumberRejectsOutOfRangeAndOpensOnlyTheRequestedPsalm(){
        rule.getScenario().onActivity(a->PsalterReader.show(a,pascha(Locale.forLanguageTag("uk-UA"))));
        awaitRow("Відкрити псалом");
        Matcher<View> number=isAssignableFrom(EditText.class);
        onView(number).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),replaceText("151"),closeSoftKeyboard());
        openRow("Відкрити псалом");
        onView(number).inRoot(isDialog()).check(matches(hasErrorText("Уведіть число від 1 до 150.")));
        onView(number).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),replaceText("150"),
                closeSoftKeyboard(),pressImeActionButton());
        psalms("Псалом ",150);
        contains("Відкрити псалом у Біблії онлайн · Псалом 150");
        selectable("1  Хваліть Бога в святих Його");
        pressBack();
        onView(number).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),replaceText("1"),closeSoftKeyboard());
        openRow("Відкрити псалом");
        psalms("Псалом ",1);
        selectable("1  Блажен муж");
        pressBack();pressBack();
        checkDay();
    }

    @Test public void englishReferenceSelectionsRetainSeptuagintOrderWithoutADailySchedule(){
        rule.getScenario().onActivity(a->PsalterReader.show(a,new ChurchDate(
                ReaderTestActions.civilJdn(2027,5,2),CalendarStyle.GREGORIAN,Locale.ENGLISH)));
        awaitRow("Six Psalms");
        contains("Ordinary Finnish Vigiliakirja patterns A and B: Psalter once weekly; B adds kathisma 18 at five Vespers. The exact daily division is not verified.");
        excludes("Kathismas for the day");
        contains("All kathismas");
        for(int n=1;n<=20;n++)contains("Kathisma "+n);
        String[] names={"Six Psalms","First Hour","Third Hour","Sixth Hour","Ninth Hour"};
        Integer[][] selections={{3,37,62,87,102,142},{5,89,100},{16,24,50},{53,54,90},{83,84,85}};
        for(int i=0;i<names.length;i++){
            openRow(names[i]);
            psalms("Psalm ",selections[i]);
            for(int n:selections[i])contains("Open psalm in the Bible online · Psalm "+n);
            excludes("Updated Brenton English Septuagint");
            pressBack();
        }
        pressBack();
        checkDay();
    }

    @Test public void lifeIndexDistinguishesApostlesWithAndWithoutKnownYears(){
        rule.getScenario().onActivity(SaintLibrary::show);
        choose("Синаксар","Житія офлайн");
        choose("Лик святости","Апостоли");
        contains("Апостол Матфій");
        excludes("Святитель Василій Великий");
        Matcher<View> period=withHint("360 або 350–380");
        onView(period).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),replaceText("44"),closeSoftKeyboard());
        contains("Апостол Яків Зеведеїв");
        excludes("Апостол Матфій");
        onView(period).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),replaceText(""),closeSoftKeyboard());
        onView(withHint("Пошук у житіях і творах")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo(),replaceText("Matthias"),closeSoftKeyboard());
        excludes("Апостол Яків Зеведеїв");
        openRow("Апостол Матфій");
        contains("Апостол Матфій · I століття");
        contains("Дні пам’яті");
        excludes("Джерела");
        excludes("Відкрити зображення");
        pressBack();pressBack();
        checkDay();
        rule.getScenario().onActivity(MainActivity::about);
        // Sources were moved from the About page to a dedicated offline
        // register. Enter it through the real About link, rather than expect
        // obsolete inline credits or merely check that a label exists.
        onView(withText("Джерела та ліцензії"))
                .perform(ReaderTestActions.safeScrollTo(),click());
        contains("Джерела та ліцензії");
        contains("Житія святих і церковна історія");
        excludes("Повний реєстр вичитки");
        excludes("Реєстр дат і століть");
        excludes("Не вдалося прочитати джерельний реєстр цього видання.");
        openRow("Джерела житій");
        contains("Джерела житій");
        // Reach the actual editions from both earlier and final source
        // registers without presenting stage numbers to the reader.
        for(String url:new String[]{"https://tertullian.org/fathers/gregory_macrina_1_life.htm",
                "https://www.brepols.net/products/IS-9782503402512-1"}){
            onView(withHint("Назва, автор або видання")).inRoot(isDialog())
                .perform(replaceText(url),closeSoftKeyboard());
            onView(withTagValue(is((Object)url))).inRoot(isDialog())
                .check(matches(allOf(isDisplayed(),isClickable())));
        }
        excludes("Етап 313");excludes("Етап 383");
        excludes("Не вдалося прочитати джерельний реєстр цього видання.");
        pressBack();pressBack();
        onView(withText("Джерела та ліцензії")).check(matches(isDisplayed()));
        checkDay();
    }
}
