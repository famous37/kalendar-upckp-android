package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class HighlightsTest {
    @Test public void officeAndConditionSurviveInShortGospelLists(){
        Highlights.Gospels g=new Highlights.Gospels(true);
        g.heading("Sunday before Theophany");
        g.part(LiturgicalDetails.Sink.LITURGY,"Mk 1:1–8");
        g.heading("Theophany Eve · Vespers");
        g.part(LiturgicalDetails.Sink.VESPERS,"Lk 3:1–18");
        g.heading("Great Blessing of Water");
        g.part(LiturgicalDetails.Sink.OTHER,"Gospel: Mk 1:9–11");
        assertEquals(java.util.Arrays.asList("Sunday before Theophany · Mk 1:1–8",
                "Theophany Eve · Vespers · Lk 3:1–18","Great Blessing of Water · Gospel: Mk 1:9–11"),g.rows());
        Highlights.Gospels uk=new Highlights.Gospels(false);
        uk.heading("Сорок Севастійських мучеників");
        uk.office(LiturgicalDetails.Sink.LITURGY);
        uk.cue("Читання святому","Якщо призначено на літургії Передосвячених Дарів");
        uk.add("Апостол: Євр. 12:1–10");
        uk.add("Євангеліє: Мф. 20:1–16");
        uk.heading("Інша служба");
        uk.part(LiturgicalDetails.Sink.LITURGY,"Євангеліє: Лк. 2:1–20");
        uk.finishServices();
        uk.add("Євангеліє: Ін. 1:1–17");
        assertEquals(java.util.Arrays.asList("Якщо призначено на літургії Передосвячених Дарів · Євангеліє: Мф. 20:1–16",
                "Євангеліє: Лк. 2:1–20"),uk.rows());
    }
    @Test public void annunciationReadingsOnlyAppearInTheirOwnOffice(){
        for(boolean en:new boolean[]{false,true})for(int delta:new int[]{-6,-5,-4,1,2,3}){
            ServicePlan plan=new ServicePlan(en);
            java.util.List<String> rows=delta<0?AnnunciationHolyWeek.ofDelta(delta).readings(en):
                    AnnunciationCycle.brightReadings(delta,en);
            LiturgicalDetails.combinedReadings(plan,rows,en);
            for(int role=0;role<3;role++){
                assertEquals(rows.subList(0,1),plan.select(role,LiturgicalDetails.Sink.MATINS).get(0).rows);
                assertEquals(rows.subList(1,rows.size()),plan.select(role,LiturgicalDetails.Sink.LITURGY).get(0).rows);
                for(int office:new int[]{LiturgicalDetails.Sink.VESPERS,LiturgicalDetails.Sink.HOURS,LiturgicalDetails.Sink.OTHER})
                    assertTrue(plan.select(role,office).isEmpty());
            }
        }
    }
    @Test public void matinsRetainsItsServiceAndCycle(){
        assertTrue(Highlights.ordinaryMatins("Resurrection Matins Gospel (ordinary cycle): 10 · Jn 21:1–14"));
        assertTrue(Highlights.ordinaryMatins("Воскресне Євангеліє утрені (рядовий цикл): 1 · Мф. 28:16–20"));
        assertFalse(Highlights.ordinaryMatins("Resurrection Matins Gospel (ordinary cycle): 2 · 1 Jn 2:1"));
        assertFalse(Highlights.ordinaryMatins("Matins: 1 · 2, 3"));
    }
    @Test public void gospelLabelsDoNotTurnEpistlesIntoGospels(){
        for(String s:new String[]{"Lk 13:18–29","Mt 4:1–11","Matins: Jn 12:17–50","12. Mt 27:62–66",
                "Лк. 13:18–29","Утреня: Ін. 12:17–50","1. Ін. 13:31–18:1"})
            assertTrue(s,Highlights.gospelLine(s));
        for(String s:new String[]{"","1 Jn 2:1","Апостол: 2 Ін. 1:1","1. 3 Jn 1:1","Мк. 4","Jn 2","Epistle: 3 Jn 1:1"})
            assertFalse(s,Highlights.gospelLine(s));
    }
}
