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
    static Dialog open(MainActivity a, Artwork.Work work) {
        CalendarUi ui = a.ui;
        Dialog dialog = new Dialog(a,android.R.style.Theme_Material_NoActionBar);
        LinearLayout root = ui.column();
        root.setBackgroundColor(ui.bg);
        root.addView(ui.dialogHeader(Artwork.title(work),a.getString(R.string.close),dialog::dismiss));
        ui.rule(root);
        ZoomArt art = new ZoomArt(a, dialog::dismiss);
        art.setContentDescription(Artwork.title(work));
        art.setBackgroundColor(0xff100e10);
        FrameLayout artworkFrame=new FrameLayout(a);
        artworkFrame.addView(art,new FrameLayout.LayoutParams(MATCH,MATCH));
        ProgressBar loading=new ProgressBar(a);
        loading.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ui.accent));
        artworkFrame.addView(loading,new FrameLayout.LayoutParams(ui.dp(40),ui.dp(40),Gravity.CENTER));
        root.addView(artworkFrame,new LinearLayout.LayoutParams(MATCH,0,1));
        LinearLayout bottom = ui.row();
        ui.pad(bottom,12,0,8,0);
        boolean en=ChurchDate.language.getLanguage().equals("en");
        bottom.addView(ui.icon(R.drawable.ic_info,ui.accent,en?"About the icon":"Відомості про ікону",()->showDetails(a,work)),ui.box(48,48));
        bottom.addView(new View(a),new LinearLayout.LayoutParams(0,0,1));
        bottom.addView(ui.icon(R.drawable.ic_minus,ui.accent,a.getString(R.string.zoom_out),() -> art.zoom(.67f)),ui.box(48,48));
        bottom.addView(ui.icon(R.drawable.ic_plus,ui.accent,a.getString(R.string.zoom_in),() -> art.zoom(1.5f)),ui.box(48,48));
        ui.rule(root);root.addView(bottom);
        dialog.setContentView(root);
        Window window = dialog.getWindow();
        SystemBars.configure(window,ui.dark);
        SystemBars.listen(root,(left,topInset,right,bottomInset,keyboard)->
            root.setPadding(left,topInset,right,Math.max(bottomInset,keyboard)));
        dialog.show();
        window.setLayout(MATCH,MATCH);
        SystemBars.configure(window,ui.dark);
        root.requestApplyInsets();
        Artwork.load(art,work,true,()->loading.setVisibility(View.GONE));
        return dialog;
    }
    private static void showDetails(MainActivity a,Artwork.Work work){
        boolean en=ChurchDate.language.getLanguage().equals("en");
        LinearLayout body=a.ui.page();
        TextView credit=a.ui.reading(Artwork.credit(work),CalendarUi.READING_SP,a.ui.ink);
        credit.setTextIsSelectable(true);body.addView(credit);
        String changes=en?work.changesEn:work.changes;
        if(!changes.isEmpty()){
            TextView changeText=a.ui.reading((en?"Changes: ":"Зміни: ")+changes,CalendarUi.READING_SP,a.ui.ink);
            changeText.setTextIsSelectable(true);body.addView(changeText);
        }
        if(ExternalLinks.allowed(work.licenseUrl,true)){
            TextView license=a.ui.reading(work.licenseUrl,CalendarUi.READING_SP,a.ui.ink);
            license.setTextIsSelectable(true);body.addView(license);
        }
        CalendarDialog details=new CalendarDialog(a,Artwork.title(work),a.ui.scroll(body));
        details.action(en?"Source":"Джерело",()->ExternalLinks.open(a,work.source));
        if(ExternalLinks.allowed(work.licenseUrl,true))details.action(en?"License":"Ліцензія",()->ExternalLinks.open(a,work.licenseUrl));
        details.show();
    }
    private static final class ZoomArt extends ImageView {
        private final Matrix transform = new Matrix();
        private final ScaleGestureDetector pinch;
        private final GestureDetector drag;
        private float factor=1f, dx, dy;
        private boolean multiTouch;
        private final Runnable close;
        ZoomArt(Context context, Runnable close) {
            super(context);
            this.close=close;
            setClickable(true);
            setFocusable(true);
            setScaleType(ScaleType.MATRIX);
            pinch = new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(ScaleGestureDetector d) {
                    scaleAt(d.getScaleFactor(),d.getFocusX(),d.getFocusY()); return true;
                }
            });
            drag = new GestureDetector(context,new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) {return true;}
                @Override public boolean onSingleTapUp(MotionEvent e) {
                    if (!multiTouch && !pinch.isInProgress()) return performClick();
                    return true;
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
            if (w<=0 || h<=0) return;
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
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN) multiTouch=false;
            if(e.getPointerCount()>1) multiTouch=true;
            pinch.onTouchEvent(e); drag.onTouchEvent(e);
            return true;
        }
        @Override public boolean performClick() {super.performClick();close.run();return true;}
    }
}
