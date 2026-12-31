package com.shlemko.upckpcalendar;

/** Geometry for the daily calendar card, independent of any particular
 * launcher cell size. All dimensions are actual host dp, not grid-cell counts. */
final class DayWidgetLayout {
    enum Tier { COMPACT, STANDARD, LARGE }
    final Tier tier;
    final float width,height;
    final int padding,icon,gap,bodyGap;
    final boolean showIcon;

    private DayWidgetLayout(Tier tier,float w,float h,boolean dynamicIcon){
        this.tier=tier;width=w;height=h;
        boolean compact=tier==Tier.COMPACT,large=tier==Tier.LARGE;
        padding=compact?4:large?8:6;
        gap=compact?5:8;bodyGap=compact?2:3;
        int fixed=compact?28:large?56:40;
        showIcon=compact?w>=150&&h>=58:w>=172&&h>=90;
        int size=dynamicIcon?Math.max(compact?22:30,Math.min(compact?36:large?72:48,
                Math.round(Math.min(w*.20f,h*(compact?.57f:.30f))))):fixed;
        icon=showIcon?size:0;
    }
    static DayWidgetLayout of(float width,float height,boolean dynamicIcon){
        float w=Float.isFinite(width)&&width>0?width:180;
        float h=Float.isFinite(height)&&height>0?height:82;
        Tier tier=h<80||w<115?Tier.COMPACT:
            h>=136&&w>=220?Tier.LARGE:Tier.STANDARD;
        return new DayWidgetLayout(tier,w,h,dynamicIcon);
    }
    boolean compact(){return tier==Tier.COMPACT;}
    float innerWidth(){return Math.max(1,width-2*padding);}
    float innerHeight(){return Math.max(1,height-2*padding);}
    float headerWidth(){return Math.max(1,innerWidth()-(showIcon?icon+gap:0));}
    float bodyWidth(){return compact()?headerWidth():innerWidth();}
    float iconHeight(){return compact()?0:icon;}
}
