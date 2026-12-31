package com.shlemko.upckpcalendar;

/** Bitmap-free month grid. Layout weights and insets match widget_month.xml.
 * Dates remain civil dates regardless of the selected liturgical calendar. */
final class MonthWidgetMetrics {
    static final float DEFAULT_WIDTH=212f, DEFAULT_HEIGHT=152f;
    static final float HORIZONTAL_PADDING=6f, VERTICAL_PADDING=5f,
        CELL_SIDE_MARGIN=1f, HEADER_WEIGHT=1.8f, WEEKDAY_WEIGHT=.8f, TOGGLE_WIDTH=48f;
    final int offset, days, weeks;
    final float cellWidth, dayHeight, weekdayHeight, headerHeight, titleWidth, daySp, weekdaySp, titleSp, toggleSp;
    MonthWidgetMetrics(int firstJdn,int days,boolean sundayFirst,float width,float height){
        if(days<28||days>31)throw new IllegalArgumentException("Month length");
        offset=Math.floorMod(firstJdn+(sundayFirst?1:0),7);
        this.days=days;
        weeks=(offset+days+6)/7;
        float w=Float.isFinite(width)&&width>0?width:DEFAULT_WIDTH;
        float h=Float.isFinite(height)&&height>0?height:DEFAULT_HEIGHT;
        float contentW=Math.max(1,w-2*HORIZONTAL_PADDING);
        float contentH=Math.max(1,h-2*VERTICAL_PADDING);
        cellWidth=Math.max(1,contentW/7-2*CELL_SIDE_MARGIN);
        dayHeight=contentH/(weeks+HEADER_WEIGHT+WEEKDAY_WEIGHT);
        weekdayHeight=dayHeight*WEEKDAY_WEIGHT;
        headerHeight=dayHeight*HEADER_WEIGHT;
        titleWidth=Math.max(1,contentW-TOGGLE_WIDTH-4);
        // A comparable fill fraction in narrow, wide, short and tall widgets;
        // actual scaled fonts are measured against each role's bounds at render time.
        daySp=Math.max(1,Math.min(dayHeight*.78f,cellWidth*.80f));
        weekdaySp=Math.max(1,Math.min(weekdayHeight*.77f,cellWidth*.69f));
        titleSp=Math.max(1,Math.min(daySp*1.20f,headerHeight*.70f));
        toggleSp=Math.max(1,Math.min(titleSp*.83f,20f));
    }
    // Compact grids retain the original whole-card tap. Only sufficiently
    // large cells receive their own hit target, avoiding tiny accidental taps.
    boolean individualDates(){return cellWidth>=48&&dayHeight>=48;}
    int dayAt(int cell){
        int n=cell-offset+1;
        return cell>=0&&cell<weeks*7&&n>=1&&n<=days?n:0;
    }
}
