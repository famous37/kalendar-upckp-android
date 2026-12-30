package com.shlemko.upckpcalendar;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class WidgetRestoreTest {
    private static Map<String,Object> settings(){
        Map<String,Object> values=new HashMap<>();
        values.put("style_1",12);
        values.put("style_2",35);
        values.put("alternate_1",true);
        values.put("alternate_2",false);
        values.put("alternate_3",true);
        return values;
    }
    @Test public void swapsBothSettingsWithoutOverwritingTheSource(){
        Map<String,Object> source=settings();
        Map<String,Object> delta=WidgetStyle.restoreChanges(source,new int[]{1,2},new int[]{2,1},true);
        assertEquals(settings(),source);
        assertEquals(4,delta.size());
        assertEquals(35,delta.get("style_1"));
        assertEquals(12,delta.get("style_2"));
        assertEquals(false,delta.get("alternate_1"));
        assertEquals(true,delta.get("alternate_2"));
        assertFalse(delta.containsKey("alternate_3"));
    }
    @Test public void overlappingChainDeletesOnlyVacatedKeys(){
        Map<String,Object> delta=WidgetStyle.restoreChanges(settings(),new int[]{1,2},new int[]{2,3},true);
        assertTrue(delta.containsKey("style_1")&&delta.containsKey("alternate_1"));
        assertNull(delta.get("style_1"));
        assertNull(delta.get("alternate_1"));
        assertEquals(12,delta.get("style_2"));
        assertEquals(35,delta.get("style_3"));
        assertEquals(true,delta.get("alternate_2"));
        assertEquals(false,delta.get("alternate_3"));
    }
    @Test public void ordinaryWidgetMoveDoesNotTouchPanelState(){
        Map<String,Object> delta=WidgetStyle.restoreChanges(settings(),new int[]{1},new int[]{5},false);
        assertEquals(2,delta.size());
        assertTrue(delta.containsKey("style_1"));
        assertNull(delta.get("style_1"));
        assertEquals(12,delta.get("style_5"));
    }
    @Test public void invalidOrIncompleteMappingsMakeNoChanges(){
        int[] ids={1,2};
        for(int[] broken:new int[][]{null,{1},{1,1},{0,2},{2,-1}}){
            assertTrue(WidgetStyle.restoreChanges(settings(),ids,broken,true).isEmpty());
            assertTrue(WidgetStyle.restoreChanges(settings(),broken,ids,true).isEmpty());
        }
    }
    @Test public void malformedValuesDoNotLeakIntoTheDestination(){
        Map<String,Object> old=settings();
        old.put("style_1","bad");
        old.put("alternate_1",42);
        old.put("style_2",39);
        Map<String,Object> delta=WidgetStyle.restoreChanges(old,new int[]{1,2},new int[]{3,4},true);
        assertEquals(8,delta.size());
        assertNull(delta.get("style_3"));
        assertNull(delta.get("alternate_3"));
        assertNull(delta.get("style_4"));
        assertEquals(false,delta.get("alternate_4"));
    }
}
