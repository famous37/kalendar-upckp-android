package com.shlemko.upckpcalendar;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercise the precise print entry model across all verified editions. */
public final class PrayerPrintModelTest {
    private static String raw,overrides,index;
    private static PrayerBookCorpus corpus;
    private static PrayerBookTranslit letters;
    private static PrayerBookPresentation presentation;
    private static PrayerBookSections sections;
    private static String asset(Path dir,String name)throws Exception{
        return new String(Files.readAllBytes(dir.resolve(name)),StandardCharsets.UTF_8);
    }
    @BeforeClass public static void loadActualAssets()throws Exception{
        Path assets=Paths.get("src/main/assets");
        if(!Files.isRegularFile(assets.resolve(PrayerBookCorpus.ASSET)))assets=Paths.get("app/src/main/assets");
        raw=asset(assets,PrayerBookCorpus.ASSET);
        corpus=PrayerBookCorpus.parse(raw);
        letters=PrayerBookTranslit.parse(asset(assets,PrayerBookTranslit.ASSET),corpus);
        overrides=asset(assets,PrayerBookPresentation.ASSET);
        presentation=PrayerBookPresentation.parse(overrides,corpus,letters);
        index=asset(assets,PrayerBookSections.ASSET);
        sections=PrayerBookSections.parse(index,corpus,letters,presentation);
    }
    private static void compareBlocks(List<PrayerPrintPdf.Block> actual,List<PrayerBookCorpus.Block> expected){
        assertEquals(expected.size(),actual.size());
        for(int i=0;i<actual.size();i++){
            assertEquals(expected.get(i).type,actual.get(i).type);
            assertEquals(expected.get(i).text,actual.get(i).text);
        }
    }
    @Test public void completeBookAllFourModesHasExactPrayerSectionAndLicenseData()throws Exception{
        int entries=0,parts=0,blocks=0;
        for(String mode:new String[]{"uk","en","cu","cu-uk"}){
            PrayerPrintPdf.Edition print=PrayerPrintModel.build(corpus,letters,presentation,sections,mode,"","");
            assertEquals(12,print.groups.size());assertEquals(mode,print.language);
            Set<String> seen=new HashSet<>(),licenses=new LinkedHashSet<>();
            for(PrayerPrintPdf.Group group:print.groups){
                assertEquals(corpus.category(group.id).title("en".equals(mode)),group.title);
                for(PrayerPrintPdf.Entry entry:group.entries){
                    PrayerBookCorpus.Prayer prayer=corpus.prayer(entry.id);
                    assertTrue(seen.add(entry.id));assertEquals(group.id,prayer.category);
                    PrayerBookCorpus.Source source=prayer.in("cu-uk".equals(mode)?"cu":mode).source;
                    assertTrue(source.shareable);
                    if(!source.license.isEmpty())licenses.add(source.license);
                    assertEquals(presentation.reading(entry.id,mode).title,entry.title);
                    List<PrayerBookSections.Section> expected=sections.sections(entry.id,mode);
                    assertEquals(expected.size(),entry.sections.size());
                    List<PrayerPrintPdf.Block> combined=new ArrayList<>();
                    for(int i=0;i<expected.size();i++){
                        PrayerPrintPdf.Section section=entry.sections.get(i);
                        assertEquals(expected.get(i).id,section.id);assertEquals(expected.get(i).title,section.title);
                        compareBlocks(section.blocks,expected.get(i).blocks);
                        combined.addAll(section.blocks);parts++;blocks+=section.blocks.size();
                    }
                    compareBlocks(combined,presentation.reading(entry.id,mode).blocks);
                    entries++;
                }
            }
            assertEquals(52,seen.size());
            int expectedCredits="en".equals(mode)?6:5;
            if("cu-uk".equals(mode))expectedCredits++;
            for(String license:licenses){
                if(license.contains("CC BY-SA 4.0")){
                    expectedCredits+=2;
                    assertEquals(1,Collections.frequency(print.credits,PrayerPrintPdf.WIKI_ATTRIBUTION));
                    assertEquals(1,Collections.frequency(print.credits,PrayerPrintPdf.CC_LICENSE));
                }else{
                    expectedCredits++;
                    assertEquals("License must be retained in full once",1,Collections.frequency(print.credits,license));
                    String displayed=PrayerPrintPdf.displayCredit(license);
                    String[] paragraphs=license.split("\n\n",-1),reflowed=displayed.split("\n\n",-1);
                    assertEquals("Legal notice paragraph boundaries",paragraphs.length,reflowed.length);
                    for(int p=0;p<paragraphs.length;p++)
                        assertEquals("Only fixed source line wraps may reflow",paragraphs[p].replace('\n',' '),reflowed[p]);
                }
            }
            assertEquals("One concise row per historical edition family, plus required licences",expectedCredits,print.credits.size());
            assertTrue("No displayed per-prayer URLs",print.credits.stream().noneMatch(c->c.contains("https://")||c.contains("http://")));
            if("cu-uk".equals(mode))assertTrue(print.credits.stream().anyMatch(c->c.contains("транслітерація, не переклад")&&c.contains("CC BY-SA 4.0")));
        }
        assertEquals(208,entries);assertEquals(1206,parts);assertTrue(blocks>4000);
    }
    @Test public void selectedRuleOrSectionNeverIncludesUnrelatedPrayerText()throws Exception{
        for(String mode:new String[]{"uk","en","cu","cu-uk"}){
            PrayerPrintPdf.Edition rule=PrayerPrintModel.build(corpus,letters,presentation,sections,mode,"morning-rule","");
            assertEquals(1,rule.groups.size());assertEquals(1,rule.groups.get(0).entries.size());
            PrayerPrintPdf.Entry entry=rule.groups.get(0).entries.get(0);
            assertEquals("morning-rule",entry.id);
            assertTrue(entry.sections.size()>1);
            PrayerBookSections.Section selected=sections.sections(entry.id,mode).get(1);
            PrayerPrintPdf.Edition part=PrayerPrintModel.build(corpus,letters,presentation,sections,mode,entry.id,selected.id);
            assertEquals(1,part.groups.size());assertEquals(1,part.groups.get(0).entries.size());
            PrayerPrintPdf.Entry only=part.groups.get(0).entries.get(0);
            assertEquals(1,only.sections.size());assertEquals(selected.id,only.sections.get(0).id);
            compareBlocks(only.sections.get(0).blocks,selected.blocks);
        }
        for(String[] invalid:new String[][]{{"xx","",""},{"uk","absent",""},{"uk","morning-rule","absent"},{"uk","","whole"}}){
            try{PrayerPrintModel.build(corpus,letters,presentation,sections,invalid[0],invalid[1],invalid[2]);fail("Unverified scope accepted");}
            catch(PrayerPrintModel.Unavailable expected){}
        }
    }
    @Test public void exportPermissionIsFailClosed()throws Exception{
        JSONObject denied=new JSONObject(raw);
        denied.getJSONArray("prayers").getJSONObject(0).getJSONObject("languages")
            .getJSONObject("uk").getJSONObject("source").put("shareable",false);
        PrayerBookCorpus restricted=PrayerBookCorpus.parse(denied.toString());
        JSONObject changedOverrides=new JSONObject(overrides).put("sourceSha256",restricted.sourceSha256);
        PrayerBookPresentation restrictedPresentation=PrayerBookPresentation.parse(changedOverrides.toString(),restricted,null);
        JSONObject changedSections=new JSONObject(index).put("sourceSha256",restricted.sourceSha256)
            .put("presentationSha256",restrictedPresentation.assetSha256);
        PrayerBookSections restrictedSections=PrayerBookSections.parse(changedSections.toString(),restricted,null,restrictedPresentation);
        try{PrayerPrintModel.build(restricted,null,restrictedPresentation,restrictedSections,"uk","","");
            fail("Non-shareable source exported");}
        catch(PrayerPrintModel.Unavailable expected){}
    }
}
