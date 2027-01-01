package com.shlemko.upckpcalendar;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class DaySectionsTest {
    @Test public void invalidStateFallsBackToCompleteOrder(){
        DaySections d=DaySections.restore("icons,icons,icons,icons,icons,icons",Collections.singleton("other"),false,false,1440);
        assertEquals(DaySections.KEYS,d.order);assertEquals(1080,d.minutes);
        assertFalse(d.visible("icons"));assertTrue(d.visible("readings"));
        d.move("missing",1);d.move("saints",-1);assertEquals(DaySections.KEYS,d.order);
    }
    @Test public void moveSaintsAndRestorePresets(){
        DaySections d=new DaySections();
        d.move("saints",0);assertEquals("saints",d.order.get(0));
        d.preset(1);assertTrue(d.visible("icons"));assertTrue(d.visible("fasting"));
        assertFalse(d.visible("readings"));assertFalse(d.visible("saints"));
        d.preset(2);assertTrue(d.inline());assertEquals("service",d.order.get(0));assertFalse(d.visible("personal"));
        d.preset(0);assertFalse(d.inline());assertTrue(d.hidden.isEmpty());assertEquals(DaySections.KEYS,d.order);
    }
    @Test public void defaultGroupsToolsWithoutOverridingPersonalLayouts(){
        DaySections d=new DaySections();
        assertTrue(d.groupExtras());
        d.visible("icons",false);assertTrue(d.groupExtras());
        d.visible("personal",false);assertFalse(d.groupExtras());
        d.preset(2);assertFalse(d.groupExtras());
        d.preset(0);d.move("saints",0);assertFalse(d.groupExtras());
    }
    @Test public void combinedDailyEntryKeepsFirstVisiblePositionAndHiddenState(){
        DaySections layout=new DaySections();
        layout.move("fasting",0);
        layout.combineDailyLinks();
        assertEquals("readings",layout.order.get(0));
        assertTrue(layout.visible("readings"));assertFalse(layout.visible("fasting"));
        layout.visible("readings",false);
        layout.combineDailyLinks();
        assertFalse(layout.visible("readings"));assertFalse(layout.visible("fasting"));
        layout.preset(1);
        int slot=layout.order.indexOf("fasting");
        layout.combineDailyLinks();
        assertEquals("readings",layout.order.get(slot));
        assertTrue(layout.visible("readings"));assertFalse(layout.visible("fasting"));
        assertEquals(DaySections.KEYS.size(),layout.order.size());
        assertTrue(layout.order.containsAll(DaySections.KEYS));
        layout.preset(2);layout.combineDailyLinks();
        assertTrue(layout.inline());assertTrue(layout.visible("readings"));
        layout.visible("readings",false);assertFalse(layout.inline());
        layout.visible("readings",true);assertTrue(layout.inline());
    }
    @Test public void eveningIsLocalAndOnlyForToday(){
        DaySections d=new DaySections();int today=CalendarMath.gregorianToJdn(2027,12,31);
        assertFalse(d.offer(today,today,1081));d.evening=true;
        assertFalse(d.offer(today,today,1079));assertTrue(d.offer(today,today,1080));
        assertFalse(d.offer(today+1,today,1380));assertFalse(d.offer(today,today+1,1380));
        assertFalse(d.offer(CalendarMath.MAX_SUPPORTED,CalendarMath.MAX_SUPPORTED,1080));
    }
}
