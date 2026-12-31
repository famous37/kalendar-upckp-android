package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.LiturgicalDetails.Sink.*;

public class ReadingsPresentationTest {
    private ChurchDate day(CalendarStyle style,boolean en){
        return new ChurchDate(CalendarMath.gregorianToJdn(2027,3,8),style,
            en?Locale.ENGLISH:new Locale("uk","UA"));
    }
    private List<String> rows(ReadingsPresentation.Group g){
        List<String> out=new ArrayList<>();for(ReadingsPresentation.Row r:g.rows)out.add(r.text);return out;
    }
    @Test public void conditionalMatinsAndLiturgyKeepTheirContext(){
        ReadingsPresentation.Collector c=new ReadingsPresentation.Collector(day(CalendarStyle.JULIAN,true));
        c.heading("Saint");
        c.parishCondition(true);
        c.part(MATINS,"Jn 10:9–16");
        c.office(LITURGY);c.add("Apostle: Heb 13:7–16");c.add("Gospel: Mt 5:14–19");
        ReadingsPresentation.Plan plan=c.complete(TypikonRules.FastDegree.FREE);
        assertEquals(Arrays.asList(MATINS,LITURGY),plan.offices);
        for(ReadingsPresentation.Group g:plan.services){
            assertEquals("Saint",g.title);
            assertTrue(rows(g).contains("According to the local service appointment."));
        }
        assertEquals("Jn 10:9–16",rows(plan.groups(MATINS).get(0)).get(1));
    }
    @Test public void lateConditionDoesNotQualifyEarlierCertainMatins(){
        ReadingsPresentation.Collector c=new ReadingsPresentation.Collector(day(CalendarStyle.JULIAN,false));
        c.heading("Святий");c.part(MATINS,"Ін. 10:9–16");c.parishCondition(false);
        c.office(LITURGY);c.add("Мф. 5:14–19");
        ReadingsPresentation.Plan p=c.complete(TypikonRules.FastDegree.FREE);
        assertEquals(Collections.singletonList("Ін. 10:9–16"),rows(p.groups(MATINS).get(0)));
        assertTrue(rows(p.groups(LITURGY).get(0)).contains("За призначенням служби в парафії."));
    }
    @Test public void finnishOrderAndEmptyHeadingAreNotReinvented(){
        ReadingsPresentation.Collector c=new ReadingsPresentation.Collector(day(CalendarStyle.GREGORIAN,true));
        c.heading("Other readings");c.part(OTHER,"Mk 16:1–8");
        c.heading("Liturgy");c.part(LITURGY,"Jn 1:1–17");
        c.heading("Vespers");c.part(VESPERS,"Jn 20:19–25");
        c.heading("Unused");c.finishServices();c.heading("Fasting");c.add("No fast");
        ReadingsPresentation.Plan p=c.complete(TypikonRules.FastDegree.FREE);
        assertEquals(Arrays.asList(OTHER,LITURGY,VESPERS),p.offices);
        assertEquals(3,p.services.size());assertEquals(1,p.supplement.size());
        assertTrue(ReadingsPresentation.fasting(p.supplement.get(0),true));
        assertTrue(p.source.contains("Finland")&&p.source.contains("2027"));
    }
    @Test public void sourceOnlyAndNoLiturgyStayClear(){
        ReadingsPresentation.Collector c=new ReadingsPresentation.Collector(day(CalendarStyle.REVISED_JULIAN,true));
        c.heading("Order of services");c.add("No Divine Liturgy on this day.");
        c.heading("Reference readings · not a UOC-KP appointment");c.office(HOURS);
        c.cue("","Reference only · Orthodox Church in America · not a UOC-KP appointment");
        c.add("Lk 12:32–40");c.note("Confirm the order with your parish.");
        c.finishServices();
        ReadingsPresentation.Plan p=c.complete(TypikonRules.FastDegree.SPECIAL);
        assertEquals(Collections.singletonList(HOURS),p.offices);
        assertTrue(p.source.contains("not UOC-KP"));
        assertTrue(rows(p.services.get(0)).contains("Reference only · Orthodox Church in America · not a UOC-KP appointment"));
        assertEquals(Collections.singletonList("Confirm the order with your parish."),p.notices);
        assertEquals(Collections.singletonList("No Divine Liturgy on this day."),rows(p.general.get(0)));
    }
    @Test public void decorateOnlyBareLiturgyReferences(){
        assertEquals("Gospel: Mt 1:1–25",ReadingsPresentation.caption("Mt 1:1–25",LITURGY,true));
        assertEquals("Апостол: 1 Кор. 1:18–2:2",ReadingsPresentation.caption("1 Кор. 1:18–2:2",LITURGY,false));
        assertEquals("Євангеліє: Мф. 5:14–19",ReadingsPresentation.caption("Євангеліє: Мф. 5:14–19",LITURGY,false));
        assertEquals("Jn 10:9–16",ReadingsPresentation.caption("Jn 10:9–16",MATINS,true));
        assertEquals("Іс. 6:1–12",ReadingsPresentation.caption("Іс. 6:1–12",VESPERS,false));
    }
}
