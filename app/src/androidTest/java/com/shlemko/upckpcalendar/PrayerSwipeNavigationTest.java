package com.shlemko.upckpcalendar;

import android.graphics.Rect;
import android.text.Selection;
import android.text.Spannable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.action.Press;
import androidx.test.espresso.action.MotionEvents;
import androidx.test.espresso.action.Swipe;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.platform.app.InstrumentationRegistry;
import org.hamcrest.Matcher;
import org.junit.Rule;
import org.junit.Test;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

/** Real injected touches: a prayer reader can go back, but controls, text
 * selection, and vertical reading scroll are never converted into Back. */
public final class PrayerSwipeNavigationTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private static ScrollView reader(MainActivity a){
        ScrollView reader=a.getWindow().getDecorView().findViewWithTag("prayerbook_reader");
        assertNotNull(reader);return reader;
    }
    private static void idle(){InstrumentationRegistry.getInstrumentation().waitForIdleSync();}
    private static ViewAction pan(int direction,boolean vertical,boolean control){
        return pan(direction,vertical,control,false);
    }
    private static ViewAction pan(int direction,boolean vertical,boolean control,boolean hold){
        return new ViewAction(){
            public Matcher<View> getConstraints(){return allOf(isAssignableFrom(ScrollView.class),isDisplayed());}
            public String getDescription(){return vertical?"Scroll prayer vertically":control?"Pan across prayer controls":"Pan across the prayer text";}
            public void perform(UiController ui,View v){
                int[] screen=new int[2];v.getLocationOnScreen(screen);
                float dpi=v.getResources().getDisplayMetrics().density;
                float left=screen[0]+v.getWidth()*.27f,right=screen[0]+v.getWidth()*.73f;
                float top=screen[1]+v.getPaddingTop()+8*dpi,bottom=screen[1]+v.getHeight()-v.getPaddingBottom()-8*dpi;
                float middle=(top+bottom)/2f;
                float[] from,to;
                if(control){
                    View button=v.findViewWithTag("prayer_language_uk");
                    assertNotNull("Wide phone language control",button);
                    int[] xy=new int[2];button.getLocationOnScreen(xy);
                    float x=xy[0]+button.getWidth()/2f,y=xy[1]+button.getHeight()/2f;
                    from=new float[]{x,y};to=new float[]{right,y};
                }else if(vertical){
                    from=new float[]{(left+right)/2f,top+(bottom-top)*.78f};
                    to=new float[]{from[0],top+(bottom-top)*.24f};
                }else{
                    from=new float[]{direction>0?left:right,middle};
                    to=new float[]{direction>0?right:left,middle};
                }
                assertTrue("Real swipe must be long enough",Math.hypot(to[0]-from[0],to[1]-from[1])>=80*dpi);
                if(hold){
                    // Hold beyond the native long-press threshold before any
                    // motion. This is selection, never an immediate Back pan.
                    MotionEvents.DownResultHolder down=MotionEvents.sendDown(ui,from,Press.FINGER.describePrecision());
                    boolean released=false;
                    try{
                        ui.loopMainThreadForAtLeast(android.view.ViewConfiguration.getLongPressTimeout()+80L);
                        for(int step=1;step<=8;step++){
                            float f=step/8f;
                            assertTrue(MotionEvents.sendMovement(ui,down.down,
                                new float[]{from[0]+f*(to[0]-from[0]),from[1]+f*(to[1]-from[1])}));
                            ui.loopMainThreadForAtLeast(16);
                        }
                        released=MotionEvents.sendUp(ui,down.down,to);assertTrue(released);
                    }finally{
                        if(!released)MotionEvents.sendCancel(ui,down.down);
                        down.down.recycle();
                    }
                }else assertEquals(Swipe.Status.SUCCESS,Swipe.FAST.sendSwipe(ui,from,to,Press.FINGER.describePrecision()));
                ui.loopMainThreadUntilIdle();
            }
        };
    }
    private static void revealPrayerBody(ScrollView scroll){
        LinearLayout body=scroll.findViewWithTag("prayer_text");assertNotNull(body);
        Rect bounds=new Rect();body.getDrawingRect(bounds);scroll.offsetDescendantRectToMyCoords(body,bounds);
        scroll.scrollTo(0,Math.max(0,bounds.top-scroll.getPaddingTop()));
    }
    private static void clearSelection(LinearLayout body){
        for(int i=0;i<body.getChildCount();i++){
            TextView t=(TextView)body.getChildAt(i);
            if(t.getText() instanceof Spannable)Selection.removeSelection((Spannable)t.getText());
            t.clearFocus();
        }
    }
    @Test public void horizontalBackPreservesCategoryAndSelectionOrScrollCannotCloseReader(){
        final String[] priorLanguage={null},selected={""},category={""},appLanguage={""};
        final boolean[] hadLanguage={false};final int[] before={0};
        try{
            rule.getScenario().onActivity(a->{
                priorLanguage[0]=a.prayerBook.language;hadLanguage[0]=a.prefs.contains(PrayerBookState.LANGUAGE_KEY);
                appLanguage[0]=ChurchDate.language.getLanguage();
                a.navigate(MainActivity.Screen.PRAYERBOOK);a.prayerBook.showGroups();a.render();a.setPrayerLanguage("uk");
                try{
                    PrayerBookCorpus.Prayer longer=null;int longest=0;
                    for(PrayerBookCorpus.Prayer p:PrayerBookCorpus.load(a).prayers){
                        PrayerBookCorpus.Variant uk=p.in("uk");
                        if(uk!=null&&uk.blocks.size()>longest){longer=p;longest=uk.blocks.size();}
                    }
                    assertNotNull(longer);assertTrue(longest>20);
                    selected[0]=longer.id;category[0]=longer.category;
                }catch(Exception e){throw new AssertionError(e);}
                a.openPrayerCategory(category[0]);a.openPrayer(selected[0]);
            });
            idle();android.os.SystemClock.sleep(250);idle();
            // At the top, a drag starting on a real language control must not navigate Back.
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,true));
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);assertEquals("uk",a.prayerBook.language);
                ScrollView scroll=reader(a);revealPrayerBody(scroll);
            });
            idle();
            rule.getScenario().onActivity(a->{ScrollView scroll=reader(a);assertTrue(scroll.canScrollVertically(1));before[0]=scroll.getScrollY();});
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,true,false));
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);assertTrue("Vertical pan scrolls content",reader(a).getScrollY()>before[0]);
            });
            // Leftward panning is not Back. Existing text selections also keep priority.
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(-1,false,false));
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);
                ScrollView scroll=reader(a);LinearLayout body=scroll.findViewWithTag("prayer_text");
                TextView text=(TextView)body.getChildAt(0);assertTrue(text.isTextSelectable());
                assertTrue(text.getText() instanceof Spannable);
                Selection.setSelection((Spannable)text.getText(),0,Math.min(4,text.length()));
                assertTrue(text.hasSelection());
            });
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,false));
            rule.getScenario().onActivity(a->{
                assertEquals("Active selection owns the gesture",selected[0],a.prayerBook.selected);
                clearSelection((LinearLayout)reader(a).findViewWithTag("prayer_text"));
            });
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,false,true));
            rule.getScenario().onActivity(a->{
                assertEquals("A stationary long press followed by a drag is not Back",selected[0],a.prayerBook.selected);
                clearSelection((LinearLayout)reader(a).findViewWithTag("prayer_text"));
            });
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,false));
            rule.getScenario().onActivity(a->{
                assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);assertFalse(a.prayerBook.reading());
                assertEquals(category[0],a.prayerBook.category);assertEquals("uk",a.prayerBook.language);
                assertEquals(appLanguage[0],ChurchDate.language.getLanguage());
                assertNotNull(a.getWindow().getDecorView().findViewWithTag("prayer_item_"+selected[0]));
            });
        }finally{
            rule.getScenario().onActivity(a->{
                a.prayerBook.showGroups();a.navigate(MainActivity.Screen.DAY);
                if(priorLanguage[0]!=null)a.prayerBook.changeLanguage(a.prefs,priorLanguage[0]);
                if(!hadLanguage[0])a.prefs.edit().remove(PrayerBookState.LANGUAGE_KEY).apply();
            });
        }
    }
}
