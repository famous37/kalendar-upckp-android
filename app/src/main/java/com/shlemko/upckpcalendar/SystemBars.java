package com.shlemko.upckpcalendar;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/** One edge-to-edge policy for the calendar and the icon reader. */
final class SystemBars {
    interface Insets { void apply(int left,int top,int right,int bottom,int keyboard); }
    static int dialogTheme(CalendarUi ui,boolean compact){
        if(compact)return ui.dark?R.style.CalendarCompactDark:R.style.CalendarCompactLight;
        return ui.black?R.style.AppThemeBlack:ui.dark?R.style.AppThemeDark:R.style.AppTheme;
    }
    // The same non-floating warm theme and transparent edge-to-edge flags
    // before attachment and again after Dialog.show() (OEMs may reset them).
    static void configureFullscreenDialog(Window w,CalendarUi ui){
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND|WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
        w.setGravity(android.view.Gravity.FILL);
        w.setLayout(CalendarUi.MATCH,CalendarUi.MATCH);
        configure(w,ui.dark);
    }
    static void configure(Window w,boolean dark) {
        // Ensure PhoneWindow has installed its DecorView before using the controller.
        w.getDecorView();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS|WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        if(Build.VERSION.SDK_INT>=28) {
            WindowManager.LayoutParams p=w.getAttributes();
            p.layoutInDisplayCutoutMode=Build.VERSION.SDK_INT>=30?
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS:
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(p);
        }
        w.setStatusBarColor(Color.TRANSPARENT);
        // Android 7 cannot render dark navigation controls; retain contrast there.
        w.setNavigationBarColor(!dark&&Build.VERSION.SDK_INT<26?0xff602b3a:Color.TRANSPARENT);
        if(Build.VERSION.SDK_INT>=28)w.setNavigationBarDividerColor(Color.TRANSPARENT);
        if(Build.VERSION.SDK_INT>=29){
            w.setStatusBarContrastEnforced(false);w.setNavigationBarContrastEnforced(false);
        }
        if(Build.VERSION.SDK_INT>=30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController controller=w.getInsetsController();
            if(controller!=null){
                int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(dark?0:mask,mask);
            }
        }else{
            int flags=View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            if(Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if(!dark)flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if(!dark&&Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }
    static void listen(View root,Insets callback){
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                int ime=insets.isVisible(WindowInsets.Type.ime())?insets.getInsets(WindowInsets.Type.ime()).bottom:0;
                callback.apply(bars.left,bars.top,bars.right,bars.bottom,ime);
            }else{
                int bottom=insets.getStableInsetBottom();
                int actual=insets.getSystemWindowInsetBottom();
                int threshold=Math.round(80*v.getResources().getDisplayMetrics().density);
                int ime=actual-bottom>threshold?actual:0;
                callback.apply(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),bottom,ime);
            }
            return insets;
        });
    }
    static GradientDrawable scrim(int color,boolean top){
        int rgb=color&0x00ffffff;
        return new GradientDrawable(top?GradientDrawable.Orientation.TOP_BOTTOM:GradientDrawable.Orientation.BOTTOM_TOP,
            Build.VERSION.SDK_INT>=31
                ?new int[]{rgb|0xc7000000,rgb|0xa6000000,rgb|0x95000000}
                :new int[]{rgb|0xff000000,rgb|0xfa000000,rgb|0xf5000000});
    }
}
