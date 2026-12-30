package com.shlemko.upckpcalendar;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.animation.PathInterpolator;

/** Animate only the incoming content; never move or fade system bars. */
final class CalendarMotion {
    static final int PAGE_MS=200, DAY_MS=210, BACK_MS=140;
    private CalendarMotion(){}
    static boolean enabled(Context c){
        return Build.VERSION.SDK_INT>=26?ValueAnimator.areAnimatorsEnabled():
            android.provider.Settings.Global.getFloat(c.getContentResolver(),
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1)>0;
    }
    static void reset(View v){
        if(v==null)return;
        v.animate().cancel();v.setAlpha(1f);v.setTranslationX(0);v.setTranslationY(0);
        v.setScaleX(1f);v.setScaleY(1f);
    }
    static void enter(View v,int direction){
        if(v==null)return;
        reset(v);
        if(!enabled(v.getContext()))return;
        float density=v.getResources().getDisplayMetrics().density;
        v.setAlpha(.78f);
        v.setTranslationX(Integer.signum(direction)*14*density);
        if(direction==0)v.setTranslationY(4*density);
        v.animate().alpha(1f).translationX(0).translationY(0)
            .setInterpolator(new PathInterpolator(.2f,0f,0f,1f))
            .setDuration(direction==0?PAGE_MS:DAY_MS).start();
    }
    static void results(View v){
        if(v==null)return;
        reset(v);
        if(!enabled(v.getContext()))return;
        v.setAlpha(.85f);
        v.animate().alpha(1f).setDuration(140)
            .setInterpolator(new PathInterpolator(.2f,0f,0f,1f)).start();
    }
}
