package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

/** Pure layout stress test; real RemoteViews test is in androidTest. */
public class BibleQuoteLayoutTest {
    private static WidgetHighlightText.Measure measure(int width){
        return new WidgetHighlightText.Measure(){
            public int height(String text,int sp,boolean bold){return text.isEmpty()?0:lines(text,sp,bold)*(sp+3);}
            public int lines(String text,int sp,boolean bold){
                int used=0,lines=1,limit=Math.max(1,(int)(width/(sp*.54)));
                for(String word:text.split(" ")){
                    int n=word.length();
                    if(used>0&&used+1+n>limit){lines++;used=0;}
                    if(n>limit){lines+=(n-1)/limit;n=(n-1)%limit+1;}
                    used+=n+(used==0?0:1);
                }
                return lines;
            }
        };
    }
    @Test public void shortQuotesStayWholeAndLongQuotesUseAnExactWordBoundary(){
        int configurations=0,shortened=0;
        for(String[] row:BibleQuoteTexts.ROWS)
            for(int lang:new int[]{3,4})
                for(int[] bounds:new int[][]{{138,58},{195,88},{245,133},{310,170}}){
                    String source=row[lang];
                    WidgetHighlightText.Measure m=measure(bounds[0]);
                    WidgetHighlightText.Fit fit=BibleQuoteLayout.fit(source,m,17,12,bounds[1]);
                    assertFalse("No text for "+row[0],fit.text.isEmpty());
                    assertTrue(m.height(fit.text,fit.sp,false)<=bounds[1]);
                    if(fit.shown==1)assertEquals(source.trim(),fit.text);
                    else{
                        assertTrue(fit.text.endsWith("…"));shortened++;
                        String prefix=fit.text.substring(0,fit.text.length()-1);
                        assertTrue(source.startsWith(prefix));
                        int end=prefix.length();
                        if(end>0&&end<source.length())
                            assertFalse("Partial word: "+fit.text,
                                Character.isLetterOrDigit(source.charAt(end-1))&&Character.isLetterOrDigit(source.charAt(end)));
                    }
                    configurations++;
                }
        assertEquals(3968,configurations);
        assertTrue(shortened>0);
    }
}
