package com.shlemko.upckpcalendar;

import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.LinearLayout;
import androidx.lifecycle.Lifecycle;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class UiFeedbackAndSettingsTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);

    @Test public void backgroundAndReturnCollapsesSettingsWithoutChangingPreferences(){
        final int[] before={0};
        rule.getScenario().onActivity(a->{
            before[0]=a.fontSize();
            a.navigate(MainActivity.Screen.SETTINGS);
            View header=a.findViewById(android.R.id.content).findViewWithTag("settings_group_5");
            assertNotNull(header);
            header.performClick();
            assertTrue((a.settingsGroups&(1<<5))!=0);
        });
        rule.getScenario().moveToState(Lifecycle.State.CREATED);
        rule.getScenario().moveToState(Lifecycle.State.RESUMED);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        rule.getScenario().onActivity(a->{
            assertEquals(MainActivity.Screen.SETTINGS,a.screen);
            assertEquals(0,a.settingsGroups);
            assertEquals(before[0],a.fontSize());
            View header=a.findViewById(android.R.id.content).findViewWithTag("settings_group_5");
            assertNotNull(header);
            LinearLayout row=(LinearLayout)header;
            assertEquals(0f,row.getChildAt(row.getChildCount()-1).getRotation(),0f);
        });
    }

    @Test public void currentTabHasOnlyParentRippleAndStableBadge(){
        rule.getScenario().onActivity(a->{
            a.navigate(MainActivity.Screen.DAY);
            LinearLayout nav=a.findViewById(android.R.id.content).findViewWithTag("calendar_bottom");
            assertNotNull(nav);
            View top=a.findViewById(android.R.id.content).findViewWithTag("calendar_top");
            assertTrue("Glass header consumes its blank-space touches",top.isClickable());
            assertTrue("Glass footer consumes its blank-space touches",nav.isClickable());
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,top.getImportantForAccessibility());
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,nav.getImportantForAccessibility());
            LinearLayout row=nav;
            if(nav.getChildCount()==1&&nav.getChildAt(0) instanceof android.widget.HorizontalScrollView)
                row=(LinearLayout)((android.widget.HorizontalScrollView)nav.getChildAt(0)).getChildAt(0);
            LinearLayout selected=(LinearLayout)row.getChildAt(0);
            assertTrue(selected.isSelected());
            assertTrue("Child button remains independently tappable",selected.isClickable());
            // Android promotes a labelled AUTO view to YES in setContentDescription.
            // The actionable parent, rather than its decorative badge, must be exposed.
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_YES,selected.getImportantForAccessibility());
            assertTrue(selected.isImportantForAccessibility());
            android.view.accessibility.AccessibilityNodeInfo node=selected.createAccessibilityNodeInfo();
            try{
                assertEquals("android.widget.Button",node.getClassName().toString());
                assertEquals(a.getString(R.string.day_tab),String.valueOf(node.getContentDescription()));
                assertTrue(node.isImportantForAccessibility());
                assertTrue(node.isClickable());
                assertTrue(node.isSelected());
            }finally{node.recycle();}
            assertTrue(selected.getBackground() instanceof RippleDrawable);
            assertNull(selected.getForeground());
            View glyph=selected.getChildAt(0);
            assertTrue(glyph.getBackground() instanceof GradientDrawable);
            assertFalse(glyph.isDuplicateParentStateEnabled());
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,glyph.getImportantForAccessibility());
            assertNull(glyph.getForeground());
            View button=a.ui.button("QA",()->{});
            assertTrue(button.getBackground() instanceof RippleDrawable);
            assertNull(button.getForeground());
            boolean hadPrayer=a.prefs.contains(PrayerBookState.LANGUAGE_KEY);
            try{
                View prayer=a.findViewById(android.R.id.content).findViewWithTag("calendar_tab_prayerbook");
                assertNotNull(prayer);assertTrue(prayer.isClickable());
                assertTrue(prayer.performClick());assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);
            }finally{
                a.navigate(MainActivity.Screen.DAY);
                if(!hadPrayer)a.prefs.edit().remove(PrayerBookState.LANGUAGE_KEY).apply();
            }
        });
    }
}
