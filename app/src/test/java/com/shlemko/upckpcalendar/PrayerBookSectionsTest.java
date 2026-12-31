package com.shlemko.upckpcalendar;

import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONException;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exhaustive source coverage plus rejection of unsafe subpage boundaries. */
public class PrayerBookSectionsTest {
    private static PrayerBookCorpus corpus;
    private static PrayerBookTranslit lettering;
    private static PrayerBookPresentation presentation;
    private static String index;
    private static PrayerBookSections pages;

    @BeforeClass public static void loadActualAssets()throws Exception{
        Path assets=Path.of("src/main/assets");
        if(!Files.isRegularFile(assets.resolve(PrayerBookCorpus.ASSET)))assets=Path.of("app/src/main/assets");
        corpus=PrayerBookCorpus.parse(new String(Files.readAllBytes(assets.resolve(PrayerBookCorpus.ASSET)),StandardCharsets.UTF_8));
        lettering=PrayerBookTranslit.parse(new String(Files.readAllBytes(assets.resolve(PrayerBookTranslit.ASSET)),StandardCharsets.UTF_8),corpus);
        presentation=PrayerBookPresentation.parse(new String(Files.readAllBytes(assets.resolve(PrayerBookPresentation.ASSET)),StandardCharsets.UTF_8),corpus,lettering);
        index=new String(Files.readAllBytes(assets.resolve(PrayerBookSections.ASSET)),StandardCharsets.UTF_8);
        pages=PrayerBookSections.parse(index,corpus,lettering,presentation);
    }

    @Test public void exactCompleteCoverageAllFourRepresentations() {
        int modes=0,sectionCount=0,rawBlocks=0,shown=0;
        for(PrayerBookCorpus.Prayer prayer:corpus.prayers){
            for(String language:new String[]{"uk","en","cu","cu-uk"}){
                String baseLanguage="cu-uk".equals(language)?"cu":language;
                List<PrayerBookCorpus.Block> raw="cu-uk".equals(language)?lettering.entry(prayer.id).blocks:prayer.in(baseLanguage).blocks;
                PrayerBookPresentation.Reading full=presentation.reading(prayer.id,language);
                List<PrayerBookSections.Section> sections=pages.sections(prayer.id,language);
                assertFalse(prayer.id+" "+language,sections.isEmpty());
                int next=0;List<Integer> recoveredIndexes=new ArrayList<>();List<PrayerBookCorpus.Block> recovered=new ArrayList<>();
                for(PrayerBookSections.Section section:sections){
                    assertEquals(next,section.start);assertTrue(section.end>section.start);
                    assertNotNull(pages.section(prayer.id,language,section.id));
                    String witness=section.titleBlock==-1?full.title:full.rawBlock(section.titleBlock).text;
                    assertTrue(witness.contains(section.title));
                    assertFalse(section.blocks.isEmpty());
                    for(int k=0;k<section.blocks.size();k++){
                        int rawIndex=section.reading.rawIndexes.get(k);
                        assertTrue(section.start<=rawIndex&&rawIndex<section.end);
                        recoveredIndexes.add(rawIndex);recovered.add(section.blocks.get(k));
                    }
                    next=section.end;
                    assertNotNull(section.reading.shareText(prayer.in(baseLanguage).source,language,false));
                    sectionCount++;
                }
                assertEquals(raw.size(),next);assertEquals(full.rawIndexes,recoveredIndexes);assertEquals(full.blocks,recovered);
                modes++;rawBlocks+=next;shown+=recovered.size();
            }
            List<PrayerBookSections.Section> cu=pages.sections(prayer.id,"cu"),derived=pages.sections(prayer.id,"cu-uk");
            assertEquals(cu.size(),derived.size());
            for(int i=0;i<cu.size();i++){
                assertEquals(cu.get(i).id,derived.get(i).id);assertEquals(cu.get(i).start,derived.get(i).start);
                assertEquals(cu.get(i).end,derived.get(i).end);
            }
        }
        assertEquals(52,corpus.prayers.size());assertEquals(208,modes);
        assertEquals(1206,sectionCount);assertEquals(4302,rawBlocks);assertEquals(4302,shown);
    }

    @Test public void namedLiturgicalUnitsNotArbitraryParagraphs() {
        for(String l:new String[]{"uk","en","cu","cu-uk"}){
            assertEquals(20,pages.sections("morning-rule",l).size());
            assertEquals(27,pages.sections("evening-rule",l).size());
            assertEquals(28,pages.sections("communion-preparation",l).size());
            assertEquals(5,pages.sections("communion-thanksgiving",l).size());
            assertEquals(2,pages.sections("daily-meals",l).size());
            assertEquals(2,pages.sections("daily-study",l).size());
            assertEquals(1,pages.sections("psalm-90",l).size());
            assertEquals(1,pages.sections("daily-ephrem",l).size());
            for(String id:new String[]{"akathist-theotokos","akathist-jesus"}){
                List<PrayerBookSections.Section> hymns=pages.sections(id,l);
                assertEquals(25,hymns.size());
                for(int n=1;n<=12;n++){
                    assertEquals("kontakion-"+n,hymns.get(2*n-2).id);
                    assertEquals("ikos-"+n,hymns.get(2*n-1).id);
                }
                assertEquals("kontakion-13",hymns.get(24).id);
                // Conclusion includes the original prescribed repeats.
                assertEquals(presentation.reading(id,l).rawIndexes.get(presentation.reading(id,l).blocks.size()-1).intValue()+1,hymns.get(24).end);
                assertTrue(hymns.get(24).blocks.size()>1);
            }
        }
        assertEquals("Молитва перша, святого Макарія Великого",pages.section("morning-rule","uk","prayer-1").title);
        assertEquals("Пісня 4",pages.section("canon-cross","uk","ode-4").title);
        assertEquals("Перед їжею",pages.section("daily-meals","uk","before").title);
        assertNotNull(pages.section("canon-communion","uk","opening"));
        assertNull(pages.section("canon-communion","en","opening")); // historical English source starts with the canon
        assertNotNull(pages.section("canon-precursor","en","stichera"));
        assertNull(pages.section("canon-precursor","uk","stichera"));
        assertNull(pages.section("canon-theotokos","en","psalm-50")); // reference only, not invented text
        assertNotNull(pages.section("canon-theotokos","uk","psalm-50"));
    }
    @Test public void sharingContainsOnlyTheOpenedPrayerSectionAndRequiredLicence(){
        PrayerBookSections.Section first=pages.section("morning-rule","uk","prayer-1");
        PrayerBookSections.Section next=pages.section("morning-rule","uk","prayer-2");
        PrayerBookCorpus.Source source=corpus.prayer("morning-rule").in("uk").source;
        String share=first.reading.shareText(source,"uk",false);
        assertEquals(first.title+"\n\n"+String.join("\n\n",first.blocks.stream().map(b->b.text).toList()),share);
        assertFalse(share.contains(next.blocks.get(next.blocks.size()-1).text));
        assertFalse(share.contains(source.method));
        PrayerBookSections.Section cu=pages.section("morning-rule","cu","prayer-1");
        PrayerBookCorpus.Source cs=corpus.prayer("morning-rule").in("cu").source;
        String shared=cu.reading.shareText(cs,"cu",false);
        assertTrue(shared.endsWith(cs.license));
        assertFalse(shared.contains(cs.method));
    }

    private static JSONArray rows(JSONObject json,String id,String language)throws Exception{
        return json.getJSONObject("prayers").getJSONObject(id).getJSONArray(language);
    }
    private static void reject(JSONObject bad)throws Exception{
        try{PrayerBookSections.parse(bad.toString(),corpus,lettering,presentation);fail("Unsafe section index accepted");}
        catch(JSONException expected){}
    }
    @Test public void staleSourceMissingRangesOverlapFabricatedTitlesAndScriptDivergenceRejected()throws Exception{
        reject(new JSONObject(index).put("sourceSha256","0".repeat(64)));
        reject(new JSONObject(index).put("translitSha256","0".repeat(64)));
        reject(new JSONObject(index).put("presentationSha256","0".repeat(64)));
        JSONObject bad=new JSONObject(index);rows(bad,"morning-rule","uk").getJSONObject(1).put("start",6);reject(bad);
        bad=new JSONObject(index);rows(bad,"morning-rule","uk").getJSONObject(1).put("title","Invented prayer title");reject(bad);
        bad=new JSONObject(index);rows(bad,"morning-rule","uk").getJSONObject(1).put("titleBlock",0);reject(bad);
        bad=new JSONObject(index);rows(bad,"morning-rule","uk").remove(19);reject(bad);
        bad=new JSONObject(index);rows(bad,"morning-rule","cu-uk").getJSONObject(1).put("id","different");reject(bad);
        bad=new JSONObject(index);bad.getJSONObject("prayers").remove("daily-study");reject(bad);
    }
}
