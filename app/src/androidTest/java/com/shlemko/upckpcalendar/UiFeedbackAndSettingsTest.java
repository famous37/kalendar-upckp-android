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
            LinearLayout selected=(LinearLayout)nav.getChildAt(0);
            assertTrue(selected.isSelected());
            assertTrue(selected.getBackground() instanceof RippleDrawable);
            assertNull(selected.getForeground());
            View glyph=selected.getChildAt(0);
            assertTrue(glyph.getBackground() instanceof GradientDrawable);
            assertFalse(glyph.isDuplicateParentStateEnabled());
            assertNull(glyph.getForeground());
            View button=a.ui.button("QA",()->{});
            assertTrue(button.getBackground() instanceof RippleDrawable);
            assertNull(button.getForeground());
        });
    }
}
