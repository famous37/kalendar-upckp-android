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
    @Test public void nativeScreenAndBack(){
        rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);});
        onView(withContentDescription("Церковні календарі")).perform(androidx.test.espresso.action.ViewActions.scrollTo(),androidx.test.espresso.action.ViewActions.click());
        rule.getScenario().onActivity(a->{assertEquals(MainActivity.Screen.ARTICLE,a.screen);assertEquals(-1,a.articleSection);a.showArticleSection(3);assertEquals(3,a.articleSection);});
        onView(withTagValue(org.hamcrest.Matchers.is((Object)"calendar_article"))).check(matches(isDisplayed()));
        pressBack();
        rule.getScenario().onActivity(a->{assertEquals(MainActivity.Screen.ARTICLE,a.screen);assertEquals(-1,a.articleSection);});
        pressBack();
        rule.getScenario().onActivity(a->assertEquals(MainActivity.Screen.DAY,a.screen));
    }
}
