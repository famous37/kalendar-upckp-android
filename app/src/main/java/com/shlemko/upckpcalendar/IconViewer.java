package com.shlemko.upckpcalendar;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class IconViewer {
    static Dialog open(MainActivity a, Artwork.Work work) {
        CalendarUi ui = a.ui;
        Dialog dialog = new Dialog(a,ui.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root=ui.column();
        root.setTag("icon_viewer_root");
        root.setBackgroundColor(ui.bg);
        GlassFrame shell=new GlassFrame(a,ui.bg,0);
        root.addView(shell,new LinearLayout.LayoutParams(MATCH,0,1));
        LinearLayout header=ui.column();header.setTag("icon_viewer_header");
        header.addView(ui.dialogHeader(Artwork.title(work),a.getString(R.string.close),dialog::dismiss));
        ui.rule(header);
        ZoomArt art = new ZoomArt(a);
        art.setContentDescription(Artwork.title(work));
        art.setBackgroundColor(ui.dark?0xff100e10:ui.surface);
        // Fit and pan inside the unobscured area while permitting a zoomed
        // image to extend beneath the translucent controls (one GlassFrame).
        art.setCropToPadding(false);
        FrameLayout artworkFrame=new FrameLayout(a);
        artworkFrame.setTag("icon_viewer_artwork");
        artworkFrame.addView(art,new FrameLayout.LayoutParams(MATCH,MATCH));
        ProgressBar loading=new ProgressBar(a);
        loading.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ui.accent));
        artworkFrame.addView(loading,new FrameLayout.LayoutParams(ui.dp(40),ui.dp(40),Gravity.CENTER));
        shell.addView(artworkFrame,new FrameLayout.LayoutParams(MATCH,MATCH));
        LinearLayout footer=ui.column();footer.setTag("icon_viewer_footer");
        LinearLayout bottom = ui.row();
        ui.pad(bottom,12,0,8,0);
        boolean en=ChurchDate.language.getLanguage().equals("en");
        bottom.addView(ui.icon(R.drawable.ic_info,ui.accent,en?"About the icon":"Відомості про ікону",()->showDetails(a,work)),ui.box(48,48));
        bottom.addView(new View(a),new LinearLayout.LayoutParams(0,0,1));
        bottom.addView(ui.icon(R.drawable.ic_minus,ui.accent,a.getString(R.string.zoom_out),() -> art.zoom(1f/1.5f)),ui.box(48,48));
        bottom.addView(ui.icon(R.drawable.ic_plus,ui.accent,a.getString(R.string.zoom_in),() -> art.zoom(1.5f)),ui.box(48,48));
        bottom.addView(ui.icon(R.drawable.ic_expand,ui.accent,en?"Fit to screen":"Вписати в екран",art::reset),ui.box(TOUCH,TOUCH));
        ui.rule(footer);footer.addView(bottom,ui.box(MATCH,WRAP));
        CalendarDialog.blockChromeTouches(header);CalendarDialog.blockChromeTouches(footer);
        shell.panels(header,footer);
        shell.addView(header,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.TOP));
        shell.addView(footer,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.BOTTOM));
        Runnable viewport=()->{
            int top=header.getHeight(),low=footer.getHeight();
            art.viewport(top,low);
            // Loading and missing-image messages share the centre of the
            // safe reading area, without moving the image or chrome.
            for(int i=1;i<artworkFrame.getChildCount();i++)
                artworkFrame.getChildAt(i).setTranslationY((top-low)/2f);
        };
        shell.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->viewport.run());
        header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->viewport.run());
        footer.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->viewport.run());
        dialog.setContentView(root);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(ui.bg));
        window.setWindowAnimations(R.style.CalendarFullMotion);
        SystemBars.configure(window,ui.dark);
        SystemBars.listen(root,(left,topInset,right,bottomInset,keyboard)->{
            boolean edge=Build.VERSION.SDK_INT>=30;
            CalendarDialog.padIfChanged(root,left,edge?0:topInset,right,CalendarDialog.rootBottom(bottomInset,keyboard));
            CalendarDialog.padIfChanged(header,0,edge?topInset:0,0,0);
            CalendarDialog.padIfChanged(footer,0,0,0,edge&&keyboard<=bottomInset?bottomInset:0);
        });
        dialog.show();
        window.setLayout(MATCH,MATCH);
        SystemBars.configure(window,ui.dark);
        root.requestApplyInsets();
        Artwork.load(art,work,true,()->{
            if(!dialog.isShowing())return;
            loading.setVisibility(View.GONE);
            if(art.getDrawable()==null){
                TextView error=ui.text(en?"Image unavailable":"Зображення недоступне",CONTROL_SP,ui.muted);
                error.setGravity(Gravity.CENTER);
                artworkFrame.addView(error,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.CENTER));
                viewport.run();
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
        private int viewWidth(){return getWidth()-getPaddingLeft()-getPaddingRight();}
        private int viewHeight(){return getHeight()-getPaddingTop()-getPaddingBottom();}
        private float centreX(){return getPaddingLeft()+viewWidth()/2f;}
        private float centreY(){return getPaddingTop()+viewHeight()/2f;}
        void viewport(int top,int bottom){
            if(getPaddingTop()==top&&getPaddingBottom()==bottom)return;
            CalendarDialog.padIfChanged(this,0,top,0,bottom);
            place();
        }
        void zoom(float by) {scaleAt(by,centreX(),centreY());}
        void reset(){factor=1f;dx=dy=0f;place();}
        private void scaleAt(float by,float x,float y) {
            if(getDrawable()==null||viewWidth()<=0||viewHeight()<=0||!Float.isFinite(by)||by<=0)return;
            float next=Math.max(1f,Math.min(6f,factor*by)), ratio=next/factor;
            dx=(dx+centreX()-x)*ratio+x-centreX();
            dy=(dy+centreY()-y)*ratio+y-centreY();
            factor=next; place();
        }
        private void place() {
            Drawable image=getDrawable();
            int vw=viewWidth(),vh=viewHeight();
            if (image==null || vw<=0 || vh<=0 || transform==null) return;
            float w=image.getIntrinsicWidth(), h=image.getIntrinsicHeight();
            if (w<=0 || h<=0) return;
            float scale=Math.min(vw/w,vh/h)*factor;
            float maxX=Math.max(0,(w*scale-vw)/2f), maxY=Math.max(0,(h*scale-vh)/2f);
            dx=Math.max(-maxX,Math.min(maxX,dx)); dy=Math.max(-maxY,Math.min(maxY,dy));
            transform.setScale(scale,scale);
            // ImageView applies its own padding translation to MATRIX mode.
            transform.postTranslate((vw-w*scale)/2f+dx,(vh-h*scale)/2f+dy);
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
            else scaleAt(2f,tap?tapX:centreX(),tap?tapY:centreY());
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
                case KeyEvent.KEYCODE_DPAD_LEFT:dx+=viewWidth()/5f;break;
                case KeyEvent.KEYCODE_DPAD_RIGHT:dx-=viewWidth()/5f;break;
                case KeyEvent.KEYCODE_DPAD_UP:dy+=viewHeight()/5f;break;
                case KeyEvent.KEYCODE_DPAD_DOWN:dy-=viewHeight()/5f;break;
                default:return super.onKeyDown(code,event);
            }
            place();
            return dx!=oldX||dy!=oldY||super.onKeyDown(code,event);
        }
    }
}
