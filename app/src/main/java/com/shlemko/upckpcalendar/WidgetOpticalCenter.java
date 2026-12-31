package com.shlemko.upckpcalendar;

import android.graphics.Paint;
import android.graphics.Rect;
import android.widget.RemoteViews;

/** Center the actual ink of a one-line native TextView, not merely the font's
 * ascent/descent rectangle. All padding corrections are measured in pixels. */
final class WidgetOpticalCenter {
    private WidgetOpticalCenter(){}

    private static final class Geometry {
        final Rect bounds=new Rect();
        final float advance;
        final int lineStart,lineEnd,spareW,spareH;
        Geometry(Paint paint,String text,int width,int height,int lineHeight,int baseline){
            paint.getTextBounds(text,0,text.length(),bounds);
            Paint.FontMetricsInt fm=paint.getFontMetricsInt();
            // The countdown uses its measured StaticLayout's baseline and
            // height, which include actual fallback-font/rounding metrics.
            // The month cells retain their existing plain numeral geometry.
            lineStart=lineHeight>0?-baseline:fm.ascent;
            lineEnd=lineHeight>0?lineHeight-baseline:fm.descent;
            advance=paint.measureText(text);
            // Keep the same conservative 2px guard in both fitting and padding.
            spareW=width-(int)Math.ceil(advance)-2;
            spareH=height-(lineEnd-lineStart)-2;
        }
        boolean canCenter(){
            return WidgetNumericLayout.fullPaddingFits(0,advance,bounds.left,bounds.right,spareW)
                && WidgetNumericLayout.fullPaddingFits(lineStart,lineEnd,bounds.top,bounds.bottom,spareH);
        }
    }
    static boolean canCenter(Paint paint,String text,int width,int height,int lineHeight,int baseline){
        return new Geometry(paint,text,width,height,lineHeight,baseline).canCenter();
    }
    static void apply(RemoteViews views,int id,Paint paint,String text,int width,int height){
        apply(views,id,paint,text,width,height,0,0);
    }
    static void apply(RemoteViews views,int id,Paint paint,String text,int width,int height,int lineHeight,int baseline){
        Geometry g=new Geometry(paint,text,width,height,lineHeight,baseline);
        int dx=WidgetNumericLayout.paddingDifference(0,g.advance,g.bounds.left,g.bounds.right,g.spareW);
        int dy=WidgetNumericLayout.paddingDifference(g.lineStart,g.lineEnd,g.bounds.top,g.bounds.bottom,g.spareH);
        views.setViewPadding(id,Math.max(0,dx),Math.max(0,dy),Math.max(0,-dx),Math.max(0,-dy));
    }
}
