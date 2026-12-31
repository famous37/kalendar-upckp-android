package com.shlemko.upckpcalendar;

/** Small geometry corrections for centered numerals, without changing the
 * calendar's weighted cell bounds or touch targets. Coordinates are pixels. */
final class WidgetNumericLayout {
    private WidgetNumericLayout(){}

    /** Signed difference between the two padding edges required to align ink
     * with the center of its layout box. A positive result pads the leading
     * edge; the content then shifts by half that result. Only truly unused
     * space is available, so rounding or large font settings cannot clip text. */
    static int paddingDifference(float boxStart,float boxEnd,float inkStart,float inkEnd,int spare){
        if(spare<=0||!Float.isFinite(boxStart)||!Float.isFinite(boxEnd)||
                !Float.isFinite(inkStart)||!Float.isFinite(inkEnd))return 0;
        return Math.round(Math.max(-spare,Math.min(spare,boxStart+boxEnd-inkStart-inkEnd)));
    }

    /** Test the *unclamped* correction before fitting a one-line countdown.
     * A box can contain the font's line height yet have no spare padding
     * available to centre the actual ink. Reserve that space before choosing
     * the final font, rather than relying on an insufficient clamped shift. */
    static boolean fullPaddingFits(float boxStart,float boxEnd,float inkStart,float inkEnd,int spare){
        if(spare<0||!Float.isFinite(boxStart)||!Float.isFinite(boxEnd)||
                !Float.isFinite(inkStart)||!Float.isFinite(inkEnd))return false;
        return Math.abs(Math.round(boxStart+boxEnd-inkStart-inkEnd))<=spare;
    }

    /** Compact cards retain a prominent count; wider cards increase gradually
     * instead of jumping to an oversized 52sp at a large-height breakpoint. */
    static int paschaTargetSp(int width,int height,boolean compact){
        if(compact)return 28;
        return Math.max(28,Math.min(44,Math.round(Math.min(width*.15f,height*.20f+8f))));
    }
}
