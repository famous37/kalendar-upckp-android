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
    private static void assertGlass(View panel,String description){
        assertTrue(panel.getBackground() instanceof android.graphics.drawable.GradientDrawable);
        int[] colors=((android.graphics.drawable.GradientDrawable)panel.getBackground()).getColors();
        assertNotNull(colors);assertTrue(colors.length>=2);
        for(int i=0;i<colors.length;i++){
            int alpha=Color.alpha(colors[i]);
            // API 24–30 lacks render-node blur. The outer opaque edge is
            // an intentional contrast fallback; its inner stops stay glass.
            if(Build.VERSION.SDK_INT<31&&i==0)assertEquals(description+" legacy contrast edge",255,alpha);
            else assertTrue(description+" translucent inner glass",alpha>0&&alpha<255);
        }
        assertTrue(description+" blocks blank-space touches",panel.isClickable());
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,panel.getImportantForAccessibility());
    }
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
            for(View panel:new View[]{top,bottom})assertGlass(panel,"Calendar chrome");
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
    @Test public void allMainScreensShareGlassInEveryTheme() throws Exception{
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(InstrumentationRegistry.getInstrumentation().getTargetContext());
        int originalTheme=prefs.getInt("theme",0);
        boolean hadTheme=prefs.contains("theme"),hadFavorites=prefs.contains("favorite_old_dates");
        String originalPrayer=prefs.getString(PrayerBookState.LANGUAGE_KEY,null);
        java.util.Set<String> originalFavorites=new java.util.HashSet<>(prefs.getStringSet("favorite_old_dates",java.util.Collections.emptySet()));
        try{
        java.util.Set<String> favorites=new java.util.HashSet<>();
        for(int d=1;d<=25;d++)favorites.add(String.format(java.util.Locale.ROOT,"01-%02d",d));
        assertTrue(prefs.edit().putStringSet("favorite_old_dates",favorites).commit());
        for(int theme:new int[]{1,2,3}){
            rule.getScenario().onActivity(a->{
                a.prefs.edit().putInt("theme",theme).commit();
            });
            rule.getScenario().recreate();
            for(MainActivity.Screen screen:MainActivity.Screen.values()){
                rule.getScenario().onActivity(a->{a.navigate(screen);});
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                android.os.SystemClock.sleep(350);
                rule.getScenario().onActivity(a->{
                    View root=a.getWindow().getDecorView().findViewWithTag("calendar_root");
                    android.widget.FrameLayout stage=root.findViewWithTag("calendar_stage");
                    View top=root.findViewWithTag("calendar_top"),bottom=root.findViewWithTag("calendar_bottom");
                    View page=stage.getChildAt(0);
                    int[] xy=new int[2],txy=new int[2],bxy=new int[2];
                    page.getLocationInWindow(xy);top.getLocationInWindow(txy);bottom.getLocationInWindow(bxy);
                    assertEquals(screen+" top stage padding",0,stage.getPaddingTop());
                    assertEquals(screen+" bottom stage padding",0,stage.getPaddingBottom());
                    assertTrue(screen+" content behind header",xy[1]<=txy[1]);
                    assertTrue(screen+" content behind footer",xy[1]+page.getHeight()>=bxy[1]+bottom.getHeight());
                    assertTrue(screen+" first content inset",page.getPaddingTop()>=top.getHeight());
                    assertTrue(screen+" last content inset",page.getPaddingBottom()>=bottom.getHeight());
                    assertFalse(screen+" content must draw into safe padding",((android.view.ViewGroup)page).getClipToPadding());
                    for(View panel:new View[]{top,bottom})assertGlass(panel,screen.name());
                    // Long pages must actually scroll under the header, not merely have a transparent background.
                    if(page instanceof android.widget.ScrollView && page.canScrollVertically(1)){
                        page.scrollBy(0,a.ui.dp(32));assertTrue(screen+" content scroll",page.getScrollY()>0);
                    }
                    if(screen==MainActivity.Screen.SEARCH || screen==MainActivity.Screen.FAVORITES){
                        android.widget.ListView list=(android.widget.ListView)page;
                        assertTrue("Browse header is part of scrolling content",list.getHeaderViewsCount()>0);
                        if(list.canScrollVertically(1)){
                            list.scrollListBy(a.ui.dp(32));
                            assertTrue("Search header scrolls beneath toolbar",list.getChildAt(0).getTop()<list.getPaddingTop());
                        }
                    }
                });
                android.graphics.Bitmap frame=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
                assertNotNull(frame);
                try(java.io.FileOutputStream output=new java.io.FileOutputStream(
                    new java.io.File(InstrumentationRegistry.getInstrumentation().getTargetContext().getFilesDir(),
                    "chrome-"+theme+"-"+screen.name()+".png"))){
                    assertTrue(frame.compress(android.graphics.Bitmap.CompressFormat.PNG,100,output));
                }finally{frame.recycle();}
            }
        }
        }finally{
            android.content.SharedPreferences.Editor restore=prefs.edit();
            if(hadTheme)restore.putInt("theme",originalTheme);else restore.remove("theme");
            if(hadFavorites)restore.putStringSet("favorite_old_dates",originalFavorites);else restore.remove("favorite_old_dates");
            if(originalPrayer==null)restore.remove(PrayerBookState.LANGUAGE_KEY);else restore.putString(PrayerBookState.LANGUAGE_KEY,originalPrayer);
            restore.commit();
        }
    }

}
