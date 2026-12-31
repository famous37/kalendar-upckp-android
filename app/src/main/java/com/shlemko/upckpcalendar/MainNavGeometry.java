package com.shlemko.upckpcalendar;

/** Pixels, not guessed dp widths: every equal tab can retain its touch target. */
final class MainNavGeometry {
    final int paddingPx;
    final boolean scroll;
    MainNavGeometry(int availablePx,int touchPx,int count,int preferredPaddingPx){
        int needed=Math.max(1,count)*Math.max(1,touchPx);
        scroll=availablePx<needed;
        paddingPx=Math.max(0,Math.min(preferredPaddingPx,(availablePx-needed)/2));
    }
}
