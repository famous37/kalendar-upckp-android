package com.shlemko.upckpcalendar;

/** Keep the six day actions ordered and every real target at least 48dp.
 * The date and the readings remain adjacent on normal phone widths. */
final class DayFooterLayout {
    private DayFooterLayout(){}
    static int[] rows(int availablePixels,int touchPixels){
        int cells=Math.max(1,availablePixels/Math.max(1,touchPixels));
        if(cells>=6)return new int[]{6};
        if(cells>=3)return new int[]{3,3};
        if(cells>=2)return new int[]{2,2,2};
        return new int[]{1,1,1,1,1,1};
    }
}
