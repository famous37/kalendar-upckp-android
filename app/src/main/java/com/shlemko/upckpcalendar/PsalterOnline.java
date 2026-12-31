package com.shlemko.upckpcalendar;

/** Deep links into the same Septuagint-numbered Bible as the offline Psalter. */
final class PsalterOnline {
    private PsalterOnline(){}
    // Book 27 in both the Ukrainian and English source catalogues.
    // Psalm 151 exists in the Bible but is outside the calendar's twenty kathismas.
    static String url(int psalm,boolean en){
        if(psalm<1||psalm>150)return "";
        return "https://famous37.github.io/bibliia-upckp-android/#read/27/"+psalm+"?lang="+(en?"en":"uk");
    }
}
