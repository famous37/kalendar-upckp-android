package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class WidgetSizePlanTest {
    @Test public void exactLauncherPairsNeverMixIndependentMinimums(){
        List<WidgetSizePlan.Size> plan=WidgetSizePlan.exact(new float[][]{{170,202},{302,94},{170,202}});
        assertEquals(2,plan.size());
        assertEquals(170,plan.get(0).w());assertEquals(202,plan.get(0).h());
        assertEquals(302,plan.get(1).w());assertEquals(94,plan.get(1).h());
    }
    @Test public void invalidAndFractionalOptions(){
        List<WidgetSizePlan.Size> plan=WidgetSizePlan.exact(new float[][]{null,{0,42},{Float.NaN,200},{300,Float.POSITIVE_INFINITY},{157.5f,93.9f},{3000,200}});
        assertEquals(1,plan.size());assertEquals(157,plan.get(0).w());assertEquals(93,plan.get(0).h());
        assertTrue(WidgetSizePlan.exact(null).isEmpty());
    }
    @Test public void unusualLaunchersKeepBoundedMemoryAndAFittingLayout(){
        float[][] source={{170,200},{340,100},{200,180},{240,150},{400,120},{130,260},{700,200},{400,600}};
        List<WidgetSizePlan.Size> plan=WidgetSizePlan.exact(source);
        assertTrue(plan.size()<=WidgetSizePlan.MAX_EXACT_VARIANTS);
        for(float[] pair:source)
            assertTrue(plan.stream().anyMatch(s->s.fits(new WidgetSizePlan.Size(pair[0],pair[1]))));
    }
    @Test public void preAndroid12UsesPortraitAndLandscapePairs(){
        WidgetSizePlan.Size[] p=WidgetSizePlan.legacy(170,92,301,201,180,95);
        assertEquals(170,p[0].w());assertEquals(201,p[0].h());
        assertEquals(301,p[1].w());assertEquals(92,p[1].h());
        WidgetSizePlan.Size[] d=WidgetSizePlan.legacy(0,0,0,0,180,95);
        assertTrue(d[0].same(d[1]));assertEquals(180,d[0].w());assertEquals(95,d[0].h());
    }
}
