package com.shlemko.upckpcalendar;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DialogEdgeToEdgeTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private Dialog window;
    private View content;
    private EditText editor;

    private void settle(){
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        SystemClock.sleep(350);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }
    private void close(){
        rule.getScenario().onActivity(a->{if(window!=null)window.dismiss();});
    }
    private static View tagged(Window w,String tag){
        View v=w.getDecorView().findViewWithTag(tag);assertNotNull(tag,v);return v;
    }
    private static int top(View view){
        int[] xy=new int[2];view.getLocationInWindow(xy);return xy[1];
    }
    private static void scrim(View panel){
        assertTrue(panel.getBackground() instanceof GradientDrawable);
        int[] colors=((GradientDrawable)panel.getBackground()).getColors();
        assertNotNull(colors);
        boolean translucent=false;
        for(int color:colors)if(Color.alpha(color)<255)translucent=true;
        assertTrue("translucent chrome",translucent);
        assertTrue("chrome prevents taps on content concealed under it",panel.isClickable());
    }
    private static void shell(Window w,View root,View upper,View lower,View content){
        assertTrue(upper.getParent() instanceof GlassFrame);
        assertSame(upper.getParent(),lower.getParent());
        assertSame(content.getParent(),upper.getParent());
        assertTrue(top(content)<=top(upper));
        assertTrue(top(content)+content.getHeight()>=top(lower)+lower.getHeight());
        scrim(upper);scrim(lower);
        if(Build.VERSION.SDK_INT<35){
            assertEquals(Color.TRANSPARENT,w.getStatusBarColor());
            if(Build.VERSION.SDK_INT>=26)assertEquals(Color.TRANSPARENT,w.getNavigationBarColor());
        }
        if(Build.VERSION.SDK_INT>=29){
            assertFalse(w.isStatusBarContrastEnforced());assertFalse(w.isNavigationBarContrastEnforced());
        }
        if(Build.VERSION.SDK_INT>=30){
            assertEquals(0,root.getPaddingTop());assertEquals(0,root.getPaddingBottom());
            WindowInsets insets=root.getRootWindowInsets();assertNotNull(insets);
            Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            assertEquals(bars.top,upper.getPaddingTop());assertEquals(bars.bottom,lower.getPaddingBottom());
        }
    }
    @Test public void readerChromeIncludesSystemBarsAndBothEndsStayReadable(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(context);
        int prior=prefs.getInt("theme",0);
        try{
            for(int theme:new int[]{1,2}){
                prefs.edit().putInt("theme",theme).commit();rule.getScenario().recreate();
                rule.getScenario().onActivity(a->{
                    LinearLayout page=a.ui.page();
                    for(int i=0;i<80;i++)page.addView(a.ui.reading("Life paragraph "+i,CalendarUi.READING_SP,a.ui.ink));
                    ScrollView scroll=a.ui.scroll(page);content=scroll;
                    CalendarDialog dialog=new CalendarDialog(a,"Life of the saint",scroll);
                    dialog.show();window=dialog.dialog;
                });
                settle();
                rule.getScenario().onActivity(a->{
                    Window w=window.getWindow();
                    View root=tagged(w,"calendar_dialog_root"),upper=tagged(w,"calendar_dialog_header"),
                        lower=tagged(w,"calendar_dialog_footer");
                    shell(w,root,upper,lower,content);
                    ScrollView scroll=(ScrollView)content;
                    assertFalse(scroll.getClipToPadding());
                    assertEquals(upper.getHeight(),scroll.getPaddingTop());
                    assertEquals(lower.getHeight(),scroll.getPaddingBottom());
                    assertTrue(lower.getHeight()>=a.ui.dp(16));
                    scroll.scrollTo(0,a.ui.dp(260));
                    assertTrue(scroll.getScrollY()>scroll.getPaddingTop());
                    assertTrue(scroll.canScrollVertically(1));
                    scroll.scrollTo(0,scroll.getChildAt(0).getHeight()+scroll.getPaddingTop()+scroll.getPaddingBottom());
                    assertFalse(scroll.canScrollVertically(1));
                    assertTrue(scroll.getChildAt(0).getBottom()-scroll.getScrollY()<=scroll.getHeight()-lower.getHeight());
                });
                close();
            }
        }finally{close();prefs.edit().putInt("theme",prior).commit();}
    }
    @Test public void galleryListAndNestedFormUseSameChrome(){
        try{
            rule.getScenario().onActivity(a->{
                ListView list=new ListView(a);
                String[] items=new String[80];java.util.Arrays.fill(items,"Artwork row");
                list.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_list_item_1,items));
                content=list;
                CalendarDialog dlg=new CalendarDialog(a,"Gallery",list);
                dlg.action("Compare",()->{});dlg.show();window=dlg.dialog;
            });
            settle();
            rule.getScenario().onActivity(a->{
                Window w=window.getWindow();View root=tagged(w,"calendar_dialog_root"),
                    upper=tagged(w,"calendar_dialog_header"),lower=tagged(w,"calendar_dialog_footer");
                shell(w,root,upper,lower,content);
                assertFalse(((ListView)content).getClipToPadding());
                assertEquals(upper.getHeight(),content.getPaddingTop());
                assertEquals(lower.getHeight(),content.getPaddingBottom());
                assertTrue(((ListView)content).canScrollVertically(1));
            });
            close();
            rule.getScenario().onActivity(a->{
                LinearLayout form=a.ui.column();
                editor=a.ui.field();form.addView(editor,a.ui.box(CalendarUi.MATCH,CalendarUi.WRAP));
                LinearLayout results=a.ui.page();
                for(int i=0;i<80;i++)results.addView(a.ui.text("Result "+i,16,a.ui.ink));
                form.addView(a.ui.scroll(results),new LinearLayout.LayoutParams(CalendarUi.MATCH,0,1));
                content=form;
                CalendarDialog dlg=new CalendarDialog(a,"Form",form);
                dlg.action("Save",()->{});dlg.show();window=dlg.dialog;
            });
            settle();
            rule.getScenario().onActivity(a->{
                Window w=window.getWindow();View root=tagged(w,"calendar_dialog_root"),
                    upper=tagged(w,"calendar_dialog_header"),lower=tagged(w,"calendar_dialog_footer");
                shell(w,root,upper,lower,content);
                assertTrue(top(editor)>=top(upper)+upper.getHeight());
                assertEquals(upper.getHeight(),content.getPaddingTop());
                assertEquals(lower.getHeight(),content.getPaddingBottom());
            });
        }finally{close();}
    }
    @Test public void keyboardInsetsKeepEditorAndActionsClearOfChrome(){
        org.junit.Assume.assumeTrue(Build.VERSION.SDK_INT>=30);
        try{
            rule.getScenario().onActivity(a->{
                LinearLayout page=a.ui.page();
                editor=a.ui.field();editor.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                page.addView(editor,a.ui.box(CalendarUi.MATCH,CalendarUi.WRAP));
                for(int i=0;i<30;i++)page.addView(a.ui.text("Form row "+i,16,a.ui.ink));
                ScrollView scroll=a.ui.scroll(page);content=scroll;
                CalendarDialog dlg=new CalendarDialog(a,"Numeric form",scroll);
                dlg.action("Save",()->{});dlg.secondaryAction("Preview",()->{});
                dlg.show();window=dlg.dialog;
            });
            settle();
            rule.getScenario().onActivity(a->{
                editor.requestFocus();
                editor.post(()->((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE))
                    .showSoftInput(editor,InputMethodManager.SHOW_IMPLICIT));
            });
            final boolean[] shown={false};
            long limit=SystemClock.uptimeMillis()+3500;
            do{
                settle();
                rule.getScenario().onActivity(a->{
                    WindowInsets i=editor.getRootWindowInsets();
                    shown[0]=i!=null&&i.isVisible(WindowInsets.Type.ime());
                });
            }while(!shown[0]&&SystemClock.uptimeMillis()<limit);
            org.junit.Assume.assumeTrue("No software keyboard on this test device",shown[0]);
            rule.getScenario().onActivity(a->{
                Window w=window.getWindow();View root=tagged(w,"calendar_dialog_root"),
                    upper=tagged(w,"calendar_dialog_header"),lower=tagged(w,"calendar_dialog_footer");
                int ime=root.getRootWindowInsets().getInsets(WindowInsets.Type.ime()).bottom;
                assertTrue(ime>0);assertEquals(ime,root.getPaddingBottom());
                assertEquals(0,root.getPaddingTop());assertEquals(0,lower.getPaddingBottom());
                assertTrue(top(lower)+lower.getHeight()<=top(root)+root.getHeight()-ime);
                assertTrue(top(editor)>=top(upper)+upper.getHeight());
                assertTrue(top(editor)+editor.getHeight()<=top(lower));
                assertTrue(editor.hasFocus());
                ((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);
            });
            long clear=SystemClock.uptimeMillis()+3500;boolean[] hidden={false};
            do{
                settle();rule.getScenario().onActivity(a->{
                    WindowInsets i=editor.getRootWindowInsets();
                    hidden[0]=i!=null&&!i.isVisible(WindowInsets.Type.ime());
                });
            }while(!hidden[0]&&SystemClock.uptimeMillis()<clear);
            assertTrue(hidden[0]);
            rule.getScenario().onActivity(a->{
                Window w=window.getWindow();View root=tagged(w,"calendar_dialog_root"),
                    upper=tagged(w,"calendar_dialog_header"),lower=tagged(w,"calendar_dialog_footer");
                shell(w,root,upper,lower,content);
                assertTrue(upper.getHeight()>upper.getPaddingTop());
            });
        }finally{close();}
    }
    @Test public void calculatorsUseOneMeasuredGlassViewportAndNeverHideFirstResult(){
        try {
            for(boolean comparison:new boolean[]{false,true}){
                rule.getScenario().onActivity(a->{
                    CalendarDialog dlg=comparison?CalendarComparison.open(a,2027):FeastCalculator.open(a,2027);
                    window=dlg.dialog;
                });
                settle();
                rule.getScenario().onActivity(a->{
                    Window w=window.getWindow();
                    View root=tagged(w,"calendar_dialog_root"),upper=tagged(w,"calendar_dialog_header"),
                        lower=tagged(w,"calendar_dialog_footer");
                    String prefix=comparison?"comparison":"feast";
                    ScrollView scroll=(ScrollView)tagged(w,prefix+"_scroll");
                    View controls=tagged(w,prefix+"_controls");
                    ViewGroup results=(ViewGroup)tagged(w,prefix+"_results");
                    shell(w,root,upper,lower,scroll);
                    assertFalse(scroll.getClipToPadding());
                    assertEquals(upper.getHeight(),scroll.getPaddingTop());
                    assertEquals(lower.getHeight(),scroll.getPaddingBottom());
                    assertTrue(top(results.getChildAt(0))>=top(upper)+upper.getHeight());
                    if(CalendarDialog.canPinControls(a.getResources().getConfiguration())){
                        assertSame(upper,controls.getParent());
                        int position=top(controls);
                        scroll.scrollTo(0,a.ui.dp(260));
                        assertTrue(scroll.getScrollY()>0);
                        assertEquals(position,top(controls));
                    }else{
                        assertSame(scroll.getChildAt(0),controls.getParent());
                    }
                    assertTrue(scroll.canScrollVertically(1));
                    scroll.scrollTo(0,scroll.getChildAt(0).getHeight()+scroll.getPaddingBottom());
                    assertFalse(scroll.canScrollVertically(1));
                    assertTrue(top(results.getChildAt(results.getChildCount()-1))
                        +results.getChildAt(results.getChildCount()-1).getHeight()<=top(lower));
                    scroll.scrollTo(0,0);
                    assertTrue(top(results.getChildAt(0))>=top(upper)+upper.getHeight());
                });
                close();
            }
        }finally{close();}
    }
    @Test public void controlsScrollAtLargeTypeAndShortHeight(){
        android.content.res.Configuration config=new android.content.res.Configuration();
        config.screenWidthDp=390;config.screenHeightDp=800;config.fontScale=1f;
        assertTrue(CalendarDialog.canPinControls(config));
        config.fontScale=1.6f;assertFalse(CalendarDialog.canPinControls(config));
        config.fontScale=1f;config.screenHeightDp=400;assertFalse(CalendarDialog.canPinControls(config));
        config.screenHeightDp=800;config.screenWidthDp=320;assertFalse(CalendarDialog.canPinControls(config));
    }
    private static RectF mapped(ImageView image){
        RectF box=new RectF(0,0,image.getDrawable().getIntrinsicWidth(),image.getDrawable().getIntrinsicHeight());
        image.getImageMatrix().mapRect(box);
        box.offset(image.getPaddingLeft(),image.getPaddingTop());return box;
    }
    @Test public void iconFitsSafeViewportAndZoomsBehindSameChrome(){
        try{
            rule.getScenario().onActivity(a->{
                a.selectDay(CalendarMath.gregorianToJdn(2026,4,12));
                Artwork.Work work=Artwork.forDate(a,a.date);assertNotNull(work);
                window=IconViewer.open(a,work);
            });
            final boolean[] loaded={false};long limit=SystemClock.uptimeMillis()+8000;
            do{
                settle();
                rule.getScenario().onActivity(a->{
                    ViewGroup frame=(ViewGroup)tagged(window.getWindow(),"icon_viewer_artwork");
                    loaded[0]=((ImageView)frame.getChildAt(0)).getDrawable()!=null;
                });
            }while(!loaded[0]&&SystemClock.uptimeMillis()<limit);
            assertTrue("Artwork did not load",loaded[0]);
            rule.getScenario().onActivity(a->{
                Window w=window.getWindow();View root=tagged(w,"icon_viewer_root"),
                    upper=tagged(w,"icon_viewer_header"),lower=tagged(w,"icon_viewer_footer");
                ViewGroup frame=(ViewGroup)tagged(w,"icon_viewer_artwork");
                shell(w,root,upper,lower,frame);
                ImageView image=(ImageView)frame.getChildAt(0);
                assertEquals(upper.getHeight(),image.getPaddingTop());
                assertEquals(lower.getHeight(),image.getPaddingBottom());
                RectF fit=mapped(image);
                int safeTop=image.getPaddingTop(),safeBottom=image.getHeight()-image.getPaddingBottom();
                assertTrue(fit.top>=safeTop-1&&fit.bottom<=safeBottom+1);
                assertTrue(fit.left>=-1&&fit.right<=image.getWidth()+1);
                assertTrue(Math.abs(fit.width()-image.getWidth())<=1||Math.abs(fit.height()-(safeBottom-safeTop))<=1);
                image.performClick();
                RectF zoomed=mapped(image);
                assertEquals(fit.width()*2,zoomed.width(),1);
                assertEquals(fit.height()*2,zoomed.height(),1);
                assertTrue(zoomed.top<safeTop||zoomed.bottom>safeBottom||zoomed.width()>image.getWidth());
                image.performClick();RectF restored=mapped(image);
                assertEquals(fit.left,restored.left,1);assertEquals(fit.top,restored.top,1);
                assertEquals(fit.right,restored.right,1);assertEquals(fit.bottom,restored.bottom,1);
                assertTrue(window.isShowing());
            });
        }finally{close();}
    }
}
