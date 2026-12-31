package com.shlemko.upckpcalendar;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/** Deterministic fitting tests; actual Android layout measurement has a separate host test. */
public class WidgetHighlightTextTest {
    private WidgetHighlightText.Measure measure(int width){
        return new WidgetHighlightText.Measure(){
            public int lines(String s,int sp,boolean bold){
                if(s.isEmpty())return 0;
                int cols=Math.max(1,width/(Math.max(1,sp/2)));
                int lines=0;
                for(String row:s.split("\n",-1))
                    lines+=Math.max(1,(row.codePointCount(0,row.length())+cols-1)/cols);
                return lines;
            }
            public int height(String s,int sp,boolean bold){return lines(s,sp,bold)*(sp+2);}
        };
    }
    @Test public void ukrainianCountdownPlural(){
        assertEquals("1 день",WidgetHighlightText.days(1,false));
        assertEquals("2 дні",WidgetHighlightText.days(2,false));
        assertEquals("4 дні",WidgetHighlightText.days(4,false));
        assertEquals("5 днів",WidgetHighlightText.days(5,false));
        assertEquals("11 днів",WidgetHighlightText.days(11,false));
        assertEquals("21 день",WidgetHighlightText.days(21,false));
        assertEquals("114 днів",WidgetHighlightText.days(114,false));
        assertEquals("1 day",WidgetHighlightText.days(1,true));
        assertEquals("365 days",WidgetHighlightText.days(365,true));
    }
    @Test public void completeRowsAndCountAreNeverClipped(){
        List<String> data=Arrays.asList("Пн 1 · Піст","Вт 2 · Піст","Ср 3 · Піст","Чт 4 · Піст");
        WidgetHighlightText.Measure m=measure(110);
        WidgetHighlightText.Fit compact=WidgetHighlightText.rows(data,m,18,12,50);
        assertTrue(compact.shown>=1&&compact.shown<data.size());
        for(int n=0;n<compact.shown;n++)assertTrue(compact.text.contains(data.get(n)));
        assertTrue(m.height(compact.text,compact.sp,false)<=50);
        WidgetHighlightText.Fit large=WidgetHighlightText.rows(data,measure(300),20,14,150);
        assertEquals(4,large.shown);assertEquals(20,large.sp);
        assertEquals(String.join("\n",data),large.text);
    }
    @Test public void longSingleLineKeepsVisibleEllipsisAndValidUnicode(){
        String source="Святий великомученик 👑 та довгий підпис, який не вміщується";
        WidgetHighlightText.Measure m=measure(100);
        WidgetHighlightText.Fit f=WidgetHighlightText.one(source,m,20,12,false,14);
        assertTrue(f.text.endsWith("…"));assertEquals(0,f.shown);
        assertTrue(m.height(f.text,f.sp,false)<=14);
        for(int i=0;i<f.text.length();i++)
            if(Character.isHighSurrogate(f.text.charAt(i)))assertTrue(i+1<f.text.length()&&Character.isLowSurrogate(f.text.charAt(++i)));
            else assertFalse(Character.isLowSurrogate(f.text.charAt(i)));
    }
    @Test public void emptyRowsAndInsufficientSpaceStayEmpty(){
        WidgetHighlightText.Measure m=measure(110);
        assertEquals("",WidgetHighlightText.one("",m,20,12,false,80).text);
        assertEquals("",WidgetHighlightText.rows(Arrays.asList("   ",""),m,20,12,80).text);
        assertEquals("",WidgetHighlightText.one("Long",m,20,12,false,1).text);
    }
    @Test public void referenceFirstKeepsExactDisjointVerses(){
        assertEquals("Мф. 10:32–33,37–38,19:27–30 · Літургія",WidgetHighlightText.gospelRow(
            "Літургія · Мф. 10:32–33,37–38,19:27–30","Довідкові читання · візантійський цикл","Євангеліє"));
        assertEquals("Jn 1:1–17",WidgetHighlightText.gospelRow(
            "Reference readings · Byzantine cycle · Gospel: Jn 1:1–17",
            "Reference readings · Byzantine cycle","Gospel"));
    }
    @Test public void longReferenceRowsNeverCountTruncatedTextAsComplete(){
        String verse="Мф. 10:32–33,37–38,19:27–30 · Літургія";
        WidgetHighlightText.Fit f=WidgetHighlightText.rows(Arrays.asList(verse,"Ін. 1:1–17"),measure(105),17,12,26);
        assertEquals(0,f.shown);assertTrue(f.text.startsWith("Мф."));
        assertTrue(f.text.endsWith("…"));assertEquals(2,f.total);
    }
    @Test public void quoteAndSourceFitOneGroupWithProportionalRegularAttribution(){
        String quote="Love and mercy are more precious than any worldly treasure.";
        String source="St John Chrysostom (4th c.), Homily 1";
        for(int width:new int[]{130,180,260,320})for(int height:new int[]{62,92,142,230}){
            WidgetHighlightText.Measure m=measure(width);
            WidgetHighlightText.ThoughtFit f=WidgetHighlightText.thought(m,source,quote,14,23,11,12,height,3);
            assertTrue(m.height(f.quote.text,f.quote.sp,false)+m.height(f.source.text,f.source.sp,false)+
                (f.quote.text.isEmpty()||f.source.text.isEmpty()?0:3)<=height);
            if(!f.quote.text.isEmpty()&&!f.source.text.isEmpty())assertTrue(f.source.sp<f.quote.sp);
            if(width>=260&&height>=142){assertEquals(quote,f.quote.text);assertEquals(source,f.source.text);}
        }
    }
}
