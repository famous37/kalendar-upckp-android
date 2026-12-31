package com.shlemko.upckpcalendar;

import android.graphics.Paint;
import android.graphics.Rect;
import android.widget.RemoteViews;

/** Center the actual ink of a one-line native TextView, not merely the font's
 * ascent/descent rectangle. All padding corrections are measured in pixels. */
final class WidgetOpticalCenter {
    private WidgetOpticalCenter(){}

    static void apply(RemoteViews views,int id,Paint paint,String text,int width,int height){
        Rect bounds=new Rect();
        paint.getTextBounds(text,0,text.length(),bounds);
        Paint.FontMetricsInt fm=paint.getFontMetricsInt();
        float advance=paint.measureText(text);
        int spareW=Math.max(0,width-(int)Math.ceil(advance)-2);
        int spareH=Math.max(0,height-(fm.descent-fm.ascent)-2);
        int dx=WidgetNumericLayout.paddingDifference(0,advance,bounds.left,bounds.right,spareW);
        int dy=WidgetNumericLayout.paddingDifference(fm.ascent,fm.descent,bounds.top,bounds.bottom,spareH);
        views.setViewPadding(id,Math.max(0,dx),Math.max(0,dy),Math.max(0,-dx),Math.max(0,-dy));
    }
}
