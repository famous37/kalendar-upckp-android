package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class WidgetNumericLayoutTest {
    @Test public void opticalCorrectionCentersInkWithinHalfPixel(){
        for(int first=-32;first<=0;first++)for(int last=1;last<=16;last++){
            float boxStart=-36,boxEnd=12;
            int p=WidgetNumericLayout.paddingDifference(boxStart,boxEnd,first,last,80);
            assertEquals((boxStart+boxEnd)/2f,(first+last)/2f+p/2f,.5f);
        }
        assertEquals(5,WidgetNumericLayout.paddingDifference(0,30,2,23,30));
    }
    @Test public void tightCellsNeverGainMorePaddingThanTheyCanFit(){
        for(int spare=0;spare<32;spare++){
            int p=WidgetNumericLayout.paddingDifference(-20,8,-5,1,spare);
            assertTrue(Math.abs(p)<=spare);
        }
        assertEquals(0,WidgetNumericLayout.paddingDifference(0,10,1,2,0));
        assertEquals(0,WidgetNumericLayout.paddingDifference(Float.NaN,10,1,2,10));
    }
    @Test public void fittingReservesFullOpticalCorrectionBeforeChoosingFont(){
        // Device-like line box with 4px downward ink-centre displacement.
        // Four pixels of spare height cannot reserve the full signed shift.
        assertFalse(WidgetNumericLayout.fullPaddingFits(-34,10,-25,9,4));
        assertEquals(-4,WidgetNumericLayout.paddingDifference(-34,10,-25,9,4));
        assertTrue(WidgetNumericLayout.fullPaddingFits(-34,10,-25,9,8));
        assertEquals(-8,WidgetNumericLayout.paddingDifference(-34,10,-25,9,8));
        assertTrue(WidgetNumericLayout.fullPaddingFits(0,20,2,18,0));
        assertFalse(WidgetNumericLayout.fullPaddingFits(0,20,2,18,-1));
        assertFalse(WidgetNumericLayout.fullPaddingFits(Float.NaN,20,2,18,8));
    }
    @Test public void countScaleIsProportionateAndBounded(){
        assertEquals(28,WidgetNumericLayout.paschaTargetSp(132,64,true));
        assertEquals(32,WidgetNumericLayout.paschaTargetSp(260,120,false));
        assertEquals(44,WidgetNumericLayout.paschaTargetSp(320,210,false));
        int prior=0;
        for(int h=96;h<=520;h++){
            int target=WidgetNumericLayout.paschaTargetSp(320,h,false);
            assertTrue(target>=prior&&target>=28&&target<=44);
            if(prior>0)assertTrue(target-prior<=1);
            prior=target;
        }
    }
}
