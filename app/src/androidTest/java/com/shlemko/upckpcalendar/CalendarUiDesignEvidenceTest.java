package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class CalendarUiDesignEvidenceTest {
    @Rule public final ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private static final String[] KEYS={"theme","fontSize","language","calendar_style","show_icons",
        "church_first","seasonal","favorite_old_dates"};
    private Context ctx;
    private String profile,phase;
    private boolean en,dark;

    @Test public void realScreensAtRequestedSystemScale() throws Exception{
        phase=InstrumentationRegistry.getArguments().getString("uiEvidencePhase","");
        org.junit.Assume.assumeTrue("Dedicated paired before/after emulator job",phase.equals("before")||phase.equals("after"));
        assertTrue(Build.VERSION.SDK_INT>=30);
        profile=InstrumentationRegistry.getArguments().getString("uiEvidenceProfile","");
        assertTrue(profile.matches("standard|font160|font200"));
        ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=CalendarPreferences.prefs(ctx);
        Map<String,?> restore=prefs.getAll();
        try{
            float expected=profile.equals("standard")?1f:profile.equals("font160")?1.6f:2f;
            verify(prefs,false,false,expected);
            verify(prefs,!profile.equals("standard"),true,expected);
        }finally{
            SharedPreferences.Editor edit=prefs.edit();
            for(String key:KEYS){
                Object v=restore.get(key);
                if(v instanceof Boolean)edit.putBoolean(key,(Boolean)v);
                else if(v instanceof Integer)edit.putInt(key,(Integer)v);
                else if(v instanceof String)edit.putString(key,(String)v);
                else if(v instanceof Set){
                    Set<String> set=new HashSet<>();
                    for(Object value:(Set<?>)v)if(value instanceof String)set.add((String)value);
                    edit.putStringSet(key,set);
                }else edit.remove(key);
            }
            assertTrue(edit.commit());
        }
    }
    private boolean testing(){return phase.equals("after");}
    private String tr(String uk,String english){return en?english:uk;}
    private void verify(SharedPreferences prefs,boolean english,boolean night,float scale)throws Exception{
        en=english;dark=night;
        assertTrue(prefs.edit().putInt("theme",dark?2:1).putInt("fontSize",18).putString("language",en?"en":"uk")
            .putInt("calendar_style",0).putBoolean("church_first",true).putBoolean("seasonal",false)
            .putBoolean("show_icons",false).putStringSet("favorite_old_dates",java.util.Collections.singleton("12-25")).commit());
        rule.getScenario().recreate();
        final String[] feast={""};
        rule.getScenario().onActivity(a->{
            android.content.res.Configuration cfg=a.getResources().getConfiguration();
            assertEquals(scale,cfg.fontScale,.025f);
            if(scale>1)assertTrue("Narrow device needed",cfg.screenWidthDp<=335);
            a.selectDay(CalendarMath.gregorianToJdn(2027,1,7));
            feast[0]=DayAppearance.title(a.date.record(a.data).feast,a.date.locale);
            assertTrue(!feast[0].isEmpty());
            android.util.Log.i("CalendarUiEvidence",phase+" "+profile+" "+(en?"en":"uk")+" "+(dark?"dark":"light")
                +" "+cfg.screenWidthDp+"x"+cfg.screenHeightDp+" at "+cfg.fontScale);
        });
        checkTabs();
        String brand=tr("Церковний календар","Orthodox Church Calendar");
        if(testing()&&scale>=1.55f)assertCompactHeading(tr("Календар","Calendar"),brand);
        capture("day-cover");
        checkText(feast[0],true);
        capture("day");

        onView(withContentDescription(tr("Місяць","Month"))).perform(click());
        checkTabs();
        onView(withContentDescription(tr("Наступний місяць","Next month")))
            .perform(ReaderTestActions.safeScrollTo()).check(matches(isDisplayed()));
        capture("month");
        String openDay=tr("Відкрити день","Open day");
        onView(withText(openDay)).perform(ReaderTestActions.safeScrollTo());
        // The feast also appears farther below in the month's event list.
        checkText(allOf(withText(feast[0]),withParent(hasDescendant(withText(openDay)))),true);
        capture("month-selection");

        onView(withContentDescription(tr("Налаштування","Settings"))).perform(click());
        String first=tr("Церковна дата на першому місці","Church date first");
        switchNode(first,true);
        capture("settings-on");
        onView(withContentDescription(first)).perform(click());
        switchNode(first,false);
        assertTrue("Tap updates settings",!prefs.getBoolean("church_first",true));
        capture("settings-off");
        onView(withContentDescription(first)).perform(click());
        assertTrue(prefs.getBoolean("church_first",false));

        onView(withContentDescription(tr("Пошук","Search"))).perform(click());
        if(testing()&&scale>=1.55f)assertCompactHeading(tr("Пошук","Search"),tr("Пошук","Search")+". "+brand);
        onView(withContentDescription(tr("Пошук у календарі","Search calendar")))
            .perform(replaceText(feast[0]),closeSoftKeyboard());
        checkTabs();
        checkIndexedDay();
        capture("search");
        onView(withContentDescription(tr("Вибране","Saved"))).perform(click());
        if(testing()&&scale>=1.55f)assertCompactHeading(tr("Вибране","Saved"),tr("Вибрані дні","Saved days")+". "+brand);
        checkTabs();
        checkIndexedDay();
        capture("favorites");

        onView(withContentDescription(tr("Місяць","Month"))).perform(click());
        onView(withText(tr("Календар для друку","Calendar for printing"))).perform(ReaderTestActions.safeScrollTo(),click());
        assertFooter();
        String kind=tr("Тип видання","Edition");
        onView(withContentDescription(kind)).inRoot(isDialog()).perform(ReaderTestActions.safeScrollTo(),click());
        onData(is(tr("Ілюстрований перекидний календар","Traditional wall calendar with daily commemorations")))
            .inRoot(isPlatformPopup()).perform(click());
        onView(withContentDescription(tr("Кольоровий друк","Colour printing"))).inRoot(isDialog())
            .perform(ReaderTestActions.safeScrollTo(),click()).check(matches(isNotChecked()));
        assertFooter();
        capture("print");
        if(scale>=1.55f){
            onView(withContentDescription(tr("Рік","Year"))).inRoot(isDialog())
                .perform(ReaderTestActions.safeScrollTo(),click());
            long end=android.os.SystemClock.uptimeMillis()+3500;
            final boolean[] raised={false};
            do{
                onView(withContentDescription(tr("Рік","Year"))).inRoot(isDialog()).check((v,e)->{
                    if(e!=null)throw e;
                    WindowInsets w=v.getRootWindowInsets();raised[0]=w!=null&&w.isVisible(WindowInsets.Type.ime());
                    if(testing()&&raised[0])assertTrue(v.hasFocus());
                });
                if(!raised[0])android.os.SystemClock.sleep(70);
            }while(!raised[0]&&android.os.SystemClock.uptimeMillis()<end);
            assertTrue("The real Android keyboard opened",raised[0]);
            assertFooter();
            capture("print-ime");
            onView(withContentDescription(tr("Рік","Year"))).inRoot(isDialog()).perform(closeSoftKeyboard());
        }
        pressBack();
    }
    private void checkTabs(){
        String[] tabs={tr("День","Day"),tr("Місяць","Month"),tr("Пошук","Search"),tr("Вибране","Saved")};
        for(String tag:tabs)onView(withContentDescription(tag)).check((v,e)->{
            if(e!=null)throw e;
            TextView caption=findText(v,tag);
            if(testing()){
                assertNull("Icon-only tab: "+tag,caption);
                assertTrue("Tab touch width: "+tag,v.getWidth()>=dp(v,48));
                assertTrue("Tab touch height: "+tag,v.getHeight()>=dp(v,48));
                assertEquals(1,((ViewGroup)v).getChildCount());
                assertTrue(((ViewGroup)v).getChildAt(0) instanceof android.widget.ImageView);
            }else assertNotNull(tag,caption);
        });
    }
    private static TextView findText(View v,String tag){
        if(v instanceof TextView&&tag.contentEquals(((TextView)v).getText()))return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                TextView found=findText(g.getChildAt(i),tag);
                if(found!=null)return found;
            }
        }
        return null;
    }
    private void checkText(String text,boolean inCalendarScroll){
        checkText(allOf(withText(text),not(isAssignableFrom(android.widget.EditText.class))),inCalendarScroll);
    }
    private void checkText(org.hamcrest.Matcher<View> title,boolean inCalendarScroll){
        if(inCalendarScroll){
            // At 200% the holiday can be below the fold; keep the viewport
            // restriction after scrolling to the real text, not before.
            onView(title).perform(ReaderTestActions.safeScrollTo());
        }
        onView(allOf(title,isDisplayed())).check((v,e)->{
            if(e!=null)throw e;if(testing())assertTypeBounds((TextView)v);
        });
    }
    private void checkIndexedDay(){
        final int wanted=ReaderTestActions.civilJdn(2027,1,7);
        // The English query matches several feasts. Scroll the actual dated
        // adapter row into view rather than matching another visible title.
        onData(new org.hamcrest.TypeSafeMatcher<CalendarIndex.Result>(){
            @Override public boolean matchesSafely(CalendarIndex.Result item){return item.date.jdn==wanted;}
            @Override public void describeTo(org.hamcrest.Description d){d.appendText("indexed row for January 7, 2027");}
        }).check((v,e)->{
            if(e!=null)throw e;
            ViewGroup item=(ViewGroup)v;
            assertEquals(2,item.getChildCount());
            TextView title=(TextView)item.getChildAt(1);
            assertTrue("A result has a meaningful visible title",title.length()>0);
            Rect complete=new Rect();
            assertTrue(title.getGlobalVisibleRect(complete));
            if(testing()){
                assertTypeBounds(title);
                assertEquals(title.getWidth(),complete.width());
                assertEquals("The result title is fully readable inside the visible list",title.getHeight(),complete.height());
            }
        });
    }
    private void assertCompactHeading(String title,String announcement){
        onView(allOf(withText(title),withContentDescription(announcement))).check((v,e)->{
            if(e!=null)throw e;
            TextView name=(TextView)v;
            assertTypeBounds(name);
            assertEquals("Compact brand must leave room for the list",1,name.getLineCount());
            AccessibilityNodeInfo node=name.createAccessibilityNodeInfo();
            try{
                assertTrue(node.isHeading());
                assertEquals(announcement,node.getContentDescription().toString());
            }finally{node.recycle();}
        });
    }
    private static void assertTypeBounds(TextView text){
        android.text.Layout line=text.getLayout();
        assertNotNull(text.getText().toString(),line);
        assertTrue("Text has a laid-out line",line.getLineCount()>0);
        assertEquals("Trailing letters omitted: "+text.getText(),text.getText().length(),line.getLineEnd(line.getLineCount()-1));
        for(int i=0;i<line.getLineCount();i++){
            assertEquals("Ellipsis: "+text.getText(),0,line.getEllipsisCount(i));
            assertTrue("Text wider than content: "+text.getText(),
                line.getLineMax(i)<=line.getWidth()+1.5f);
        }
    }
    private void switchNode(String found,boolean checked){
        // On a large font the status can be next to the title below the
        // short thumb. Scroll the complete control before validating visibility.
        if(testing())onView(allOf(isAssignableFrom(CalendarToggle.class),hasDescendant(withContentDescription(found))))
            .perform(ReaderTestActions.safeScrollTo());
        else onView(withContentDescription(found)).perform(ReaderTestActions.safeScrollTo());
        onView(withContentDescription(found)).check((v,e)->{
            if(e!=null)throw e;
            AccessibilityNodeInfo node=v.createAccessibilityNodeInfo();
            try{
                assertTrue(node.isCheckable());assertEquals(checked,node.isChecked());
                assertEquals("android.widget.Switch",node.getClassName().toString());
                assertEquals(checked?tr("Увімкнено","On"):tr("Вимкнено","Off"),node.getStateDescription().toString());
                assertTrue(v.getWidth()>=dp(v,48)&&v.getHeight()>=dp(v,48));
                if(testing()){
                    android.view.ViewParent parent=v.getParent();
                    while(parent!=null&&!(parent instanceof CalendarToggle))parent=parent.getParent();
                    assertTrue(parent instanceof CalendarToggle);
                    TextView visible=((CalendarToggle)parent).stateLabel;
                    assertTypeBounds(visible);
                    String who=visible.getText().toString();
                    assertTrue("State label must fit, including the final letter: "+who,
                        visible.getPaint().measureText(who)<=visible.getWidth()+.5f||visible.getLineCount()>1);
                    Rect rect=new Rect();assertTrue(who,visible.getGlobalVisibleRect(rect));
                    assertEquals("Status clipped horizontally: "+who,visible.getWidth(),rect.width());
                    assertEquals("Status clipped vertically: "+who,visible.getHeight(),rect.height());
                }
            }finally{node.recycle();}
        });
        AccessibilityNodeInfo root=InstrumentationRegistry.getInstrumentation().getUiAutomation().getRootInActiveWindow();
        assertNotNull(root);
        try{
            assertEquals("Do not expose a duplicated switch action to the screen reader",1,countLabel(root,found));
        }finally{root.recycle();}
    }
    private static int countLabel(AccessibilityNodeInfo node,String text){
        int count=node.getContentDescription()!=null&&text.contentEquals(node.getContentDescription())?1:0;
        for(int i=0;i<node.getChildCount();i++){
            AccessibilityNodeInfo child=node.getChild(i);
            if(child!=null)try{count+=countLabel(child,text);}finally{child.recycle();}
        }
        return count;
    }
    private void assertFooter(){
        for(String title:new String[]{tr("Створити PDF","Create PDF"),tr("Перегляд PDF","PDF preview")}){
            onView(withText(title)).inRoot(isDialog()).check((v,e)->{
                if(e!=null)throw e;
                Rect visible=new Rect();
                boolean has=v.getGlobalVisibleRect(visible);
                android.util.Log.i("CalendarUiEvidence",phase+" "+profile+" footer "+title+" "+visible.height()+"/"+v.getHeight());
                if(testing()){
                    assertTrue(title+" is visible",has);
                    assertEquals("Footer may not clip "+title,v.getHeight(),visible.height());
                    assertTrue("Print touch target",v.getHeight()>=dp(v,48));
                    assertTypeBounds((TextView)v);
                }
            });
        }
    }
    private static int dp(View v,int n){return Math.round(n*v.getResources().getDisplayMetrics().density);}
    private void capture(String role)throws Exception{
        android.app.Instrumentation runner=InstrumentationRegistry.getInstrumentation();
        runner.waitForIdleSync();
        // Layout assertions can finish before SurfaceFlinger presents the
        // scrolled view. Capture after Android has presented the new frame.
        java.util.concurrent.CountDownLatch frames=new java.util.concurrent.CountDownLatch(1);
        runner.runOnMainSync(()->{
            android.view.Choreographer choreographer=android.view.Choreographer.getInstance();
            choreographer.postFrameCallback(first->choreographer.postFrameCallback(second->frames.countDown()));
        });
        assertTrue("Android did not advance to the settled screen",frames.await(3,java.util.concurrent.TimeUnit.SECONDS));
        Bitmap bmp=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(role,bmp);
        File dir=new File(ctx.getFilesDir(),"calendar-ui-evidence/"+phase);
        assertTrue(dir.isDirectory()||dir.mkdirs());
        File path=new File(dir,profile+"-"+(en?"en":"uk")+"-"+(dark?"dark":"light")+"-"+role+".png");
        try(FileOutputStream stream=new FileOutputStream(path)){
            assertTrue(bmp.compress(Bitmap.CompressFormat.PNG,100,stream));
        }finally{bmp.recycle();}
    }
}
