package com.shlemko.upckpcalendar;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class IconViewer {
    static Dialog open(MainActivity a, Artwork.Work work) {
        CalendarUi ui = a.ui;
        Dialog dialog = new Dialog(a,ui.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        LinearLayout root = ui.column();
        root.setBackgroundColor(ui.bg);
        root.addView(ui.dialogHeader(Artwork.title(work),a.getString(R.string.close),dialog::dismiss));
        ui.rule(root);
        ZoomArt art = new ZoomArt(a);
        art.setContentDescription(Artwork.title(work));
        art.setBackgroundColor(ui.dark?0xff100e10:ui.surface);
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
        bottom.addView(ui.icon(R.drawable.ic_minus,ui.accent,a.getString(R.string.zoom_out),() -> art.zoom(1f/1.5f)),ui.box(48,48));
        bottom.addView(ui.icon(R.drawable.ic_plus,ui.accent,a.getString(R.string.zoom_in),() -> art.zoom(1.5f)),ui.box(48,48));
        bottom.addView(ui.icon(R.drawable.ic_expand,ui.accent,en?"Fit to screen":"Вписати в екран",art::reset),ui.box(TOUCH,TOUCH));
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
        Artwork.load(art,work,true,()->{
            loading.setVisibility(View.GONE);
            if(art.getDrawable()==null){
                TextView error=ui.text(en?"Image unavailable":"Зображення недоступне",CONTROL_SP,ui.muted);
                error.setGravity(Gravity.CENTER);
                artworkFrame.addView(error,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.CENTER));
            }
        });
        return dialog;
    }
    static void showDetails(MainActivity a,Artwork.Work work){
        boolean en=ChurchDate.language.getLanguage().equals("en");
        LinearLayout body=a.ui.page();
        TextView credit=a.ui.text(Artwork.credit(work),CalendarUi.CONTROL_SP,a.ui.ink);
        credit.setTextIsSelectable(true);body.addView(credit);
        if(!work.changes.isEmpty() && work.licenseUrl.startsWith("https://creativecommons.org/licenses/")){
            String change=work.changes.toLowerCase(java.util.Locale.ROOT).contains("кадрування")
                ? (en?"Image cropped and adapted for this edition.":"Зображення кадровано й адаптовано для цього видання.")
                : (en?"Image adapted for this edition.":"Зображення адаптовано для цього видання.");
            a.ui.above(body,a.ui.body(change,a.ui.muted),8);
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
        private boolean multiTouch,tap;
        private float tapX,tapY;
        ZoomArt(Context context) {
            super(context);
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
                @Override public boolean onSingleTapUp(MotionEvent e){tap=true;return true;}
                // The first tap has already toggled zoom. Consume the second
                // of a double-tap without immediately undoing the first.
                @Override public boolean onDoubleTap(MotionEvent e){return true;}
                @Override public boolean onScroll(MotionEvent e,MotionEvent end,float x,float y) {
                    if (!multiTouch && !pinch.isInProgress()) {dx-=x; dy-=y; place();}
                    return true;
                }
            });
        }
        void zoom(float by) {scaleAt(by,getWidth()/2f,getHeight()/2f);}
        void reset(){factor=1f;dx=dy=0f;place();}
        private void scaleAt(float by,float x,float y) {
            if(getDrawable()==null||!Float.isFinite(by)||by<=0)return;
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
            tap=false;
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN) multiTouch=false;
            if(e.getPointerCount()>1) multiTouch=true;
            pinch.onTouchEvent(e);
            if(multiTouch){
                if(e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN){
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                    drag.onTouchEvent(cancel);cancel.recycle();
                }
            }else{
                drag.onTouchEvent(e);
                if(e.getActionMasked()==MotionEvent.ACTION_UP&&tap){
                    tapX=e.getX();tapY=e.getY();
                    performClick();
                    tap=false;
                }
            }
            return true;
        }
        @Override public boolean performClick(){
            if(getDrawable()==null)return super.performClick();
            if(factor>1.01f)reset();
            else scaleAt(2f,tap?tapX:getWidth()/2f,tap?tapY:getHeight()/2f);
            super.performClick();
            return true;
        }
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo node){
            super.onInitializeAccessibilityNodeInfo(node);
            node.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
            if(getDrawable()==null){
                node.setClickable(false);
                return;
            }
            boolean en=ChurchDate.language.getLanguage().equals("en");
            String current=(en?"Zoom ":"Масштаб ")+Math.round(factor*100)+"%";
            if(android.os.Build.VERSION.SDK_INT>=30)node.setStateDescription(current);
            else node.setContentDescription(getContentDescription()+" · "+current);
            String action=factor>1.01f?(en?"Fit to screen":"Вписати в екран"):getContext().getString(R.string.zoom_in);
            node.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK.getId(),action));
        }
        @Override public boolean onKeyDown(int code,KeyEvent event){
            if(getDrawable()==null||event.isCtrlPressed()||event.isAltPressed()||event.isMetaPressed())return super.onKeyDown(code,event);
            float oldX=dx,oldY=dy;
            switch(code){
                case KeyEvent.KEYCODE_PLUS:case KeyEvent.KEYCODE_EQUALS:case KeyEvent.KEYCODE_NUMPAD_ADD:zoom(1.5f);return true;
                case KeyEvent.KEYCODE_MINUS:case KeyEvent.KEYCODE_NUMPAD_SUBTRACT:zoom(1f/1.5f);return true;
                case KeyEvent.KEYCODE_0:case KeyEvent.KEYCODE_NUMPAD_0:reset();return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:dx+=getWidth()/5f;break;
                case KeyEvent.KEYCODE_DPAD_RIGHT:dx-=getWidth()/5f;break;
                case KeyEvent.KEYCODE_DPAD_UP:dy+=getHeight()/5f;break;
                case KeyEvent.KEYCODE_DPAD_DOWN:dy-=getHeight()/5f;break;
                default:return super.onKeyDown(code,event);
            }
            place();
            return dx!=oldX||dy!=oldY||super.onKeyDown(code,event);
        }
    }
}
