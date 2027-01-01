package com.shlemko.upckpcalendar;

import android.graphics.Rect;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.IntentFilter;
import android.text.Selection;
import android.text.Spannable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;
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
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

/** Real injected touches: the reader turns both ways, while controls, text
 * selection, and vertical reading scroll never turn a page. */
public final class PrayerSwipeNavigationTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private static ScrollView reader(MainActivity a){
        ScrollView reader=a.getWindow().getDecorView().findViewWithTag("prayerbook_reader");
        assertNotNull(reader);return reader;
    }
    private static void idle(){InstrumentationRegistry.getInstrumentation().waitForIdleSync();}
    private static Rect screenBounds(View view){
        Rect visible=new Rect();
        if(!view.getGlobalVisibleRect(visible))return null;
        int[] origin=new int[2];view.getRootView().getLocationOnScreen(origin);
        visible.offset(origin[0],origin[1]);return visible;
    }
    private static TextView visiblePrayerParagraph(ScrollView scroll){
        LinearLayout body=scroll.findViewWithTag("prayer_text");assertNotNull(body);
        int[] origin=new int[2];scroll.getLocationOnScreen(origin);
        float dpi=scroll.getResources().getDisplayMetrics().density;
        int left=Math.round(origin[0]+scroll.getWidth()*.27f);
        int right=Math.round(origin[0]+scroll.getWidth()*.73f);
        Rect viewport=new Rect(left,origin[1]+scroll.getPaddingTop()+Math.round(12*dpi),
            right+1,origin[1]+scroll.getHeight()-scroll.getPaddingBottom()-Math.round(12*dpi));
        TextView best=null;int distance=Integer.MAX_VALUE;
        for(int i=0;i<body.getChildCount();i++){
            TextView t=(TextView)body.getChildAt(i);Rect bounds=screenBounds(t);
            if(bounds==null||!bounds.intersect(viewport)||bounds.width()!=viewport.width()
                ||bounds.height()<12*dpi)continue;
            int d=Math.abs(bounds.centerY()-viewport.centerY());
            if(d<distance){best=t;distance=d;}
        }
        assertNotNull("A selectable body paragraph must actually be visible",best);
        return best;
    }
    private static ViewAction pan(int direction,boolean vertical,boolean control){
        return pan(direction,vertical,control?"prayer_language_uk":null,false);
    }
    private static ViewAction pan(int direction,boolean vertical,boolean control,boolean hold){
        return pan(direction,vertical,control?"prayer_language_uk":null,hold);
    }
    private static ViewAction pan(int direction,boolean vertical,String control,boolean hold){
        return new ViewAction(){
            public Matcher<View> getConstraints(){return allOf(isAssignableFrom(ScrollView.class),isDisplayed());}
            public String getDescription(){return vertical?"Scroll prayer vertically":control!=null?"Pan across prayer control "+control:"Pan across the prayer text";}
            public void perform(UiController ui,View v){
                int[] screen=new int[2];v.getLocationOnScreen(screen);
                float dpi=v.getResources().getDisplayMetrics().density;
                float left=screen[0]+v.getWidth()*.27f,right=screen[0]+v.getWidth()*.73f;
                float top=screen[1]+v.getPaddingTop()+8*dpi,bottom=screen[1]+v.getHeight()-v.getPaddingBottom()-8*dpi;
                float[] from,to;
                if(control!=null){
                    View button=v.findViewWithTag(control);assertNotNull(control,button);
                    Rect visible=screenBounds(button);assertNotNull("Visible control "+control,visible);
                    assertTrue("Control must be clickable",button.isClickable());
                    float x=Math.max(visible.left+8*dpi,Math.min(left,visible.right-8*dpi)),y=visible.centerY();
                    assertTrue("Control lies inside safe reader area: "+control,y>=top&&y<=bottom);
                    int slop=android.view.ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
                    assertTrue("Reader control drag exits the original control",
                        right>visible.right+slop);
                    from=new float[]{x,y};to=new float[]{right,y};
                }else if(vertical){
                    from=new float[]{(left+right)/2f,top+(bottom-top)*.78f};
                    to=new float[]{from[0],top+(bottom-top)*.24f};
                }else{
                    TextView t=visiblePrayerParagraph((ScrollView)v);Rect bounds=screenBounds(t);
                    assertTrue(t.isTextSelectable());assertNotNull(bounds);
                    float y=(Math.max(top,bounds.top)+Math.min(bottom,bounds.bottom))/2f;
                    from=new float[]{direction>0?left:right,y};
                    to=new float[]{direction>0?right:left,y};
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
    private static ViewAction dragInsideButton(){
        return new ViewAction(){
            public Matcher<View> getConstraints(){return allOf(isClickable(),isDisplayed());}
            public String getDescription(){return "Drag within a single button without activating it";}
            public void perform(UiController ui,View v){
                Rect r=screenBounds(v);assertNotNull(r);
                float d=v.getResources().getDisplayMetrics().density;
                assertTrue(r.width()>=48*d&&r.height()>=48*d);
                float[] from={r.left+6*d,r.centerY()},to={r.right-6*d,r.centerY()};
                int slop=android.view.ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
                assertTrue(to[0]-from[0]>2*slop);
                assertEquals(Swipe.Status.SUCCESS,Swipe.FAST.sendSwipe(ui,from,to,Press.FINGER.describePrecision()));
                ui.loopMainThreadUntilIdle();
            }
        };
    }
    private static void revealControl(ScrollView scroll,String tag){
        View control=scroll.findViewWithTag(tag);assertNotNull(control);
        Rect bounds=new Rect();control.getDrawingRect(bounds);scroll.offsetDescendantRectToMyCoords(control,bounds);
        int gap=Math.round(16*scroll.getResources().getDisplayMetrics().density);
        scroll.scrollTo(0,Math.max(1,bounds.top-scroll.getPaddingTop()-gap));
    }
    private static void revealPrayerBody(ScrollView scroll){
        LinearLayout body=scroll.findViewWithTag("prayer_text");assertNotNull(body);
        Rect bounds=new Rect();body.getDrawingRect(bounds);scroll.offsetDescendantRectToMyCoords(body,bounds);
        scroll.scrollTo(0,Math.max(0,bounds.top-scroll.getPaddingTop()));
    }
    private static void trackSelection(View view,ActionMode[] active){
        if(view instanceof TextView&&((TextView)view).isTextSelectable()){
            ((TextView)view).setCustomSelectionActionModeCallback(new ActionMode.Callback(){
                public boolean onCreateActionMode(ActionMode mode,Menu menu){active[0]=mode;return true;}
                public boolean onPrepareActionMode(ActionMode mode,Menu menu){return false;}
                public boolean onActionItemClicked(ActionMode mode,MenuItem item){return false;}
                public void onDestroyActionMode(ActionMode mode){if(active[0]==mode)active[0]=null;}
            });
        }
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;
            for(int i=0;i<g.getChildCount();i++)trackSelection(g.getChildAt(i),active);}
    }
    private static void clearSelection(View view){
        if(view instanceof TextView){TextView t=(TextView)view;
            if(t.isTextSelectable()){
                if(t.getText() instanceof Spannable)Selection.removeSelection((Spannable)t.getText());
                t.clearFocus();}}
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;
            for(int i=0;i<g.getChildCount();i++)clearSelection(g.getChildAt(i));}
    }
    private static boolean selectedText(View view){
        if(view instanceof TextView&&((TextView)view).isTextSelectable()&&((TextView)view).hasSelection())return true;
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;
            for(int i=0;i<g.getChildCount();i++)if(selectedText(g.getChildAt(i)))return true;}
        return false;
    }
    private static void finishSelection(ScrollView scroll,ActionMode[] active){
        // Clear the framework toolbar too, not just Spannable marks while
        // Android's selection editor may still own the next touch.
        if(active[0]!=null)active[0].finish();
        assertNull("Native selection mode was dismissed",active[0]);
        clearSelection(scroll);
        assertFalse("No prayer title/body text remains selected",selectedText(scroll));
    }
    private static void assertClosed(MainActivity a,String id,String section,String category,String appLanguage){
        assertEquals(MainActivity.Screen.PRAYERBOOK,a.screen);
        assertFalse("Back returns to individual prayer choices",a.prayerBook.reading());
        assertEquals(id,a.prayerBook.selected);assertEquals(category,a.prayerBook.category);assertEquals("uk",a.prayerBook.language);
        assertEquals(appLanguage,ChurchDate.language.getLanguage());
        View root=a.getWindow().getDecorView();
        assertNotNull(root.findViewWithTag("prayerbook_sections"));
        assertNotNull(root.findViewWithTag("prayer_section_"+section));
        assertNull(root.findViewWithTag("prayer_share"));
    }
    @Test public void horizontalTurnsPreserveCategoryAndSelectionOrScrollCannotTurnReader(){
        final String[] previous={""},next={""};
        final String[] priorLanguage={null},selected={""},section={""},category={""},appLanguage={""};
        final boolean[] hadLanguage={false},hadFont={false};final int[] before={0},priorFont={18};
        final ActionMode[] activeSelection={null};
        Instrumentation instrumentation=InstrumentationRegistry.getInstrumentation();
        // Block only the actual chooser activity; assert exact launches so
        // a spurious activation is a control regression, not an unrelated
        // Espresso NoActivityResumed failure on the next interaction.
        Instrumentation.ActivityMonitor chooser=instrumentation.addMonitor(
            new IntentFilter(Intent.ACTION_CHOOSER),
            new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null),true);
        try{
            rule.getScenario().onActivity(a->{
                priorLanguage[0]=a.prayerBook.language;hadLanguage[0]=a.prefs.contains(PrayerBookState.LANGUAGE_KEY);
                priorFont[0]=a.prayerBook.font;hadFont[0]=a.prefs.contains(PrayerBookState.FONT_KEY);
                appLanguage[0]=ChurchDate.language.getLanguage();
                a.navigate(MainActivity.Screen.PRAYERBOOK);a.prayerBook.showGroups();a.render();a.setPrayerLanguage("uk");
                try{
                    PrayerBookCorpus book=PrayerBookCorpus.load(a);PrayerBookTranslit trans=PrayerBookTranslit.load(a,book);
                    PrayerBookSections sections=PrayerBookSections.load(a,book,trans,PrayerBookPresentation.load(a,book,trans));
                    int longest=0;
                    for(PrayerBookCorpus.Prayer p:book.prayers){
                        java.util.List<PrayerBookSections.Section> parts=sections.sections(p.id,"uk");
                        if(parts.size()<2)continue;
                        for(int i=1;i+1<parts.size();i++){
                            PrayerBookSections.Section part=parts.get(i);
                            int length=0;for(PrayerBookCorpus.Block block:part.blocks)length+=block.text.length();
                            if(length>longest){longest=length;selected[0]=p.id;section[0]=part.id;category[0]=p.category;
                                previous[0]=parts.get(i-1).id;next[0]=parts.get(i+1).id;}
                        }
                    }
                    assertTrue("A complete individual prayer can scroll",longest>2000);
                }catch(Exception e){throw new AssertionError(e);}
                a.openPrayerCategory(category[0]);a.openPrayer(selected[0]);a.openPrayerSection(section[0]);
                a.setPrayerFont(20);
            });
            idle();android.os.SystemClock.sleep(250);idle();
            // First prove the positive path on a pristine reader, before
            // any native selection toolbar or fling can own the next gesture.
            rule.getScenario().onActivity(a->{ScrollView scroll=reader(a);
                revealPrayerBody(scroll);assertFalse(selectedText(scroll));});
            idle();
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,false));
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);
                assertEquals(previous[0],a.prayerBook.section);
                assertEquals(0,reader(a).getScrollY());
                assertTrue(reader(a).findViewWithTag("prayer_next").performClick());
                assertEquals(section[0],a.prayerBook.section);
            });
            androidx.test.espresso.Espresso.pressBack();
            rule.getScenario().onActivity(a->assertClosed(a,selected[0],section[0],category[0],appLanguage[0]));
            // Reopen the same prayer to exercise every negative guard.
            rule.getScenario().onActivity(a->a.openPrayerSection(section[0]));
            idle();android.os.SystemClock.sleep(250);idle();
            // Even a drag ending inside the same, inactive language control must not select it.
            onView(withTagValue(is("prayer_language_en"))).perform(dragInsideButton());
            rule.getScenario().onActivity(a->{
                assertEquals("uk",a.prayerBook.language);
                assertEquals(selected[0]+":"+section[0],a.prayerBook.readerKey());
            });
            // Crossing language controls must not turn the page either.
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,true));
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);assertEquals("uk",a.prayerBook.language);
                ScrollView scroll=reader(a);
                // Verify a scrolled font-control drag too. The Share button
                // now lives only in the pinned chrome, not in the body.
                revealControl(scroll,"prayer_font_minus");
                assertTrue("The control is on a scrolled reader",scroll.getScrollY()>0);
                assertNull(scroll.findViewWithTag("prayer_share"));
            });
            idle();
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,"prayer_font_minus",false));
            rule.getScenario().onActivity(a->{
                assertEquals("The scrolled font control owns its drag",section[0],a.prayerBook.section);
                assertEquals(20,a.prayerBook.font);revealPrayerBody(reader(a));
            });
            idle();
            onView(withTagValue(is("prayer_share"))).perform(dragInsideButton());
            idle();
            assertEquals("Dragging the pinned Share icon cannot launch its chooser",0,chooser.getHits());
            rule.getScenario().onActivity(a->assertEquals(section[0],a.prayerBook.section));
            onView(withTagValue(is("prayer_share"))).perform(click());
            idle();
            assertEquals("A real Share tap launches exactly one chooser",1,chooser.getHits());
            rule.getScenario().onActivity(a->{
                assertEquals(section[0],a.prayerBook.section);
                ScrollView scroll=reader(a);revealPrayerBody(scroll);trackSelection(scroll,activeSelection);
            });
            idle();
            rule.getScenario().onActivity(a->{ScrollView scroll=reader(a);assertTrue(scroll.canScrollVertically(1));before[0]=scroll.getScrollY();});
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,true,false));
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);assertTrue("Vertical pan scrolls content",reader(a).getScrollY()>before[0]);
            });
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(-1,false,false));
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);
                assertEquals(next[0],a.prayerBook.section);
                assertEquals(0,reader(a).getScrollY());
                assertTrue(reader(a).findViewWithTag("prayer_previous").performClick());
                assertEquals(section[0],a.prayerBook.section);
            });
            idle();
            rule.getScenario().onActivity(a->{revealPrayerBody(reader(a));trackSelection(reader(a),activeSelection);});
            idle();
            rule.getScenario().onActivity(a->{
                assertEquals(selected[0],a.prayerBook.selected);
                ScrollView scroll=reader(a);
                TextView text=visiblePrayerParagraph(scroll);assertTrue(text.isTextSelectable());
                assertTrue(text.getText() instanceof Spannable);
                Selection.setSelection((Spannable)text.getText(),0,Math.min(4,text.length()));
                assertTrue(text.hasSelection());
            });
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,false));
            rule.getScenario().onActivity(a->{
                assertEquals("Active selection owns the gesture",selected[0]+":"+section[0],a.prayerBook.readerKey());
                ScrollView scroll=reader(a);finishSelection(scroll,activeSelection);revealPrayerBody(scroll);
            });
            idle();
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,false,true));
            rule.getScenario().onActivity(a->{
                assertEquals("A stationary long press followed by a drag must not turn a page",selected[0]+":"+section[0],a.prayerBook.readerKey());
                ScrollView scroll=reader(a);finishSelection(scroll,activeSelection);revealPrayerBody(scroll);
            });
            // ActionMode.finish clears the selection immediately. The OS can
            // still have a separate selection-handle or toolbar window until
            // its dismissal and double-tap interval have elapsed. Do not
            // deliver the sole next swipe to a disappearing selection window.
            idle();
            android.os.SystemClock.sleep(android.view.ViewConfiguration.getDoubleTapTimeout()+120L);
            idle();
            rule.getScenario().onActivity(a->{
                assertTrue(reader(a).hasWindowFocus());
                assertNull(activeSelection[0]);
                assertFalse("The final gesture starts after native selection clearance",selectedText(reader(a)));
                revealPrayerBody(reader(a));
            });
            idle();
            onView(withTagValue(is("prayerbook_reader"))).perform(pan(1,false,false));
            rule.getScenario().onActivity(a->{
                assertEquals(previous[0],a.prayerBook.section);
                assertTrue(reader(a).findViewWithTag("prayer_center").performClick());
            });
            rule.getScenario().onActivity(a->assertClosed(a,selected[0],section[0],category[0],appLanguage[0]));
        }finally{
            instrumentation.removeMonitor(chooser);
            rule.getScenario().onActivity(a->{
                a.prayerBook.showGroups();a.navigate(MainActivity.Screen.DAY);
                if(priorLanguage[0]!=null)a.prayerBook.changeLanguage(a.prefs,priorLanguage[0]);
                a.prayerBook.changeFont(a.prefs,priorFont[0]);
                if(!hadLanguage[0])a.prefs.edit().remove(PrayerBookState.LANGUAGE_KEY).apply();
                if(!hadFont[0])a.prefs.edit().remove(PrayerBookState.FONT_KEY).apply();
            });
        }
    }

    @Test public void categoryBoundariesAreReversibleAndNeverWrap(){
        rule.getScenario().onActivity(a->{
            PrayerBookState state=a.prayerBook;
            boolean saved=a.prefs.contains(PrayerBookState.LANGUAGE_KEY);
            String language=state.language;
            try{
                a.navigate(MainActivity.Screen.PRAYERBOOK);a.setPrayerLanguage("uk");
                PrayerBookCorpus book=PrayerBookCorpus.load(a);
                PrayerBookTranslit letters=PrayerBookTranslit.load(a,book);
                PrayerBookSections sections=PrayerBookSections.load(a,book,letters,PrayerBookPresentation.load(a,book,letters));
                a.openPrayerCategory("morning");
                java.util.List<PrayerBookCorpus.Prayer> group=book.search("uk","morning","");
                String first=group.get(0).id,second=group.get(1).id;
                java.util.List<PrayerBookSections.Section> parts=sections.sections(first,"uk");
                a.openPrayer(first);a.openPrayerSection(parts.get(0).id);
                assertFalse(reader(a).findViewWithTag("prayer_previous").isEnabled());
                a.openPrayerSection(parts.get(parts.size()-1).id);
                String start=state.readerKey();
                View next=reader(a).findViewWithTag("prayer_next");
                assertTrue(next.isEnabled());assertTrue(next.performClick());
                assertEquals(second+":"+sections.sections(second,"uk").get(0).id,state.readerKey());
                assertTrue(reader(a).findViewWithTag("prayer_previous").performClick());
                assertEquals(start,state.readerKey());
                a.openPrayer(group.get(group.size()-1).id);
                parts=sections.sections(state.selected,"uk");
                a.openPrayerSection(parts.get(parts.size()-1).id);
                assertFalse(reader(a).findViewWithTag("prayer_next").isEnabled());
                assertEquals("morning",state.category);
            }catch(Exception failure){throw new AssertionError(failure);}
            finally{
                state.showGroups();a.navigate(MainActivity.Screen.DAY);
                state.changeLanguage(a.prefs,language);
                if(!saved)a.prefs.edit().remove(PrayerBookState.LANGUAGE_KEY).apply();
            }
        });
    }
}
