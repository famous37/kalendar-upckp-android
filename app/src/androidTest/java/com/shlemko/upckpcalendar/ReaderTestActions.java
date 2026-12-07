package com.shlemko.upckpcalendar;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewParent;
import android.widget.ScrollView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import org.hamcrest.Matcher;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;

final class ReaderTestActions {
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
