package com.shlemko.upckpcalendar;

import org.junit.Test;
import org.json.JSONArray;
import org.json.JSONObject;
import static org.junit.Assert.*;

/** Synthetic fixture only: aligned blocks, distinct script, source provenance. */
public class PrayerBookTranslitTest {
    private static JSONObject block(String type,String text)throws Exception{
        return new JSONObject().put("type",type).put("text",text);
    }
    private static JSONObject variant(String title,String text)throws Exception{
        return new JSONObject().put("title",title)
            .put("blocks",new JSONArray().put(block("heading","TEST heading")).put(block("text",text)))
            .put("source",new JSONObject().put("title","TEST source").put("edition","TEST edition")
                .put("locator","TEST locator").put("url","https://example.test/source").put("rights","TEST rights")
                .put("method","TEST method").put("license","TEST full license").put("shareable",true));
    }
    private static PrayerBookCorpus source()throws Exception{
        JSONObject root=new JSONObject().put("version",1)
            .put("categories",new JSONArray().put(new JSONObject().put("id","daily").put("uk","Щоденні").put("en","Daily")))
            .put("prayers",new JSONArray().put(new JSONObject().put("id","sample").put("category","daily")
                .put("languages",new JSONObject().put("cu",variant("TEST ЦС","С҃ты́й ѡ́трок test-original"))
                    .put("uk",variant("TEST Українська","Перекладокремий тест")))));
        return PrayerBookCorpus.parse(root.toString());
    }
    private static JSONObject letters(PrayerBookCorpus original)throws Exception{
        return new JSONObject().put("version",1).put("sourceSha256",original.sourceSha256)
            .put("method",new JSONObject().put("uk","TEST метод").put("en","TEST method letters"))
            .put("rights",new JSONObject().put("uk","TEST права").put("en","TEST rights letters"))
            .put("prayers",new JSONArray().put(new JSONObject().put("id","sample").put("title","TEST Українські літери")
                .put("blocks",new JSONArray().put(block("heading","TEST heading")).put(block("text","Святий отрок test-letters")))));
    }
    @Test public void exactOriginalRemainsUntouchedAndBothScriptsSearch()throws Exception{
        PrayerBookCorpus original=source();PrayerBookTranslit trans=PrayerBookTranslit.parse(letters(original).toString(),original);
        assertEquals(1,trans.size());
        PrayerBookCorpus.Variant cu=original.prayer("sample").in("cu");
        assertEquals("TEST ЦС",cu.title);assertEquals("С҃ты́й ѡ́трок test-original",cu.blocks.get(1).text);
        PrayerBookTranslit.Entry e=trans.entry("sample");
        assertEquals("TEST Українські літери",e.title);assertEquals("Святий отрок test-letters",e.blocks.get(1).text);
        assertEquals(1,original.search("cu","","ѡтрок",trans).size());
        assertEquals(1,original.search("cu","","Святий отрок",trans).size());
        assertEquals(1,original.search("cu","","original letters",trans).size());
        assertTrue(original.search("cu","","Перекладокремий",trans).isEmpty());
        assertTrue(original.search("uk","","test letters",trans).isEmpty());
        assertEquals(1,original.search("uk","","Перекладокремий",trans).size());
    }
    @Test public void sourceMismatchMissingDuplicateOrMisalignedBlocksRejected()throws Exception{
        PrayerBookCorpus original=source();
        JSONObject wrong=letters(original).put("sourceSha256","a".repeat(64));
        reject(wrong,original);
        JSONObject missing=letters(original).put("prayers",new JSONArray());reject(missing,original);
        JSONObject duplicate=letters(original);duplicate.getJSONArray("prayers").put(duplicate.getJSONArray("prayers").get(0));reject(duplicate,original);
        JSONObject type=letters(original);type.getJSONArray("prayers").getJSONObject(0).getJSONArray("blocks").getJSONObject(0).put("type","rubric");reject(type,original);
        JSONObject count=letters(original);count.getJSONArray("prayers").getJSONObject(0).put("blocks",new JSONArray().put(block("text","TEST")));reject(count,original);
        JSONObject metadata=letters(original);metadata.getJSONObject("method").remove("uk");reject(metadata,original);
    }
    private static void reject(JSONObject json,PrayerBookCorpus original)throws Exception{
        try{PrayerBookTranslit.parse(json.toString(),original);fail("Malformed transliteration accepted");}
        catch(org.json.JSONException expected){}
    }
    @Test public void sharedTextNeverPretendsToBeTranslationAndPreservesLicense()throws Exception{
        PrayerBookCorpus original=source();PrayerBookTranslit trans=PrayerBookTranslit.parse(letters(original).toString(),original);
        PrayerBookCorpus.Variant cu=original.prayer("sample").in("cu");PrayerBookTranslit.Entry e=trans.entry("sample");
        String text=trans.shareText(e,cu,false,true);
        assertTrue(text.contains("транслітерація, не переклад"));assertTrue(text.contains(e.blocks.get(1).text));
        assertFalse(text.contains(cu.blocks.get(1).text));assertTrue(text.endsWith(cu.source.citation()));
        assertTrue(text.contains("TEST full license"));assertTrue(text.contains("TEST метод"));assertTrue(text.contains("TEST права"));
        String en=trans.shareText(e,cu,true,true);assertTrue(en.contains("transliteration, not translation"));
        assertFalse(trans.shareText(e,cu,false,false).contains(e.blocks.get(1).text));
    }
}
