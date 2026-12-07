package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Locale;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class LocalePreferenceTest {
    @Rule public final ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void automaticLanguageUsesOnlyUkrainianAndRussianForUkrainian() {
        for(String tag:new String[]{"uk","uk-UA","ru","ru-RU","ru-KZ"})
            assertEquals("uk",CalendarPreferences.languageForSystem(Locale.forLanguageTag(tag)).getLanguage());
        for(String tag:new String[]{"en-US","en-GB","pl-PL","de-DE","fr-FR","es-ES","be-BY","ar","am-ET","ja-JP","zh-CN"})
            assertEquals("en",CalendarPreferences.languageForSystem(Locale.forLanguageTag(tag)).getLanguage());
    }
    @Test public void automaticAndManualModesSurviveRecreation() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=CalendarPreferences.prefs(c);
        String previous=p.getString("language",null);
        try {
            for(String mode:new String[]{"system","uk","en","system"}){
                if(mode.equals("system"))p.edit().remove("language").commit();
                else p.edit().putString("language",mode).commit();
                rule.getScenario().recreate();
                String expected=mode.equals("system")?CalendarPreferences.systemLanguage().getLanguage():mode;
                rule.getScenario().onActivity(a->{
                    assertEquals(expected,CalendarPreferences.language(a).getLanguage());
                    assertEquals(expected,ChurchDate.language.getLanguage());
                    assertEquals(expected,a.getResources().getConfiguration().getLocales().get(0).getLanguage());
                    assertEquals(expected,CalendarPreferences.date(a,a.date.jdn).locale.getLanguage());
                });
            }
        } finally {
            if(previous==null)p.edit().remove("language").commit();
            else p.edit().putString("language",previous).commit();
            rule.getScenario().recreate();
        }
    }
}
