package com.shlemko.upckpcalendar;

/** Single checked palette for Android 7+ (hex RGB, Android-independent for JVM tests). */
public final class ThemeTokens {
    private ThemeTokens(){}
    public static String background(boolean dark){return dark?"#161416":"#F7F3EB";}
    public static String surface(boolean dark){return dark?"#211E20":"#FCF9F2";}
    public static String ink(boolean dark){return dark?"#F4EBDB":"#2C2324";}
    public static String subtle(boolean dark){return dark?"#C0B2AA":"#685955";}
    public static String accent(boolean dark){return dark?"#DDC39D":"#602B3A";}
    /** A stronger outline for interactive controls, separate from decorative rules. */
    public static String controlOutline(boolean dark){return dark?"#9C8E86":"#7E6C65";}
    public static String actionFill(boolean dark){return dark?"#DDC39D":"#602B3A";}
    public static String actionInk(boolean dark){return dark?"#24171B":"#FCF9F2";}
    public static String toggleMark(boolean dark,boolean checked){
        return checked?(dark?"#FCF9F2":"#602B3A"):(dark?"#211E20":"#FCF9F2");
    }
    public static String toggleTrack(boolean dark,boolean checked){return checked?(dark?"#DDC39D":"#602B3A"):(dark?"#211E20":"#FCF9F2");}
    public static String toggleThumb(boolean dark,boolean checked){return checked?(dark?"#38262C":"#FCF9F2"):(dark?"#C0B2AA":"#685955");}
    public static String border(boolean dark){return dark?"#493D3E":"#DCCFBC";}
    public static String badge(boolean dark){return dark?"#38262C":"#F0E6D7";}
    public static String pressed(boolean dark){return dark?"#30282A":"#EADED5";}
    public static String cover(boolean dark,boolean black){return dark?(black?"#1C1015":"#3F212C"):"#F4EBDB";}
    public static String coverBorder(boolean dark){return dark?"#725747":"#D3BD99";}
    public static String coverMeta(boolean dark){return dark?"#E1CDB8":"#645447";}
    /** WCAG 2.2 relative contrast. */
    public static double contrastRatio(String a,String b){
        double x=relativeLuminance(a),y=relativeLuminance(b);
        return (Math.max(x,y)+0.05)/(Math.min(x,y)+0.05);
    }
    private static double relativeLuminance(String hex){
        if(hex==null||!hex.matches("#[0-9a-fA-F]{6}"))
            throw new IllegalArgumentException("6-digit RGB color required");
        double[] c=new double[3];
        for(int i=0;i<3;i++){
            double x=Integer.parseInt(hex.substring(1+i*2,3+i*2),16)/255.0;
            c[i]=x<=0.04045?x/12.92:Math.pow((x+0.055)/1.055,2.4);
        }
        return c[0]*0.2126+c[1]*0.7152+c[2]*0.0722;
    }
}
