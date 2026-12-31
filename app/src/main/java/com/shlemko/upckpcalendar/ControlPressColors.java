package com.shlemko.upckpcalendar;

/** State-only control colours: no second tint/ripple over an already filled badge. */
final class ControlPressColors {
    private ControlPressColors(){}
    static int pressed(int fill,int accent){return tone(fill,accent,12,24);}
    static int hovered(int fill,int accent){return tone(fill,accent,6,12);}
    private static int tone(int fill,int accent,int amount,int transparentAlpha){
        // A previously transparent action has a single small, warm accent
        // shape while pressed; a filled control keeps its own hue and alpha.
        if((fill>>>24)==0)return (accent&0x00ffffff)|(transparentAlpha<<24);
        int keep=100-amount;
        int r=((fill>>>16)&255)*keep/100,g=((fill>>>8)&255)*keep/100,b=(fill&255)*keep/100;
        return (fill&0xff000000)|(r<<16)|(g<<8)|b;
    }
}
