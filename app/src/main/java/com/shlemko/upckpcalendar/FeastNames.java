package com.shlemko.upckpcalendar;
import java.util.Locale;
/** English feast titles, kept separate from the canonical Ukrainian source. */
final class FeastNames {
    private FeastNames() {}
    static String english(String source) {
        String s=source.toLowerCase(Locale.ROOT).trim();
        if(s.startsWith("обрізання господнє")) return "Circumcision of Our Lord";
        if(s.startsWith("святе богоявлення") || s.startsWith("святе богоявлення.")) return "Holy Theophany · Baptism of Our Lord Jesus Christ";
        if(s.startsWith("собор предтечі")) return "Synaxis of St John the Forerunner and Baptist";
        if(s.startsWith("стрітення господа")) return "Meeting of Our Lord Jesus Christ";
        if(s.startsWith("благовіщення пресвятої")) return "Annunciation of the Most Holy Theotokos";
        if(s.startsWith("славних і всехвальних первоверховних")) return "Holy Glorious and All-Praised Chief Apostles Peter and Paul";
        if(s.startsWith("собор славних")) return "Synaxis of the Holy Twelve Apostles";
        if(s.startsWith("преображення господа")) return "Transfiguration of Our Lord Jesus Christ";
        if(s.startsWith("успіння пресвятої")) return "Dormition of the Most Holy Theotokos";
        if(s.startsWith("різдво пресвятої")) return "Nativity of the Most Holy Theotokos";
        if(s.startsWith("воздвиження чесного")) return "Exaltation of the Precious and Life-Giving Cross";
        if(s.startsWith("введення в храм пресвятої")) return "Entrance of the Most Holy Theotokos into the Temple";
        if(s.startsWith("різдво господа")) return "Nativity of Our Lord Jesus Christ";
        switch(s) {
            case "неділя про митаря і фарисея": return "Sunday of the Publican and the Pharisee";
            case "неділя про блудного сина": return "Sunday of the Prodigal Son";
            case "неділя м’ясопусна": return "Sunday of the Last Judgement";
            case "неділя сиропусна · прощена неділя": return "Forgiveness Sunday";
            case "початок великого посту": return "Beginning of Great Lent";
            case "лазарева субота": return "Lazarus Saturday";
            case "вхід господній у єрусалим · вербна неділя": return "Entry of the Lord into Jerusalem · Palm Sunday";
            case "великий четвер": return "Great and Holy Thursday";
            case "велика п’ятниця": return "Great and Holy Friday";
            case "велика субота": return "Great and Holy Saturday";
            case "світле христове воскресіння · пасха": return "Bright Resurrection of Christ · Pascha";
            case "антипасха · фомина неділя": return "Antipascha · Thomas Sunday";
            case "переполовення п’ятидесятниці": return "Mid-Pentecost";
            case "вознесіння господнє": return "Ascension of Our Lord";
            case "день святої тройці · п’ятидесятниця": return "Holy Trinity · Pentecost";
            case "день святого духа": return "Day of the Holy Spirit";
            case "неділя всіх святих": return "Sunday of All Saints";
            case "світлий тиждень": return "Bright Week";
            default: return source;
        }
    }
}
