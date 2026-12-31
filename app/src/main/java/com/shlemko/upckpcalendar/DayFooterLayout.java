package com.shlemko.upckpcalendar;

/** Keep the seven day actions ordered and every real target at least 48dp.
 * The date and both quote readers remain adjacent on normal phone widths. */
final class DayFooterLayout {
    private DayFooterLayout(){}
    static int[] rows(int availablePixels,int touchPixels){
        int cells=Math.max(1,availablePixels/Math.max(1,touchPixels));
        if(cells>=7)return new int[]{7};
        if(cells>=4)return new int[]{4,3};
        if(cells>=3)return new int[]{1,3,3};
        if(cells>=2)return new int[]{2,2,2,1};
        return new int[]{1,1,1,1,1,1,1};
    }
}
