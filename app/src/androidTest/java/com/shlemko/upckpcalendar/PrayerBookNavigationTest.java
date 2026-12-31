package com.shlemko.upckpcalendar;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class PrayerBookNavigationTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);

    @Test public void fifthTabOpensOfflinePrayerAndBackRestoresIndex() {
        rule.getScenario().onActivity(a->{
            String oldLang=a.prayerBook.language;int oldFont=a.prayerBook.font;
            boolean hadLang=a.prefs.contains(PrayerBookState.LANGUAGE_KEY),hadFont=a.prefs.contains(PrayerBookState.FONT_KEY);
            try{
                a.navigate(MainActivity.Screen.PRAYERBOOK);a.prayerBook.showGroups();a.render();
                View root=a.getWindow().getDecorView();
                assertNotNull(root.findViewWithTag("calendar_tab_prayerbook"));
                assertNotNull(root.findViewWithTag("prayerbook_library"));
                PrayerBookCorpus book;PrayerBookPresentation presentation;PrayerBookSections sections;
                try{
                    book=PrayerBookCorpus.load(a);
                    PrayerBookTranslit trans=PrayerBookTranslit.load(a,book);
                    presentation=PrayerBookPresentation.load(a,book,trans);
                    sections=PrayerBookSections.load(a,book,trans,presentation);
                }catch(Exception e){throw new AssertionError("Missing verified offline corpus",e);}
                assertFalse(book.prayers.isEmpty());
                PrayerBookCorpus.Prayer p=book.prayers.get(0);
                View group=root.findViewWithTag("prayer_category_"+p.category);
                assertNotNull(group);assertNull(root.findViewWithTag("prayer_item_"+p.id));
                group.performClick();assertEquals(p.category,a.prayerBook.category);
                assertNotNull(root.findViewWithTag("prayer_category_title"));
                String lang=p.availableLanguage(),appLanguage=ChurchDate.language.getLanguage();
                a.setPrayerLanguage(lang);
                assertEquals(appLanguage,ChurchDate.language.getLanguage());
                View item=root.findViewWithTag("prayer_item_"+p.id);
                assertNotNull(item);item.performClick();
                PrayerBookPresentation.Reading clean=presentation.reading(p.id,lang);
                assertEquals(clean.title,((TextView)root.findViewWithTag("prayer_entry_title")).getText().toString());
                assertNotNull(root.findViewWithTag("prayerbook_sections"));
                assertNull(root.findViewWithTag("prayer_text"));
                assertNull(root.findViewWithTag("prayer_share"));
                java.util.List<PrayerBookSections.Section> pages=sections.sections(p.id,lang);
                assertTrue(pages.size()>1);
                for(PrayerBookSections.Section part:pages)assertNotNull(root.findViewWithTag("prayer_section_"+part.id));
                PrayerBookSections.Section part=pages.get(0);
                assertTrue(root.findViewWithTag("prayer_section_"+part.id).performClick());
                TextView title=root.findViewWithTag("prayer_title");
                assertEquals(part.title,title.getText().toString());
                assertEquals(lang,title.getTextLocale().getLanguage());
                LinearLayout body=root.findViewWithTag("prayer_text");
                assertNotNull(body);assertEquals(part.blocks.size(),body.getChildCount());
                for(int i=0;i<body.getChildCount();i++){
                    TextView paragraph=(TextView)body.getChildAt(i);
                    assertEquals(part.blocks.get(i).text,paragraph.getText().toString());
                    assertEquals(lang,paragraph.getTextLocale().getLanguage());
                }
                int chosenFont=a.prayerBook.font==24?20:24;
                a.setPrayerFont(chosenFont);
                assertEquals(chosenFont,a.prefs.getInt(PrayerBookState.FONT_KEY,0));
                a.onBackPressed();
                assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);assertFalse(a.prayerBook.reading());
                assertEquals(p.id,a.prayerBook.selected);assertNotNull(root.findViewWithTag("prayer_section_"+part.id));
                assertEquals(p.category,a.prayerBook.category);
                a.onBackPressed();assertFalse(a.prayerBook.entryOpen());assertNotNull(root.findViewWithTag("prayer_item_"+p.id));
                // Single indivisible prayers still open directly, with no redundant contents screen.
                a.prayerBook.showGroups();a.render();a.openPrayerCategory("daily");a.openPrayer("daily-creed");
                assertTrue(a.prayerBook.reading());assertEquals("whole",a.prayerBook.section);
                assertNotNull(root.findViewWithTag("prayer_share"));assertNull(root.findViewWithTag("prayerbook_sections"));
                a.onBackPressed();assertFalse(a.prayerBook.entryOpen());
                a.onBackPressed();assertTrue(a.prayerBook.groups());assertNotNull(root.findViewWithTag("prayer_category_"+p.category));
                EditText search=root.findViewWithTag("prayer_search");
                search.setText(clean.title);
                assertNotNull(root.findViewWithTag("prayer_item_"+p.id));
                assertNull(root.findViewWithTag("prayer_category_"+p.category));
                a.onBackPressed();assertTrue(a.prayerBook.groups());
                a.onBackPressed();assertEquals(MainActivity.Screen.DAY,a.screen);
            }finally{
                a.prayerBook.changeLanguage(a.prefs,oldLang);a.prayerBook.changeFont(a.prefs,oldFont);
                if(!hadLang)a.prefs.edit().remove(PrayerBookState.LANGUAGE_KEY).apply();
                if(!hadFont)a.prefs.edit().remove(PrayerBookState.FONT_KEY).apply();
                a.prayerBook.showGroups();a.navigate(MainActivity.Screen.DAY);
            }
        });
    }
    @Test public void prayerLanguageAndFontSurviveRecreationWithoutChangingAppLanguage(){
        final String[] oldLang={null},appLang={null};final int[] oldFont={18};
        final boolean[] hadLang={false},hadFont={false};
        try{
            rule.getScenario().onActivity(a->{
                hadLang[0]=a.prefs.contains(PrayerBookState.LANGUAGE_KEY);
                hadFont[0]=a.prefs.contains(PrayerBookState.FONT_KEY);
                oldLang[0]=a.prayerBook.language;oldFont[0]=a.prayerBook.font;
                appLang[0]=ChurchDate.language.getLanguage();
                a.navigate(MainActivity.Screen.PRAYERBOOK);
                a.setPrayerLanguage("cu");a.prayerBook.changeFont(a.prefs,28);
            });
            rule.getScenario().recreate();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            rule.getScenario().onActivity(a->{
                assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);
                assertEquals("cu",a.prayerBook.language);assertEquals(28,a.prayerBook.font);
                assertEquals(appLang[0],ChurchDate.language.getLanguage());
            });
        }finally{
            rule.getScenario().onActivity(a->{
                android.content.SharedPreferences.Editor edit=a.prefs.edit();
                if(hadLang[0])edit.putString(PrayerBookState.LANGUAGE_KEY,oldLang[0]);else edit.remove(PrayerBookState.LANGUAGE_KEY);
                if(hadFont[0])edit.putInt(PrayerBookState.FONT_KEY,oldFont[0]);else edit.remove(PrayerBookState.FONT_KEY);
                edit.commit();a.navigate(MainActivity.Screen.DAY);
            });
        }
    }

    @Test public void firstEntryFollowsInterfaceLanguageThenChoiceRemainsIndependent(){
        android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(context);
        String oldLanguage=prefs.getString("language",null),oldPrayer=prefs.getString(PrayerBookState.LANGUAGE_KEY,null);
        try{
            rule.getScenario().onActivity(a->a.navigate(MainActivity.Screen.DAY));
            prefs.edit().remove(PrayerBookState.LANGUAGE_KEY).putString("language","uk").commit();
            rule.getScenario().recreate();
            rule.getScenario().onActivity(a->{
                assertEquals("uk",ChurchDate.language.getLanguage());
                assertFalse(prefs.contains(PrayerBookState.LANGUAGE_KEY));
            });
            prefs.edit().putString("language","en").commit();rule.getScenario().recreate();
            rule.getScenario().onActivity(a->{
                assertEquals("en",ChurchDate.language.getLanguage());
                assertFalse(prefs.contains(PrayerBookState.LANGUAGE_KEY));
                a.navigate(MainActivity.Screen.PRAYERBOOK);
                assertEquals("en",prefs.getString(PrayerBookState.LANGUAGE_KEY,""));
                TextView cs=a.getWindow().getDecorView().findViewWithTag("prayer_language_cu");
                if(cs!=null){assertEquals("CS",cs.getText().toString());assertEquals("Church Slavonic",cs.getContentDescription());}
                a.setPrayerLanguage("cu");
                assertEquals("en",ChurchDate.language.getLanguage());
            });
            prefs.edit().putString("language","uk").commit();rule.getScenario().recreate();
            rule.getScenario().onActivity(a->{
                assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);
                assertEquals("cu",a.prayerBook.language);
                assertEquals("uk",ChurchDate.language.getLanguage());
            });
        }finally{
            android.content.SharedPreferences.Editor restore=prefs.edit();
            if(oldLanguage==null)restore.remove("language");else restore.putString("language",oldLanguage);
            if(oldPrayer==null)restore.remove(PrayerBookState.LANGUAGE_KEY);else restore.putString(PrayerBookState.LANGUAGE_KEY,oldPrayer);
            rule.getScenario().onActivity(a->a.navigate(MainActivity.Screen.DAY));
            restore.commit();rule.getScenario().recreate();
        }
    }

    @Test public void churchSlavonicLetteringSwitchesCatalogueAndReaderWithoutTranslation(){
        android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(context);
        String oldPrayer=prefs.getString(PrayerBookState.LANGUAGE_KEY,null);
        boolean hadScript=prefs.contains(PrayerBookState.LETTERING_KEY),oldScript=prefs.getBoolean(PrayerBookState.LETTERING_KEY,false);
        final String[] selectedId={""};
        try{
            rule.getScenario().onActivity(a->{
                a.navigate(MainActivity.Screen.PRAYERBOOK);a.prayerBook.showGroups();a.render();
                a.setPrayerLanguage("cu");a.setPrayerLettering(false);
                PrayerBookCorpus original;PrayerBookTranslit trans;PrayerBookPresentation presentation;PrayerBookSections sections;
                try{original=PrayerBookCorpus.load(a);trans=PrayerBookTranslit.load(a,original);presentation=PrayerBookPresentation.load(a,original,trans);
                    sections=PrayerBookSections.load(a,original,trans,presentation);}
                catch(Exception e){throw new AssertionError("Missing aligned offline lettering",e);}
                PrayerBookCorpus.Prayer p=original.prayers.get(0);selectedId[0]=p.id;
                a.openPrayerCategory(p.category);
                View root=a.getWindow().getDecorView();
                assertNotNull(root.findViewWithTag("prayer_lettering_original"));
                TextView originalChoice=root.findViewWithTag("prayer_lettering_original");
                assertTrue(originalChoice.isSelected());
                PrayerBookPresentation.Reading cleanCu=presentation.reading(p.id,"cu");
                PrayerBookPresentation.Reading cleanLetters=presentation.reading(p.id,PrayerBookPresentation.LETTERING);
                PrayerBookPresentation.Reading cleanUk=presentation.reading(p.id,"uk");
                assertEquals(cleanCu.title,catalogueTitle(root,p.id).getText().toString());
                View ukChoice=root.findViewWithTag("prayer_lettering_uk");
                assertTrue(ukChoice.performClick());
                assertEquals("cu",a.prayerBook.language);assertTrue(a.prayerBook.ukrainianLettering);
                assertEquals(p.category,a.prayerBook.category);
                assertEquals(cleanLetters.title,catalogueTitle(root,p.id).getText().toString());
                assertEquals("uk",catalogueTitle(root,p.id).getTextLocale().getLanguage());
                EditText query=root.findViewWithTag("prayer_search");query.setText(cleanLetters.title);
                assertNotNull(root.findViewWithTag("prayer_item_"+p.id));
                a.openPrayer(p.id);
                assertNotNull(root.findViewWithTag("prayerbook_sections"));
                assertTrue(root.findViewWithTag("prayer_section_psalm-50").performClick());
                PrayerBookSections.Section letterSection=sections.section(p.id,PrayerBookPresentation.LETTERING,"psalm-50");
                PrayerBookSections.Section cuSection=sections.section(p.id,"cu","psalm-50");
                PrayerBookSections.Section ukSection=sections.section(p.id,"uk","psalm-50");
                assertReader(root,letterSection.title,letterSection.blocks,"uk");
                assertNull(root.findViewWithTag("prayer_lettering_source"));
                assertNull(root.findViewWithTag("prayer_lettering_notice"));
                a.setPrayerLettering(false);
                assertReader(root,cuSection.title,cuSection.blocks,"cu");
                assertNull(root.findViewWithTag("prayer_lettering_source"));
                a.setPrayerLettering(true);a.setPrayerLanguage("uk");
                assertReader(root,ukSection.title,ukSection.blocks,"uk");
                assertNull(root.findViewWithTag("prayer_lettering_original"));
                a.setPrayerLanguage("cu");
                assertReader(root,letterSection.title,letterSection.blocks,"uk");
                assertTrue(prefs.getBoolean(PrayerBookState.LETTERING_KEY,false));
            });
            rule.getScenario().recreate();
            rule.getScenario().onActivity(a->{
                assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);assertEquals("cu",a.prayerBook.language);
                assertTrue(a.prayerBook.ukrainianLettering);assertEquals(selectedId[0],a.prayerBook.selected);
                try{
                    PrayerBookCorpus original=PrayerBookCorpus.load(a);
                    PrayerBookTranslit trans=PrayerBookTranslit.load(a,original);
                    PrayerBookPresentation presentation=PrayerBookPresentation.load(a,original,trans);
                    PrayerBookSections.Section section=PrayerBookSections.load(a,original,trans,presentation)
                        .section(selectedId[0],PrayerBookPresentation.LETTERING,"psalm-50");
                    assertEquals("psalm-50",a.prayerBook.section);
                    assertReader(a.getWindow().getDecorView(),section.title,section.blocks,"uk");
                }catch(Exception e){throw new AssertionError(e);}
            });
        }finally{
            rule.getScenario().onActivity(a->{a.prayerBook.showGroups();a.navigate(MainActivity.Screen.DAY);});
            android.content.SharedPreferences.Editor restore=prefs.edit();
            if(oldPrayer==null)restore.remove(PrayerBookState.LANGUAGE_KEY);else restore.putString(PrayerBookState.LANGUAGE_KEY,oldPrayer);
            if(hadScript)restore.putBoolean(PrayerBookState.LETTERING_KEY,oldScript);else restore.remove(PrayerBookState.LETTERING_KEY);
            restore.commit();rule.getScenario().recreate();
        }
    }
    private static TextView catalogueTitle(View root,String id){
        LinearLayout row=root.findViewWithTag("prayer_item_"+id);
        assertNotNull(row);
        return (TextView)((LinearLayout)row.getChildAt(0)).getChildAt(0);
    }
    private static void assertReader(View root,String title,java.util.List<PrayerBookCorpus.Block> expected,String locale){
        assertNull(root.findViewWithTag("prayer_source"));
        assertNull(root.findViewWithTag("prayer_lettering_notice"));
        assertNull(root.findViewWithTag("prayer_lettering_source"));
        View share=root.findViewWithTag("prayer_share");
        assertTrue(share instanceof android.widget.ImageButton);assertTrue(share.isClickable()&&share.isFocusable());
        View reader=root.findViewWithTag("prayerbook_reader");assertNotNull(reader);assertNull(reader.findViewWithTag("prayer_share"));
        TextView heading=root.findViewWithTag("prayer_title");
        assertNotNull(heading);assertEquals(title,heading.getText().toString());assertEquals(locale,heading.getTextLocale().getLanguage());
        LinearLayout body=root.findViewWithTag("prayer_text");assertNotNull(body);assertEquals(expected.size(),body.getChildCount());
        for(int i=0;i<expected.size();i++){
            TextView block=(TextView)body.getChildAt(i);
            assertEquals(expected.get(i).text,block.getText().toString());assertEquals(locale,block.getTextLocale().getLanguage());
        }
    }
}
