package com.shlemko.upckpcalendar;

import android.view.View;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import org.junit.Rule;
import org.junit.Test;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.*;

/** Verify the actual UI does not duplicate source and process notes in prayer
 * reading, while the real About link exposes every original citation. */
public final class PrayerBookProvenanceTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void sourcesLiveUnderAboutRatherThanAnyPrayerView(){
        final String[] previous={""},licenses={""},catalogue={""},title={""},original={""};
        final boolean[] lettering={false},hadLang={false},hadLettering={false};
        rule.getScenario().onActivity(a->{
            previous[0]=a.prayerBook.language;lettering[0]=a.prayerBook.ukrainianLettering;
            hadLang[0]=a.prefs.contains(PrayerBookState.LANGUAGE_KEY);
            hadLettering[0]=a.prefs.contains(PrayerBookState.LETTERING_KEY);
        });
        try{
            rule.getScenario().onActivity(a->{
                licenses[0]=a.getString(R.string.licenses);
                boolean en="en".equals(ChurchDate.language.getLanguage());
                catalogue[0]=en?"Sources of individual prayers":"Джерела окремих молитов";
                title[0]=en?"Short Morning Prayer Rule":"Коротке ранішнє правило";
                a.navigate(MainActivity.Screen.PRAYERBOOK);a.prayerBook.showGroups();a.render();
                String id="morning-1917-short";
                a.openPrayerCategory("morning");a.openPrayer(id);
                String[] modes={"uk","en","cu","cu-uk"};
                String[] expected={"Коротке ранішнє правило","Short Morning Prayer Rule",
                    "Молитвы утреннія (краткія)","Молитви утреннія (краткія)"};
                PrayerBookSections sections;
                try{
                    PrayerBookCorpus corpus=PrayerBookCorpus.load(a);PrayerBookTranslit trans=PrayerBookTranslit.load(a,corpus);
                    sections=PrayerBookSections.load(a,corpus,trans,PrayerBookPresentation.load(a,corpus,trans));
                }catch(Exception e){throw new AssertionError(e);}
                for(int i=0;i<modes.length;i++){
                    boolean letters="cu-uk".equals(modes[i]);
                    a.setPrayerLanguage(letters?"cu":modes[i]);a.setPrayerLettering(letters);
                    View root=a.getWindow().getDecorView();
                    if(a.prayerBook.reading())a.onBackPressed();
                    assertEquals(expected[i],((TextView)root.findViewWithTag("prayer_entry_title")).getText().toString());
                    assertNull(root.findViewWithTag("prayer_share"));
                    root.findViewWithTag("prayer_section_psalm-50").performClick();
                    PrayerBookSections.Section part=sections.section(id,modes[i],"psalm-50");
                    TextView heading=root.findViewWithTag("prayer_title");
                    assertEquals(part.title,heading.getText().toString());
                    assertNull(root.findViewWithTag("prayer_source"));
                    assertNull(root.findViewWithTag("prayer_lettering_source"));
                    assertNull(root.findViewWithTag("prayer_lettering_notice"));
                    assertNotNull(root.findViewWithTag("prayer_share"));
                    android.widget.LinearLayout body=root.findViewWithTag("prayer_text");
                    assertNotNull(body);assertEquals(part.blocks.size(),body.getChildCount());
                    for(int k=0;k<body.getChildCount();k++){
                        String text=((TextView)body.getChildAt(k)).getText().toString();
                        assertEquals(part.blocks.get(k).text,text);
                        assertFalse(text.startsWith("Редакційна примітка"));
                        assertFalse(text.startsWith("Editorial note:"));
                    }
                }
                a.prayerBook.showGroups();a.render();
                try{
                    PrayerBookCorpus p=PrayerBookCorpus.load(a);
                    PrayerBookCorpus.Variant variant=p.prayer(id).in(en?"en":"uk");
                    original[0]=variant.title+"\n"+variant.source.citation();
                }catch(Exception ex){throw new AssertionError(ex);}
            });
            onView(isRoot()).check(matches(not(hasDescendant(withText(licenses[0])))));
            rule.getScenario().onActivity(MainActivity::about);
            onView(withText(licenses[0])).perform(ReaderTestActions.safeScrollTo(),click());
            onView(withText(catalogue[0])).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
            onView(withText(title[0])).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
            onView(isRoot()).inRoot(isDialog()).check(matches(hasDescendant(withText(original[0]))));
            pressBack();pressBack();pressBack();
        }finally{
            rule.getScenario().onActivity(a->{
                a.prayerBook.changeLanguage(a.prefs,previous[0]);a.prayerBook.changeLettering(a.prefs,lettering[0]);
                if(!hadLang[0])a.prefs.edit().remove(PrayerBookState.LANGUAGE_KEY).apply();
                if(!hadLettering[0])a.prefs.edit().remove(PrayerBookState.LETTERING_KEY).apply();
                a.prayerBook.showGroups();a.navigate(MainActivity.Screen.DAY);
            });
        }
    }
}
