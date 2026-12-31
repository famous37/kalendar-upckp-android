package com.shlemko.upckpcalendar;

import org.json.JSONObject;
import org.junit.Test;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

/** The native fasting sheet may relocate presentation, never change the
 * actual calendar's fasting degree, Menaion ranks or marriage rubrics.
 * Exercise the same source collector used by printing, without an Android
 * device: initialize its validated canonical JSON cache, then call it
 * normally. The test does not alter the source schema or renderer. */
public final class DayFastingRelocationTest {
    private static List<String> rows(ReadingsPresentation.Group group){
        List<String> lines=new ArrayList<>();
        for(ReadingsPresentation.Row row:group.rows)lines.add(row.text);
        return lines;
    }
    private static ReadingsPresentation.Group requireGroup(List<ReadingsPresentation.Group> groups,String title,String at){
        List<ReadingsPresentation.Group> matching=new ArrayList<>();
        for(ReadingsPresentation.Group group:groups)if(group.title.equals(title))matching.add(group);
        assertEquals(at+" "+title,1,matching.size());
        return matching.get(0);
    }
    private static String tr(boolean en,String uk,String english){return en?english:uk;}
    @Test public void singleDayLinkRetainsPeriodDegreeAndCountdownWithBothDietSettings(){
        int count=0;
        for(CalendarStyle style:CalendarStyle.values()){
            int from=CalendarMath.gregorianToJdn(2027,1,1),until=CalendarMath.gregorianToJdn(2028,1,1);
            for(int j=from;j<until;j++)for(boolean en:new boolean[]{false,true}){
                ChurchDate day=new ChurchDate(j,style,en?Locale.ENGLISH:Locale.forLanguageTag("uk-UA"));
                String period=YearOverview.fasting(day,en,true),degree=FastingGuidance.dailyLabel(day,en);
                String countdown=FastingPeriod.countdown(day);
                for(boolean hide:new boolean[]{false,true}){
                    String title=FastingPeriod.display(period,hide);
                    assertFalse(title.isEmpty());
                    assertEquals(title,FastingGuidanceUi.title(day,hide));
                    // Hide diet suppresses only a second food-degree line;
                    // the period/countdown remains and the single action stays.
                    List<String> expected=new ArrayList<>();
                    if(!hide&&!degree.isEmpty()&&!degree.equals(title))expected.add(degree);
                    if(!countdown.isEmpty())expected.add(countdown);
                    assertEquals(String.join("\n",expected),FastingGuidanceUi.detail(day,hide));
                    count++;
                }
            }
        }
        assertEquals(4380,count);
    }
    @Test public void realCollectorKeepsEveryFastingRankAndMarriageRubricAfterRelocation()throws Exception{
        Path source=Paths.get("src/main/assets/lectionary_cycle.json");
        if(!Files.isRegularFile(source))source=Paths.get("app/src/main/assets/lectionary_cycle.json");
        JSONObject data=new JSONObject(new String(Files.readAllBytes(source),StandardCharsets.UTF_8));
        LiturgicalDetails.validateCycle(data);
        Field cache=LiturgicalDetails.class.getDeclaredField("cycle");cache.setAccessible(true);
        Object previous=cache.get(null);
        cache.set(null,data);
        int checked=0,confined=0,permitted=0,qualified=0,ranked=0,special=0;
        Set<TypikonRules.FastDegree> degrees=EnumSet.noneOf(TypikonRules.FastDegree.class);
        try{
            for(CalendarStyle style:CalendarStyle.values())for(int year=2027;year<=2040;year++){
                int from=CalendarMath.gregorianToJdn(year,1,1),until=CalendarMath.gregorianToJdn(year+1,1,1);
                for(int j=from;j<until;j++)for(boolean en:new boolean[]{false,true}){
                    ChurchDate day=new ChurchDate(j,style,en?Locale.ENGLISH:Locale.forLanguageTag("uk-UA"));
                    String at=style+" "+Arrays.toString(day.civil)+" "+(en?"en":"uk");
                    ReadingsPresentation.Plan plan=ReadingsPresentation.collect(null,day);
                    List<ReadingsPresentation.Group> original=new ArrayList<>(plan.supplement);
                    List<ReadingsPresentation.Group> services=new ArrayList<>(plan.services);
                    List<ReadingsPresentation.Group> general=new ArrayList<>(plan.general);
                    List<String> notices=new ArrayList<>(plan.notices);
                    List<List<String>> originalRows=new ArrayList<>();
                    for(ReadingsPresentation.Group group:original)originalRows.add(rows(group));
                    List<ReadingsPresentation.Group> moved=FastingGuidanceUi.groups(plan,en);
                    List<ReadingsPresentation.Group> expected=new ArrayList<>();
                    String psalter=tr(en,"Псалтир · рядовий устав","Psalter · ordinary rule");
                    for(ReadingsPresentation.Group group:original)if(!group.title.equals(psalter))expected.add(group);
                    // Exact original objects, order and rows; no recomputation,
                    // merging, redocumentation or mutation of shared print data.
                    assertEquals(at,expected,moved);assertEquals(at,original,plan.supplement);
                    for(int i=0;i<original.size();i++)assertEquals(at,originalRows.get(i),rows(original.get(i)));
                    assertEquals(at,services,plan.services);assertEquals(at,general,plan.general);assertEquals(at,notices,plan.notices);
                    List<String> schedule=PsalterCycle.notes(j,style,en);
                    if(!schedule.isEmpty())
                        assertEquals(at,schedule,rows(requireGroup(original,psalter,at)));
                    assertFalse(at,moved.stream().anyMatch(group->group.title.equals(psalter)));

                    String rankTitle=tr(en,"Ранг богослужіння","Service rank");
                    List<String> rank=ServiceRank.notes(j,style,en);
                    if(rank.isEmpty())assertFalse(at,moved.stream().anyMatch(group->group.title.equals(rankTitle)));
                    else{assertEquals(at,rank,rows(requireGroup(moved,rankTitle,at)));ranked++;}

                    TypikonRules.FastDegree degree=TypikonRules.fastingDegree(j,style);
                    boolean specialFood=style!=CalendarStyle.GREGORIAN&&
                        (AnnunciationCycle.bright(j,style)||AnnunciationHolyWeek.of(j,style)!=null||AnnunciationPaschal.of(j,style)!=null);
                    assertEquals(at,specialFood?TypikonRules.FastDegree.SPECIAL:degree,plan.degree);
                    degrees.add(degree);
                    if(specialFood)special++;
                    List<String> food=new ArrayList<>();
                    if(!day.fasting().equals(LiturgicalCalendar.NO_FAST_MARK))
                        food.add(en?LiturgicalDetails.fastEnglish(day.fasting()):day.fasting());
                    String daily=FastingGuidance.dailyLabel(day,en);food.add(daily);
                    if(style!=CalendarStyle.GREGORIAN&&!specialFood&&TypikonRules.markChapter(j,style)!=null
                            &&degree!=TypikonRules.FastDegree.SPECIAL)
                        food.add(tr(en,"Святкові послаблення — за місцевим уставом.","Festal dispensations follow the local Typikon."));
                    assertEquals(at,food,rows(requireGroup(moved,tr(en,"Піст","Fasting"),at)));
                    assertTrue(at,FastingGuidance.forDay(day,plan.degree,en).startsWith(
                        tr(en,"Устав дня","Daily rubric")+"\n"+daily+"\n"));

                    List<String> reasons=style==CalendarStyle.GREGORIAN?FinnishRules.weddingReasons(j,en):TypikonRules.wedding(j,style,en);
                    String marriage;
                    if(!reasons.isEmpty()){
                        marriage=tr(en,"Вінчання не відправляється: ","Marriage is not celebrated: ")+String.join("; ",reasons);
                        confined++;
                    }else if(style==CalendarStyle.GREGORIAN){
                        marriage=FinnishRules.weddingAdvisory(j,en);qualified++;
                    }else{
                        marriage=tr(en,"За загальним правилом дозволено; узгодьте з парафією.","Permitted by general rules; arrange with your parish.");permitted++;
                    }
                    assertEquals(at,Collections.singletonList(marriage),
                        rows(requireGroup(moved,tr(en,"Вінчання","Marriage"),at)));
                    // No invented Finnish Menaion appointment and no erased
                    // conditional marriage advice when a prohibition is absent.
                    if(style==CalendarStyle.GREGORIAN)assertTrue(at,rank.isEmpty());
                    checked++;
                }
            }
        }finally{cache.set(null,previous);}
        assertEquals(30684,checked);
        assertEquals("All real degree variants sampled",EnumSet.allOf(TypikonRules.FastDegree.class),degrees);
        assertTrue(confined>0&&permitted>0&&qualified>0&&ranked>0&&special>0);
    }
}
