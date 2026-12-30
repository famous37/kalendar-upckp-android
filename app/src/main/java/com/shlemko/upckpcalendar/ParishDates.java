package com.shlemko.upckpcalendar;

import io.nayuki.qrcodegen.QrCode;

/** Civil week or month, the Forty Days, or Holy Monday through Great Saturday. */
final class ParishDates {
    private ParishDates(){}
    static int[] range(int anchor,CalendarStyle style,int mode){
        if(!CalendarMath.supported(anchor))throw new IllegalArgumentException("Unsupported day");
        int[] date=CalendarMath.fromJulianDayGregorian(anchor);
        int first,last;
        switch(mode){
            case 0:first=anchor-Math.floorMod(anchor,7);last=first+6;break;
            case 1:first=anchor-date[2]+1;last=first+CalendarStyle.GREGORIAN.daysInMonth(date[0],date[1])-1;break;
            case 2:first=style.pascha(date[0])-48;last=first+39;break;
            case 3:first=style.pascha(date[0])-6;last=first+5;break;
            default:throw new IllegalArgumentException("Unknown bulletin period");
        }
        return new int[]{Math.max(CalendarMath.MIN_SUPPORTED,first),Math.min(CalendarMath.MAX_SUPPORTED,last)};
    }
    // Only public canonical dates. No arbitrary text or personal details.
    static String qr(int j,CalendarStyle style){
        if(!CalendarMath.supported(j))throw new IllegalArgumentException("Unsupported day");
        String url=CalendarLink.day(CalendarMath.fromJulianDayGregorian(j),style);
        QrCode code=QrCode.encodeText(url,QrCode.Ecc.MEDIUM);
        StringBuilder bits=new StringBuilder(code.size*code.size);
        for(int y=0;y<code.size;y++)for(int x=0;x<code.size;x++)
            bits.append(code.getModule(x,y)?'1':'0');
        return bits.toString();
    }
}
