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
            assertTrue("Day under toolbar",listXY[1]>=topXY[1]+top.getHeight());
            assertTrue("Day under navigation",listXY[1]+list.getHeight()<=bottomXY[1]);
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
