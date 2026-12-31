package com.shlemko.upckpcalendar;

import org.junit.Test;
import org.json.JSONArray;
import org.json.JSONObject;
import static org.junit.Assert.*;

/** Exact source-bound, presentation-only cleanup; synthetic tests, not prayer content. */
public class PrayerBookPresentationTest {
    private static JSONObject block(String type,String text)throws Exception{
        return new JSONObject().put("type",type).put("text",text);
    }
    private static PrayerBookCorpus source()throws Exception{
        JSONObject source=new JSONObject().put("title","TEST historical title").put("edition","TEST 1917")
            .put("locator","TEST pages 8–9").put("url","https://example.test/prayer")
            .put("rights","TEST rights").put("method","TEST transcription process").put("shareable",true)
            .put("license","TEST licence").put("licenseUrl","https://example.test/license")
            .put("editorialSources",new JSONArray().put("https://example.test/comparison"))
            .put("additionalSources",new JSONArray().put("https://example.test/parallel")).put("sourceBlob","test-revision");
        JSONObject variant=new JSONObject().put("title","TEST rule (1917)")
            .put("blocks", new JSONArray().put(block("rubric","Editorial note: keep the rubric"))
                .put(block("heading","TEST genuine heading")).put(block("text","TEST source of all blessings"))
                .put(block("rubric","TEST-only bibliographic process")))
            .put("source",source);
        return PrayerBookCorpus.parse(new JSONObject().put("version",1)
            .put("categories",new JSONArray().put(new JSONObject().put("id","daily").put("uk","Щоденні").put("en","Daily")))
            .put("prayers",new JSONArray().put(new JSONObject().put("id","example").put("category","daily")
                .put("languages",new JSONObject().put("uk",variant)))).toString());
    }
    private static JSONObject change(String source,String text)throws Exception{
        return new JSONObject().put("source",source).put("text",text);
    }
    private static JSONObject overrides(PrayerBookCorpus original)throws Exception{
        return new JSONObject().put("version",1).put("sourceSha256",original.sourceSha256)
            .put("translitSha256","a".repeat(64))
            .put("prayers",new JSONObject().put("example",new JSONObject().put("uk",
                new JSONObject().put("title",change("TEST rule (1917)","TEST short rule"))
                    .put("blocks",new JSONObject().put("0",change("Editorial note: keep the rubric","Keep the rubric"))
                        .put("3",change("TEST-only bibliographic process",""))))));
    }
    @Test public void cleanViewAndShareKeepAllGenuineTextAndCentralSourceNotes()throws Exception{
        PrayerBookCorpus original=source();
        PrayerBookPresentation p=PrayerBookPresentation.parse(overrides(original).toString(),original,null);
        PrayerBookPresentation.Reading read=p.reading("example","uk");
        assertEquals("TEST short rule",read.title);
        assertEquals(3,read.blocks.size());
        assertEquals("Keep the rubric",read.blocks.get(0).text);
        assertEquals("TEST genuine heading",read.blocks.get(1).text);
        assertEquals("TEST source of all blessings",read.blocks.get(2).text);
        assertEquals(java.util.Arrays.asList("TEST rule (1917)","Editorial note: keep the rubric","TEST-only bibliographic process"),
            p.sourceNotes("example","uk"));
        PrayerBookCorpus.Variant v=original.prayer("example").in("uk");
        assertEquals("TEST rule (1917)",v.title);assertEquals(4,v.blocks.size());
        assertEquals("TEST 1917",v.source.edition);assertEquals("TEST pages 8–9",v.source.locator);
        assertEquals("https://example.test/license",v.source.licenseUrl);
        assertEquals("https://example.test/comparison",v.source.editorialSources.get(0));
        assertEquals("https://example.test/parallel",v.source.additionalSources.get(0));
        assertEquals("test-revision",v.source.sourceBlob);
        assertEquals("TEST short rule\n\nKeep the rubric\n\nTEST genuine heading\n\nTEST source of all blessings",
            read.shareText(v.source,"uk",false));
        assertEquals(1,original.search("uk","","short rule",null,p).size());
        assertEquals(0,original.search("uk","","bibliographic process",null,p).size());
        assertEquals(1,original.search("uk","","source of all blessings",null,p).size());
    }
    private static JSONObject entry(JSONObject root)throws Exception{
        return root.getJSONObject("prayers").getJSONObject("example").getJSONObject("uk");
    }
    private static void reject(JSONObject json,PrayerBookCorpus source)throws Exception{
        try{PrayerBookPresentation.parse(json.toString(),source,null);fail("Unsafe display override accepted");}
        catch(org.json.JSONException expected){}
    }
    @Test public void staleHashesUnknownIndicesAndPrayerBlockMutationRejected()throws Exception{
        PrayerBookCorpus original=source();
        reject(overrides(original).put("sourceSha256","b".repeat(64)),original);
        JSONObject wrong=overrides(original);entry(wrong).getJSONObject("blocks").getJSONObject("0").put("source","wrong");
        reject(wrong,original);
        JSONObject prayer=overrides(original);entry(prayer).getJSONObject("blocks")
            .put("2",change("TEST source of all blessings","Changed prayer"));reject(prayer,original);
        JSONObject bad=overrides(original);entry(bad).getJSONObject("blocks").put("99",change("invalid",""));reject(bad,original);
        JSONObject id=overrides(original);id.getJSONObject("prayers").put("missing",new JSONObject());reject(id,original);
        JSONObject empty=overrides(original);entry(empty).getJSONObject("title").put("text","");reject(empty,original);
    }
    @Test public void sharingIsBoundedAndExplicitlyPermitted()throws Exception{
        PrayerBookCorpus original=source();
        PrayerBookCorpus.Source license=original.prayer("example").in("uk").source;
        PrayerBookPresentation.Reading tooLong=new PrayerBookPresentation.Reading("TEST",
            java.util.Arrays.asList(new PrayerBookCorpus.Block("text","x".repeat(50001))));
        assertNull(tooLong.shareText(license,"uk",false));
        PrayerBookPresentation.Reading small=new PrayerBookPresentation.Reading("TEST",
            java.util.Arrays.asList(new PrayerBookCorpus.Block("text","Prayer")));
        assertEquals("TEST\n\nPrayer\n\nTEST licence",small.shareText(license,"cu",false));
        assertEquals("TEST\n\nPrayer",small.shareText(license,"uk",false));
    }
}
