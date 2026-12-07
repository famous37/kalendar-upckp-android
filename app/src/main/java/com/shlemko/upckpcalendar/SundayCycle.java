package com.shlemko.upckpcalendar;

/** Ordinary Sunday cycle. Special feasts may replace the resurrection Gospel.
 * Cross-checked against the 2019 UOC-KP daily records; not a full Typikon. */
final class SundayCycle {
    private SundayCycle() {}
    static int previousPascha(int j,CalendarStyle s) {
        int year=CalendarMath.fromJulianDayGregorian(j)[0];
        int p=s.pascha(year);
        return j>=p?p:s.pascha(year-1);
    }
    static int nextPascha(int j,CalendarStyle s) {
        int year=CalendarMath.fromJulianDayGregorian(j)[0];
        int p=s.pascha(year);
        return j<p?p:s.pascha(year+1);
    }
    static int tone(int j,CalendarStyle s) {
        if(Math.floorMod(j,7)!=6)return 0;
        int d=j-previousPascha(j,s);
        if(d==0||d==49||j==nextPascha(j,s)-7)return 0;
        return Math.floorMod(d/7-1,8)+1;
    }
    static int matins(int j,CalendarStyle s) {
        if(Math.floorMod(j,7)!=6)return 0;
        int d=j-previousPascha(j,s);
        switch(d){case 7:return 1;case 14:return 3;case 21:return 4;case 28:return 7;case 35:return 8;case 42:return 10;}
        if(d>=56&&j<=nextPascha(j,s)-14)return Math.floorMod((d-56)/7,11)+1;
        return 0;
    }
    private static final String[] UK={"","Мф. 28:16–20","Мк. 16:1–8","Мк. 16:9–20","Лк. 24:1–12","Лк. 24:12–35","Лк. 24:36–53","Ін. 20:1–10","Ін. 20:11–18","Ін. 20:19–31","Ін. 21:1–14","Ін. 21:15–25"};
    private static final String[] EN={"","Mt 28:16–20","Mk 16:1–8","Mk 16:9–20","Lk 24:1–12","Lk 24:12–35","Lk 24:36–53","Jn 20:1–10","Jn 20:11–18","Jn 20:19–31","Jn 21:1–14","Jn 21:15–25"};
    static String reference(int n,boolean en){return n>=1&&n<=11?(en?EN:UK)[n]:"";}
    static int sundayAfterPentecost(int j,CalendarStyle s){
        if(Math.floorMod(j,7)!=6)return 0;
        int d=j-previousPascha(j,s);
        return d>=56&&j<nextPascha(j,s)-70?(d-49)/7:0;
    }
    static boolean majorCollision(int j,CalendarStyle s){
        int[] d=s.date(j);
        int k=d[1]*100+d[2];
        return TypikonRules.great(j,s)||k==109||k==130||k==423||k==509||k==715||k==720||k==726||k==826||k==926||k==1108||k==1206;
    }
}
