package com.shlemko.upckpcalendar;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;
import android.os.SystemClock;
import android.widget.TextView;
import android.view.View;
import androidx.test.platform.app.InstrumentationRegistry;

@RunWith(AndroidJUnit4.class)
public class NextCalendarTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private void pascha(){
        rule.getScenario().onActivity(a->a.selectDay(CalendarMath.gregorianToJdn(2027,5,2)));
    }
    private void title(String label){
        onView(withText(label)).inRoot(isDialog()).check(matches(isDisplayed()));
    }
    @Test public void openLocalModulesAndReturn(){
        pascha();
        rule.getScenario().onActivity(a->PersonalCalendar.show(a));
        title("Пом’яник та іменини");pressBack();
        rule.getScenario().onActivity(a->LocalBackup.show(a));
        title("Резервна копія");pressBack();
        rule.getScenario().onActivity(a->YearOverview.show(a));
        title("Огляд року");pressBack();
        rule.getScenario().onActivity(a->IconGallery.show(a));
        title("Галерея ікон");pressBack();
        rule.getScenario().onActivity(a->ShareCard.show(a));
        title("Листівка дня");pressBack();
        rule.getScenario().onActivity(a->assertEquals(2027,a.date.civil[0]));
    }
    @Test public void searchAndReferenceLibrary(){
        pascha();
        rule.getScenario().onActivity(AdvancedSearch::show);
        title("Розширений пошук");pressBack();
        rule.getScenario().onActivity(SaintLibrary::show);
        title("Синаксар");pressBack();
        rule.getScenario().onActivity(DayLayout::show);
        title("Вигляд дня");pressBack();
        rule.getScenario().onActivity(OfflinePacks::show);
        title("Матеріяли офлайн");pressBack();
        rule.getScenario().onActivity(a->assertEquals(5,a.date.civil[1]));
    }
    @Test public void januaryEighthUsesThePreviousChurchYearAndOpensOneLife(){
        int selected=CalendarMath.gregorianToJdn(2027,1,8);
        rule.getScenario().onActivity(a->{
            a.selectDay(selected);
            assertEquals("",SaintLibrary.dayLink(a,a.date));
            assertEquals("@euthymius_sardis",LifeLinks.find(a,a.date,a.date.record(a.data).saints.get(0)));
            assertEquals("@evaristus_studite",LifeLinks.find(a,a.date,a.date.record(a.data).saints.get(2)));
            ChurchDate nicholas=new ChurchDate(CalendarMath.gregorianToJdn(2026,12,19),CalendarStyle.JULIAN,a.date.locale);
            String name=nicholas.record(a.data).saints.get(0);
            assertEquals("@nicholas_myra",LifeLinks.find(a,nicholas,name));
            assertEquals(null,LifeLinks.find(a,a.date,name));
            SaintLibrary.show(a);
        });
        for(String s:new String[]{"26 грудня 2026","8 січня 2027","Собор Пресвятої Богородиці","Преподобний Єварест Студит"})
            onView(withText(containsString(s))).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        onView(withText("Апостол Андрій Первозваний")).inRoot(isDialog()).check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
        pressBack();
        rule.getScenario().onActivity(a->{
            android.widget.TextView row=new android.widget.TextView(a);
            LifeLinks.bind(a,a.date,row,a.date.record(a.data).saints.get(2),false);
            assertTrue(row.performClick());
        });
        title("Житіє");
        pressBack();
        rule.getScenario().onActivity(a->assertEquals(selected,a.date.jdn));
    }
    @Test public void offlineReaderStaysInsideTheSelectedDay(){
        int selected=CalendarMath.gregorianToJdn(2027,1,21);
        // The public CI sample and the complete private shelf have separately
        // reviewed titles for the same saint. Assert the exact installed edition.
        int shelf=LifeBooks.index(InstrumentationRegistry.getInstrumentation().getTargetContext()).length();
        assertTrue(shelf==42||shelf==1691);
        String expectedTitle=shelf==1691?"Преподобний Григорій, затворник Києво-Печерський":
            "Преподобний Григорій Затворник, у Дальніх печерах";
        String expectedPeriod="XIII–XIV століття (за переданням)";
        rule.getScenario().onActivity(a->{
            a.selectDay(selected);
            String label=a.date.record(a.data).saints.get(3);
            String key=(String)LifeLinks.find(a,a.date,label);
            assertEquals("prepodobnyy-hryhoriy-zatvornyk-pecherskyy-v-dalnikh-pecherakh",key);
            assertTrue(LifeReader.local(a,key).length()>=3);
            assertEquals(expectedTitle,LifeReader.local(a,key).optString(0));
            assertEquals(expectedPeriod,LifePeriods.label(a,key,false));
            assertNotNull(LifeBooks.article(a,key,false));
            android.widget.TextView row=new android.widget.TextView(a);
            LifeLinks.bind(a,a.date,row,label,false);
            assertTrue(row.performClick());
        });
        title("Житіє");
        title(expectedTitle+" · "+expectedPeriod);
        // The real sample and full shelf share through the same pinned,
        // accessible top action, never the previous duplicate bottom button.
        onView(withTagValue(is((Object)"life_share"))).inRoot(isDialog())
            .check(matches(allOf(isDisplayed(),isClickable(),withContentDescription("Поділитися житієм"))));
        onView(withText("Поділитися житієм")).inRoot(isDialog())
            .check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
        pressBack();
        rule.getScenario().onActivity(a->assertEquals(selected,a.date.jdn));
    }
    @Test public void readPackagedLivesWithoutInternetPermission()throws Exception{
        android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        if(context.getPackageName().endsWith(".personaltest")){
            assertEquals(android.content.pm.PackageManager.PERMISSION_DENIED,
                    context.checkSelfPermission(android.Manifest.permission.INTERNET));
        }
        org.json.JSONObject index=LifeBooks.index(context);
        assertTrue(index.length()==42||index.length()==1691);
        for(java.util.Iterator<String> it=index.keys();it.hasNext();){
            String key=it.next();
            org.json.JSONArray article=LifeBooks.article(context,key,false);
            assertNotNull(key,article);
            assertEquals(index.getJSONArray(key).getString(1),article.getString(0));
            org.json.JSONArray en=LifeBooks.article(context,key,true);
            assertNotNull(key,en);
            assertEquals(index.getJSONArray(key).getString(3),en.getString(0));
            assertEquals(article.length(),en.length());
            for(int i=1;i<article.length();i++){
                assertFalse(article.getString(i).trim().isEmpty());
                assertFalse(en.getString(i).trim().isEmpty());
            }
        }
        assertNull(LifeBooks.article(context,"../",true));
    }
    @Test public void languageSwitchKeepsDateAndChangesStory(){
        final int day=CalendarMath.gregorianToJdn(2027,1,8);
        rule.getScenario().onActivity(a->{
            a.selectDay(day);
            String key="sobor-presviatoi-bohorodytsi";
            String uk=LifeReader.local(a,key,false).optString(0);
            String en=LifeReader.local(a,key,true).optString(0);
            assertTrue(uk.contains("Богородиці"));
            assertTrue(en.contains("Theotokos"));
            assertEquals(uk,LifeReader.local(a,key,false).optString(0));
            assertEquals(day,a.date.jdn);
            ChurchDate other=new ChurchDate(day,a.date.calendarStyle,java.util.Locale.ENGLISH);
            assertEquals(LifeLinks.forDay(a,a.date),LifeLinks.forDay(a,other));
            org.json.JSONArray info=LifeBooks.index(a).optJSONArray(key);
            LifeDirectory.Entry entry=new LifeDirectory.Entry(key,info,"",true);
            assertEquals(en,entry.title);
            assertTrue(entry.search.contains(CalendarIndex.fold(uk)));
        });
    }
    @Test public void transferredLeapDayLivesKeepTheirOfflineLinks(){
        rule.getScenario().onActivity(a->{
            String[] keys={"prepodobnyy-kassian-rymlianyn","muchenyk-feoktyryst-spovidnyk",
                    "prepodobnyy-ioan-nazvanyy-varsonofiiem-iepyskop-damaskyy"};
            String[][] names={
                {"Прп. Касіяна Римлянина (435)","Мч. Феокториста (VIII)",
                    "Прп. Іоанна, нареченого Варсонофієм, єп. Дамаського (V)"},
                {"Venerable John Cassian the Roman (435).","Martyr Theocteristus (8th c.).",
                    "Venerable John, named Barsanuphius, Bishop of Damascus (5th c.)."}};
            java.util.Locale[] languages={java.util.Locale.forLanguageTag("uk-UA"),java.util.Locale.ENGLISH};
            for(CalendarStyle style:CalendarStyle.values())for(int i=0;i<languages.length;i++){
                ChurchDate common=new ChurchDate(style.jdn(2027,2,28),style,languages[i]);
                ChurchDate leapEve=new ChurchDate(style.jdn(2028,2,28),style,languages[i]);
                ChurchDate leap=new ChurchDate(style.jdn(2028,2,29),style,languages[i]);
                for(int k=0;k<keys.length;k++){
                    String name=names[i][k],key=keys[k];
                    assertTrue(common.record(a.data).saints.contains(name));
                    assertEquals(key,LifeLinks.find(a,common,name));
                    assertTrue(LifeLinks.forDay(a,common).contains(key));
                    assertFalse(leapEve.record(a.data).saints.contains(name));
                    assertNull(LifeLinks.find(a,leapEve,name));
                    assertFalse(LifeLinks.forDay(a,leapEve).contains(key));
                    assertTrue(leap.record(a.data).saints.contains(name));
                    assertEquals(key,LifeLinks.find(a,leap,name));
                    assertTrue(LifeLinks.forDay(a,leap).contains(key));
                }
            }
        });
    }
    @Test public void fixedAndMovingNamesOpenOneText(){
        rule.getScenario().onActivity(a->{
            ChurchDate d=new ChurchDate(2462185,CalendarStyle.GREGORIAN,a.date.locale);
            assertTrue(LifeLinks.same(a,d,"Великомученика Феодора Тирона","Пам’ять великомученика Феодора Тирона"));
            assertEquals("@mary_egypt",LifeLinks.find(a,d,"Стояння преподобної Марії Єгипетської · перенесено"));
            assertFalse(LifeLinks.same(a,d,"Преподобної Марії Єгипетської","Святителя Григорія Палами"));
        });
    }
    @Test public void directoryFindsTheRealDayAndUsesBundledText(){
        rule.getScenario().onActivity(a->{
            a.selectDay(CalendarMath.gregorianToJdn(2027,1,8));
            java.util.List<LifeDirectory.Entry> directory=LifeDirectory.list(a);
            java.util.Set<String> found=new java.util.HashSet<>();
            for(LifeDirectory.Entry entry:directory){
                if(entry.id.equals("sobor-presviatoi-bohorodytsi")||entry.id.equals("zakhei-yerykhonskyi")){
                    ChurchDate occurrence=entry.occurrence(a,a.date);
                    assertNotNull(entry.id,occurrence);
                    assertTrue(LifeLinks.forDay(a,occurrence).contains(entry.id));
                    assertNotNull(LifeBooks.article(a,entry.id,false));
                    found.add(entry.id);
                }
            }
            assertEquals(2,found.size());
        });
    }
    @Test public void twelveApostlesAndRecycledDayRows(){
        rule.getScenario().onActivity(a->{
            ChurchDate date=new ChurchDate(CalendarMath.gregorianToJdn(2027,7,13),CalendarStyle.JULIAN,a.date.locale);
            android.widget.TextView row=new android.widget.TextView(a);
            LifeLinks.bind(a,date,row,date.record(a.data).feast,true);
            android.text.Spanned names=(android.text.Spanned)row.getText();
            assertEquals(13,names.getSpans(0,names.length(),android.text.style.ClickableSpan.class).length);
            LifeLinks.bind(a,date,row,"Ікона",false);
            assertFalse(row.isClickable());
            assertFalse(row.hasOnClickListeners());
            assertNull(row.getMovementMethod());
        });
    }
    @Test public void nameDayFromLifeUsesTheChosenCommemoration(){
        int selected=CalendarMath.gregorianToJdn(2027,1,14);
        rule.getScenario().onActivity(a->{a.selectDay(selected);SaintLibrary.show(a);});
        onView(withText("Святитель Василій Великий")).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo(),click());
        onView(allOf(withText("Додати іменини"),hasSibling(withText("12 лютого 2027"))))
                .inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("2027-02-12")).inRoot(isDialog()).check(matches(isAssignableFrom(android.widget.EditText.class)));
        onView(withText("Святитель Василій Великий")).inRoot(isDialog())
                .check(matches(isAssignableFrom(android.widget.EditText.class)));
        rule.getScenario().onActivity(a->assertEquals(selected,a.date.jdn));
    }
    @Test public void groupedSettingsKeepTheOpenSectionAfterRefresh(){
        rule.getScenario().onActivity(a->{
            int original=a.settingsGroups;
            try{
                a.settingsGroups=0;
                View page=new InfoPages(a).settings();
                for(int id=0;id<6;id++){
                    View header=page.findViewWithTag("settings_group_"+id);
                    assertNotNull(header);
                    assertTrue(header.isFocusable());
                    assertNotNull(header.getContentDescription());
                    android.view.ViewGroup parent=(android.view.ViewGroup)header.getParent();
                    View body=parent.getChildAt(parent.indexOfChild(header)+1);
                    assertEquals(View.GONE,body.getVisibility());
                    header.performClick();
                    assertEquals(View.VISIBLE,body.getVisibility());
                    assertEquals(1<<id,a.settingsGroups);
                    View restored=new InfoPages(a).settings().findViewWithTag("settings_group_"+id);
                    android.view.ViewGroup container=(android.view.ViewGroup)restored.getParent();
                    assertEquals(View.VISIBLE,container.getChildAt(container.indexOfChild(restored)+1).getVisibility());
                    header.performClick();
                    assertEquals(View.GONE,body.getVisibility());
                }
            }finally{a.settingsGroups=original;}
        });
    }
    @Test public void psalterOpensForJanuaryEighthWithoutIntermediateScreens(){
        int selected=CalendarMath.gregorianToJdn(2027,1,8);
        rule.getScenario().onActivity(a->a.selectDay(selected));
        onView(withText("Псалтир")).check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
        onView(withText("Читання дня і піст")).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("Читання дня")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("Псалтир")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        title("Псалтир");
        for(String s:new String[]{"26 грудня 2026","8 січня 2027","Собор Пресвятої Богородиці"})
            onView(withText(containsString(s))).inRoot(isDialog()).check(matches(isDisplayed()));
        for(String removed:new String[]{"Октоїх","Піснеспіви дня","Читання за службами","Для читця й хору","Чому саме так?","Храмове свято"})
            onView(withText(removed)).inRoot(isDialog()).check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
        pressBack();title("Читання дня");pressBack();title("Читання дня і піст");pressBack();
        rule.getScenario().onActivity(a->assertEquals(selected,a.date.jdn));
    }
    @Test public void printAndAlerts(){
        pascha();
        rule.getScenario().onActivity(ParishBulletin::show);
        title("Парафіяльний вісник");pressBack();
        rule.getScenario().onActivity(ReminderExport::show);
        onView(withText(startsWith("Вибрані нагадування · "))).inRoot(isDialog()).check(matches(isDisplayed()));
        pressBack();
    }
    @Test public void readPsalterWithoutNetwork(){
        pascha();
        rule.getScenario().onActivity(a->PsalterReader.show(a,a.date));
        title("Псалтир");
        long limit=SystemClock.elapsedRealtime()+15000;
        while(true){
            try{
                onView(withText("Кафизма 17")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
                break;
            }catch(androidx.test.espresso.NoMatchingViewException missing){
                if(SystemClock.elapsedRealtime()>limit)throw missing;
                SystemClock.sleep(150);
            }
        }
        title("Кафизма 17");
        onView(withText("Псалом 118")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Відкрити псалом у Біблії онлайн · Псалом 118")).inRoot(isDialog())
            .check(matches(isDisplayed()));
        onView(withText(startsWith("1  Блаженні непорочні, що ходять у законі Господнім."))).inRoot(isDialog())
            .check((verse,missing)->{
                if(missing!=null)throw missing;
                assertTrue("Offline psalm text remains selectable",((TextView)verse).isTextSelectable());
            });
        pressBack();pressBack();
    }
    @Test public void offlineScriptureAndService(){
        pascha();
        onView(withText("Читання дня і піст")).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText("Читання дня")).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onView(withText(allOf(containsString("Ін."),containsString("1:1–17")))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click());
        title("Святе Письмо");
        long until=SystemClock.elapsedRealtime()+12000;
        while(true){
            try{
                onView(withText(containsString("1:17  "))).inRoot(isDialog()).check(matches(isAssignableFrom(TextView.class)));
                break;
            }catch(androidx.test.espresso.NoMatchingViewException e){
                if(SystemClock.elapsedRealtime()>until)throw e;
                SystemClock.sleep(200);
            }
        }
        pressBack();pressBack();title("Читання дня і піст");pressBack();
    }
    @Test public void launcherLabelsAndAdaptiveLayers(){
        rule.getScenario().onActivity(a->{
            for(String tag:new String[]{"uk-UA","ru-RU","en-GB","am-ET"}){
                android.content.res.Configuration cfg=new android.content.res.Configuration(
                        a.getResources().getConfiguration());
                cfg.setLocale(java.util.Locale.forLanguageTag(tag));
                android.content.Context local=a.createConfigurationContext(cfg);
                boolean uk=tag.startsWith("uk-")||tag.startsWith("ru-");
                assertEquals(tag,uk?"Церковний календар":"Orthodox Church Calendar",
                        local.getString(R.string.launcher_name));
                assertEquals(tag,uk?"Церковний календар (α17)":"Church Calendar (α17)",
                        local.getString(R.string.launcher_personal));
            }
            android.graphics.drawable.Drawable icon=a.getDrawable(R.mipmap.ic_church_calendar);
            assertNotNull(icon);
            if(android.os.Build.VERSION.SDK_INT>=26)checkAdaptiveLayers(icon);
        });
    }
    @androidx.annotation.RequiresApi(26)
    private static void checkAdaptiveLayers(android.graphics.drawable.Drawable icon){
        assertTrue(icon instanceof android.graphics.drawable.AdaptiveIconDrawable);
        android.graphics.drawable.AdaptiveIconDrawable adaptive=
                (android.graphics.drawable.AdaptiveIconDrawable)icon;
        assertNotNull(adaptive.getForeground());
        assertNotNull(adaptive.getBackground());
        if(android.os.Build.VERSION.SDK_INT>=33)assertNotNull(adaptive.getMonochrome());
    }
    @Test public void remoteCalendarCardsFillEveryHostSize(){
        rule.getScenario().onActivity(a->{
            int[] layouts={R.layout.widget_calendar_compact,R.layout.widget_calendar,
                    R.layout.widget_calendar_large};
            int[][] dp={{130,62},{180,95},{320,210}};
            float density=a.getResources().getDisplayMetrics().density;
            for(int i=0;i<layouts.length;i++){
                int w=Math.round(dp[i][0]*density),h=Math.round(dp[i][1]*density);
                android.widget.RemoteViews template=new android.widget.RemoteViews(
                        a.getPackageName(),layouts[i]);
                template.setTextViewText(R.id.widget_date,"01.05.2027");
                template.setTextViewText(R.id.widget_saints,"Святі дня");
                android.widget.FrameLayout host=new android.widget.FrameLayout(a);
                View root=template.apply(a,host);
                host.addView(root);
                host.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                host.layout(0,0,w,h);
                View card=root.findViewById(R.id.widget_card);
                assertSame(root,card);
                assertNotNull(card.getBackground());
                assertEquals(w,card.getWidth());
                assertEquals(h,card.getHeight());
                TextView date=card.findViewById(R.id.widget_date);
                assertEquals("01.05.2027",date.getText().toString());
                assertTrue(date.getWidth()>0&&date.getHeight()>0);
            }
        });
    }
}
