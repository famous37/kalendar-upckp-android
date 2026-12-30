package com.shlemko.upckpcalendar;

import android.content.Context;
import android.os.SystemClock;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONArray;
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
        // A single psalm has the same title in the fixed header and in the body.
        onView(isAssignableFrom(ScrollView.class)).inRoot(isDialog()).check((scroll,missing)->{
            if(missing!=null)throw missing;
            List<Integer> actual=new ArrayList<>();
            collectHeadings(scroll,prefix,actual);
            assertEquals(Arrays.asList(expected),actual);
        });
    }

    @Test public void malformedOfflineEditionIsRejectedBeforeDisplay() throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        for(String lang:new String[]{"uk","en"}){
            JSONArray data=new JSONArray(Artwork.assetText(app,"octoechos-"+lang+".json"));
            OctoechosReader.validate(data);
            JSONObject entry=null;
            for(int i=0;i<data.length();i++){
                JSONObject candidate=data.getJSONObject(i);
                if(candidate.has("paired")){entry=candidate;break;}
            }
            assertNotNull(entry);
            JSONArray links=(JSONArray)entry.remove("paired");
            rejects(data);
            String key=links.getString(0);
            entry.put("paired",links.put(0,"wrong"));
            rejects(data);
            links.put(0,key);
            OctoechosReader.validate(data);
            JSONObject first=data.getJSONObject(0);
            JSONArray shortEnding=null;
            for(int i=0;i<data.length();i++){
                JSONObject candidate=data.getJSONObject(i);
                if(candidate.getInt("tone")==4&&candidate.getString("key").equals("apostles_thursday"))
                    shortEnding=candidate.getJSONArray("paired");
            }
            assertNotNull(shortEnding);
            assertEquals("",shortEnding.getString(2));
            shortEnding.put(2,links.getString(2));
            rejects(data);
            shortEnding.put(2,"");
            OctoechosReader.validate(data);
            assertEquals("",shortEnding.getString(1));
            JSONArray song=null;
            for(int i=0;i<data.length();i++){
                JSONObject candidate=data.getJSONObject(i);
                if(candidate.getInt("tone")==4&&candidate.getString("key").equals("penitential"))
                    song=candidate.getJSONArray("paired");
            }
            assertNotNull(song);
            String afterEight=song.getString(1);
            assertFalse(afterEight.isEmpty());
            song.put(1,"");
            rejects(data);
            song.put(1," ");
            rejects(data);
            song.put(1,afterEight);
            shortEnding.put(1,afterEight);
            rejects(data);
            shortEnding.put(1,"");
            first.put("evening"," ");
            rejects(data);
            first.put("evening","");
            OctoechosReader.validate(data);
            String original=first.getString("source");
            first.put("source",original.replace("glas-1/","glas-2/"));
            rejects(data);
            first.put("source",original);
            JSONObject monday=null,tuesday=null;
            for(int i=0;i<data.length();i++){
                JSONObject item=data.getJSONObject(i);
                if(item.getInt("tone")!=3)continue;
                if(item.getString("key").equals("monday"))monday=item;
                if(item.getString("key").equals("tuesday"))tuesday=item;
            }
            assertNotNull(monday);
            assertNotNull(tuesday);
            original=monday.getString("source");
            monday.put("source",tuesday.getString("source"));
            rejects(data);
            monday.put("source",original);
            OctoechosReader.validate(data);
            JSONArray group=first.getJSONArray("groups").getJSONArray(0).getJSONArray(1);
            JSONArray verse=group.getJSONArray(0);
            verse.put(2,"false");
            rejects(data);
            verse.put(2,false);
            first.put("key","unknown");
            rejects(data);
            first.put("key","first_resurrection");
            OctoechosReader.validate(data);
            group.remove(group.length()-1);
            rejects(data);
        }
    }
    private static void rejects(JSONArray data) throws Exception {
        try{
            OctoechosReader.validate(data);
            fail("Reader accepted an invalid edition");
        }catch(IllegalArgumentException expected){
            // Shape and type errors must reach the reader's failure path.
        }
    }

    @Test public void octoechosChangesToneAndReadsCorrectedIrmos(){
        rule.getScenario().onActivity(a->OctoechosReader.show(a,pascha(Locale.ENGLISH)));
        contains("Choose a tone to browse.");
        awaitRow("Monday · hymns");
        choose("Tone","Tone 8");
        excludes("Monday · hymns");
        openRow("Cross and Resurrection canon");
        contains("Compare the English edition · PDF");
        openRow("Ode 4");
        contains("Cross and Resurrection canon · Tone 8");
        excludes("This variant of the irmos awaits verification.");
        selectable("I heard, Lord, of the mystery of your dispensation");
        pressBack();
        openRow("Ode 1");
        excludes("This variant of the irmos awaits verification.");
        selectable("Having passed through water");
        pressBack();pressBack();pressBack();
        checkDay();
    }

    @Test public void weekdaySelectionSurvivesReadingAndDoesNotHideSundayCanons(){
        rule.getScenario().onActivity(a->OctoechosReader.show(a,pascha(Locale.ENGLISH)));
        awaitRow("Wednesday · hymns");
        choose("Day of service","Wednesday");
        excludes("Tuesday · hymns");
        contains("Tuesday evening");
        openRow("For Wednesday · canon to the Theotokos at Compline");
        contains("Tone 1 · Tuesday evening");
        contains("Compare the English edition · PDF");
        openRow("After ode 6");
        selectable("With you as our intercessor");
        pressBack();pressBack();
        excludes("Tuesday · hymns");
        choose("Tone","Tone 8");
        contains("Resurrection canon");
        excludes("Wednesday · hymns");
        choose("Tone","Tone 1");
        contains("Wednesday · hymns");
        excludes("Tuesday · hymns");
        pressBack();
        checkDay();
    }

    @Test public void pairedReadingKeepsBothCanonsAndTheSaturdayCondition(){
        rule.getScenario().onActivity(a->OctoechosReader.show(a,pascha(Locale.ENGLISH)));
        awaitRow("Saturday · hymns");
        excludes("Matins · both canons by ode");
        choose("Day of service","Saturday");
        contains("When there is no Menaion or at a memorial over kollyva");
        openRow("Matins · both canons by ode");
        openRow("Ode 8");
        contains("The Magnificat with refrains");
        pressBack();
        openRow("Ode 9");
        contains("Saturday · canon to the saints at Matins");
        contains("Saturday · canon for the departed when there is no Menaion or at a memorial over kollyva");
        selectable("With joy let us honour the sacred contests");
        selectable("As the merciful God who loves mankind");
        pressBack();pressBack();
        contains("Saturday · hymns");
        excludes("Friday · hymns");
        pressBack();
        checkDay();
    }

    @Test public void secondToneComplineDistinguishesLiturgicalAndCivilDay(){
        rule.getScenario().onActivity(a->OctoechosReader.show(a,pascha(Locale.forLanguageTag("uk-UA"))));
        awaitRow("Вівторок · піснеспіви");
        choose("Глас","Глас 2");
        choose("День служби","Понеділок");
        contains("У неділю ввечері");
        openRow("На понеділок · похвальний канон Богородиці на повечір’ї");
        contains("Глас 2 · У неділю ввечері");
        openRow("Пісня 1");
        selectable("Колись сила, могутніша за всяку зброю");
        pressBack();pressBack();
        choose("День служби","Субота");
        openRow("На суботу · канон Богородиці на повечір’ї");
        openRow("Пісня 9");
        contains("Після канону — «Достойно є…» і поклін. Трисвяте. Після «Отче наш» — тропар. Далі за звичаєм і відпуст.");
        pressBack();pressBack();pressBack();
        checkDay();
    }

    @Test public void thirdToneWednesdayKeepsComplineAndMatinsEndingsSeparate(){
        rule.getScenario().onActivity(a->OctoechosReader.show(a,pascha(Locale.forLanguageTag("uk-UA"))));
        awaitRow("Середа · піснеспіви");
        choose("Глас","Глас 3");
        choose("День служби","Середа");
        openRow("На середу · канон Богородиці на повечір’ї");
        contains("Англійське видання для порівняння · PDF");
        openRow("Пісня 9");
        String compline="Після канону — «Достойно є…» і земний поклін. Трисвяте. Після «Отче наш» — тропар. Далі за звичаєм і відпуст.";
        contains(compline);
        pressBack();pressBack();
        openRow("Утреня · обидва канони за піснями");
        openRow("Пісня 9");
        contains("«Достойно є…». Єктенія. Далі за звичаєм.");
        excludes(compline);
        pressBack();pressBack();
        contains("Середа · піснеспіви");
        excludes("Понеділок · піснеспіви");
        pressBack();
        checkDay();
    }

    @Test public void saturdayPraisesAreSeparateFromTheWeekdayKathismas(){
        rule.getScenario().onActivity(a->OctoechosReader.show(a,pascha(Locale.forLanguageTag("uk-UA"))));
        awaitRow("Субота · піснеспіви");
        openRow("Субота · піснеспіви");
        excludes("Утреня · Після кафизми 3");
        openRow("Утреня · На хвалітних");
        selectable("Прийдіть, усі люди, вшануймо піснями");
        pressBack();pressBack();pressBack();
        checkDay();
    }

    @Test public void ukrainianWeekdayHymnsOpenFromTheFirstTone(){
        rule.getScenario().onActivity(a->OctoechosReader.show(a,pascha(Locale.forLanguageTag("uk-UA"))));
        awaitRow("Вівторок · піснеспіви");
        openRow("Вівторок · піснеспіви");
        openRow("Вечірня напередодні · На «Господи, взиваю»");
        contains("Вівторок · піснеспіви · Глас 1");
        selectable("Усе життя моє, Господи");
        pressBack();pressBack();pressBack();
        checkDay();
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
        contains("The Gregorian calendar has no daily reading schedule here. All 20 kathismas are available.");
        String[] names={"Six Psalms","First Hour","Third Hour","Sixth Hour","Ninth Hour"};
        Integer[][] selections={{3,37,62,87,102,142},{5,89,100},{16,24,50},{53,54,90},{83,84,85}};
        for(int i=0;i<names.length;i++){
            openRow(names[i]);
            psalms("Psalm ",selections[i]);
            contains("Updated Brenton English Septuagint");
            pressBack();
        }
        pressBack();
        checkDay();
    }

    @Test public void lifeIndexDistinguishesApostlesWithAndWithoutKnownYears(){
        rule.getScenario().onActivity(SaintLibrary::show);
        choose("Синаксар","Покажчик святих");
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
        contains("I ст.");
        contains("Дні пам’яті");
        contains("Джерела");
        excludes("Відкрити зображення");
        pressBack();pressBack();
        checkDay();
    }
}
