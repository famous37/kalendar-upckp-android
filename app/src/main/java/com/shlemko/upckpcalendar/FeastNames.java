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
            case "неділя про закхея": return "Sunday of Zacchaeus";
            case "неділя всіх святих землі української": return "Sunday of All Saints of Ukraine";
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
            case "вселенська м’ясопусна поминальна субота": return "Universal Memorial Saturday of Meatfare";
            case "собор усіх преподобних отців": return "Synaxis of All Venerable Fathers";
            case "пам’ять великомученика феодора тирона": return "Great Martyr Theodore the Recruit";
            case "торжество православ’я": return "Triumph of Orthodoxy";
            case "поминальна субота другого тижня": return "Memorial Saturday of the Second Week";
            case "святителя григорія палами": return "St Gregory Palamas";
            case "поминальна субота третього тижня": return "Memorial Saturday of the Third Week";
            case "хрестопоклонна неділя": return "Sunday of the Veneration of the Cross";
            case "поминальна субота четвертого тижня": return "Memorial Saturday of the Fourth Week";
            case "преподобного іоана ліствичника": return "Venerable John Climacus";
            case "стояння преподобної марії єгипетської": return "Standing of St Mary of Egypt";
            case "стояння преподобної марії єгипетської · перенесено": return "Standing of St Mary of Egypt · transferred";
            case "похвала пресвятої богородиці": return "Praise of the Most Holy Theotokos";
            case "преподобної марії єгипетської": return "Venerable Mary of Egypt";
            case "великий понеділок": return "Great and Holy Monday";
            case "великий вівторок": return "Great and Holy Tuesday";
            case "велика середа": return "Great and Holy Wednesday";
            case "радониця": return "Radonitsa";
            case "неділя святих жінок-мироносиць": return "Sunday of the Holy Myrrh-bearing Women";
            case "неділя про розслабленого": return "Sunday of the Paralytic";
            case "неділя про самарянку": return "Sunday of the Samaritan Woman";
            case "неділя про сліпого": return "Sunday of the Blind Man";
            case "віддання свята вознесіння господнього": return "Leavetaking of Ascension";
            case "віддання переполовення п’ятидесятниці": return "Leavetaking of Mid-Pentecost";
            case "віддання пасхи": return "Leavetaking of Pascha";
            case "неділя святих отців першого вселенського собору": return "Sunday of the Holy Fathers of the First Ecumenical Council";
            case "троїцька поминальна субота": return "Trinity Memorial Saturday";
            case "віддання п’ятидесятниці": return "Leavetaking of Pentecost";
            default: return source;
        }
    }
}
