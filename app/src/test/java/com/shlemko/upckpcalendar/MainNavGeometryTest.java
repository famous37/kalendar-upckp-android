package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class MainNavGeometryTest {
    @Test public void allFiveTargetsFitOrUseScrollableStrip(){
        int count=0;
        for(float density:new float[]{1,1.25f,1.5f,2,2.625f,3,3.5f,4})
            for(int width:new int[]{180,220,239,240,241,252,280,320,360,400,600,810}){
                int actual=Math.round(width*density),
                    target=Math.round(48*density),pad=Math.round(6*density);
                for(int safeSide:new int[]{0,Math.round(5*density),Math.round(12*density)}){
                    int available=actual-safeSide*2;
                    MainNavGeometry plan=new MainNavGeometry(available,target,5,pad);
                    assertEquals(available<5*target,plan.scroll);
                    assertTrue(plan.paddingPx>=0&&plan.paddingPx<=pad);
                    if(!plan.scroll)assertTrue((available-2*plan.paddingPx)/5>=target);
                    else assertEquals(0,plan.paddingPx);
                    count++;
                }
            }
        assertEquals(288,count);
    }
}
