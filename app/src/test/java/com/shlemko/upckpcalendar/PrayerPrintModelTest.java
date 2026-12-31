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
            // Every source section is retained, but identical printed titles
            // are represented by their parent's single navigation row.
            List<PrayerPrintPdf.TocRow> rows=PrayerPrintPdf.navigationRows(print);
            Map<String,PrayerPrintPdf.TocRow> byId=new LinkedHashMap<>();
            for(PrayerPrintPdf.TocRow row:rows){
                assertNull(byId.put(row.id,row));
                if(row.parent==null)assertEquals(0,row.depth);
                else{assertTrue(byId.containsKey(row.parent));assertEquals(byId.get(row.parent).depth+1,row.depth);}
            }
            int expectedBookmarks="uk".equals(mode)?335:"en".equals(mode)?329:336;
            assertEquals(expectedBookmarks-1,rows.size()); // separate Contents root
            assertFalse(byId.containsKey(PdfBookNavigation.PUBLICATION));
            for(PrayerPrintPdf.Group group:print.groups){
                String categoryId="category-"+group.id;
                assertEquals(group.title,byId.get(categoryId).title);
                for(PrayerPrintPdf.Entry entry:group.entries){
                    String entryId="prayer-"+entry.id;
                    boolean merged=entry==group.entries.get(0)&&entry.title.trim().equalsIgnoreCase(group.title.trim());
                    if(merged)assertFalse(byId.containsKey(entryId));
                    else assertEquals(categoryId,byId.get(entryId).parent);
                    for(PrayerPrintPdf.Section part:entry.sections){
                        String sectionId="section-"+entry.id+"-"+part.id;
                        boolean duplicate=entry.sections.size()==1&&part.title.trim().equalsIgnoreCase(entry.title.trim());
                        if(duplicate)assertFalse(byId.containsKey(sectionId));
                        else assertEquals(merged?categoryId:entryId,byId.get(sectionId).parent);
                    }
                }
            }
            int expectedCredits="en".equals(mode)?6:5;
            if("cu-uk".equals(mode))expectedCredits++;
            for(String license:licenses){
                if(license.contains("CC BY-SA 4.0")){
                    expectedCredits+=2;
                    assertEquals(1,Collections.frequency(print.credits,PrayerPrintPdf.WIKI_ATTRIBUTION));
                    assertEquals(1,Collections.frequency(print.credits,PrayerPrintPdf.CC_LICENSE));
                    String attachment=PrayerPrintPdf.attributionText(print);
                    assertTrue(attachment.contains(PrayerPrintPdf.WIKI_ATTRIBUTION+"\nhttps://ru.wikisource.org/w/index.php?oldid=5667455"));
                    assertTrue(attachment.contains(PrayerPrintPdf.CC_LICENSE+"\nhttps://creativecommons.org/licenses/by-sa/4.0/"));
                }else{
                    expectedCredits++;
                    assertEquals("License must be retained in full once",1,Collections.frequency(print.credits,license));
                    String attachment=PrayerPrintPdf.attributionText(print);
                    assertTrue("Exact original legal notice retained, including line breaks",attachment.contains(license));
                    assertEquals("Single complete legal notice",attachment.indexOf(license),attachment.lastIndexOf(license));
                }
            }
            assertEquals("One concise row per historical edition family, plus required licences",expectedCredits,print.credits.size());
            PdfBookNavigation navigation=new PdfBookNavigation(1);
            navigation.attach(PrayerPrintPdf.ATTRIBUTION_FILE,PrayerPrintPdf.attributionText(print));
            assertEquals("Licenses-and-attribution.txt",navigation.attachment.name);
            assertEquals(PrayerPrintPdf.attributionText(print),navigation.attachment.text);
            for(String credit:print.credits)assertTrue(navigation.attachment.text.contains(credit));
            try{navigation.attach("duplicate.txt","x");fail("Duplicate attachment accepted");}
            catch(IllegalArgumentException expected){}
            try{new PdfBookNavigation(1).attach("../unsafe.txt","x");fail("Unsafe attachment filename accepted");}
            catch(IllegalArgumentException expected){}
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
