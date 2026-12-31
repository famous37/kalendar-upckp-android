package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class PatristicThoughtTest {
    private static PatristicThought.Quote q(String id,String... tags){
        // Synthetic test labels are deliberately never included in the asset.
        return new PatristicThought.Quote(id,"Автор","Author","Твір, § 1","Work, § 1","Текст","Text",Arrays.asList(tags));
    }
    @Test public void chronologyAppearsInCitationAndShareButDoesNotChangeIdentity(){
        PatristicThought.Quote q=new PatristicThought.Quote("a","Автор","Author","Твір, § 1","Work, § 1",
            "Текст","Text",Arrays.asList("prayer"),"II ст.","2nd c.");
        assertEquals("Author",q.author(true));
        assertEquals("Автор (II ст.)\n(Твір, § 1)",q.citation(false));
        assertEquals("Text\n\nAuthor (2nd c.)\n(Work, § 1)",q.shareText(true));
    }
    @Test public void exactFeastTakesPriorityOverOrdinaryReading(){
        List<PatristicThought.Quote> corpus=Arrays.asList(q("a","faith"),q("b","resurrection"),
            q("c","annunciation","theotokos"),q("d","dormition","theotokos"),q("e","cross"),
            q("f","eucharist"),q("g","pentecost"));
        int j=CalendarMath.gregorianToJdn(2027,4,1);
        assertEquals("b",PatristicThought.select(corpus,j,0,0,4,1,"Mt 4:1-2").id);
        assertEquals("c",PatristicThought.select(corpus,j,1,-20,3,25,"Mt 4:1-2").id);
        assertEquals("d",PatristicThought.select(corpus,j,1,120,8,15,"Mt 4:1-2").id);
        assertEquals("e",PatristicThought.select(corpus,j,2,-2,4,1,"Mt 4:1-2").id);
        assertEquals("f",PatristicThought.select(corpus,j,0,-3,4,1,"Mt 4:1-2").id);
        assertEquals("g",PatristicThought.select(corpus,j,0,49,4,1,"Mt 4:1-2").id);
    }
    @Test public void ordinaryDayUsesGospelThemeAndStableIdOrder(){
        List<PatristicThought.Quote> corpus=Arrays.asList(q("b","charity"),q("a","charity"),q("c","faith"));
        int j=CalendarMath.gregorianToJdn(2027,10,1);
        PatristicThought.Quote x=PatristicThought.select(corpus,j,0,170,10,2,"Liturgy: Gospel: Mt 25:31-46");
        assertTrue(x.tags.contains("charity"));
        assertNotEquals(x.id,PatristicThought.selectAvoiding(corpus,j+1,0,171,10,3,"Mt 25:31-46",x,null).id);
        List<PatristicThought.Quote> reordered=Arrays.asList(corpus.get(2),corpus.get(1),corpus.get(0));
        assertEquals(x.id,PatristicThought.select(reordered,j,0,170,10,2,"Mt 25:31-46").id);
        assertEquals("Автор\n(Твір, § 1)",x.citation(false));
        assertEquals("Text\n\nAuthor\n(Work, § 1)",x.shareText(true));
        assertNull(PatristicThought.select(Collections.emptyList(),j,0,170,10,2,""));
    }
    @Test public void oddDateAvoidsBothNeighborQuotesAndAuthorsWhenPossible(){
        PatristicThought.Quote a=q("a","charity"),b=q("b","charity");
        PatristicThought.Quote c=new PatristicThought.Quote("c","Інший Отець","Another Father","Твір, § 1","Work, § 1","Текст","Text",Arrays.asList("charity"));
        PatristicThought.Quote irrelevant=q("d","resurrection");
        List<PatristicThought.Quote> corpus=Arrays.asList(a,b,c,irrelevant);
        int j=CalendarMath.gregorianToJdn(2027,10,3);
        assertEquals("c",PatristicThought.selectAvoiding(corpus,j,0,172,10,3,"Mt 25:31-46",a,b).id);
        assertEquals("b",PatristicThought.selectAvoiding(Arrays.asList(a,b),j,0,172,10,3,"Mt 25:31-46",a,b).id);
        assertEquals("a",PatristicThought.selectAvoiding(Collections.singletonList(a),j,0,172,10,3,"Mt 25:31-46",a,b).id);
    }

    private static java.nio.file.Path file(String path){
        java.nio.file.Path p=java.nio.file.Paths.get(path);
        if(java.nio.file.Files.isRegularFile(p))return p;
        p=java.nio.file.Paths.get("..").resolve(path);
        if(java.nio.file.Files.isRegularFile(p))return p;
        throw new AssertionError("Missing fixture: "+path);
    }
    private static String asset()throws Exception{
        return new String(java.nio.file.Files.readAllBytes(file("app/src/main/assets/daily-thoughts.json")),java.nio.charset.StandardCharsets.UTF_8);
    }
    @Test public void allActualExportsPreserveCitationAndOnlyLicensedPassagesReceiveCredit()throws Exception{
        List<PatristicThought.Quote> corpus=PatristicThought.parse(asset());
        org.json.JSONArray sources=new org.json.JSONObject(new String(java.nio.file.Files.readAllBytes(
            file("audit/daily-thoughts-provenance.json")),java.nio.charset.StandardCharsets.UTF_8)).getJSONArray("quotes");
        assertEquals(441,corpus.size());assertEquals(corpus.size(),sources.length());
        int licensed=0,project=0,perseus=0,ogl=0;
        for(int i=0;i<corpus.size();i++){
            PatristicThought.Quote q=corpus.get(i);
            org.json.JSONObject provenance=sources.getJSONObject(i),src=provenance.getJSONObject("source");
            assertEquals(q.id,provenance.getString("id"));
            boolean cc=src.getString("rights").contains("CC BY-SA 4.0");
            assertEquals(cc,q.shareAttribution!=null);
            if(cc){
                licensed++;
                assertEquals(src.getString("edition"),q.shareAttribution.edition);
                switch(q.shareAttribution.kind){
                    case "project":
                        project++;assertEquals("quotes-own.json",provenance.getString("batch"));
                        assertEquals("https://github.com/famous37/kalendar-upckp-android/blob/dev/calendar-next/audit/daily-thoughts-provenance.json",
                            q.shareAttribution.url);break;
                    case "perseus":
                        perseus++;assertEquals("quotes-apostolic.json",provenance.getString("batch"));
                        assertEquals(src.getString("url"),q.shareAttribution.url);break;
                    case "ogl":
                        ogl++;assertEquals("quotes-athanasius.json",provenance.getString("batch"));
                        assertEquals(src.getString("url"),q.shareAttribution.url);break;
                    default:fail("Unknown source type");
                }
            }
            for(boolean en:new boolean[]{false,true}){
                String display=q.displayText(en),share=q.shareText(en);
                assertEquals(q.text(en)+"\n\n"+q.citation(en),display);
                assertFalse(display.contains("http://"));assertFalse(display.contains("https://"));
                assertFalse(display.contains("CC BY-SA"));
                assertFalse(share.contains("famous37/patrologia-ua"));assertFalse(share.contains("corpus/edition-"));
                if(cc){
                    assertTrue(share.startsWith(display+"\n\n"+(en?"Source: ":"Джерело: ")));
                    assertTrue(share.contains(q.shareAttribution.edition));
                    assertTrue(share.contains(q.shareAttribution.url));
                    assertTrue(share.endsWith("CC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/"));
                    assertTrue(share.contains(en?"Selected excerpt":"Вибір уривка"));
                    if(q.shareAttribution.kind.equals("project"))
                        assertTrue(share.contains((en?"Quotation ID: ":"Ідентифікатор цитати: ")+q.id));
                }else assertEquals(display,share);
            }
        }
        assertEquals(167,licensed);assertEquals(79,project);assertEquals(63,perseus);assertEquals(25,ogl);
    }
    private static void rejected(org.json.JSONObject data){
        try{PatristicThought.parse(data.toString());fail("Malformed attribution corpus must be rejected");}
        catch(org.json.JSONException|IllegalArgumentException expected){}
        catch(Exception unexpected){throw new AssertionError(unexpected);}
    }
    @Test public void missingMalformedAndMismatchedAttributionsCannotSilentlyExport()throws Exception{
        org.json.JSONObject noMap=new org.json.JSONObject(asset());noMap.remove("shareAttributions");rejected(noMap);
        org.json.JSONObject count=new org.json.JSONObject(asset());count.put("shareAttributionCount",166);rejected(count);
        org.json.JSONObject missing=new org.json.JSONObject(asset()),map=missing.getJSONObject("shareAttributions");
        map.remove(map.keys().next());rejected(missing);
        missing.put("shareAttributionCount",166);rejected(missing);
        org.json.JSONObject unknown=new org.json.JSONObject(asset());map=unknown.getJSONObject("shareAttributions");
        String id=map.keys().next();Object value=map.remove(id);map.put("unknown",value);rejected(unknown);
        org.json.JSONObject broken=new org.json.JSONObject(asset());map=broken.getJSONObject("shareAttributions");
        map.getJSONObject(map.keys().next()).put("url","https://famous37/patrologia-ua/private");
        rejected(broken);
    }

}
