package com.shlemko.upckpcalendar;
import android.app.Dialog;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class IconViewerTest {
    @Rule public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);
    private View findArt(View view, String title) {
        if (title.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++) {
                View found=findArt(group.getChildAt(i),title);
                if(found!=null)return found;
            }
        }
        return null;
    }
    @Test public void tapKeepsIconViewerOpen() {
        rule.getScenario().onActivity(a -> {
            a.selectDay(CalendarMath.gregorianToJdn(2026,4,12));
            Artwork.Work work=Artwork.forDate(a,a.date);
            assertNotNull(work);
            Dialog dialog=IconViewer.open(a,work);
            assertTrue(dialog.isShowing());
            View art=findArt(dialog.getWindow().getDecorView(),Artwork.title(work));
            assertNotNull(art);
            long time=SystemClock.uptimeMillis();
            MotionEvent down=MotionEvent.obtain(time,time,MotionEvent.ACTION_DOWN,10,10,0);
            MotionEvent up=MotionEvent.obtain(time,time+60,MotionEvent.ACTION_UP,10,10,0);
            try {art.dispatchTouchEvent(down);art.dispatchTouchEvent(up);}
            finally {down.recycle();up.recycle();}
            assertTrue(dialog.isShowing());
            dialog.dismiss();
            assertFalse(dialog.isShowing());
        });
    }
    @Test public void feastImageHasNoOverlay() {
        rule.getScenario().onActivity(a -> {
            a.prefs.edit().putBoolean("show_icons",true).putInt("calendar_style",0).commit();
            a.selectDay(CalendarMath.gregorianToJdn(2026,12,4));
            Artwork.Work work=Artwork.forDate(a,a.date);
            assertNotNull(work);
        });
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        rule.getScenario().onActivity(a->{
            Artwork.Work work=Artwork.forDate(a,a.date);
            View preview=findArt(a.getWindow().getDecorView(),a.getString(R.string.open_icon,Artwork.title(work)));
            assertTrue(preview instanceof android.widget.FrameLayout);
            assertTrue(preview.isClickable());
            assertEquals(1,((ViewGroup)preview).getChildCount());
            assertTrue(((ViewGroup)preview).getChildAt(0) instanceof android.widget.ImageView);
        });
    }
    @Test public void defaultCalendarStyleIsJulian() {
        assertEquals(CalendarStyle.JULIAN, CalendarStyle.of(0));
        assertEquals(CalendarStyle.JULIAN, CalendarStyle.of(-1));
    }
}
