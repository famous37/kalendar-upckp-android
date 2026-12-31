package com.shlemko.upckpcalendar;

import org.junit.Test;
import org.json.JSONObject;
import static org.junit.Assert.*;

/** Test-only synthetic labels exercise schema/state; not shipped prayer content. */
public class PrayerBookCorpusTest {
    private static JSONObject variant(String title,String body,boolean share)throws Exception{
        return new JSONObject().put("title",title)
            .put("blocks",new org.json.JSONArray().put(new JSONObject().put("type","heading").put("text","TEST heading"))
                .put(new JSONObject().put("type","text").put("text",body)))
            .put("source",new JSONObject().put("title","TEST source").put("edition","TEST edition")
                .put("locator","TEST locator").put("url","https://example.test/source").put("rights","TEST rights")
                .put("method","TEST method").put("shareable",share));
    }
    private static JSONObject sample()throws Exception{
        org.json.JSONArray categories=new org.json.JSONArray()
            .put(new JSONObject().put("id","daily").put("uk","Щоденні").put("en","Daily"))
            .put(new JSONObject().put("id","needs").put("uk","Потреби").put("en","Needs"));
        org.json.JSONArray items=new org.json.JSONArray()
            .put(new JSONObject().put("id","sample-one").put("category","daily").put("languages",
                new JSONObject().put("uk",variant("Молитва TEST","Ма́ти\nдру́га, п’ять",true))
                    .put("cu",variant("Моли́тва TEST іншою","С҃ты́й бж҃е",false))))
            .put(new JSONObject().put("id","sample-two").put("category","needs").put("languages",
                new JSONObject().put("en",variant("TEST second","Search example",false))));
        return new JSONObject().put("version",1).put("categories",categories).put("prayers",items);
    }
    @Test public void sourceTextAndLanguageAvailabilityRemainExact()throws Exception{
        PrayerBookCorpus book=PrayerBookCorpus.parse(sample().toString());
        assertEquals(2,book.categories.size());assertEquals(2,book.prayers.size());
        PrayerBookCorpus.Prayer first=book.prayer("sample-one");
        assertNull(first.in("en"));assertEquals("uk",first.availableLanguage());
        assertEquals("С҃ты́й бж҃е",first.in("cu").blocks.get(1).text);
        assertEquals("Ма́ти\nдру́га, п’ять",first.in("uk").blocks.get(1).text);
        assertEquals("TEST locator",first.in("uk").source.locator);
        PrayerBookCorpus.Variant ua=first.in("uk"),cu=first.in("cu");
        assertEquals("Молитва TEST\n\nTEST heading\n\nМа́ти\nдру́га, п’ять",
            new PrayerBookPresentation.Reading(ua.title,ua.blocks).shareText(ua.source,"uk",false));
        assertNull(new PrayerBookPresentation.Reading(cu.title,cu.blocks).shareText(cu.source,"cu",false));
        assertTrue(cu.source.citation().contains("TEST source"));
    }
    @Test public void searchNormalizesMarksOnlyInItsIndexAndRespectsCategory()throws Exception{
        PrayerBookCorpus book=PrayerBookCorpus.parse(sample().toString());
        assertEquals("sample-one",book.search("cu","","молитва стый").get(0).id);
        assertEquals("sample-one",book.search("uk","daily","мати друга").get(0).id);
        assertTrue(book.search("uk","needs","мати").isEmpty());
        // Missing English variant may be discovered by its explicit alternative title,
        // but alternative prayer text never masquerades as English.
        assertEquals(1,book.search("en","","Молитва TEST").size());
        assertTrue(book.search("en","","мати друга").isEmpty());
        assertEquals(1,book.search("en","","Search example").size());
        assertEquals("sample-one",book.search("uk","","іншою").get(0).id);
        assertEquals("sample-one",book.search("uk","daily","мати, п'ять").get(0).id);
        assertEquals("sample-one",book.search("uk","daily","пять").get(0).id);
        assertEquals("cu",book.prayer("sample-one").displayLanguage("en","cu"));
        assertEquals("uk",book.prayer("sample-one").displayLanguage("en","uk"));
    }
    @Test public void malformedSourceOrDuplicateIdentityIsRejected()throws Exception{
        JSONObject source=sample();
        source.getJSONArray("prayers").getJSONObject(0).getJSONObject("languages").getJSONObject("uk")
            .getJSONObject("source").remove("locator");
        try{PrayerBookCorpus.parse(source.toString());fail("Missing source locator");}catch(org.json.JSONException expected){}
        JSONObject duplicate=sample();duplicate.getJSONArray("prayers").put(duplicate.getJSONArray("prayers").getJSONObject(0));
        try{PrayerBookCorpus.parse(duplicate.toString());fail("Duplicate identity");}catch(org.json.JSONException expected){}
    }
    @Test public void persistedSizeAndLanguageOptionsAreBounded(){
        assertTrue(PrayerBookCorpus.language("uk"));assertTrue(PrayerBookCorpus.language("cu"));assertTrue(PrayerBookCorpus.language("en"));
        assertFalse(PrayerBookCorpus.language("ru"));
        assertEquals(18,PrayerBookState.validFont(0));assertEquals(32,PrayerBookState.validFont(32));
        assertEquals(18,PrayerBookState.validFont(100));
    }

    @Test public void firstMeaningfulEntryUsesCurrentAppLanguageThenRemainsIndependent(){
        final java.util.Map<String,Object> values=new java.util.HashMap<>();
        android.content.SharedPreferences.Editor editor=(android.content.SharedPreferences.Editor)
            java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{android.content.SharedPreferences.Editor.class},(proxy,method,args)->{
                switch(method.getName()){
                    case "putString": case "putInt": case "putBoolean": values.put((String)args[0],args[1]);return proxy;
                    case "apply": return null;
                    default:throw new UnsupportedOperationException(method.getName());
                }
            });
        android.content.SharedPreferences prefs=(android.content.SharedPreferences)
            java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{android.content.SharedPreferences.class},(proxy,method,args)->{
                switch(method.getName()){
                    case "getString": case "getInt": case "getBoolean": return values.getOrDefault(args[0],args[1]);
                    case "edit": return editor;
                    default:throw new UnsupportedOperationException(method.getName());
                }
            });
        java.util.Locale uk=java.util.Locale.forLanguageTag("uk-UA"),en=java.util.Locale.ENGLISH;
        PrayerBookState initial=new PrayerBookState(prefs,uk);
        assertEquals("uk",initial.language);assertFalse(values.containsKey(PrayerBookState.LANGUAGE_KEY));
        PrayerBookState changedAppBeforeEntry=new PrayerBookState(prefs,en);
        assertEquals("en",changedAppBeforeEntry.language);assertFalse(values.containsKey(PrayerBookState.LANGUAGE_KEY));
        changedAppBeforeEntry.begin(prefs,en);
        assertEquals("en",values.get(PrayerBookState.LANGUAGE_KEY));
        changedAppBeforeEntry.changeLanguage(prefs,"cu");
        PrayerBookState afterRecreate=new PrayerBookState(prefs,uk);
        afterRecreate.begin(prefs,uk);
        assertEquals("cu",afterRecreate.language);assertEquals("cu",values.get(PrayerBookState.LANGUAGE_KEY));
        assertFalse(afterRecreate.ukrainianLettering);
        afterRecreate.changeLettering(prefs,true);afterRecreate.changeLanguage(prefs,"en");
        PrayerBookState scriptIndependent=new PrayerBookState(prefs,uk);
        assertTrue(scriptIndependent.ukrainianLettering);assertEquals("en",scriptIndependent.language);
        assertEquals(true,values.get(PrayerBookState.LETTERING_KEY));
        // An old malformed preference is not rewritten until actual entry.
        values.put(PrayerBookState.LANGUAGE_KEY,17);
        PrayerBookState malformed=new PrayerBookState(prefs,en);
        assertEquals(17,values.get(PrayerBookState.LANGUAGE_KEY));
        malformed.begin(prefs,en);
        assertEquals("en",values.get(PrayerBookState.LANGUAGE_KEY));
    }
}
