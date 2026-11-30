package com.shlemko.upckpcalendar;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class IconViewer {
    static void open(MainActivity a, Artwork.Work work) {
        CalendarUi ui = a.ui;
        Dialog dialog = new Dialog(a,android.R.style.Theme_Material_NoActionBar);
        LinearLayout root = ui.column();
        root.setBackgroundColor(0xff100e10);
        LinearLayout top = ui.row();
        ui.pad(top, 12, 2, 6, 2);
        top.addView(ui.serif(Artwork.title(work),18,PAPER),ui.flex());
        top.addView(ui.icon(R.drawable.ic_close,PAPER,a.getString(R.string.close),dialog::dismiss),ui.box(48,48));
        root.addView(top);
        ZoomArt art = new ZoomArt(a);
        art.setContentDescription(Artwork.title(work));
        root.addView(art,new LinearLayout.LayoutParams(MATCH,0,1));
        LinearLayout bottom = ui.row();
        ui.pad(bottom,12,0,8,0);
        bottom.addView(ui.text(Artwork.credit(work),13,PAPER),ui.flex());
        bottom.addView(ui.icon(R.drawable.ic_minus,GOLD,a.getString(R.string.zoom_out),() -> art.zoom(.67f)),ui.box(48,48));
        bottom.addView(ui.icon(R.drawable.ic_plus,GOLD,a.getString(R.string.zoom_in),() -> art.zoom(1.5f)),ui.box(48,48));
        root.addView(bottom);
        dialog.setContentView(root);
        Window window = dialog.getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
            });
        }
        window.setStatusBarColor(android.graphics.Color.TRANSPARENT); window.setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        if(Build.VERSION.SDK_INT>=29){window.setNavigationBarContrastEnforced(false);window.setStatusBarContrastEnforced(false);}
        dialog.show();
        window.setLayout(MATCH,MATCH);
        Artwork.load(art,work,true);
    }
    private static final class ZoomArt extends ImageView {
        private final Matrix transform = new Matrix();
        private final ScaleGestureDetector pinch;
        private final GestureDetector drag;
        private float factor=1f, dx, dy;
        ZoomArt(Context context) {
            super(context);
            setScaleType(ScaleType.MATRIX);
            pinch = new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(ScaleGestureDetector d) {
                    scaleAt(d.getScaleFactor(),d.getFocusX(),d.getFocusY()); return true;
                }
            });
            drag = new GestureDetector(context,new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) {return true;}
                @Override public boolean onDoubleTap(MotionEvent e) {
                    scaleAt(factor>1f ? 1f/factor : 2.5f,e.getX(),e.getY()); return true;
                }
                @Override public boolean onScroll(MotionEvent e,MotionEvent end,float x,float y) {
                    if (!pinch.isInProgress()) {dx-=x; dy-=y; place();}
                    return true;
                }
            });
        }
        void zoom(float by) {scaleAt(by,getWidth()/2f,getHeight()/2f);}
        private void scaleAt(float by,float x,float y) {
            float next=Math.max(1f,Math.min(6f,factor*by)), ratio=next/factor;
            dx=(dx+getWidth()/2f-x)*ratio+x-getWidth()/2f;
            dy=(dy+getHeight()/2f-y)*ratio+y-getHeight()/2f;
            factor=next; place();
        }
        private void place() {
            Drawable image=getDrawable();
            if (image==null || getWidth()==0 || getHeight()==0 || transform==null) return;
            float w=image.getIntrinsicWidth(), h=image.getIntrinsicHeight();
            float scale=Math.min(getWidth()/w,getHeight()/h)*factor;
            float maxX=Math.max(0,(w*scale-getWidth())/2f), maxY=Math.max(0,(h*scale-getHeight())/2f);
            dx=Math.max(-maxX,Math.min(maxX,dx)); dy=Math.max(-maxY,Math.min(maxY,dy));
            transform.setScale(scale,scale);
            transform.postTranslate((getWidth()-w*scale)/2f+dx,(getHeight()-h*scale)/2f+dy);
            setImageMatrix(transform);
        }
        @Override public void setImageDrawable(Drawable d) {super.setImageDrawable(d); place();}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh) {super.onSizeChanged(w,h,ow,oh);place();}
        @Override public boolean onTouchEvent(MotionEvent e) {
            pinch.onTouchEvent(e); drag.onTouchEvent(e);
            if(e.getActionMasked()==MotionEvent.ACTION_UP)performClick();
            return true;
        }
        @Override public boolean performClick() {super.performClick();return true;}
    }
}
