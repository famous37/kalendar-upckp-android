package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public final class DayWidgetLayoutTest {
    @Test public void twoCellCompactPrioritisesLegibility(){
        DayWidgetLayout p=DayWidgetLayout.of(130,62,true);
        assertEquals(DayWidgetLayout.Tier.COMPACT,p.tier);
        assertFalse(p.showIcon);
        assertEquals(122,p.bodyWidth(),0);
        assertEquals(54,p.innerHeight(),0);
    }
    @Test public void largeCardUsesFullWidthForCommemorations(){
        DayWidgetLayout p=DayWidgetLayout.of(320,210,true);
        assertEquals(DayWidgetLayout.Tier.LARGE,p.tier);
        assertTrue(p.showIcon);
        assertEquals(304,p.bodyWidth(),0);
        assertTrue(p.headerWidth()<p.bodyWidth());
        assertEquals(63,p.icon);
        assertEquals(56,DayWidgetLayout.of(320,210,false).icon);
    }
    @Test public void shortWideAndTallNarrowAreDistinct(){
        DayWidgetLayout shortWide=DayWidgetLayout.of(320,62,true);
        DayWidgetLayout tallNarrow=DayWidgetLayout.of(130,210,true);
        assertTrue(shortWide.compact());
        assertTrue(shortWide.showIcon);
        assertFalse(tallNarrow.compact());
        assertFalse(tallNarrow.showIcon);
        assertEquals(tallNarrow.innerWidth(),tallNarrow.bodyWidth(),0);
    }
    @Test public void responsiveGeometryNeverConsumesAvailableWidth(){
        for(boolean dynamic:new boolean[]{false,true})
            for(int w=90;w<=600;w+=5)
                for(int h=40;h<=400;h+=5){
                    DayWidgetLayout p=DayWidgetLayout.of(w,h,dynamic);
                    assertTrue(p.headerWidth()>0&&p.bodyWidth()>0&&p.innerHeight()>0);
                    assertTrue(p.headerWidth()<=p.innerWidth());
                    assertTrue(p.bodyWidth()<=p.innerWidth());
                    if(!p.compact())assertEquals(p.innerWidth(),p.bodyWidth(),0);
                    if(p.showIcon){
                        assertTrue(p.icon>0&&p.icon<p.innerHeight());
                        assertTrue(p.icon+p.gap<p.innerWidth());
                    }
                }
    }
}
