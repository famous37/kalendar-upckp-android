package com.shlemko.upckpcalendar;
import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
public class WidgetGospelQuoteTest {
    @Test public void firstActualGospelUsesCanonicalAppointmentOrderAndLanguageIdentity()throws Exception{
        assertEquals("Jn1:1-17",WidgetGospelQuote.firstKey(Arrays.asList(
            "Epistle: Acts 1:1–8","Liturgy · Gospel: Jn 1:1–17","Matins · Mk 16:1–8")));
        assertEquals("Liturgy · Gospel: Jn 1:1–17",WidgetGospelQuote.firstRow(Arrays.asList(
            "Liturgy · Gospel: Jn 1:1–17","Reference only · Gospel: Mk 16:1–8")));
        assertEquals("",WidgetGospelQuote.firstKey(Arrays.asList("See readings and rubrics for this day")));
        JSONObject pack=new JSONObject().put("Jn1:1-17",new JSONArray().put("John").put(
            new JSONArray().put(new JSONArray().put("1:1").put("Exact first verse.")).put(
                new JSONArray().put("1:2").put("Second verse."))));
        WidgetGospelQuote.Quote q=WidgetGospelQuote.fromPack("Jn1:1-17",true,pack);
        assertEquals("Jn 1:1",q.reference);assertEquals("Exact first verse.",q.text);
        pack=new JSONObject().put("Ін1:1-17",new JSONArray().put("Іоан").put(
            new JSONArray().put(new JSONArray().put("1:1").put("Точний перший вірш."))));
        q=WidgetGospelQuote.fromPack("Jn1:1-17",false,pack);
        assertEquals("Ін. 1:1",q.reference);assertEquals("Точний перший вірш.",q.text);
        assertNull(WidgetGospelQuote.fromPack("Mt1:1-17",true,pack));
    }
    @Test public void contextOnlyGapCannotSelectOutsideTheExplicitFirstVerse()throws Exception{
        JSONArray chapter=new JSONArray().put(new JSONArray().put(25).put("Outside the appointed range."))
            .put(new JSONArray().put(26).put("Exact requested verse."))
            .put(new JSONArray().put(27).put("Following verse."));
        JSONArray context=new JSONArray().put(59).put("Luke").put(new JSONArray().put(17))
            .put(new JSONArray().put("17:36")).put(false).put(new JSONArray().put(chapter));
        JSONObject pack=new JSONObject().put("$chapters",new JSONObject().put("Lk17:26-37",context));
        WidgetGospelQuote.Quote q=WidgetGospelQuote.fromPack("Lk17:26-37",true,pack);
        assertEquals("Lk 17:26",q.reference);assertEquals("Exact requested verse.",q.text);
        chapter.remove(1);
        assertNull(WidgetGospelQuote.fromPack("Lk17:26-37",true,pack));
        JSONObject malformed=new JSONObject().put("Lk17:26-37",new JSONArray().put("Luke").put(
            new JSONArray().put(new JSONArray().put("17:27").put("Wrong first verse."))));
        assertNull(WidgetGospelQuote.fromPack("Lk17:26-37",true,malformed));
    }
    @Test public void incompleteOpeningPrefersOneWholeBilingualVerseWithinTheRange()throws Exception{
        JSONObject uk=new JSONObject().put("Мф5:1-3",new JSONArray().put("Матфей").put(new JSONArray()
            .put(new JSONArray().put("5:1").put("Починаючи,"))
            .put(new JSONArray().put("5:2").put("Повний вірш."))
            .put(new JSONArray().put("5:3").put("Наступний вірш."))));
        JSONObject en=new JSONObject().put("Mt5:1-3",new JSONArray().put("Matthew").put(new JSONArray()
            .put(new JSONArray().put("5:1").put("Beginning,"))
            .put(new JSONArray().put("5:2").put("Complete verse."))
            .put(new JSONArray().put("5:3").put("Following verse."))));
        WidgetGospelQuote.Quote[] pair=WidgetGospelQuote.fromPacks("Mt5:1-3",uk,en);
        assertEquals("Мф. 5:2",pair[0].reference);assertEquals("Повний вірш.",pair[0].text);
        assertEquals("Mt 5:2",pair[1].reference);assertEquals("Complete verse.",pair[1].text);
    }
}
