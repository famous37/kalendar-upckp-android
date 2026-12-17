package com.shlemko.upckpcalendar;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class SystemBarsTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void systemBarsAndInteractiveInsets(){
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        rule.getScenario().onActivity(a->{
            View root=a.getWindow().getDecorView().findViewWithTag("calendar_root");
            View top=root.findViewWithTag("calendar_top"),bottom=root.findViewWithTag("calendar_bottom");
            assertNotNull(top);assertNotNull(bottom);
            View list=root.findViewWithTag("day_list");
            assertNotNull("Day list unavailable",list);
            int[] listXY=new int[2],topXY=new int[2],bottomXY=new int[2];
            list.getLocationInWindow(listXY);
            top.getLocationInWindow(topXY);
            bottom.getLocationInWindow(bottomXY);
            assertTrue("Content must extend behind toolbar",listXY[1]<=topXY[1]);
            assertTrue("Content must extend behind navigation",listXY[1]+list.getHeight()>=bottomXY[1]+bottom.getHeight());
            assertTrue("First row starts clear of toolbar",list.getPaddingTop()>=top.getHeight());
            assertTrue("Last row ends clear of navigation",list.getPaddingBottom()>=bottom.getHeight());
            assertFalse(((android.view.ViewGroup)list).getClipToPadding());
            for(View panel:new View[]{top,bottom}){
                assertTrue(panel.getBackground() instanceof android.graphics.drawable.GradientDrawable);
                int[] colors=((android.graphics.drawable.GradientDrawable)panel.getBackground()).getColors();
                assertNotNull(colors);
                assertTrue(colors.length>=2);
                for(int color:colors)assertTrue("Panels retain translucency",Color.alpha(color)<255);
            }
            if(Build.VERSION.SDK_INT>=30)assertEquals(0,root.getPaddingTop());
            if(Build.VERSION.SDK_INT<35){
                assertEquals(Color.TRANSPARENT,a.getWindow().getStatusBarColor());
                if(Build.VERSION.SDK_INT>=26)assertEquals(Color.TRANSPARENT,a.getWindow().getNavigationBarColor());
            }
            if(Build.VERSION.SDK_INT>=29){
                assertFalse(a.getWindow().isNavigationBarContrastEnforced());
                assertFalse(a.getWindow().isStatusBarContrastEnforced());
            }
            if(Build.VERSION.SDK_INT>=30&&root.getRootWindowInsets()!=null){
                android.graphics.Insets bars=root.getRootWindowInsets().getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                assertEquals(bars.top,top.getPaddingTop());
                assertTrue(bottom.getPaddingBottom()>=bars.bottom);
            }
        });
    }
}
