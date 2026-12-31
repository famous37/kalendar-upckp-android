package com.shlemko.upckpcalendar;

import android.content.Context;
import android.widget.EditText;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.GregorianCalendar;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.startsWith;

@RunWith(AndroidJUnit4.class)
public class CalendarUiTest {
    @Rule public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

    @Test public void nativityEpisodeStaysVisibleWhenSwitchingLanguage() {
        rule.getScenario().onActivity(a->a.selectDay(ChurchDate.style.jdn(2027,12,25)));
        onView(withText("Поклоніння волхвів")).check(matches(isDisplayed()));
        onView(withText("EN")).perform(click());
        try {
            onView(withText("Adoration of the Magi")).check(matches(isDisplayed()));
        } finally {
            onView(withText("UA")).perform(click());
        }
        onView(withText("Поклоніння волхвів")).check(matches(isDisplayed()));
    }
    @Test public void dataAndSearchAreComplete() throws Exception {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        CalendarData data = CalendarData.load(ctx);
        int count = 0;
        for (int m = 1; m <= 12; m++) {
            int last = MonthGrid.daysInMonth(2024,m);
            for (int d = 1; d <= last; d++) {
                assertFalse(data.getOld(m,d).headline().isEmpty());
                count++;
            }
        }
        assertEquals(366,count);
        SourceYear2018 source = new SourceYear2018(ctx);
        GregorianCalendar day = new GregorianCalendar(2018, 0, 1);
        for (int i=0; i<365; i++) {
            assertNotNull(source.get(day));
            day.add(java.util.Calendar.DAY_OF_MONTH,1);
        }
        assertNull(source.get(day));
        CalendarIndex index = new CalendarIndex(data, 2026, CalendarStyle.JULIAN, java.util.Locale.forLanguageTag("uk-UA"));
        assertTrue(index.find("ПАСХА").stream().anyMatch(r -> r.date.jdn == CalendarMath.gregorianToJdn(2026,4,12)));
        assertTrue("Cassian in a common church year", index.find("Касіяна Римлянина").stream().anyMatch(r -> r.date.jdn == CalendarMath.julianToJdn(2026,2,28)));
        CalendarIndex leapIndex = new CalendarIndex(data, 2028, CalendarStyle.JULIAN, java.util.Locale.forLanguageTag("uk-UA"));
        assertTrue("Cassian in a leap church year", leapIndex.find("Касіяна Римлянина").stream().anyMatch(r -> r.date.jdn == CalendarMath.julianToJdn(2028,2,29)));
        assertFalse(leapIndex.find("Касіяна Римлянина").stream().anyMatch(r -> r.date.jdn == CalendarMath.julianToJdn(2028,2,28)));
        CalendarIndex english = new CalendarIndex(data, 2026, CalendarStyle.REVISED_JULIAN, java.util.Locale.ENGLISH);
        assertTrue(english.find("John Cassian").stream().anyMatch(r -> r.date.jdn == CalendarMath.revisedToJdn(2026,2,28)));
        assertTrue(english.matches(2026, CalendarStyle.REVISED_JULIAN, java.util.Locale.ENGLISH));
        assertFalse(english.matches(2026, CalendarStyle.JULIAN, java.util.Locale.ENGLISH));
        assertFalse(english.matches(2026, CalendarStyle.REVISED_JULIAN, java.util.Locale.forLanguageTag("uk-UA")));
        assertEquals("nativity", CalendarIndex.fold("Nativity"));
        assertEquals(CalendarIndex.fold("пам’ять"),CalendarIndex.fold("пам'ять"));
    }

    @Test public void ukrainianTriodionIsPackagedWithoutMissingHolyWeekReadings() throws Exception {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        org.json.JSONObject data=new org.json.JSONObject(Artwork.assetText(ctx,"lectionary_cycle.json"));
        LiturgicalDetails.validateCycle(data);
        org.json.JSONObject seasonal=data.getJSONObject("seasonalOffice");
        org.json.JSONArray thu=seasonal.getJSONArray("-3"),fri=seasonal.getJSONArray("-2"),sat=seasonal.getJSONArray("-1");
        assertEquals(4,thu.length());
        assertEquals("First Hour",thu.getJSONArray(0).getString(0));
        assertEquals("Jer 11:18-23; 12:1-11,14-15",thu.getJSONArray(0).getString(1));
        assertEquals(LectionaryCycle.holyFridayHours()[3][0],thu.getJSONArray(0).getString(1));
        for(int i=1;i<4;i++) assertEquals("Vespers",thu.getJSONArray(i).getString(0));
        assertEquals("Job 38:1-23,42:1-5",thu.getJSONArray(2).getString(1));
        assertEquals(3,fri.length());
        assertEquals("Job 42:12-17",fri.getJSONArray(1).getString(1));
        assertEquals(16,sat.length()); // Matins followed by fifteen Vespers readings
        assertEquals("Matins",sat.getJSONArray(0).getString(0));
        for(int i=1;i<16;i++) assertEquals("Vespers",sat.getJSONArray(i).getString(0));
        assertEquals("Zeph 3:8-15",sat.getJSONArray(7).getString(1));
        assertEquals("Dan 3:1-56 (LXX), Song of the Three Holy Children",sat.getJSONArray(15).getString(1));
        // Exercise the same UA and EN strings a reader sees on screen and in A5.
        int pascha=CalendarMath.orthodoxPaschaJdn(2027);
        for(java.util.Locale locale:new java.util.Locale[]{java.util.Locale.forLanguageTag("uk-UA"),java.util.Locale.ENGLISH}){
            boolean en=locale.getLanguage().equals("en");
            java.util.List<String> lines=new java.util.ArrayList<>();
            LiturgicalDetails.Sink sink=new LiturgicalDetails.Sink(){
                public void heading(String text){lines.add(text);}
                public void add(String text){lines.add(text);}
            };
            String jer=en?"Jer 11:18–23; 12:1–11,14–15":"Єр. 11:18–23; 12:1–11,14–15";
            LiturgicalDetails.collect(ctx,new ChurchDate(pascha-3,CalendarStyle.JULIAN,locale),sink);
            int first=lines.indexOf(en?"First Hour":"Перший час");
            assertTrue(lines.toString(),first>=0);
            assertEquals(jer,lines.get(first+1));
            lines.clear();
            LiturgicalDetails.collect(ctx,new ChurchDate(pascha-2,CalendarStyle.JULIAN,locale),sink);
            int ninth=lines.indexOf(en?"Ninth Hour":"Дев’ятий час");
            assertTrue(lines.toString(),ninth>=0);
            assertEquals(jer,lines.get(ninth+1));
            assertTrue(lines.toString(),lines.contains(en?"Job 42:12–17":"Іов. 42:12–17"));
            lines.clear();
            LiturgicalDetails.collect(ctx,new ChurchDate(pascha-1,CalendarStyle.JULIAN,locale),sink);
            assertTrue(lines.toString(),lines.contains(en?"Dan 3:1–56 (LXX), Song of the Three Holy Children":
                    "Дан. 3:1–56 (Септуагінта), Пісня трьох отроків"));
        }
    }

    @Test public void lectionaryCorpusIsValidatedBeforeUse() throws Exception {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        org.json.JSONObject corpus;
        try(java.io.InputStream in=ctx.getAssets().open("lectionary_cycle.json");
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            corpus=new org.json.JSONObject(out.toString("UTF-8"));
        }
        LiturgicalDetails.validateCycle(corpus);
        corpus.getJSONArray("ordinary").getJSONArray(32).getJSONArray(5).put(1,"");
        try{
            LiturgicalDetails.validateCycle(corpus);
            fail("Incomplete reading must not pass validation");
        }catch(org.json.JSONException expected){}
    }

    @Test public void fixedMenologionHasSharedDatesAndLeapRules() throws Exception {
        CalendarData data=CalendarData.load(InstrumentationRegistry.getInstrumentation().getTargetContext());
        java.util.Locale uk=java.util.Locale.forLanguageTag("uk-UA"),en=java.util.Locale.ENGLISH;
        for(CalendarStyle style:CalendarStyle.values())for(int year:new int[]{2026,2028}){
            for(int m=1;m<=12;m++)for(int d=1;d<=style.daysInMonth(year,m);d++){
                int j=style.jdn(year,m,d);
                CalendarData.Day u=new ChurchDate(j,style,uk).record(data);
                CalendarData.Day e=new ChurchDate(j,style,en).record(data);
                assertFalse("UK "+style+" "+m+"/"+d,u.headline().isEmpty());
                assertFalse("EN "+style+" "+m+"/"+d,e.headline().isEmpty());
                assertEquals("Duplicate UK saints",u.saints.size(),new java.util.HashSet<>(u.saints).size());
                assertEquals("Duplicate EN saints",e.saints.size(),new java.util.HashSet<>(e.saints).size());
                if(m==2&&(d==28||d==29)){
                    boolean cassian=style.leap(year)?d==29:d==28;
                    assertEquals(cassian,u.saints.stream().anyMatch(n->n.contains("Касіяна Римлянина")));
                    assertEquals(cassian,e.saints.stream().anyMatch(n->n.contains("John Cassian")));
                }
            }
        }
        int j=CalendarStyle.GREGORIAN.jdn(2026,3,24);
        assertEquals("Передсвято Благовіщення",new ChurchDate(j,CalendarStyle.GREGORIAN,uk).record(data).note);
        assertEquals("Forefeast of Annunciation",new ChurchDate(j,CalendarStyle.GREGORIAN,en).record(data).note);
    }

    @Test public void explicitDateContextDoesNotChangeForegroundDefaults() throws Exception {
        CalendarStyle originalStyle=ChurchDate.style;
        java.util.Locale originalLocale=ChurchDate.language;
        CalendarData data=CalendarData.load(InstrumentationRegistry.getInstrumentation().getTargetContext());
        int j=CalendarMath.gregorianToJdn(2027,1,7);
        ChurchDate uk=new ChurchDate(j,CalendarStyle.JULIAN,java.util.Locale.forLanguageTag("uk-UA"));
        ChurchDate en=new ChurchDate(j,CalendarStyle.REVISED_JULIAN,java.util.Locale.ENGLISH);
        assertEquals(25,uk.old[2]);
        assertEquals(7,en.old[2]);
        assertEquals("Thursday",en.weekday());
        assertEquals("Четвер",uk.weekday());
        assertEquals("7 January 2027",ChurchDate.full(en.civil,en.locale));
        assertEquals("7 січня 2027",ChurchDate.full(uk.civil,uk.locale));
        assertFalse(uk.record(data).headline().equals(en.record(data).headline()));
        assertSame(originalStyle,ChurchDate.style);
        assertEquals(originalLocale,ChurchDate.language);
    }

    @Test public void recurringFavoritesFollowCalendarRules() {
        java.util.Locale uk=java.util.Locale.forLanguageTag("uk-UA");
        ChurchDate pascha=new ChurchDate(CalendarStyle.JULIAN.pascha(2026),CalendarStyle.JULIAN,uk);
        ChurchDate next=new ChurchDate(CalendarStyle.JULIAN.pascha(2027),CalendarStyle.JULIAN,uk);
        assertEquals("pascha:0",pascha.favoriteKey());
        assertEquals(next.jdn,ChurchDate.favoriteInYear(pascha.favoriteKey(),next));
        assertTrue(next.matchesFavorite(pascha.favoriteKey()));
        ChurchDate pentecost=new ChurchDate(pascha.jdn+49,CalendarStyle.JULIAN,uk);
        assertEquals(next.jdn+49,ChurchDate.favoriteInYear(pentecost.favoriteKey(),next));
        ChurchDate common=new ChurchDate(CalendarStyle.JULIAN.jdn(2027,2,28),CalendarStyle.JULIAN,uk);
        ChurchDate leap=new ChurchDate(CalendarStyle.JULIAN.jdn(2028,2,29),CalendarStyle.JULIAN,uk);
        assertEquals(common.jdn,ChurchDate.favoriteInYear("02-29",common));
        assertEquals(leap.jdn,ChurchDate.favoriteInYear("02-29",leap));
        assertTrue(common.matchesFavorite("02-29"));
        assertEquals(0,ChurchDate.favoriteInYear("02-30",common));
        ChurchDate revised=new ChurchDate(CalendarStyle.REVISED_JULIAN.pascha(2027),CalendarStyle.REVISED_JULIAN,java.util.Locale.ENGLISH);
        assertEquals(revised.jdn,ChurchDate.favoriteInYear(pascha.favoriteKey(),revised));
        ChurchDate gregorian=new ChurchDate(CalendarStyle.GREGORIAN.pascha(2027),CalendarStyle.GREGORIAN,java.util.Locale.ENGLISH);
        assertEquals(gregorian.jdn,ChurchDate.favoriteInYear(pascha.favoriteKey(),gregorian));
    }

    @Test public void dayNavigationAndEvesRegression() throws Exception {
        rule.getScenario().onActivity(a -> {
            ChurchDate.style=CalendarStyle.JULIAN;
            ChurchDate.language=java.util.Locale.forLanguageTag("uk-UA");
            a.selectDay(CalendarMath.julianToJdn(2028,1,5));
            CalendarData.Day eve=a.date.record(a.data);
            assertTrue(eve.feast.contains("Богоявлення"));
            assertTrue(eve.saints.size()>0);
            assertFalse(new ChurchDate(CalendarMath.julianToJdn(2028,2,28)).record(a.data).saints.stream()
                .anyMatch(s -> s.contains("Касіяна Римлянина")));
            assertTrue(new ChurchDate(CalendarMath.julianToJdn(2028,2,29)).record(a.data).saints.stream()
                .anyMatch(s -> s.contains("Касіяна Римлянина")));
        });
        rule.getScenario().onActivity(a->{DayList list=a.getWindow().getDecorView().findViewWithTag("day_list");list.showFooter();});
        onView(withContentDescription("Перейти до дати")).check((view,error)->{
            if(error!=null)throw error;
            android.view.View ancestor=view;
            while(ancestor.getParent() instanceof android.view.View&&!"day_footer_actions".equals(ancestor.getTag()))
                ancestor=(android.view.View)ancestor.getParent();
            assertEquals("day_footer_actions",ancestor.getTag());
            android.view.ViewGroup footer=(android.view.ViewGroup)ancestor;
            java.util.List<String> tags=new java.util.ArrayList<>();
            for(int i=0;i<footer.getChildCount();i++){
                android.view.ViewGroup row=(android.view.ViewGroup)footer.getChildAt(i);
                for(int n=0;n<row.getChildCount();n++){
                    android.view.ViewGroup cell=(android.view.ViewGroup)row.getChildAt(n);
                    android.view.View icon=cell.getChildAt(0);
                    assertTrue(icon.isClickable()&&icon.isFocusable());
                    assertTrue(icon.getContentDescription().length()>0);
                    tags.add(icon.getTag().toString());
                }
            }
            assertEquals(java.util.Arrays.asList("day_article_entry","day_date_jump","day_bible_quote",
                "day_fathers_quote","day_feast_calculator","day_name_days","day_share"),tags);
            assertEquals("Перейти до дати",view.getContentDescription());
        });
    }

    @Test public void monthSelectionAndBackKeepMonth() {
        onView(withText("Церковний календар")).check(matches(isDisplayed()));
        rule.getScenario().onActivity(a -> a.selectDay(CalendarMath.gregorianToJdn(2026,11,25)));
        onView(withContentDescription("Місяць")).perform(click());
        onView(withText("Листопад 2026")).check(matches(isDisplayed()));
        onView(withContentDescription("Наступний місяць")).perform(click());
        onView(withText("Грудень 2026")).check(matches(isDisplayed()));
        onView(withContentDescription(startsWith("Четвер, 3 грудня 2026,"))).check((v, error) -> {
            if (error != null) throw error;
            android.view.ViewGroup cell = (android.view.ViewGroup)v;
            for (int i = 0; i < 2; i++) {
                android.view.View number = cell.getChildAt(i);
                assertEquals(cell.getWidth(), number.getLeft() + number.getRight(), 2);
            }
        }).perform(click());
        onView(withText(R.string.open_day)).perform(scrollTo(),click());
        onView(withText("20 листопада")).check(matches(isDisplayed()));
        pressBack();
        onView(withText("Грудень 2026")).check(matches(isDisplayed()));
        onView(withContentDescription("Попередній місяць")).perform(click());
        onView(withText("Листопад 2026")).check(matches(isDisplayed()));
    }

    @Test public void searchBookmarksAndAbout() {
        rule.getScenario().onActivity(a -> {
            a.prefs.edit().remove("favorite_old_dates").commit();
            a.selectDay(CalendarMath.gregorianToJdn(2026,4,12));
        });
        onView(withContentDescription("Додати день до вибраного")).perform(click());
        onView(withContentDescription("Вибране")).perform(click());
        onView(withText("Вибрані дні")).check(matches(isDisplayed()));
        onData(org.hamcrest.Matchers.instanceOf(CalendarIndex.Result.class)).atPosition(0).perform(click());
        onView(withContentDescription("Прибрати день із вибраного")).perform(click());
        pressBack();
        onView(withText("Ще немає вибраних днів")).check(matches(isDisplayed()));
        onView(withContentDescription("Пошук")).perform(click());
        onView(isAssignableFrom(EditText.class)).perform(replaceText("Пасха"), closeSoftKeyboard());
        onData(org.hamcrest.Matchers.instanceOf(CalendarIndex.Result.class)).atPosition(0).perform(click());
        onView(withText("30 березня")).check(matches(isDisplayed()));
        pressBack();
        onView(withContentDescription("Пошук у календарі")).check(matches(withText("Пасха")));
        onView(withContentDescription("Налаштування")).perform(click());
        onView(withText("Про застосунок")).perform(scrollTo(),click());
        onView(withText(R.string.dedication)).perform(scrollTo()).check(matches(isDisplayed()));
        onView(withText("Розробник: Василь Шлемко")).perform(scrollTo()).check(matches(isDisplayed()));
        rule.getScenario().recreate();
        onView(withText(R.string.developer_credit)).perform(scrollTo()).check(matches(isDisplayed()));
    }

    @Test public void movableMemorialsDoNotLeakFromFixedSourceRows() throws Exception {
        CalendarData data=CalendarData.load(InstrumentationRegistry.getInstrumentation().getTargetContext());
        java.util.Locale uk=java.util.Locale.forLanguageTag("uk-UA"),en=java.util.Locale.ENGLISH;
        CalendarStyle style=CalendarStyle.JULIAN;
        // The original 2019 edition explicitly calls these observances movable.
        int p=style.pascha(2019);
        assertEquals(CalendarMath.gregorianToJdn(2019,3,7),p-52);
        assertEquals(CalendarMath.gregorianToJdn(2019,3,9),p-50);
        assertEquals(CalendarMath.gregorianToJdn(2019,3,17),p-42);
        for (java.util.Locale lang : new java.util.Locale[]{uk,en}) {
            boolean english=lang.equals(en);
            String pachomius=english?"Pachomius of Ken":"Пахомія Кенського";
            String shio=english?"Shio of Mgvime":"Шіо Мгвимського";
            String stromyn=english?"Stromyn":"Стромин";
            assertFalse(new ChurchDate(style.jdn(2019,1,10),style,lang).record(data).saints.toString().contains(pachomius));
            assertTrue(new ChurchDate(CalendarMath.gregorianToJdn(2019,1,26),style,lang).record(data).saints.toString().contains(pachomius));
            assertFalse(new ChurchDate(style.jdn(2019,2,14),style,lang).record(data).saints.toString().contains(shio));
            assertTrue(new ChurchDate(p-52,style,lang).record(data).saints.toString().contains(shio));
            assertFalse(new ChurchDate(style.jdn(2019,2,16),style,lang).record(data).saints.toString().contains("що в подвигу просяяли"));
            assertFalse(CommemorationUi.movingTitle(new ChurchDate(p-50,style,lang)).isEmpty());
            assertFalse(new ChurchDate(style.jdn(2019,2,24),style,lang).record(data).saints.toString().contains(stromyn));
            assertTrue(new ChurchDate(p-42,style,lang).record(data).saints.toString().contains(stromyn));
            // Do not remove the separate attestations in May and July.
            assertTrue(new ChurchDate(style.jdn(2019,5,9),style,lang).record(data).saints.toString().contains(english?"Shio":"Шіо"));
            assertTrue(new ChurchDate(style.jdn(2019,7,9),style,lang).record(data).saints.toString().contains(stromyn));
        }
        assertFalse(new ChurchDate(style.jdn(2027,9,1),style,en).record(data).saints.contains("September."));
    }
}
