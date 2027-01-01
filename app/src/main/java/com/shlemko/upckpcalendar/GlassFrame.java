package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.widget.FrameLayout;

/** Render the viewport once. Only the strips behind the chrome get GPU blur. */
final class GlassFrame extends FrameLayout {
    static final int BLUR_DP=12;
    private final int paper;
    private final int foot;
    private View upper,lower;
    private Frost frost;
    interface PanelInsets { boolean apply(int top,int bottom); }
    private PanelInsets panelInsets;
    GlassFrame(Context context,int paper,int foot){
        super(context);
        this.paper=paper;
        this.foot=foot;
    }
    void panels(View top,View bottom){
        upper=top;lower=bottom;
        top.setBackground(SystemBars.scrim(paper,true));
        bottom.setBackground(SystemBars.scrim(paper,false));
    }
    // Measure the header and footer before the content's final measure.
    // Applying the padding from layout listeners used to leave a one-frame
    // overlap (and a stale height when controls wrapped at larger text sizes).
    void panelInsets(PanelInsets callback){panelInsets=callback;}
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        super.onMeasure(widthSpec,heightSpec);
        if(panelInsets!=null&&upper!=null&&lower!=null){
            int top=upper.getVisibility()==VISIBLE?upper.getMeasuredHeight():0;
            int bottom=lower.getVisibility()==VISIBLE?lower.getMeasuredHeight():foot;
            if(panelInsets.apply(top,bottom))super.onMeasure(widthSpec,heightSpec);
        }
    }
    @Override protected boolean drawChild(Canvas c,View child,long time){
        if(child!=getChildAt(0)||upper==null||Build.VERSION.SDK_INT<31||!c.isHardwareAccelerated())
            return super.drawChild(c,child,time);
        int w=getWidth(),h=getHeight();
        int top=upper.getVisibility()==VISIBLE?upper.getHeight():0;
        int bottom=lower.getVisibility()==VISIBLE?lower.getHeight():foot;
        if(w==0||h<=top+bottom||top+bottom==0)return super.drawChild(c,child,time);
        if(frost==null)frost=new Frost(getResources().getDisplayMetrics().density);
        Canvas record=frost.begin(w,h);
        boolean more;
        try{
            record.drawColor(paper);
            more=super.drawChild(record,child,time);
        }finally{frost.end();}
        frost.paint(c,w,h,top,bottom);
        return more;
    }
    @Override protected void onDetachedFromWindow(){
        frost=null;
        super.onDetachedFromWindow();
    }
    @android.annotation.TargetApi(31)
    private static final class Frost {
        final RenderNode page=new RenderNode("Calendar viewport");
        final RenderNode upper=new RenderNode("Header frost");
        final RenderNode lower=new RenderNode("Footer frost");
        final int bleed;
        Frost(float density){
            float radius=BLUR_DP*density;
            bleed=(int)Math.ceil(2*radius);
            RenderEffect effect=RenderEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP);
            upper.setRenderEffect(effect);
            lower.setRenderEffect(effect);
        }
        Canvas begin(int w,int h){
            page.setPosition(0,0,w,h);
            return page.beginRecording();
        }
        void end(){page.endRecording();}
        void paint(Canvas c,int w,int h,int top,int bottom){
            int save=c.save();
            c.clipRect(0,top,w,h-bottom);
            c.drawRenderNode(page);
            c.restoreToCount(save);
            if(top>0)strip(c,upper,w,0,Math.min(h,top+bleed),0,top);
            if(bottom>0)strip(c,lower,w,Math.max(0,h-bottom-bleed),h,h-bottom,h);
        }
        void strip(Canvas c,RenderNode strip,int w,int start,int end,int from,int to){
            strip.setPosition(0,start,w,end);
            Canvas out=strip.beginRecording();
            out.translate(0,-start);
            out.drawRenderNode(page);
            strip.endRecording();
            int save=c.save();
            c.clipRect(0,from,w,to);
            c.drawRenderNode(strip);
            c.restoreToCount(save);
        }
    }
}
