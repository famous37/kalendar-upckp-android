package com.shlemko.upckpcalendar;

import android.graphics.Rect;
import android.widget.HorizontalScrollView;
import androidx.test.espresso.action.Press;
import androidx.test.espresso.action.Swipe;
import android.view.View;
import android.view.ViewParent;
import android.widget.ScrollView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import org.hamcrest.Matcher;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static org.hamcrest.Matchers.allOf;

final class ReaderTestActions {
    // An independent fixture date, runnable on Android 7 without java.time.
    static int civilJdn(int year,int month,int day){
        GregorianCalendar c=new GregorianCalendar(TimeZone.getTimeZone("UTC"),Locale.ROOT);
        c.clear();c.setLenient(false);c.set(year,month-1,day);
        return (int)(c.getTimeInMillis()/86400000L)+2440588;
    }
    static int civilToday(){
        Calendar c=new GregorianCalendar();
        return civilJdn(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
    }
    static ViewAction swipeVisibleRowLeft(){
        return new ViewAction(){
            public Matcher<View> getConstraints(){return allOf(isAssignableFrom(HorizontalScrollView.class),isDisplayed());}
            public String getDescription(){return "Swipe across the visible month rows";}
            public void perform(UiController controller,View view){
                Rect rect=new Rect();
                if(!view.getLocalVisibleRect(rect)||rect.width()<100||rect.height()<50)
                    throw new AssertionError("No usable visible month grid");
                int[] screen=new int[2];view.getLocationOnScreen(screen);
                float y=screen[1]+rect.centerY();
                float[] start={screen[0]+rect.left+rect.width()*.86f,y};
                float[] end={screen[0]+rect.left+rect.width()*.14f,y};
                if(Swipe.SLOW.sendSwipe(controller,start,end,Press.FINGER.describePrecision())!=Swipe.Status.SUCCESS)
                    throw new AssertionError("Could not inject the horizontal swipe");
                controller.loopMainThreadUntilIdle();
            }
        };
    }
    static ViewAction safeScrollTo(){
        return new ViewAction(){
            public Matcher<View> getConstraints(){return isAssignableFrom(View.class);}
            public String getDescription(){return "Scroll inside the unobscured content viewport";}
            public void perform(UiController controller,View view){
                ViewParent p=view.getParent();
                while(p!=null && !(p instanceof ScrollView) && !(p instanceof RecyclerView))p=p.getParent();
                if(!(p instanceof View))throw new AssertionError("Missing scrolling parent");
                View scroller=(View)p;
                Rect bounds=new Rect();view.getDrawingRect(bounds);
                ((android.view.ViewGroup)scroller).offsetDescendantRectToMyCoords(view,bounds);
                int top=scroller.getScrollY()+scroller.getPaddingTop();
                int bottom=scroller.getScrollY()+scroller.getHeight()-scroller.getPaddingBottom();
                int delta=bounds.bottom>bottom?bounds.bottom-bottom:bounds.top<top?bounds.top-top:0;
                if(delta!=0){
                    if(scroller instanceof RecyclerView)((RecyclerView)scroller).scrollBy(0,delta);
                    else scroller.scrollBy(0,delta);
                }
                controller.loopMainThreadUntilIdle();
            }
        };
    }
}
