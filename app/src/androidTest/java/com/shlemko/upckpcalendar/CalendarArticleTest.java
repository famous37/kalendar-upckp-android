package com.shlemko.upckpcalendar;

import android.content.Context;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;

@RunWith(AndroidJUnit4.class)
public class CalendarArticleTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void bundledArticleStructure()throws Exception{
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        for(String lang:new String[]{"uk","en"}){
            JSONObject article=new JSONObject(Artwork.assetText(ctx,"articles/calendar-"+lang+".json"));
            JSONArray sections=article.getJSONArray("sections");
            assertEquals(5,sections.length());int rows=0,links=0;
            for(int s=0;s<sections.length();s++){
                JSONArray blocks=sections.getJSONObject(s).getJSONArray("blocks");
                for(int b=0;b<blocks.length();b++){
                    JSONObject block=blocks.getJSONObject(b);
                    if("table".equals(block.getString("kind"))){
                        int cols=block.getJSONArray("headers").length();
                        JSONArray table=block.getJSONArray("rows");rows+=table.length();
                        for(int r=0;r<table.length();r++)assertEquals(cols,table.getJSONArray(r).length());
                    }
                    if("sources".equals(block.getString("kind"))){
                        JSONArray source=block.getJSONArray("links");links+=source.length();
                        for(int r=0;r<source.length();r++)assertTrue(source.getJSONObject(r).getString("url").startsWith("https://"));
                    }
                }
            }
            assertEquals(33,rows);assertEquals(18,links);
        }
    }
    @Test public void allCuratedLinksUsePlaySafeDestinations()throws Exception{
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        java.util.List<String> baseline=new java.util.ArrayList<>();
        for(String lang:new String[]{"uk","en"}){
            JSONObject article=new JSONObject(Artwork.assetText(ctx,"articles/calendar-"+lang+".json"));
            JSONArray sections=article.getJSONArray("sections");
            java.util.List<String> current=new java.util.ArrayList<>();
            for(int s=0;s<sections.length();s++){
                JSONArray blocks=sections.getJSONObject(s).getJSONArray("blocks");
                for(int b=0;b<blocks.length();b++){
                    JSONObject block=blocks.getJSONObject(b);
                    if(!"sources".equals(block.getString("kind")))continue;
                    JSONArray links=block.getJSONArray("links");
                    for(int i=0;i<links.length();i++){
                        String url=links.getJSONObject(i).getString("url");
                        assertTrue(url,ExternalLinks.allowed(url,true));
                        current.add(url);
                    }
                }
            }
            assertEquals(18,current.size());
            assertEquals(18,new java.util.HashSet<>(current).size());
            if("uk".equals(lang))baseline=current;else assertEquals(baseline,current);
        }
        java.util.Collection<Artwork.Work> artwork=Artwork.catalogue(ctx);
        assertFalse(artwork.isEmpty());
        for(Artwork.Work work:artwork)assertTrue(work.source,ExternalLinks.allowed(work.source,true));
        assertTrue(ExternalLinks.allowed(ExternalLinks.PRIVACY,true));
        assertTrue(ExternalLinks.allowed(ExternalLinks.PLAY_LISTING,true));
        assertTrue(ExternalLinks.allowed("https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/sluzhebnyk/navchalni-vidomosti/",true));
    }
    @Test public void playBuildClearsLegacyUpdateState(){
        if(!BuildConfig.PLAY_DISTRIBUTION)return;
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        UpdateWorker.state(ctx).edit().putString("tag","v99.0.0").putString("url",UpdateWorker.PAGE+"/tag/v99.0.0").commit();
        UpdateWorker.schedule(ctx);
        assertFalse(UpdateWorker.enabled(ctx));
        assertEquals("",UpdateWorker.latest(ctx));
        assertFalse(UpdateWorker.state(ctx).contains("tag"));
        assertEquals(ExternalLinks.PLAY_LISTING,UpdateWorker.releaseUrl(ctx));
    }
    @Test public void nativeScreenAndBack(){
        rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);});
        rule.getScenario().onActivity(a->{
            DayList list=a.getWindow().getDecorView().findViewWithTag("day_list");assertNotNull(list);list.showFooter();
        });
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"day_article_entry"))).check(matches(isDisplayed())).perform(androidx.test.espresso.action.ViewActions.click());
        rule.getScenario().onActivity(a->{assertEquals(MainActivity.Screen.ARTICLE,a.screen);assertEquals(-1,a.articleSection);a.showArticleSection(3);assertEquals(3,a.articleSection);});
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"calendar_article"))).check(matches(isDisplayed()));
        pressBack();
        rule.getScenario().onActivity(a->{assertEquals(MainActivity.Screen.ARTICLE,a.screen);assertEquals(-1,a.articleSection);});
        pressBack();
        rule.getScenario().onActivity(a->assertEquals(MainActivity.Screen.DAY,a.screen));
    }

    @Test public void contentsVisibleAndEveryChapterOpensInBothLanguages() throws Exception {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String original=CalendarPreferences.prefs(ctx).getString("language","uk");
        try {
            for(String lang:new String[]{"uk","en"}){
                rule.getScenario().onActivity(a->{
                    a.prefs.edit().putString("language",lang).commit();
                    a.navigate(MainActivity.Screen.DAY);
                });
                rule.getScenario().recreate();
                rule.getScenario().onActivity(a->a.openArticle());
                // Do not scroll first: the first contents row must be visible on launch.
                onView(withTagValue(org.hamcrest.Matchers.is((Object)"article_toc_0"))).check(matches(isDisplayed()));
                for(int index=0;index<5;index++){
                    final int chapter=index;
                    onView(withTagValue(org.hamcrest.Matchers.is((Object)("article_toc_"+chapter))))
                        .perform(ReaderTestActions.safeScrollTo(),androidx.test.espresso.action.ViewActions.click());
                    onView(withTagValue(org.hamcrest.Matchers.is((Object)"article_chapter_heading"))).check(matches(isDisplayed()));
                    rule.getScenario().onActivity(a->assertEquals(chapter,a.articleSection));
                    pressBack();
                    rule.getScenario().onActivity(a->assertEquals(-1,a.articleSection));
                    onView(withTagValue(org.hamcrest.Matchers.is((Object)"article_toc_0"))).check(matches(isDisplayed()));
                }
            }
        } finally {
            rule.getScenario().onActivity(a->a.prefs.edit().putString("language",original).commit());
            rule.getScenario().recreate();
        }
    }

    @Test public void readerNavigationAndResume(){
        rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.openArticle();a.showArticleSection(1);});
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"article_nav_next"))).check(matches(isDisplayed())).perform(androidx.test.espresso.action.ViewActions.click());
        rule.getScenario().onActivity(a->assertEquals(2,a.articleSection));
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"article_nav_prev"))).perform(androidx.test.espresso.action.ViewActions.click());
        rule.getScenario().onActivity(a->assertEquals(1,a.articleSection));
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"article_nav_contents"))).perform(androidx.test.espresso.action.ViewActions.click());
        rule.getScenario().onActivity(a->assertEquals(-1,a.articleSection));
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"article_resume"))).perform(ReaderTestActions.safeScrollTo(),androidx.test.espresso.action.ViewActions.click());
        rule.getScenario().onActivity(a->assertEquals(1,a.articleSection));
        rule.getScenario().recreate();
        rule.getScenario().onActivity(a->assertEquals(1,a.articleSection));
    }

    @Test public void articleHorizontalGesturesRespectBoundaries(){
        rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.openArticle();a.showArticleSection(1);});
        org.hamcrest.Matcher<Object> tag=org.hamcrest.Matchers.is((Object)"calendar_article");
        // Fast horizontal gestures on the reader, not the system gesture edges.
        onView(withTagValue(tag)).perform(articleSwipe(true));
        rule.getScenario().onActivity(a->assertEquals(2,a.articleSection));
        onView(withTagValue(tag)).perform(articleSwipe(false));
        rule.getScenario().onActivity(a->assertEquals(1,a.articleSection));
        rule.getScenario().onActivity(a->a.showArticleSection(4));
        onView(withTagValue(tag)).perform(articleSwipe(true));
        rule.getScenario().onActivity(a->assertEquals(4,a.articleSection));
        rule.getScenario().onActivity(a->a.showArticleSection(0));
        onView(withTagValue(tag)).perform(articleSwipe(false));
        rule.getScenario().onActivity(a->assertEquals(-1,a.articleSection));
        onView(withTagValue(tag)).perform(articleSwipe(true));
        rule.getScenario().onActivity(a->assertEquals(0,a.articleSection));
    }
    private static androidx.test.espresso.ViewAction articleSwipe(boolean left){
        androidx.test.espresso.action.CoordinatesProvider start=v->{
            int[] p=new int[2];v.getLocationOnScreen(p);
            return new float[]{p[0]+v.getWidth()*(left?.80f:.20f),p[1]+v.getHeight()*.40f};
        };
        androidx.test.espresso.action.CoordinatesProvider end=v->{
            int[] p=new int[2];v.getLocationOnScreen(p);
            return new float[]{p[0]+v.getWidth()*(left?.20f:.80f),p[1]+v.getHeight()*.40f};
        };
        return new androidx.test.espresso.action.GeneralSwipeAction(
            androidx.test.espresso.action.Swipe.FAST,start,end,androidx.test.espresso.action.Press.FINGER);
    }
}
