package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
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

    private static LinearLayout navStrip(MainActivity a){
        LinearLayout nav=a.findViewById(android.R.id.content).findViewWithTag("calendar_bottom");
        assertNotNull(nav);
        if(nav.getChildCount()==1&&nav.getChildAt(0) instanceof android.widget.HorizontalScrollView)
            return (LinearLayout)((android.widget.HorizontalScrollView)nav.getChildAt(0)).getChildAt(0);
        return nav;
    }
    private static Bitmap paint(Drawable drawable,int width,int height){
        Rect previous=new Rect(drawable.getBounds());
        Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        drawable.setBounds(0,0,width,height);drawable.draw(new Canvas(image));drawable.setBounds(previous);
        return image;
    }
    private static void sameRoundedMask(Bitmap resting,Bitmap pressed){
        int width=resting.getWidth(),height=resting.getHeight();
        assertEquals(0,Color.alpha(resting.getPixel(0,0)));
        assertEquals(0,Color.alpha(pressed.getPixel(0,0)));
        // Rest and press must cover the very same pixels; never spread into
        // the surrounding tap target, corner or glass bar.
        for(int y=0;y<height;y++)for(int x=0;x<width;x++)
            assertEquals("rounded mask at "+x+","+y,Color.alpha(resting.getPixel(x,y)),Color.alpha(pressed.getPixel(x,y)));
    }
    private static void assertFilledPress(View target,Drawable drawable,int normal,int accent,int width,int height){
        assertTrue(drawable instanceof StateListDrawable);
        assertTrue(((StateListDrawable)drawable).getCurrent() instanceof GradientDrawable);
        assertFalse(target.isPressed());
        Bitmap rest=paint(drawable,width,height),down=null,release=null;
        try{
            assertEquals(normal,rest.getPixel(width/2,height/2));
            target.setPressed(true);
            down=paint(drawable,width,height);
            assertEquals(ControlPressColors.pressed(normal,accent),down.getPixel(width/2,height/2));
            sameRoundedMask(rest,down);
            target.setPressed(false);
            release=paint(drawable,width,height);
            assertTrue("Releasing restores the identical shape and colour",rest.sameAs(release));
        }finally{target.setPressed(false);rest.recycle();if(down!=null)down.recycle();if(release!=null)release.recycle();}
    }
    private static void assertTransparentPress(View target,Drawable drawable,int accent,int width,int height){
        Bitmap rest=paint(drawable,width,height),down=null,release=null;
        try{
            assertEquals(Color.TRANSPARENT,rest.getPixel(width/2,height/2));
            target.setPressed(true);down=paint(drawable,width,height);
            int sample=down.getPixel(width/2,height/2);
            assertEquals(24,Color.alpha(sample));
            // ARGB bitmap channels are premultiplied: at alpha 24 a single
            // 8-bit premultiplication step can round an RGB channel by up to 11.
            assertTrue(Math.abs(Color.red(sample)-Color.red(accent))<=11);
            assertTrue(Math.abs(Color.green(sample)-Color.green(accent))<=11);
            assertTrue(Math.abs(Color.blue(sample)-Color.blue(accent))<=11);
            assertEquals(0,Color.alpha(down.getPixel(0,0)));
            target.setPressed(false);release=paint(drawable,width,height);
            assertTrue(rest.sameAs(release));
        }finally{target.setPressed(false);rest.recycle();if(down!=null)down.recycle();if(release!=null)release.recycle();}
    }
    private static void assertParentFocus(MainActivity a,View tab,Drawable badge){
        View root=a.findViewById(android.R.id.content).findViewWithTag("calendar_root");
        assertTrue(root.requestFocus());assertFalse(tab.isFocused());
        int w=a.ui.dp(48),h=a.ui.dp(38);
        Bitmap rest=paint(badge,w,h),focus=null;
        boolean touchFocus=tab.isFocusableInTouchMode();
        try{
            tab.setFocusableInTouchMode(true);assertTrue(tab.requestFocus());
            focus=paint(badge,w,h);
            assertEquals(a.ui.blush,focus.getPixel(w/2,h/2));
            assertFalse("Actual parent focus reaches the rounded badge outline",rest.sameAs(focus));
            assertEquals(0,Color.alpha(focus.getPixel(0,0)));
        }finally{
            root.requestFocus();tab.setFocusableInTouchMode(touchFocus);
            rest.recycle();if(focus!=null)focus.recycle();
        }
    }
    private static void assertFocusAndDisabled(CalendarUi ui){
        Drawable state=ui.pressed(ui.blush,CalendarUi.RADIUS_MD,0);
        int w=ui.dp(144),h=ui.dp(48);
        state.setState(new int[]{android.R.attr.state_enabled});Bitmap rest=paint(state,w,h);
        state.setState(new int[]{android.R.attr.state_enabled,android.R.attr.state_focused});Bitmap focus=paint(state,w,h);
        state.setState(new int[]{android.R.attr.state_pressed});Bitmap disabled=paint(state,w,h);
        try{
            assertEquals(ui.blush,focus.getPixel(w/2,h/2));
            assertFalse("Keyboard focus has a visible outline",rest.sameAs(focus));
            assertTrue("Disabled control never flashes",rest.sameAs(disabled));
        }finally{rest.recycle();focus.recycle();disabled.recycle();}
    }
    @Test public void currentTabDarkensOnlyItsRoundedBadgeAndButtonsUseOneStateShape(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=CalendarPreferences.prefs(context);
        boolean hadTheme=prefs.contains("theme");int oldTheme=prefs.getInt("theme",0);
        String oldLanguage=prefs.getString("language",null),oldPrayer=prefs.getString(PrayerBookState.LANGUAGE_KEY,null);
        try{
            for(int theme:new int[]{1,2,3})for(String lang:new String[]{"uk","en"}){
                rule.getScenario().onActivity(a->{a.navigate(MainActivity.Screen.DAY);a.prefs.edit().putInt("theme",theme).putString("language",lang).commit();});
                rule.getScenario().recreate();InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                rule.getScenario().onActivity(a->{
                    assertEquals(lang,ChurchDate.language.getLanguage());assertEquals(theme,CalendarPreferences.theme(a));
                    a.navigate(MainActivity.Screen.DAY);
                    View top=a.findViewById(android.R.id.content).findViewWithTag("calendar_top");
                    View nav=a.findViewById(android.R.id.content).findViewWithTag("calendar_bottom");
                    assertTrue("Glass header consumes its blank-space touches",top.isClickable());
                    assertTrue("Glass footer consumes its blank-space touches",nav.isClickable());
                    assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,top.getImportantForAccessibility());
                    assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,nav.getImportantForAccessibility());
                    LinearLayout row=navStrip(a);LinearLayout selected=(LinearLayout)row.getChildAt(0);
                    assertTrue(selected.isSelected());assertTrue(selected.isClickable());
                    assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_YES,selected.getImportantForAccessibility());
                    assertTrue(selected.isImportantForAccessibility());
                    android.view.accessibility.AccessibilityNodeInfo node=selected.createAccessibilityNodeInfo();
                    try{
                        assertEquals("android.widget.Button",node.getClassName().toString());
                        assertEquals(a.getString(R.string.day_tab),String.valueOf(node.getContentDescription()));
                        assertTrue(node.isImportantForAccessibility());assertTrue(node.isClickable());assertTrue(node.isSelected());
                    }finally{node.recycle();}
                    assertNull("No full-width parent press overlay",selected.getBackground());assertNull(selected.getForeground());
                    View glyph=selected.getChildAt(0);
                    assertTrue(glyph.isDuplicateParentStateEnabled());assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,glyph.getImportantForAccessibility());
                    assertFalse(glyph.isClickable());assertFalse(glyph.isFocusable());assertNull(glyph.getForeground());
                    assertFilledPress(selected,glyph.getBackground(),a.ui.blush,a.ui.accent,a.ui.dp(48),a.ui.dp(38));
                    assertParentFocus(a,selected,glyph.getBackground());
                    LinearLayout inactive=(LinearLayout)row.getChildAt(1);
                    assertNull(inactive.getBackground());assertNull(inactive.getForeground());
                    assertTransparentPress(inactive,inactive.getChildAt(0).getBackground(),a.ui.accent,a.ui.dp(48),a.ui.dp(38));
                    View button=a.ui.button("QA",()->{});assertNull(button.getForeground());
                    assertFilledPress(button,button.getBackground(),a.ui.blush,a.ui.accent,a.ui.dp(144),a.ui.dp(48));
                    View action=a.ui.dialogAction("QA",true,()->{});assertNull(action.getForeground());
                    assertFilledPress(action,action.getBackground(),Color.parseColor(ThemeTokens.actionFill(a.ui.dark)),a.ui.accent,a.ui.dp(144),a.ui.dp(48));
                    assertFocusAndDisabled(a.ui);
                    View prayer=a.findViewById(android.R.id.content).findViewWithTag("calendar_tab_prayerbook");
                    assertNotNull(prayer);assertTrue(prayer.isClickable());
                    assertTrue(prayer.performClick());assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);
                    a.navigate(MainActivity.Screen.DAY);
                    a.openArticle();LinearLayout article=navStrip(a);assertEquals(3,article.getChildCount());
                    View contents=article.getChildAt(1);assertTrue(contents.isSelected());assertFalse(contents.isEnabled());
                    assertNull(contents.getBackground());assertNull(contents.getForeground());
                    View back=article.getChildAt(0);assertNull(back.getBackground());assertTransparentPress(back,((LinearLayout)back).getChildAt(0).getBackground(),a.ui.accent,a.ui.dp(48),a.ui.dp(38));
                    a.navigate(MainActivity.Screen.DAY);
                });
            }
        }finally{
            rule.getScenario().onActivity(a->a.navigate(MainActivity.Screen.DAY));
            SharedPreferences.Editor restore=prefs.edit();
            if(hadTheme)restore.putInt("theme",oldTheme);else restore.remove("theme");
            if(oldLanguage==null)restore.remove("language");else restore.putString("language",oldLanguage);
            if(oldPrayer==null)restore.remove(PrayerBookState.LANGUAGE_KEY);else restore.putString(PrayerBookState.LANGUAGE_KEY,oldPrayer);
            restore.commit();rule.getScenario().recreate();
        }
    }

}
