package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;
import static com.shlemko.upckpcalendar.TypikonRules.FastDegree.*;

public class FastingGuidanceTest {
    private static ChurchDate date(int y,int m,int d,CalendarStyle style){
        return new ChurchDate(CalendarMath.gregorianToJdn(y,m,d),style,Locale.ENGLISH);
    }
    @Test public void everyDegreeHasBilingualFoodAndHealthGuidance(){
        for(TypikonRules.FastDegree degree:TypikonRules.FastDegree.values()){
            for(boolean en:new boolean[]{false,true}){
                String s=FastingGuidance.forDegree(degree,en);
                assertTrue(s.contains(degree.label(en)));
                assertTrue(s.contains("B12"));
                assertTrue(s.contains(en?"Spiritual purpose":"Духовний зміст"));
                assertTrue(s.contains(en?"Hydration and safety":"Пиття й безпека"));
                assertTrue(s.contains(en?"Do not skip medicines":"Не пропускайте ліків"));
                assertTrue(s.contains(en?"Drink water regularly":"Пийте воду регулярно"));
                assertTrue(s.contains(en?"alcohol is unnecessary":"Алкоголь не потрібен")||
                    s.contains(en?"Alcohol is unnecessary":"Алкоголь не потрібен"));
            }
        }
        assertTrue(FastingGuidance.forDegree(CHEESE,true).contains("Avoid: meat, poultry, meat stock and lard"));
        assertTrue(FastingGuidance.forDegree(FISH,true).contains("Allowed: fish, pulses"));
        assertTrue(FastingGuidance.forDegree(OIL,true).contains("Avoid: meat, poultry, fish, eggs and dairy"));
        assertTrue(FastingGuidance.forDegree(ROE,true).contains("fish roe, as indicated"));
        assertTrue(FastingGuidance.forDegree(DRY,true).contains("Dry eating does not mean avoiding water"));
        assertTrue(FastingGuidance.forDegree(COOKED_NO_OIL,true).contains("boil or steam without adding oil"));
        assertTrue(FastingGuidance.forDegree(SPECIAL,true).contains("not fully established"));
    }
    @Test public void datedSpecialRulesOverrideTheGenericDegreeWithoutInventingPermits(){
        ChurchDate tue=date(2026,4,7,CalendarStyle.JULIAN);
        assertTrue(FastingGuidance.dailyLabel(tue,true).contains("no fish"));
        String g=FastingGuidance.forDay(tue,SPECIAL,true);
        assertTrue(g.contains("Allowed: plant foods with oil"));
        assertTrue(g.contains("Avoid: meat, poultry, fish"));
        int[] seen=new int[8];
        for(CalendarStyle style:new CalendarStyle[]{CalendarStyle.JULIAN,CalendarStyle.REVISED_JULIAN})
            for(int y=1900;y<=2200;y++){
                int j=style.jdn(y,3,25),delta=j-style.pascha(CalendarMath.fromJulianDayGregorian(j)[0]);
                ChurchDate d=new ChurchDate(j,style,Locale.ENGLISH);
                String guidance=FastingGuidance.forDay(d,true);
                if(delta>=-6&&delta<=-3){
                    assertTrue(guidance.contains("Allowed: plant foods with oil"));seen[delta+6]++;
                }else if(delta==-2){
                    assertTrue(guidance.contains("Dry eating and wine"));
                    assertTrue(guidance.contains("Dry eating does not mean avoiding water"));seen[4]++;
                }else if(delta==-1){
                    assertTrue(guidance.contains("not fully established"));seen[5]++;
                }else if(delta==0){
                    assertTrue(guidance.contains("Pascha: no fasting"));
                    assertTrue(guidance.contains("no church restriction"));seen[6]++;
                }else if(delta>=1&&delta<=6){
                    assertTrue(guidance.contains("Bright Week: no fasting"));seen[7]++;
                }
            }
        for(int present:seen)assertTrue("All special rules must be sampled",present>0);
    }
    @Test public void finnishLabelsAreNotSlavonicInferredWineOrFish(){
        ChurchDate jan27=date(2027,1,27,CalendarStyle.GREGORIAN);
        String unknown=FastingGuidance.forDay(jan27,true);
        assertTrue(unknown.contains("does not specify the degree"));
        assertTrue(unknown.contains("not fully established"));
        String thu=FastingGuidance.forDay(date(2027,3,25,CalendarStyle.GREGORIAN),true);
        assertTrue(thu.contains("Fasting food with oil"));
        assertTrue(thu.contains("Avoid: meat, poultry, fish"));
        String sat=FastingGuidance.forDay(date(2027,3,27,CalendarStyle.GREGORIAN),true);
        assertTrue(sat.contains("Great Saturday: oil-free fast"));
        assertFalse(sat.contains("wine without oil in the traditional rule"));
        assertTrue(sat.contains("Do not infer a wine allowance"));
        String pascha=FastingGuidance.forDay(date(2027,3,28,CalendarStyle.GREGORIAN),true);
        assertTrue(pascha.contains("no church restriction"));
    }
    @Test public void dailyLabelsFollowExistingEngineAcrossAllStylesAndYears(){
        int total=0;
        for(CalendarStyle style:CalendarStyle.values())
            for(int y=2027;y<=2040;y++){
                int first=CalendarMath.gregorianToJdn(y,1,1),end=CalendarMath.gregorianToJdn(y+1,1,1);
                for(int j=first;j<end;j++){
                    ChurchDate d=new ChurchDate(j,style,Locale.ENGLISH);
                    for(boolean en:new boolean[]{false,true}){
                        TypikonRules.FastDegree degree=TypikonRules.fastingDegree(j,style);
                        String expected=degree.label(en);
                        if(style==CalendarStyle.GREGORIAN)expected=FinnishRules.fastingLabel(j,en);
                        else if(AnnunciationCycle.bright(j,style))expected=en?"Bright Week: no fasting.":"Світла седмиця: посту немає.";
                        else{
                            AnnunciationPaschal p=AnnunciationPaschal.of(j,style);
                            AnnunciationHolyWeek h=AnnunciationHolyWeek.of(j,style);
                            if(p!=null)expected=p.food(en);else if(h!=null)expected=h.food(en);
                        }
                        assertEquals(expected,FastingGuidance.dailyLabel(d,en));
                        assertTrue(FastingGuidance.forDay(d,en).startsWith((en?"Daily rubric":"Устав дня")+"\n"+expected+"\n"));
                        total++;
                    }
                }
            }
        assertEquals(30684,total);
    }
}
